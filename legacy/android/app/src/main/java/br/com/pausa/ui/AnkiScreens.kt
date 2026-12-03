package br.com.pausa.ui

import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.webkit.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.pausa.anki.*
import br.com.pausa.core.*
import br.com.pausa.data.*
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable internal fun DeckLibrary(
    state: StudySnapshot, busy: Boolean, onFile: (android.net.Uri) -> Unit,
    onSearch: () -> Unit, onDeck: (String) -> Unit, onStudy: (String) -> Unit,
) = Page {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(onFile) }
    Text("Meus baralhos", style = MaterialTheme.typography.headlineLarge)
    val imports: @Composable ColumnScope.() -> Unit = {
        Button(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
            Text("Importar arquivo Anki (.apkg)")
        }
        OutlinedButton(onClick = onSearch, modifier = Modifier.fillMaxWidth()) { Text("Buscar no AnkiWeb") }
        Text("Depois de importar, você pode estudar offline. Seus baralhos ficam separados por modo de tempo.", color = Muted)
    }
    if (state.decks.isEmpty()) Panel {
        EmptyMessage("Seu primeiro baralho começa aqui.", "Revise vocabulário com cartões de frente e verso.")
        imports()
    } else AdaptiveColumns(first = {
        val today = LocalDate.now().toString()
        val progressByDeck = remember(state.progress) {
            state.progress.filter { it.questionId.startsWith("deck:") }.groupBy { it.questionId.split(':', limit = 3)[1] }
        }
        state.decks.forEach { deck -> Panel {
            val progress = progressByDeck[deck.id].orEmpty()
            val due = progress.count { it.due?.let { day -> day <= today } == true }
            val seen = progress.count { it.seen > 0 }
            Text(deck.name, style = MaterialTheme.typography.titleLarge)
            Text("${deck.cardCount} cards · ${deck.verifiedCount} verificáveis")
            Text(if (deck.evaluation == "SELF") "Autoavaliação" else "Resposta verificável", color = Teal)
            Text(if (due > 0) "$due para revisar" else "Sem revisão pendente", color = Muted)
            if (seen > 0 && deck.cardCount > 0) {
                Text("$seen de ${deck.cardCount} estudados", color = Muted)
                LearningProgress(seen.toFloat() / deck.cardCount)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onStudy(deck.id) }, enabled = !busy) { Text("Estudar") }
                TextButton(onClick = { onDeck(deck.id) }) { Text("Abrir baralho") }
            }
        } }
    }, second = { Panel(content = imports) })
}

