package xyz.chevronten.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import xyz.chevronten.app.BuildConfigInfo
import xyz.chevronten.app.data.Api
import xyz.chevronten.app.data.ApiException
import xyz.chevronten.app.data.GameEvent
import xyz.chevronten.app.data.Gate
import xyz.chevronten.app.data.KnownIssue
import xyz.chevronten.app.data.LeaderRow
import xyz.chevronten.app.data.ModEntry
import xyz.chevronten.app.data.Release
import xyz.chevronten.app.data.SITE
import xyz.chevronten.app.data.Session
import xyz.chevronten.app.data.Shot
import xyz.chevronten.app.data.SiteInfo
import xyz.chevronten.app.data.StaffMember
import xyz.chevronten.app.data.User
import xyz.chevronten.app.data.WikiEntry
import xyz.chevronten.app.data.WikiPage
import xyz.chevronten.app.data.map
import xyz.chevronten.app.data.s
import xyz.chevronten.app.ui.Avatar
import xyz.chevronten.app.ui.Bg3
import xyz.chevronten.app.ui.Gold
import xyz.chevronten.app.ui.Green
import xyz.chevronten.app.ui.GreenDark
import xyz.chevronten.app.ui.Line
import xyz.chevronten.app.ui.Loaded
import xyz.chevronten.app.ui.Markdown
import xyz.chevronten.app.ui.Mute
import xyz.chevronten.app.ui.RoleBadge
import xyz.chevronten.app.ui.SectionCard
import xyz.chevronten.app.ui.SupporterBadge
import xyz.chevronten.app.ui.Tag
import xyz.chevronten.app.ui.Toasts
import xyz.chevronten.app.ui.formatDate
import xyz.chevronten.app.ui.formatDateTime
import xyz.chevronten.app.ui.go
import xyz.chevronten.app.ui.openUrl
import xyz.chevronten.app.ui.parseIso
import xyz.chevronten.app.ui.rememberLoad
import xyz.chevronten.app.ui.timeAgo
import java.time.Instant

class MoreItem(val title: String, val sub: String?, val go: () -> Unit)

@Composable
fun MoreScreen(nav: NavController) {
    val user by Session.user.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sections: List<Pair<String, List<MoreItem>>> = listOf(
        "Server" to listOf(
            MoreItem("Leaderboard", "Most time played", { nav.go("leaderboard") }),
            MoreItem("Live map", "Opens in your browser", {
                scope.launch {
                    val url = try { SiteInfo.of(Api.get("/site")).mapUrl } catch (e: ApiException) { null }
                    if (url != null) openUrl(context, url) else Toasts.show("The live map isn't set up yet.")
                }
            }),
            MoreItem("Vote for the server", null, { nav.go("vote") }),
            MoreItem("Support us", null, { nav.go("support") }),
            MoreItem("Whitelist", "Apply to play on the server", { nav.go("whitelist") }),
        ),
        "The pack" to listOf(
            MoreItem("Wiki and guides", null, { nav.go("wiki") }),
            MoreItem("Releases", null, { nav.go("releases") }),
            MoreItem("Known issues", null, { nav.go("issues") }),
            MoreItem("Mods", "Search every mod in the pack", { nav.go("mods") }),
        ),
        "Community" to listOf(
            MoreItem("Events", null, { nav.go("events") }),
            MoreItem("Gallery", null, { nav.go("gallery") }),
            MoreItem("Gate addresses", null, { nav.go("gates") }),
            MoreItem("Staff", null, { nav.go("staff") }),
            MoreItem("Rules", null, { nav.go("rules") }),
        ),
        "Help" to listOf(
            MoreItem("Support tickets", null, { nav.go("tickets") }),
            MoreItem("Report a bug", null, { nav.go("bug") }),
            MoreItem("Open the website", null, { openUrl(context, SITE) }),
            MoreItem("About", null, { nav.go("about") }),
        ),
    )
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            if (user == null) Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { nav.go("login") }, modifier = Modifier.weight(1f)) { Text("Sign in") }
                OutlinedButton(onClick = { nav.go("register") }, modifier = Modifier.weight(1f)) { Text("Create account") }
            } else Row(Modifier.fillMaxWidth().clickable { nav.go("account") }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(user!!.username, user!!.avatar, 48.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text(user!!.username, fontWeight = FontWeight.Bold); Text("Account and settings", color = Mute) }
                RoleBadge(user!!.role)
            }
        }
        for ((title, rows) in sections) {
            item { Text(title.uppercase(), color = Mute, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 4.dp)) }
            items(rows) { RowLink(it.title, it.sub, it.go) }
        }
    }
}

