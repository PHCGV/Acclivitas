package br.com.pausa.ui

import br.com.pausa.R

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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable internal fun DeckLibrary(state: StudySnapshot, onFile: (android.net.Uri)->Unit,onSearch: ()->Unit,onDeck: (String)->Unit) = Page {
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(onFile) }
    Eyebrow(appString(R.string.label_your_study_materials),Teal)
    Text(appString(R.string.label_my_decks),style=MaterialTheme.typography.headlineLarge)
    Text(appString(R.string.label_import_an_anki_apkg_package_or_choose),color=Muted)
    Button(onClick={picker.launch(arrayOf("*/*"))},modifier=Modifier.fillMaxWidth()) { Text(appString(R.string.label_import_anki_file_apkg)) }
    OutlinedButton(onClick=onSearch,modifier=Modifier.fillMaxWidth()) { Text(appString(R.string.label_search_ankiweb)) }
    Text(appString(R.string.label_decks_belong_to_the_current_time_mode),color=Muted)
    if(state.decks.isEmpty()) EmptyMessage(appString(R.string.label_add_your_first_deck),appString(R.string.label_import_a_file_or_browse_the_catalog))
    state.decks.forEach { deck -> Panel {
        Text(deck.name,style=MaterialTheme.typography.titleLarge)
        Text("${deck.cardCount} cards • ${deck.verifiedCount} com resposta verificável")
        Text(if(deck.evaluation=="SELF") appString(R.string.label_self_assessment_self_reported_result) else appString(R.string.label_verifiable_answer),color=Teal)
        Button(onClick={onDeck(deck.id)}) { Text(appString(R.string.label_open_deck)) }
    } }
}

@Composable internal fun ImportScreen(status: ImportStatus,busy: Boolean,onConfirm: (EvaluationMode,String?,String?)->Unit,onCancel: ()->Unit,onBrowser: ()->Unit) = Page {
    Liva(if(status.preview!=null) LivaExpression.GUIDE else LivaExpression.THINK,eventKey="import:${status.preview?.sourceKey}:${status.running}:${status.error}")
    Text(appString(R.string.label_import_deck),style=MaterialTheme.typography.headlineLarge)
    if(status.running) {
        Text(appNotice(status.stage))
        if(status.total!=null && status.total>0) LinearProgressIndicator(progress={(status.bytes.toFloat()/status.total).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth()) else if(LocalReducedMotion.current) Text(appString(R.string.label_in_progress),color=Muted) else LinearProgressIndicator(modifier=Modifier.fillMaxWidth())
        Text("${status.bytes/1024} KiB${status.total?.let { " de ${it/1024} KiB" }.orEmpty()}")
    }
    status.error?.let {
        Text(appNotice(it),color=MaterialTheme.colorScheme.error)
        Text(appString(R.string.label_try_again_or_download_the_file_in))
        OutlinedButton(onClick=onBrowser) { Text(appString(R.string.label_open_ankiweb_in_browser)) }
    }
    val preview=status.preview
    if(preview!=null) {
        var mode by rememberSaveable(preview.sourceKey) { mutableStateOf<String?>(null) }
        var answerField by rememberSaveable(preview.sourceKey) { mutableStateOf<String?>(null) }
        var frontField by rememberSaveable(preview.sourceKey) { mutableStateOf<String?>(null) }
        val fields=remember(preview) { preview.cards.flatMap { it.fields.keys }.distinct() }
        Text(preview.name,style=MaterialTheme.typography.titleLarge)
        Text("${preview.cards.size} cards • ${preview.media.size} arquivos de mídia encontrados")
        Text(appString(R.string.label_this_deck_works_offline_after_import),color=Teal)
        preview.warnings.forEach { Text("• $it",color=MaterialTheme.colorScheme.error) }
        Text(appString(R.string.label_choose_how_to_study_before_confirming))
        EvaluationMode.entries.forEach { value ->
            FilterChip(selected=mode==value.name,onClick={mode=value.name},enabled=!busy,label={Text(if(value==EvaluationMode.VERIFIED) appString(R.string.label_verifiable_answer) else appString(R.string.label_self_assessment))})
        }
        if(mode=="VERIFIED") {
            FieldPicker(appString(R.string.label_front_field),fields,frontField,!busy) {frontField=it}
            FieldPicker(appString(R.string.label_answer_field),fields,answerField,!busy) {answerField=it}
            Text(appString(R.string.label_sessions_with_verified_answers_skip_cards_that),color=Muted)
        }
        val examples by key(preview,mode,answerField,frontField) {
            produceState<List<StudyItem>?>(null) {
                value=withContext(Dispatchers.IO) {preview.items(if(mode=="SELF") EvaluationMode.SELF else EvaluationMode.VERIFIED,answerField,frontField,limit=3)}
            }
        }
        examples?.let { items ->
            Text("Prévia: ${items.count { it.accepted.isNotEmpty() }} de ${items.size} exemplos com resposta verificável")
            items.take(3).forEach { item -> Panel { Text(item.prompt);HorizontalDivider();Text(item.reference);LocalMedia(item.media,preview.folder) } }
        } ?: Text(appString(R.string.label_preparing_examples),color=Muted)
        Text(appString(R.string.label_cards_cannot_run_javascript_advanced_templates_may),color=Muted)
        Button(onClick={onConfirm(EvaluationMode.valueOf(requireNotNull(mode)),answerField,frontField)},enabled=mode!=null && examples!=null && !busy,modifier=Modifier.fillMaxWidth()) { Text(if(busy) "Salvando…" else appString(R.string.label_confirm_import)) }
    }
    if(!status.running && preview==null && status.error==null) Text(status.stage.ifBlank { appString(R.string.label_choose_an_apkg_file_from_my_decks) })
    TextButton(onClick=onCancel,enabled=!busy) { Text(if(status.running || preview!=null) appString(R.string.label_cancel_import) else appString(R.string.label_back_to_decks)) }
}

@Composable private fun FieldPicker(label: String,fields: List<String>,value: String?,enabled: Boolean,onValue: (String?)->Unit) {
    var expanded by remember {mutableStateOf(false)}
    Box {
        OutlinedButton(onClick={expanded=true},enabled=enabled) {Text("$label: ${value ?: "Modelo do card"}")}
        DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
            DropdownMenuItem(text={Text(appString(R.string.label_card_template))},onClick={onValue(null);expanded=false})
            fields.forEach { field -> DropdownMenuItem(text={Text(field)},onClick={onValue(field);expanded=false}) }
        }
    }
}

