package xyz.chevronten.app

import io.ktor.client.HttpClient

/**
 * The few things that work differently on Android and iPhone. Android sets this up in App.onCreate,
 * iPhone in MainViewController, before any screen is shown.
 */
interface Platform {
    /** "android" or "ios" */
    val name: String
    /** The app's version, e.g. "1.0.1" or "1.0.1-alpha" */
    val appVersion: String

    /** An HTTP client that keeps the site's sign-in cookie across app restarts. */
    fun httpClient(): HttpClient
    /** True while a sign-in cookie for chevronten.xyz is saved. */
    fun hasSessionCookie(): Boolean
    /** Forget every saved cookie (signing out). */
    fun clearCookies()

    /** Opens a web page in an in-app browser, or another link (mailto:, discord:) in its own app. */
    fun openUrl(url: String)
    fun copyText(text: String)

    fun getString(key: String): String?
    fun putString(key: String, value: String?)
    fun getBool(key: String, fallback: Boolean): Boolean
    fun putBool(key: String, value: Boolean)

    /** Milliseconds since 1970 for an ISO-8601 time from the site, or null if it can't be read. */
    fun parseIsoMillis(iso: String): Long?
    fun nowMillis(): Long
    /** A date in the phone's own style, e.g. "Dec 24, 2026"; with time, "Dec 24, 2026, 4:30 PM". */
    fun formatMillis(millis: Long, withTime: Boolean): String

    /** Phone notifications: Android checks in the background; iPhone shows them in the app only for now. */
    val backgroundNotifications: Boolean
    /** Asks for permission to show notifications, once, where the phone needs it. */
    fun askNotificationPermission()
}

lateinit var platform: Platform
