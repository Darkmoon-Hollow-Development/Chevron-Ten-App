package xyz.chevronten.app.notify

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import xyz.chevronten.app.MainActivity
import xyz.chevronten.app.R
import xyz.chevronten.app.data.Api
import xyz.chevronten.app.data.ApiException
import xyz.chevronten.app.data.Notice
import xyz.chevronten.app.data.map

/** Asks the site for unread notifications and shows any the phone hasn't shown yet. */
class NotifyWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    companion object {
        const val CHANNEL = "c10-notifications"
        const val EXTRA_LINK = "c10_link"
    }

    override suspend fun doWork(): Result {
        Api.init(applicationContext)
        if (!Api.hasSession()) return Result.success()
        val prefs = applicationContext.getSharedPreferences("c10_app", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("push", true)) return Result.success()
        val items = try {
            Api.get("/notifications").getJSONArray("items").map { Notice.of(it) }
        } catch (e: ApiException) {
            return if (e.code == 0) Result.retry() else Result.success()
        }
        val lastShown = prefs.getInt("last_shown", -1)
        if (lastShown == -1) { // first run: don't flood the phone with old ones
            prefs.edit().putInt("last_shown", items.maxOfOrNull { it.id } ?: 0).apply()
            return Result.success()
        }
        val fresh = items.filter { !it.read && it.id > lastShown }.sortedBy { it.id }.takeLast(5)
        if (fresh.isEmpty()) return Result.success()
        val allowed = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (allowed) { for (n in fresh) show(applicationContext, n) }
        prefs.edit().putInt("last_shown", fresh.maxOf { it.id }).apply()
        return Result.success()
    }

    private fun show(context: Context, n: Notice) {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_LINK, n.link ?: "notifications")
        val pending = PendingIntent.getActivity(context, n.id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val title = when (n.type) {
            "message" -> "New message"; "reply" -> "New reply"; "quote" -> "You were quoted"; "reaction" -> "New reaction"
            "ticket" -> "Ticket reply"; "whitelist" -> "Whitelist"; "warning" -> "Staff warning"; "supporter" -> "Thank you!"
            else -> "Chevron Ten"
        }
        val note = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setColor(0xFF7CFF6B.toInt())
            .setContentTitle(title)
            .setContentText(n.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(n.text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        try { NotificationManagerCompat.from(context).notify(n.id, note) } catch (_: SecurityException) { }
    }
}
