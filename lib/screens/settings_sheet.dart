import 'package:material_ui/material_ui.dart';

import '../models/airdeck_models.dart';
import '../services/hid_bridge.dart';
import '../theme/airdeck_theme.dart';

class SettingsSheet extends StatelessWidget {
  const SettingsSheet({
    super.key,
    required this.controller,
    required this.onOpenAbout,
  });

  final AirDeckController controller;
  final VoidCallback onOpenAbout;

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    final s = controller.snapshot.settings;

    return DraggableScrollableSheet(
      initialChildSize: 0.85,
      minChildSize: 0.5,
      maxChildSize: 0.95,
      expand: false,
      builder: (context, scrollController) {
        return Material(
          color: p.surface,
          borderRadius: const BorderRadius.vertical(top: Radius.circular(24)),
          clipBehavior: Clip.antiAlias,
          child: ListView(
            controller: scrollController,
            padding: const EdgeInsets.fromLTRB(20, 12, 20, 28),
            children: [
              Center(
                child: Container(
                  width: 36,
                  height: 4,
                  decoration: BoxDecoration(
                    color: p.border,
                    borderRadius: BorderRadius.circular(2),
                  ),
                ),
              ),
              const SizedBox(height: 16),
              Text(
                'Settings',
                style: TextStyle(
                  color: p.textPrimary,
                  fontSize: 20,
                  fontWeight: FontWeight.w600,
                ),
              ),
              const SizedBox(height: 16),

              // Target Device
              _SectionLabel('TARGET DEVICE', p),
              const SizedBox(height: 8),
              Row(
                children: [
                  for (var i = 0; i < TargetOs.values.length; i++) ...[
                    if (i > 0) const SizedBox(width: 8),
                    Expanded(
                      child: _ChoiceTile(
                        label: TargetOs.values[i] == TargetOs.androidTv
                            ? 'TV'
                            : TargetOs.values[i].displayName,
                        selected: s.targetOs == TargetOs.values[i],
                        palette: p,
                        onTap: () => controller.selectTargetOs(TargetOs.values[i]),
                      ),
                    ),
                  ],
                ],
              ),
              const SizedBox(height: 18),

              // Theme Mode
              _SectionLabel('THEME', p),
              const SizedBox(height: 8),
              Row(
                children: [
                  for (var i = 0; i < AppThemeMode.values.length; i++) ...[
                    if (i > 0) const SizedBox(width: 8),
                    Expanded(
                      child: _ChoiceTile(
                        label: AppThemeMode.values[i].label,
                        selected: s.themeMode == AppThemeMode.values[i],
                        palette: p,
                        onTap: () => controller.updateSettings(
                          s.copyWith(themeMode: AppThemeMode.values[i]),
                        ),
                      ),
                    ),
                  ],
                ],
              ),
              const SizedBox(height: 12),

              // Accent Color
              _SectionLabel('ACCENT COLOR', p),
              const SizedBox(height: 8),
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: AppAccentColor.values.map((accent) {
                  final selected = s.accentColor == accent;
                  final swatch = Color(accent.argb);
                  return GestureDetector(
                    onTap: () => controller.updateSettings(s.copyWith(accentColor: accent)),
                    child: Column(
                      children: [
                        Container(
                          width: 40,
                          height: 40,
                          decoration: BoxDecoration(
                            color: swatch,
                            shape: BoxShape.circle,
                            border: Border.all(
                              color: selected ? p.textPrimary : Colors.transparent,
                              width: 2.5,
                            ),
                          ),
                          child: selected
                              ? const Icon(Icons.check_rounded, size: 18, color: Color(0xFF041A26))
                              : null,
                        ),
                        const SizedBox(height: 4),
                        Text(
                          accent.label,
                          style: TextStyle(
                            color: selected ? p.textPrimary : p.textMuted,
                            fontSize: 11,
                            fontWeight: selected ? FontWeight.w600 : FontWeight.w400,
                          ),
                        ),
                      ],
                    ),
                  );
                }).toList(),
              ),
              const SizedBox(height: 18),

              // Sliders
              _SliderRow(
                label: 'Cursor Sensitivity',
                valueText: '${s.pointerSensitivity.toStringAsFixed(1)}x',
                value: s.pointerSensitivity,
                min: 0.5,
                max: 3.5,
                palette: p,
                onChanged: (v) => controller.updateSettings(s.copyWith(pointerSensitivity: v)),
              ),
              _SliderRow(
                label: 'Air Mouse Speed',
                valueText: '${s.airMouseSensitivity.toStringAsFixed(1)}x',
                value: s.airMouseSensitivity,
                min: 0.5,
                max: 3.5,
                palette: p,
                onChanged: (v) => controller.updateSettings(s.copyWith(airMouseSensitivity: v)),
              ),
              _SliderRow(
                label: 'Scroll Speed',
                valueText: '${s.scrollSpeed.toStringAsFixed(1)}x',
                value: s.scrollSpeed,
                min: 0.5,
                max: 3.0,
                palette: p,
                onChanged: (v) => controller.updateSettings(s.copyWith(scrollSpeed: v)),
              ),

              // Toggles
              _ToggleRow(
                title: 'Invert Air Mouse Y',
                subtitle: 'Flip up/down tilt direction',
                value: s.airMouseInvertY,
                palette: p,
                onChanged: (v) => controller.updateSettings(s.copyWith(airMouseInvertY: v)),
              ),
              _ToggleRow(
                title: 'Natural Scrolling',
                subtitle: 'Content follows finger direction',
                value: s.naturalScroll,
                palette: p,
                onChanged: (v) => controller.updateSettings(s.copyWith(naturalScroll: v)),
              ),
              _ToggleRow(
                title: 'Tap to Click',
                subtitle: 'Single tap performs left click',
                value: s.tapToClick,
                palette: p,
                onChanged: (v) => controller.updateSettings(s.copyWith(tapToClick: v)),
              ),
              _ToggleRow(
                title: 'Two-Finger Right Click',
                subtitle: 'Two-finger tap opens context menu',
                value: s.twoFingerRightClick,
                palette: p,
                onChanged: (v) => controller.updateSettings(s.copyWith(twoFingerRightClick: v)),
              ),
              _ToggleRow(
                title: 'Haptic Feedback',
                subtitle: 'Vibration on clicks and keys',
                value: s.hapticFeedback,
                palette: p,
                onChanged: (v) => controller.updateSettings(s.copyWith(hapticFeedback: v)),
              ),
              _ToggleRow(
                title: 'Keep Screen Awake',
                subtitle: 'Prevent sleep while connected',
                value: s.keepScreenAwake,
                palette: p,
                onChanged: (v) => controller.updateSettings(s.copyWith(keepScreenAwake: v)),
              ),
              const SizedBox(height: 12),

              // About link
              GestureDetector(
                onTap: onOpenAbout,
                child: Container(
                  padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
                  decoration: BoxDecoration(
                    color: p.surfaceElevated,
                    borderRadius: BorderRadius.circular(14),
                    border: Border.all(color: p.border),
                  ),
                  child: Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            'About AirDeck',
                            style: TextStyle(
                              color: p.textPrimary,
                              fontSize: 14,
                              fontWeight: FontWeight.w600,
                            ),
                          ),
                          Text(
                            'KarthikCool • GitHub & MIT License',
                            style: TextStyle(color: p.textMuted, fontSize: 12),
                          ),
                        ],
                      ),
                      Icon(Icons.chevron_right_rounded, color: p.primary),
                    ],
                  ),
                ),
              ),
            ],
          ),
        );
      },
    );
  }
}

