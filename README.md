# FocusFlow — Personal Study Timer & Distraction Blocker (Android Tablet & Phone)

A 100% free, ad-free, offline-first personal focus app inspired by **Regain** — with **every Pro feature unlocked**, built natively in Kotlin + Jetpack Compose + Material 3, and designed with a responsive **two-pane tablet layout** (`NavigationRail` on screens >= 600dp).

## Features (All Free, Zero Paywalls)
- **Focus Timer Suite:** Countdown timer (5–180m), full **Pomodoro** (custom focus, short/long break, rounds, auto-start), and open-ended **Stopwatch**, backed by a real foreground service notification.
- **Strict Mode & Block Protection:** Lock active sessions so you can't quit early; optional **Device Admin uninstall prevention**, **Settings tamper guard**, and **split-screen / floating-window guard** (essential on Android tablets).
- **App Blocking & Daily Limits:** Block chosen installed apps during focus sessions/schedules, or set daily per-app usage budgets via `UsageStatsManager`.
- **Reels, Shorts & Spotlight Blocker:** Uses the local Accessibility Service to block **YouTube Shorts**, **Instagram Reels**, **Facebook Reels**, and **Snapchat Spotlight** while keeping DMs, search, and regular app use working.
- **YouTube Study Mode:** Built-in distraction-free WebView player for your allowlisted educational channels (blocks Shorts & home feed) + option to block the YouTube home feed app-wide.
- **Website & Browser Study Mode:** Block distracting sites, enable **allowlist-only Study Mode**, built-in **adult content filter**, and commit **Strict Website Locks** across Chrome, Brave, Edge, Firefox, Samsung Internet, Opera & DuckDuckGo.
- **Unlimited Weekly Schedules:** Visual weekly tablet calendar grid; automatically blocks distractions when a study window starts.
- **Offline Focus Sounds (DSP):** Real stereo audio synthesized locally with zero streaming — Gentle Rain, Lo-fi Ambience, White Noise, Deep Focus (Brown) Noise, Space Drift, Binaural 40 Hz Gamma & 10 Hz Alpha.
- **All 7 Themes Unlocked:** Midnight Aurora, Forest Rain, Lo-fi Sunset, Cosmic Space, Ocean Deep, AMOLED Obsidian, and Paper Minimal + **Fullscreen Zen Mode**.
- **Screen-Time Insights & Streaks:** Real tablet usage breakdown (Productive / Distracting / Neutral), 7-day bar chart, subject distribution, 28-day streak heatmap, evening streak reminder, and blocked-event log.
- **Focus Groups & Companion ("Nori"):** Create local accountability groups, share/copy progress codes, track friend leaderboards, and export/import full JSON backups.

## Installing on Your Android Tablet
1. Copy the built APK (`app/build/outputs/apk/debug/app-debug.apk`) to your tablet, or install over USB with:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
2. Open **FocusFlow** and go to **More → Tablet Permissions Hub**.
3. Enable:
   - **Accessibility Service** (`FocusFlow Study Blocker`) — powers app, Reels/Shorts, website & split-screen blocking (all data stays strictly on your tablet).
   - **Usage Access** — powers screen-time reports and daily app limits.
   - **Display Over Other Apps** — powers the instant blocking shield.
   - **Notifications** & **Ignore Battery Optimization** — keeps timers & blocking reliable in the background.
   - *(Optional)* **Strict Uninstall Prevention** (Device Admin) — prevents uninstalling while Strict Mode is active.

> **Android 13/14/15 Tip (Sideloaded APK):** If Android grays out the Accessibility toggle with *"Restricted setting"*, open **Settings → Apps → FocusFlow → ⋮ (top right) → Allow restricted settings**, then return to Accessibility and turn it on.

## Building from Source
Requires JDK 17+, Android SDK 35, and Gradle 8.8+:
```bash
gradle assembleDebug
```
