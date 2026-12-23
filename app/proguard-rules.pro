# ProGuard / R8 rules for AirDeck

# Keep Android Bluetooth HID callbacks & core app classes intact
-keep class com.airdeck.remote.AirDeckApp { *; }
-keep class com.airdeck.remote.MainActivity { *; }
-keep class com.airdeck.remote.service.HidConnectionService { *; }
-keep class com.airdeck.remote.ui.AirDeckViewModel { *; }
-keep class * extends android.bluetooth.BluetoothHidDevice$Callback { *; }