@Composable internal fun ImportScreen(status: ImportStatus,busy: Boolean,onConfirm: (EvaluationMode,String?,String?)->Unit,onCancel: ()->Unit,onBrowser: ()->Unit) = Page {
    Liva(if(status.preview!=null) LivaExpression.GUIDE else LivaExpression.THINK,eventKey="import:${status.preview?.sourceKey}:${status.running}:${status.error}")
    Text("Importar baralho",style=MaterialTheme.typography.headlineLarge)
    if(status.running) {
        Text(status.stage)
        if(status.total!=null && status.total>0) LinearProgressIndicator(progress={(status.bytes.toFloat()/status.total).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth()) else if(LocalReducedMotion.current) Text("Em andamento…",color=Muted) else LinearProgressIndicator(modifier=Modifier.fillMaxWidth())
        Text("${status.bytes/1024} KiB${status.total?.let { " de ${it/1024} KiB" }.orEmpty()}")
    }
    status.error?.let {
        Text(it,color=MaterialTheme.colorScheme.error)
        Text("Você pode tentar novamente ou baixar pelo navegador e importar o arquivo.")
        OutlinedButton(onClick=onBrowser) { Text("Abrir AnkiWeb no navegador") }
    }
    val preview=status.preview
    if(preview!=null) {
        var mode by rememberSaveable(preview.sourceKey) { mutableStateOf<String?>(null) }
        var answerField by rememberSaveable(preview.sourceKey) { mutableStateOf<String?>(null) }
        var frontField by rememberSaveable(preview.sourceKey) { mutableStateOf<String?>(null) }
        val fields=remember(preview) { preview.cards.flatMap { it.fields.keys }.distinct() }
        Text(preview.name,style=MaterialTheme.typography.titleLarge)
        Text("${preview.cards.size} cards • ${preview.media.size} arquivos de mídia encontrados")
        Text("Após importar, este baralho funciona offline.",color=Teal)
        preview.warnings.forEach { Text("• $it",color=MaterialTheme.colorScheme.error) }
        Text("Escolha como estudar antes de confirmar:")
        EvaluationMode.entries.forEach { value ->
            FilterChip(selected=mode==value.name,onClick={mode=value.name},enabled=!busy,label={Text(if(value==EvaluationMode.VERIFIED) "Resposta verificável" else "Autoavaliação")})
        }
        if(mode=="VERIFIED") {
            FieldPicker("Campo da frente",fields,frontField,!busy) {frontField=it}
            FieldPicker("Campo da resposta",fields,answerField,!busy) {answerField=it}
            Text("Cards sem resposta compatível ficam fora da sessão verificável. Edite variantes depois em Abrir baralho.",color=Muted)
        }
        val examples by key(preview,mode,answerField,frontField) {
            produceState<List<StudyItem>?>(null) {
                value=withContext(Dispatchers.IO) {preview.items(if(mode=="SELF") EvaluationMode.SELF else EvaluationMode.VERIFIED,answerField,frontField,limit=3)}
            }
        }
        examples?.let { items ->
            Text("Prévia: ${items.count { it.accepted.isNotEmpty() }} de ${items.size} exemplos com resposta verificável")
            items.take(3).forEach { item -> Panel { Text(item.prompt);HorizontalDivider();Text(item.reference);LocalMedia(item.media,preview.folder) } }
        } ?: Text("Preparando exemplos…",color=Muted)
        Text("JavaScript nunca é executado nos cards. Modelos avançados podem perder formatação. O histórico e os intervalos do autor não serão importados.",color=Muted)
        Button(onClick={onConfirm(EvaluationMode.valueOf(requireNotNull(mode)),answerField,frontField)},enabled=mode!=null && examples!=null && !busy,modifier=Modifier.fillMaxWidth()) { Text(if(busy) "Salvando…" else "Confirmar importação") }
    }
    if(!status.running && preview==null && status.error==null) Text(status.stage.ifBlank { "Escolha um arquivo .apkg na área Meus baralhos." })
    TextButton(onClick=onCancel,enabled=!busy) { Text(if(status.running || preview!=null) "Cancelar importação" else "Voltar aos baralhos") }
}

@Composable private fun FieldPicker(label: String,fields: List<String>,value: String?,enabled: Boolean,onValue: (String?)->Unit) {
    var expanded by remember {mutableStateOf(false)}
    Box {
        OutlinedButton(onClick={expanded=true},enabled=enabled) {Text("$label: ${value ?: "Modelo do card"}")}
        DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
            DropdownMenuItem(text={Text("Modelo do card")},onClick={onValue(null);expanded=false})
            fields.forEach { field -> DropdownMenuItem(text={Text(field)},onClick={onValue(field);expanded=false}) }
        }
    }
}