@Composable
fun LeaderboardScreen(nav: NavController) {
    val h = rememberLoad {
        val j = Api.get("/leaderboard")
        Triple(j.optBoolean("configured"), j.s("error"), j.optJSONArray("players")?.map { LeaderRow.of(it) } ?: emptyList())
    }
    Loaded(h) { (configured, error, rows) ->
        LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
            if (!configured) item { Text("The leaderboard appears once the site is connected to the server panel.", color = Mute, modifier = Modifier.padding(24.dp)) }
            else if (rows.isEmpty()) item { Text(error ?: "Player stats show here after people have played on the server.", color = Mute, modifier = Modifier.padding(24.dp)) }
            itemsIndexedSafe(rows) { i, r ->
                Row(Modifier.fillMaxWidth().clickable(enabled = r.userId != null) { r.userId?.let { nav.go("player/$it") } }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}", fontWeight = FontWeight.Black, fontSize = 18.sp, modifier = Modifier.width(40.dp),
                        color = when (i) { 0 -> Color(0xFFFFD36B); 1 -> Color(0xFFD9DDE3); 2 -> Color(0xFFE0A36B); else -> Mute })
                    AsyncImage("https://mc-heads.net/avatar/${r.uuid}/64", contentDescription = null, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(6.dp)))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.name, fontWeight = FontWeight.Bold)
                        Text("${r.mobKills} mobs · ${r.deaths} deaths · ${r.distance} km", color = Mute, fontSize = 12.sp)
                    }
                    Text(hours(r.playtime), fontWeight = FontWeight.Bold, color = Green)
                }
                HorizontalDivider(color = Line)
            }
        }
    }
}

private fun hours(sec: Long) = if (sec >= 3600) (if (sec >= 36000) "${sec / 3600} h" else String.format("%.1f h", sec / 3600.0)) else "${sec / 60} min"

private fun <T> androidx.compose.foundation.lazy.LazyListScope.itemsIndexedSafe(list: List<T>, content: @Composable (Int, T) -> Unit) {
    items(list.size) { i -> content(i, list[i]) }
}

@Composable
fun WikiScreen(nav: NavController) {
    var q by rememberSaveable { mutableStateOf("") }
    val h = rememberLoad { Api.get("/wiki").getJSONArray("pages").map { WikiEntry.of(it) } }
    Column {
        OutlinedTextField(q, { q = it }, placeholder = { Text("Search the wiki") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(16.dp))
        Loaded(h) { pages ->
            val order = { c: String -> when (c) { "Start here" -> 0; "Guides" -> 1; "Reference" -> 3; else -> 2 } }
            val groups = pages.filter { q.isBlank() || it.title.contains(q, true) }.groupBy { it.category }.toList().sortedWith(compareBy({ order(it.first) }, { it.first }))
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                if (groups.isEmpty()) item { Text(if (q.isBlank()) "No pages yet." else "No pages match.", color = Mute, modifier = Modifier.padding(24.dp)) }
                for ((cat, list) in groups) {
                    item { Text(cat.uppercase(), color = Mute, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 4.dp)) }
                    items(list, key = { it.slug }) { p -> RowLink(p.title, "Updated ${timeAgo(p.updatedAt)}") { nav.go("wikipage/${p.slug}") } }
                }
            }
        }
    }
}

