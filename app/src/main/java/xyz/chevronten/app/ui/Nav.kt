package xyz.chevronten.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.delay
import xyz.chevronten.app.MainActivity
import xyz.chevronten.app.R
import xyz.chevronten.app.data.Session
import xyz.chevronten.app.ui.screens.*

private val TOP = listOf("home", "forum", "messages", "more")

private fun titleFor(route: String) = when (route.substringBefore('/')) {
    "forum" -> "Forum"; "thread" -> "Thread"; "newthread" -> "New thread"
    "messages" -> "Messages"; "conv", "newmsg" -> "Message"; "notifications" -> "Notifications"
    "more" -> "More"; "player" -> "Player"; "leaderboard" -> "Leaderboard"; "wiki" -> "Wiki and guides"; "wikipage" -> "Wiki"
    "releases" -> "Releases"; "issues" -> "Known issues"; "mods" -> "Mods"; "events" -> "Events"; "gallery" -> "Gallery"
    "gates" -> "Gate addresses"; "staff" -> "Staff"; "rules" -> "Rules"; "vote" -> "Vote"; "support" -> "Support us"
    "whitelist" -> "Whitelist"; "tickets" -> "Support tickets"; "ticket" -> "Ticket"; "newticket" -> "New ticket"
    "bug" -> "Report a bug"; "account" -> "Account"; "deleteaccount" -> "Delete account"; "login" -> "Sign in"
    "register" -> "Create account"; "about" -> "About"
    else -> "Chevron Ten"
}

/** Turns a site link ("t-12", "conv-3", "ticket-5"…) into a screen. */
fun routeFor(link: String): String {
    Regex("^t-(\\d+)$").find(link)?.let { return "thread/${it.groupValues[1]}" }
    Regex("^conv-(\\d+)$").find(link)?.let { return "conv/${it.groupValues[1]}" }
    Regex("^ticket-(\\d+)$").find(link)?.let { return "ticket/${it.groupValues[1]}" }
    Regex("^player-(\\d+)$").find(link)?.let { return "player/${it.groupValues[1]}" }
    Regex("^wiki-([a-z0-9-]+)$").find(link)?.let { return "wikipage/${it.groupValues[1]}" }
    return when (link) {
        "home", "forum", "messages", "more", "notifications", "whitelist", "rules", "tickets", "gallery", "gates",
        "events", "staff", "leaderboard", "wiki", "releases", "issues", "mods", "vote", "support", "account" -> link
        else -> "notifications"
    }
}

