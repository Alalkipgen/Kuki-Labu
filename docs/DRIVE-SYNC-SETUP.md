# Drive sync: Google Cloud setup (owner)

Drive sync (docs/DECISIONS.md, Drive sync entries) signs in with
Google Play services' AuthorizationClient. Google recognises the app
by its package name and signing-key SHA-1, so there is no client ID or
secret in the code, and nothing to put in GitHub secrets. Do this once,
in the Google account that owns the project.

## Status (2026-12-17)

| Step | State |
|---|---|
| 1–2 Project, Drive API | ✅ done |
| 3 Website (GitHub Pages) | ✅ live: both addresses in step 4 open |
| 4 Branding | ⏳ owner: home page, privacy policy, authorized domain; then Verify branding |
| 5 Data access `drive.appdata` | ✅ done |
| 6 Android clients (Release, Test APK) | ✅ done |
| 7 Audience External | ✅ done, still **Testing** → publish after 4 |
| 8 Keystore backups | owner keeps them |

## Steps

1. **Project.** <https://console.cloud.google.com> → New project,
   e.g. "Kuki Labu".
2. **Drive API.** APIs & Services → Library → "Google Drive API" →
   Enable.
3. **Website.** The home page and privacy policy are `site/index.html`
   and `site/privacy.html` in this repository; the *Website* workflow
   (`.github/workflows/pages.yml`) publishes them with GitHub Pages
   after every merge that changes `site/`. Once: repository Settings →
   Pages → Build and deployment → Source: **GitHub Actions**; then
   merge the pull request that adds `site/` (or Actions → Website → Run
   workflow). Check that both addresses in step 4 open.
4. **Branding** (Google Auth Platform → Branding):
   - App name "Kuki Labu" — the name on the phone and the website
     (Google checks they match); user support email, developer
     contact email;
   - Application home page `https://alalkipgen.github.io/Kuki-Labu/`;
   - Application privacy policy link
     `https://alalkipgen.github.io/Kuki-Labu/privacy.html`;
   - Authorized domains: `alalkipgen.github.io`;
   - no logo, no terms of service needed.

   Showing the app's name on Google's screen once the app is In
   production takes Google's **brand verification** (Branding →
   Verify branding; usually automatic, in minutes, otherwise 2–3
   business days). It checks that the project owns the authorized
   domain in Google Search Console — see "Domain ownership" below.
5. **Data access.** Add the scope
   `https://www.googleapis.com/auth/drive.appdata` (non-sensitive:
   no verification needed). No other scope: the app reads the account's
   name, email and ID from Drive itself.
6. **Clients** → Create client → Android, twice:
   - package `com.kukilabu.app`, SHA-1 of the **release** key
     `57:ED:69:C0:0D:4E:30:FD:71:C0:B4:33:57:86:0C:A8:B5:4B:F8:D5`
     (read from the published 1.0.0 APK; its SHA-256 is the
     `RELEASE_CERT_SHA256` the release workflow checks). Take it from
     an APK, not from a keystore file — a copy of another key gives
     another SHA-1: `apksigner verify --print-certs app-release.apk`,
     the "SHA-1 digest" line;
   - package `com.kukilabu.app`, SHA-1 of the **Test APK** key
     `11:2D:00:47:A1:2A:4F:1D:6C:41:62:BF:B2:D2:7E:E0:B1:BB:73:A2`.
   No Web client and no client secret are needed. Debug builds are
   package `com.kukilabu.app.dev` and cannot sign in; a developer who
   wants to try sync from Android Studio adds a third Android client
   with that package and their debug key's SHA-1 (`keytool -list -v
   -keystore ~/.android/debug.keystore -alias androiddebugkey
   -storepass android`).
7. **Audience.** User type External. While it says **Testing**, only
   the accounts under Audience → Test users can sign in (add your own
   to try the Test APK now); Google may ask them to sign in again after
   7 days. After step 4: Publish app → **In production**, so any Google
   account can sign in. With only a non-sensitive scope there is no
   app (data-access) verification — only the brand check in step 4.
8. **Keystore.** Keep two backups of the release keystore and its
   passwords: a different key means a different SHA-1, and sign-in
   stops working for that build until a client is added for it.

## Domain ownership (Search Console)

Brand verification asks for the authorized domain's owner in Google
Search Console, signed in with an Owner or Editor of the Cloud project.
`github.io` is a public suffix, so the domain to verify is
`alalkipgen.github.io` itself, as a **URL-prefix** property
`https://alalkipgen.github.io/` (a Domain property needs DNS, which
GitHub keeps). Its root is served by a separate repository named
`Alalkipgen.github.io`, not by this one (whose pages live under
`/Kuki-Labu/`): Search Console's HTML-file method puts its
`google….html` file there, published with GitHub Pages, and that
repository's home page can simply link to `/Kuki-Labu/`.

## Check

Install the Test APK, Settings › Sync with Google › Sign in with Google. A
snackbar "Sign-in isn't set up for this version of the app yet" means
Google did not match the package and SHA-1 (step 6) — wait a few
minutes after creating the client, then check the SHA-1. Google shows
the account picker first and refuses only after an account is chosen,
so the snackbar comes after the picker (before D-188 nothing was
shown at all). "Couldn't sign in (Google error N)" gives Google's own
status code N; logcat has the same line under the tag `KukiLabu`
(`adb logcat -s KukiLabu`), with the code only — never the account.
While the app is in Testing, an account that is not a test user is
refused by Google's own screen.
