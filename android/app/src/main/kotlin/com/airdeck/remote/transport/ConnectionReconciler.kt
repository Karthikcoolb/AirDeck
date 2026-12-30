package com.airdeck.remote.transport

/**
 * Pure Kotlin helper that reconciles the locally cached connected host address against the
 * actual Bluetooth HID profile connection state reported by the OS.
 *
 * Prevents showing a previously paired/connected laptop as "Connected" when it is asleep,
 * out of range, or disconnected.
 */
object ConnectionReconciler {

    data class Snapshot(
        val actualConnectedAddresses: Set<String>,
        val cachedAddress: String?
    )

    fun resolveConnectedAddress(snapshot: Snapshot): String? {
        val actual = snapshot.actualConnectedAddresses
        if (actual.isEmpty()) return null
        val cached = snapshot.cachedAddress
        if (cached != null && cached in actual) return cached
        return actual.first()
    }
}
