package xyz.chevronten.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import androidx.navigation.NavController
import xyz.chevronten.app.data.Api
import xyz.chevronten.app.data.Player
import xyz.chevronten.app.data.Session
import xyz.chevronten.app.data.catName
import xyz.chevronten.app.ui.Avatar
import xyz.chevronten.app.ui.Gold
import xyz.chevronten.app.ui.Loaded
import xyz.chevronten.app.ui.Mute
import xyz.chevronten.app.ui.RoleBadge
import xyz.chevronten.app.ui.SectionCard
import xyz.chevronten.app.ui.SupporterBadge
import xyz.chevronten.app.ui.formatDate
import xyz.chevronten.app.ui.go
import xyz.chevronten.app.ui.rememberLoad
import xyz.chevronten.app.ui.timeAgo

@Composable
fun PlayerScreen(nav: NavController, id: Int) {
    val me by Session.user.collectAsState()
    var report by remember { mutableStateOf<ReportTarget?>(null) }
    var viewing by remember { mutableStateOf<String?>(null) }
    report?.let { ReportDialog(it) { report = null } }
    viewing?.let { ImageViewer(it) { viewing = null } }
    val h = rememberLoad(id) { Player.of(Api.get("/players/$id").getJSONObject("player")) }
    Loaded(h) { p ->
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(p.username, p.avatar, 72.dp); Spacer(Modifier.width(16.dp))
                    Column {
                        Text(p.username, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { RoleBadge(p.role); SupporterBadge(p.supporter) }
                        Text("Joined ${formatDate(p.joinedAt)} · ${p.posts} posts", color = Mute)
                        if (!p.minecraft.isNullOrBlank()) Text("Minecraft: ${p.minecraft}" + if (p.minecraftVerified) " ✓" else "", color = Mute)
                        if (p.warnings != null && p.warnings > 0) Text("${p.warnings} staff warning" + if (p.warnings == 1) "" else "s", color = Gold)
                    }
                }
            }
            item {
                if (me?.id == p.id) OutlinedButton(onClick = { nav.go("account") }) { Text("Edit profile") }
                else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { if (me == null) nav.go("login") else nav.go("newmsg/${p.id}") }) { Text("Message") }
                    if (me != null) OutlinedButton(onClick = { report = ReportTarget("player", p.id, "Player: ${p.username}") }) { Text("Report") }
                }
            }
            if (!p.bio.isNullOrBlank()) item { SectionCard { Text("About", fontWeight = FontWeight.Bold); Spacer(Modifier.height(6.dp)); Text(p.bio) } }
            if (p.threads.isNotEmpty()) item {
                SectionCard {
                    Text("Threads", fontWeight = FontWeight.Bold)
                    for (t in p.threads) Column(Modifier.fillMaxWidth().clickable { nav.go("thread/${t.id}") }.padding(vertical = 8.dp)) {
                        Text(t.title, fontWeight = FontWeight.SemiBold); Text("${catName(t.category)} · ${timeAgo(t.lastAt)}", color = Mute)
                    }
                }
            }
            if (p.screenshots.isNotEmpty()) item {
                Column {
                    Text("Screenshots", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(p.screenshots, key = { it.id }) { s ->
                            AsyncImage(s.thumb, contentDescription = s.caption, contentScale = ContentScale.Crop,
                                modifier = Modifier.size(140.dp, 90.dp).clip(RoundedCornerShape(10.dp)).clickable { viewing = s.url })
                        }
                    }
                }
            }
            if (p.gates.isNotEmpty()) item {
                SectionCard {
                    Text("Gate addresses", fontWeight = FontWeight.Bold)
                    for (g in p.gates) Column(Modifier.padding(vertical = 6.dp)) {
                        Text(g.name, fontWeight = FontWeight.SemiBold); Text(g.glyphs.joinToString(" · "), color = Mute)
                    }
                }
            }
        }
    }
}
