package com.naitik.gaming

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Environment
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GamingScreenshot(private val activity: Activity) {

    fun captureAppScreen(): File? {
        return try {
            val root = activity.window.decorView.rootView

            val bitmap = Bitmap.createBitmap(
                root.width,
                root.height,
                Bitmap.Config.ARGB_8888
            )

            root.draw(Canvas(bitmap))

            val folder = File(
                activity.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                "NaitikXScreenshots"
            )

            if (!folder.exists()) folder.mkdirs()

            val time = SimpleDateFormat(
                "yyyyMMdd_HHmmss",
                Locale.US
            ).format(Date())

            val file = File(folder, "NX_$time.png")

            FileOutputStream(file).use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            }

            bitmap.recycle()
            file
        } catch (_: Exception) {
            null
        }
    }
}
