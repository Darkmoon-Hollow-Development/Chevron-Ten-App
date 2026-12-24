package xyz.chevronten.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import xyz.chevronten.app.json.JSONArray
import xyz.chevronten.app.json.JSONObject
import xyz.chevronten.app.data.Api
import xyz.chevronten.app.data.ApiException
import xyz.chevronten.app.data.FORUM_CATS
import xyz.chevronten.app.data.ForumThread
import xyz.chevronten.app.data.Poll
import xyz.chevronten.app.data.Post
import xyz.chevronten.app.data.REACTIONS
import xyz.chevronten.app.data.Session
import xyz.chevronten.app.data.ThreadPage
import xyz.chevronten.app.data.catName
import xyz.chevronten.app.data.map
import xyz.chevronten.app.data.obj
import xyz.chevronten.app.ui.Avatar
import xyz.chevronten.app.ui.Bg2
import xyz.chevronten.app.ui.Gold
import xyz.chevronten.app.ui.Green
import xyz.chevronten.app.ui.GreenDark
import xyz.chevronten.app.ui.Line
import xyz.chevronten.app.ui.Loaded
import xyz.chevronten.app.ui.Mute
import xyz.chevronten.app.ui.PostBody
import xyz.chevronten.app.ui.RoleBadge
import xyz.chevronten.app.ui.SectionCard
import xyz.chevronten.app.ui.SupporterBadge
import xyz.chevronten.app.ui.Tag
import xyz.chevronten.app.ui.Toasts
import xyz.chevronten.app.ui.formatDate
import xyz.chevronten.app.ui.go
import xyz.chevronten.app.ui.rememberLoad
import xyz.chevronten.app.ui.timeAgo

@Composable
fun ForumScreen(nav: NavController) {
    val user by Session.user.collectAsState()
    var cat by rememberSaveable { mutableStateOf("all") }
    val h = rememberLoad { Api.get("/forum").getJSONArray("threads").map { ForumThread.of(it) } }
    Box(Modifier.fillMaxSize()) {
        Column {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("all" to "All") + FORUM_CATS) { (id, name) ->
                    FilterChip(selected = cat == id, onClick = { cat = id }, label = { Text(name) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GreenDark, selectedLabelColor = Green))
                }
            }
            Loaded(h) { all ->
                val list = if (cat == "all") all else all.filter { it.category == cat }
                LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                    if (list.isEmpty()) item { Text("No threads here yet. Start one.", color = Mute, modifier = Modifier.padding(24.dp)) }
                    items(list, key = { it.id }) { t ->
                        Row(Modifier.fillMaxWidth().clickable { nav.go("thread/${t.id}") }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Avatar(t.author, t.authorAvatar, 40.dp); Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (t.pinned) { Tag("Pinned", Gold, androidx.compose.ui.graphics.Color(0xFF3A2C12)); Spacer(Modifier.width(6.dp)) }
                                    if (t.locked) { Tag("Locked", Mute, Bg2); Spacer(Modifier.width(6.dp)) }
                                    Text(t.title, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Text("${catName(t.category)} · ${t.author ?: ""} · ${timeAgo(t.lastAt)}", color = Mute, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${t.replies}", fontWeight = FontWeight.Bold); Text("replies", color = Mute, fontSize = 11.sp)
                            }
                        }
                        HorizontalDivider(color = Line)
                    }
                }
            }
        }
        if (user != null) FloatingActionButton(onClick = { nav.go("newthread") }, containerColor = Green,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)) { Icon(Icons.Filled.Add, contentDescription = "New thread") }
    }
}

