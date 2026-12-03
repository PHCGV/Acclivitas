package br.com.pausa.ui

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import br.com.pausa.R
import java.util.concurrent.ConcurrentHashMap

internal enum class UiSound(val asset:Int) {CLICK(R.raw.ui_click),ADVANCE(R.raw.ui_advance),CORRECT(R.raw.ui_correct),REVIEW(R.raw.ui_review),COMPLETE(R.raw.ui_complete)}
internal fun soundsAllowed(enabled:Boolean,ringer:Int,volume:Int,interruptionFilter:Int)=enabled && ringer==AudioManager.RINGER_MODE_NORMAL && volume>0 && interruptionFilter in setOf(NotificationManager.INTERRUPTION_FILTER_ALL,NotificationManager.INTERRUPTION_FILTER_UNKNOWN)
internal class UiSounds(context:Context) {
    private val audio=context.getSystemService(AudioManager::class.java)
    private val notifications=context.getSystemService(NotificationManager::class.java)
    private val pool=runCatching {SoundPool.Builder().setMaxStreams(2).setAudioAttributes(AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()}.getOrNull()
    private val ready=ConcurrentHashMap.newKeySet<Int>()
    private val streams=mutableListOf<Int>()
    private val ids:Map<UiSound,Int>
    var enabled=true
    private var voiceActive=false
    init {
        pool?.setOnLoadCompleteListener {_,id,status->if(status==0) ready.add(id)}
        ids=UiSound.entries.associateWith {pool?.load(context,it.asset,1) ?: 0}
    }
    fun play(sound:UiSound) {
        if(voiceActive || !soundsAllowed(enabled,audio.ringerMode,audio.getStreamVolume(AudioManager.STREAM_SYSTEM),notifications.currentInterruptionFilter)) return
        val id=ids[sound] ?: return
        if(id !in ready) return
        if(streams.size>=2) streams.removeAt(0).let {pool?.stop(it)}
        pool?.play(id,.32f,.32f,0,0,1f)?.let {streams.add(it)}
    }
    fun duringVoice(active:Boolean) {voiceActive=active;if(active) {streams.forEach {pool?.stop(it)};streams.clear()}}
    fun close() {pool?.release();ready.clear();streams.clear()}
}
internal val LocalUiSounds=staticCompositionLocalOf<UiSounds?> {null}

@Composable internal fun Button(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,sound:UiSound=UiSound.CLICK,content:@Composable RowScope.()->Unit) {
    val sounds=LocalUiSounds.current
    androidx.compose.material3.Button(onClick={sounds?.play(sound);onClick()},modifier=modifier,enabled=enabled,content=content)
}
@Composable internal fun OutlinedButton(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,content:@Composable RowScope.()->Unit) {
    val sounds=LocalUiSounds.current
    androidx.compose.material3.OutlinedButton(onClick={sounds?.play(UiSound.CLICK);onClick()},modifier=modifier,enabled=enabled,content=content)
}
@Composable internal fun TextButton(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,content:@Composable RowScope.()->Unit) {
    val sounds=LocalUiSounds.current
    androidx.compose.material3.TextButton(onClick={sounds?.play(UiSound.CLICK);onClick()},modifier=modifier,enabled=enabled,content=content)
}
