package br.com.pausa.anki

import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlinx.coroutines.*

object AnkiNetworkPolicy {
    fun allowed(value: String): Boolean = runCatching {
        val uri=URI(value); val host=uri.host?.lowercase().orEmpty()
        uri.scheme=="https" && uri.userInfo==null && uri.port in listOf(-1,443) &&
            (host=="ankiweb.net" || host.endsWith(".ankiweb.net") || host=="ankiuser.net" || host=="ankisrs.net")
    }.getOrDefault(false)
}
class DeckDownloader(private val open: (URL)->HttpURLConnection = { it.openConnection() as HttpURLConnection }) {
    @Volatile private var connection: HttpURLConnection? = null
    fun cancel() { connection?.disconnect() }
    suspend fun download(url: String, target: File, userAgent: String, cookie: String?, progress: (Long,Long?)->Unit): File = withContext(Dispatchers.IO) {
        var success=false
        try {
            var address=url
            for (redirect in 0..5) {
                currentCoroutineContext().ensureActive()
                require(AnkiNetworkPolicy.allowed(address)) { "O download deve vir de um endereço HTTPS oficial do Anki." }
                val conn=open(URL(address)); connection=conn
                try {
                    conn.instanceFollowRedirects=false; conn.connectTimeout=15_000; conn.readTimeout=15_000
                    conn.setRequestProperty("User-Agent",userAgent.filter { it >= ' ' && it <= '~' }.take(400))
                    if(URL(address).host==URL(url).host && !cookie.isNullOrBlank()) conn.setRequestProperty("Cookie",cookie)
                    val status=conn.responseCode
                    if(status in listOf(301,302,303,307,308)) {
                        require(redirect<5) { "O site redirecionou o download muitas vezes." }
                        address=URL(URL(address),requireNotNull(conn.getHeaderField("Location"))).toString()
                        continue
                    }
                    require(status in 200..299) { "O AnkiWeb não liberou o download (HTTP $status). Abra o site no navegador ou importe um arquivo." }
                    val length=conn.contentLengthLong.takeIf { it>=0 }
                    require(length==null || length<=ApkgImporter.MAX_PACKAGE) { "O baralho ultrapassa 250 MiB." }
                    var bytes=0L
                    conn.inputStream.use { input -> target.outputStream().use { out ->
                        val buffer=ByteArray(64*1024)
                        while(true) {
                            currentCoroutineContext().ensureActive()
                            val n=input.read(buffer); if(n<0) break
                            bytes+=n; require(bytes<=ApkgImporter.MAX_PACKAGE) { "O baralho ultrapassa 250 MiB." }
                            require(target.usableSpace>n+8L*1024*1024) { "Espaço insuficiente para baixar o baralho." }
                            out.write(buffer,0,n);progress(bytes,length)
                        }
                    } }
                    require(length==null || bytes==length) { "Download interrompido. Tente novamente." }
                    require(target.length()>=4 && target.inputStream().use { it.read()==0x50 && it.read()==0x4b }) { "O site não enviou um pacote Anki. Abra no navegador e importe o arquivo baixado." }
                    success=true
                    return@withContext target
                } finally { conn.disconnect(); if(connection===conn) connection=null }
            }
            error("Download indisponível.")
        } finally { if(!success) target.delete() }
    }
}
