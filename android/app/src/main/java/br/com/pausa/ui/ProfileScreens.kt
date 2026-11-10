package br.com.pausa.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.pausa.data.*
import br.com.pausa.core.StudyLanguage
import br.com.pausa.core.StudyCourse
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable internal fun WelcomeScreen(state: StudySnapshot,busy:Boolean,onLevel:(String)->Unit,onStudy:()->Unit,onControl:()->Unit,onLanguage:(String)->Unit = {},onEnglishCourse:(String)->Unit = {}) = ConversationPage(hero={
    Column(Modifier.fillMaxWidth().background(BrandBlue).padding(22.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
        BrandLine()
        ConversationArt(state.language,welcome=true,eventKey="welcome")
        Text("Uma pausa.\nUm novo começo.",fontFamily=DisplayFont,fontSize=40.sp,lineHeight=42.sp,fontWeight=FontWeight.Bold,color=Color.White)
        Text("Aprenda inglês ou espanhol.\nFaça seu tempo render descobertas.",color=Color.White.copy(alpha=.9f))
    }
}) {
    Eyebrow("Por onde começar?",Blue)
    CourseLanguages(state.language,busy,onLanguage)
    Button(onClick=onStudy,enabled=!busy,modifier=Modifier.fillMaxWidth().heightIn(min=54.dp)) {Text("Começar a estudar sem monitor")}
    Text("Sem conta. No seu ritmo.",color=Muted)
    Text("Você pode trocar o nível depois, sem apagar o progresso.",color=Muted)
    LevelPicker(state.courseState.level,busy,onLevel,state.language,state.courseId)
    EnglishCoursePicker(state,busy,onEnglishCourse)
    OutlinedButton(onClick=onControl,enabled=!busy,modifier=Modifier.fillMaxWidth()) {Text("Escolher apps e configurar controle")}
    Text("A acessibilidade é opcional e depende da sua autorização manual no Android.",color=Muted)
}

@Composable internal fun LevelPicker(level:String,busy:Boolean,onLevel:(String)->Unit,language:String="en",courseId:String=StudyCourse.selected(language),compact:Boolean=false) {
    FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        StudyCourse.from(courseId).levels.forEach { value ->
            FilterChip(selected=level==value,onClick={onLevel(value)},enabled=!busy,label={Text(if(compact) value else "Começar em $value")},modifier=Modifier.semantics {contentDescription="Começar em $value"})
        }
    }
}

