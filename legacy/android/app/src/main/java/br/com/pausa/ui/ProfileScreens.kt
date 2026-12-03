package br.com.pausa.ui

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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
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
        Text("Aprenda idiomas.\nFaça seu tempo render descobertas.",color=Color.White.copy(alpha=.9f))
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
    onIdentity:(String,AvatarStyle)->Unit,onPreferences:(String,Boolean,Boolean,Boolean)->Unit,onLevel:(String)->Unit,
    onExperience:(String,Boolean)->Unit,onClear:()->Unit,onAttempt:(String)->Unit,
    onLanguage:(String)->Unit = {},onProduction:(String)->Unit = {},onEnglishCourse:(String)->Unit = {}) = Page {
    val settings=state.settings
    val stats=remember(state.attempts,state.completions,java.time.LocalDate.now()) {practiceStats(state.attempts,state.completions)}
    if(page!="profile") TextButton(onClick={onPage("profile")}) {Text("‹ Voltar ao perfil")}
    when(page) {
        "identity" -> EditProfile(settings, busy, onIdentity)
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
                ProfileAvatar(settings.avatarStyle, Modifier.size(82.dp))
                Column(Modifier.weight(1f)) {
                    Eyebrow("Seu espaço",Blue)
                    Text(settings.displayName.ifBlank {"Seu perfil"},style=MaterialTheme.typography.headlineLarge)
                    Text("Neste aparelho · sem conta",color=Muted)
                }
            }
            OutlinedButton(onClick = { onPage("identity") }, modifier = Modifier.fillMaxWidth()) { Text("Personalizar avatar e nome") }
            val (progress, goal, goalLabel) = goalProgress(settings.goal, stats)
            AdaptiveColumns(first = {
                Panel {
                    Text("Seu objetivo", style = MaterialTheme.typography.titleLarge)
                    Text("$progress/$goal $goalLabel")
                    LearningProgress(progress.toFloat() / goal)
                    TextButton(onClick = { onPage("goals") }) { Text("Ajustar objetivo") }
                }
            }, second = {
                ProfileProgress(state, course)
            })
            StatCard("Sessões concluídas", state.attempts.count { it.completedAt != null }.toString())
            StatCard("Tempo conquistado hoje", formatTime(stats.earnedTodayMs))
            ProfileLink("Histórico e explicações", "Suas sessões e revisões") { onPage("history") }
            ProfileLink("Preferências de aprendizagem", "Idioma, nível, escuta, fala e movimento") { onPage("preferences") }
            ProfileLink("Aparência e sons", "Tema claro, escuro ou do sistema") { onPage("appearance") }
            ProfileLink("Modos e horários", "Controle do tempo nas redes") { onPage("settings") }
            ProfileLink("Privacidade", "Armazenamento local e permissões") { onPage("privacy") }
        }
    }
}

private data class UnitProgress(val completed: Int, val total: Int) {
    val label get() = "$completed de $total unidades"
    val fraction get() = completed.toFloat() / total.coerceAtLeast(1)
}

@Composable private fun ProfileProgress(state: StudySnapshot, bank: CourseBank) = Panel {
    Text("Progresso por idioma", style = MaterialTheme.typography.titleLarge)
    ModeLabel(state)
    val progress = remember(bank, state.completions) {
        val completed = state.completions.map { it.lessonId }.toSet()
        StudyCourse.entries.associateWith { course ->
            course.levels.associateWith { level ->
                val checkpoints = bank.lessons(level, course.language, course.id).filter { it.checkpoint }
                UnitProgress(checkpoints.count { it.id in completed }, checkpoints.size)
            }
        }
    }
    StudyLanguage.entries.forEach { language ->
        var expanded by rememberSaveable(language.code) { mutableStateOf(false) }
        val courses = progress.filterKeys { it.language == language.code }
        Surface(onClick = { expanded = !expanded }, shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth().semantics { stateDescription = if (expanded) "Expandido" else "Recolhido" }) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LanguageFlag(language.code)
                    Text(language.label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Text(if (expanded) "−" else "+", Modifier.clearAndSetSemantics {}, color = Blue)
                }
                courses.forEach { (course, levels) ->
                    val sum = UnitProgress(levels.values.sumOf { it.completed }, levels.values.sumOf { it.total })
                    Text(if (courses.size > 1) "${course.label} · ${sum.label}" else sum.label,
                        color = Muted, style = MaterialTheme.typography.bodySmall)
                    if (sum.total > 0) LearningProgress(sum.fraction)
                }
            }
        }
        if (expanded) courses.forEach { (course, levels) ->
            Column(Modifier.fillMaxWidth().padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (courses.size > 1) Text(course.label, style = MaterialTheme.typography.labelLarge)
                levels.forEach { (level, count) -> Text("$level · ${count.label}", color = Muted) }
            }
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

@Composable internal fun LanguagePicker(language:String,busy:Boolean,onLanguage:(String)->Unit) {
    Text("Quero estudar",style=MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        StudyLanguage.entries.forEach { value ->
                FilterChip(selected=language==value.code,onClick={onLanguage(value.code)},enabled=!busy,
                    leadingIcon={ LanguageFlag(value.code) },label={Text(value.label)})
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
