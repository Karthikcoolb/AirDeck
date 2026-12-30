package com.airdeck.remote.transport

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConnectionReconcilerTest {

    @Test
    fun returnsNullWhenNoActualDevicesConnected_evenIfCachedAddressExists() {
        val resolved = ConnectionReconciler.resolveConnectedAddress(
            ConnectionReconciler.Snapshot(
                actualConnectedAddresses = emptySet(),
                cachedAddress = "AA:BB:CC:DD:EE:FF"
            )
        )
        assertNull("Stale cached device must be cleared when OS reports 0 connected devices", resolved)
    }

    @Test
    fun prefersCachedAddressWhenStillActuallyConnected() {
        val resolved = ConnectionReconciler.resolveConnectedAddress(
            ConnectionReconciler.Snapshot(
                actualConnectedAddresses = setOf("11:22:33:44:55:66", "AA:BB:CC:DD:EE:FF"),
                cachedAddress = "AA:BB:CC:DD:EE:FF"
            )
        )
        assertEquals("AA:BB:CC:DD:EE:FF", resolved)
    }

    @Test
    fun fallsBackToActualConnectedDeviceWhenCacheIsStale() {
        val resolved = ConnectionReconciler.resolveConnectedAddress(
            ConnectionReconciler.Snapshot(
                actualConnectedAddresses = setOf("11:22:33:44:55:66"),
                cachedAddress = "AA:BB:CC:DD:EE:FF"
            )
        )
        assertEquals("11:22:33:44:55:66", resolved)
    }
}
