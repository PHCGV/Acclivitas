package br.com.pausa.ui

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import java.io.File

/** PixelCopy isn't driven by Robolectric's compositor; draw the actual native view instead. */
internal fun captureNative(activity:Activity,name:String,dialog:Boolean=false) {
    val folder=File("build/reports/screenshots-0.8.0").apply {mkdirs()}
    val view=if(dialog) android.view.inspector.WindowInspector.getGlobalWindowViews().last {it!==activity.window.decorView && it.isShown && it.width>0} else activity.window.decorView
    check(view.width>0 && view.height>0)
    val bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    File(folder,"$name.png").outputStream().use {bitmap.compress(Bitmap.CompressFormat.PNG,100,it)}
    bitmap.recycle()
}
