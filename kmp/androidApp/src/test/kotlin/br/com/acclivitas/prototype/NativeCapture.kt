package br.com.acclivitas.prototype

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.inspector.WindowInspector
import java.io.File

/** Draws the real Robolectric-rendered native view hierarchy into a PNG screenshot. */
internal fun captureNativeScreenshot(
    activity: Activity,
    name: String,
    dialog: Boolean = false,
) {
    val cwd = File("").absoluteFile
    val folder = if (cwd.name == "androidApp") {
        File(cwd, "build/reports/kmp-screenshots")
    } else {
        File(cwd, "androidApp/build/reports/kmp-screenshots")
    }.apply { mkdirs() }

    val view = if (dialog) {
        WindowInspector.getGlobalWindowViews().last {
            it !== activity.window.decorView && it.isShown && it.width > 0 && it.height > 0
        }
    } else {
        activity.window.decorView
    }
    check(view.width > 0 && view.height > 0) { "View has zero size before capture: ${view.width}x${view.height}" }
    val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
    try {
        view.draw(Canvas(bitmap))
        File(folder, "$name.png").outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    } finally {
        bitmap.recycle()
    }
}
