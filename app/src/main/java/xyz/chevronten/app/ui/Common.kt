package xyz.chevronten.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import xyz.chevronten.app.data.ApiException
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/* ---------- one-line messages shown at the bottom of the screen ---------- */
object Toasts { val flow = MutableSharedFlow<String>(extraBufferCapacity = 8); fun show(msg: String) { flow.tryEmit(msg) } }

/* ---------- loading data with retry and pull-to-refresh ---------- */
class LoadHolder<T> {
    var data by mutableStateOf<T?>(null)
    var error by mutableStateOf<String?>(null)
    var loading by mutableStateOf(true)
    var version by mutableIntStateOf(0)
    fun reload() { version++ }
}

@Composable
fun <T> rememberLoad(vararg keys: Any?, load: suspend () -> T): LoadHolder<T> {
    val h = remember(*keys) { LoadHolder<T>() }
    LaunchedEffect(h, h.version) {
        h.loading = true
        try { h.data = load(); h.error = null }
        catch (e: CancellationException) { throw e }
        catch (e: ApiException) { h.error = e.message }
        catch (e: Exception) { h.error = "Something went wrong loading this." }
        h.loading = false
    }
    return h
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Loaded(h: LoadHolder<T>, modifier: Modifier = Modifier, content: @Composable (T) -> Unit) {
    PullToRefreshBox(isRefreshing = h.loading && h.data != null, onRefresh = { h.reload() }, modifier = modifier.fillMaxSize()) {
        val d = h.data
        when {
            d != null -> content(d)
            h.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            else -> ErrorBox(h.error ?: "Couldn't load this.") { h.reload() }
        }
    }
}

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, color = Mute, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) { Text("Try again") }
    }
}

@Composable
fun Empty(text: String) {
    Text(text, color = Mute, modifier = Modifier.fillMaxWidth().padding(24.dp))
}

/* ---------- cards, avatars, badges ---------- */
@Composable
fun SectionCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Bg2),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line),
    ) { Column(Modifier.padding(18.dp)) { content() } }
}

@Composable
fun Avatar(name: String?, url: String?, size: Dp = 40.dp) {
    val shape = RoundedCornerShape(size / 4)
    if (!url.isNullOrBlank()) {
        AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(size).clip(shape).background(Bg3))
    } else {
        Box(Modifier.size(size).clip(shape).background(GreenDark), contentAlignment = Alignment.Center) {
            Text((name?.firstOrNull() ?: '?').uppercase(), color = Green, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.42f).sp)
        }
    }
}

@Composable
fun Tag(text: String, color: Color, bg: Color) {
    Text(text.uppercase(), color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 7.dp, vertical = 2.dp))
}

@Composable
fun RoleBadge(role: String?) {
    if (role.isNullOrBlank()) return
    val (fg, bg) = when (role) {
        "Owner" -> Gold to Color(0xFF3A2C12); "Admin" -> Red to Color(0xFF3A1616)
        "Moderator" -> Sky to Color(0xFF12303A); else -> Green to GreenDark
    }
    Tag(role, fg, bg)
}

@Composable
fun SupporterBadge(on: Boolean) { if (on) Tag("Supporter", Purple, Color(0xFF3A2A5A)) }

@Composable
fun StatusDot(state: String) {
    val c = when (state) { "online" -> Green; "starting", "stopping" -> Gold; "offline" -> Red; else -> Mute }
    Box(Modifier.size(10.dp).clip(CircleShape).background(c))
}

/* ---------- dates ---------- */
fun parseIso(iso: String?): Instant? = try { if (iso == null) null else Instant.parse(iso) } catch (e: Exception) { null }

fun timeAgo(iso: String?): String {
    val t = parseIso(iso) ?: return ""
    val s = Duration.between(t, Instant.now()).seconds
    return when {
        s < 0 -> formatDate(iso)
        s < 60 -> "just now"
        s < 3600 -> "${s / 60} min ago"
        s < 86400 -> "${s / 3600} h ago"
        s < 86400 * 7 -> "${s / 86400} d ago"
        else -> formatDate(iso)
    }
}

fun formatDate(iso: String?): String {
    val t = parseIso(iso) ?: return ""
    return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault()).format(t)
}

fun formatDateTime(iso: String?): String {
    val t = parseIso(iso) ?: return ""
    return DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withZone(ZoneId.systemDefault()).format(t)
}

