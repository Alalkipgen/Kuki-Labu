# Release and owner setup

For the owner: how an app version ships, the signing key, and the
one-time Google setup that Sync with Google needs. Hymn data updates
ship separately — docs/DATA.md, "Hymn updates".

## Owner checklist

| Task | State |
|---|---|
| Google Cloud project, Drive API, scope, Android clients (step 1–6 below) | ✅ done |
| Website (GitHub Pages): home page and privacy policy | ✅ live |
| Release SHA-1 `57:ED:…:F8:D5` on the Release Android client (step 6) | ⏳ check — sign-in fails without it |
| Branding: app name "Kuki Labu", home page, privacy policy, authorized domain; then Verify branding (step 4) | ⏳ |
| Audience: Publish app → In production (step 7) | ⏳ after Branding; until then only test users can sign in |
| Two backups of the release keystore and its passwords | ⏳ owner |
| Two-phone sync test (favourites, collections, setlists) on real phones | ⏳ |
| First production hymn update (needs a book with settled rights) | ⏳ |

## Ship an app version

1. Rename the CHANGELOG's top section to `## [X.Y.Z] - YYYY-MM-DD` in
   a pull request and merge it. The release workflow refuses a tag
   whose version is not the top section. Keep each item on one line:
   phones on 1.0.0 read the notes line by line, and the update sheet
   shows the first three items.
2. Tag the merge commit: `git tag -a vX.Y.Z -m "Kuki Labu X.Y.Z"` and
   push the tag. Tags `v*` cannot be moved or deleted.
3. Actions → *Release* waits for approval of the `release`
   environment: Review deployments → Approve. The run builds and signs
   the APK (versionCode `MAJOR*10000 + MINOR*100 + PATCH`), checks the
   package, version, signer and bundled hymns, and creates a **draft**
   release with `app-release.apk` and `SHA256SUMS.txt`.
4. Check the draft's APK: `sha256sum -c SHA256SUMS.txt`;
   `aapt2 dump badging app-release.apk` (package `com.kukilabu.app`,
   the new versionCode and versionName);
   `apksigner verify --print-certs app-release.apk` (SHA-256
   `1944285717cbcc51e382bc0e626dfec1a010fd252cda6d24260346b32e2a1cd2`).
5. Do the device pass below, then publish the draft as **Latest**.
   Phones find it under Settings › App › Check for updates, and the
   website's Download button (`releases/latest/download/app-release.apk`)
   serves it at once — so the asset keeps the name `app-release.apk`.

### Device pass

Oldest available phone, airplane mode, in bright light and a dim
room: find hymn 1; open a hymn by a called-out number; search a
remembered lyric line; star it; read a whole hymn at the largest text
size; close and reopen the app (favourites and history kept); About
shows the app version, hymn data version and each book's credits. Any
failure blocks the release.

## Signing key

The release key's certificate: SHA-256
`19:44:28:57:…:2A:1C:D2` (the repository variable
`RELEASE_CERT_SHA256` the release workflow checks) and SHA-1
`57:ED:69:C0:0D:4E:30:FD:71:C0:B4:33:57:86:0C:A8:B5:4B:F8:D5`. The
keystore lives only in GitHub secrets and the owner's backups. Keep two
backups of it and its passwords: phones accept updates only from the
same key, and Google sign-in knows the app by this SHA-1. Read a
certificate from an APK, not from a keystore file — a copy of another
key gives other digests.

## Sync with Google: Google Cloud setup

Drive sync (docs/DECISIONS.md, Drive sync entries) signs in with
Google Play services' AuthorizationClient. Google recognises the app
by its package name and signing-key SHA-1, so there is no client ID or
secret in the code and nothing in GitHub secrets. Do this once, in the
Google account that owns the project.

1. **Project.** <https://console.cloud.google.com> → New project,
   e.g. "Kuki Labu".
2. **Drive API.** APIs & Services → Library → "Google Drive API" →
   Enable.
3. **Website.** The home page and privacy policy are `site/index.html`
   and `site/privacy.html`; the *Website* workflow (`pages.yml`)
   publishes them with GitHub Pages after every merge that changes
   `site/`. Once: repository Settings → Pages → Source: **GitHub
   Actions**.
4. **Branding** (Google Auth Platform → Branding):
   - App name "Kuki Labu" — the name on the phone and the website
     (Google checks they match); user support email, developer
     contact email;
   - Application home page `https://alalkipgen.github.io/Kuki-Labu/`;
   - Application privacy policy link
     `https://alalkipgen.github.io/Kuki-Labu/privacy.html`;
   - Authorized domains: `alalkipgen.github.io`;
   - no logo, no terms of service.

   Showing the app's name on Google's screen once the app is In
   production takes **brand verification** (Branding → Verify
   branding; usually minutes, otherwise 2–3 business days). It checks
   that the project owns the authorized domain in Search Console (see
   below).
5. **Data access.** Add the scope
   `https://www.googleapis.com/auth/drive.appdata` (non-sensitive: no
   verification needed). No other scope: the app reads the account's
   name, email and ID from Drive itself.
6. **Clients** → Create client → Android, twice:
   - package `com.kukilabu.app`, SHA-1 of the **release** key
     `57:ED:69:C0:0D:4E:30:FD:71:C0:B4:33:57:86:0C:A8:B5:4B:F8:D5`;
   - package `com.kukilabu.app`, SHA-1 of the **Test APK** key
     `11:2D:00:47:A1:2A:4F:1D:6C:41:62:BF:B2:D2:7E:E0:B1:BB:73:A2`.

   No Web client and no client secret. Debug builds
   (`com.kukilabu.app.dev`) cannot sign in unless a developer adds a
   third Android client with that package and their debug key's SHA-1.
7. **Audience.** User type External. While it says **Testing**, only
   the accounts under Audience → Test users can sign in, and Google may
   ask them again after 7 days. After step 4: Publish app → **In
   production**. With only a non-sensitive scope there is no data-access
   verification — only the brand check.

**Domain ownership.** `github.io` is a public suffix, so Search
Console verifies `https://alalkipgen.github.io/` as a **URL-prefix**
property (signed in as an Owner or Editor of the Cloud project). That
root is served by the separate `Alalkipgen.github.io` repository: its
HTML-file method puts the `google….html` file there, and its home page
links to `/Kuki-Labu/`.

**Check.** Install the Test APK → Settings › Sync with Google › Sign
in with Google. After the account picker:
- "Sign-in isn't set up for this version of the app yet" — Google did
  not match the package and SHA-1 (step 6); wait a few minutes after
  creating a client, then check the SHA-1.
- "Couldn't sign in (Google error N)" — Google's own status code;
  `adb logcat -s KukiLabu` shows the same code (never the account).
- In Testing, an account that is not a test user is refused by
  Google's own screen.
