package xyz.chevronten.app.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import org.json.JSONObject
import xyz.chevronten.app.R
import xyz.chevronten.app.data.API
import xyz.chevronten.app.data.Api
import xyz.chevronten.app.data.ApiException
import xyz.chevronten.app.data.BUG_TYPES
import xyz.chevronten.app.data.EXPERIENCE
import xyz.chevronten.app.data.SITE
import xyz.chevronten.app.data.Session
import xyz.chevronten.app.data.TICKET_CATS
import xyz.chevronten.app.data.Ticket
import xyz.chevronten.app.data.TicketMessage
import xyz.chevronten.app.data.WhitelistApp
import xyz.chevronten.app.data.map
import xyz.chevronten.app.data.obj
import xyz.chevronten.app.ui.Avatar
import xyz.chevronten.app.ui.Bg3
import xyz.chevronten.app.ui.Gold
import xyz.chevronten.app.ui.Green
import xyz.chevronten.app.ui.GreenDark
import xyz.chevronten.app.ui.Line
import xyz.chevronten.app.ui.Loaded
import xyz.chevronten.app.ui.Mute
import xyz.chevronten.app.ui.Red
import xyz.chevronten.app.ui.RoleBadge
import xyz.chevronten.app.ui.SectionCard
import xyz.chevronten.app.ui.SupporterBadge
import xyz.chevronten.app.ui.Tag
import xyz.chevronten.app.ui.Toasts
import xyz.chevronten.app.ui.formatDate
import xyz.chevronten.app.ui.go
import xyz.chevronten.app.ui.openUrl
import xyz.chevronten.app.ui.rememberLoad
import xyz.chevronten.app.ui.timeAgo

/* ---------- sign in ---------- */
@Composable
fun LoginScreen(nav: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var login by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val providers = rememberLoad { Api.get("/auth/providers") }
    fun submit() {
        if (login.isBlank() || pass.isBlank()) { Toasts.show("Enter your email or username and password."); return }
        busy = true
        scope.launch {
            try { Session.signIn(login.trim(), pass); nav.popBackStack(); Toasts.show("Welcome back, ${Session.user.value?.username}.") }
            catch (e: ApiException) { Toasts.show(e.message ?: "Couldn't sign in.") }
            busy = false
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painterResource(R.drawable.logo_gate), contentDescription = null, modifier = Modifier.size(96.dp))
        Spacer(Modifier.height(10.dp))
        Text("Sign in to Chevron Ten", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))
        val p = providers.data
        val opts = listOf("discord" to "Continue with Discord", "google" to "Continue with Google", "microsoft" to "Continue with Microsoft")
            .filter { p?.optBoolean(it.first, false) ?: false }
        for ((id, label) in opts) {
            OutlinedButton(onClick = { openUrl(context, "$API/auth/$id?app=1") }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text(label) }
        }
        if (opts.isNotEmpty()) {
            Text("Microsoft links your real Minecraft name.", color = Mute, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 16.dp)) {
                HorizontalDivider(Modifier.weight(1f), color = Line); Text("  or  ", color = Mute); HorizontalDivider(Modifier.weight(1f), color = Line)
            }
        }
        OutlinedTextField(login, { login = it }, label = { Text("Email or username") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next))
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(pass, { pass = it }, label = { Text("Password") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { submit() }))
        Spacer(Modifier.height(16.dp))
        Button(onClick = { submit() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Sign in") }
        TextButton(onClick = { openUrl(context, "$SITE/#reset") }) { Text("Forgot your password?") }
        TextButton(onClick = { nav.popBackStack(); nav.go("register") }) { Text("New here? Create an account") }
    }
}

