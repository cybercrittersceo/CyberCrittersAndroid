# F-Droid & IzzyOnDroid Submission Walkthrough

Everything in `CyberCrittersAndroid` is now pre-configured to pass IzzyOnDroid and F-Droid automated compliance checks:
- **License:** Official GNU GPL-3.0 (`LICENSE`) + SPDX headers in Kotlin sources
- **Zero proprietary SDKs:** Only open-source Apache-2.0 AndroidX libraries (`core-ktx`, `activity-ktx`, `webkit`)
- **Zero Google Signing Blobs:** `dependenciesInfo { includeInApk = false; includeInBundle = false }` strips Google's encrypted `DEPENDENCY_INFO_BLOCK`
- **Fastlane Store Listing Ready:** `fastlane/metadata/android/en-US/` (title, descriptions, changelog, 512×512 icon, 1024×500 banner, and 4 horizontal screenshots)
- **Clean Unsigned Build:** Builds cleanly from source without `signing/keystore.properties` (excluded via `.gitignore`)

---

## Step 1: Push `CyberCrittersAndroid` to a Public GitHub Repo

1. Create a new **public** repository on GitHub named `CyberCrittersAndroid` (do **not** initialize with README or License since we already created them).
2. Upload/push the contents of `C:\Users\jacob\.gemini\antigravity\scratch\CyberCrittersAndroid` to `main`.
   - **Double-check before pushing:** Make sure the `signing/` folder (`cybercritters-upload.jks` and `keystore.properties`) is **NOT** uploaded! (`.gitignore` already ignores it, and if uploading manually via the GitHub web UI, skip the `signing/` folder.)
3. In GitHub, go to **Releases → Draft a new release**:
   - **Choose a tag:** `v1.0.0` (create new tag on `main`)
   - **Release title:** `CyberCritters v1.0.0`
   - **Attach binary:** Drag and drop `app/build/outputs/apk/release/app-release.apk` (you can rename it to `CyberCritters-v1.0.0.apk`)
   - Click **Publish release**.

---

## Step 2: Submit to IzzyOnDroid (Fastest F-Droid Ecosystem Listing)

1. Open [IzzyOnDroid Repo Issues on Codeberg](https://codeberg.org/IzzyOnDroid/repodata/issues) (moved from archived GitLab repo; free Codeberg account required).
2. Select the **App Inclusion Request** template (or create a new issue titled `Add CyberCritters (net.cybercritters.app)`).
3. Paste and fill in your GitHub username:

```markdown
- **App Name:** CyberCritters
- **Package ID:** `net.cybercritters.app`
- **Source Code:** https://github.com/cybercrittersceo/CyberCrittersAndroid
- **License:** GPL-3.0-only
- **APK Releases:** https://github.com/cybercrittersceo/CyberCrittersAndroid/releases
- **Fastlane Metadata:** Included at `fastlane/metadata/android/en-US/`
- **Description:** Full-screen horizontal, touchscreen-first sandboxed Android app for CyberCritters.net (interactive 3D Digital Crib, 15 Critter OS cyber/IT labs, retro minigames, and practical security intel).
- **AntiFeatures / Notes:** Loads live web content from `https://www.cybercritters.net` (`NonFreeNet`). APK contains zero Google Play Services, zero Firebase/ad SDKs, and strips `DEPENDENCY_INFO_BLOCK`.
```

Once accepted, CyberCritters automatically appears in **IzzyOnDroid** (searchable inside **Droid-ify**, **Neo Store**, and any **F-Droid** client with IzzyOnDroid enabled), and new GitHub Releases are picked up automatically!

---

## Step 3: Submit to Official F-Droid Main Repo (`f-droid.org`) — Optional

1. Edit `fdroid/net.cybercritters.app.yml` and replace `cybercrittersceo` with your GitHub username.
2. Fork [gitlab.com/fdroid/fdroiddata](https://gitlab.com/fdroid/fdroiddata) on GitLab.
3. Add `metadata/net.cybercritters.app.yml` to your fork and open a **Merge Request** into `fdroid/fdroiddata`.
4. **Honest note on official `f-droid.org` review:** Official F-Droid reviewers sometimes ask web-wrapper apps to bundle core web code offline (rather than loading a live website with CDN scripts/analytics). If an `fdroiddata` reviewer requests that, we can bundle CyberCritters locally inside `app/src/main/assets/` in a follow-up build — meanwhile **IzzyOnDroid** + **Obtainium** + **itch.io** + **Amazon/Samsung** all accept your live-updating APK right away!

---

## Bonus: 1-Click Obtainium Link (Works Instantly After Step 1!)

As soon as your GitHub Release `v1.0.0` is live, any Android user with **Obtainium** can install & auto-update CyberCritters straight from:
`https://github.com/cybercrittersceo/CyberCrittersAndroid`
