import 'dart:math' as math;

import 'package:material_ui/material_ui.dart';
import 'package:flutter/services.dart';

import '../models/airdeck_models.dart';
import '../services/hid_bridge.dart';
import '../theme/airdeck_theme.dart';

class TrackpadScreen extends StatefulWidget {
  const TrackpadScreen({
    super.key,
    required this.controller,
  });

  final AirDeckController controller;

  @override
  State<TrackpadScreen> createState() => _TrackpadScreenState();
}

class _TrackpadScreenState extends State<TrackpadScreen> {
  final PointerProcessor _processor = PointerProcessor();
  final Map<int, Offset> _pointers = {};

  final TextEditingController _comboController = TextEditingController();

  bool _precisionMode = false;
  bool _comboMode = false;
  bool _scrollStripActive = false;
  String _comboSyncedText = '';
  int _maxPointers = 0;
  double _totalTravel = 0;
  DateTime? _downTime;
  Offset _startPos = Offset.zero;
  DateTime? _lastTapTime;
  Offset _lastTapPos = Offset.zero;
  bool _doubleTapDragActive = false;
  Offset? _lastCentroid;
  double _scrollStripAccum = 0;

  @override
  void dispose() {
    _comboController.dispose();
    super.dispose();
  }

  void _haptic({bool strong = false}) {
    if (!widget.controller.snapshot.settings.hapticFeedback) return;
    if (strong) {
      HapticFeedback.mediumImpact();
    } else {
      HapticFeedback.selectionClick();
    }
  }

  Offset? _centroid() {
    if (_pointers.length < 2) return null;
    final vals = _pointers.values.take(2).toList();
    return Offset((vals[0].dx + vals[1].dx) / 2, (vals[0].dy + vals[1].dy) / 2);
  }

  void _onPointerDown(PointerDownEvent event) {
    final now = DateTime.now();
    final settings = widget.controller.snapshot.settings;

    if (_pointers.isEmpty) {
      _processor.reset();
      _maxPointers = 1;
      _totalTravel = 0;
      _downTime = now;
      _startPos = event.localPosition;
      _lastCentroid = null;

      if (settings.tapToClick && _lastTapTime != null) {
        final since = now.difference(_lastTapTime!).inMilliseconds;
        final dist = (event.localPosition - _lastTapPos).distance;
        if (since >= 40 && since <= 260 && dist < 48) {
          _doubleTapDragActive = true;
          widget.controller.setButtonPressed(HidKeyCodes.buttonLeft, true);
          _haptic(strong: true);
        }
      }
    } else {
      _maxPointers = math.max(_maxPointers, _pointers.length + 1);
      if (_maxPointers >= 2 && _doubleTapDragActive) {
        _doubleTapDragActive = false;
        widget.controller.setButtonPressed(HidKeyCodes.buttonLeft, false);
      }
    }

    setState(() {
      _pointers[event.pointer] = event.localPosition;
      if (_pointers.length >= 2) {
        _lastCentroid = _centroid();
      }
    });
  }

  void _onPointerMove(PointerMoveEvent event) {
    if (!_pointers.containsKey(event.pointer)) return;
    final prevPos = _pointers[event.pointer]!;
    setState(() {
      _pointers[event.pointer] = event.localPosition;
    });

    final settings = widget.controller.snapshot.settings;
    if (_pointers.length == 1 && _maxPointers == 1) {
      final delta = event.localPosition - prevPos;
      final dist = delta.distance;
      _totalTravel += dist;
      if (dist > 0.01 && (_totalTravel > 4.0 || _doubleTapDragActive)) {
        final (dx, dy) = _processor.processMove(
          delta.dx,
          delta.dy,
          sensitivity: settings.pointerSensitivity,
          precisionMode: _precisionMode,
        );
        if (dx != 0 || dy != 0) {
          widget.controller.moveCursor(dx, dy);
        }
      }
    } else if (_pointers.length >= 2) {
      final c = _centroid();
      if (c != null && _lastCentroid != null) {
        final delta = c - _lastCentroid!;
        _totalTravel += delta.distance;
        final (sv, sh) = _processor.processScroll(
          delta.dx,
          delta.dy,
          scrollSpeed: settings.scrollSpeed,
        );
        if (sv != 0 || sh != 0) {
          widget.controller.scroll(sv, sh);
        }
      }
      _lastCentroid = c;
    }
  }