@Composable
fun RegisterScreen(nav: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var username by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    var mc by rememberSaveable { mutableStateOf("") }
    var agree by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Create your account", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Free. You can also sign in with Discord, Google or Microsoft from the sign-in screen.", color = Mute)
        OutlinedTextField(username, { username = it.take(24) }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            supportingText = { Text("3 to 24 letters, numbers, dots, dashes or underscores") })
        OutlinedTextField(email, { email = it.take(190) }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
        OutlinedTextField(pass, { pass = it }, label = { Text("Password") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            supportingText = { Text("At least 8 characters") })
        OutlinedTextField(mc, { mc = it.take(16) }, label = { Text("Minecraft name (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.toggleable(agree, role = Role.Checkbox) { agree = it }) {
            androidx.compose.material3.Checkbox(agree, null)
            Text("I agree to the server rules and the privacy policy", Modifier.padding(start = 8.dp))
        }
        Row {
            TextButton(onClick = { nav.go("rules") }) { Text("Read the rules") }
            TextButton(onClick = { openUrl(context, "$SITE/#privacy") }) { Text("Privacy policy") }
        }
        Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
            when {
                !Regex("^[A-Za-z0-9_.-]{3,24}$").matches(username) -> Toasts.show("Usernames are 3 to 24 letters, numbers, dots, dashes or underscores.")
                !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> Toasts.show("Enter a valid email address.")
                pass.length < 8 -> Toasts.show("Use a password of at least 8 characters.")
                !agree -> Toasts.show("Agree to the rules and privacy policy to continue.")
                else -> {
                    busy = true
                    scope.launch {
                        try { Session.register(username, email.trim(), pass, mc.trim()); nav.popBackStack(); Toasts.show("Welcome to Chevron Ten, $username!") }
                        catch (e: ApiException) { Toasts.show(e.message ?: "Couldn't create the account.") }
                        busy = false
                    }
                }
            }
        }) { Text("Create account") }
    }
}

/* ---------- account ---------- */
@Composable
fun AccountScreen(nav: NavController) {
    val context = LocalContext.current
    val user by Session.user.collectAsState()
    val u = user ?: run { SignInPrompt(nav, "Sign in to manage your account."); return }
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("c10_app", 0) }
    var push by remember { mutableStateOf(prefs.getBoolean("push", true)) }
    var bio by rememberSaveable(u.id) { mutableStateOf(u.bio ?: "") }
    var mc by rememberSaveable(u.id) { mutableStateOf(u.minecraft ?: "") }
    var discord by rememberSaveable(u.id) { mutableStateOf(u.discord ?: "") }
    var saving by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(u.username, u.avatar, 64.dp); Spacer(Modifier.width(14.dp))
            Column {
                Text(u.username, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { RoleBadge(u.role); SupporterBadge(u.supporter) }
                Text(u.email ?: "", color = Mute)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { nav.go("player/${u.id}") }) { Text("My profile") }
            OutlinedButton(onClick = { nav.go("whitelist") }) { Text("Whitelist") }
            OutlinedButton(onClick = { nav.go("tickets") }) { Text("Tickets") }
        }
        SectionCard {
            Text("Profile", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(mc, { mc = it.take(16) }, label = { Text("Minecraft name") }, singleLine = true, enabled = !u.minecraftVerified, modifier = Modifier.fillMaxWidth(),
                supportingText = { if (u.minecraftVerified) Text("Verified through Microsoft") })
            OutlinedTextField(discord, { discord = it.take(64) }, label = { Text("Discord username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(bio, { bio = it.take(400) }, label = { Text("About you") }, minLines = 3, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
            Button(enabled = !saving, onClick = {
                saving = true
                scope.launch {
                    try {
                        Session.setUser(Api.patch("/me", JSONObject().put("username", u.username).put("minecraft", mc.trim()).put("discord", discord.trim())
                            .put("timezone", u.timezone ?: "").put("bio", bio.trim())))
                        Toasts.show("Profile saved.")
                    } catch (e: ApiException) { Toasts.show(e.message ?: "Couldn't save.") }
                    saving = false
                }
            }) { Text("Save profile") }
        }
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.toggleable(push, role = Role.Switch) {
                push = it; prefs.edit().putBoolean("push", it).apply()
            }) {
                Column(Modifier.weight(1f)) {
                    Text("Phone notifications", fontWeight = FontWeight.Bold)
                    Text("Replies, messages, ticket replies and whitelist decisions. Checked about every 15 minutes.", color = Mute, fontSize = 13.sp)
                }
                Switch(push, null)
            }
        }
        SectionCard {
            Text("More account settings", fontWeight = FontWeight.Bold)
            Text("Change your username, password, email, linked accounts and profile picture on the website.", color = Mute)
            TextButton(onClick = { openUrl(context, "$SITE/#settings") }) { Text("Open account settings") }
        }
        OutlinedButton(onClick = { scope.launch { Session.signOut(); nav.popBackStack(); Toasts.show("Signed out.") } }, modifier = Modifier.fillMaxWidth()) { Text("Sign out") }
        TextButton(onClick = { nav.go("deleteaccount") }, modifier = Modifier.fillMaxWidth()) { Text("Delete my account", color = Red) }
    }
}

