package com.airdeck.remote

import android.app.Application
import com.airdeck.remote.data.SettingsRepository
import com.airdeck.remote.transport.BluetoothHidTransport
import com.airdeck.remote.transport.TransportManager
import com.airdeck.remote.transport.WifiHotspotTransport

class AirDeckApp : Application() {
    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var transportManager: TransportManager
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        val bluetoothTransport = BluetoothHidTransport(
            context = this,
            onLastConnectedAddress = { address ->
                settingsRepository.update { it.copy(lastConnectedAddress = address) }
            }
        )
        val wifiTransport = WifiHotspotTransport()
        transportManager = TransportManager(
            bluetoothTransport = bluetoothTransport,
            wifiTransport = wifiTransport
        )
    }
}