@Composable internal fun ProfileScreen(page:String,state:StudySnapshot,course:CourseBank,busy:Boolean,onPage:(String)->Unit,
    onIdentity:(String,String)->Unit,onPreferences:(String,Boolean,Boolean,Boolean)->Unit,onLevel:(String)->Unit,
    onExperience:(String,Boolean)->Unit,onClear:()->Unit,onAttempt:(String)->Unit,
    onLanguage:(String)->Unit = {},onProduction:(String)->Unit = {},onEnglishCourse:(String)->Unit = {}) = Page {
    val settings=state.settings
    val stats=remember(state.attempts,state.completions,java.time.LocalDate.now()) {practiceStats(state.attempts,state.completions)}
    if(page!="profile") TextButton(onClick={onPage("profile")}) {Text("‹ Voltar ao perfil")}
    when(page) {
        "identity" -> {
            Text("Um pouco de você.",style=MaterialTheme.typography.headlineLarge)
            Text("Seu nome e avatar ficam somente neste aparelho.",color=Muted)
            var name by rememberSaveable(settings.displayName) {mutableStateOf(settings.displayName)}
            var avatar by rememberSaveable(settings.avatar) {mutableStateOf(settings.avatar)}
            val names=listOf("wave" to "Receptiva","think" to "Atenta","celebrate" to "Celebração")
            names.forEach { (value,label) ->
                Surface(onClick={avatar=value},shape=MaterialTheme.shapes.medium,color=if(avatar==value) BlueSoft else MaterialTheme.colorScheme.surface,
                    border=BorderStroke(if(avatar==value) 2.dp else 1.dp,if(avatar==value) Blue else MaterialTheme.colorScheme.outline),
                    modifier=Modifier.fillMaxWidth(),enabled=!busy) {
                    Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                        Liva(avatarPose(value),Modifier.size(64.dp),animate=false)
                        RadioButton(selected=avatar==value,onClick=null)
                        Text(label)
                    }
                }
            }
            OutlinedTextField(value=name,onValueChange={name=it.take(40)},enabled=!busy,label={Text("Seu nome neste aparelho")},
                supportingText={Text("Opcional · até 40 caracteres")},modifier=Modifier.fillMaxWidth())
            Button(onClick={onIdentity(name,avatar)},enabled=!busy,modifier=Modifier.fillMaxWidth()) {Text("Salvar personalização")}
        }
        "goals", "preferences" -> {
            var goal by rememberSaveable(settings.goal) {mutableStateOf(settings.goal)}
            var reduced by rememberSaveable(settings.reduceMotion) {mutableStateOf(settings.reduceMotion)}
            var listening by rememberSaveable(settings.offerListening) {mutableStateOf(settings.offerListening)}
            var speaking by rememberSaveable(settings.offerSpeaking) {mutableStateOf(settings.offerSpeaking)}
            Text(if(page=="goals") "Um objetivo que cabe no dia." else "Aprender do seu jeito.",style=MaterialTheme.typography.headlineLarge)
            if(page=="goals") {
                listOf("DAILY" to "Uma sessão por dia","REVIEW_WEEK" to "Revisar três dias por semana","UNIT_WEEK" to "Concluir uma unidade por semana").forEach { (value,label) ->
                    Row(Modifier.fillMaxWidth().selectable(goal==value,enabled=!busy,role=Role.RadioButton,onClick={goal=value}).padding(12.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        RadioButton(selected=goal==value,onClick=null);Text(label,Modifier.padding(start=8.dp))
                    }
                }
                Text("Uma sessão conta ao concluir cinco atividades, independentemente da nota. A semana vai de segunda a domingo. Seu objetivo não altera bônus nem limites.",color=Muted)
            } else {
                Text("Nível do curso",style=MaterialTheme.typography.titleLarge)
                LanguagePicker(state.language,busy,onLanguage)
        EnglishCoursePicker(state,busy,onEnglishCourse)
        LevelPicker(state.courseState.level,busy,onLevel,state.language,state.courseId)
                PreferenceToggle("Oferecer atividades de escuta",listening,!busy) {listening=it}
                PreferenceToggle("Oferecer repetição com transcrição",speaking,!busy) {speaking=it}
                PreferenceToggle("Reduzir animações no aplicativo",reduced,!busy) {reduced=it}
                Text("Sem microfone, atividades de fala são trocadas por lacunas. A escuta tem alternativa escrita. A fala usa reconhecimento local, sem nota fonética de pronúncia.",color=Muted)
                Text("Animações desativadas no Android também são respeitadas. As expressões continuam visíveis.",color=Muted)
            }
            Button(onClick={onPreferences(goal,reduced,listening,speaking)},enabled=!busy,modifier=Modifier.fillMaxWidth()) {Text(if(page=="goals") "Salvar objetivo" else "Salvar preferências")}
        }
        "appearance" -> {
            var theme by rememberSaveable(settings.themeMode) {mutableStateOf(settings.themeMode)}
            var sounds by rememberSaveable(settings.soundEffects) {mutableStateOf(settings.soundEffects)}
            Text("Aparência e sons",style=MaterialTheme.typography.headlineLarge)
            Text("Escolha o que fica mais confortável para você.",color=Muted)
            listOf("SYSTEM" to "Usar tema do sistema","LIGHT" to "Modo claro","DARK" to "Modo escuro").forEach {(value,label)->
                Row(Modifier.fillMaxWidth().selectable(theme==value,enabled=!busy,role=Role.RadioButton,onClick={theme=value}).padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                    RadioButton(selected=theme==value,onClick=null);Text(label,Modifier.padding(start=8.dp))
                }
            }
            PreferenceToggle("Efeitos sonoros",sounds,!busy) {sounds=it}
            Text("Cliques, avanço e resultados usam sons breves. O silêncio, o Não perturbe e o volume do Android são respeitados. Os efeitos não tocam durante gravação ou escuta.",color=Muted)
            Button(onClick={onExperience(theme,sounds)},enabled=!busy,modifier=Modifier.fillMaxWidth()) {Text("Salvar aparência e sons")}
        }
        "privacy" -> {
            Text("Seu estudo fica com você.",style=MaterialTheme.typography.headlineLarge)
            Panel {
                Text("Offline e sem conta",style=MaterialTheme.typography.titleLarge)
                Text("Curso, revisões, baralhos e personalização ficam no armazenamento privado deste aparelho. Não há sincronização online.")
                Text("A acessibilidade recebe troca de aplicativo e não solicita o conteúdo das janelas. Você pode desativá-la a qualquer momento.")
                Text("Escuta usa voz local. A gravação só começa após sua ação e permissão; o aplicativo não envia nem salva o áudio.")
                Text("Buscar e baixar baralhos conecta ao AnkiWeb, que segue suas próprias condições. Após importar, o estudo funciona offline.")
            }
            OutlinedButton(onClick={onPage("wizard")},modifier=Modifier.fillMaxWidth()) {Text("Ver configuração de acessibilidade")}
            TextButton(onClick=onClear,enabled=!busy) {Text("Apagar meus dados locais",color=ErrorInk)}
        }
        "history" -> {
            Text("Aprender também é poder voltar.",style=MaterialTheme.typography.headlineLarge)
            ModeLabel(state)
            Panel {
                Text("${stats.verifiedCorrect}/${stats.verifiedTotal} respostas verificadas corretas",fontWeight=FontWeight.Bold)
                Text("${stats.declaredRemembered}/${stats.declaredTotal} lembranças declaradas",color=Muted)
                Text("Resultados de naturezas diferentes; não formam uma precisão geral.",color=Muted)
            }
            val completed=state.attempts.filter {it.completedAt!=null}
            if(completed.isEmpty()) EmptyMessage("Seu histórico começa com a primeira sessão.","As respostas e explicações concluídas aparecerão aqui.")
            completed.forEach { attempt -> Panel {
                Text("${attempt.courseId?.let {StudyCourse.from(it).label + " · "}.orEmpty()}${attempt.language?.let {StudyLanguage.from(it).label} ?: "Baralho"} · " + (course.lesson(attempt.sourceId.orEmpty())?.let {"${it.unit.title} · ${it.title}"} ?: if(attempt.source=="DECK") "Estudo de baralho" else "Revisão de ${attempt.language?.let {StudyLanguage.from(it).label.lowercase()} ?: "idioma"}"),style=MaterialTheme.typography.titleMedium)
                Text(SimpleDateFormat("dd/MM/yyyy · HH:mm",Locale.forLanguageTag("pt-BR")).format(Date(attempt.createdAt)),color=Muted)
                Text("${attempt.correct}/${attempt.questionIds.size} · ${if(attempt.evaluation=="SELF") "declaradas por você" else "verificadas"}")
                Text(if(attempt.grantedMs>0) "+${formatTime(attempt.grantedMs)} conquistados" else attempt.bonusReason ?: "Sem bônus nesta sessão.",color=Muted)
                TextButton(onClick={onAttempt(attempt.id)}) {Text("Reler respostas e explicações")}
            } }
            state.applications.forEach { record ->
                TextButton(onClick={onProduction(record.id)}) {Text("${StudyLanguage.from(record.language).label} · ${StudyCourse.from(record.courseId).label} · Produção · ${ApplicationTask.read(record.taskJson).title} · autoavaliação")}
            }
        }
        else -> {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Liva(avatarPose(settings.avatar),Modifier.size(82.dp),animate=false)
                Column(Modifier.weight(1f)) {
                    Eyebrow("Seu espaço",Blue)
                    Text(settings.displayName.ifBlank {"Seu perfil"},style=MaterialTheme.typography.headlineLarge)
                    Text("Neste aparelho · sem conta",color=Muted)
                }
            }
            OutlinedButton(onClick={onPage("identity")},modifier=Modifier.fillMaxWidth()) {Text("Personalizar avatar e nome")}
            ModeLabel(state)
            Panel {
                Text("${stats.daysThisWeek} dias de prática nesta semana",style=MaterialTheme.typography.titleMedium)
                Text("${state.completions.count {course.lesson(it.lessonId)?.checkpoint==true}} unidades concluídas")
                Text("${formatTime(stats.earnedTodayMs)} conquistados hoje")
            }
            Panel {
                Eyebrow("Seu objetivo",Blue)
                Text(when(settings.goal) {"REVIEW_WEEK" -> "${stats.reviewDaysThisWeek}/3 dias de revisão nesta semana"; "UNIT_WEEK" -> "${stats.unitsThisWeek}/1 unidade nesta semana";else -> "${stats.sessionsToday}/1 sessão hoje"},style=MaterialTheme.typography.titleLarge)
                TextButton(onClick={onPage("goals")}) {Text("Ajustar objetivo")}
            }
            ProfileLink("Preferências de aprendizagem","Idioma, nível, escuta, fala e movimento") {onPage("preferences")}
            ProfileLink("Histórico e explicações","Verificadas e declaradas separadas") {onPage("history")}
            ProfileLink("Aparência e sons","Tema claro, escuro ou do sistema") {onPage("appearance")}
            Eyebrow("Controle de tempo",Blue)
            ProfileLink("Modos e horários","Normal e Demonstração são modos de tempo") {onPage("settings")}
            Eyebrow("Seus dados",Blue)
            ProfileLink("Privacidade","Armazenamento local e permissões") {onPage("privacy")}
            Text("Seu ritmo não precisa de comparação.",color=Muted)
        }
    }
}

