# Releasing the Chevron Ten app

Every update gets a version number, a changelog entry and a git tag. Pushing the tag makes
GitHub build the signed app and publish a Release with two files:

- `ChevronTen-<version>.aab`: upload this to Google Play
- `ChevronTen-<version>.apk`: install directly on a phone

## One-time setup

1. **The GitHub repo** is https://github.com/Darkmoon-Hollow-Development/Chevron-Ten-App
2. **Push the code** (not the tags yet):
   ```
   git push origin main
   ```
   The **Build** workflow runs straight away and builds a test APK. Check the Actions tab.
3. **Make your upload key** if you don't have one yet: in Android Studio,
   Build → Generate Signed App Bundle or APK → Create new… Back up the `.jks` file and its passwords.
4. **Add four repository secrets** (GitHub → Settings → Secrets and variables → Actions → New repository secret):

   | Secret | What goes in it |
   |---|---|
   | `C10_KEYSTORE_BASE64` | Your `.jks` file as text. In PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\path\to\upload.jks")) \| Set-Clipboard`, then paste |
   | `C10_KEYSTORE_PASSWORD` | The keystore password |
   | `C10_KEY_ALIAS` | The key alias (for example `upload`) |
   | `C10_KEY_PASSWORD` | The key password |

5. **Push the first release tag:**
   ```
   git push origin --tags
   ```
   The **Release** workflow builds v1.0.0 and publishes it under Releases.

## Every update after that

1. The code changes are committed.
2. Add a section at the top of `CHANGELOG.md`, for example `## [1.0.1] - 2027-01-05`, using the
   Summary / Added / Changed / Removed layout.
3. Run the release script. It bumps `version.properties` (the version name and the Play version code), commits and tags:
   ```
   .\scripts\release.ps1 1.0.1
   ```
4. Push:
   ```
   git push origin main --follow-tags
   ```

If the tag and `version.properties` don't match, the release stops with an error instead of publishing the wrong version.

## Alpha builds for testers

An alpha build runs like the release but installs next to the Play version as **Chevron Ten Alpha**
(its own app ID, `xyz.chevronten.app.alpha`, and a version like `1.0.0-alpha`).

- **On your PC:** in Android Studio open **Build → Select Build Variant…** and set the app to **alpha**,
  then build the APK as usual. It lands in `app\build\outputs\apk\alpha\`.
  Or double-click **app → Tasks → build → assembleAlpha** in the Gradle panel.
- **On GitHub:** every push to main builds one. Open the run in the Actions tab and download
  **chevron-ten-alpha-apk**.

With the signing secrets (or `keystore.properties`) set up, alphas are signed with your upload key, so each new
alpha installs over the last. Without them, a debug key is used.

## Building a signed release on your PC instead

Copy `keystore.properties.example` to `keystore.properties`, fill it in (it's git-ignored, so it never gets pushed),
then use Build → Generate Signed App Bundle in Android Studio, or `gradlew bundleRelease`.
