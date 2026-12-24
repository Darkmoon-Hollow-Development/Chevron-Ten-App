# Chevron Ten Android app: build and publish

A native Android app (Kotlin + Jetpack Compose) for chevronten.xyz. It uses your site's API, so anything players do in the app shows up on the website and the other way round.

- Package name: `xyz.chevronten.app`
- Works on Android 8.0 (API 26) and newer
- Targets Android 16 (API 36), which Google Play requires for new apps

## What's in the app

| Tab | What it does |
| --- | --- |
| Home | Server status and player count, copy the server address, announcements, upcoming events, buttons for Whitelist, Live map, Guides and Discord |
| Forum | Threads by category, read and reply, reactions, quoting, polls, start a thread (with an optional poll), report posts |
| Messages | Private messages with other players |
| More | Leaderboard, live map, vote, support, whitelist, wiki, releases, known issues, mod search, events, gallery, gate addresses, staff, rules, support tickets, bug reports, account |

The top bar has a notification bell with an unread count. While a player is signed in, the app checks for new notifications about every 15 minutes and shows them as phone notifications. Tapping one opens the right thread, message or ticket.

**Signing in:** email or username and password, or Discord, Google or Microsoft. Those three open in a secure browser tab and hand the sign-in back to the app. Your site's API now has a small `/api/auth/app-token` endpoint for this hand-off, and it's already live. You don't need to change anything in Discord, Google or Microsoft.

**Account deletion:** in the app under Account → Delete my account, and on the web at https://chevronten.xyz/#delete-account. Google Play requires both.

---

## 1. Build it in Android Studio

1. Install the latest **Android Studio** from developer.android.com/studio.
2. Copy the `ChevronTenApp` folder somewhere on your PC, for example `D:\Darkmoon Hollow Development\Minecraft\Chevron Ten\App`.
3. In Android Studio choose **File → Open** and pick the `ChevronTenApp` folder.
4. Let it finish syncing. The first sync downloads Gradle and the Android libraries, which takes a few minutes.
   - If it asks to install the **Android 16 (API 36) SDK**, say yes.
   - If it offers to **upgrade the Android Gradle Plugin**, you can accept. The project uses AGP 8.11.1 and Kotlin 2.2.10, which work as they are.
   - The project doesn't include the `gradlew` command-line scripts. Android Studio doesn't need them. If you want them, run **File → Sync Project with Gradle Files** once, or open the terminal in Studio and run `gradle wrapper`.
5. Plug in your phone with USB debugging turned on (Settings → About phone → tap Build number 7 times → Developer options → USB debugging), or create an emulator in **Device Manager**.
6. Press the green **Run** button. The app installs and opens.

I couldn't compile the app where I wrote it, because Google's Android build servers are blocked there. I checked the syntax of every file and checked every name and import against the code. **If Android Studio shows a red error when it builds, copy the error text and send it to me and I'll fix it.**

### Test before publishing

- Sign in with email, then sign out and try Discord, Google and Microsoft.
- Open a thread, react, quote, reply and vote in a poll.
- Send a private message between two accounts.
- From another account, reply to one of your threads, wait up to 15 minutes, and check the phone notification arrives. Tapping it should open the thread.
- Check the Home screen status, Leaderboard, Wiki, Mods search and Gallery.

## 2. Make the release file (signed App Bundle)

Google Play needs an `.aab` file signed with your **upload key**.

1. In Android Studio: **Build → Generate Signed App Bundle or APK → Android App Bundle → Next**.
2. Under **Key store path** choose **Create new…**
   - Save it somewhere safe **outside** the project folder, for example `D:\Darkmoon Hollow Development\Keys\chevronten-upload.jks`.
   - Choose a password and type it twice. Key alias: `upload`. Validity: 25 years or more. Fill in your name.
   - **Back up this file and its password.** You need them for every future update. (With Play App Signing, Google can reset a lost upload key, but it takes time.)
3. Choose the **release** build variant and press **Create**.
4. The file is saved at `app/release/app-release.aab`.

For every update later: raise `versionCode` by 1 (and change `versionName`, for example `1.0.1`) in `app/build.gradle.kts`, then build a new signed bundle with the same key.

## 3. Publish on Google Play

### Create the developer account
1. Go to play.google.com/console and sign up. There's a one-time $25 fee and an identity check.
2. Choose **Personal** or **Organization**.
   - **Personal accounts must run a closed test with at least 12 testers for 14 days in a row before they can publish to everyone.** Ask 12 or more players from your Discord to join the test early (see step 6 below).
   - Organization accounts skip that test, but need a D-U-N-S number for the business.

### Create the app
1. **Create app** → name `Chevron Ten`, default language English, **App**, **Free**, accept the declarations.
2. Fill in **Store listing** (text is in `store/store-listing.txt`):
   - App icon: `store/play-icon-512.png`
   - Feature graphic: `store/feature-graphic-1024x500.png`
   - Phone screenshots: at least 2. Take them on your phone or emulator (Home, Forum, a thread, Messages, Wiki).
3. **App content** section. Answer each item:
   - **Privacy policy:** `https://chevronten.xyz/#privacy`
   - **App access:** "All or some functionality is restricted" → give Google reviewers a test account. Create a normal Chevron Ten account for them (for example `playreview` with its own password) and enter its email and password there.
   - **Ads:** No.
   - **Content rating:** fill in the questionnaire. Answer **yes** to users interacting or sharing content with each other (forum and private messages). Answer no to violence, gambling and other topics unless the pack's content requires it.
   - **Target audience:** 13 and over.
   - **Data safety:** see the answers below.
   - **Account deletion:** in-app **and** web link `https://chevronten.xyz/#delete-account`.
   - **News app:** No. **Government app:** No. **Financial features:** None. **Health:** None.
4. **Data safety** answers:
   - Does your app collect or share user data? **Yes.** Is it encrypted in transit? **Yes.** Can users request deletion? **Yes.**
   - Collected (not shared), all for **App functionality** and **Account management**, required:
     - Personal info: **Email address**, **User IDs**
     - Messages: **Other in-app messages** (private messages)
     - App activity: **Other user-generated content** (forum posts, tickets, applications)
   - Not collected: location, contacts, photos, files, financial info, health, device IDs, web browsing.
5. **Release → Testing → Internal testing** (optional, quick): upload the `.aab`, add your own email, install it from the opt-in link and check it works.
6. **Release → Testing → Closed testing:** create a track, upload the `.aab`, add at least 12 testers (an email list or a Google Group), and send them the opt-in link. They must **stay opted in for 14 days**. Don't swap builds during those 14 days unless something is broken.
7. After 14 days: **Apply for production access** in the Dashboard and answer the questions about your test.
8. Once approved: **Production → Create new release → upload the `.aab` → Review → Start rollout.** Google's review usually takes a few days.

## Files

| Path | What it is |
| --- | --- |
| `app/src/main/java/xyz/chevronten/app/data/` | Talking to the site: API client, saved sign-in, data models |
| `app/src/main/java/xyz/chevronten/app/ui/` | Theme, navigation, shared pieces (avatars, Markdown and post text) |
| `app/src/main/java/xyz/chevronten/app/ui/screens/` | Every screen |
| `app/src/main/java/xyz/chevronten/app/notify/NotifyWorker.kt` | The background notification check |
| `store/` | Play Store icon, feature graphic and listing text |

## Later: instant notifications

Phone notifications currently arrive within about 15 minutes, the shortest gap Android allows for background checks. For instant notifications, the next step is Firebase Cloud Messaging. That needs a free Firebase project and a small change to the site so it sends a push when something happens. Ask when you want it.
