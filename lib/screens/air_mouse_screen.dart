import 'package:material_ui/material_ui.dart';
import 'package:flutter/services.dart';

import '../models/airdeck_models.dart';
import '../services/hid_bridge.dart';
import '../theme/airdeck_theme.dart';

class AirMouseScreen extends StatefulWidget {
  const AirMouseScreen({
    super.key,
    required this.controller,
  });

  final AirDeckController controller;

  @override
  State<AirMouseScreen> createState() => _AirMouseScreenState();
}

class _AirMouseScreenState extends State<AirMouseScreen> {
  bool _holdMode = true;
  DateTime? _downTime;

  void _haptic({bool strong = false}) {
    if (!widget.controller.snapshot.settings.hapticFeedback) return;
    if (strong) {
      HapticFeedback.mediumImpact();
    } else {
      HapticFeedback.selectionClick();
    }
  }

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    final snap = widget.controller.snapshot;
    final isConnected = snap.connection.isConnected;
    final air = snap.airMouse;

    final statusDotColor = !air.supported
        ? p.danger
        : air.calibrating
            ? p.warning
            : air.active
                ? p.primary
                : p.textMuted;

    final statusText = !air.supported
        ? 'NO GYRO'
        : air.calibrating
            ? 'CALIBRATING…'
            : air.active
                ? 'GYRO ACTIVE'
                : 'AIR MOUSE';

