package xyz.chevronten.app

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONArray
import org.json.JSONObject
import xyz.chevronten.app.data.SITE
import xyz.chevronten.app.ui.Toasts
import java.lang.ref.WeakReference
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.concurrent.TimeUnit

/** Android's side of [Platform]. */
class AndroidPlatform(private val app: Context) : Platform {
    override val name = "android"
    override val appVersion: String = try {
        app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: "1.0"
    } catch (e: Exception) { "1.0" }

    private val prefs: SharedPreferences = app.getSharedPreferences("c10_app", Context.MODE_PRIVATE)
    private val jar = SavedCookies(app.getSharedPreferences("c10_cookies", Context.MODE_PRIVATE))

    /** The screen currently showing, for things that need an Activity (permission prompts). */
    var activity: WeakReference<Activity>? = null

    override fun httpClient() = HttpClient(OkHttp) {
        engine {
            config {
                cookieJar(jar)
                connectTimeout(15, TimeUnit.SECONDS)
                readTimeout(30, TimeUnit.SECONDS)
            }
        }
        expectSuccess = false
    }
    override fun hasSessionCookie() = jar.hasSession()
    override fun clearCookies() = jar.clear()

    override fun openUrl(url: String) {
        val ctx: Context = activity?.get() ?: app
        val uri = Uri.parse(url)
        val flags = if (ctx is Activity) 0 else Intent.FLAG_ACTIVITY_NEW_TASK
        try {
            if (url.startsWith("https://")) {
                val tab = CustomTabsIntent.Builder().setShowTitle(true).build()
                tab.intent.addFlags(flags)
                tab.launchUrl(ctx, uri)
            } else ctx.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(flags))
        } catch (e: Exception) {
            try { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            catch (_: Exception) { Toasts.show("No app can open that link.") }
        }
    }

    override fun copyText(text: String) {
        val cm = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Chevron Ten", text))
    }

    override fun getString(key: String): String? = prefs.getString(key, null)
    override fun putString(key: String, value: String?) { prefs.edit().putString(key, value).apply() }
    override fun getBool(key: String, fallback: Boolean) = prefs.getBoolean(key, fallback)
    override fun putBool(key: String, value: Boolean) { prefs.edit().putBoolean(key, value).apply() }

    override fun parseIsoMillis(iso: String): Long? =
        try { Instant.parse(iso).toEpochMilli() } catch (e: Exception) {
            try { OffsetDateTime.parse(iso).toInstant().toEpochMilli() } catch (e2: Exception) { null }
        }
    override fun nowMillis() = System.currentTimeMillis()
    override fun formatMillis(millis: Long, withTime: Boolean): String {
        val f = if (withTime) DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        else DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        return f.withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(millis))
    }

    override val backgroundNotifications = true
    override fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33) return
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        if (prefs.getBoolean("asked_notify", false)) return
        val a = activity?.get() ?: return
        prefs.edit().putBoolean("asked_notify", true).apply()
        ActivityCompat.requestPermissions(a, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }
}

/** Cookie storage that survives app restarts. Sign-in cookies are excluded from backups (see res/xml). */
private class SavedCookies(private val prefs: SharedPreferences) : CookieJar {
    private val cookies = mutableListOf<Cookie>()

    init {
        val saved = prefs.getString("cookies", null)
        if (saved != null) {
            try {
                val arr = JSONArray(saved)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val b = Cookie.Builder().name(o.getString("n")).value(o.getString("v")).path(o.getString("p"))
                        .expiresAt(o.getLong("e"))
                    if (o.getBoolean("h")) b.hostOnlyDomain(o.getString("d")) else b.domain(o.getString("d"))
                    if (o.getBoolean("s")) b.secure()
                    if (o.getBoolean("ho")) b.httpOnly()
                    cookies.add(b.build())
                }
            } catch (e: Exception) { cookies.clear() }
        }
        prune()
    }

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        for (c in cookies) {
            this.cookies.removeAll { it.name == c.name && it.domain == c.domain && it.path == c.path }
            if (c.expiresAt > System.currentTimeMillis()) this.cookies.add(c)
        }
        persist()
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        prune()
        return cookies.filter { it.matches(url) }
    }

    @Synchronized
    fun hasSession(): Boolean { prune(); return cookies.any { it.name == "c10" && it.matches(SITE.toHttpUrl()) } }

    @Synchronized
    fun clear() { cookies.clear(); persist() }

    private fun prune() { cookies.removeAll { it.expiresAt <= System.currentTimeMillis() } }

    private fun persist() {
        val arr = JSONArray()
        // Only cookies with an expiry are kept across restarts; the site's sign-in cookie lasts 30 days
        for (c in cookies.filter { it.persistent }) {
            arr.put(JSONObject().put("n", c.name).put("v", c.value).put("d", c.domain).put("p", c.path)
                .put("e", c.expiresAt).put("s", c.secure).put("ho", c.httpOnly).put("h", c.hostOnly))
        }
        prefs.edit().putString("cookies", arr.toString()).apply()
    }
}
