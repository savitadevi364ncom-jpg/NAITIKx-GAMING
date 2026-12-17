package com.naitik.gaming

import android.content.Context
import android.content.pm.PackageManager

data class InstalledGame(
    val name: String,
    val packageName: String
)

class GamingAppInfo(private val context: Context) {

    fun getInstalledGames(): List<InstalledGame> {
        val packageManager = context.packageManager

        return packageManager.getInstalledApplications(
            PackageManager.ApplicationInfoFlags.of(0)
        ).mapNotNull { app ->
            val launchIntent =
                packageManager.getLaunchIntentForPackage(app.packageName)

            if (launchIntent != null) {
                InstalledGame(
                    name = packageManager.getApplicationLabel(app).toString(),
                    packageName = app.packageName
                )
            } else {
                null
            }
        }.sortedBy { it.name.lowercase() }
    }
}
