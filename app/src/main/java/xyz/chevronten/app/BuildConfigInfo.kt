package xyz.chevronten.app

import android.content.Context

object BuildConfigInfo {
    fun version(context: Context): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
    } catch (e: Exception) { "1.0" }
}