@Composable
fun WikiPageScreen(nav: NavController, slug: String) {
    val h = rememberLoad(slug) { WikiPage.of(Api.get("/wiki/$slug").getJSONObject("page")) }
    Loaded(h) { p ->
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp)) {
            Text(p.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("${p.category} · updated ${timeAgo(p.updatedAt)}" + (p.editor?.let { " by $it" } ?: ""), color = Mute)
            Spacer(Modifier.height(16.dp))
            Markdown(p.body) { other -> nav.go("wikipage/$other") }
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
fun ReleasesScreen() {
    val context = LocalContext.current
    val h = rememberLoad { Api.get("/releases").getJSONArray("releases").map { Release.of(it) } }
    Loaded(h) { list ->
        LazyColumn {
            if (list.isEmpty()) item { Text("Release notes couldn't be loaded right now.", color = Mute, modifier = Modifier.padding(24.dp)) }
            items(list, key = { it.version }) { r ->
                Row(Modifier.fillMaxWidth().clickable { if (r.url.startsWith("https://")) openUrl(context, r.url) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("v${r.version}", fontWeight = FontWeight.Black, color = Green, fontSize = 18.sp, modifier = Modifier.width(76.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.title.ifBlank { "Release" }, fontWeight = FontWeight.SemiBold)
                        val bits = listOfNotNull(r.changes?.let { "$it change" + if (it == 1) "" else "s" }, r.date)
                        if (bits.isNotEmpty()) Text(bits.joinToString(" · "), color = Mute, fontSize = 13.sp)
                    }
                }
                HorizontalDivider(color = Line)
            }
        }
    }
}

@Composable
fun IssuesScreen(nav: NavController) {
    val h = rememberLoad { Api.get("/known-issues").getJSONArray("issues").map { KnownIssue.of(it) } }
    Loaded(h) { list ->
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (list.isEmpty()) item { Text("No known issues right now.", color = Mute) }
            items(list, key = { it.id }) { i ->
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(i.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        if (i.status == "open") Tag("Open", Gold, Color(0xFF3A2C12)) else Tag("Fixed", Green, GreenDark)
                    }
                    Text(listOfNotNull(i.type, i.version?.let { "version $it" }, "reported ${formatDate(i.createdAt)}").joinToString(" · "), color = Mute, fontSize = 13.sp)
                    i.workaround?.let {
                        Spacer(Modifier.height(8.dp))
                        Text("Workaround: $it", modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Bg3).padding(10.dp))
                    }
                }
            }
            item { TextButton(onClick = { nav.go("bug") }) { Text("Found something new? Report a bug") } }
        }
    }
}

@Composable
fun ModsScreen() {
    var q by rememberSaveable { mutableStateOf("") }
    val h = rememberLoad { Api.get("/mods").getJSONArray("mods").map { ModEntry.of(it) } }
    Column {
        OutlinedTextField(q, { q = it }, placeholder = { Text("Search mods, e.g. create, jei, stargate") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(16.dp))
        Loaded(h) { all ->
            val list = all.filter { q.isBlank() || it.name.contains(q, true) || (it.desc?.contains(q, true) ?: false) }
            LazyColumn {
                item { Text(if (q.isBlank()) "${all.size} mods in the pack" else "${list.size} of ${all.size} mods", color = Mute, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) }
                items(list.take(400)) { m ->
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text(m.name, fontWeight = FontWeight.SemiBold); m.desc?.let { Text(it, color = Mute, fontSize = 13.sp) }
                    }
                    HorizontalDivider(color = Line)
                }
            }
        }
    }
}

