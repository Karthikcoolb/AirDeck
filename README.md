<p align="center">
  <img src="https://raw.githubusercontent.com/Karthikcoolb/AirDeck/main/docs/icon.png" width="112" alt="AirDeck Icon" />
</p>

# AirDeck

Native Android (**Kotlin + Jetpack Compose**) app that turns your phone into a wireless **Bluetooth HID Keyboard, Trackpad, and Media Remote** for **Windows** and **macOS** — with **zero PC software or scripts required**.

## App Icon & Download

- **Icon URL (512×512 PNG):** `https://raw.githubusercontent.com/Karthikcoolb/AirDeck/main/docs/icon.png`
- **Icon URL (Vector SVG):** `https://raw.githubusercontent.com/Karthikcoolb/AirDeck/main/docs/icon.svg`
- **Direct APK Download (v1.1.0):** [Download AirDeck-v1.1.0.apk](https://github.com/Karthikcoolb/AirDeck/raw/main/releases/AirDeck-v1.1.0.apk) *(2.0 MB, Android 9+ / API 28+, signed with debug keystore for sideload testing)*
- **Previous release:** [AirDeck-v1.0.0.apk](https://github.com/Karthikcoolb/AirDeck/raw/main/releases/AirDeck-v1.0.0.apk)

## Screenshots

| Trackpad | Air Mouse & TV | Keyboard |
| :---: | :---: | :---: |
| <img src="docs/screenshots/trackpad.png" width="230" alt="AirDeck Trackpad" /> | <img src="docs/screenshots/air_mouse.png" width="230" alt="AirDeck Air Mouse and TV Remote" /> | <img src="docs/screenshots/keyboard.png" width="230" alt="AirDeck Keyboard and Shortcuts" /> |

## Features

- **Zero PC / TV Setup (Bluetooth HID):** Registers as a standards-compliant composite HID device (Keyboard + 3-Button Mouse with horizontal AC Pan + Consumer Control media & TV keys) accepted natively by **Windows**, **macOS**, and **Android TV**.
- **Air Mouse & Android TV Remote (Gyroscope):** LG Magic Remote–style air pointer projecting `TYPE_GYROSCOPE` rotation onto the room's vertical gravity axis (works flat, tilted, or upright), with **Hold-to-Point** or **Toggle** modes, **Zero** drift calibration, invert-Y, scroll buttons, **D-Pad + OK**, **Back** (`AC_BACK`), **Home** (`AC_HOME`), **Search** (`AC_SEARCH`), and **Volume / Play**.
- **Precision Trackpad:** Multi-touch cursor movement with velocity-aware smoothing & acceleration, **Fine** precision toggle, tap-to-click, double-tap drag, drag lock, two-finger vertical & horizontal scrolling, two-finger right-click, dedicated right-edge scroll strip, and physical **LMB / MMB / RMB** buttons.
- **Smart Keyboard:**
  - **Live Type** powered by common-prefix IME diffing (`TextRelayDiff`) so Android autocorrect and swipe typing stay in sync with your PC.
  - **Paste & Send** batch typing mode for commands, snippets, or passwords.
  - Latching / locking modifiers (`Ctrl`, `Alt/Opt`, `Win/Cmd`, `Shift`), navigation cluster, arrow D-pad, expandable `F1–F12` row, and OS-aware shortcut presets (`Windows` / `macOS` / `Android TV`).
  - Live **Caps Lock / Num Lock** LED indicators from host HID output reports.
- **Media & Presentation Remote:** Play/Pause, Next/Previous, Stop, Volume Down/Mute/Up, plus slideshow controls (`Prev`, `Next`, `F5`, `B`, `Esc`).
- **About Page:** Creator credit (**KarthikCool** / `@Karthikcoolb`), app version, and direct GitHub links under **Settings → About AirDeck**.
- **Pluggable Transport Architecture:** Built around [`InputTransport`](app/src/main/java/com/airdeck/remote/transport/InputTransport.kt) and `TransportManager`. [`WifiHotspotTransport`](app/src/main/java/com/airdeck/remote/transport/WifiHotspotTransport.kt) is wired in as a clean stub ready for a future WebSocket/UDP companion receiver without modifying any UI screen.

## First-Time Pairing (Zero Software)

### Windows
1. Open **AirDeck → Connect** and tap **Make Discoverable**.
2. On Windows, open **Settings → Bluetooth & devices → Add device → Bluetooth**.
3. Select your phone and confirm the pairing PIN.
4. Return to **AirDeck** — it connects automatically.

### macOS
1. Open **AirDeck → Connect** and tap **Make Discoverable**.
2. On macOS, open **System Settings → Bluetooth**.
3. Click **Connect** next to your phone and confirm the pairing code.
4. Return to **Trackpad** (toggle the top-bar pill to **Mac** for ⌘/⌥ labels and natural scrolling).

## Build & Test

Requires JDK 17+ and Android SDK 35.

```bash
gradle testDebugUnitTest assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.
