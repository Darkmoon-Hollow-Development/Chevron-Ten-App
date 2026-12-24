package xyz.chevronten.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import xyz.chevronten.app.data.Api
import xyz.chevronten.app.data.ApiException
import xyz.chevronten.app.data.ForumThread
import xyz.chevronten.app.data.GameEvent
import xyz.chevronten.app.data.ServerStatus
import xyz.chevronten.app.data.Session
import xyz.chevronten.app.data.SiteInfo
import xyz.chevronten.app.data.map
import xyz.chevronten.app.ui.Green
import xyz.chevronten.app.ui.Loaded
import xyz.chevronten.app.ui.Mute
import xyz.chevronten.app.ui.SectionCard
import xyz.chevronten.app.ui.StatusDot
import xyz.chevronten.app.ui.Toasts
import xyz.chevronten.app.ui.formatDateTime
import xyz.chevronten.app.ui.go
import xyz.chevronten.app.ui.openUrl
import xyz.chevronten.app.ui.parseIso
import xyz.chevronten.app.ui.rememberLoad
import xyz.chevronten.app.ui.timeAgo
import java.time.Instant

data class HomeData(val status: ServerStatus?, val site: SiteInfo?, val news: List<ForumThread>, val events: List<GameEvent>)

@Composable
fun HomeScreen(nav: NavController) {
    val context = LocalContext.current
    val user by Session.user.collectAsState()
    val h = rememberLoad {
        coroutineScope {
            val st = async { try { ServerStatus.of(Api.get("/server/status")) } catch (e: ApiException) { null } }
            val si = async { try { SiteInfo.of(Api.get("/site")) } catch (e: ApiException) { null } }
            val fo = async { try { Api.get("/forum").getJSONArray("threads").map { ForumThread.of(it) } } catch (e: ApiException) { emptyList() } }
            val ev = async { try { Api.get("/events").getJSONArray("events").map { GameEvent.of(it) } } catch (e: ApiException) { emptyList() } }
            val now = Instant.now()
            HomeData(st.await(), si.await(), fo.await().filter { it.category == "news" }.take(3),
                ev.await().filter { (parseIso(it.endsAt ?: it.startsAt) ?: now) >= now }.take(3))
        }
    }
    Loaded(h) { d ->
        val site = d.site
        LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val ann = site?.announcement
            if (ann != null) {
                item {
                    val annLink = site.announcementLink
                    SectionCard(Modifier.clickable(enabled = annLink != null) { annLink?.let { openUrl(context, it) } }) {
                        Text(ann, color = Green, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item { StatusCard(d.status, context) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (user == null) Button(onClick = { nav.go("register") }, modifier = Modifier.weight(1f)) { Text("Join") }
                    else Button(onClick = { nav.go("whitelist") }, modifier = Modifier.weight(1f)) { Text("Whitelist") }
                    OutlinedButton(onClick = { site?.mapUrl?.let { openUrl(context, it) } ?: Toasts.show("The live map isn't set up yet.") }, modifier = Modifier.weight(1f)) { Text("Live map") }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { nav.go("wiki") }, modifier = Modifier.weight(1f)) { Text("Guides") }
                    OutlinedButton(onClick = { site?.discordInvite?.let { openUrl(context, it) } ?: Toasts.show("No Discord invite yet.") }, modifier = Modifier.weight(1f)) {
                        val online = site?.discordOnline
                        Text(if (online != null) "Discord · $online" else "Discord")
                    }
                }
            }
            if (d.news.isNotEmpty()) {
                item { Text("Announcements", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp)) }
                items(d.news, key = { "n${it.id}" }) { t ->
                    SectionCard(Modifier.clickable { nav.go("thread/${t.id}") }) {
                        Text(t.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                        Text("${t.author ?: ""} · ${timeAgo(t.createdAt)}", color = Mute)
                    }
                }
            }
            if (d.events.isNotEmpty()) {
                item { Text("Coming up", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp)) }
                items(d.events, key = { "e${it.id}" }) { e ->
                    SectionCard(Modifier.clickable { nav.go("events") }) {
                        Text(e.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                        Text(formatDateTime(e.startsAt) + (e.location?.let { " · $it" } ?: ""), color = Mute)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCard(s: ServerStatus?, context: Context) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusDot(s?.state ?: "unknown"); Spacer(Modifier.width(10.dp))
            val label = when (s?.state) { "online" -> "Online"; "offline" -> "Offline"; "starting" -> "Starting"; "stopping" -> "Stopping"; else -> "Status unknown" }
            Text(label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if (s?.online != null) Text("${s.online} / ${s.max ?: "?"} players", color = Mute)
        }
        if (!s?.address.isNullOrBlank()) {
            Spacer(Modifier.padding(top = 10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Server address", color = Mute, style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s!!.address!!, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Server address", s.address))
                        Toasts.show("Address copied.")
                    }) { Text("Copy") }
                }
                Text("Whitelisted players only. Apply from the Whitelist button.", color = Mute, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
