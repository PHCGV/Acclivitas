package br.com.pausa.anki

import java.io.*
import java.net.*
import kotlinx.coroutines.*
import org.junit.Test
import org.junit.Assert.*

class DeckDownloaderTest {
    private class Response(url: String,val body: ByteArray,val status: Int=200,val length: Long=body.size.toLong(),val redirect: String?=null): HttpURLConnection(URL(url)) {
        var closed=false
        override fun connect() {}
        override fun disconnect(){closed=true}
        override fun usingProxy()=false
        override fun getResponseCode()=status
        override fun getContentLengthLong()=length
        override fun getHeaderField(name: String)=if(name=="Location") redirect else null
        override fun getInputStream(): InputStream=ByteArrayInputStream(body)
    }
    @Test fun `only official HTTPS download hosts are permitted`() {
        listOf("https://ankiweb.net/shared/decks","https://ankiweb.net/svc/shared/download-deck/2?t=1","https://ankiuser.net/file").forEach {assertTrue(AnkiNetworkPolicy.allowed(it))}
        listOf("http://ankiweb.net/f","https://ankiweb.net.evil.com/f","file:///sdcard/a","https://user@ankiweb.net/f","https://ankiweb.net:80/f","https://127.0.0.1/f").forEach {assertFalse(AnkiNetworkPolicy.allowed(it))}
    }
    @Test fun `redirects do not leak cookies and successful download reports bytes`()=runBlocking {
        val a=Response("https://ankiweb.net/a",byteArrayOf(),302,0,"https://ankiuser.net/b")
        val b=Response("https://ankiuser.net/b",byteArrayOf(80,75,3,4))
        val file=File.createTempFile("anki-test-",".apkg")
        try {
            var progress=0L
            DeckDownloader {if(it.host=="ankiweb.net") a else b}.download(a.url.toString(),file,"Pausa","private-cookie") {n,_->progress=n}
            assertEquals("private-cookie",a.getRequestProperty("Cookie"));assertNull(b.getRequestProperty("Cookie"))
            assertEquals(4L,progress);assertEquals(4L,file.length());assertTrue(a.closed && b.closed)
        } finally {file.delete()}
    }
    @Test fun `offline truncated oversize HTML and hostile redirects delete incomplete files`()=runBlocking {
        val url="https://ankiweb.net/a"
        val failures=listOf(Response(url,byteArrayOf(80,75,3,4),length=100),Response(url,"<html>login</html>".toByteArray()),
            Response(url,byteArrayOf(),length=ApkgImporter.MAX_PACKAGE+1),Response(url,byteArrayOf(),503),Response(url,byteArrayOf(),302,0,"https://evil.example/f"))
        failures.forEach { response ->
            val file=File.createTempFile("anki-test-",".apkg")
            assertTrue(runCatching {DeckDownloader {response}.download(url,file,"",null){_,_->}}.isFailure)
            assertFalse(file.exists());assertTrue(response.closed)
        }
        val file=File.createTempFile("anki-test-",".apkg")
        assertTrue(runCatching {DeckDownloader {throw UnknownHostException()}.download(url,file,"",null){_,_->}}.isFailure)
        assertFalse(file.exists())
    }
    @Test fun `cancellation removes partially downloaded package`()=runBlocking {
        val file=File.createTempFile("anki-test-",".apkg")
        val response=Response("https://ankiweb.net/a",ByteArray(150_000))
        val job=launch(Dispatchers.IO) {
            DeckDownloader {response}.download(response.url.toString(),file,"",null) {_,_->cancel()}
        }
        job.join();assertTrue(job.isCancelled);assertFalse(file.exists());assertTrue(response.closed)
    }
}
