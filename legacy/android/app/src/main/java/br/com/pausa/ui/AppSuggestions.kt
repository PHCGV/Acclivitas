package br.com.pausa.ui

import android.content.pm.PackageManager
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// IDs verified against the publishers' Google Play listings; never select an app without consent.
internal val suggestedSocialPackages=setOf("com.instagram.android","com.zhiliaoapp.musically","com.facebook.katana","com.twitter.android",
    "com.google.android.youtube","com.snapchat.android","com.reddit.frontpage","com.pinterest")
internal fun suggestedApps(apps:List<InstalledApp>)=apps.filter {it.packageName in suggestedSocialPackages}

internal fun readAppIcon(manager: PackageManager, name: String): ImageBitmap? = try {
    val info = manager.getApplicationInfo(name, 0)
    if (info.icon == 0) null else manager.getDrawable(name, info.icon, info)?.toBitmap(96, 96)?.asImageBitmap()
} catch (_: PackageManager.NameNotFoundException) {
    null
} catch (_: android.content.res.Resources.NotFoundException) {
    null
} catch (_: SecurityException) {
    null
}

@Composable internal fun InstalledAppIcon(app: InstalledApp, cache: LruCache<String, ImageBitmap>) {
    val manager = LocalContext.current.packageManager
    val icon by produceState(cache.get(app.packageName), app.packageName, cache) {
        value = cache.get(app.packageName) ?: withContext(Dispatchers.IO) { readAppIcon(manager, app.packageName) }
            ?.also { cache.put(app.packageName, it) }
    }
    Surface(shape=RoundedCornerShape(12.dp),color=BlueSoft) {
        Box(Modifier.size(44.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
            if (icon != null) Image(requireNotNull(icon), contentDescription = null, modifier = Modifier.size(44.dp))
            else Text(app.label.take(1).uppercase(), color = Blue, style = MaterialTheme.typography.titleMedium)
        }
    }
}
