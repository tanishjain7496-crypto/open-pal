# OPEN PAL – Privacy Policy

**Last updated: 2026-11-25**

## Who We Are
OPEN PAL is a free, open-source Android app published by Tanish Jain. Source code is publicly available at https://github.com/tanishjain7496-crypto/open-pal under the MIT License.

## What OPEN PAL Does
OPEN PAL monitors Instagram Reels and YouTube Shorts usage on your device to help you stay aware of how much short-form video you consume, and optionally block it.

## Data Collection – Summary
> **OPEN PAL collects zero data and transmits nothing.**

| Data Type | Collected? | Transmitted Off-Device? |
|---|---|---|
| Reels / Shorts view counts | Yes – stored locally in app only | ❌ Never |
| App usage duration per session | Yes – stored locally in app only | ❌ Never |
| Personal information (name, email, etc.) | ❌ Never | ❌ Never |
| Location data | ❌ Never | ❌ Never |
| Device identifiers | ❌ Never | ❌ Never |
| Browsing history / content watched | ❌ Never | ❌ Never |
| Contacts, photos, files | ❌ Never | ❌ Never |

OPEN PAL holds **no INTERNET permission**. It is structurally incapable of sending data anywhere.

## Accessibility Service Usage
OPEN PAL uses Android's Accessibility Service API **strictly scoped** to Instagram (`com.instagram.android`) and YouTube (`com.google.android.youtube`). It reads UI node labels to detect whether a Reels or Shorts player is on screen. It does NOT:
- Read message contents, comments, or captions
- Record audio or video
- Take screenshots
- Access any other app

You can revoke the Accessibility Service at any time in **Android Settings › Accessibility › Installed Apps › OPEN PAL** and toggle it off.

## Permissions Explained

| Permission | Why It Is Needed |
|---|---|
| `SYSTEM_ALERT_WINDOW` | Draw the draggable floating counter widget and optional block shield over Instagram and YouTube |
| `PACKAGE_USAGE_STATS` | Detect when Instagram or YouTube becomes the foreground app to auto-show or hide the widget |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keep the counter widget running reliably in the background while you use target apps |
| `POST_NOTIFICATIONS` | Show the persistent notification required by Android for foreground services |
| `BIND_ACCESSIBILITY_SERVICE` | Detect Reels/Shorts on-screen (see Accessibility Service section above) |

## User Controls & Rights
- **View your data**: Open OPEN PAL › Dashboard to see your counts at any time.
- **Delete all data**: Open OPEN PAL › Settings › scroll to "Data & Privacy" › tap **Clear All Data**.
- **Stop the service**: Open OPEN PAL › Settings › toggle off "Enable Counter Widget".
- **Uninstall**: Android Settings › Apps › OPEN PAL › Uninstall. All local data is deleted automatically by Android.
- **Revoke Accessibility Service**: Android Settings › Accessibility › Installed Apps › OPEN PAL › toggle off.

## Automated Actions (Blocking Modes)
If you enable **Auto-Exit (Back)** or **Auto-Scroll Past** blocking modes in Settings, OPEN PAL will automatically perform back-press or swipe-up gestures on Instagram or YouTube when a Reel/Short is detected. This only occurs when **you explicitly enable** these modes. The Overlay Shield mode shows a screen you must tap yourself and performs no automated gestures.

## Changes to This Policy
If this policy is ever updated, the new version will be committed to the public GitHub repository and the "Last updated" date will change. Because OPEN PAL has no internet access, it cannot notify you in-app; check the repository if you want to review updates.

## Contact
Open an issue at https://github.com/tanishjain7496-crypto/open-pal/issues

---
*OPEN PAL is provided as-is under the MIT License with no warranty.*
