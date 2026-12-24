package xyz.chevronten.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import xyz.chevronten.app.json.JSONArray
import xyz.chevronten.app.json.JSONObject
import xyz.chevronten.app.data.Api
import xyz.chevronten.app.data.ApiException
import xyz.chevronten.app.data.ChatMessage
import xyz.chevronten.app.data.Conversation
import xyz.chevronten.app.data.Notice
import xyz.chevronten.app.data.Player
import xyz.chevronten.app.data.Session
import xyz.chevronten.app.data.i
import xyz.chevronten.app.data.map
import xyz.chevronten.app.data.obj
import xyz.chevronten.app.data.s
import xyz.chevronten.app.ui.Avatar
import xyz.chevronten.app.ui.Bg3
import xyz.chevronten.app.ui.Green
import xyz.chevronten.app.ui.GreenDark
import xyz.chevronten.app.ui.Line
import xyz.chevronten.app.ui.Loaded
import xyz.chevronten.app.ui.Mute
import xyz.chevronten.app.ui.RoleBadge
import xyz.chevronten.app.ui.Toasts
import xyz.chevronten.app.ui.go
import xyz.chevronten.app.ui.rememberLoad
import xyz.chevronten.app.ui.routeFor
import xyz.chevronten.app.ui.timeAgo

@Composable
fun MessagesScreen(nav: NavController) {
    val user by Session.user.collectAsState()
    if (user == null) { SignInPrompt(nav, "Sign in to send and read private messages."); return }
    val h = rememberLoad { Api.get("/messages").getJSONArray("conversations").map { Conversation.of(it) } }
    Loaded(h) { list ->
        LazyColumn {
            if (list.isEmpty()) item { Text("No conversations yet. Open a player's profile and press Message.", color = Mute, modifier = Modifier.padding(24.dp)) }
            items(list, key = { it.id }) { c ->
                Row(Modifier.fillMaxWidth().clickable { nav.go("conv/${c.id}") }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(c.withName, c.withAvatar, 44.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.withName, fontWeight = FontWeight.Bold)
                        Text(c.last, color = Mute, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(timeAgo(c.lastAt), color = Mute, fontSize = 12.sp)
                        if (c.unread > 0) Text("${c.unread}", color = MaterialTheme.colorScheme.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(50)).background(Green).padding(horizontal = 8.dp, vertical = 1.dp))
                    }
                }
                HorizontalDivider(color = Line)
            }
        }
    }
}

private data class ConvPage(val withId: Int, val withName: String, val withAvatar: String?, val withRole: String?, val messages: List<ChatMessage>)

@Composable
fun ConversationScreen(nav: NavController, id: Int) {
    val user by Session.user.collectAsState()
    if (user == null) { SignInPrompt(nav, "Sign in to read your messages."); return }
    val h = rememberLoad(id) {
        val j = Api.get("/messages/$id"); val w = j.getJSONObject("conversation").obj("with")
        ConvPage(w?.i("id") ?: 0, w?.s("username") ?: "Deleted account", w?.s("avatar"), w?.s("role"), j.getJSONArray("messages").map { ChatMessage.of(it) })
    }
    LaunchedEffect(id) { while (true) { delay(20_000); h.reload() } } // new replies show up while the chat is open
    LaunchedEffect(h.data) { if (h.data != null) Session.refreshUnread() }
    var report by remember { mutableStateOf<ReportTarget?>(null) }
    report?.let { ReportDialog(it) { report = null } }
    Chat(nav, h.data?.let { it.withId to it.withName }, h.data?.withAvatar, h.data?.withRole, h.data?.messages, h.error,
        onReport = { h.data?.let { report = ReportTarget("player", it.withId, "Player: ${it.withName}") } },
        onSent = { h.reload() })
}

@Composable
fun NewMessageScreen(nav: NavController, uid: Int) {
    val user by Session.user.collectAsState()
    if (user == null) { SignInPrompt(nav, "Sign in to send messages."); return }
    val h = rememberLoad(uid) {
        // If a conversation with this player already exists, open it instead
        val existing = Api.get("/messages").getJSONArray("conversations").map { Conversation.of(it) }.firstOrNull { it.withId == uid }
        existing?.id to Player.of(Api.get("/players/$uid").getJSONObject("player"))
    }
    val d = h.data
    LaunchedEffect(d) { d?.first?.let { nav.popBackStack(); nav.go("conv/$it") } }
    if (d == null || d.first != null) { Loaded(h) { }; return }
    Chat(nav, uid to d.second.username, d.second.avatar, d.second.role, emptyList(), null, onReport = {}, onSent = { conv ->
        nav.popBackStack(); nav.go("conv/$conv")
    })
}

