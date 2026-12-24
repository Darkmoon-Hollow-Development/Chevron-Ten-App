package xyz.chevronten.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

const val SITE = "https://chevronten.xyz"
const val API = "$SITE/api"

/** An error the website sent back (its own words), or a network problem. */
class ApiException(val code: Int, message: String) : Exception(message)

/**
 * Talks to chevronten.xyz/api. The site signs people in with a cookie, so the cookie is
 * saved on the phone and sent with every request. The host only allows GET and POST, so
 * edits and deletes go as POST with ?_method=PATCH or ?_method=DELETE, like the website does.
 */
object Api {
    private lateinit var client: OkHttpClient
    private lateinit var jar: SavedCookies
    private val JSON = "application/json; charset=utf-8".toMediaType()

    fun init(context: Context) {
        if (::client.isInitialized) return
        jar = SavedCookies(context.applicationContext.getSharedPreferences("c10_cookies", Context.MODE_PRIVATE))
        client = OkHttpClient.Builder()
            .cookieJar(jar)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    fun hasSession(): Boolean = jar.hasSession()
    fun clearSession() = jar.clear()

    suspend fun get(path: String): JSONObject = call("GET", path, null)
    suspend fun post(path: String, body: JSONObject = JSONObject()): JSONObject = call("POST", path, body)
    suspend fun patch(path: String, body: JSONObject = JSONObject()): JSONObject = call("PATCH", path, body)
    suspend fun delete(path: String, body: JSONObject = JSONObject()): JSONObject = call("DELETE", path, body)

    private suspend fun call(method: String, path: String, body: JSONObject?): JSONObject = withContext(Dispatchers.IO) {
        var url = API + path
        if (method == "PATCH" || method == "DELETE") url += (if ('?' in url) "&" else "?") + "_method=$method"
        val builder = Request.Builder().url(url).header("Accept", "application/json").header("X-Requested-With", "ChevronTenApp")
        if (method == "GET") builder.get() else builder.post((body ?: JSONObject()).toString().toRequestBody(JSON))
        val response = try {
            client.newCall(builder.build()).execute()
        } catch (e: IOException) {
            throw ApiException(0, "Can't reach Chevron Ten. Check your connection and try again.")
        }
        response.use { r ->
            val text = r.body?.string().orEmpty()
            val json = try { JSONObject(text) } catch (e: Exception) { null }
            if (!r.isSuccessful) {
                val msg = json?.optString("error")?.takeIf { it.isNotBlank() }
                    ?: if (r.code >= 500) "The site had a problem. Try again in a moment." else "Something went wrong (${r.code})."
                if (r.code == 401) Session.signedOutByServer()
                throw ApiException(r.code, msg)
            }
            json ?: JSONObject()
        }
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
