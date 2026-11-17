package br.com.pausa.ui

import br.com.pausa.R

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Shared native surfaces for the approved blue conversation direction. */
@Composable internal fun ConversationPage(hero:@Composable ()->Unit,content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).verticalScroll(rememberScrollState())) {
        hero()
        Box(Modifier.fillMaxWidth().background(BrandBlue)) {
            Surface(shape=RoundedCornerShape(topStart=28.dp,topEnd=28.dp),color=MaterialTheme.colorScheme.surface,modifier=Modifier.fillMaxWidth()) {
                Column(Modifier.padding(22.dp),verticalArrangement=Arrangement.spacedBy(16.dp),content=content)
            }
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
    Box(Modifier.fillMaxWidth().height(if(welcome) 286.dp else 124.dp)) {
        Box(Modifier.align(Alignment.CenterEnd).size(if(welcome) 190.dp else 136.dp).background(Color(0xFFEAF3FA),CircleShape))
        Liva(if(welcome) LivaExpression.WAVE else LivaExpression.GUIDE,
            Modifier.align(Alignment.CenterEnd).size(if(welcome) 160.dp else 112.dp),eventKey=eventKey)
        Surface(color=Color.White,shape=RoundedCornerShape(18.dp,18.dp,4.dp,18.dp),shadowElevation=5.dp,
            modifier=Modifier.align(if(welcome) Alignment.TopStart else Alignment.CenterStart).padding(top=if(welcome) 30.dp else 0.dp).rotate(-5f)) {
            Column(Modifier.padding(horizontal=17.dp,vertical=13.dp)) {
                Text(when(language) { "es" -> "¡Hola!"; "pt" -> "Olá!"; else -> "Hello!" },fontFamily=DisplayFont,fontWeight=FontWeight.Bold,fontSize=if(welcome) 30.sp else 28.sp,color=Color(0xFF182B3A))
                Text(if(welcome) studyLanguageName(language).uppercase() else appString(R.string.ui_the_start_of_a_conversation),color=Color(0xFF526778),fontSize=12.sp)
            }
        }
        if(welcome) {
            Box(Modifier.align(Alignment.TopCenter).padding(top=10.dp).rotate(-14f).size(33.dp,6.dp).background(Red,RoundedCornerShape(2.dp)))
            Surface(color=Color.White,shape=RoundedCornerShape(15.dp),shadowElevation=4.dp,
                modifier=Modifier.align(Alignment.BottomStart).padding(bottom=32.dp).rotate(4f)) {
                Column(Modifier.padding(14.dp)) {Text(if (LocalMainLanguage.current == br.com.pausa.core.MainLanguage.ENGLISH) "Um passo" else "One step",fontFamily=DisplayFont,fontWeight=FontWeight.Bold,color=Color(0xFF182B3A));Text(appString(R.string.label_one_step),fontSize=10.sp,color=Color(0xFF526778))}
            }
            Surface(color=Color.White,shape=RoundedCornerShape(15.dp),shadowElevation=4.dp,
                modifier=Modifier.align(Alignment.TopEnd).padding(top=4.dp).rotate(4f)) {
                Column(Modifier.padding(13.dp)) {Text("Hola",fontFamily=DisplayFont,fontWeight=FontWeight.Bold,color=Color(0xFF182B3A));Text(studyLanguageName("es").uppercase(),fontSize=10.sp,color=Color(0xFF526778))}
            }
            Surface(color=Color.White,shape=RoundedCornerShape(15.dp),shadowElevation=4.dp,
                modifier=Modifier.align(Alignment.BottomEnd).padding(bottom=7.dp).rotate(-4f)) {
                Column(Modifier.padding(13.dp)) {Text("Un paso",fontFamily=DisplayFont,fontWeight=FontWeight.Bold,color=Color(0xFF182B3A));Text(appString(R.string.label_one_step),fontSize=10.sp,color=Color(0xFF526778))}
            }
        } else Surface(color=Color(0xFF182B3A),shape=RoundedCornerShape(14.dp,4.dp,14.dp,14.dp),modifier=Modifier.align(Alignment.BottomEnd).padding(end=35.dp,bottom=2.dp)) {
            Text(appString(R.string.course_lets_begin),Modifier.padding(horizontal=14.dp,vertical=10.dp),color=Color.White,fontSize=14.sp)
        }
    }
}

@Composable internal fun CourseHero(language:String) {
    Column(Modifier.fillMaxWidth().background(BrandBlue).padding(22.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        BrandLine(appString(R.string.ui_languages).uppercase())
        Text(appString(R.string.label_bring_your_world_ncloser),fontFamily=DisplayFont,fontWeight=FontWeight.Bold,fontSize=36.sp,lineHeight=38.sp,color=Color.White)
        ConversationArt(language,eventKey="course-hero:$language")
    }
}

@Composable internal fun ConversationPrompt(prompt:String,pose:LivaExpression,eventKey:String,modifier:Modifier=Modifier) {
    Box(modifier.fillMaxWidth().padding(top=12.dp,bottom=16.dp).testTag("conversation-question")) {
        Box(Modifier.align(Alignment.CenterStart).size(103.dp).background(Color.White.copy(alpha=.17f),CircleShape))
        Liva(pose,Modifier.align(Alignment.CenterStart).size(84.dp),eventKey=eventKey)
        Surface(color=MaterialTheme.colorScheme.surface,shape=RoundedCornerShape(20.dp,20.dp,20.dp,4.dp),
            modifier=Modifier.padding(start=65.dp).fillMaxWidth(),shadowElevation=3.dp) {
            Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                Text(appString(R.string.course_in_conversation),fontSize=10.sp,letterSpacing=1.6.sp,fontWeight=FontWeight.Bold,color=Blue)
                Text(prompt,style=if(prompt.length>180) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleLarge,color=Ink)
            }
        }
    }
}

@Composable internal fun LessonLayout(label:String,index:Int,total:Int,answered:Int,onExit:()->Unit,
    footer:@Composable ColumnScope.()->Unit,content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxSize().background(BrandBlue)) {
        Row(Modifier.fillMaxWidth().padding(horizontal=18.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            val exitLabel = appString(R.string.label_exit_lesson)
            TextButton(onClick=onExit,modifier=Modifier.semantics {contentDescription=exitLabel}) {Text("×",fontSize=28.sp,color=Color.White)}
            Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                repeat(total) {position->Box(Modifier.weight(1f).height(7.dp).background(Color.White.copy(alpha=if(position<answered) 1f else if(position==index) .65f else .24f),RoundedCornerShape(3.dp)))}
            }
            Text("${index+1}/$total",color=Color.White,fontWeight=FontWeight.Bold)
        }
        Text(label,Modifier.padding(start=22.dp,end=22.dp,bottom=12.dp),color=Color.White.copy(alpha=.9f),fontSize=12.sp)
        Column(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surface).verticalScroll(rememberScrollState()),content=content)
        Surface(color=MaterialTheme.colorScheme.surface,tonalElevation=0.dp,modifier=Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal=22.dp,vertical=13.dp),verticalArrangement=Arrangement.spacedBy(10.dp),content=footer)
        }
    }
}

