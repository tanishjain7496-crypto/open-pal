# OPEN PAL

An open-source Android app that floats a lightweight, draggable **Brain Pal + counter pill** whenever you open **Instagram** or **YouTube**, silently counts Reels and Shorts viewed for **3+ seconds**, and lets you block short-form video feeds directly inside the official apps.

## Features

- **Minimal Draggable Floating Pill**: Shows your Brain Pal mood emoji (`😄` Happy `< 100`, `😓` A Bit Tired `100–200`, `😵` Exhausted `> 200`) and live total count. Tapping opens quick controls to toggle per-app blocking.
- **Silent 3-Second Watch Rule**: Runs `ViewTimer` quietly in the background without redrawing UI every frame — scrolling past in under 3 seconds does not count, watching for 3+ seconds (configurable `1s–10s`) logs `+1` view with duplicate prevention.
- **300-Reel Daily Hard Lock**: Once your combined daily Reels + Shorts count reaches **300**, blocking locks **ON** for both Instagram and YouTube until midnight across the Dashboard, Floating Widget, and Block Shield (survives counter resets and notification controls).
- **Reels & Shorts Blocking Modes**:
  - **Overlay Shield**: Covers Reels/Shorts with a calm block screen and a one-tap **Leave** button.
  - **Auto-Exit (Back)**: Uses the Accessibility Service to press Back automatically when short-form video opens.
  - **Auto-Scroll Past**: Performs a swipe gesture past short-form clips.
- **Warm & Bright Material 3 UI**: Today / 7-day / 30-day / All-time metrics, 7-day stacked bar chart, Brain Pal mascot, and privacy/uninstall controls.

## Privacy & Open-Source Guarantee

- **Zero Internet Permission**: `android.permission.INTERNET` is not requested in `AndroidManifest.xml`. Your viewing stats never leave your phone.
- **Scoped Accessibility Service**: `accessibility_config.xml` restricts accessibility events strictly to `com.instagram.android` and `com.google.android.youtube`.
- **100% Local Storage**: All counts live in a local Room SQLite database (`open_pal_views.db`) and `SharedPreferences`. See [PRIVACY_POLICY.md](PRIVACY_POLICY.md).

## Latest APK

- [apk/OPEN-PAL-v1.4.0.apk](apk/OPEN-PAL-v1.4.0.apk) (`versionCode 4`, `versionName 1.4.0`)

## Architecture

```
com.openpal
├── blocking/      # BlockDecision, cooldowns, snoozes & 300-reel hard-lock enforcement
├── data/          # Room entity, DAO, database, PrefsManager, ViewRepository
├── detection/     # ReelDetector, ShortsDetector, ViewTimer (pure JVM-testable)
├── model/         # Platform, BlockMode, BrainMood, ScreenSnapshot, ScreenNode
├── overlay/       # FloatingWidgetView, BlockOverlayView (WindowManager XML)
├── service/       # ScreenReaderService, OverlayService, ForegroundAppMonitor
├── state/         # LiveSessionState shared runtime state
├── ui/            # Jetpack Compose Dashboard, Onboarding, Settings, BrainPalMascot
└── util/          # PermissionHelper
```

## Build & Run Tests

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

## License

MIT — see [LICENSE](LICENSE).