@Composable internal fun DeckScreen(deck: DeckEntity,cards: List<ImportedCardEntity>,state: StudySnapshot,busy: Boolean,
    onMode: (EvaluationMode)->Unit,onStudy: ()->Unit,onAnswers: (String,List<String>)->Unit) {
    var search by rememberSaveable(deck.id) {mutableStateOf("")}
    var edit by rememberSaveable(deck.id) {mutableStateOf<String?>(null)}
    var variants by rememberSaveable(deck.id,edit) {mutableStateOf("")}
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        item {
            Text(deck.name,style=MaterialTheme.typography.headlineLarge)
            Text("${deck.cardCount} cards • ${deck.verifiedCount} verificáveis",color=Muted)
            EvaluationMode.entries.forEach { mode -> FilterChip(selected=deck.evaluation==mode.name,onClick={onMode(mode)},enabled=!busy,label={Text(if(mode==EvaluationMode.SELF) appString(R.string.label_self_assessment) else appString(R.string.label_verifiable_answer))}) }
            Text(appString(R.string.label_existing_sessions_retain_their_original_mode_and),color=Muted)
            val p=state.progress.filter { it.questionId.startsWith("deck:${deck.id}:") }
            Text("${p.sumOf { it.declaredCorrect }}/${p.sumOf { it.declaredSeen }} lembrei declarados • ${p.sumOf { it.correct-it.declaredCorrect }}/${p.sumOf { it.seen-it.declaredSeen }} respostas verificadas")
            Button(onClick=onStudy,enabled=!busy) {Text(appString(R.string.label_study_this_deck))}
            val count=if(deck.evaluation=="SELF") deck.cardCount else deck.verifiedCount
            if(count<5) Text(appString(R.string.label_fewer_than_five_usable_cards_free_practice),color=Muted)
            OutlinedTextField(value=search,onValueChange={search=it},label={Text(appString(R.string.label_search_cards))},modifier=Modifier.fillMaxWidth())
        }
        items(cards.filter {search.isBlank() || it.itemJson.contains(search,true)},key={it.id}) { card ->
            val item=remember(card.itemJson) {StudyCodec.readItems(card.itemJson).first()}
            Panel {
                Text(item.prompt)
                LocalMedia(item.media.filter {it.side=="front"})
                Text("Verso: ${item.reference}")
                LocalMedia(item.media.filter {it.side=="back"})
                TextButton(onClick={edit=card.id;variants=item.accepted.joinToString("\n")},enabled=!busy) {Text(appString(R.string.label_edit_accepted_answers))}
            }
        }
        item {Spacer(Modifier.height(20.dp))}
    }
    if(edit!=null) AlertDialog(onDismissRequest={edit=null},title={Text(appString(R.string.label_verifiable_answers))},text={
        Column {
            Text(appString(R.string.label_enter_one_accepted_variant_per_line_leave))
            OutlinedTextField(value=variants,onValueChange={variants=it.take(30_000)},label={Text(appString(R.string.label_accepted_variants))})
        }
    },confirmButton={TextButton(onClick={onAnswers(requireNotNull(edit),variants.lines().map(String::trim).filter(String::isNotBlank));edit=null},enabled=!busy) {Text(appString(R.string.label_save_answers))}},dismissButton={TextButton(onClick={edit=null}) {Text(appString(R.string.ui_cancel))}})
}

