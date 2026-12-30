# ProGuard / R8 rules for AirDeck (Flutter + Native Bluetooth HID)

-keep class com.airdeck.remote.AirDeckApp { *; }
-keep class com.airdeck.remote.MainActivity { *; }
-keep class com.airdeck.remote.service.HidConnectionService { *; }
-keep class * extends android.bluetooth.BluetoothHidDevice$Callback { *; }
