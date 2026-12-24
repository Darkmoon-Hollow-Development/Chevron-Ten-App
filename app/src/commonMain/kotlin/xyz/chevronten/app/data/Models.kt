package xyz.chevronten.app.data

import xyz.chevronten.app.json.JSONArray
import xyz.chevronten.app.json.JSONObject

/* Small helpers: the site sends JSON null for empty values, which optString would turn into "null". */
fun JSONObject.s(key: String): String? = if (!has(key) || isNull(key)) null else optString(key)
fun JSONObject.i(key: String, def: Int = 0): Int = if (!has(key) || isNull(key)) def else optInt(key, def)
fun JSONObject.iOrNull(key: String): Int? = if (!has(key) || isNull(key)) null else optInt(key)
fun JSONObject.b(key: String): Boolean = has(key) && !isNull(key) && optBoolean(key)
fun JSONObject.arr(key: String): JSONArray = optJSONArray(key) ?: JSONArray()
fun JSONObject.obj(key: String): JSONObject? = if (!has(key) || isNull(key)) null else optJSONObject(key)
inline fun <T> JSONArray.map(f: (JSONObject) -> T): List<T> = (0 until length()).mapNotNull { optJSONObject(it) }.map(f)

data class User(
    val id: Int, val username: String, val email: String?, val minecraft: String?, val minecraftVerified: Boolean,
    val discord: String?, val role: String?, val avatar: String?, val supporter: Boolean, val bio: String?,
    val timezone: String?, val hasPassword: Boolean, val createdAt: String?,
) {
    val rank: Int get() = roleRank(role)
    companion object {
        fun of(o: JSONObject) = User(
            o.i("id"), o.s("username") ?: "", o.s("email"), o.s("minecraft"), o.b("minecraftVerified"), o.s("discord"),
            o.s("role"), o.s("avatar"), o.b("supporter"), o.s("bio"), o.s("timezone"), o.b("hasPassword"), o.s("createdAt"),
        )
    }
}

fun roleRank(role: String?) = when (role) { "Owner" -> 4; "Admin" -> 3; "Moderator" -> 2; "Helper" -> 1; else -> 0 }

data class ServerStatus(
    val configured: Boolean, val state: String, val address: String?, val online: Int?, val max: Int?,
    val version: String?, val uptimeMs: Long?,
) {
    companion object {
        fun of(o: JSONObject): ServerStatus {
            val p = o.obj("players")
            return ServerStatus(
                o.b("configured"), o.s("state") ?: "unknown", o.s("address"), p?.iOrNull("online"), p?.iOrNull("max"),
                o.s("version"), if (o.has("uptime") && !o.isNull("uptime")) o.optLong("uptime") else null,
            )
        }
    }
}

data class Link(val name: String, val url: String)

data class SiteInfo(
    val announcement: String?, val announcementLink: String?, val rules: List<Pair<String, String>>,
    val discordInvite: String?, val discordOnline: Int?, val mapUrl: String?, val votes: List<Link>,
    val supportText: String?, val supportPerks: String?, val supportLinks: List<Link>,
) {
    companion object {
        fun of(o: JSONObject): SiteInfo {
            val a = o.obj("announcement"); val d = o.obj("discord"); val sp = o.obj("support")
            val rules = (o.optJSONArray("rules") ?: JSONArray()).map { (it.s("title") ?: "") to (it.s("text") ?: "") }
            return SiteInfo(
                a?.s("text")?.takeIf { it.isNotBlank() }, a?.s("link")?.takeIf { it.isNotBlank() },
                rules.ifEmpty { DEFAULT_RULES }, d?.s("invite")?.takeIf { it.isNotBlank() }, d?.iOrNull("online"),
                o.s("mapUrl")?.takeIf { it.isNotBlank() },
                o.arr("votes").map { Link(it.s("name") ?: "Vote", it.s("url") ?: "") }.filter { it.url.startsWith("https://") },
                sp?.s("text")?.takeIf { it.isNotBlank() }, sp?.s("perks")?.takeIf { it.isNotBlank() },
                (sp?.arr("links") ?: JSONArray()).map { Link(it.s("name") ?: "Support us", it.s("url") ?: "") }.filter { it.url.startsWith("https://") },
            )
        }
    }
}

val DEFAULT_RULES = listOf(
    "Be respectful" to "No harassment, hate speech, slurs or personal attacks, on the server or the forum.",
    "No griefing or stealing" to "Don't break, take or change anything that isn't yours. Ask before building next to someone.",
    "No cheats or exploits" to "No hacked clients, x-ray, duping or abuse of bugs. Report bugs instead of using them.",
    "Mind the server" to "Keep lag machines, huge farms and chunk loaders reasonable. Staff may remove builds that hurt performance.",
    "Dial responsibly" to "Don't trap gates, spam dial other players' bases or use gates to grief.",
    "Keep it clean" to "No NSFW content in chat, builds, skins, signs or forum posts.",
    "No advertising" to "Don't promote other servers or sell things without staff permission.",
    "Listen to staff" to "Follow staff instructions. Disagree through a ticket, not in public chat.",
)

