# Publishing CyberCritters to F-Droid & Other Android App Stores

Your Android project (`net.cybercritters.app`) contains **zero Google Play Services, zero Firebase Android SDK, and zero ad/tracker blobs** — only open-source Apache-2.0 AndroidX libraries (`core-ktx`, `activity-ktx`, `webkit`). That makes it easy to publish across F-Droid-compatible repos and free alternative Android stores!

Standard F-Droid / Fastlane store metadata is already scaffolded in:
`fastlane/metadata/android/en-US/`

---

## Build Artifacts Ready to Upload

| File | Path | Where to Use |
| --- | --- | --- |
| **Signed APK (~650 KB)** | `app/build/outputs/apk/release/app-release.apk` | F-Droid self-hosted repo, IzzyOnDroid, Obtainium, itch.io, Amazon Appstore, Samsung Galaxy Store, direct website download |
| **Signed AAB (~727 KB)** | `app/build/outputs/bundle/release/app-release.aab` | Google Play Console, Amazon Appstore |
| **App Icon (512×512)** | `play-store-assets/play-store-icon-512.png` | All stores |
| **Feature Graphic (1024×500)** | `play-store-assets/feature-graphic-1024x500.png` | Play Store, F-Droid / Fastlane, itch.io |

---

## 1. F-Droid Ecosystem (3 Options)

### Option A: IzzyOnDroid (Recommended Fast Track into the F-Droid Ecosystem — Free)
IzzyOnDroid is the largest community F-Droid repository (pre-configured in Droid-ify / Neo Store, and 1-click installable in official F-Droid) and accepts your pre-built signed APK directly from GitHub Releases.

1. Push `CyberCrittersAndroid` to a **public GitHub repository** (verify `signing/` and `*.jks` stay excluded via `.gitignore`).
2. Add an open-source `LICENSE` file (such as **MIT** or **GPL-3.0**) to the root of the GitHub repository.
3. Copy `play-store-assets/play-store-icon-512.png` to `fastlane/metadata/android/en-US/images/icon.png` and `play-store-assets/feature-graphic-1024x500.png` to `fastlane/metadata/android/en-US/images/featureGraphic.png` (already copied for you!).
4. On GitHub, create a Release tagged `v1.0.0` and attach `app/build/outputs/apk/release/app-release.apk`.
5. Submit an inclusion request at: `https://gitlab.com/IzzyOnDroid/repo/-/issues` (choose the **App Inclusion Request** template and link your GitHub repository).

### Option B: Your Own Self-Hosted F-Droid Repo (Instant, 100% Control — Free)
You can host your own official F-Droid repository directly on GitHub Pages or `https://www.cybercritters.net/fdroid/repo`:

1. Create a repo (e.g., `cybercritters-fdroid-repo`) on GitHub with GitHub Pages enabled.
2. Place `app-release.apk` inside `repo/` and run [`fdroidserver`](https://f-droid.org/en/docs/Setup_an_F-Droid_App_Repo/) (`fdroid init` → `fdroid update --create-metadata`), or use a free GitHub Action such as `fdroid-repo`.
3. Publish your repo link + QR code on `www.cybercritters.net` — any F-Droid user scans it once and automatically receives signed app updates whenever you upload a new APK.

### Option C: Official F-Droid Main Repo (`f-droid.org`) — Important Policy Note
Official `f-droid.org` builds every app from source on F-Droid's own servers and enforces strict FOSS rules:
- Your repo must be public under an OSI license with zero proprietary binaries.
- **Web-wrapper heads-up:** Official F-Droid flags apps that depend on live remote websites/CDNs (`cdn.tailwindcss.com`, `cdn.jsdelivr.net`, Firebase, Vercel Analytics) with `NonFreeNet` / `Tracking` Anti-Features, and often rejects thin wrappers of live websites unless the core app assets are bundled locally offline.
- If you want official `f-droid.org` inclusion later, the cleanest path is bundling the website assets inside `app/src/main/assets/` with local copies of Three.js/Tailwind and no analytics; otherwise **IzzyOnDroid** or a **Self-Hosted F-Droid Repo** works right away with your live-updating app.

---

## 2. Obtainium (Free — Zero Review Wait, Auto-Updates from GitHub)
[Obtainium](https://obtainium.imranr.dev/) is widely used by Android privacy/FOSS users to install and auto-update apps directly from GitHub Releases:
1. Publish `app-release.apk` in a GitHub Release (`v1.0.0`).
2. Share your GitHub repo URL (or a 1-click Obtainium import link) on `www.cybercritters.net`.

---

## 3. itch.io (Free — Great Fit for CyberCritters' 3D Crib & Minigames)
1. Sign in at `https://itch.io/dashboard` → **Create new project**.
2. Set **Kind of project:** Downloadable, **Pricing:** Free (or Name Your Own Price), and check **Android**.
3. Upload `app/build/outputs/apk/release/app-release.apk`.
4. Upload `play-store-assets/feature-graphic-1024x500.png` as the cover banner + your horizontal app screenshots.
5. Click **Save & view page** → switch visibility to **Public** (publishes immediately!).

---

## 4. Amazon Appstore (Free — \$0 Developer Fee)
1. Register a free account at `https://developer.amazon.com/apps-and-games`.
2. Click **Add a New App → Android**, upload `app-release.aab` (or `app-release.apk`).
3. Fill in listing details from `fastlane/metadata/android/en-US/`, upload the 512×512 icon, feature graphic, and horizontal screenshots, set Privacy Policy to `https://www.cybercritters.net/privacy.html`, and submit for review.

---

## 5. Samsung Galaxy Store (Free — \$0 Developer Fee)
1. Register a free seller account at `https://seller.samsungapps.com`.
2. Click **Add New Application → Android**, upload `app-release.apk`.
3. Upload icon, banner, horizontal screenshots, and Privacy Policy URL (`https://www.cybercritters.net/privacy.html`), then submit.

---

## 6. Direct APK Download on `www.cybercritters.net` (Free, Instant)
Upload `app-release.apk` (renamed e.g. `CyberCritters-v1.0.0.apk`) to GitHub Releases and add a **"Download Android App (.apk)"** button on your site. Users tap it on their Android phone, allow installing from browser once, and get the full horizontal sandboxed CyberCritters app immediately.

---

## 7. Google Play Store (\$25 One-Time Fee)
See `PLAY_STORE_LAUNCH.md` in this folder for the complete step-by-step Play Console checklist using `app/build/outputs/bundle/release/app-release.aab`.
