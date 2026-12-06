<div align="center">

# BetterLinage

**An all-in-one lightweight Xposed module bringing refined iOS-inspired aesthetics, adaptive vibrancy, and clean layout tweaks to AOSP & LineageOS without sacrificing performance.**

`Android 12 – 17` • `LSPosed / Vector API` • `LineageOS 19.1 – 24` • `Status: Passing`

</div>

---

## ✨ Features

* **iOS 8 Centered Status Bar:**
  * Rearranges status bar elements for a balanced layout: **centered clock**, **signal & Wi-Fi on the left**, and **battery on the right**.
  * Automatically adapts text and icon tinting to light/dark wallpapers and system themes.
* **Lockscreen Enhancements & iOS 16 Media Player:**
  * **Clock & Date Sync:** Automatically matches the lockscreen date font and color with the main clock.
  * **Clean Lockscreen:** Hides the bottom padlock / fingerprint entry icon (`device_entry_icon_view` & `lock_icon_view`) using `View.INVISIBLE` + zero alpha interception so `ConstraintLayout` notification bounds stay intact.
  * **Expandable Album Art Player:** Compact frosted-glass player capsule on the lockscreen that smoothly expands into a large cover-art view with dynamic palette-based background tinting on tap.
* **iOS 16 Adaptive Vibrancy Dock:**
  * Transforms the stock launcher (`Trebuchet`) hotseat into a floating rounded dock supporting **3 to 5 icons**.
  * **Zero-Lag Cached Luminance:** Analyzes bottom wallpaper brightness once upon wallpaper change to switch seamlessly between milky-white and deep-graphite glass tones with zero real-time GPU overhead.
* **Instant Stock Fallback & Cross-Version Safety:**
  * Built-in module settings UI with individual feature toggles and one-tap **SystemUI restart** to revert cleanly to stock LineageOS layout at any time.
  * Dynamic resource resolution (`getIdentifier`) with safe fallback handlers across LineageOS 19.1 through 24.

---

## 📸 Preview

| Stock LineageOS | BetterLinage (Lockscreen) | BetterLinage (Home & Dock) |
| :---: | :---: | :---: |
| <img src="screenshot/stock.jpg" width="220"/> | <img src="screenshot/lockscreen.jpg" width="220"/> | <img src="screenshot/homescreen.jpg" width="220"/> |

---

## 📲 Installation

1. Ensure **Magisk** (with Zygisk enabled) and **LSPosed** (or **Vector**) are installed on your device.
2. Download the latest APK from the **Releases** page (or **Actions** build artifacts).
3. Install the APK on your device.
4. Open **LSPosed / Vector** → **Modules** → Enable **BetterLinage**.
5. Make sure **`System UI` (`com.android.systemui`)** and **`Trebuchet` (`com.android.launcher3`)** are selected in the module scope.
6. Reboot your device (or soft-reboot SystemUI).

---

## 🛠️ Building from Source

This repository uses **GitHub Actions** to compile the APK automatically on every push without requiring a local Android Studio setup.

1. Fork this repository.
2. Go to **Actions** → **Build BetterLinage Module** → **Run workflow**.
3. Download `BetterLinage-Module` from the **Artifacts** section once the workflow completes.

---

<div align="center">
<sub>Built for clean, high-performance AOSP / LineageOS setups.</sub>
</div>