class _SectionLabel extends StatelessWidget {
  const _SectionLabel(this.text, this.palette);
  final String text;
  final AirDeckPalette palette;

  @override
  Widget build(BuildContext context) {
    return Text(
      text,
      style: TextStyle(
        color: palette.textMuted,
        fontSize: 11,
        fontWeight: FontWeight.w600,
        letterSpacing: 0.8,
      ),
    );
  }
}

class _ChoiceTile extends StatelessWidget {
  const _ChoiceTile({
    required this.label,
    required this.selected,
    required this.palette,
    required this.onTap,
  });

  final String label;
  final bool selected;
  final AirDeckPalette palette;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 10),
        decoration: BoxDecoration(
          color: selected ? palette.primaryContainer : palette.surfaceElevated,
          borderRadius: BorderRadius.circular(12),
          border: Border.all(color: selected ? palette.primary : palette.border),
        ),
        alignment: Alignment.center,
        child: Text(
          label,
          style: TextStyle(
            color: selected ? palette.primary : palette.textPrimary,
            fontSize: 13,
            fontWeight: FontWeight.w600,
          ),
        ),
      ),
    );
  }
}

class _SliderRow extends StatelessWidget {
  const _SliderRow({
    required this.label,
    required this.valueText,
    required this.value,
    required this.min,
    required this.max,
    required this.palette,
    required this.onChanged,
  });

  final String label;
  final String valueText;
  final double value;
  final double min;
  final double max;
  final AirDeckPalette palette;
  final ValueChanged<double> onChanged;

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Text(
              label,
              style: TextStyle(
                color: palette.textPrimary,
                fontSize: 14,
                fontWeight: FontWeight.w500,
              ),
            ),
            Text(
              valueText,
              style: TextStyle(
                color: palette.primary,
                fontSize: 13,
                fontWeight: FontWeight.w600,
              ),
            ),
          ],
        ),
        Slider(
          value: value.clamp(min, max),
          min: min,
          max: max,
          activeColor: palette.primary,
          inactiveColor: palette.surfaceHighlight,
          onChanged: onChanged,
        ),
      ],
    );
  }
}

class _ToggleRow extends StatelessWidget {
  const _ToggleRow({
    required this.title,
    required this.subtitle,
    required this.value,
    required this.palette,
    required this.onChanged,
  });

  final String title;
  final String subtitle;
  final bool value;
  final AirDeckPalette palette;
  final ValueChanged<bool> onChanged;

  @override
  Widget build(BuildContext context) {
    return SwitchListTile(
      contentPadding: EdgeInsets.zero,
      title: Text(
        title,
        style: TextStyle(
          color: palette.textPrimary,
          fontSize: 14,
          fontWeight: FontWeight.w500,
        ),
      ),
      subtitle: Text(
        subtitle,
        style: TextStyle(color: palette.textMuted, fontSize: 12),
      ),
      value: value,
      activeThumbColor: palette.onPrimary,
      activeTrackColor: palette.primary,
      onChanged: onChanged,
    );
  }
}