@Composable
fun EventsScreen() {
    val h = rememberLoad { Api.get("/events").getJSONArray("events").map { GameEvent.of(it) } }
    Loaded(h) { list ->
        val now = Instant.now()
        val upcoming = list.filter { (parseIso(it.endsAt ?: it.startsAt) ?: now) >= now }
        val past = list.filter { it !in upcoming }.reversed()
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (list.isEmpty()) item { Text("No events planned yet.", color = Mute) }
            items(upcoming, key = { it.id }) { EventCard(it, false) }
            if (past.isNotEmpty()) item { Text("PAST EVENTS", color = Mute, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
            items(past, key = { "p${it.id}" }) { EventCard(it, true) }
        }
    }
}

@Composable
private fun EventCard(e: GameEvent, past: Boolean) {
    SectionCard {
        Text(e.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = if (past) Mute else Color.Unspecified)
        Text(formatDateTime(e.startsAt) + (e.endsAt?.let { " to ${formatDateTime(it)}" } ?: ""), color = Green, fontSize = 14.sp)
        if (!e.location.isNullOrBlank()) Text("Where: ${e.location}", color = Mute)
        if (!e.description.isNullOrBlank()) { Spacer(Modifier.height(6.dp)); Text(e.description) }
        if (!e.host.isNullOrBlank()) Text("Hosted by ${e.host}", color = Mute, fontSize = 13.sp)
    }
}

@Composable
fun GalleryScreen(nav: NavController) {
    var viewing by remember { mutableStateOf<Shot?>(null) }
    var report by remember { mutableStateOf<ReportTarget?>(null) }
    val user by Session.user.collectAsState()
    report?.let { ReportDialog(it) { report = null } }
    viewing?.let { s ->
        ImageViewer(s.url, caption = listOfNotNull(s.caption, s.author?.let { "by $it" }).joinToString(" · "),
            onReport = if (user != null && user?.id != s.userId) ({ viewing = null; report = ReportTarget("screenshot", s.id, "Screenshot" + (s.author?.let { " by $it" } ?: "")) }) else null,
            onAuthor = { viewing = null; nav.go("player/${s.userId}") }) { viewing = null }
    }
    val h = rememberLoad { Api.get("/gallery").getJSONArray("screenshots").map { Shot.of(it) } }
    Loaded(h) { list ->
        if (list.isEmpty()) Text("No screenshots yet. Upload yours on the website.", color = Mute, modifier = Modifier.padding(24.dp))
        else LazyVerticalGrid(GridCells.Adaptive(150.dp), contentPadding = PaddingValues(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.id }) { s ->
                AsyncImage(s.thumb, contentDescription = s.caption, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(10.dp)).clickable { viewing = s })
            }
        }
    }
}

@Composable
fun ImageViewer(url: String, caption: String? = null, onReport: (() -> Unit)? = null, onAuthor: (() -> Unit)? = null, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color(0xF0000000)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AsyncImage(url, contentDescription = caption, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth())
                if (!caption.isNullOrBlank()) Text(caption, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.padding(12.dp).clickable(enabled = onAuthor != null) { onAuthor?.invoke() })
                Row {
                    if (onReport != null) TextButton(onClick = onReport) { Text("Report") }
                    TextButton(onClick = onClose) { Text("Close") }
                }
            }
        }
    }
}