/* ---------- links ---------- */
fun openUrl(context: Context, url: String) {
    val uri = Uri.parse(url)
    try {
        if (url.startsWith("https://")) CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, uri)
        else context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        try { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: Exception) { Toasts.show("No app can open that link.") }
    }
}

/* ---------- forum post text: plain text, lines starting with "> " are quotes ---------- */
@Composable
fun PostBody(text: String) {
    val lines = text.replace("\r", "").split("\n")
    val blocks = mutableListOf<Pair<Boolean, List<String>>>()
    for (l in lines) {
        val q = l.startsWith(">")
        val content = if (q) l.removePrefix(">").removePrefix(" ") else l
        if (blocks.isNotEmpty() && blocks.last().first == q) blocks[blocks.size - 1] = q to (blocks.last().second + content)
        else blocks.add(q to listOf(content))
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((quote, ls) in blocks) {
            if (quote) {
                var body = ls; var cite: String? = null
                val first = ls.firstOrNull().orEmpty()
                if (Regex("^@[\\w.-]+ wrote:$").matches(first)) { cite = first.drop(1).removeSuffix(" wrote:"); body = ls.drop(1) }
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(10.dp)).background(Bg3)) {
                    Box(Modifier.width(3.dp).fillMaxHeight().background(Green))
                    Column(Modifier.padding(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 8.dp)) {
                        if (cite != null) Text("$cite wrote:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(body.joinToString("\n"), color = Mute, fontSize = 14.sp)
                    }
                }
            } else {
                val t = ls.joinToString("\n").trim('\n')
                if (t.isNotBlank()) Text(t, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

/* ---------- wiki pages: a safe subset of Markdown, same as the website ---------- */
private val INLINE = Regex(
    "\\*\\*(.+?)\\*\\*|(?<![*\\w])\\*([^*\\s][^*]*?)\\*|`([^`]+)`|\\[\\[([a-z0-9-]+)(?:\\|([^\\]]+))?]]|\\[([^\\]]+)]\\(((?:https?://|#)[^\\s)]+)\\)"
)

fun inlineMd(src: String, onWiki: (String) -> Unit): AnnotatedString = buildAnnotatedString {
    val link = TextLinkStyles(style = SpanStyle(color = Green, textDecoration = TextDecoration.Underline))
    var i = 0
    for (m in INLINE.findAll(src)) {
        append(src.substring(i, m.range.first))
        val g = m.groupValues
        when {
            g[1].isNotEmpty() -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(g[1]) }
            g[2].isNotEmpty() -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(g[2]) }
            g[3].isNotEmpty() -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = Bg3)) { append(" ${g[3]} ") }
            g[4].isNotEmpty() -> {
                val slug = g[4]
                withLink(LinkAnnotation.Clickable("wiki:$slug", link) { onWiki(slug) }) { append(g[5].ifEmpty { slug.replace('-', ' ') }) }
            }
            g[6].isNotEmpty() -> {
                val url = g[7]
                if (url.startsWith("#wiki-")) withLink(LinkAnnotation.Clickable("wiki:$url", link) { onWiki(url.removePrefix("#wiki-")) }) { append(g[6]) }
                else if (url.startsWith("#")) append(g[6])
                else withLink(LinkAnnotation.Url(url, link)) { append(g[6]) }
            }
        }
        i = m.range.last + 1
    }
    append(src.substring(i))
}

private val IMG = Regex("^!\\[([^\\]]*)]\\((https://[^\\s)]+)\\)\\s*$")

