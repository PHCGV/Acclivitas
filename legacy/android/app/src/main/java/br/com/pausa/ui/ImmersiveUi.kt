package br.com.pausa.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.pausa.core.StudyLanguage

/** Shared native surfaces for the approved blue conversation direction. */
@Composable internal fun ConversationPage(hero:@Composable ()->Unit,content:@Composable ColumnScope.()->Unit) {
    Box(Modifier.fillMaxSize().background(Paper), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 1040.dp).fillMaxWidth().fillMaxHeight()
            .verticalScroll(rememberScrollState())) {
            hero()
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
        }
    }
}

@Composable internal fun BrandLine(label:String="") {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
        Text("Acclivitas",fontFamily=DisplayFont,fontSize=24.sp,fontWeight=FontWeight.Bold,color=Color.White)
        if(label.isNotEmpty()) Text(label,color=Color.White,fontSize=11.sp,letterSpacing=1.sp,fontWeight=FontWeight.SemiBold)
    }
}

@Composable internal fun ConversationArt(language:String,welcome:Boolean=false,eventKey:String="course") {
    val studyLanguage = StudyLanguage.from(language)
    Box(Modifier.fillMaxWidth().height(if(welcome) 286.dp else 124.dp)) {
        Box(Modifier.align(Alignment.CenterEnd).size(if(welcome) 190.dp else 136.dp).background(Color(0xFFEAF3FA),CircleShape))
        Liva(if(welcome) LivaExpression.WAVE else LivaExpression.GUIDE,
            Modifier.align(Alignment.CenterEnd).size(if(welcome) 160.dp else 112.dp),eventKey=eventKey)
        Surface(color=Color.White,shape=RoundedCornerShape(18.dp,18.dp,4.dp,18.dp),shadowElevation=5.dp,
            modifier=Modifier.align(if(welcome) Alignment.TopStart else Alignment.CenterStart).padding(top=if(welcome) 30.dp else 0.dp).rotate(-5f)) {
            Column(Modifier.padding(horizontal=17.dp,vertical=13.dp)) {
                Text(studyLanguage.greeting,fontFamily=DisplayFont,fontWeight=FontWeight.Bold,fontSize=if(welcome) 30.sp else 28.sp,color=Color(0xFF182B3A))
                Text(if(welcome) studyLanguage.label.uppercase() else "O começo de uma conversa.",color=Color(0xFF526778),fontSize=12.sp)
            }
        }
        if(welcome) {
            Box(Modifier.align(Alignment.TopCenter).padding(top=10.dp).rotate(-14f).size(33.dp,6.dp).background(Red,RoundedCornerShape(2.dp)))
            Surface(color=Color.White,shape=RoundedCornerShape(15.dp),shadowElevation=4.dp,
                modifier=Modifier.align(Alignment.BottomStart).padding(bottom=32.dp).rotate(4f)) {
                Column(Modifier.padding(14.dp)) {Text("One step",fontFamily=DisplayFont,fontWeight=FontWeight.Bold,color=Color(0xFF182B3A));Text("UM PASSO",fontSize=10.sp,color=Color(0xFF526778))}
            }
            Surface(color=Color.White,shape=RoundedCornerShape(15.dp),shadowElevation=4.dp,
                modifier=Modifier.align(Alignment.TopEnd).padding(top=4.dp).rotate(4f)) {
                Column(Modifier.padding(13.dp)) {Text("Hola",fontFamily=DisplayFont,fontWeight=FontWeight.Bold,color=Color(0xFF182B3A));Text("ESPANHOL",fontSize=10.sp,color=Color(0xFF526778))}
            }
            Surface(color=Color.White,shape=RoundedCornerShape(15.dp),shadowElevation=4.dp,
                modifier=Modifier.align(Alignment.BottomEnd).padding(bottom=7.dp).rotate(-4f)) {
                Column(Modifier.padding(13.dp)) {Text("Un paso",fontFamily=DisplayFont,fontWeight=FontWeight.Bold,color=Color(0xFF182B3A));Text("UM PASSO",fontSize=10.sp,color=Color(0xFF526778))}
            }
        } else Surface(color=Color(0xFF182B3A),shape=RoundedCornerShape(14.dp,4.dp,14.dp,14.dp),modifier=Modifier.align(Alignment.BottomEnd).padding(end=35.dp,bottom=2.dp)) {
            Text("Vamos nessa.  ↗",Modifier.padding(horizontal=14.dp,vertical=10.dp),color=Color.White,fontSize=14.sp)
        }
    }
}

@Composable internal fun ConversationPrompt(prompt:String,pose:LivaExpression,eventKey:String,modifier:Modifier=Modifier,animate:Boolean=true) {
    Surface(modifier.fillMaxWidth().testTag("conversation-question"), shape = MaterialTheme.shapes.large,
        color = BlueSoft) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Liva(pose, Modifier.size(48.dp), eventKey = eventKey, animate = animate)
            Text(prompt, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = Ink)
        }
    }
}

