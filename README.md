# AirDeck

Native Android (**Kotlin + Jetpack Compose**) app that turns your phone into a wireless **Bluetooth HID Keyboard, Trackpad, and Media Remote** for **Windows** and **macOS** — with **zero PC software or scripts required**.

## Download

- **APK:** [releases/AirDeck-v1.0.0.apk](releases/AirDeck-v1.0.0.apk) (2.0 MB, Android 9+ / API 28+, signed with debug keystore for sideload testing)
- **SHA-256:** `fa1b56db4eb7271553e9d6318f28dd95a59316f477eddba37498a8fdd7ff0d77`

## Features

- **Zero PC Setup (Bluetooth HID):** Registers as a standards-compliant composite HID device (Keyboard + 3-Button Mouse with horizontal AC Pan + Consumer Control media keys) accepted natively by Windows and macOS.
- **Precision Trackpad:** Multi-touch cursor movement with velocity-aware smoothing & acceleration, **Fine** precision toggle, tap-to-click, double-tap drag, drag lock, two-finger vertical & horizontal scrolling, two-finger right-click, dedicated right-edge scroll strip, and physical **LMB / MMB / RMB** buttons.
- **Smart Keyboard:**
  - **Live Type** powered by common-prefix IME diffing (`TextRelayDiff`) so Android autocorrect and swipe typing stay in sync with your PC.
  - **Paste & Send** batch typing mode for commands, snippets, or passwords.
  - Latching / locking modifiers (`Ctrl`, `Alt/Opt`, `Win/Cmd`, `Shift`), navigation cluster, arrow D-pad, expandable `F1–F12` row, and OS-aware shortcut presets (`Windows` / `macOS`).
  - Live **Caps Lock / Num Lock** LED indicators from host HID output reports.
- **Media & Presentation Remote:** Play/Pause, Next/Previous, Stop, Volume Down/Mute/Up, plus slideshow controls (`Prev`, `Next`, `F5`, `B`, `Esc`).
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