val FORUM_CATS = listOf(
    "news" to "Announcements", "general" to "General", "help" to "Help and support",
    "builds" to "Builds and showcase", "gates" to "Gate addresses", "ideas" to "Suggestions",
)
fun catName(id: String?) = FORUM_CATS.firstOrNull { it.first == id }?.second ?: (id ?: "")

data class ForumThread(
    val id: Int, val category: String, val title: String, val author: String?, val authorRole: String?,
    val authorAvatar: String?, val pinned: Boolean, val locked: Boolean, val createdAt: String?, val lastAt: String?,
    val lastBy: String?, val replies: Int,
) {
    companion object {
        fun of(o: JSONObject) = ForumThread(
            o.i("id"), o.s("category") ?: "", o.s("title") ?: "", o.s("author"), o.s("authorRole"), o.s("authorAvatar"),
            o.b("pinned"), o.b("locked"), o.s("createdAt"), o.s("lastAt"), o.s("lastBy"), o.i("replies"),
        )
    }
}

data class Reaction(val kind: String, val n: Int, val mine: Boolean)
val REACTIONS = listOf("like" to "👍", "helpful" to "✅", "funny" to "😂", "gg" to "🎉")

data class Post(
    val id: Int, val authorId: Int, val author: String, val authorRole: String?, val authorAvatar: String?,
    val authorSupporter: Boolean, val body: String, val createdAt: String?, val mine: Boolean, val reactions: List<Reaction>,
) {
    companion object {
        fun of(o: JSONObject) = Post(
            o.i("id"), o.i("authorId"), o.s("author") ?: "Deleted account", o.s("authorRole"), o.s("authorAvatar"),
            o.b("authorSupporter"), o.s("body") ?: "", o.s("createdAt"), o.b("mine"),
            o.arr("reactions").map { Reaction(it.s("kind") ?: "", it.i("n"), it.b("mine")) },
        )
    }
}

data class PollOption(val id: Int, val text: String, val votes: Int)
data class Poll(
    val id: Int, val question: String, val multi: Boolean, val closesAt: String?, val closed: Boolean,
    val voters: Int, val mine: List<Int>, val options: List<PollOption>,
) {
    companion object {
        fun of(o: JSONObject): Poll {
            val mine = o.arr("mine"); 
            return Poll(
                o.i("id"), o.s("question") ?: "", o.b("multi"), o.s("closesAt"), o.b("closed"), o.i("voters"),
                (0 until mine.length()).map { mine.optInt(it) },
                o.arr("options").map { PollOption(it.i("id"), it.s("text") ?: "", it.i("votes")) },
            )
        }
    }
}

data class ThreadPage(val thread: ForumThread, val canModerate: Boolean, val poll: Poll?, val posts: List<Post>)

data class Conversation(val id: Int, val withId: Int, val withName: String, val withAvatar: String?, val last: String, val unread: Int, val lastAt: String?) {
    companion object {
        fun of(o: JSONObject): Conversation {
            val w = o.obj("with")
            return Conversation(o.i("id"), w?.i("id") ?: 0, w?.s("username") ?: "Deleted account", w?.s("avatar"), o.s("last") ?: "", o.i("unread"), o.s("lastAt"))
        }
    }
}

data class ChatMessage(val id: Int, val mine: Boolean, val author: String?, val body: String, val at: String?) {
    companion object { fun of(o: JSONObject) = ChatMessage(o.i("id"), o.b("mine"), o.s("author"), o.s("body") ?: "", o.s("at")) }
}

data class Notice(val id: Int, val type: String, val text: String, val link: String?, val read: Boolean, val at: String?) {
    companion object { fun of(o: JSONObject) = Notice(o.i("id"), o.s("type") ?: "", o.s("text") ?: "", o.s("link")?.takeIf { it.isNotBlank() }, o.b("read"), o.s("at")) }
}

data class Shot(val id: Int, val url: String, val thumb: String, val caption: String?, val author: String?, val userId: Int, val createdAt: String?) {
    companion object { fun of(o: JSONObject) = Shot(o.i("id"), o.s("url") ?: "", o.s("thumb") ?: o.s("url") ?: "", o.s("caption"), o.s("author"), o.i("userId"), o.s("createdAt")) }
}

data class Gate(val id: Int, val name: String, val galaxy: String?, val glyphs: List<String>, val description: String?, val iris: Boolean, val owner: String?, val userId: Int) {
    companion object {
        fun of(o: JSONObject): Gate {
            val g = o.arr("glyphs")
            return Gate(o.i("id"), o.s("name") ?: "", o.s("galaxy"), (0 until g.length()).map { g.opt(it).toString() }, o.s("description"), o.b("iris"), o.s("owner"), o.i("userId"))
        }
    }
}

