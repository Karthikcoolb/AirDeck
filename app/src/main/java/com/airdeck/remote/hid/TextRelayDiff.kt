package com.airdeck.remote.hid

/**
 * Computes the minimal HID edit (backspaces + inserted text) to transition the PC's focused
 * input field from [previous] to [next]. Handles Android IME autocorrect, swipe typing, and
 * word replacement without duplicating characters or drifting out of sync.
 */
object TextRelayDiff {
    data class EditPlan(
        val backspaces: Int,
        val insert: String
    )

    fun compute(previous: String, next: String): EditPlan {
        if (previous == next) return EditPlan(0, "")
        var common = 0
        val limit = minOf(previous.length, next.length)
        while (common < limit && previous[common] == next[common]) {
            common++
        }
        return EditPlan(
            backspaces = previous.length - common,
            insert = next.substring(common)
        )
    }
}
