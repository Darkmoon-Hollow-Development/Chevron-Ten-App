package xyz.chevronten.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import xyz.chevronten.app.data.ApiException
import xyz.chevronten.app.data.Session
import xyz.chevronten.app.notify.NotifyWorker
import xyz.chevronten.app.ui.AppRoot
import xyz.chevronten.app.ui.ChevronTheme
import xyz.chevronten.app.ui.Toasts

class MainActivity : ComponentActivity() {
    companion object {
        /** A place to go next, from a tapped notification or a finished sign-in ("t-12", "conv-3", "home"…). */
        val pendingLink = MutableStateFlow<String?>(null)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handle(intent)
        setContent { ChevronTheme { AppRoot() } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(i: Intent?) {
        if (i == null) return
        i.getStringExtra(NotifyWorker.EXTRA_LINK)?.let { pendingLink.value = it; i.removeExtra(NotifyWorker.EXTRA_LINK) }
        val data = i.data ?: return
        if (data.scheme != "chevronten" || data.host != "auth") return
        i.data = null
        val token = data.getQueryParameter("token")
        val error = data.getQueryParameter("error")
        lifecycleScope.launch {
            if (token != null) {
                try {
                    Session.finishBrowserSignIn(token)
                    Toasts.show("Signed in as ${Session.user.value?.username ?: "you"}.")
                    pendingLink.value = "home"
                } catch (e: ApiException) { Toasts.show(e.message ?: "Sign-in failed. Try again.") }
            } else Toasts.show(signInError(error))
        }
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