@Composable
fun ThreadScreen(nav: NavController, id: Int) {
    val user by Session.user.collectAsState()
    val scope = rememberCoroutineScope()
    var reply by rememberSaveable { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<ReportTarget?>(null) }
    val h = rememberLoad(id) {
        val j = Api.get("/forum/threads/$id")
        ThreadPage(ForumThread.of(j.getJSONObject("thread")), j.optBoolean("canModerate"),
            j.obj("poll")?.let { Poll.of(it) }, j.getJSONArray("posts").map { Post.of(it) })
    }
    report?.let { ReportDialog(it) { report = null } }
    Column(Modifier.fillMaxSize().imePadding()) {
        Box(Modifier.weight(1f)) {
            Loaded(h) { page ->
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Text(page.thread.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(catName(page.thread.category) + if (page.thread.locked) " · Locked" else "", color = Mute)
                    }
                    page.poll?.let { p -> item { PollCard(p, user != null) { h.reload() } } }
                    items(page.posts, key = { it.id }) { p ->
                        PostCard(p, signedIn = user != null,
                            onAuthor = { if (p.authorId > 0) nav.go("player/${p.authorId}") },
                            onReact = { kind ->
                                scope.launch {
                                    try { Api.post("/forum/posts/${p.id}/react", JSONObject().put("kind", kind)); h.reload() }
                                    catch (e: ApiException) { Toasts.show(e.message ?: "Couldn't react.") }
                                }
                            },
                            onQuote = {
                                val quoted = p.body.split("\n").filterNot { it.startsWith(">") }.joinToString("\n").trim().take(600)
                                    .split("\n").joinToString("\n") { "> $it" }
                                reply = (if (reply.isBlank()) "" else reply.trimEnd() + "\n\n") + "> @${p.author} wrote:\n$quoted\n\n"
                            },
                            onReport = { report = ReportTarget("post", p.id, "Post by ${p.author}") },
                            onDelete = if (p.mine || page.canModerate) ({
                                scope.launch {
                                    try { Api.delete("/forum/posts/${p.id}"); h.reload() } catch (e: ApiException) { Toasts.show(e.message ?: "Couldn't delete.") }
                                }
                            }) else null,
                        )
                    }
                    if (user != null) item {
                        TextButton(onClick = { report = ReportTarget("thread", page.thread.id, "Thread: ${page.thread.title}") }) { Text("Report thread", color = Mute) }
                    }
                }
            }
        }
        val page = h.data
        when {
            user == null -> Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.Center) {
                Button(onClick = { nav.go("login") }) { Text("Sign in to reply") }
            }
            page != null && page.thread.locked && !page.canModerate -> Text("This thread is locked.", color = Mute, modifier = Modifier.padding(16.dp))
            page != null -> Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(reply, { reply = it.take(10000) }, placeholder = { Text("Write a reply") }, modifier = Modifier.weight(1f), maxLines = 6,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                IconButton(enabled = !sending && reply.trim().length >= 2, onClick = {
                    sending = true
                    scope.launch {
                        try { Api.post("/forum/threads/$id/posts", JSONObject().put("body", reply.trim())); reply = ""; h.reload() }
                        catch (e: ApiException) { Toasts.show(e.message ?: "Couldn't post.") }
                        sending = false
                    }
                }) { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send reply", tint = Green) }
            }
        }
    }
}

@Composable
private fun PostCard(
    p: Post, signedIn: Boolean, onAuthor: () -> Unit, onReact: (String) -> Unit, onQuote: () -> Unit,
    onReport: () -> Unit, onDelete: (() -> Unit)?,
) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable(onClick = onAuthor)) {
            Avatar(p.author, p.authorAvatar, 36.dp); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(p.author, fontWeight = FontWeight.Bold); RoleBadge(p.authorRole); SupporterBadge(p.authorSupporter)
                }
                Text(timeAgo(p.createdAt), color = Mute, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        PostBody(p.body)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((kind, emoji) in REACTIONS) {
                val r = p.reactions.firstOrNull { it.kind == kind }
                val label = emoji + if ((r?.n ?: 0) > 0) " ${r!!.n}" else ""
                FilterChip(selected = r?.mine == true, onClick = { if (signedIn) onReact(kind) else Toasts.show("Sign in to react.") }, label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GreenDark, selectedLabelColor = Green))
            }
        }
        if (signedIn) Row {
            TextButton(onClick = onQuote) { Text("Quote") }
            if (!p.mine) TextButton(onClick = onReport) { Text("Report", color = Mute) }
            if (onDelete != null) TextButton(onClick = onDelete) { Text("Delete", color = Mute) }
        }
    }
}