@Composable
fun DeleteAccountScreen(nav: NavController) {
    val user by Session.user.collectAsState()
    val u = user ?: run { SignInPrompt(nav, "Sign in to delete your account."); return }
    val scope = rememberCoroutineScope()
    var confirm by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Delete your account", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("This permanently deletes your Chevron Ten account, along with your forum posts, messages, tickets, whitelist applications, screenshots and gate addresses. It can't be undone.")
        Text("Your whitelist spot on the game server is removed by staff separately.", color = Mute)
        OutlinedTextField(confirm, { confirm = it }, label = { Text("Type your username (${u.username}) to confirm") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (u.hasPassword) OutlinedTextField(pass, { pass = it }, label = { Text("Your password") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
        Button(enabled = !busy && confirm == u.username, colors = ButtonDefaults.buttonColors(containerColor = Red, contentColor = Color.Black), modifier = Modifier.fillMaxWidth(), onClick = {
            busy = true
            scope.launch {
                try {
                    Api.delete("/me", JSONObject().put("confirm", confirm).put("current", pass))
                    Session.signedOutByServer(); nav.popBackStack("home", false); Toasts.show("Your account was deleted.")
                } catch (e: ApiException) { Toasts.show(e.message ?: "Couldn't delete the account."); busy = false }
            }
        }) { Text("Delete my account forever") }
    }
}

/* ---------- whitelist ---------- */
@Composable
fun WhitelistScreen(nav: NavController) {
    val user by Session.user.collectAsState()
    if (user == null) { SignInPrompt(nav, "Sign in to apply for the whitelist."); return }
    val scope = rememberCoroutineScope()
    val h = rememberLoad { Api.get("/whitelist").obj("application")?.let { WhitelistApp.of(it) } ?: WhitelistApp("none", "", null, null, null, null) }
    Loaded(h) { app ->
        var mc by rememberSaveable { mutableStateOf(app.minecraft.ifBlank { user?.minecraft ?: "" }) }
        var discord by rememberSaveable { mutableStateOf(app.discord ?: user?.discord ?: "") }
        var exp by rememberSaveable { mutableStateOf(app.experience ?: "") }
        var why by rememberSaveable { mutableStateOf(app.reason ?: "") }
        var busy by remember { mutableStateOf(false) }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (app.status) {
                "approved" -> SectionCard { Text("You're on the whitelist! ✓", fontWeight = FontWeight.Bold, color = Green); Text("${app.minecraft} can join the server.", color = Mute) }
                "pending" -> SectionCard { Text("Application pending", fontWeight = FontWeight.Bold, color = Gold); Text("Sent ${timeAgo(app.submittedAt)}. Staff review applications, usually within a day. You can update it below.", color = Mute) }
                "denied", "rejected" -> SectionCard { Text("Not approved this time", fontWeight = FontWeight.Bold, color = Red); Text("You can apply again, or open a ticket to ask why.", color = Mute) }
                else -> Text("Apply to play on the official server. Staff review every application.", color = Mute)
            }
            if (app.status != "approved") {
                OutlinedTextField(mc, { mc = it.take(16) }, label = { Text("Minecraft Java name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(discord, { discord = it.take(64) }, label = { Text("Discord username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Modded experience", color = Mute)
                for (e in EXPERIENCE) FilterChip(selected = exp == e, onClick = { exp = e }, label = { Text(e) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GreenDark, selectedLabelColor = Green))
                OutlinedTextField(why, { why = it.take(1000) }, label = { Text("Why do you want to join?") }, minLines = 4, modifier = Modifier.fillMaxWidth(),
                    supportingText = { Text("${why.length} / 30 characters minimum") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                    busy = true
                    scope.launch {
                        try {
                            Api.post("/whitelist", JSONObject().put("minecraft", mc.trim()).put("discord", discord.trim()).put("experience", exp).put("reason", why.trim()))
                            Toasts.show("Application sent."); h.reload()
                        } catch (e: ApiException) { Toasts.show(e.message ?: "Couldn't send.") }
                        busy = false
                    }
                }) { Text(if (app.status == "pending") "Update application" else "Send application") }
            }
        }
    }
}

/* ---------- tickets ---------- */
@Composable
fun TicketsScreen(nav: NavController) {
    val user by Session.user.collectAsState()
    if (user == null) { SignInPrompt(nav, "Sign in to open a support ticket."); return }
    val h = rememberLoad { Api.get("/tickets").getJSONArray("tickets").map { Ticket.of(it) } }
    Column {
        Button(onClick = { nav.go("newticket") }, modifier = Modifier.fillMaxWidth().padding(16.dp)) { Text("Open a new ticket") }
        Loaded(h) { list ->
            LazyColumn {
                if (list.isEmpty()) item { Text("No tickets yet.", color = Mute, modifier = Modifier.padding(24.dp)) }
                items(list, key = { it.id }) { t ->
                    Row(Modifier.fillMaxWidth().clickable { nav.go("ticket/${t.id}") }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(t.subject, fontWeight = FontWeight.SemiBold); Text("${t.category} · ${timeAgo(t.updatedAt)}", color = Mute, fontSize = 13.sp) }
                        StatusTag(t.status)
                    }
                    HorizontalDivider(color = Line)
                }
            }
        }
    }
}

@Composable
private fun StatusTag(status: String) = when (status) {
    "answered" -> Tag("Answered", Green, GreenDark)
    "closed" -> Tag("Closed", Mute, Bg3)
    else -> Tag("Open", Gold, Color(0xFF3A2C12))
}

@Composable
fun TicketScreen(nav: NavController, id: Int) {
    val scope = rememberCoroutineScope()
    var reply by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val h = rememberLoad(id) {
        val j = Api.get("/tickets/$id")
        Ticket.of(j.getJSONObject("ticket")) to j.getJSONArray("messages").map { TicketMessage.of(it) }
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        Box(Modifier.weight(1f)) {
            Loaded(h) { (t, msgs) ->
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(t.subject, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); StatusTag(t.status)
                        }
                        Text("${t.category} · opened ${formatDate(t.createdAt)}", color = Mute)
                    }
                    items(msgs) { m ->
                        SectionCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(m.author, m.avatar, 32.dp); Spacer(Modifier.width(10.dp))
                                Text(m.author, fontWeight = FontWeight.Bold); Spacer(Modifier.width(6.dp))
                                if (m.staff) Tag("Staff", Green, GreenDark)
                                Spacer(Modifier.weight(1f)); Text(timeAgo(m.createdAt), color = Mute, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(8.dp)); Text(m.body)
                        }
                    }
                }
            }
        }
        val t = h.data?.first
        if (t != null && t.status != "closed") Column(Modifier.fillMaxWidth().padding(8.dp)) {
            OutlinedTextField(reply, { reply = it.take(5000) }, placeholder = { Text("Write a reply") }, modifier = Modifier.fillMaxWidth(), maxLines = 6,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                Button(enabled = !busy && reply.trim().length >= 2, onClick = {
                    busy = true
                    scope.launch {
                        try { Api.post("/tickets/$id/messages", JSONObject().put("body", reply.trim())); reply = ""; h.reload() }
                        catch (e: ApiException) { Toasts.show(e.message ?: "Couldn't send.") }
                        busy = false
                    }
                }) { Text("Send reply") }
                OutlinedButton(onClick = {
                    scope.launch {
                        try { Api.post("/tickets/$id/close"); h.reload(); Toasts.show("Ticket closed.") } catch (e: ApiException) { Toasts.show(e.message ?: "Couldn't close.") }
                    }
                }) { Text("Close ticket") }
            }
        } else if (t != null) Text("This ticket is closed. Open a new one if you need more help.", color = Mute, modifier = Modifier.padding(16.dp))
    }
}

