<div align="center">

# SyncLockscreenData

**A lightweight Xposed module that automatically synchronizes the lockscreen date's font, weight, and color with the main lockscreen clock.**

`Android 12 – 17` • `LSPosed / Vector API` • `LineageOS 19 / 24` • `Status: Passing`

</div>

---

## ✨ Features

* **Unified Clock & Date Typography:**
  * Automatically reads the active typeface, font weight, and styling of the primary lockscreen clock (`clock_view` / `KeyguardClockSwitch`) and applies it to the date view (`date_view`).
  * Eliminates the mismatched default AOSP/LineageOS date font when using custom clock styles.
* **Dynamic Color Synchronization:**
  * Hooks clock color updates so the lockscreen date dynamically mirrors the exact tint of the clock across light/dark wallpapers, AOD (Always-On Display), and Monet/Material You theme changes.
* **Layout-Safe & Zero Overhead:**
  * Lightweight property syncing without replacing system `TextView` instances or breaking `ConstraintLayout` notification anchors.
  * Pairs seamlessly with centered lockscreen tweaks (such as **iOS 8 Status Bar** and **Hide Lockscreen Lock**).
* **Cross-Version Compatibility:**
  * Supports modern Android 14–16 `KeyguardRootView` / `DefaultClockController` layouts as well as legacy Android 12–13 `KeyguardStatusView` implementations.

---

## 📸 Preview

| Stock | Bold | Standard | Custom Color |
| :---: | :---: | :---: | :---: |
| <img src="screenshot/stock.jpg" width="200"/> | <img src="screenshot/bold.jpg" width="200"/> | <img src="screenshot/standart.jpg" width="200"/> | <img src="screenshot/custom_color.jpg" width="200"/> |

---

## 📲 Installation

1. Ensure **Magisk** (with Zygisk enabled) and **LSPosed** (or **Vector**) are installed on your device.
2. Download the latest APK from the **Releases** page (or **Actions** build artifacts).
3. Install the APK on your device.
4. Open **LSPosed / Vector** → **Modules** → Enable **SyncLockscreenData**.
5. Make sure **`System UI` (`com.android.systemui`)** is selected in the module scope.
6. Reboot your device (or soft-reboot SystemUI).

---

## 🛠️ Building from Source

This repository uses **GitHub Actions** to compile the APK automatically on every push without requiring local Android Studio setup.

1. Fork this repository.
2. Go to **Actions** → **Build SyncLockscreenData Module** → **Run workflow**.
3. Download `SyncLockscreenData-Module` from the **Artifacts** section once the workflow completes.

---

<div align="center">
<sub>Built for clean AOSP / LineageOS lockscreen setups.</sub>
</div>
