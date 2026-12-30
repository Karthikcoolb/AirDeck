import 'package:material_ui/material_ui.dart';

import '../services/hid_bridge.dart';
import '../theme/airdeck_theme.dart';

class AboutSheet extends StatelessWidget {
  const AboutSheet({
    super.key,
    required this.controller,
  });

  final AirDeckController controller;

  static const String _creatorName = 'KarthikCool';
  static const String _githubHandle = '@Karthikcoolb';
  static const String _githubProfileUrl = 'https://github.com/Karthikcoolb';
  static const String _githubRepoUrl = 'https://github.com/Karthikcoolb/AirDeck';

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    final version = controller.snapshot.appVersion;

    return Container(
      decoration: BoxDecoration(
        color: p.surface,
        borderRadius: const BorderRadius.vertical(top: Radius.circular(24)),
      ),
      padding: const EdgeInsets.fromLTRB(20, 12, 20, 32),
      child: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
        children: [
          Container(
            width: 36,
            height: 4,
            decoration: BoxDecoration(
              color: p.border,
              borderRadius: BorderRadius.circular(2),
            ),
          ),
          const SizedBox(height: 18),
          Container(
            width: 64,
            height: 64,
            decoration: BoxDecoration(
              color: p.primaryContainer,
              borderRadius: BorderRadius.circular(18),
              border: Border.all(color: p.primary, width: 1.5),
            ),
            child: Icon(Icons.screen_rotation_rounded, size: 32, color: p.primary),
          ),
          const SizedBox(height: 12),
          Text(
            'AirDeck',
            style: TextStyle(
              color: p.textPrimary,
              fontSize: 20,
              fontWeight: FontWeight.w700,
            ),
          ),
          const SizedBox(height: 4),
          Text(
            'Version $version • MIT License',
            style: TextStyle(
              color: p.primary,
              fontSize: 12,
              fontWeight: FontWeight.w600,
            ),
          ),
          const SizedBox(height: 8),
          Text(
            'Bluetooth HID keyboard, trackpad, and gyro air mouse for Windows, macOS, and Android TV.',
            textAlign: TextAlign.center,
            style: TextStyle(
              color: p.textMuted,
              fontSize: 13,
              height: 1.4,
            ),
          ),
          const SizedBox(height: 16),
          _LinkCard(
            icon: Icons.person_rounded,
            title: 'Created by $_creatorName',
            subtitle: _githubHandle,
            palette: p,
            onTap: () => controller.openUrl(_githubProfileUrl),
          ),
          const SizedBox(height: 10),
          _LinkCard(
            icon: Icons.code_rounded,
            title: 'GitHub Repository',
            subtitle: 'github.com/Karthikcoolb/AirDeck',
            palette: p,
            onTap: () => controller.openUrl(_githubRepoUrl),
          ),
        ],
        ),
      ),
    );
  }
}

class _LinkCard extends StatelessWidget {
  const _LinkCard({
    required this.icon,
    required this.title,
    required this.subtitle,
    required this.palette,
    required this.onTap,
  });

  final IconData icon;
  final String title;
  final String subtitle;
  final AirDeckPalette palette;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 14),
        decoration: BoxDecoration(
          color: palette.surfaceElevated,
          borderRadius: BorderRadius.circular(16),
          border: Border.all(color: palette.border),
        ),
        child: Row(
          children: [
            Container(
              width: 38,
              height: 38,
              decoration: BoxDecoration(
                color: palette.primaryContainer,
                shape: BoxShape.circle,
              ),
              child: Icon(icon, size: 20, color: palette.primary),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    title,
                    style: TextStyle(
                      color: palette.textPrimary,
                      fontSize: 14,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                  Text(
                    subtitle,
                    style: TextStyle(color: palette.textSecondary, fontSize: 12),
                  ),
                ],
              ),
            ),
            Icon(Icons.open_in_new_rounded, size: 18, color: palette.textMuted),
          ],
        ),
      ),
    );
  }
}
