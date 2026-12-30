import 'package:material_ui/material_ui.dart';
import 'package:flutter/services.dart';

import '../models/airdeck_models.dart';
import '../services/hid_bridge.dart';
import '../theme/airdeck_theme.dart';

class KeyboardScreen extends StatefulWidget {
  const KeyboardScreen({
    super.key,
    required this.controller,
  });

  final AirDeckController controller;

  @override
  State<KeyboardScreen> createState() => _KeyboardScreenState();
}

class _KeyboardScreenState extends State<KeyboardScreen> {
  final TextEditingController _liveController = TextEditingController();
  final TextEditingController _batchController = TextEditingController();

  bool _liveMode = true;
  bool _showFunctionKeys = false;
  String _syncedText = '';

  void _haptic() {
    if (widget.controller.snapshot.settings.hapticFeedback) {
      HapticFeedback.selectionClick();
    }
  }

  @override
  void dispose() {
    _liveController.dispose();
    _batchController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    final snap = widget.controller.snapshot;
    final mods = widget.controller.modifiers;
    final os = snap.settings.targetOs;
    final presets = ShortcutPresets.forOs(os);

    return SingleChildScrollView(
      padding: const EdgeInsets.fromLTRB(14, 10, 14, 16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          // Typing Card (Live Type OR Paste & Send)
          Container(
            padding: const EdgeInsets.all(14),
            decoration: BoxDecoration(
              color: p.surface,
              borderRadius: BorderRadius.circular(20),
              border: Border.all(color: p.border),
            ),
            child: Column(
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Container(
                      padding: const EdgeInsets.all(3),
                      decoration: BoxDecoration(
                        color: p.background,
                        borderRadius: BorderRadius.circular(10),
                      ),
                      child: Row(
                        children: [
                          _ModePill(
                            label: 'Live Type',
                            selected: _liveMode,
                            onTap: () => setState(() => _liveMode = true),
                          ),
                          const SizedBox(width: 4),
                          _ModePill(
                            label: 'Paste & Send',
                            selected: !_liveMode,
                            onTap: () => setState(() => _liveMode = false),
                          ),
                        ],
                      ),
                    ),
                    Row(
                      children: [
                        _LedIndicator(label: 'CAPS', on: snap.leds.capsLock),
                        const SizedBox(width: 8),
                        _LedIndicator(label: 'NUM', on: snap.leds.numLock),
                      ],
                    ),
                  ],
                ),
                const SizedBox(height: 10),
                if (_liveMode)
                  TextField(
                    controller: _liveController,
                    textInputAction: TextInputAction.send,
                    style: TextStyle(color: p.textPrimary, fontSize: 14),
                    cursorColor: p.primary,
                    decoration: InputDecoration(
                      hintText: 'Type or swipe here — mirrors live to PC…',
                      hintStyle: TextStyle(color: p.textMuted, fontSize: 14),
                      filled: true,
                      fillColor: p.surfaceElevated,
                      suffixIcon: _liveController.text.isNotEmpty
                          ? TextButton(
                              onPressed: () {
                                _syncedText = '';
                                _liveController.clear();
                                setState(() {});
                              },
                              child: Text(
                                'Clear',
                                style: TextStyle(
                                  color: p.primary,
                                  fontSize: 12,
                                  fontWeight: FontWeight.w600,
                                ),
                              ),
                            )
                          : null,
                      enabledBorder: OutlineInputBorder(
                        borderRadius: BorderRadius.circular(14),
                        borderSide: BorderSide(color: p.border),
                      ),
                      focusedBorder: OutlineInputBorder(
                        borderRadius: BorderRadius.circular(14),
                        borderSide: BorderSide(color: p.primary),
                      ),
                    ),
                    onChanged: (next) {
                      final plan = TextRelayDiff.compute(_syncedText, next);
                      for (var i = 0; i < plan.backspaces; i++) {
                        widget.controller.pressKey(HidKeyCodes.keyBackspace);
                      }
                      for (var i = 0; i < plan.insert.length; i++) {
                        final ch = plan.insert[i];
                        if (ch == '\n') {
                          widget.controller.pressKey(HidKeyCodes.keyEnter);
                        } else {
                          widget.controller.sendLiveChar(ch);
                        }
                      }
                      if (next.endsWith('\n')) {
                        _syncedText = '';
                        _liveController.clear();
                      } else {
                        _syncedText = next;
                      }
                      setState(() {});
                    },
                    onSubmitted: (_) {
                      _haptic();
                      widget.controller.pressKey(HidKeyCodes.keyEnter);
                      _syncedText = '';
                      _liveController.clear();
                      setState(() {});
                    },
                  )
                else ...[
                  TextField(
                    controller: _batchController,
                    minLines: 2,
                    maxLines: 4,
                    style: TextStyle(color: p.textPrimary, fontSize: 14),
                    cursorColor: p.primary,
                    decoration: InputDecoration(
                      hintText: 'Paste text, commands, or passwords to type out…',
                      hintStyle: TextStyle(color: p.textMuted, fontSize: 14),
                      filled: true,
                      fillColor: p.surfaceElevated,
                      enabledBorder: OutlineInputBorder(
                        borderRadius: BorderRadius.circular(14),
                        borderSide: BorderSide(color: p.border),
                      ),
                      focusedBorder: OutlineInputBorder(
                        borderRadius: BorderRadius.circular(14),
                        borderSide: BorderSide(color: p.primary),
                      ),
                    ),
                    onChanged: (_) => setState(() {}),
                  ),
                  const SizedBox(height: 8),
                  Row(
                    children: [
                      Expanded(
                        child: Text(
                          'Tip: ASCII characters only over HID',
                          style: TextStyle(color: p.textMuted, fontSize: 11),
                        ),
                      ),
                      FilledButton.icon(
                        onPressed: _batchController.text.isEmpty
                            ? null
                            : () {
                                _haptic();
                                widget.controller.sendTextBatch(_batchController.text);
                                _batchController.clear();
                                setState(() {});
                              },
                        style: FilledButton.styleFrom(
                          backgroundColor: p.primary,
                          foregroundColor: p.onPrimary,
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(12),
                          ),
                        ),
                        icon: Icon(Icons.send_rounded, size: 16),
                        label: Text('Send', style: TextStyle(fontWeight: FontWeight.w600)),
                      ),
                    ],
                  ),
                ],
              ],
            ),
          ),
          const SizedBox(height: 12),

          // Modifiers
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                'MODIFIERS',
                style: TextStyle(
                  color: p.textMuted,
                  fontSize: 11,
                  fontWeight: FontWeight.w600,
                  letterSpacing: 0.8,
                ),
              ),
              if (mods.toBitmask() != 0)
                GestureDetector(
                  onTap: widget.controller.clearModifiers,
                  child: Text(
                    'Clear all',
                    style: TextStyle(
                      color: p.primary,
                      fontSize: 12,
                      fontWeight: FontWeight.w500,
                    ),
                  ),
                ),
            ],
          ),
          const SizedBox(height: 6),
          Row(
            children: [
              Expanded(
                child: _ModifierKey(
                  label: os.ctrlLabel,
                  state: mods.ctrl,
                  onTap: () {
                    _haptic();
                    widget.controller.cycleModifier('ctrl');
                  },
                ),
              ),
              const SizedBox(width: 8),
              Expanded(
                child: _ModifierKey(
                  label: os.altLabel,
                  state: mods.alt,
                  onTap: () {
                    _haptic();
                    widget.controller.cycleModifier('alt');
                  },
                ),
              ),
              const SizedBox(width: 8),
              Expanded(
                child: _ModifierKey(
                  label: os.superLabel,
                  state: mods.gui,
                  onTap: () {
                    _haptic();
                    widget.controller.cycleModifier('gui');
                  },
                ),
              ),
              const SizedBox(width: 8),
              Expanded(
                child: _ModifierKey(
                  label: 'Shift',
                  state: mods.shift,
                  onTap: () {
                    _haptic();
                    widget.controller.cycleModifier('shift');
                  },
                ),
              ),
            ],
          ),
          const SizedBox(height: 10),

          // Special keys row
          Row(
            children: [
              Expanded(
                flex: 10,
                child: _KeyCap(
                  label: 'Esc',
                  onTap: () {
                    _haptic();
                    widget.controller.pressKey(HidKeyCodes.keyEsc);
                  },
                ),
              ),
              const SizedBox(width: 8),
              Expanded(
                flex: 10,
                child: _KeyCap(
                  label: 'Tab',
                  onTap: () {
                    _haptic();
                    widget.controller.pressKey(HidKeyCodes.keyTab);
                  },
                ),
              ),
              const SizedBox(width: 8),
              Expanded(
                flex: 10,
                child: _KeyCap(
                  label: 'Del',
                  onTap: () {
                    _haptic();
                    widget.controller.pressKey(HidKeyCodes.keyDelete);
                  },
                ),
              ),
              const SizedBox(width: 8),
              Expanded(
                flex: 10,
                child: _IconKeyCap(
                  icon: Icons.backspace_rounded,
                  label: 'Backspace',
                  onTap: () {
                    _haptic();
                    widget.controller.pressKey(HidKeyCodes.keyBackspace);
                  },
                ),
              ),
              const SizedBox(width: 8),
              Expanded(
                flex: 14,
                child: _IconKeyCap(
                  icon: Icons.keyboard_return_rounded,
                  label: 'Enter',
                  accent: true,
                  onTap: () {
                    _haptic();
                    widget.controller.pressKey(HidKeyCodes.keyEnter);
                  },
                ),
              ),
            ],
          ),
          const SizedBox(height: 8),

          // Navigation + Arrow D-Pad
          Row(
            children: [
              Expanded(
                child: Column(
                  children: [
                    Row(
                      children: [
                        Expanded(
                          child: _KeyCap(
                            label: 'Home',
                            onTap: () {
                              _haptic();
                              widget.controller.pressKey(HidKeyCodes.keyHome);
                            },
                          ),
                        ),
                        const SizedBox(width: 8),
                        Expanded(
                          child: _KeyCap(
                            label: 'PgUp',
                            onTap: () {
                              _haptic();
                              widget.controller.pressKey(HidKeyCodes.keyPageUp);
                            },
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 8),
                    Row(
                      children: [
                        Expanded(
                          child: _KeyCap(
                            label: 'End',
                            onTap: () {
                              _haptic();
                              widget.controller.pressKey(HidKeyCodes.keyEnd);
                            },
                          ),
                        ),
                        const SizedBox(width: 8),
                        Expanded(
                          child: _KeyCap(
                            label: 'PgDn',
                            onTap: () {
                              _haptic();
                              widget.controller.pressKey(HidKeyCodes.keyPageDown);
                            },
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 8),
                    Row(
                      children: [
                        Expanded(
                          child: _KeyCap(
                            label: 'Space',
                            onTap: () {
                              _haptic();
                              widget.controller.pressKey(HidKeyCodes.keySpace);
                            },
                          ),
                        ),
                        const SizedBox(width: 8),
                        Expanded(
                          child: _KeyCap(
                            label: _showFunctionKeys ? 'Hide F' : 'F1–F12',
                            onTap: () {
                              _haptic();
                              setState(() => _showFunctionKeys = !_showFunctionKeys);
                            },
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
              const SizedBox(width: 10),
              SizedBox(
                width: 156,
                child: Column(
                  children: [
                    SizedBox(
                      width: 50,
                      child: _IconKeyCap(
                        icon: Icons.keyboard_arrow_up_rounded,
                        label: 'Up',
                        onTap: () {
                          _haptic();
                          widget.controller.pressKey(HidKeyCodes.keyUp);
                        },
                      ),
                    ),
                    const SizedBox(height: 6),
                    Row(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        SizedBox(
                          width: 48,
                          child: _IconKeyCap(
                            icon: Icons.keyboard_arrow_left_rounded,
                            label: 'Left',
                            onTap: () {
                              _haptic();
                              widget.controller.pressKey(HidKeyCodes.keyLeft);
                            },
                          ),
                        ),
                        const SizedBox(width: 6),
                        SizedBox(
                          width: 48,
                          child: _IconKeyCap(
                            icon: Icons.keyboard_arrow_down_rounded,
                            label: 'Down',
                            onTap: () {
                              _haptic();
                              widget.controller.pressKey(HidKeyCodes.keyDown);
                            },
                          ),
                        ),
                        const SizedBox(width: 6),
                        SizedBox(
                          width: 48,
                          child: _IconKeyCap(
                            icon: Icons.keyboard_arrow_right_rounded,
                            label: 'Right',
                            onTap: () {
                              _haptic();
                              widget.controller.pressKey(HidKeyCodes.keyRight);
                            },
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
            ],
          ),

          if (_showFunctionKeys) ...[
            const SizedBox(height: 8),
            Row(
              children: [
                for (var i = 0; i < 6; i++) ...[
                  if (i > 0) const SizedBox(width: 6),
                  Expanded(
                    child: _KeyCap(
                      label: 'F${i + 1}',
                      height: 38,
                      onTap: () {
                        _haptic();
                        widget.controller.pressKey(HidKeyCodes.keyF1 + i);
                      },
                    ),
                  ),
                ],
              ],
            ),
            const SizedBox(height: 6),
            Row(
              children: [
                for (var i = 6; i < 12; i++) ...[
                  if (i > 6) const SizedBox(width: 6),
                  Expanded(
                    child: _KeyCap(
                      label: 'F${i + 1}',
                      height: 38,
                      onTap: () {
                        _haptic();
                        widget.controller.pressKey(HidKeyCodes.keyF1 + i);
                      },
                    ),
                  ),
                ],
              ],
            ),
          ],

          const SizedBox(height: 14),
          Text(
            '${os.displayName.toUpperCase()} SHORTCUTS',
            style: TextStyle(
              color: p.textMuted,
              fontSize: 11,
              fontWeight: FontWeight.w600,
              letterSpacing: 0.8,
            ),
          ),
          const SizedBox(height: 8),
          for (var i = 0; i < presets.length; i += 3) ...[
            if (i > 0) const SizedBox(height: 8),
            Row(
              children: [
                for (var j = 0; j < 3; j++) ...[
                  if (j > 0) const SizedBox(width: 8),
                  if (i + j < presets.length)
                    Expanded(
                      child: _ShortcutTile(
                        preset: presets[i + j],
                        onTap: () {
                          _haptic();
                          widget.controller.pressShortcut(presets[i + j]);
                        },
                      ),
                    )
                  else
                    const Expanded(child: SizedBox.shrink()),
                ],
              ],
            ),
          ],
        ],
      ),
    );
  }
}

class _ModePill extends StatelessWidget {
  const _ModePill({
    required this.label,
    required this.selected,
    required this.onTap,
  });

  final String label;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    return GestureDetector(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
        decoration: BoxDecoration(
          color: selected ? p.primaryContainer : Colors.transparent,
          borderRadius: BorderRadius.circular(8),
        ),
        child: Text(
          label,
          style: TextStyle(
            color: selected ? p.primary : p.textSecondary,
            fontSize: 12,
            fontWeight: FontWeight.w600,
          ),
        ),
      ),
    );
  }
}

class _LedIndicator extends StatelessWidget {
  const _LedIndicator({required this.label, required this.on});

  final String label;
  final bool on;

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    return Row(
      children: [
        Container(
          width: 6,
          height: 6,
          decoration: BoxDecoration(
            color: on ? p.success : p.border,
            shape: BoxShape.circle,
          ),
        ),
        const SizedBox(width: 4),
        Text(
          label,
          style: TextStyle(
            color: on ? p.success : p.textMuted,
            fontSize: 10,
            fontWeight: FontWeight.w600,
          ),
        ),
      ],
    );
  }
}

class _ModifierKey extends StatelessWidget {
  const _ModifierKey({
    required this.label,
    required this.state,
    required this.onTap,
  });

  final String label;
  final ModifierState state;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    final active = state != ModifierState.off;
    final locked = state == ModifierState.locked;
    return GestureDetector(
      onTap: onTap,
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 120),
        height: 44,
        decoration: BoxDecoration(
          color: locked
              ? p.primary
              : active
                  ? p.primaryContainer
                  : p.surfaceElevated,
          borderRadius: BorderRadius.circular(12),
          border: Border.all(
            color: active ? p.primary : p.border,
          ),
        ),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Text(
              label,
              style: TextStyle(
                color: locked
                    ? p.onPrimary
                    : active
                        ? p.primary
                        : p.textPrimary,
                fontSize: 12,
                fontWeight: FontWeight.w600,
              ),
            ),
            if (locked)
              Text(
                'LOCKED',
                style: TextStyle(
                  color: p.onPrimary.withValues(alpha: 0.8),
                  fontSize: 8,
                  fontWeight: FontWeight.w700,
                ),
              ),
          ],
        ),
      ),
    );
  }
}

class _KeyCap extends StatelessWidget {
  const _KeyCap({
    required this.label,
    required this.onTap,
    this.height = 44,
  });

  final String label;
  final VoidCallback onTap;
  final double height;

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    return GestureDetector(
      onTap: onTap,
      child: Container(
        height: height,
        decoration: BoxDecoration(
          color: p.surfaceElevated,
          borderRadius: BorderRadius.circular(12),
          border: Border.all(color: p.border),
        ),
        alignment: Alignment.center,
        child: Text(
          label,
          maxLines: 1,
          softWrap: false,
          overflow: TextOverflow.ellipsis,
          style: TextStyle(
            color: p.textPrimary,
            fontSize: 13,
            fontWeight: FontWeight.w500,
          ),
        ),
      ),
    );
  }
}

class _IconKeyCap extends StatelessWidget {
  const _IconKeyCap({
    required this.icon,
    required this.label,
    required this.onTap,
    this.accent = false,
  });

  final IconData icon;
  final String label;
  final VoidCallback onTap;
  final bool accent;

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    return GestureDetector(
      onTap: onTap,
      child: Container(
        height: 44,
        decoration: BoxDecoration(
          color: accent ? p.primaryContainer : p.surfaceElevated,
          borderRadius: BorderRadius.circular(12),
          border: Border.all(
            color: accent
                ? p.primary.withValues(alpha: 0.7)
                : p.border,
          ),
        ),
        alignment: Alignment.center,
        child: Icon(
          icon,
          size: 20,
          semanticLabel: label,
          color: accent ? p.primary : p.textPrimary,
        ),
      ),
    );
  }
}

class _ShortcutTile extends StatelessWidget {
  const _ShortcutTile({
    required this.preset,
    required this.onTap,
  });

  final ShortcutPreset preset;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    return GestureDetector(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 10, horizontal: 8),
        decoration: BoxDecoration(
          color: p.surface,
          borderRadius: BorderRadius.circular(14),
          border: Border.all(color: p.border),
        ),
        child: Column(
          children: [
            Text(
              preset.label,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: TextStyle(
                color: p.textPrimary,
                fontSize: 13,
                fontWeight: FontWeight.w600,
              ),
            ),
            const SizedBox(height: 2),
            Text(
              preset.subtitle,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: TextStyle(
                color: p.textMuted,
                fontSize: 10,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
