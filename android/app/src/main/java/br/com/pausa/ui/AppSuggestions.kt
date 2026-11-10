package br.com.pausa.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// IDs verified against the publishers' Google Play listings; never select an app without consent.
internal val suggestedSocialPackages=setOf("com.instagram.android","com.zhiliaoapp.musically","com.facebook.katana","com.twitter.android",
    "com.google.android.youtube","com.snapchat.android","com.reddit.frontpage","com.pinterest")
internal fun suggestedApps(apps:List<InstalledApp>)=apps.filter {it.packageName in suggestedSocialPackages}

@Composable internal fun InstalledAppIcon(app:InstalledApp) {
    val context=LocalContext.current
    val icon by produceState<ImageBitmap?>(null,app.packageName) {
        value=withContext(Dispatchers.IO) {runCatching {context.packageManager.getApplicationIcon(app.packageName).toBitmap(96,96).asImageBitmap()}.getOrNull()}
    }
    Surface(shape=RoundedCornerShape(12.dp),color=BlueSoft) {
        icon?.let {Image(it,contentDescription=null,modifier=Modifier.size(44.dp))}
            ?: Text(app.label.take(1).uppercase(),modifier=Modifier.size(44.dp),color=Blue)
    }
}
