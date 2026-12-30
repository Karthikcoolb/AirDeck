import 'package:material_ui/material_ui.dart';
import 'package:flutter/services.dart';

import '../models/airdeck_models.dart';
import '../services/hid_bridge.dart';
import '../theme/airdeck_theme.dart';

class MediaScreen extends StatelessWidget {
  const MediaScreen({
    super.key,
    required this.controller,
  });

  final AirDeckController controller;

  void _haptic({bool strong = false}) {
    if (!controller.snapshot.settings.hapticFeedback) return;
    if (strong) {
      HapticFeedback.mediumImpact();
    } else {
      HapticFeedback.selectionClick();
    }
  }

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    return SingleChildScrollView(
      padding: const EdgeInsets.fromLTRB(14, 12, 14, 16),
      child: Column(
        children: [
          Container(
            width: double.infinity,
            padding: const EdgeInsets.all(20),
            decoration: BoxDecoration(
              color: p.surface,
              borderRadius: BorderRadius.circular(24),
              border: Border.all(color: p.border),
            ),
            child: Column(
              children: [
                Text(
                  'MEDIA PLAYBACK',
                  style: TextStyle(
                    color: p.textMuted,
                    fontSize: 11,
                    fontWeight: FontWeight.w600,
                    letterSpacing: 0.9,
                  ),
                ),
                const SizedBox(height: 20),
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceEvenly,
                  children: [
                    _RoundMediaButton(
                      icon: Icons.skip_previous_rounded,
                      label: 'Previous',
                      palette: p,
                      onTap: () {
                        _haptic();
                        controller.sendMediaKey(HidKeyCodes.mediaPrevious);
                      },
                    ),
                    GestureDetector(
                      onTap: () {
                        _haptic(strong: true);
                        controller.sendMediaKey(HidKeyCodes.mediaPlayPause);
                      },
                      child: Container(
                        width: 84,
                        height: 84,
                        decoration: BoxDecoration(
                          color: p.primary,
                          shape: BoxShape.circle,
                        ),
                        child: Icon(
                          Icons.play_arrow_rounded,
                          size: 42,
                          color: p.onPrimary,
                        ),
                      ),
                    ),
                    _RoundMediaButton(
                      icon: Icons.skip_next_rounded,
                      label: 'Next',
                      palette: p,
                      onTap: () {
                        _haptic();
                        controller.sendMediaKey(HidKeyCodes.mediaNext);
                      },
                    ),
                  ],
                ),
                const SizedBox(height: 20),
                Row(
                  children: [
                    Expanded(
                      child: _MediaTile(
                        icon: Icons.volume_down_rounded,
                        label: 'Vol −',
                        palette: p,
                        onTap: () {
                          _haptic();
                          controller.sendMediaKey(HidKeyCodes.mediaVolumeDown);
                        },
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: _MediaTile(
                        icon: Icons.volume_off_rounded,
                        label: 'Mute',
                        palette: p,
                        onTap: () {
                          _haptic(strong: true);
                          controller.sendMediaKey(HidKeyCodes.mediaMute);
                        },
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: _MediaTile(
                        icon: Icons.volume_up_rounded,
                        label: 'Vol +',
                        palette: p,
                        onTap: () {
                          _haptic();
                          controller.sendMediaKey(HidKeyCodes.mediaVolumeUp);
                        },
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 10),
                SizedBox(
                  width: double.infinity,
                  child: _MediaTile(
                    icon: Icons.stop_rounded,
                    label: 'Stop',
                    palette: p,
                    onTap: () {
                      _haptic();
                      controller.sendMediaKey(HidKeyCodes.mediaStop);
                    },
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: 14),
          Container(
            width: double.infinity,
            padding: const EdgeInsets.all(20),
            decoration: BoxDecoration(
              color: p.surface,
              borderRadius: BorderRadius.circular(24),
              border: Border.all(color: p.border),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'PRESENTATION',
                  style: TextStyle(
                    color: p.textMuted,
                    fontSize: 11,
                    fontWeight: FontWeight.w600,
                    letterSpacing: 0.9,
                  ),
                ),
                const SizedBox(height: 14),
                SizedBox(
                  height: 90,
                  child: Row(
                    children: [
                      Expanded(
                        flex: 4,
                        child: _SlideButton(
                          icon: Icons.arrow_back_rounded,
                          label: 'Prev Slide',
                          highlighted: false,
                          palette: p,
                          onTap: () {
                            _haptic(strong: true);
                            controller.pressKey(HidKeyCodes.keyLeft);
                          },
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        flex: 5,
                        child: _SlideButton(
                          icon: Icons.arrow_forward_rounded,
                          label: 'Next Slide',
                          highlighted: true,
                          palette: p,
                          onTap: () {
                            _haptic(strong: true);
                            controller.pressKey(HidKeyCodes.keyRight);
                          },
                        ),
                      ),
                    ],
                  ),
                ),
                const SizedBox(height: 10),
                Row(
                  children: [
                    Expanded(
                      child: _MediaTile(
                        icon: Icons.slideshow_rounded,
                        label: 'Start (F5)',
                        palette: p,
                        onTap: () {
                          _haptic();
                          controller.pressKey(HidKeyCodes.keyF5);
                        },
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: _MediaTile(
                        icon: Icons.dark_mode_rounded,
                        label: 'Blank (B)',
                        palette: p,
                        onTap: () {
                          _haptic();
                          controller.pressKey(HidKeyCodes.keyB);
                        },
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: _MediaTile(
                        icon: Icons.close_rounded,
                        label: 'Exit (Esc)',
                        palette: p,
                        onTap: () {
                          _haptic();
                          controller.pressKey(HidKeyCodes.keyEsc);
                        },
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
          const SizedBox(height: 14),
          Container(
            width: double.infinity,
            padding: const EdgeInsets.all(20),
            decoration: BoxDecoration(
              color: p.surface,
              borderRadius: BorderRadius.circular(24),
              border: Border.all(color: p.border),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'PC SYSTEM & POWER',
                  style: TextStyle(
                    color: p.textMuted,
                    fontSize: 11,
                    fontWeight: FontWeight.w600,
                    letterSpacing: 0.9,
                  ),
                ),
                const SizedBox(height: 12),
                Row(
                  children: [
                    Expanded(
                      child: _MediaTile(
                        icon: Icons.screenshot_monitor_rounded,
                        label: 'Screenshot',
                        palette: p,
                        onTap: () {
                          _haptic();
                          final os = controller.snapshot.settings.targetOs;
                          if (os == TargetOs.macos) {
                            controller.sendKeyPressShortcut(
                              HidKeyCodes.modLGui | HidKeyCodes.modLShift,
                              0x20, // Cmd+Shift+3
                            );
                          } else {
                            controller.pressKey(HidKeyCodes.keyPrintScreen);
                          }
                        },
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: _MediaTile(
                        icon: Icons.lock_rounded,
                        label: 'Lock',
                        palette: p,
                        onTap: () {
                          _haptic(strong: true);
                          final os = controller.snapshot.settings.targetOs;
                          if (os == TargetOs.macos) {
                            controller.sendKeyPressShortcut(
                              HidKeyCodes.modLCtrl | HidKeyCodes.modLGui,
                              HidKeyCodes.keyQ,
                            );
                          } else {
                            controller.sendKeyPressShortcut(
                              HidKeyCodes.modLGui,
                              HidKeyCodes.keyL,
                            );
                          }
                        },
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: _MediaTile(
                        icon: Icons.wb_sunny_rounded,
                        label: 'Wake',
                        palette: p,
                        onTap: () {
                          _haptic();
                          controller.sendSystemKey(HidKeyCodes.systemWakeUp);
                        },
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                Row(
                  children: [
                    Expanded(
                      child: _MediaTile(
                        icon: Icons.bedtime_rounded,
                        label: 'Sleep PC',
                        palette: p,
                        onTap: () => _confirmSystemAction(
                          context,
                          palette: p,
                          title: 'Put PC to Sleep?',
                          actionLabel: 'Sleep',
                          onConfirm: () => controller.sendSystemKey(HidKeyCodes.systemSleep),
                        ),
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: _MediaTile(
                        icon: Icons.power_settings_new_rounded,
                        label: 'Power Off',
                        palette: p,
                        onTap: () => _confirmSystemAction(
                          context,
                          palette: p,
                          title: 'Send Power Down?',
                          actionLabel: 'Power Down',
                          onConfirm: () => controller.sendSystemKey(HidKeyCodes.systemPowerDown),
                        ),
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

  Future<void> _confirmSystemAction(
    BuildContext context, {
    required AirDeckPalette palette,
    required String title,
    required String actionLabel,
    required VoidCallback onConfirm,
  }) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        backgroundColor: palette.surface,
        title: Text(title, style: TextStyle(color: palette.textPrimary)),
        content: Text(
          'This sends a standard HID System Control signal to your connected PC.',
          style: TextStyle(color: palette.textSecondary, fontSize: 13),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(ctx).pop(false),
            child: Text('Cancel', style: TextStyle(color: palette.textSecondary)),
          ),
          FilledButton(
            onPressed: () => Navigator.of(ctx).pop(true),
            style: FilledButton.styleFrom(
              backgroundColor: palette.primary,
              foregroundColor: palette.onPrimary,
            ),
            child: Text(actionLabel),
          ),
        ],
      ),
    );
    if (confirmed == true) {
      _haptic(strong: true);
      onConfirm();
    }
  }
}

class _RoundMediaButton extends StatelessWidget {
  const _RoundMediaButton({
    required this.icon,
    required this.label,
    required this.palette,
    required this.onTap,
  });

  final IconData icon;
  final String label;
  final AirDeckPalette palette;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        width: 62,
        height: 62,
        decoration: BoxDecoration(
          color: palette.surfaceElevated,
          shape: BoxShape.circle,
          border: Border.all(color: palette.border),
        ),
        child: Icon(icon, size: 28, color: palette.textPrimary, semanticLabel: label),
      ),
    );
  }
}

class _MediaTile extends StatelessWidget {
  const _MediaTile({
    required this.icon,
    required this.label,
    required this.palette,
    required this.onTap,
  });

  final IconData icon;
  final String label;
  final AirDeckPalette palette;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 12, horizontal: 8),
        decoration: BoxDecoration(
          color: palette.surfaceElevated,
          borderRadius: BorderRadius.circular(16),
          border: Border.all(color: palette.border),
        ),
        child: Column(
          children: [
            Icon(icon, size: 20, color: palette.textPrimary),
            const SizedBox(height: 4),
            Text(
              label,
              style: TextStyle(
                color: palette.textSecondary,
                fontSize: 11,
                fontWeight: FontWeight.w500,
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _SlideButton extends StatelessWidget {
  const _SlideButton({
    required this.icon,
    required this.label,
    required this.highlighted,
    required this.palette,
    required this.onTap,
  });

  final IconData icon;
  final String label;
  final bool highlighted;
  final AirDeckPalette palette;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        decoration: BoxDecoration(
          color: highlighted ? palette.primaryContainer : palette.surfaceElevated,
          borderRadius: BorderRadius.circular(18),
          border: Border.all(color: highlighted ? palette.primary : palette.border),
        ),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Icon(
              icon,
              size: 26,
              color: highlighted ? palette.primary : palette.textPrimary,
            ),
            const SizedBox(height: 6),
            Text(
              label,
              style: TextStyle(
                color: highlighted ? palette.primary : palette.textPrimary,
                fontSize: 13,
                fontWeight: FontWeight.w600,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