  void _onPointerUpOrCancel(int pointerId, {bool cancelled = false}) {
    _pointers.remove(pointerId);
    setState(() {});

    if (_pointers.length == 1) {
      _lastCentroid = null;
    }

    if (_pointers.isEmpty) {
      final now = DateTime.now();
      final elapsed = _downTime != null ? now.difference(_downTime!).inMilliseconds : 999;
      final settings = widget.controller.snapshot.settings;

      if (_doubleTapDragActive) {
        _doubleTapDragActive = false;
        widget.controller.setButtonPressed(HidKeyCodes.buttonLeft, false);
        _lastTapTime = null;
      } else if (!cancelled && _totalTravel < 18 && elapsed < 350) {
        if (_maxPointers == 1 && settings.tapToClick) {
          widget.controller.clickLeft();
          _haptic();
          _lastTapTime = now;
          _lastTapPos = _startPos;
        } else if (_maxPointers == 2 && settings.twoFingerRightClick) {
          widget.controller.clickRight();
          _haptic(strong: true);
          _lastTapTime = null;
        }
      }
      _maxPointers = 0;
    }
  }

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    final snap = widget.controller.snapshot;
    final isConnected = snap.connection.isConnected;
    final isDragLocked = widget.controller.isDragLocked;
    final touchPoints = _pointers.values.take(2).toList();