@Composable internal fun AnswerSurface(content:@Composable ColumnScope.()->Unit) {
    Box(Modifier.fillMaxWidth().background(BrandBlue)) {
        Surface(shape=RoundedCornerShape(topStart=27.dp,topEnd=27.dp),color=MaterialTheme.colorScheme.surface,modifier=Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
        }
    }
}

@Composable internal fun ConversationOption(text:String,index:Int,chosen:Boolean,enabled:Boolean,onClick:()->Unit,modifier:Modifier=Modifier) {
    val sounds=LocalUiSounds.current
    Surface(shape=RoundedCornerShape(16.dp),color=if(chosen) BlueSoft else MaterialTheme.colorScheme.surface,
        border=BorderStroke(if(chosen) 2.dp else 1.dp,if(chosen) Blue else MaterialTheme.colorScheme.outlineVariant),
        shadowElevation=if(chosen) 0.dp else 2.dp,
        modifier=modifier.fillMaxWidth().selectable(chosen,enabled=enabled,role=Role.RadioButton,onClick={sounds?.play(UiSound.CLICK);onClick()})) {
        Row(Modifier.heightIn(min=60.dp).padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            Text(('A'+index).toString(),color=if(chosen) Blue else Muted,fontSize=12.sp,fontWeight=FontWeight.Bold)
            Text(text,Modifier.weight(1f),fontWeight=if(chosen) FontWeight.Bold else FontWeight.Medium)
            if(chosen) Text("✓",color=Blue)
        }
    }
}

@Composable internal fun StudyFeedback(positive:Boolean,title:String,reference:String,explanation:String,eventKey:String,media:@Composable ()->Unit={}) {
    Column(Modifier.fillMaxWidth().heightIn(max=230.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Liva(if(positive) LivaExpression.CORRECT else LivaExpression.ERROR,Modifier.size(52.dp),eventKey=eventKey)
            Column {Text(if(positive) appString(R.string.label_connection_made) else "VAMOS REVER",fontSize=10.sp,letterSpacing=1.sp,color=if(positive) Teal else ErrorInk);Text(title,style=MaterialTheme.typography.titleLarge)}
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
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        listOf(LocalMainLanguage.current.pairedCourseLanguage, "es").forEach { code ->
            val label = studyLanguageName(code)
            Surface(onClick={onLanguage(code)},enabled=!busy,color=if(language==code) BlueSoft else MaterialTheme.colorScheme.surface,
                shape=RoundedCornerShape(14.dp),border=BorderStroke(if(language==code) 2.dp else 1.dp,if(language==code) Blue else MaterialTheme.colorScheme.outlineVariant),modifier=Modifier.weight(1f).semantics {selected=language==code;role=Role.RadioButton}) {
                Row(Modifier.padding(13.dp),horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text(code.uppercase(),fontSize=11.sp,fontWeight=FontWeight.Bold,color=Blue)
                    Text(label,fontWeight=FontWeight.SemiBold,color=if(language==code) Blue else Ink)
                }
            }
        }
    }
}
