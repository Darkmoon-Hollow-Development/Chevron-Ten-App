package xyz.chevronten.app.data

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import xyz.chevronten.app.json.JSONObject
import xyz.chevronten.app.platform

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
    private val client: HttpClient by lazy { platform.httpClient() }

    fun hasSession(): Boolean = platform.hasSessionCookie()
    fun clearSession() = platform.clearCookies()

    suspend fun get(path: String): JSONObject = call("GET", path, null)
    suspend fun post(path: String, body: JSONObject = JSONObject()): JSONObject = call("POST", path, body)
    suspend fun patch(path: String, body: JSONObject = JSONObject()): JSONObject = call("PATCH", path, body)
    suspend fun delete(path: String, body: JSONObject = JSONObject()): JSONObject = call("DELETE", path, body)

    private suspend fun call(method: String, path: String, body: JSONObject?): JSONObject {
        var url = API + path
        if (method == "PATCH" || method == "DELETE") url += (if ('?' in url) "&" else "?") + "_method=$method"
        val response = try {
            if (method == "GET") client.get(url) {
                header("Accept", "application/json"); header("X-Requested-With", "ChevronTenApp")
            } else client.post(url) {
                header("Accept", "application/json"); header("X-Requested-With", "ChevronTenApp")
                contentType(ContentType.Application.Json)
                setBody((body ?: JSONObject()).toString())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw ApiException(0, "Can't reach Chevron Ten. Check your connection and try again.")
        }
        val code = response.status.value
        val text = try { response.bodyAsText() } catch (e: CancellationException) { throw e } catch (e: Exception) { "" }
        val json = try { JSONObject(text) } catch (e: Exception) { null }
        if (code !in 200..299) {
            val msg = json?.optString("error")?.takeIf { it.isNotBlank() }
                ?: if (code >= 500) "The site had a problem. Try again in a moment." else "Something went wrong ($code)."
            if (code == 401) Session.signedOutByServer()
            throw ApiException(code, msg)
        }
        return json ?: JSONObject()
    }
}
