# CyberCritters for Android

**Secure Your Paw!** — The official horizontal, touchscreen-first, sandboxed Android app for [CyberCritters.net](https://www.cybercritters.net).

![CyberCritters Banner](fastlane/metadata/android/en-US/images/featureGraphic.png)

## Features

- **Completely Sandboxed Full-Screen Experience:** No browser URL bar, tabs, or tracking chrome. Navigation inside the app is strictly restricted to `https://www.cybercritters.net` and `https://cybercritters.net`; external links open cleanly in your system browser.
- **Horizontal Touchscreen-First UI (`sensorLandscape`):** Designed for landscape play with uncluttered mobile navigation pills, swipeable bottom controls, and native Android Back button support.
- **3D Digital Crib & Virtual Thumbsticks:** Orbit 360° or explore First-Person Free Roam using an on-screen circular Virtual Walk Thumbstick.
- **Critter OS PC (15 Interactive Cyber & IT Labs):** 4-column single-tap mobile app launcher with Terminal, Cipher Lab, DNS & WHOIS, Packet Sniffer, Phish Detector, Logic Gate Lab, PassForge Lab, Cyber Snake, and more.
- **Arcade & Lounge Minigames:** Circular touchscreen joystick and touch gamepads built right in.
- **Privacy & FOSS Friendly:** Zero Google Play Services, zero Firebase Android SDK, zero ad SDKs, and no Google `DEPENDENCY_INFO_BLOCK` in release APKs.

## Screenshots

| 3D Digital Crib | Mobile Hub |
| --- | --- |
| ![3D Digital Crib](fastlane/metadata/android/en-US/images/phoneScreenshots/1-digital-crib.png) | ![Mobile Hub](fastlane/metadata/android/en-US/images/phoneScreenshots/2-mobile-hub.png) |

| Free Roam Thumbstick | Critter OS PC |
| --- | --- |
| ![Free Roam](fastlane/metadata/android/en-US/images/phoneScreenshots/3-free-roam-thumbstick.png) | ![Critter OS](fastlane/metadata/android/en-US/images/phoneScreenshots/4-critter-os-touch.png) |

## Building from Source

Requires **JDK 21** (or JDK 17+) and **Android SDK API 36**:

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build unsigned release APK (used by F-Droid / CI)
./gradlew assembleRelease

# Build signed release APK & AAB (requires local signing/keystore.properties)
./gradlew bundleRelease assembleRelease
```

Release artifacts are written to:
- `app/build/outputs/apk/release/`
- `app/build/outputs/bundle/release/`

## Privacy

See our [Privacy Policy](https://www.cybercritters.net/privacy.html). No account sign-up is required.

## License

Licensed under the **GNU General Public License v3.0 (GPL-3.0-only)** — see [LICENSE](LICENSE) for full terms.
