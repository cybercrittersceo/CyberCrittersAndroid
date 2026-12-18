# CyberCritters — Google Play Store Launch Guide

This guide walks through publishing the **CyberCritters** Android app (`net.cybercritters.app`) to Google Play and keeping full-screen Trusted Web Activity (TWA) verification active.

## Build Outputs Ready for Upload

| Artifact | Path | Size | Purpose |
| --- | --- | --- | --- |
| **Play Store App Bundle** | `app/build/outputs/bundle/release/app-release.aab` | ~949 KB | Upload this file to Google Play Console |
| **Signed Test APK** | `app/build/outputs/apk/release/app-release.apk` | ~852 KB | Direct sideload testing on an Android phone or emulator |
| **Store App Icon** | `play-store-assets/play-store-icon-512.png` | 512×512 PNG | Upload in Play Console → Store listing → App icon |
| **Store Feature Graphic** | `play-store-assets/feature-graphic-1024x500.png` | 1024×500 PNG | Upload in Play Console → Store listing → Feature graphic |

## Key Technical Specs

- **Package ID:** `net.cybercritters.app`
- **Version:** `1.0.0` (`versionCode = 1`)
- **Min SDK:** API 24 (Android 7.0+)
- **Target / Compile SDK:** API 36 (Android 16 — meets Google Play's August 31, 2026+ requirement)
- **Canonical Origin:** `https://www.cybercritters.net/?source=android-app` (sandboxed full-screen horizontal WebView — zero browser URL bar; external links open outside the app)
- **Orientation:** Locked horizontal (`sensorLandscape`) with immersive full-screen system bars
- **Local Upload Keystore:** `signing/cybercritters-upload.jks` + `signing/keystore.properties` (excluded from Git via `.gitignore`)
- **Upload Key SHA-256:**
  `34:A6:30:16:25:E3:BB:DF:33:50:7C:0C:8E:EF:CB:C6:B8:21:5E:19:E8:CC:7B:C7:2F:19:28:81:A6:E7:10:D2`

> **CRITICAL — Back up your keystore!**
> Store a secure offline backup of `signing/cybercritters-upload.jks` and `signing/keystore.properties` in a password manager or encrypted drive. Do not commit them to any public repository.

---

## Step 1: Deploy the Updated Website to `www.cybercritters.net`

Deploy the updated `CyberCrittersWebsite-main` folder to Vercel (or your live host) so these new URLs are live over HTTPS:

1. `https://www.cybercritters.net/manifest.webmanifest`
2. `https://www.cybercritters.net/sw.js`
3. `https://www.cybercritters.net/offline.html`
4. `https://www.cybercritters.net/privacy.html`
5. `https://www.cybercritters.net/.well-known/assetlinks.json`
6. `https://www.cybercritters.net/images/icons/icon-192.png` & `icon-512.png` (& maskable variants)

Verify `https://www.cybercritters.net/.well-known/assetlinks.json` returns HTTP `200` with `Content-Type: application/json` and no redirect.

---

## Step 2: Create the App & Upload `app-release.aab` in Play Console

1. Open [Google Play Console](https://play.google.com/console) → **Create app**.
   - **App name:** `CyberCritters`
   - **Default language:** English (United States)
   - **App or game:** App (Education or Entertainment)
   - **Free or paid:** Free
2. Go to **Test and release → Testing → Internal testing** (recommended first) → **Create new release**.
3. Ensure **Play App Signing** is enabled (default for new apps), then upload:
   `app/build/outputs/bundle/release/app-release.aab`

---

## Step 3: Optional — Add Google Play's App Signing SHA-256 to `assetlinks.json` (for Verified App Links)

Because the app runs inside a completely sandboxed native WebView, there is **never** a browser URL bar even before `assetlinks.json` is verified. Adding Google Play's App Signing SHA-256 still enables verified Android App Links so tapping `cybercritters.net` links in messages or search opens directly inside the CyberCritters app:

1. In Google Play Console, go to **Test and release → Setup → App signing**.
2. Copy the **SHA-256 certificate fingerprint** under **App signing key certificate**.
3. Add it as a second entry in `CyberCrittersWebsite-main/.well-known/assetlinks.json`:

```json
[
  {
    "relation": [
      "delegate_permission/common.handle_all_urls"
    ],
    "target": {
      "namespace": "android_app",
      "package_name": "net.cybercritters.app",
      "sha256_cert_fingerprints": [
        "34:A6:30:16:25:E3:BB:DF:33:50:7C:0C:8E:EF:CB:C6:B8:21:5E:19:E8:CC:7B:C7:2F:19:28:81:A6:E7:10:D2",
        "PASTE_GOOGLE_PLAY_APP_SIGNING_SHA256_HERE"
      ]
    }
  }
]
```

4. Redeploy `CyberCrittersWebsite-main` so the updated `assetlinks.json` is live at `https://www.cybercritters.net/.well-known/assetlinks.json`.
5. Verify Digital Asset Links using Google's Statement List Tester:
   `https://digitalassetlinks.googleapis.com/v1/statements:list?source.web.site=https://www.cybercritters.net&relation=delegate_permission/common.handle_all_urls`

---

## Step 4: Complete Google Play Store Listing & Compliance Forms

- **Privacy Policy URL:** `https://www.cybercritters.net/privacy.html`
- **App Access:** All functionality is available without login (anonymous commenting needs no account).
- **Ads:** No ads.
- **Data Safety Form (accurate to current CyberCritters codebase):**
  - Does your app collect or share user data? **Yes** (due to optional anonymous Firebase comments and Vercel Analytics).
  - **User-generated content / Other info:** Optional anonymous blog comments stored in Firebase Firestore (associated with an anonymous Firebase Auth ID so authors can edit/delete their own comments). Encrypted in transit (HTTPS). Users can delete their comments on the article page or email `CyberCrittersCEO@gmail.com`.
  - **App activity / Diagnostics:** Aggregated page views and performance metrics via Vercel Web Analytics & Speed Insights.
  - **Data shared with third parties:** None sold or used for advertising.
- **Content Rating & UGC Policy:** Declare that users can post anonymous text comments on blog articles and note that users can edit/delete their own comments and moderators remove abusive comments (via Firebase moderator rules + `CyberCrittersCEO@gmail.com`).
- **Store Graphics:**
  - Upload `play-store-assets/play-store-icon-512.png` (512×512 app icon)
  - Upload `play-store-assets/feature-graphic-1024x500.png` (1024×500 feature graphic)
  - Capture 2–8 mobile screenshots of `https://www.cybercritters.net` (3D Digital Crib, Critter OS PC, Lounge/Arcade minigame, Blog) and upload them under **Phone screenshots**.
- **Payments Policy Note:**
  - The Fourthwall link sells **physical merchandise** (hoodies, tees, hats), which is permitted via external web checkout under Google Play Payments Policy.
  - Note: Review the external **Buy Me a Coffee** tip link in subpage footers if a Play reviewer asks about in-app donations (non-verified nonprofit donations generally should not be promoted as in-app digital unlocks).

---

## Rebuilding Future Updates

Most content updates (3D room items, games, articles, styles) deploy automatically when you update `www.cybercritters.net` — **no Play Store re-upload needed**.

Whenever you do want to ship a new Android wrapper version (e.g., new launcher icon, shortcuts, or updated `targetSdk`):

1. Increment `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Run in PowerShell from this directory:

```powershell
.\gradlew.bat testDebugUnitTest bundleRelease assembleRelease
```

3. Upload the updated `app/build/outputs/bundle/release/app-release.aab` to Play Console.
