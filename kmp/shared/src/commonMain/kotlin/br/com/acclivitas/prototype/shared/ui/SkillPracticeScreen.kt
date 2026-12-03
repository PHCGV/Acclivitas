package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import br.com.acclivitas.prototype.shared.data.*
import br.com.pausa.core.LexicalHint
import kotlinx.coroutines.launch

@Composable
internal fun SkillPracticeScreen(repository: LearningEvidenceRepository, contextKey: String, today: String, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var plans by remember(contextKey) { mutableStateOf<List<AvailableSkill>>(emptyList()) }
    var summaries by remember(contextKey) { mutableStateOf<List<SkillEvidence>>(emptyList()) }
    var selected by remember(contextKey) { mutableStateOf<AvailableSkill?>(null) }
    var savedAttemptId by rememberSaveable(contextKey) { mutableStateOf<String?>(null) }
    var current by remember(contextKey) { mutableStateOf<PracticeAttempt?>(null) }
    var choice by remember(contextKey) { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var chooseWord by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf<Pair<String,String>?>(null) }
    suspend fun refresh() { plans=repository.available();summaries=repository.summaries() }
    fun command(action: suspend () -> Unit) {
        if(busy) return
        busy=true
        scope.launch { try {action();error=null} catch(c:kotlinx.coroutines.CancellationException){throw c}
            catch(e:Exception){error=e.message ?: "Não foi possível continuar. Tente novamente."} finally {busy=false} }
    }
    LaunchedEffect(contextKey) {
        try { refresh(); savedAttemptId?.let { current=repository.resume(it);choice=current?.choice } }
        catch(c:kotlinx.coroutines.CancellationException){throw c}
        catch(e:Exception){error=e.message}
    }
    fun back() { if(current!=null || selected!=null){current=null;savedAttemptId=null;selected=null;choice=null;command{refresh()}} else onBack() }
    SystemBackHandler(enabled=!busy && panel==null && !chooseWord,onBack=::back)
    fun start(skill: String, mode: PracticeMode) { command {
        val next=repository.begin(skill,mode)
        refresh();current=next;savedAttemptId=next.id;choice=next.choice;selected=null
    } }
    fun consult(hint: LexicalHint) { current?.let { a -> command {
        val text=repository.practiceHelp(a.id,LearningHelp.WORD,hint.id)
        if(a.correct==null) current=repository.begin(a.plan.id,a.mode)
        chooseWord=false;panel=hint.surface to text
    } } }
    val a=current
    key(contextKey,a?.id,selected?.plan?.id) {
    StudyBlueSurfaceScaffold(actionError=error,onRetryActionError=null,onDismissActionError={error=null},topContent={
        BackIconButton(onClick=::back,tint=LocalAcclivitasTokens.current.studyOnBlue)
        Text(a?.plan?.title ?: selected?.plan?.title ?: "Minhas habilidades",style=MaterialTheme.typography.headlineLarge,
            color=LocalAcclivitasTokens.current.studyOnBlue)
        Text("Aprender · aplicar · revisar",color=LocalAcclivitasTokens.current.studyBlueSoft)
    },bottomContent={
        Text("Prática de aprendizagem · sem nota ou bônus",style=MaterialTheme.typography.labelLarge)
        if(busy) LinearProgressIndicator(modifier=Modifier.fillMaxWidth())
        when {
            a!=null -> {
                Text(when(a.mode){PracticeMode.GUIDED->"Praticar com ajuda";PracticeMode.RESERVED->"Tentativa sem consulta";PracticeMode.REVIEW->"Revisar em outra situação";else->"Aplicar em uma situação nova"},style=MaterialTheme.typography.titleMedium)
                if(!a.novel) Text("Revisão de uma situação já vista; não conta como aplicação inédita.",style=MaterialTheme.typography.bodySmall)
                if(a.mode==PracticeMode.GUIDED) Text(a.plan.teaching,fontFamily=curriculumFontFor(a.plan.teaching))
                ConsultableText(a.item,"prompt",a.item.prompt,!busy && a.mode!=PracticeMode.RESERVED,::consult)
                a.item.options.forEachIndexed {index,text ->
                    OutlinedButton(onClick={choice=index;command{current=repository.saveChoice(a.id,index)}},enabled=!busy && a.correct==null,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {
                        Text(if(choice==index) "✓ $text" else text,fontFamily=curriculumFontFor(text))
                    }
                }
                if(a.mode!=PracticeMode.RESERVED || a.correct!=null) {
                    TextButton(onClick={chooseWord=true},enabled=!busy){Text("Consultar palavra")}
                    TextButton(onClick={command {
                        val text=repository.practiceHelp(a.id,LearningHelp.EXPLANATION)
                        panel="Explicação" to text
                        if(a.correct==null) current=repository.begin(a.plan.id,a.mode)
                    }},enabled=!busy){Text("Rever explicação")}
                } else {
                    Text("Nesta tentativa, a consulta fica disponível após a resposta.")
                    TextButton(onClick={start(a.plan.id,PracticeMode.GUIDED)},enabled=!busy){Text("Ir para prática com ajuda")}
                }
                if(a.correct!=null) {
                    Text(if(a.correct==true) "Correto" else "Vamos revisar esta pista",style=MaterialTheme.typography.titleMedium)
                    Text(a.variant.feedback,fontFamily=curriculumFontFor(a.variant.feedback))
                    Text(if(a.assisted) "Tentativa com ajuda" else "Tentativa sem consulta")
                    a.due?.let{Text("Revisão prevista: $it")}
                    Button(onClick={start(a.plan.id,PracticeMode.APPLICATION)},enabled=!busy){Text("Tentar outra situação")}
                } else Button(onClick={command {current=repository.answer(a.id,checkNotNull(choice));refresh()}},enabled=!busy && choice!=null,
                    modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text("Conferir aplicação")}
            }
            selected!=null -> {
                val p=selected!!.plan
                Text("Aprender",style=MaterialTheme.typography.titleMedium)
                Text(p.teaching,fontFamily=curriculumFontFor(p.teaching))
                p.examples.forEach{Text(it.joinToString(" — "),fontFamily=curriculumFontFor(it.joinToString()))}
                Button(onClick={start(p.id,PracticeMode.GUIDED)},enabled=!busy,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text("Praticar com ajuda")}
                OutlinedButton(onClick={start(p.id,PracticeMode.APPLICATION)},enabled=!busy,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text("Aplicar sem ajuda")}
                Text("Você pode consultar durante a aplicação; a tentativa será registrada com ajuda.",style=MaterialTheme.typography.bodySmall)
            }
            else -> {
                if(plans.isEmpty()) Text("Ainda não há piloto de habilidades neste idioma e nível.")
                Text("Resultados por habilidade",style=MaterialTheme.typography.titleMedium)
                plans.forEach {p ->
                    val s=summaries.firstOrNull{it.skillId==p.plan.id}
                    Surface(color=LocalAcclivitasTokens.current.soft,shape=MaterialTheme.shapes.medium,modifier=Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Text(p.plan.title,style=MaterialTheme.typography.titleMedium)
                            if(s==null || s.offered==0) Text("Sem evidência de aplicação")
                            else {
                                Text("Acertos de aplicação inédita sem ajuda: ${s.independentCorrect} · Tentativas com ajuda: ${s.assisted}")
                                Text("${s.offered} atividades oferecidas · ${s.incorrect} respostas incorretas · ${s.pending} pendentes")
                                Text("${s.reviewCorrect} acertos de revisão sem ajuda · ${s.repeatedCorrect} acertos em situações repetidas")
                                if(s.guided>0) Text("${s.guided} atividades da trilha; não comprovam aplicação em situação nova.")
                            }
                            if(s!=null && s.legacyUnknown>0) Text("${s.legacyUnknown} respostas anteriores sem registro de ajuda")
                            s?.due?.let{Text(if(it<=today) "Revisão disponível · $it" else "Revisão prevista · $it")}
                            Button(onClick={selected=p},enabled=!busy,modifier=Modifier.semantics{contentDescription="Aprender e praticar: ${p.plan.title}"}){Text("Aprender e praticar")}
                            OutlinedButton(onClick={start(p.plan.id,PracticeMode.REVIEW)},enabled=!busy){Text("Revisar em outra situação")}
                            TextButton(onClick={start(p.plan.id,PracticeMode.RESERVED)},enabled=!busy){Text("Treinar sem consulta")}
                        }
                    }
                }
                Text("Evidências de prática; não certificam proficiência. Conteúdo em revisão editorial.",style=MaterialTheme.typography.bodySmall)
            }
        }
    },footerContent={ TextButton(onClick=::back,enabled=!busy){Text(if(current!=null || selected!=null) "Voltar às habilidades" else "Voltar à trilha")} })
    }
    if(chooseWord && a!=null) WordChooser(a.item,::consult){chooseWord=false}
    panel?.let{(word,text)->TranslationPanel(word,text){panel=null}}
}