@Composable internal fun DeckScreen(deck: DeckEntity,cards: List<ImportedCardEntity>,state: StudySnapshot,busy: Boolean,
    onMode: (EvaluationMode)->Unit,onStudy: ()->Unit,onAnswers: (String,List<String>)->Unit) {
    var search by rememberSaveable(deck.id) {mutableStateOf("")}
    var edit by rememberSaveable(deck.id) {mutableStateOf<String?>(null)}
    var variants by rememberSaveable(deck.id,edit) {mutableStateOf("")}
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(Modifier.widthIn(max = 780.dp).fillMaxWidth().fillMaxHeight().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(vertical = 16.dp)) {
        item {
            Text(deck.name,style=MaterialTheme.typography.headlineLarge)
            Text("${deck.cardCount} cards • ${deck.verifiedCount} verificáveis",color=Muted)
            EvaluationMode.entries.forEach { mode -> FilterChip(selected=deck.evaluation==mode.name,onClick={onMode(mode)},enabled=!busy,label={Text(if(mode==EvaluationMode.SELF) "Autoavaliação" else "Resposta verificável")}) }
            Text("Sessões já iniciadas mantêm o modo e o conteúdo originais.",color=Muted)
            val p=state.progress.filter { it.questionId.startsWith("deck:${deck.id}:") }
            Text("${p.sumOf { it.declaredCorrect }}/${p.sumOf { it.declaredSeen }} lembrei declarados • ${p.sumOf { it.correct-it.declaredCorrect }}/${p.sumOf { it.seen-it.declaredSeen }} respostas verificadas")
            Button(onClick=onStudy,enabled=!busy) {Text("Estudar este baralho")}
            val count=if(deck.evaluation=="SELF") deck.cardCount else deck.verifiedCount
            if(count<5) Text("Menos de cinco cards utilizáveis: estudo livre, sem bônus.",color=Muted)
            OutlinedTextField(value=search,onValueChange={search=it},label={Text("Buscar card")},modifier=Modifier.fillMaxWidth())
        }
        items(cards.filter {search.isBlank() || it.itemJson.contains(search,true)},key={it.id}) { card ->
            val item=remember(card.itemJson) {StudyCodec.readItems(card.itemJson).first()}
            Panel {
                Text(item.prompt)
                LocalMedia(item.media.filter {it.side=="front"})
                Text("Verso: ${item.reference}")
                LocalMedia(item.media.filter {it.side=="back"})
                TextButton(onClick={edit=card.id;variants=item.accepted.joinToString("\n")},enabled=!busy) {Text("Editar respostas aceitas")}
            }
        }
        item {Spacer(Modifier.height(20.dp))}
    }
    }
    if(edit!=null) AlertDialog(onDismissRequest={edit=null},title={Text("Respostas verificáveis")},text={
        Column {
            Text("Uma variante por linha. Só as variantes cadastradas serão aceitas. Deixe vazio para usar apenas autoavaliação.")
            OutlinedTextField(value=variants,onValueChange={variants=it.take(30_000)},label={Text("Variantes aceitas")})
        }
    },confirmButton={TextButton(onClick={onAnswers(requireNotNull(edit),variants.lines().map(String::trim).filter(String::isNotBlank));edit=null},enabled=!busy) {Text("Salvar respostas")}},dismissButton={TextButton(onClick={edit=null}) {Text("Cancelar")}})
}

@Composable internal fun AnkiBrowser(onDownload: (String,String,String?)->Unit) {
    val context=LocalContext.current
    var page by rememberSaveable {mutableStateOf("https://ankiweb.net/shared/decks")}
    var error by remember {mutableStateOf<String?>(null)}
    fun external() {runCatching {context.startActivity(Intent(Intent.ACTION_VIEW,page.toUri()))}}
    Column(Modifier.fillMaxSize().padding(horizontal=12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Text("Catálogo público AnkiWeb",style=MaterialTheme.typography.titleLarge)
        Text("Escolha um baralho e toque em Download. O conteúdo público é de terceiros.",color=Muted)
        error?.let {Text(it,color=MaterialTheme.colorScheme.error)}
        TextButton(onClick={external()}) {Text("Abrir no navegador")}
        AndroidView(modifier=Modifier.weight(1f),factory={ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled=true
                settings.domStorageEnabled=true
                settings.allowFileAccess=false;settings.allowContentAccess=false
                settings.mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW
                settings.setGeolocationEnabled(false)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this,false)
                webViewClient=object: WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView,request: WebResourceRequest): Boolean {
                        val url=request.url.toString()
                        if(AnkiNetworkPolicy.allowed(url)) return false
                        if(request.isForMainFrame && request.hasGesture() && request.url.scheme=="https") runCatching {ctx.startActivity(Intent(Intent.ACTION_VIEW,request.url))}
                        return true
                    }
                    override fun onPageFinished(view: WebView,url: String) {if(AnkiNetworkPolicy.allowed(url)) page=url}
                    override fun onReceivedSslError(view: WebView,handler: SslErrorHandler,e: android.net.http.SslError) {handler.cancel();error="Não foi possível confirmar a conexão segura com o AnkiWeb. Tente novamente mais tarde."}
                    override fun onReceivedError(view: WebView,request: WebResourceRequest,e: WebResourceError) {if(request.isForMainFrame) error="Não foi possível carregar o AnkiWeb. Verifique a conexão ou use o navegador."}
                }
                setDownloadListener { url,ua,_,_,_ -> onDownload(url,ua,CookieManager.getInstance().getCookie(url)) }
                loadUrl(page)
            }
        },onRelease={it.stopLoading();it.destroy()})
    }
}