@Composable
fun Markdown(src: String, onWiki: (String) -> Unit) {
    val lines = src.replace("\r", "").split("\n")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        var i = 0
        while (i < lines.size) {
            val l = lines[i]
            when {
                l.startsWith("```") -> {
                    val b = mutableListOf<String>(); i++
                    while (i < lines.size && !lines[i].startsWith("```")) b.add(lines[i++])
                    i++
                    Text(b.joinToString("\n"), fontFamily = FontFamily.Monospace, fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Bg).border(1.dp, Line, RoundedCornerShape(10.dp)).horizontalScroll(rememberScrollState()).padding(12.dp))
                }
                Regex("^(#{1,3})\\s+(.*)").matches(l) -> {
                    val m = Regex("^(#{1,3})\\s+(.*)").find(l)!!
                    val style = when (m.groupValues[1].length) { 1 -> MaterialTheme.typography.headlineSmall; 2 -> MaterialTheme.typography.titleLarge; else -> MaterialTheme.typography.titleMedium }
                    Text(inlineMd(m.groupValues[2], onWiki), style = style, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)); i++
                }
                IMG.matches(l) -> {
                    val m = IMG.find(l)!!
                    AsyncImage(model = m.groupValues[2], contentDescription = m.groupValues[1], contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))); i++
                }
                Regex("^\\s*[-*]\\s+.*").matches(l) || Regex("^\\s*\\d+\\.\\s+.*").matches(l) -> {
                    val ordered = Regex("^\\s*\\d+\\.\\s+.*").matches(l); var n = 1
                    while (i < lines.size && (if (ordered) Regex("^\\s*\\d+\\.\\s+.*") else Regex("^\\s*[-*]\\s+.*")).matches(lines[i])) {
                        val t = lines[i].replace(Regex("^\\s*(?:[-*]|\\d+\\.)\\s+"), "")
                        Row { Text(if (ordered) "${n++}." else "•", color = Green, modifier = Modifier.width(26.dp)); Text(inlineMd(t, onWiki), style = MaterialTheme.typography.bodyLarge) }
                        i++
                    }
                }
                l.startsWith(">") -> {
                    val b = mutableListOf<String>()
                    while (i < lines.size && lines[i].startsWith(">")) b.add(lines[i++].removePrefix(">").removePrefix(" "))
                    Text(inlineMd(b.joinToString("\n"), onWiki), color = Mute,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Bg3).padding(12.dp))
                }
                Regex("^---+\\s*$").matches(l) -> { HorizontalDivider(color = Line); i++ }
                l.trimStart().startsWith("|") && i + 1 < lines.size && Regex("^\\s*\\|?\\s*:?-{3,}.*").matches(lines[i + 1]) -> {
                    fun cells(r: String) = r.trim().removePrefix("|").removeSuffix("|").split(Regex("\\|(?![^\\[]*]])")).map { it.trim() }
                    val head = cells(l); i += 2
                    val rows = mutableListOf<List<String>>()
                    while (i < lines.size && lines[i].trimStart().startsWith("|")) rows.add(cells(lines[i++]))
                    MdTable(head, rows, onWiki)
                }
                l.isBlank() -> i++
                else -> {
                    val b = mutableListOf<String>()
                    while (i < lines.size && lines[i].isNotBlank() && !Regex("^(#{1,3}\\s|```|>|\\s*[-*]\\s|\\s*\\d+\\.\\s|---+\\s*$|\\s*\\|)").containsMatchIn(lines[i]) && !IMG.matches(lines[i])) b.add(lines[i++])
                    if (b.isEmpty()) { b.add(lines[i++]) }
                    Text(inlineMd(b.joinToString("\n"), onWiki), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun MdTable(head: List<String>, rows: List<List<String>>, onWiki: (String) -> Unit) {
    val cols = maxOf(head.size, rows.maxOfOrNull { it.size } ?: 0)
    val showHead = head.any { it.isNotBlank() }
    val shape = RoundedCornerShape(10.dp)
    val wide = cols > 2
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxWidth().clip(shape).border(1.dp, Line, shape).then(if (wide) Modifier.horizontalScroll(scroll) else Modifier)) {
        @Composable
        fun line(cells: List<String>, header: Boolean, index: Int) {
            Row(Modifier.then(if (wide) Modifier else Modifier.fillMaxWidth()).background(if (header) Bg3 else if (index % 2 == 1) Color(0x08FFFFFF) else Color.Transparent)) {
                for (c in 0 until cols) {
                    val t = cells.getOrNull(c).orEmpty()
                    val cellMod = if (wide) Modifier.width(170.dp) else Modifier.weight(1f)
                    Text(inlineMd(t, onWiki), fontWeight = if (header || (!showHead && c == 0)) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 14.sp, color = if (header) Mute else Color.Unspecified, modifier = cellMod.padding(10.dp))
                }
            }
        }
        if (showHead) line(head, true, 0)
        rows.forEachIndexed { idx, r -> HorizontalDivider(color = Line); line(r, false, idx) }
    }
}
