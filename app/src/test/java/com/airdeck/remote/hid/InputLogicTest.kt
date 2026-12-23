package com.airdeck.remote.hid

import com.airdeck.remote.model.ModifierState
import com.airdeck.remote.model.ShortcutPresets
import com.airdeck.remote.model.TargetOs
import com.airdeck.remote.ui.ActiveModifiers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InputLogicTest {

    @Test
    fun textRelayDiff_handlesAppendBackspaceAndAutocorrect() {
        assertEquals(TextRelayDiff.EditPlan(0, ""), TextRelayDiff.compute("hello", "hello"))
        assertEquals(TextRelayDiff.EditPlan(0, " world"), TextRelayDiff.compute("hello", "hello world"))
        assertEquals(TextRelayDiff.EditPlan(2, ""), TextRelayDiff.compute("hello", "hel"))
        assertEquals(TextRelayDiff.EditPlan(3, "llo"), TextRelayDiff.compute("heplo", "hello"))
        assertEquals(TextRelayDiff.EditPlan(5, ""), TextRelayDiff.compute("hello", ""))
    }

    @Test
    fun pointerProcessor_accumulatesSubPixelDeltas() {
        val processor = PointerProcessor()
        var totalX = 0
        repeat(10) {
            val (dx, _) = processor.processMove(rawDx = 0.4f, rawDy = 0f, sensitivity = 1.0f)
            totalX += dx
        }
        assertTrue("Expected accumulated sub-pixel motion > 0, got $totalX", totalX > 0)
    }

    @Test
    fun pointerProcessor_precisionModeReducesSpeed() {
        val normal = PointerProcessor()
        val fine = PointerProcessor()
        var normalTotal = 0
        var fineTotal = 0
        repeat(5) {
            normalTotal += normal.processMove(20f, 0f, sensitivity = 1.5f, precisionMode = false).first
            fineTotal += fine.processMove(20f, 0f, sensitivity = 1.5f, precisionMode = true).first
        }
        assertTrue("Expected fine ($fineTotal) < normal ($normalTotal)", fineTotal < normalTotal)
    }

    @Test
    fun pointerProcessor_scrollAccumulatesAndResets() {
        val processor = PointerProcessor()
        val (firstV, _) = processor.processScroll(rawDx = 0f, rawDy = 10f, scrollSpeed = 1.0f)
        assertEquals(0, firstV)
        val (secondV, _) = processor.processScroll(rawDx = 0f, rawDy = 60f, scrollSpeed = 1.0f)
        assertTrue("Expected scroll step >= 1, got $secondV", secondV >= 1)
    }

    @Test
    fun activeModifiers_clearsLatchedOnlyAndPreservesLocked() {
        val mods = ActiveModifiers(
            ctrl = ModifierState.LATCHED,
            shift = ModifierState.LOCKED,
            alt = ModifierState.OFF,
            gui = ModifierState.LATCHED
        )
        assertEquals(
            HidKeyCodes.MOD_LCTRL or HidKeyCodes.MOD_LSHIFT or HidKeyCodes.MOD_LGUI,
            mods.toBitmask()
        )
        val after = mods.afterKeyPress()
        assertEquals(ModifierState.OFF, after.ctrl)
        assertEquals(ModifierState.LOCKED, after.shift)
        assertEquals(ModifierState.OFF, after.alt)
        assertEquals(ModifierState.OFF, after.gui)
        assertEquals(HidKeyCodes.MOD_LSHIFT, after.toBitmask())
    }

    @Test
    fun shortcutPresets_matchTargetOsModifiers() {
        val winCopy = ShortcutPresets.forOs(TargetOs.WINDOWS).first { it.id == "copy" }
        val macCopy = ShortcutPresets.forOs(TargetOs.MACOS).first { it.id == "copy" }
        assertEquals(HidKeyCodes.MOD_LCTRL, winCopy.modifiers)
        assertEquals(HidKeyCodes.MOD_LGUI, macCopy.modifiers)
    }
}