@Composable private fun PreferenceToggle(label:String,checked:Boolean,enabled:Boolean,onChange:(Boolean)->Unit) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Text(label,Modifier.weight(1f));Switch(checked=checked,onCheckedChange=onChange,enabled=enabled,modifier=Modifier.semantics {contentDescription=label})
    }
}
@Composable internal fun ProfileLink(title:String,description:String,onClick:()->Unit) {
    Surface(onClick=onClick,shape=MaterialTheme.shapes.medium,color=MaterialTheme.colorScheme.surface,modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {Text(title,style=MaterialTheme.typography.titleMedium);Text(description,color=Muted)}
    }
}
@Composable internal fun EmptyMessage(title:String,description:String) {
    Liva(LivaExpression.WAVE,eventKey="empty:$title")
    Text(title,style=MaterialTheme.typography.titleLarge);Text(description,color=Muted)
}
@Composable internal fun ModeLabel(state:StudySnapshot) {Text("Modo ${if(state.current.profile=="DEMO") "Demonstração" else "Normal"} · dados de aprendizagem deste modo",color=Muted,style=MaterialTheme.typography.bodySmall)}
private fun avatarPose(avatar:String)=when(avatar) {"think"->LivaExpression.THINK;"celebrate"->LivaExpression.CELEBRATE;else->LivaExpression.WAVE}

@Composable internal fun LanguagePicker(language:String,busy:Boolean,onLanguage:(String)->Unit) {
    Text("Quero estudar",style=MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        StudyLanguage.entries.forEach { value ->
            FilterChip(selected=language==value.code,onClick={onLanguage(value.code)},enabled=!busy,label={Text(value.label)})
        }
    }
}

@Composable internal fun EnglishCoursePicker(state:StudySnapshot,busy:Boolean,onCourse:(String)->Unit) {
    if(state.language=="en") {
        Column {
            StudyCourse.entries.filter {it.language=="en"}.forEach {course ->
                FilterChip(selected=state.courseId==course.id,onClick={onCourse(course.id)},enabled=!busy,label={Text(course.label)})
            }
        }
    }
}
