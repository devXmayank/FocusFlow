# FocusFlow v2.0 — Free, Open-Source Study Timer & Distraction Blocker

**FocusFlow** is a 100% free, ad-free, open-source, offline-first alternative to **Regain** — built specifically for **Android tablets** (and phones) with **Cypher**, your friendly focus shield bot.

> **Zero subscriptions. Zero ads. Zero analytics. Zero cloud accounts. All data stays strictly on your device.**

---

## Download Latest APK
- **Download:** [`releases/FocusFlow-v2.0.0.apk`](releases/FocusFlow-v2.0.0.apk) *(Android 8.0+ / `minSdk 26`, `targetSdk 35`, non-debuggable minified release build)*

---

## What's New in v2.0
- **Redesigned Cypher Shield Logo:** Clean centered adaptive icon (with round & Android 13+ monochrome support).
- **Duolingo-Style Interactive Tutorial:** Meet **Cypher**, pick your study goal, preview Dark/Light themes live, review the privacy guarantee, and set up permissions step-by-step.
- **9 Dark & Light Themes + Quick Toggle:** Charcoal Dark, AMOLED Black, Midnight Aurora, Forest Rain, Lo-fi Sunset, Cosmic Space, Ocean Deep, Cloud Light, and Paper Minimal.
- **Strict YouTube Study Mode:** Blocks Shorts, Trending, Home feed, **Up Next / related entertainment sidebar**, comments, and entertainment searches directly inside the Study YT player.
- **YouTube Floating / PiP Pop-Up Blocker:** Scans all interactive windows to detect and dismiss floating Shorts & Picture-in-Picture popups during focus sessions.
- **Instant End-Session Unlock:** Ending a focus session immediately unlocks YouTube & blocked apps (unless an active schedule or daily limit is enabled).
- **Stopwatch Safety + Emergency Rescue Unlock:** Stopwatch can never permanently lock Strict Mode (6-hour hard failsafe cap on strict timers), and every blocking shield includes a deliberate **Emergency Rescue (`UNLOCK`)** backup plus a Settings reset button so you can never get locked out of your tablet.
- **Midnight-Accurate Streaks & Study Time:** Studying across midnight (e.g., 11:30 PM → 12:15 AM) splits minutes accurately across both days so your streak never breaks.
- **Leaderboard with Share Codes:** Top-3 podium, Daily/Weekly/Streak rankings, and offline shareable `FF2-...` score codes to compete with friends on WhatsApp or Discord without needing an account.
- **Owner-Only Private Stats Lock:** Protect your Insights & app usage history behind a 4-digit PIN (stored as a local SHA-256 hash) and optionally hide the Insights tab completely (long-press **Cypher's icon** to reopen).
- **Multi-Language Support:** Built-in **English**, **हिन्दी (Hindi)**, and **Hinglish** switcher.

---

## Complete Feature List (All Free & Unlocked)
- **Focus Timer Suite:** Countdown (5–180m), full **Pomodoro**, open-ended **Stopwatch**, custom subject tags, foreground timer notification, and **Fullscreen Zen Mode**.
- **Strict Mode & Tablet Guards:** Lock sessions against early exit, block split-screen & floating windows, Settings tamper guard, and optional Device Admin uninstall prevention.
- **App Blocking & Daily Limits:** Block chosen apps during sessions/schedules or enforce daily per-app usage budgets via `UsageStatsManager`.
- **Reels, Shorts & Spotlight Blocker:** Block YouTube Shorts, Instagram Reels, Facebook Reels, and Snapchat Spotlight while keeping DMs & search usable.
- **Website & Browser Study Mode:** Blocklist or allowlist-only mode across Chrome, Brave, Edge, Firefox, Samsung Internet, Opera & DuckDuckGo, built-in adult filter, and timed Strict Website Locks.
- **Unlimited Weekly Schedules:** Visual weekly tablet calendar grid with auto-enforced focus windows.
- **Offline Focus Sounds (DSP):** Gentle Rain, Lo-fi Ambience, White Noise, Deep Focus (Brown) Noise, Space Drift, Binaural 40 Hz Gamma & 10 Hz Alpha — generated locally with zero streaming.

---

## Trust, Security & Permission Transparency

Because FocusFlow is an **open-source blocker**, you can inspect every single line of code in this repository before installing. There are **no ad SDKs, no analytics SDKs, and no remote servers**.

| Permission | Why FocusFlow Needs It | Where Data Goes |
|---|---|---|
| **Accessibility Service** | Detects blocked apps, Shorts/Reels/Spotlight, floating PiP popups, split-screen bypasses, and browser URLs. | **Never leaves your tablet.** |
| **Usage Access** | Reads foreground app duration for daily limits and your private screen-time report. | **Never leaves your tablet.** |
| **Display Over Other Apps** | Launches Cypher's blocking shield over distracted apps. | On-device UI only. |
| **Notifications** | Displays your running timer, Pomodoro transitions, and evening streak reminder. | On-device only. |
| **Ignore Battery Optimization** | Stops Android from killing the timer/blocker in the background. | OS power setting only. |
| **Device Admin *(Optional)*** | Prevents uninstalling FocusFlow during an active Strict Mode session. | Can be disabled anytime when Strict Mode is off. |

---

## Install Guide (Play Protect & Android 13–15 Restricted Settings)

### Step 1: Install the APK
Download [`FocusFlow-v2.0.0.apk`](releases/FocusFlow-v2.0.0.apk) on your Android tablet and tap it to install.

**Seeing a Google Play Protect warning?** *(Very common in India for sideloaded apps that use Accessibility Service)*:
- **Option A:** Tap **More details** → **Install anyway**.
- **Option B (no "Install anyway" button):**
  1. Open **Google Play Store** → profile picture → **Play Protect** → gear icon (⚙️).
  2. Temporarily turn **off** **Scan apps with Play Protect**.
  3. Install `FocusFlow-v2.0.0.apk`.
  4. Immediately turn **Scan apps with Play Protect** **back ON**.
- **Option C (USB / ADB):**
  ```bash
  adb install -r FocusFlow-v2.0.0.apk
  ```

### Step 2: Unlock Accessibility on Android 13 / 14 / 15
If the **Accessibility Service** switch is grayed out and says **"Restricted setting"**:
1. Open tablet **Settings → Apps → FocusFlow**.
2. Tap **⋮** (three dots in the top-right corner).
3. Tap **Allow restricted settings** (confirm with PIN/fingerprint).
4. Return to **FocusFlow → More → Tablet Permissions Hub** and enable **FocusFlow Study Blocker**.

---

## Building from Source
Requires JDK 17+, Android SDK 35, and Gradle 8.8+:
```bash
gradle assembleRelease
```

---

## License & Sharing
Free for personal study & educational use. Feel free to star, fork, or share with fellow students!
