package xyz.chevronten.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import xyz.chevronten.app.json.JSONObject

/** Who is signed in. `checked` is false until the app has asked the site once. */
object Session {
    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user
    private val _checked = MutableStateFlow(false)
    val checked: StateFlow<Boolean> = _checked
    private val _unread = MutableStateFlow(0)
    val unread: StateFlow<Int> = _unread

    suspend fun refresh() {
        if (!Api.hasSession()) { _user.value = null; _checked.value = true; return }
        try {
            _user.value = User.of(Api.get("/me").getJSONObject("user"))
        } catch (e: ApiException) {
            if (e.code == 401) _user.value = null // otherwise keep what we had (offline)
        }
        _checked.value = true
    }

    fun setUser(json: JSONObject) { _user.value = User.of(json.getJSONObject("user")); _checked.value = true }

    suspend fun signIn(login: String, password: String) =
        setUser(Api.post("/auth/login", JSONObject().put("login", login).put("password", password).put("remember", true)))

    suspend fun register(username: String, email: String, password: String, minecraft: String) =
        setUser(Api.post("/auth/register", JSONObject().put("username", username).put("email", email)
            .put("password", password).put("minecraft", minecraft).put("rules", true)))

    /** Finishes a Discord, Google or Microsoft sign-in that came back from the browser. */
    suspend fun finishBrowserSignIn(token: String) = setUser(Api.post("/auth/app-token", JSONObject().put("token", token)))

    suspend fun signOut() {
        try { Api.post("/auth/logout") } catch (_: ApiException) { }
        Api.clearSession(); _user.value = null; _unread.value = 0
    }

    suspend fun refreshUnread() {
        if (_user.value == null) return
        try {
            val n = Api.get("/notifications").optInt("unread")
            val m = Api.get("/messages").optInt("unread")
            _unread.value = n + m
        } catch (_: ApiException) { }
    }

    fun setUnread(n: Int) { _unread.value = n }

    /** The site said we're not signed in (cookie expired or signed out everywhere). */
    fun signedOutByServer() { Api.clearSession(); _user.value = null }
}