@Composable
fun GatesScreen(nav: NavController) {
    var q by rememberSaveable { mutableStateOf("") }
    val h = rememberLoad { Api.get("/gates").getJSONArray("gates").map { Gate.of(it) } }
    Column {
        OutlinedTextField(q, { q = it }, placeholder = { Text("Search by name, galaxy or owner") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(16.dp))
        Loaded(h) { all ->
            val list = all.filter { q.isBlank() || "${it.name} ${it.galaxy ?: ""} ${it.owner ?: ""}".contains(q, true) }
            LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (list.isEmpty()) item { Text("No gate addresses yet. Share yours on the website.", color = Mute) }
                items(list, key = { it.id }) { g ->
                    SectionCard(Modifier.clickable { nav.go("player/${g.userId}") }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(g.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            if (g.iris) Tag("Iris", Gold, Color(0xFF3A2C12))
                        }
                        Text(listOfNotNull(g.galaxy, g.owner?.let { "by $it" }).joinToString(" · "), color = Mute, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(g.glyphs.joinToString("  ·  "), fontWeight = FontWeight.SemiBold, color = Green)
                        if (!g.description.isNullOrBlank()) Text(g.description, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun StaffScreen(nav: NavController) {
    val h = rememberLoad { Api.get("/staff").getJSONArray("staff").map { StaffMember.of(it) } }
    Loaded(h) { list ->
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (list.isEmpty()) item { Text("No staff listed yet.", color = Mute) }
            items(list, key = { it.id }) { s ->
                SectionCard(Modifier.clickable { nav.go("player/${s.id}") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(s.username, s.avatar, 48.dp); Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) { Text(s.username, fontWeight = FontWeight.Bold); RoleBadge(s.role) }
                    }
                    if (!s.about.isNullOrBlank()) Text(s.about, color = Mute, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }
}

@Composable
fun RulesScreen() {
    val h = rememberLoad { SiteInfo.of(Api.get("/site")).rules }
    Loaded(h) { rules ->
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(rules.size) { i ->
                val (t, d) = rules[i]
                SectionCard {
                    Row {
                        Text("${i + 1}", fontWeight = FontWeight.Black, color = Green, fontSize = 20.sp, modifier = Modifier.width(36.dp))
                        Column { Text(t, fontWeight = FontWeight.Bold); Text(d, color = Mute) }
                    }
                }
            }
            item { Text("Breaking the rules can lead to a warning, a mute, a kick or a ban, depending on how serious it is.", color = Mute, fontSize = 13.sp) }
        }
    }
}

@Composable
fun VoteScreen() {
    val context = LocalContext.current
    val h = rememberLoad { SiteInfo.of(Api.get("/site")).votes }
    Loaded(h) { votes ->
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text("Votes push Chevron Ten up the server lists so more players find us. You can vote on each site every day.", color = Mute) }
            if (votes.isEmpty()) item { Text("Vote links show here once staff add them.", color = Mute) }
            items(votes) { v ->
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(v.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Button(onClick = { openUrl(context, v.url) }) { Text("Vote") }
                    }
                }
            }
        }
    }
}

@Composable
fun SupportScreen(nav: NavController) {
    val context = LocalContext.current
    val h = rememberLoad {
        val site = SiteInfo.of(Api.get("/site"))
        val sup = try { Api.get("/supporters").getJSONArray("supporters").map { (it.optInt("id")) to (it.s("username") ?: "") } } catch (e: ApiException) { emptyList() }
        site to sup
    }
    Loaded(h) { (site, sup) ->
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text(site.supportText ?: "Chevron Ten is run by players, for players. Support pays for hosting and keeps the server online.") }
            if (site.supportLinks.isEmpty()) item { Text("Support links show here once staff add them. Voting is free and helps too.", color = Mute) }
            items(site.supportLinks) { l -> Button(onClick = { openUrl(context, l.url) }, modifier = Modifier.fillMaxWidth()) { Text(l.name) } }
            site.supportPerks?.let { item { SectionCard { Text("What supporters get", fontWeight = FontWeight.Bold); Text(it, color = Mute) } } }
            item { Text("Thank you to our supporters", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
            if (sup.isEmpty()) item { Text("Be the first.", color = Mute) }
            items(sup) { (id, name) -> RowLink(name) { nav.go("player/$id") } }
        }
    }
}

@Composable
fun AboutScreen() {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(xyz.chevronten.app.R.drawable.logo_gate), contentDescription = null, modifier = Modifier.size(120.dp))
        Spacer(Modifier.height(12.dp))
        Text("Chevron Ten", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
        Text("Version ${BuildConfigInfo.version(context)}", color = Mute)
        Spacer(Modifier.height(16.dp))
        Text("The official app for the Chevron Ten modpack and server, a Ben 10, Stargate and Create pack for Minecraft 1.20.1. Made by Darkmoon Hollow.", textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = { openUrl(context, "$SITE/#privacy") }) { Text("Privacy policy") }
        TextButton(onClick = { openUrl(context, "$SITE/#rules") }) { Text("Rules") }
        Spacer(Modifier.height(16.dp))
        Text("Chevron Ten is a fan-made modpack and is not affiliated with or endorsed by Mojang, Microsoft or the owners of any franchise referenced by its mods.",
            color = Mute, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}