@Composable internal fun LessonLayout(label:String,index:Int,total:Int,answered:Int,onExit:()->Unit,
    language: String? = null, footer:@Composable ColumnScope.()->Unit,content:@Composable ColumnScope.()->Unit) {
    Box(Modifier.fillMaxSize().background(Paper).imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().fillMaxHeight().background(Paper)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onExit, modifier = Modifier.semantics { contentDescription = "Sair da lição" }) {
                    Text("×", fontSize = 28.sp, color = Ink)
                }
                Row(Modifier.weight(1f).semantics { contentDescription = "${index + 1} de $total atividades" },
                    horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(total) { position ->
                        val color = when {
                            position < answered -> Teal
                            position == index -> Blue
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        Box(Modifier.weight(1f).height(7.dp).background(color, RoundedCornerShape(4.dp)))
                    }
                }
                Text("${index + 1}/$total", color = Ink, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                language?.let { LanguageFlag(it) }
                Text(label, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            key(index) {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), content = content)
            }
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp), content = footer)
            }
        }
    }
}

@Composable internal fun AnswerSurface(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable internal fun ConversationOption(text: String, index: Int, chosen: Boolean, enabled: Boolean,
    onClick: () -> Unit, modifier: Modifier = Modifier, outcome: Boolean? = null) {
    val sounds = LocalUiSounds.current
    val accent = when (outcome) { true -> Teal; false -> ErrorInk; null -> Blue }
    val scheme = MaterialTheme.colorScheme
    val background = when (outcome) { true -> SuccessSoft; false -> ErrorSoft; null -> if (chosen) BlueSoft else scheme.surface }
    val scale by androidx.compose.animation.core.animateFloatAsState(
        if (chosen && enabled && !LocalReducedMotion.current) .985f else 1f,
        animationSpec = if (LocalReducedMotion.current) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(160),
        label = "seleção")
    Surface(shape = MaterialTheme.shapes.medium, color = background,
        border = BorderStroke(if (chosen || outcome != null) 2.dp else 1.dp, if (chosen || outcome != null) accent else scheme.outlineVariant),
        modifier = modifier.fillMaxWidth().graphicsLayer { scaleX = scale; scaleY = scale }
            .selectable(chosen, enabled = enabled, role = Role.RadioButton, onClick = { sounds?.play(UiSound.CLICK); onClick() })
            .semantics { if (outcome != null) stateDescription = if (outcome) "Correta" else "Incorreta" }) {
        Row(Modifier.heightIn(min = 56.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(('A' + index).toString(), color = accent, fontWeight = FontWeight.Bold)
            Text(text, Modifier.weight(1f), fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium)
            if (chosen || outcome != null) Text(if (outcome == false) "×" else "✓", color = accent)
        }
    }
}

@Composable internal fun StudyFeedback(positive:Boolean,title:String,reference:String,explanation:String,eventKey:String,animate:Boolean=true,media:@Composable ()->Unit={}) {
    Column(Modifier.fillMaxWidth().heightIn(max=230.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Liva(if(positive) LivaExpression.CORRECT else LivaExpression.ERROR,Modifier.size(64.dp),eventKey=eventKey,animate=animate)
            Column {Text(if(positive) "CONEXÃO FEITA" else "VAMOS REVER",fontSize=10.sp,letterSpacing=1.sp,color=if(positive) Teal else ErrorInk);Text(title,style=MaterialTheme.typography.titleLarge)}
        }
        Text(reference,fontWeight=FontWeight.SemiBold)
        media()
        Text(explanation,color=Muted,style=MaterialTheme.typography.bodyMedium)
    }
}

@Composable internal fun StopHand(eventKey:String) {
    val reduced=LocalReducedMotion.current
    val progress=remember {Animatable(1f)}
    var played by rememberSaveable(eventKey) {mutableStateOf(false)}
    LaunchedEffect(eventKey,reduced) {
        if(reduced||played) {progress.snapTo(1f);return@LaunchedEffect}
        played=true
        progress.snapTo(0f)
        progress.animateTo(1f,keyframes {durationMillis=1450;0f at 0; .42f at 500;.53f at 770;1f at 1450})
    }
    val t=progress.value
    Box(Modifier.fillMaxWidth().height(208.dp),contentAlignment=Alignment.Center) {
        Box(Modifier.size(174.dp).graphicsLayer {val scale=when {t<.42f->.5f+t/.42f*2.7f;t<.53f->3.2f;else->3.2f-(t-.53f)/.47f*2.2f};scaleX=scale;scaleY=scale}.background(Color.White,CircleShape))
        Liva(LivaExpression.IDENTITY,Modifier.size(142.dp).graphicsLayer {
            val scale=when {t<.42f->.6f+t/.42f*2.8f;t<.53f->3.4f;else->3.4f-(t-.53f)/.47f*2.4f}
            scaleX=scale;scaleY=scale
        },animate=false)
    }
}

@Composable internal fun CourseLanguages(language:String,busy:Boolean,onLanguage:(String)->Unit) {
    FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        StudyLanguage.entries.forEach { entry ->
            val code = entry.code
            Surface(onClick={onLanguage(code)},enabled=!busy,color=if(language==code) BlueSoft else MaterialTheme.colorScheme.surface,
                shape=RoundedCornerShape(14.dp),border=BorderStroke(if(language==code) 2.dp else 1.dp,if(language==code) Blue else MaterialTheme.colorScheme.outlineVariant),modifier=Modifier.semantics {selected=language==code;role=Role.RadioButton}) {
                Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 8.dp),horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically) {
                    LanguageFlag(code)
                    Text(entry.label,fontWeight=FontWeight.SemiBold,color=if(language==code) Blue else Ink)
                }
            }
        }
    }
}
