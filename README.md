# OPEN PAL

An open-source Android app that floats a live counter widget whenever you open **Instagram** or **YouTube**, counts Reels and Shorts viewed for **3+ seconds**, and lets you block Reels and Shorts directly inside the official apps.

## Features

- **Floating Counter Widget**: Draggable overlay pill that automatically appears when Instagram or YouTube opens and hides as soon as you switch away. Tap to expand for live per-app counts and instant block toggles.
- **3-Second View Rule**: Uses a deterministic timer (`ViewTimer`) — scrolling past a Reel or Short in under 3 seconds does not count. Watching for 3+ seconds (configurable `1s–10s`) logs exactly 1 view and avoids double-counting.
- **Reels & Shorts Blocking**: Toggle blocking independently for Instagram Reels and YouTube Shorts with three modes:
  - **Overlay Shield**: Covers Reels/Shorts with a calm block screen and a one-tap **Leave** button.
  - **Auto-Exit**: Automatically triggers Back navigation when entering Reels or Shorts.
  - **Auto-Scroll Past**: Performs a swipe gesture past short-form video feeds.
- **Analytics & Controls**: Today / 7-day / 30-day / All-time counts, 7-day stacked bar chart, and Warm & Bright Material 3 interface.

## Privacy & Open-Source Guarantee

- **Zero Internet Permission**: `android.permission.INTERNET` is not requested in `AndroidManifest.xml`. Your viewing stats never leave your phone.
- **Scoped Accessibility Service**: `accessibility_config.xml` restricts accessibility events strictly to `com.instagram.android` and `com.google.android.youtube`.
- **100% Local Storage**: All counts live in a local Room SQLite database (`open_pal_views.db`) and `SharedPreferences`.

## Architecture

```
com.openpal
├── blocking/      # BlockDecision & cooldown/snooze coordinator
├── data/          # Room entity, DAO, database, PrefsManager, ViewRepository
├── detection/     # ReelDetector, ShortsDetector, ViewTimer (pure JVM-testable)
├── model/         # Platform, BlockMode, ScreenSnapshot, ScreenNode
├── overlay/       # FloatingWidgetView, BlockOverlayView (WindowManager XML)
├── service/       # ScreenReaderService, OverlayService, ForegroundAppMonitor
├── state/         # LiveSessionState shared runtime state
├── ui/            # Jetpack Compose Dashboard, Onboarding, History, Settings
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
