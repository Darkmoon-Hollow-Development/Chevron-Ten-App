package xyz.chevronten.app

import kotlinx.coroutines.flow.MutableStateFlow
import xyz.chevronten.app.data.ApiException
import xyz.chevronten.app.data.Session
import xyz.chevronten.app.ui.Toasts

/** Where to go next, from a tapped notification or a finished sign-in ("t-12", "conv-3", "home"…). */
object Links {
    val pending = MutableStateFlow<String?>(null)

    /**
     * Handles chevronten://auth?token=… or ?error=…, which the website sends the phone back to
     * after a Discord, Google or Microsoft sign-in in the browser. Returns false for other links.
     */
    suspend fun handleAuthUrl(url: String): Boolean {
        if (!url.startsWith("chevronten://auth")) return false
        val query = url.substringAfter('?', "").split('&').mapNotNull {
            val k = it.substringBefore('=', ""); if (k.isEmpty()) null else k to decode(it.substringAfter('=', ""))
        }.toMap()
        val token = query["token"]
        if (token != null) {
            try {
                Session.finishBrowserSignIn(token)
                Toasts.show("Signed in as ${Session.user.value?.username ?: "you"}.")
                pending.value = "home"
            } catch (e: ApiException) { Toasts.show(e.message ?: "Sign-in failed. Try again.") }
        } else Toasts.show(signInError(query["error"]))
        return true
    }

    /** Undoes URL encoding (%2B, +, …). */
    private fun decode(s: String): String {
        val bytes = ArrayList<Byte>(s.length)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            val hex = if (c == '%' && i + 2 < s.length + 1 && i + 3 <= s.length) s.substring(i + 1, i + 3).toIntOrNull(16) else null
            when {
                hex != null -> { bytes.add(hex.toByte()); i += 3 }
                c == '+' -> { bytes.add(' '.code.toByte()); i++ }
                else -> { c.toString().encodeToByteArray().forEach { bytes.add(it) }; i++ }
            }
        }
        return bytes.toByteArray().decodeToString()
    }

    private fun signInError(code: String?) = when (code) {
        "denied" -> "Sign-in was cancelled."
        "banned" -> "This account is banned. Contact staff on Discord to appeal."
        "off" -> "That sign-in option isn't set up yet."
        "taken" -> "That account is already linked to another Chevron Ten account."
        "ms_no_minecraft" -> "That Microsoft account doesn't own Minecraft Java Edition."
        "ms_not_approved" -> "Microsoft sign-in is waiting on Mojang's approval. Use another way to sign in for now."
        "ms_failed" -> "Microsoft sign-in failed. Make sure the account has an Xbox profile, then try again."
        else -> "Sign-in didn't finish. Try again."
    }
}