fun NavController.go(route: String) = navigate(route) { launchSingleTop = true }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot() {
    val nav = rememberNavController()
    val context = LocalContext.current
    val user by Session.user.collectAsState()
    val unread by Session.unread.collectAsState()
    val link by MainActivity.pendingLink.collectAsState()
    val snack = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { Session.refresh() }
    LaunchedEffect(Unit) { Toasts.flow.collect { snack.showSnackbar(it) } }
    LaunchedEffect(user?.id) {
        while (user != null) { Session.refreshUnread(); delay(60_000) }
    }
    LaunchedEffect(link) {
        val l = link ?: return@LaunchedEffect
        MainActivity.pendingLink.value = null
        nav.go(routeFor(l))
    }
    // Ask once for permission to show notifications (Android 13+), after signing in
    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(user?.id) {
        if (user != null && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            val prefs = context.getSharedPreferences("c10_app", 0)
            if (!prefs.getBoolean("asked_notify", false)) {
                prefs.edit().putBoolean("asked_notify", true).apply()
                askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "home"
    val top = route in TOP

    Scaffold(
        containerColor = Bg,
        snackbarHost = { SnackbarHost(snack) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg),
                title = {
                    if (route == "home") Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(R.drawable.logo_gate), contentDescription = null, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("CHEVRON ", fontWeight = FontWeight.Black, fontSize = 19.sp, letterSpacing = 1.sp)
                        Text("TEN", fontWeight = FontWeight.Black, fontSize = 19.sp, letterSpacing = 1.sp, color = Green)
                    } else Text(titleFor(route), maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    if (!top) IconButton(onClick = { if (!nav.popBackStack()) nav.go("home") }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (user != null) {
                        IconButton(onClick = { nav.go("notifications") }) {
                            BadgedBox(badge = { if (unread > 0) Badge { Text(if (unread > 9) "9+" else unread.toString()) } }) {
                                Icon(Icons.Filled.Notifications, contentDescription = if (unread > 0) "Notifications, $unread unread" else "Notifications")
                            }
                        }
                        IconButton(onClick = { nav.go("account") }) { Avatar(user?.username, user?.avatar, 30.dp) }
                    } else if (route != "login" && route != "register") {
                        TextButton(onClick = { nav.go("login") }) { Text("Sign in") }
                    }
                },
            )
        },
        bottomBar = {
            if (top) NavigationBar(containerColor = Bg2) {
                val items = listOf(
                    Triple("home", "Home", Icons.Filled.Home), Triple("forum", "Forum", Icons.AutoMirrored.Filled.List),
                    Triple("messages", "Messages", Icons.Filled.Email), Triple("more", "More", Icons.Filled.Menu),
                )
                for ((r, label, icon) in items) {
                    NavigationBarItem(
                        selected = route == r,
                        onClick = {
                            nav.navigate(r) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true; restoreState = true
                            }
                        },
                        icon = { Icon(icon, contentDescription = null) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = GreenDark, selectedIconColor = Green, selectedTextColor = Green),
                    )
                }
            }
        },
    ) { pad ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(pad)) {
            composable("home") { HomeScreen(nav) }
            composable("forum") { ForumScreen(nav) }
            composable("thread/{id}", listOf(navArgument("id") { type = NavType.IntType })) { ThreadScreen(nav, it.arguments?.getInt("id") ?: 0) }
            composable("newthread") { NewThreadScreen(nav) }
            composable("messages") { MessagesScreen(nav) }
            composable("conv/{id}", listOf(navArgument("id") { type = NavType.IntType })) { ConversationScreen(nav, it.arguments?.getInt("id") ?: 0) }
            composable("newmsg/{uid}", listOf(navArgument("uid") { type = NavType.IntType })) { NewMessageScreen(nav, it.arguments?.getInt("uid") ?: 0) }
            composable("notifications") { NotificationsScreen(nav) }
            composable("player/{id}", listOf(navArgument("id") { type = NavType.IntType })) { PlayerScreen(nav, it.arguments?.getInt("id") ?: 0) }
            composable("more") { MoreScreen(nav) }
            composable("leaderboard") { LeaderboardScreen(nav) }
            composable("wiki") { WikiScreen(nav) }
            composable("wikipage/{slug}") { WikiPageScreen(nav, it.arguments?.getString("slug") ?: "") }
            composable("releases") { ReleasesScreen() }
            composable("issues") { IssuesScreen(nav) }
            composable("mods") { ModsScreen() }
            composable("events") { EventsScreen() }
            composable("gallery") { GalleryScreen(nav) }
            composable("gates") { GatesScreen(nav) }
            composable("staff") { StaffScreen(nav) }
            composable("rules") { RulesScreen() }
            composable("vote") { VoteScreen() }
            composable("support") { SupportScreen(nav) }
            composable("whitelist") { WhitelistScreen(nav) }
            composable("tickets") { TicketsScreen(nav) }
            composable("ticket/{id}", listOf(navArgument("id") { type = NavType.IntType })) { TicketScreen(nav, it.arguments?.getInt("id") ?: 0) }
            composable("newticket") { NewTicketScreen(nav) }
            composable("bug") { BugReportScreen(nav) }
            composable("account") { AccountScreen(nav) }
            composable("deleteaccount") { DeleteAccountScreen(nav) }
            composable("login") { LoginScreen(nav) }
            composable("register") { RegisterScreen(nav) }
            composable("about") { AboutScreen() }
        }
    }
}