    return SingleChildScrollView(
      padding: const EdgeInsets.fromLTRB(14, 10, 14, 16),
      child: Column(
        children: [
          // LG Magic Remote-style Air Mouse Hero Card
          Container(
            width: double.infinity,
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              color: p.surface,
              borderRadius: BorderRadius.circular(24),
              border: Border.all(
                color: air.active ? p.primary : p.border,
              ),
            ),
            child: Column(
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Row(
                      children: [
                        Container(
                          width: 8,
                          height: 8,
                          decoration: BoxDecoration(
                            color: statusDotColor,
                            shape: BoxShape.circle,
                          ),
                        ),
                        const SizedBox(width: 6),
                        Text(
                          statusText,
                          style: TextStyle(
                            color: air.active ? p.primary : p.textMuted,
                            fontSize: 11,
                            fontWeight: FontWeight.w600,
                            letterSpacing: 0.8,
                          ),
                        ),
                      ],
                    ),
                    Container(
                      padding: const EdgeInsets.all(3),
                      decoration: BoxDecoration(
                        color: p.background,
                        borderRadius: BorderRadius.circular(10),
                      ),
                      child: Row(
                        children: [
                          _AirModePill(
                            label: 'Hold',
                            selected: _holdMode,
                            onTap: () {
                              setState(() => _holdMode = true);
                              widget.controller.setAirMouseActive(false);
                            },
                          ),
                          const SizedBox(width: 4),
                          _AirModePill(
                            label: 'Toggle',
                            selected: !_holdMode,
                            onTap: () => setState(() => _holdMode = false),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 16),
                if (!air.supported)
                  Container(
                    width: double.infinity,
                    padding: const EdgeInsets.all(16),
                    decoration: BoxDecoration(
                      color: p.surfaceElevated,
                      borderRadius: BorderRadius.circular(16),
                    ),
                    child: Column(
                      children: [
                        Text(
                          'No gyroscope sensor detected',
                          style: TextStyle(
                            color: p.textPrimary,
                            fontSize: 15,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                        SizedBox(height: 4),
                        Text(
                          'You can still use the TV D-Pad, Back, Home, and Volume controls below, or switch to the Trackpad tab.',
                          textAlign: TextAlign.center,
                          style: TextStyle(
                            color: p.textMuted,
                            fontSize: 12,
                          ),
                        ),
                      ],
                    ),
                  )
                else ...[
                  Listener(
                    behavior: HitTestBehavior.opaque,
                    onPointerDown: (_) {
                      _downTime = DateTime.now();
                      if (!isConnected) return;
                      if (_holdMode) {
                        _haptic(strong: true);
                        widget.controller.setAirMouseActive(true);
                      }
                    },
                    onPointerUp: (_) {
                      if (!isConnected) {
                        widget.controller.selectTab(RemoteTab.connect);
                        return;
                      }
                      if (_holdMode) {
                        widget.controller.setAirMouseActive(false);
                        final elapsed = _downTime != null
                            ? DateTime.now().difference(_downTime!).inMilliseconds
                            : 999;
                        if (elapsed < 180) {
                          widget.controller.clickLeft();
                          _haptic();
                        }
                      } else {
                        _haptic(strong: true);
                        widget.controller.setAirMouseActive(!air.active);
                      }
                    },
                    onPointerCancel: (_) {
                      if (_holdMode) widget.controller.setAirMouseActive(false);
                    },
                    child: AnimatedContainer(
                      duration: const Duration(milliseconds: 150),
                      width: 146,
                      height: 146,
                      decoration: BoxDecoration(
                        shape: BoxShape.circle,
                        gradient: air.active
                            ? RadialGradient(
                                colors: [
                                  p.primary.withValues(alpha: 0.34),
                                  p.primaryContainer,
                                ],
                              )
                            : null,
                        color: air.active ? null : p.surfaceElevated,
                        border: Border.all(
                          color: air.active ? p.primary : p.border,
                          width: air.active ? 2.5 : 1.5,
                        ),
                      ),
                      child: Column(
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          Icon(
                            Icons.screen_rotation_rounded,
                            size: 34,
                            color: air.active
                                ? p.primary
                                : p.textPrimary,
                          ),
                          const SizedBox(height: 6),
                          Text(
                            !isConnected
                                ? 'CONNECT'
                                : _holdMode && air.active
                                    ? 'MOVING…'
                                    : _holdMode
                                        ? 'HOLD TO POINT'
                                        : air.active
                                            ? 'TAP TO STOP'
                                            : 'TAP TO START',
                            style: TextStyle(
                              color: air.active
                                  ? p.primary
                                  : p.textSecondary,
                              fontSize: 11,
                              fontWeight: FontWeight.w700,
                              letterSpacing: 0.6,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                  const SizedBox(height: 16),
                  Row(
                    children: [
                      Expanded(
                        child: _AirActionButton(
                          label: 'Left Click',
                          onTap: () {
                            _haptic(strong: true);
                            widget.controller.clickLeft();
                          },
                        ),
                      ),
                      const SizedBox(width: 8),
                      Expanded(
                        child: _AirActionButton(
                          label: 'Right Click',
                          onTap: () {
                            _haptic(strong: true);
                            widget.controller.clickRight();
                          },
                        ),
                      ),
                      const SizedBox(width: 8),
                      GestureDetector(
                        onTap: () {
                          _haptic();
                          widget.controller.calibrateAirMouse();
                        },
                        child: Container(
                          height: 42,
                          padding: const EdgeInsets.symmetric(horizontal: 12),
                          decoration: BoxDecoration(
                            color: p.surfaceElevated,
                            borderRadius: BorderRadius.circular(12),
                            border: Border.all(color: p.border),
                          ),
                          child: Row(
                            children: [
                              Icon(
                                Icons.tune_rounded,
                                size: 16,
                                color: air.calibrating
                                    ? p.warning
                                    : p.primary,
                              ),
                              const SizedBox(width: 4),
                              Text(
                                'Zero',
                                style: TextStyle(
                                  color: p.textPrimary,
                                  fontSize: 12,
                                  fontWeight: FontWeight.w600,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 8),
                  Row(
                    children: [
                      Expanded(
                        child: _AirActionButton(
                          label: 'Scroll Up ▲',
                          onTap: () {
                            _haptic();
                            widget.controller.scroll(3);
                          },
                        ),
                      ),
                      const SizedBox(width: 8),
                      Expanded(
                        child: _AirActionButton(
                          label: 'Scroll Down ▼',
                          onTap: () {
                            _haptic();
                            widget.controller.scroll(-3);
                          },
                        ),
                      ),
                    ],
                  ),
                ],
              ],
            ),
          ),
          const SizedBox(height: 12),

          // Android TV & Navigation Card
          Container(
            width: double.infinity,
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              color: p.surface,
              borderRadius: BorderRadius.circular(24),
              border: Border.all(color: p.border),
            ),
            child: Column(
              children: [
                Align(
                  alignment: Alignment.centerLeft,
                  child: Text(
                    'TV & NAVIGATION',
                    style: TextStyle(
                      color: p.textMuted,
                      fontSize: 11,
                      fontWeight: FontWeight.w600,
                      letterSpacing: 0.8,
                    ),
                  ),
                ),
                const SizedBox(height: 12),
                Row(
                  children: [
                    Expanded(
                      child: _TvIconTile(
                        icon: Icons.arrow_back_rounded,
                        label: 'Back',
                        onTap: () {
                          _haptic(strong: true);
                          widget.controller.sendMediaKey(HidKeyCodes.acBack);
                        },
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: _TvIconTile(
                        icon: Icons.home_rounded,
                        label: 'Home',
                        onTap: () {
                          _haptic(strong: true);
                          widget.controller.sendMediaKey(HidKeyCodes.acHome);
                        },
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: _TvIconTile(
                        icon: Icons.search_rounded,
                        label: 'Search',
                        onTap: () {
                          _haptic();
                          widget.controller.sendMediaKey(HidKeyCodes.acSearch);
                        },
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 14),
                _DPadButton(
                  icon: Icons.keyboard_arrow_up_rounded,
                  label: 'Up',
                  onTap: () {
                    _haptic();
                    widget.controller.pressKey(HidKeyCodes.keyUp);
                  },
                ),
                const SizedBox(height: 8),
                Row(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    _DPadButton(
                      icon: Icons.keyboard_arrow_left_rounded,
                      label: 'Left',
                      onTap: () {
                        _haptic();
                        widget.controller.pressKey(HidKeyCodes.keyLeft);
                      },
                    ),
                    const SizedBox(width: 10),
                    GestureDetector(
                      onTap: () {
                        _haptic(strong: true);
                        widget.controller.pressKey(HidKeyCodes.keyEnter);
                      },
                      child: Container(
                        width: 64,
                        height: 64,
                        decoration: BoxDecoration(
                          color: p.primaryContainer,
                          shape: BoxShape.circle,
                          border: Border.all(color: p.primary, width: 1.5),
                        ),
                        alignment: Alignment.center,
                        child: Text(
                          'OK',
                          style: TextStyle(
                            color: p.primary,
                            fontSize: 14,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                      ),
                    ),
                    const SizedBox(width: 10),
                    _DPadButton(
                      icon: Icons.keyboard_arrow_right_rounded,
                      label: 'Right',
                      onTap: () {
                        _haptic();
                        widget.controller.pressKey(HidKeyCodes.keyRight);
                      },
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                _DPadButton(
                  icon: Icons.keyboard_arrow_down_rounded,
                  label: 'Down',
                  onTap: () {
                    _haptic();
                    widget.controller.pressKey(HidKeyCodes.keyDown);
                  },
                ),
                const SizedBox(height: 14),
                Row(
                  children: [
                    Expanded(
                      child: _TvIconTile(
                        icon: Icons.volume_down_rounded,
                        label: 'Vol −',
                        onTap: () {
                          _haptic();
                          widget.controller.sendMediaKey(HidKeyCodes.mediaVolumeDown);
                        },
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: _TvIconTile(
                        icon: Icons.volume_off_rounded,
                        label: 'Mute',
                        onTap: () {
                          _haptic(strong: true);
                          widget.controller.sendMediaKey(HidKeyCodes.mediaMute);
                        },
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: _TvIconTile(
                        icon: Icons.play_arrow_rounded,
                        label: 'Play',
                        onTap: () {
                          _haptic(strong: true);
                          widget.controller.sendMediaKey(HidKeyCodes.mediaPlayPause);
                        },
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: _TvIconTile(
                        icon: Icons.volume_up_rounded,
                        label: 'Vol +',
                        onTap: () {
                          _haptic();
                          widget.controller.sendMediaKey(HidKeyCodes.mediaVolumeUp);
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
    );
  }
}

class _AirModePill extends StatelessWidget {
  const _AirModePill({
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
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 5),
        decoration: BoxDecoration(
          color: selected ? p.primaryContainer : Colors.transparent,
          borderRadius: BorderRadius.circular(8),
        ),
        child: Text(
          label,
          style: TextStyle(
            color: selected ? p.primary : p.textSecondary,
            fontSize: 11,
            fontWeight: FontWeight.w600,
          ),
        ),
      ),
    );
  }
}

class _AirActionButton extends StatelessWidget {
  const _AirActionButton({
    required this.label,
    required this.onTap,
  });

  final String label;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    return GestureDetector(
      onTap: onTap,
      child: Container(
        height: 42,
        decoration: BoxDecoration(
          color: p.surfaceElevated,
          borderRadius: BorderRadius.circular(12),
          border: Border.all(color: p.border),
        ),
        alignment: Alignment.center,
        child: Text(
          label,
          style: TextStyle(
            color: p.textPrimary,
            fontSize: 12,
            fontWeight: FontWeight.w600,
          ),
        ),
      ),
    );
  }
}

class _TvIconTile extends StatelessWidget {
  const _TvIconTile({
    required this.icon,
    required this.label,
    required this.onTap,
  });

  final IconData icon;
  final String label;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    return GestureDetector(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 10, horizontal: 6),
        decoration: BoxDecoration(
          color: p.surfaceElevated,
          borderRadius: BorderRadius.circular(14),
          border: Border.all(color: p.border),
        ),
        child: Column(
          children: [
            Icon(icon, size: 19, color: p.textPrimary),
            const SizedBox(height: 3),
            Text(
              label,
              style: TextStyle(
                color: p.textSecondary,
                fontSize: 10,
                fontWeight: FontWeight.w500,
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _DPadButton extends StatelessWidget {
  const _DPadButton({
    required this.icon,
    required this.label,
    required this.onTap,
  });

  final IconData icon;
  final String label;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    return GestureDetector(
      onTap: onTap,
      child: Container(
        width: 54,
        height: 54,
        decoration: BoxDecoration(
          color: p.surfaceElevated,
          shape: BoxShape.circle,
          border: Border.all(color: p.border),
        ),
        alignment: Alignment.center,
        child: Icon(
          icon,
          size: 28,
          color: p.textPrimary,
          semanticLabel: label,
        ),
      ),
    );
  }
}