@Composable
fun NewTicketScreen(nav: NavController) {
    val user by Session.user.collectAsState()
    if (user == null) { SignInPrompt(nav, "Sign in to open a support ticket."); return }
    val scope = rememberCoroutineScope()
    var cat by rememberSaveable { mutableStateOf(TICKET_CATS[0]) }
    var subject by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Category", color = Mute)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TICKET_CATS) { c -> FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GreenDark, selectedLabelColor = Green)) }
        }
        OutlinedTextField(subject, { subject = it.take(120) }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(body, { body = it.take(5000) }, label = { Text("How can staff help?") }, minLines = 6, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
        Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
            busy = true
            scope.launch {
                try {
                    val r = Api.post("/tickets", JSONObject().put("category", cat).put("subject", subject.trim()).put("body", body.trim()))
                    val newId = r.optJSONObject("ticket")?.optInt("id") ?: r.optInt("id")
                    Toasts.show("Ticket opened. Staff will reply here.")
                    nav.popBackStack(); if (newId > 0) nav.go("ticket/$newId")
                } catch (e: ApiException) { Toasts.show(e.message ?: "Couldn't open the ticket."); busy = false }
            }
        }) { Text("Open ticket") }
    }
}

/* ---------- bug report ---------- */
@Composable
fun BugReportScreen(nav: NavController) {
    val user by Session.user.collectAsState()
    if (user == null) { SignInPrompt(nav, "Sign in to report a bug."); return }
    val scope = rememberCoroutineScope()
    var type by rememberSaveable { mutableStateOf(BUG_TYPES[1]) }
    var title by rememberSaveable { mutableStateOf("") }
    var version by rememberSaveable { mutableStateOf("") }
    var desc by rememberSaveable { mutableStateOf("") }
    var log by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = { nav.go("issues") }) { Text("Check the known issues first") }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BUG_TYPES) { t -> FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GreenDark, selectedLabelColor = Green)) }
        }
        OutlinedTextField(title, { title = it.take(120) }, label = { Text("Short title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(version, { version = it.take(20) }, label = { Text("Pack version (e.g. 5.2)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(desc, { desc = it.take(5000) }, label = { Text("What happened, and how to make it happen again") }, minLines = 5, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
        OutlinedTextField(log, { log = it.take(500) }, label = { Text("Crash log link (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            supportingText = { Text("Upload the log to mclo.gs or pastebin and paste the https link") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
        Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
            busy = true
            scope.launch {
                try {
                    Api.post("/bugs", JSONObject().put("title", title.trim()).put("type", type).put("version", version.trim()).put("description", desc.trim()).put("log", log.trim()))
                    Toasts.show("Thanks! Bug report sent."); nav.popBackStack()
                } catch (e: ApiException) { Toasts.show(e.message ?: "Couldn't send."); busy = false }
            }
        }) { Text("Send report") }
    }
}
