package xyz.chevronten.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import xyz.chevronten.app.notify.NotifyWorker
import xyz.chevronten.app.ui.AppRoot
import xyz.chevronten.app.ui.ChevronTheme
import java.lang.ref.WeakReference

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        (platform as AndroidPlatform).activity = WeakReference(this)
        handle(intent)
        setContent { ChevronTheme { AppRoot() } }
    }

    override fun onResume() {
        super.onResume()
        (platform as AndroidPlatform).activity = WeakReference(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(i: Intent?) {
        if (i == null) return
        i.getStringExtra(NotifyWorker.EXTRA_LINK)?.let { Links.pending.value = it; i.removeExtra(NotifyWorker.EXTRA_LINK) }
        val data = i.data ?: return
        if (data.scheme != "chevronten" || data.host != "auth") return
        i.data = null
        lifecycleScope.launch { Links.handleAuthUrl(data.toString()) }
    }
}