data class PlayerThread(val id: Int, val title: String, val category: String, val lastAt: String?)
data class Player(
    val id: Int, val username: String, val role: String?, val avatar: String?, val supporter: Boolean,
    val minecraft: String?, val minecraftVerified: Boolean, val bio: String?, val joinedAt: String?, val posts: Int,
    val threads: List<PlayerThread>, val screenshots: List<Shot>, val gates: List<Gate>, val warnings: Int?,
) {
    companion object {
        fun of(o: JSONObject) = Player(
            o.i("id"), o.s("username") ?: "", o.s("role"), o.s("avatar"), o.b("supporter"), o.s("minecraft"),
            o.b("minecraftVerified"), o.s("bio"), o.s("joinedAt"), o.i("posts"),
            o.arr("threads").map { PlayerThread(it.i("id"), it.s("title") ?: "", it.s("category") ?: "", it.s("lastAt")) },
            o.arr("screenshots").map { Shot.of(it) }, o.arr("gates").map { Gate.of(it) }, o.iOrNull("warnings"),
        )
    }
}

data class GameEvent(val id: Int, val title: String, val description: String?, val location: String?, val startsAt: String?, val endsAt: String?, val host: String?) {
    companion object { fun of(o: JSONObject) = GameEvent(o.i("id"), o.s("title") ?: "", o.s("description"), o.s("location"), o.s("startsAt"), o.s("endsAt"), o.s("host")) }
}

data class StaffMember(val id: Int, val username: String, val role: String?, val about: String?, val avatar: String?) {
    companion object { fun of(o: JSONObject) = StaffMember(o.i("id"), o.s("username") ?: "", o.s("role"), o.s("about"), o.s("avatar")) }
}

data class LeaderRow(val name: String, val uuid: String, val userId: Int?, val playtime: Long, val mobKills: Int, val deaths: Int, val distance: Int) {
    companion object { fun of(o: JSONObject) = LeaderRow(o.s("name") ?: "", o.s("uuid") ?: "", o.iOrNull("userId"), o.optLong("playtime"), o.i("mobKills"), o.i("deaths"), o.i("distance")) }
}

data class Release(val version: String, val title: String, val changes: Int?, val date: String?, val url: String) {
    companion object { fun of(o: JSONObject) = Release(o.s("version") ?: "", o.s("title") ?: "", o.iOrNull("changes"), o.s("date"), o.s("url") ?: "") }
}

data class KnownIssue(val id: Int, val title: String, val type: String?, val version: String?, val workaround: String?, val status: String, val createdAt: String?) {
    companion object { fun of(o: JSONObject) = KnownIssue(o.i("id"), o.s("title") ?: "", o.s("type"), o.s("version"), o.s("workaround")?.takeIf { it.isNotBlank() }, o.s("status") ?: "open", o.s("createdAt")) }
}

data class ModEntry(val name: String, val desc: String?) {
    companion object { fun of(o: JSONObject) = ModEntry(o.s("name") ?: o.s("file") ?: "", o.s("desc")?.takeIf { it.isNotBlank() }) }
}

data class WikiEntry(val slug: String, val title: String, val category: String, val updatedAt: String?) {
    companion object { fun of(o: JSONObject) = WikiEntry(o.s("slug") ?: "", o.s("title") ?: "", o.s("category") ?: "General", o.s("updatedAt")) }
}
data class WikiPage(val slug: String, val title: String, val category: String, val body: String, val editor: String?, val updatedAt: String?) {
    companion object { fun of(o: JSONObject) = WikiPage(o.s("slug") ?: "", o.s("title") ?: "", o.s("category") ?: "", o.s("body") ?: "", o.s("editor"), o.s("updatedAt")) }
}

data class Ticket(val id: Int, val subject: String, val category: String, val status: String, val createdAt: String?, val updatedAt: String?) {
    companion object { fun of(o: JSONObject) = Ticket(o.i("id"), o.s("subject") ?: "", o.s("category") ?: "", o.s("status") ?: "open", o.s("createdAt"), o.s("updatedAt")) }
}
data class TicketMessage(val author: String, val avatar: String?, val staff: Boolean, val body: String, val createdAt: String?) {
    companion object { fun of(o: JSONObject) = TicketMessage(o.s("author") ?: "", o.s("avatar"), o.b("staff"), o.s("body") ?: "", o.s("createdAt")) }
}
val TICKET_CATS = listOf("General help", "Account", "Whitelist", "Player report", "Ban appeal", "Staff application")
val BUG_TYPES = listOf("Crash", "Bug", "Quest problem", "Server issue", "Suggestion")
val EXPERIENCE = listOf("New to modded", "Some modpacks", "Lots, including Create and tech packs")

data class WhitelistApp(val status: String, val minecraft: String, val discord: String?, val experience: String?, val reason: String?, val submittedAt: String?) {
    companion object { fun of(o: JSONObject) = WhitelistApp(o.s("status") ?: "pending", o.s("minecraft") ?: "", o.s("discord"), o.s("experience"), o.s("reason"), o.s("submittedAt")) }
}