@Composable
private fun Chat(
    nav: NavController, with: Pair<Int, String>?, avatar: String?, role: String?, messages: List<ChatMessage>?, error: String?,
    onReport: () -> Unit, onSent: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var text by rememberSaveable { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    LaunchedEffect(messages?.size) { if (!messages.isNullOrEmpty()) listState.scrollToItem(messages.size - 1) }
    Column(Modifier.fillMaxSize().imePadding()) {
        if (with != null) Row(Modifier.fillMaxWidth().clickable { nav.go("player/${with.first}") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(with.second, avatar, 36.dp); Spacer(Modifier.width(10.dp))
            Text(with.second, fontWeight = FontWeight.Bold); Spacer(Modifier.width(6.dp)); RoleBadge(role)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onReport) { Text("Report", color = Mute) }
        }
        HorizontalDivider(color = Line)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                messages == null && error != null -> Text(error, color = Mute, modifier = Modifier.padding(24.dp))
                messages == null -> {}
                messages.isEmpty() -> Text("Say hello.", color = Mute, modifier = Modifier.padding(24.dp))
                else -> LazyColumn(state = listState, contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(messages, key = { it.id }) { m ->
                        Box(Modifier.fillMaxWidth(), contentAlignment = if (m.mine) Alignment.CenterEnd else Alignment.CenterStart) {
                            Column(Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(14.dp)).background(if (m.mine) GreenDark else Bg3).padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(m.body)
                                Text(timeAgo(m.at), color = Mute, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
        if (with != null) Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(text, { text = it.take(4000) }, placeholder = { Text("Write a message") }, modifier = Modifier.weight(1f), maxLines = 5,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
            IconButton(enabled = !sending && text.isNotBlank(), onClick = {
                sending = true
                scope.launch {
                    try {
                        val r = Api.post("/messages/to/${with.first}", JSONObject().put("body", text.trim()))
                        text = ""; onSent(r.optInt("conversation"))
                    } catch (e: ApiException) { Toasts.show(e.message ?: "Couldn't send.") }
                    sending = false
                }
            }) { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Green) }
        }
    }
}

@Composable
fun NotificationsScreen(nav: NavController) {
    val user by Session.user.collectAsState()
    if (user == null) { SignInPrompt(nav, "Sign in to see your notifications."); return }
    val scope = rememberCoroutineScope()
    val h = rememberLoad { Api.get("/notifications").getJSONArray("items").map { Notice.of(it) } }
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = {
                scope.launch {
                    try { Api.post("/notifications/read", JSONObject().put("all", true)); h.reload(); Session.refreshUnread() } catch (_: ApiException) { }
                }
            }) { Text("Mark all read") }
        }
        Loaded(h) { list ->
            LazyColumn {
                if (list.isEmpty()) item { Text("Nothing new.", color = Mute, modifier = Modifier.padding(24.dp)) }
                items(list, key = { it.id }) { n ->
                    Row(Modifier.fillMaxWidth().background(if (n.read) androidx.compose.ui.graphics.Color.Transparent else GreenDark.copy(alpha = 0.35f))
                        .clickable {
                            scope.launch {
                                try { Api.post("/notifications/read", JSONObject().put("ids", JSONArray(listOf(n.id)))); Session.refreshUnread() } catch (_: ApiException) { }
                            }
                            n.link?.let { nav.go(routeFor(it)) }
                        }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!n.read) { Box(Modifier.padding(end = 10.dp).clip(RoundedCornerShape(50)).background(Green).padding(4.dp)) }
                        Column(Modifier.weight(1f)) {
                            Text(n.text)
                            Text(timeAgo(n.at), color = Mute, fontSize = 12.sp)
                        }
                    }
                    HorizontalDivider(color = Line)
                }
            }
        }
    }
}