    return Padding(
      padding: const EdgeInsets.fromLTRB(14, 10, 14, 10),
      child: Column(
        children: [
          // Quick action bar
          Row(
            children: [
              Expanded(
                child: _QuickChip(
                  label: isDragLocked ? 'Dragging' : 'Drag',
                  icon: isDragLocked ? Icons.lock_rounded : Icons.lock_open_rounded,
                  active: isDragLocked,
                  palette: p,
                  onTap: () {
                    _haptic(strong: true);
                    widget.controller.toggleDragLock();
                  },
                ),
              ),
              const SizedBox(width: 8),
              Expanded(
                child: _QuickChip(
                  label: _precisionMode ? 'Fine' : 'Normal',
                  icon: Icons.center_focus_weak_rounded,
                  active: _precisionMode,
                  palette: p,
                  onTap: () {
                    _haptic();
                    setState(() => _precisionMode = !_precisionMode);
                  },
                ),
              ),
              const SizedBox(width: 8),
              Expanded(
                child: _QuickChip(
                  label: 'Combo',
                  icon: Icons.splitscreen_rounded,
                  active: _comboMode,
                  palette: p,
                  onTap: () {
                    _haptic();
                    setState(() => _comboMode = !_comboMode);
                  },
                ),
              ),
              const SizedBox(width: 8),
              GestureDetector(
                onTap: () {
                  _haptic();
                  widget.controller.pressKey(HidKeyCodes.keyEsc);
                },
                child: Container(
                  height: 38,
                  padding: const EdgeInsets.symmetric(horizontal: 14),
                  decoration: BoxDecoration(
                    color: p.surfaceElevated,
                    borderRadius: BorderRadius.circular(12),
                    border: Border.all(color: p.border),
                  ),
                  alignment: Alignment.center,
                  child: Text(
                    'Esc',
                    style: TextStyle(
                      color: p.textPrimary,
                      fontSize: 13,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 10),

          // Main trackpad surface + vertical scroll strip
          Expanded(
            child: Row(
              children: [
                Expanded(
                  child: Listener(
                    behavior: HitTestBehavior.opaque,
                    onPointerDown: _onPointerDown,
                    onPointerMove: _onPointerMove,
                    onPointerUp: (e) => _onPointerUpOrCancel(e.pointer),
                    onPointerCancel: (e) => _onPointerUpOrCancel(e.pointer, cancelled: true),
                    child: AnimatedContainer(
                      duration: const Duration(milliseconds: 140),
                      decoration: BoxDecoration(
                        color: p.surface,
                        borderRadius: BorderRadius.circular(22),
                        border: Border.all(
                          color: touchPoints.isNotEmpty
                              ? p.primary.withValues(alpha: 0.65)
                              : p.border,
                        ),
                      ),
                      child: ClipRRect(
                        borderRadius: BorderRadius.circular(22),
                        child: Stack(
                          fit: StackFit.expand,
                          children: [
                            CustomPaint(
                              painter: _TrackpadPainter(touchPoints: touchPoints, palette: p),
                            ),
                            if (!isConnected)
                              Center(
                                child: GestureDetector(
                                  onTap: () => widget.controller.selectTab(RemoteTab.connect),
                                  child: Container(
                                    padding: const EdgeInsets.symmetric(
                                      horizontal: 22,
                                      vertical: 16,
                                    ),
                                    decoration: BoxDecoration(
                                      color: p.surfaceElevated.withValues(alpha: 0.94),
                                      borderRadius: BorderRadius.circular(18),
                                      border: Border.all(color: p.border),
                                    ),
                                    child: Column(
                                      mainAxisSize: MainAxisSize.min,
                                      children: [
                                        Text(
                                          'No device connected',
                                          style: TextStyle(
                                            color: p.textPrimary,
                                            fontSize: 16,
                                            fontWeight: FontWeight.w600,
                                          ),
                                        ),
                                        const SizedBox(height: 4),
                                        Text(
                                          'Tap to pair or connect via Bluetooth',
                                          style: TextStyle(
                                            color: p.primary,
                                            fontSize: 13,
                                            fontWeight: FontWeight.w500,
                                          ),
                                        ),
                                      ],
                                    ),
                                  ),
                                ),
                              )
                            else
                              Positioned(
                                bottom: 14,
                                left: 12,
                                right: 12,
                                child: Text(
                                  '1-finger move • Tap click • 2-finger scroll & right-click',
                                  textAlign: TextAlign.center,
                                  style: TextStyle(
                                    color: p.textMuted.withValues(alpha: 0.78),
                                    fontSize: 11,
                                  ),
                                ),
                              ),
                          ],
                        ),
                      ),
                    ),
                  ),
                ),
                const SizedBox(width: 8),

                // Dedicated right-edge scroll strip
                GestureDetector(
                  onVerticalDragStart: (_) {
                    _scrollStripAccum = 0;
                    setState(() => _scrollStripActive = true);
                  },
                  onVerticalDragUpdate: (details) {
                    _scrollStripAccum += details.delta.dy * snap.settings.scrollSpeed * 0.085;
                    final steps = _scrollStripAccum.round();
                    if (steps != 0) {
                      _scrollStripAccum -= steps;
                      widget.controller.scroll(steps);
                    }
                  },
                  onVerticalDragEnd: (_) => setState(() => _scrollStripActive = false),
                  onVerticalDragCancel: () => setState(() => _scrollStripActive = false),
                  child: AnimatedContainer(
                    duration: const Duration(milliseconds: 120),
                    width: 34,
                    decoration: BoxDecoration(
                      color: _scrollStripActive ? p.primaryContainer : p.surface,
                      borderRadius: BorderRadius.circular(16),
                      border: Border.all(
                        color: _scrollStripActive
                            ? p.primary.withValues(alpha: 0.7)
                            : p.border,
                      ),
                    ),
                    child: Center(
                      child: Icon(
                        Icons.swap_vert_rounded,
                        size: 18,
                        color: _scrollStripActive ? p.primary : p.textMuted,
                      ),
                    ),
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 10),

          // Physical tactile mouse button bar
          SizedBox(
            height: 68,
            child: Row(
              children: [
                Expanded(
                  flex: 27,
                  child: _MouseButton(
                    label: 'LEFT',
                    active: isDragLocked,
                    palette: p,
                    onPressChanged: (pressed) {
                      _haptic(strong: pressed);
                      widget.controller.setButtonPressed(HidKeyCodes.buttonLeft, pressed);
                    },
                  ),
                ),
                const SizedBox(width: 8),
                Expanded(
                  flex: 13,
                  child: _MouseButton(
                    label: 'MID',
                    active: false,
                    palette: p,
                    onPressChanged: (pressed) {
                      _haptic();
                      if (pressed) widget.controller.clickMiddle();
                    },
                  ),
                ),
                const SizedBox(width: 8),
                Expanded(
                  flex: 27,
                  child: _MouseButton(
                    label: 'RIGHT',
                    active: false,
                    palette: p,
                    onPressChanged: (pressed) {
                      _haptic(strong: pressed);
                      widget.controller.setButtonPressed(HidKeyCodes.buttonRight, pressed);
                    },
                  ),
                ),
              ],
            ),
          ),
          if (_comboMode) ...[
            const SizedBox(height: 10),
            _SplitComboPanel(
              controller: widget.controller,
              textController: _comboController,
              palette: p,
              onHaptic: () => _haptic(),
              onLiveTextChanged: (next) {
                final plan = TextRelayDiff.compute(_comboSyncedText, next);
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
                  _comboSyncedText = '';
                  _comboController.clear();
                } else {
                  _comboSyncedText = next;
                }
              },
              onSubmitted: () {
                _haptic();
                widget.controller.pressKey(HidKeyCodes.keyEnter);
                _comboSyncedText = '';
                _comboController.clear();
              },
            ),
          ],
        ],
      ),
    );
  }
}

class _SplitComboPanel extends StatelessWidget {
  const _SplitComboPanel({
    required this.controller,
    required this.textController,
    required this.palette,
    required this.onHaptic,
    required this.onLiveTextChanged,
    required this.onSubmitted,
  });

  final AirDeckController controller;
  final TextEditingController textController;
  final AirDeckPalette palette;
  final VoidCallback onHaptic;
  final ValueChanged<String> onLiveTextChanged;
  final VoidCallback onSubmitted;

  @override
  Widget build(BuildContext context) {
    final p = palette;
    final presets = ShortcutPresets.forOs(controller.snapshot.settings.targetOs).take(4).toList();
    return Container(
      padding: const EdgeInsets.all(10),
      decoration: BoxDecoration(
        color: p.surface,
        borderRadius: BorderRadius.circular(18),
        border: Border.all(color: p.border),
      ),
      child: Column(
        children: [
          TextField(
            controller: textController,
            textInputAction: TextInputAction.send,
            style: TextStyle(color: p.textPrimary, fontSize: 13),
            cursorColor: p.primary,
            decoration: InputDecoration(
              isDense: true,
              contentPadding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
              hintText: 'Quick type to PC…',
              hintStyle: TextStyle(color: p.textMuted, fontSize: 13),
              filled: true,
              fillColor: p.surfaceElevated,
              enabledBorder: OutlineInputBorder(
                borderRadius: BorderRadius.circular(12),
                borderSide: BorderSide(color: p.border),
              ),
              focusedBorder: OutlineInputBorder(
                borderRadius: BorderRadius.circular(12),
                borderSide: BorderSide(color: p.primary),
              ),
            ),
            onChanged: onLiveTextChanged,
            onSubmitted: (_) => onSubmitted(),
          ),
          const SizedBox(height: 8),
          Row(
            children: [
              _ComboKey('Tab', p, () {
                onHaptic();
                controller.pressKey(HidKeyCodes.keyTab);
              }),
              const SizedBox(width: 6),
              _ComboKey('←', p, () {
                onHaptic();
                controller.pressKey(HidKeyCodes.keyLeft);
              }),
              const SizedBox(width: 6),
              _ComboKey('↑', p, () {
                onHaptic();
                controller.pressKey(HidKeyCodes.keyUp);
              }),
              const SizedBox(width: 6),
              _ComboKey('↓', p, () {
                onHaptic();
                controller.pressKey(HidKeyCodes.keyDown);
              }),
              const SizedBox(width: 6),
              _ComboKey('→', p, () {
                onHaptic();
                controller.pressKey(HidKeyCodes.keyRight);
              }),
              const SizedBox(width: 6),
              _ComboKey('⌫', p, () {
                onHaptic();
                controller.pressKey(HidKeyCodes.keyBackspace);
              }),
              const SizedBox(width: 6),
              _ComboKey('↵', p, () {
                onHaptic();
                controller.pressKey(HidKeyCodes.keyEnter);
              }, accent: true),
            ],
          ),
          const SizedBox(height: 8),
          Row(
            children: [
              for (var i = 0; i < presets.length; i++) ...[
                if (i > 0) const SizedBox(width: 6),
                Expanded(
                  child: GestureDetector(
                    onTap: () {
                      onHaptic();
                      controller.pressShortcut(presets[i]);
                    },
                    child: Container(
                      padding: const EdgeInsets.symmetric(vertical: 7),
                      decoration: BoxDecoration(
                        color: p.surfaceElevated,
                        borderRadius: BorderRadius.circular(10),
                        border: Border.all(color: p.border),
                      ),
                      alignment: Alignment.center,
                      child: Text(
                        presets[i].label,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: TextStyle(
                          color: p.textPrimary,
                          fontSize: 11,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                    ),
                  ),
                ),
              ],
            ],
          ),
        ],
      ),
    );
  }
}

class _ComboKey extends StatelessWidget {
  const _ComboKey(this.label, this.palette, this.onTap, {this.accent = false});

  final String label;
  final AirDeckPalette palette;
  final VoidCallback onTap;
  final bool accent;

  @override
  Widget build(BuildContext context) {
    return Expanded(
      child: GestureDetector(
        onTap: onTap,
        child: Container(
          height: 34,
          decoration: BoxDecoration(
            color: accent ? palette.primaryContainer : palette.surfaceElevated,
            borderRadius: BorderRadius.circular(10),
            border: Border.all(color: accent ? palette.primary : palette.border),
          ),
          alignment: Alignment.center,
          child: Text(
            label,
            maxLines: 1,
            softWrap: false,
            style: TextStyle(
              color: accent ? palette.primary : palette.textPrimary,
              fontSize: 12,
              fontWeight: FontWeight.w600,
            ),
          ),
        ),
      ),
    );
  }
}

class _TrackpadPainter extends CustomPainter {
  _TrackpadPainter({required this.touchPoints, required this.palette});

  final List<Offset> touchPoints;
  final AirDeckPalette palette;

  @override
  void paint(Canvas canvas, Size size) {
    const spacing = 34.0;
    final dotPaint = Paint()..color = palette.textMuted.withValues(alpha: 0.22);

    for (var y = spacing * 0.6; y < size.height - spacing * 0.3; y += spacing) {
      for (var x = spacing * 0.6; x < size.width - spacing * 0.3; x += spacing) {
        canvas.drawCircle(Offset(x, y), 1.3, dotPaint);
      }
    }

    for (var i = 0; i < touchPoints.length; i++) {
      final pos = touchPoints[i];
      final radius = i == 0 ? 78.0 : 64.0;
      final haloPaint = Paint()
        ..shader = RadialGradient(
          colors: [
            palette.primary.withValues(alpha: i == 0 ? 0.28 : 0.20),
            Colors.transparent,
          ],
        ).createShader(Rect.fromCircle(center: pos, radius: radius));
      canvas.drawCircle(pos, radius, haloPaint);
      canvas.drawCircle(
        pos,
        i == 0 ? 6.0 : 5.0,
        Paint()..color = palette.primary.withValues(alpha: 0.72),
      );
    }
  }

  @override
  bool shouldRepaint(covariant _TrackpadPainter oldDelegate) {
    return oldDelegate.touchPoints != touchPoints ||
        oldDelegate.palette.primary != palette.primary;
  }
}

class _QuickChip extends StatelessWidget {
  const _QuickChip({
    required this.label,
    required this.icon,
    required this.active,
    required this.palette,
    required this.onTap,
  });

  final String label;
  final IconData icon;
  final bool active;
  final AirDeckPalette palette;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 140),
        height: 38,
        padding: const EdgeInsets.symmetric(horizontal: 10),
        decoration: BoxDecoration(
          color: active ? palette.primaryContainer : palette.surfaceElevated,
          borderRadius: BorderRadius.circular(12),
          border: Border.all(
            color: active ? palette.primary : palette.border,
          ),
        ),
        child: Row(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Icon(
              icon,
              size: 16,
              color: active ? palette.primary : palette.textSecondary,
            ),
            const SizedBox(width: 6),
            Flexible(
              child: Text(
                label,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: TextStyle(
                  color: active ? palette.primary : palette.textPrimary,
                  fontSize: 13,
                  fontWeight: FontWeight.w500,
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _MouseButton extends StatefulWidget {
  const _MouseButton({
    required this.label,
    required this.active,
    required this.palette,
    required this.onPressChanged,
  });

  final String label;
  final bool active;
  final AirDeckPalette palette;
  final ValueChanged<bool> onPressChanged;

  @override
  State<_MouseButton> createState() => _MouseButtonState();
}

class _MouseButtonState extends State<_MouseButton> {
  bool _pressed = false;

  @override
  Widget build(BuildContext context) {
    final p = widget.palette;
    final highlighted = _pressed || widget.active;
    return Listener(
      behavior: HitTestBehavior.opaque,
      onPointerDown: (_) {
        setState(() => _pressed = true);
        widget.onPressChanged(true);
      },
      onPointerUp: (_) {
        setState(() => _pressed = false);
        widget.onPressChanged(false);
      },
      onPointerCancel: (_) {
        setState(() => _pressed = false);
        widget.onPressChanged(false);
      },
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 100),
        decoration: BoxDecoration(
          color: highlighted ? p.primaryContainer : p.surfaceElevated,
          borderRadius: BorderRadius.circular(18),
          border: Border.all(
            color: highlighted ? p.primary : p.border,
          ),
        ),
        alignment: Alignment.center,
        child: Row(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            if (widget.active) ...[
              Container(
                width: 7,
                height: 7,
                decoration: BoxDecoration(
                  color: p.primary,
                  shape: BoxShape.circle,
                ),
              ),
              const SizedBox(width: 6),
            ],
            Text(
              widget.label,
              style: TextStyle(
                color: highlighted ? p.primary : p.textSecondary,
                fontSize: 12,
                fontWeight: FontWeight.w600,
                letterSpacing: 0.8,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
