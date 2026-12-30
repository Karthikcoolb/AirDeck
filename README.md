<p align="center">
  <img src="https://raw.githubusercontent.com/Karthikcoolb/AirDeck/main/docs/icon.png" width="112" alt="AirDeck Icon" />
</p>

# AirDeck

Wireless **Bluetooth HID Keyboard, Trackpad, Gyroscope Air Mouse & Android TV Remote** for **Windows**, **macOS**, and **Android TV** — built with **Flutter** and native Android **BluetoothHidDevice**, requiring no software on the target PC or TV.

## App Icon & Download

- **Icon URL (512×512 PNG):** `https://raw.githubusercontent.com/Karthikcoolb/AirDeck/main/docs/icon.png`
- **Icon URL (Vector SVG):** `https://raw.githubusercontent.com/Karthikcoolb/AirDeck/main/docs/icon.svg`
- **Direct APK Download (v2.1.0 — Flutter):** [Download AirDeck-v2.1.0.apk](https://github.com/Karthikcoolb/AirDeck/raw/main/releases/AirDeck-v2.1.0.apk) *(Android 9+ / API 28+, signed with debug keystore for sideloading)*
- **Previous Releases:** [v2.0.0](https://github.com/Karthikcoolb/AirDeck/raw/main/releases/AirDeck-v2.0.0.apk) • [v1.1.0](https://github.com/Karthikcoolb/AirDeck/raw/main/releases/AirDeck-v1.1.0.apk) • [v1.0.0](https://github.com/Karthikcoolb/AirDeck/raw/main/releases/AirDeck-v1.0.0.apk)

## Screenshots

| Trackpad | Air Mouse & TV | Keyboard |
| :---: | :---: | :---: |
| <img src="docs/screenshots/trackpad.png" width="230" alt="AirDeck Trackpad" /> | <img src="docs/screenshots/air_mouse.png" width="230" alt="AirDeck Air Mouse and TV Remote" /> | <img src="docs/screenshots/keyboard.png" width="230" alt="AirDeck Keyboard and Shortcuts" /> |

## Features

- **No PC / TV Software Required:** Registers as a standard composite Bluetooth HID device (Keyboard + 3-Button Mouse with horizontal AC Pan + Consumer Control media & TV keys). Compatible across Bluetooth 2.1 through 5.4 hosts on **Windows**, **macOS**, and **Android TV**.
- **Trackpad:** Multi-touch cursor control with adaptive smoothing, **Fine** precision toggle, tap-to-click, double-tap drag, drag lock, 2-finger scroll & right-click, dedicated edge scroll strip, and tactile **LEFT / MID / RIGHT** buttons.
- **Air Mouse & TV Remote:** Gyroscope air pointer projected onto the room's vertical gravity axis (works flat, tilted, or upright), **Hold-to-Point** or **Toggle** modes, **Zero** drift calibration, D-Pad + **OK**, **Back**, **Home**, **Search**, and **Volume / Play**.
- **Keyboard:** **Live Type** with common-prefix IME diffing (`TextRelayDiff`) for autocorrect/swipe typing, **Paste & Send**, latching/locking modifiers (`Ctrl`, `Alt/Opt`, `Win/Cmd`, `Shift`), `F1–F12`, live **CAPS / NUM** host LEDs, and OS-aware shortcuts.
- **Media & Presentation:** Playback controls, volume, and slideshow keys (`Prev`, `Next`, `F5`, `B`, `Esc`).
- **Theme Customization:** **Midnight**, **AMOLED**, and **Light** modes with 5 accent colors (**Cyan**, **Emerald**, **Violet**, **Amber**, **Rose**).
- **Reliable Connection Handling:** Active HID connection reconciliation prevents stale disconnected devices from appearing connected, monitors ACL disconnects, queues pending connects, and cancels active discovery before pairing.

## Build & Test

```bash
# Flutter static analysis & widget/unit tests
flutter analyze && flutter test

# Android Kotlin unit tests (HID descriptor, gyro math, connection reconciler)
cd android && ./gradlew testDebugUnitTest && cd ..

# Build release APK
flutter build apk --release
```

## License

Released under the [MIT License](LICENSE) © 2026 [KarthikCool (@Karthikcoolb)](https://github.com/Karthikcoolb).
