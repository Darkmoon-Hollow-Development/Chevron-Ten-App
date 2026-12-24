package xyz.chevronten.app

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import platform.Foundation.NSBundle
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSHTTPCookie
import platform.Foundation.NSHTTPCookieStorage
import platform.Foundation.NSISO8601DateFormatter
import platform.Foundation.NSISO8601DateFormatWithFractionalSeconds
import platform.Foundation.NSISO8601DateFormatWithInternetDateTime
import platform.Foundation.NSURL
import platform.Foundation.NSUserDefaults
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIApplication
import platform.UIKit.UIPasteboard
import xyz.chevronten.app.data.SITE

/**
 * iPhone's side of [Platform]. Cookies are kept by iOS itself (the shared cookie store keeps the
 * site's 30-day sign-in cookie across app restarts), settings in UserDefaults.
 */
class IosPlatform : Platform {
    override val name = "ios"
    override val appVersion: String =
        (NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String) ?: "1.0"

    private val defaults = NSUserDefaults.standardUserDefaults

    override fun httpClient() = HttpClient(Darwin) {
        engine { configureRequest { setTimeoutInterval(30.0) } }
        expectSuccess = false
    }

    private fun siteCookies(): List<NSHTTPCookie> {
        val url = NSURL.URLWithString(SITE) ?: return emptyList()
        return NSHTTPCookieStorage.sharedHTTPCookieStorage.cookiesForURL(url)?.filterIsInstance<NSHTTPCookie>() ?: emptyList()
    }
    override fun hasSessionCookie() = siteCookies().any { it.name == "c10" }
    override fun clearCookies() {
        val store = NSHTTPCookieStorage.sharedHTTPCookieStorage
        store.cookies?.filterIsInstance<NSHTTPCookie>()?.forEach { store.deleteCookie(it) }
    }

    override fun openUrl(url: String) {
        val u = NSURL.URLWithString(url) ?: return
        UIApplication.sharedApplication.openURL(u, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
    override fun copyText(text: String) { UIPasteboard.generalPasteboard.string = text }

    override fun getString(key: String): String? = defaults.stringForKey(key)
    override fun putString(key: String, value: String?) { if (value == null) defaults.removeObjectForKey(key) else defaults.setObject(value, key) }
    override fun getBool(key: String, fallback: Boolean) = if (defaults.objectForKey(key) == null) fallback else defaults.boolForKey(key)
    override fun putBool(key: String, value: Boolean) { defaults.setBool(value, key) }

    private val isoPlain = NSISO8601DateFormatter().apply { formatOptions = NSISO8601DateFormatWithInternetDateTime }
    private val isoFraction = NSISO8601DateFormatter().apply {
        formatOptions = NSISO8601DateFormatWithInternetDateTime or NSISO8601DateFormatWithFractionalSeconds
    }
    override fun parseIsoMillis(iso: String): Long? {
        val d = isoPlain.dateFromString(iso) ?: isoFraction.dateFromString(iso) ?: return null
        return (d.timeIntervalSince1970 * 1000).toLong()
    }
    override fun nowMillis() = (NSDate().timeIntervalSince1970 * 1000).toLong()

    private val dateOnly = NSDateFormatter().apply { dateStyle = NSDateFormatterMediumStyle; timeStyle = NSDateFormatterNoStyle }
    private val dateTime = NSDateFormatter().apply { dateStyle = NSDateFormatterMediumStyle; timeStyle = NSDateFormatterShortStyle }
    override fun formatMillis(millis: Long, withTime: Boolean): String =
        (if (withTime) dateTime else dateOnly).stringFromDate(NSDate.dateWithTimeIntervalSince1970(millis / 1000.0))

    // iPhone only checks for notifications while the app is open, for now (the bell and unread badge).
    override val backgroundNotifications = false
    override fun askNotificationPermission() {}
}