@Composable internal fun AnkiBrowser(onDownload: (String,String,String?)->Unit) {
    val context=LocalContext.current
    var page by rememberSaveable {mutableStateOf("https://ankiweb.net/shared/decks")}
    var error by remember {mutableStateOf<String?>(null)}
    fun external() {runCatching {context.startActivity(Intent(Intent.ACTION_VIEW,page.toUri()))}}
    Column(Modifier.fillMaxSize().padding(horizontal=12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Text(appString(R.string.label_ankiweb_public_catalog),style=MaterialTheme.typography.titleLarge)
        Text(appString(R.string.label_choose_a_deck_and_tap_download_public),color=Muted)
        error?.let {Text(appNotice(it),color=MaterialTheme.colorScheme.error)}
        TextButton(onClick={external()}) {Text(appString(R.string.label_open_in_browser))}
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
    val unsupportedAudio = appString(R.string.label_unsupported_audio)
    val playbackError = appString(R.string.label_could_not_play_local_audio)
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
        if(file==null) Text(appString(R.string.label_local_media_unavailable),color=Muted)
        else if(asset.kind=="image") {
            val bitmap by produceState<android.graphics.Bitmap?>(null,file) {
                value=withContext(Dispatchers.IO) {runCatching {
                    val bounds=BitmapFactory.Options().apply {inJustDecodeBounds=true};BitmapFactory.decodeFile(file.path,bounds)
                    val scale=(maxOf(bounds.outWidth,bounds.outHeight)/1200).coerceAtLeast(1)
                    BitmapFactory.decodeFile(file.path,BitmapFactory.Options().apply {inSampleSize=Integer.highestOneBit(scale)})
                }.getOrNull()}
            }
            bitmap?.let {Image(it.asImageBitmap(),contentDescription=appString(R.string.label_card_image),modifier=Modifier.fillMaxWidth().heightIn(max=260.dp))}
        } else OutlinedButton(onClick={
            player?.release();player=null
            try {
                val audio=MediaPlayer();player=audio
                audio.setDataSource(file.path)
                audio.setOnPreparedListener {it.start()}
                audio.setOnCompletionListener {it.release();if(player===it) player=null}
                audio.setOnErrorListener {p,_,_ -> p.release();if(player===p) player=null;error=unsupportedAudio;true}
                audio.prepareAsync()
            } catch(_: Exception) {player?.release();player=null;error=playbackError}
        }) {Text(appString(R.string.label_play_card_audio))}
    }
    if(player!=null) TextButton(onClick={player?.release();player=null}) {Text(appString(R.string.label_stop_audio))}
    error?.let {Text(it,color=Muted)}
}
