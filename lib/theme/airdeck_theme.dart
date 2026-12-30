import 'package:material_ui/material_ui.dart';

import '../models/airdeck_models.dart';

class AirDeckPalette {
  const AirDeckPalette({
    required this.brightness,
    required this.background,
    required this.surface,
    required this.surfaceElevated,
    required this.surfaceHighlight,
    required this.border,
    required this.primary,
    required this.primaryContainer,
    required this.onPrimary,
    required this.success,
    required this.warning,
    required this.danger,
    required this.textPrimary,
    required this.textSecondary,
    required this.textMuted,
  });

  final Brightness brightness;
  final Color background;
  final Color surface;
  final Color surfaceElevated;
  final Color surfaceHighlight;
  final Color border;
  final Color primary;
  final Color primaryContainer;
  final Color onPrimary;
  final Color success;
  final Color warning;
  final Color danger;
  final Color textPrimary;
  final Color textSecondary;
  final Color textMuted;

  static AirDeckPalette resolve(AppThemeMode mode, AppAccentColor accent) {
    final primary = Color(accent.argb);
    switch (mode) {
      case AppThemeMode.midnight:
        return AirDeckPalette(
          brightness: Brightness.dark,
          background: const Color(0xFF0B0F17),
          surface: const Color(0xFF131926),
          surfaceElevated: const Color(0xFF1B2435),
          surfaceHighlight: const Color(0xFF243047),
          border: const Color(0xFF26334D),
          primary: primary,
          primaryContainer: Color.lerp(const Color(0xFF0B0F17), primary, 0.22)!,
          onPrimary: const Color(0xFF041A26),
          success: const Color(0xFF22C55E),
          warning: const Color(0xFFF59E0B),
          danger: const Color(0xFFEF4444),
          textPrimary: const Color(0xFFF1F5F9),
          textSecondary: const Color(0xFF94A3B8),
          textMuted: const Color(0xFF64748B),
        );
      case AppThemeMode.amoled:
        return AirDeckPalette(
          brightness: Brightness.dark,
          background: const Color(0xFF000000),
          surface: const Color(0xFF0B0E14),
          surfaceElevated: const Color(0xFF141923),
          surfaceHighlight: const Color(0xFF1E2533),
          border: const Color(0xFF232B3B),
          primary: primary,
          primaryContainer: Color.lerp(const Color(0xFF000000), primary, 0.22)!,
          onPrimary: const Color(0xFF041A26),
          success: const Color(0xFF22C55E),
          warning: const Color(0xFFF59E0B),
          danger: const Color(0xFFEF4444),
          textPrimary: const Color(0xFFF8FAFC),
          textSecondary: const Color(0xFF94A3B8),
          textMuted: const Color(0xFF64748B),
        );
      case AppThemeMode.light:
        return AirDeckPalette(
          brightness: Brightness.light,
          background: const Color(0xFFF1F5F9),
          surface: const Color(0xFFFFFFFF),
          surfaceElevated: const Color(0xFFF8FAFC),
          surfaceHighlight: const Color(0xFFE2E8F0),
          border: const Color(0xFFCBD5E1),
          primary: Color.lerp(primary, const Color(0xFF0F172A), 0.20)!,
          primaryContainer: Color.lerp(const Color(0xFFFFFFFF), primary, 0.18)!,
          onPrimary: const Color(0xFFFFFFFF),
          success: const Color(0xFF16A34A),
          warning: const Color(0xFFD97706),
          danger: const Color(0xFFDC2626),
          textPrimary: const Color(0xFF0F172A),
          textSecondary: const Color(0xFF475569),
          textMuted: const Color(0xFF64748B),
        );
    }
  }
}

class AirDeckColors {
  static const Color background = Color(0xFF0B0F17);
  static const Color surface = Color(0xFF131926);
  static const Color surfaceElevated = Color(0xFF1B2435);
  static const Color surfaceHighlight = Color(0xFF243047);
  static const Color border = Color(0xFF26334D);
  static const Color primary = Color(0xFF38BDF8);
  static const Color primaryContainer = Color(0xFF0C3A52);
  static const Color onPrimary = Color(0xFF041A26);
  static const Color success = Color(0xFF22C55E);
  static const Color warning = Color(0xFFF59E0B);
  static const Color danger = Color(0xFFEF4444);
  static const Color textPrimary = Color(0xFFF1F5F9);
  static const Color textSecondary = Color(0xFF94A3B8);
  static const Color textMuted = Color(0xFF64748B);
}

class AirDeckPaletteScope extends InheritedWidget {
  const AirDeckPaletteScope({
    super.key,
    required this.palette,
    required super.child,
  });

  final AirDeckPalette palette;

  static AirDeckPalette of(BuildContext context) {
    final scope = context.dependOnInheritedWidgetOfExactType<AirDeckPaletteScope>();
    return scope?.palette ?? AirDeckPalette.resolve(AppThemeMode.midnight, AppAccentColor.cyan);
  }

  @override
  bool updateShouldNotify(covariant AirDeckPaletteScope oldWidget) {
    return oldWidget.palette.background != palette.background ||
        oldWidget.palette.primary != palette.primary;
  }
}

ThemeData buildAirDeckTheme(AirDeckPalette p) {
  return ThemeData(
    useMaterial3: true,
    brightness: p.brightness,
    scaffoldBackgroundColor: p.background,
    colorScheme: ColorScheme(
      brightness: p.brightness,
      primary: p.primary,
      onPrimary: p.onPrimary,
      primaryContainer: p.primaryContainer,
      onPrimaryContainer: p.textPrimary,
      secondary: const Color(0xFF818CF8),
      onSecondary: Colors.white,
      error: p.danger,
      onError: Colors.white,
      surface: p.surface,
      onSurface: p.textPrimary,
      surfaceContainerHighest: p.surfaceElevated,
      onSurfaceVariant: p.textSecondary,
      outline: p.border,
    ),
    textTheme: TextTheme(
      titleLarge: TextStyle(
        fontSize: 20,
        fontWeight: FontWeight.w600,
        letterSpacing: -0.2,
        color: p.textPrimary,
      ),
      titleMedium: TextStyle(
        fontSize: 16,
        fontWeight: FontWeight.w600,
        color: p.textPrimary,
      ),
      bodyMedium: TextStyle(
        fontSize: 14,
        fontWeight: FontWeight.w400,
        color: p.textSecondary,
      ),
      labelLarge: const TextStyle(
        fontSize: 13,
        fontWeight: FontWeight.w600,
        letterSpacing: 0.1,
      ),
      labelMedium: const TextStyle(
        fontSize: 11,
        fontWeight: FontWeight.w500,
        letterSpacing: 0.2,
      ),
    ),
    dividerColor: p.border,
    splashFactory: InkSparkle.splashFactory,
  );
}