@Composable
private fun PollCard(p: Poll, signedIn: Boolean, onVoted: () -> Unit) {
    val scope = rememberCoroutineScope()
    var editing by remember(p.id) { mutableStateOf(false) }
    var picked by remember(p.id, p.mine) { mutableStateOf(p.mine.toSet()) }
    val total = maxOf(1, p.options.sumOf { it.votes })
    val canVote = signedIn && !p.closed
    val showResults = !editing && (p.mine.isNotEmpty() || !canVote)
    SectionCard {
        Text("📊 ${p.question}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        if (showResults) {
            for (o in p.options) {
                val pct = o.votes.toFloat() / total
                Column(Modifier.padding(vertical = 5.dp)) {
                    Row { Text(o.text + if (o.id in p.mine) "  ✓" else "", modifier = Modifier.weight(1f), fontWeight = if (o.id in p.mine) FontWeight.Bold else FontWeight.Normal); Text("${(pct * 100).toInt()}% · ${o.votes}", color = Mute) }
                    LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), color = Green, trackColor = Line)
                }
            }
        } else {
            for (o in p.options) {
                val on = o.id in picked
                Row(Modifier.fillMaxWidth().then(
                    if (p.multi) Modifier.toggleable(on, role = Role.Checkbox) { picked = if (it) picked + o.id else picked - o.id }
                    else Modifier.selectable(on, role = Role.RadioButton) { picked = setOf(o.id) }
                ).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (p.multi) Checkbox(on, null) else RadioButton(on, null)
                    Text(o.text, Modifier.padding(start = 8.dp))
                }
            }
            Button(enabled = picked.isNotEmpty(), onClick = {
                scope.launch {
                    try { Api.post("/polls/${p.id}/vote", JSONObject().put("options", JSONArray(picked.toList()))); editing = false; onVoted() }
                    catch (e: ApiException) { Toasts.show(e.message ?: "Couldn't vote.") }
                }
            }) { Text("Vote") }
        }
        val bits = mutableListOf("${p.voters} voter" + if (p.voters == 1) "" else "s")
        if (p.multi) bits.add("more than one choice")
        if (p.closed) bits.add("closed") else if (p.closesAt != null) bits.add("closes ${formatDate(p.closesAt)}")
        Text(bits.joinToString(" · "), color = Mute, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
        if (canVote && showResults && p.mine.isNotEmpty()) TextButton(onClick = { editing = true }) { Text("Change my vote") }
        if (!signedIn && !p.closed) Text("Sign in to vote.", color = Mute, fontSize = 13.sp)
    }
}

@Composable
fun NewThreadScreen(nav: NavController) {
    val user by Session.user.collectAsState()
    if (user == null) { SignInPrompt(nav, "Sign in to start a thread."); return }
    val scope = rememberCoroutineScope()
    val cats = FORUM_CATS.filter { it.first != "news" || (user?.rank ?: 0) >= 2 }
    var cat by rememberSaveable { mutableStateOf(if ((user?.rank ?: 0) >= 2) "news" else "general") }
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var withPoll by rememberSaveable { mutableStateOf(false) }
    var question by rememberSaveable { mutableStateOf("") }
    var options by rememberSaveable { mutableStateOf("") }
    var multi by rememberSaveable { mutableStateOf(false) }
    var days by rememberSaveable { mutableStateOf(7) }
    var sending by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Category", color = Mute)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(cats) { (id, name) ->
                FilterChip(selected = cat == id, onClick = { cat = id }, label = { Text(name) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GreenDark, selectedLabelColor = Green))
            }
        }
        OutlinedTextField(title, { title = it.take(120) }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
        OutlinedTextField(body, { body = it.take(10000) }, label = { Text("Post") }, modifier = Modifier.fillMaxWidth(), minLines = 6,
            supportingText = { Text("Start a line with > to quote. Link crash logs instead of pasting them.") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.toggleable(withPoll, role = Role.Switch) { withPoll = it }) {
            Text("Add a poll", Modifier.weight(1f)); Switch(withPoll, null)
        }
        if (withPoll) {
            OutlinedTextField(question, { question = it.take(200) }, label = { Text("Question") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(options, { options = it }, label = { Text("Options, one per line (2 to 10)") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            Text("Closes", color = Mute)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(0 to "Never", 1 to "1 day", 3 to "3 days", 7 to "1 week", 30 to "30 days")) { (d, label) ->
                    FilterChip(selected = days == d, onClick = { days = d }, label = { Text(label) })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.toggleable(multi, role = Role.Checkbox) { multi = it }) {
                Checkbox(multi, null); Text("Players can pick more than one", Modifier.padding(start = 8.dp))
            }
        }
        Button(enabled = !sending, modifier = Modifier.fillMaxWidth(), onClick = {
            val opts = options.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
            when {
                title.trim().length < 4 -> Toasts.show("Give the thread a clear title.")
                body.trim().length < 10 -> Toasts.show("Write a bit more in your post.")
                withPoll && (question.trim().length < 3 || opts.size < 2) -> Toasts.show("A poll needs a question and at least two options.")
                withPoll && opts.size > 10 -> Toasts.show("A poll can have up to 10 options.")
                else -> {
                    sending = true
                    scope.launch {
                        try {
                            val b = JSONObject().put("category", cat).put("title", title.trim()).put("body", body.trim())
                            if (withPoll) b.put("poll", JSONObject().put("question", question.trim()).put("options", JSONArray(opts)).put("days", days).put("multi", multi))
                            val r = Api.post("/forum/threads", b)
                            val newId = r.optJSONObject("thread")?.optInt("id") ?: 0
                            nav.popBackStack()
                            if (newId > 0) nav.go("thread/$newId")
                        } catch (e: ApiException) { Toasts.show(e.message ?: "Couldn't post the thread."); sending = false }
                    }
                }
            }
        }) { Text("Post thread") }
    }
}