internal fun localAsset(root: File,path: String): File? = runCatching {
    val directory=File(root,"anki").canonicalFile
    File(root,path).canonicalFile.takeIf {it.path.startsWith(directory.path+File.separator) && it.isFile}
}.getOrNull()

/** Staged names are generated by the importer, never paths into published/private storage. */
internal fun localPreviewAsset(root: File,path: String): File? = runCatching {
    val directory=root.canonicalFile
    File(directory,path).canonicalFile.takeIf {File(path).name==path && it.parentFile==directory && it.isFile}
}.getOrNull()

@Composable internal fun LocalMedia(media: List<StudyMedia>, root: File? = null) {
    val context=LocalContext.current
    val owner=LocalLifecycleOwner.current
    var player by remember {mutableStateOf<MediaPlayer?>(null)}
    var error by remember(media) {mutableStateOf<String?>(null)}
    DisposableEffect(media,owner) {
        val observer=LifecycleEventObserver {_,e -> if(e==Lifecycle.Event.ON_STOP) {player?.release();player=null}}
        owner.lifecycle.addObserver(observer)
        onDispose {owner.lifecycle.removeObserver(observer);player?.release();player=null}
    }
    media.forEach { asset ->
        val file=remember(asset.path,root) {if(root==null) localAsset(context.filesDir,asset.path) else localPreviewAsset(root,asset.path)}
        if(file==null) Text("Mídia local indisponível.",color=Muted)
        else if(asset.kind=="image") {
            val bitmap by produceState<android.graphics.Bitmap?>(null,file) {
                value=withContext(Dispatchers.IO) {runCatching {
                    val bounds=BitmapFactory.Options().apply {inJustDecodeBounds=true};BitmapFactory.decodeFile(file.path,bounds)
                    val scale=(maxOf(bounds.outWidth,bounds.outHeight)/1200).coerceAtLeast(1)
                    BitmapFactory.decodeFile(file.path,BitmapFactory.Options().apply {inSampleSize=Integer.highestOneBit(scale)})
                }.getOrNull()}
            }
            bitmap?.let {Image(it.asImageBitmap(),contentDescription="Imagem do card",modifier=Modifier.fillMaxWidth().heightIn(max=260.dp))}
        } else OutlinedButton(onClick={
            player?.release();player=null
            try {
                val audio=MediaPlayer();player=audio
                audio.setDataSource(file.path)
                audio.setOnPreparedListener {it.start()}
                audio.setOnCompletionListener {it.release();if(player===it) player=null}
                audio.setOnErrorListener {p,_,_ -> p.release();if(player===p) player=null;error="Áudio incompatível.";true}
                audio.prepareAsync()
            } catch(_: Exception) {player?.release();player=null;error="Não foi possível reproduzir o áudio local."}
        }) {Text("Reproduzir áudio do card")}
    }
    if(player!=null) TextButton(onClick={player?.release();player=null}) {Text("Parar áudio")}
    error?.let {Text(it,color=Muted)}
}
