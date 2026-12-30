import 'package:material_ui/material_ui.dart';

import 'models/airdeck_models.dart';
import 'screens/about_sheet.dart';
import 'screens/air_mouse_screen.dart';
import 'screens/connect_screen.dart';
import 'screens/keyboard_screen.dart';
import 'screens/media_screen.dart';
import 'screens/settings_sheet.dart';
import 'screens/trackpad_screen.dart';
import 'services/hid_bridge.dart';
import 'theme/airdeck_theme.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const AirDeckRoot());
}

class AirDeckRoot extends StatefulWidget {
  const AirDeckRoot({
    super.key,
    this.controller,
  });

  final AirDeckController? controller;

  @override
  State<AirDeckRoot> createState() => _AirDeckRootState();
}

class _AirDeckRootState extends State<AirDeckRoot> {
  late final AirDeckController _controller;
  late final bool _ownsController;

  @override
  void initState() {
    super.initState();
    _ownsController = widget.controller == null;
    _controller = widget.controller ?? AirDeckController();
    _controller.init();
  }

  @override
  void dispose() {
    if (_ownsController) {
      _controller.dispose();
    }
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return AnimatedBuilder(
      animation: _controller,
      builder: (context, _) {
        final settings = _controller.snapshot.settings;
        final palette = AirDeckPalette.resolve(settings.themeMode, settings.accentColor);
        return AirDeckPaletteScope(
          palette: palette,
          child: MaterialApp(
            title: 'AirDeck',
            debugShowCheckedModeBanner: false,
            theme: buildAirDeckTheme(palette),
            home: _AirDeckHome(controller: _controller),
          ),
        );
      },
    );
  }
}

class _AirDeckHome extends StatelessWidget {
  const _AirDeckHome({required this.controller});

  final AirDeckController controller;

  void _openSettings(BuildContext context) {
    showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      builder: (sheetContext) => AnimatedBuilder(
        animation: controller,
        builder: (_, _) {
          final s = controller.snapshot.settings;
          final p = AirDeckPalette.resolve(s.themeMode, s.accentColor);
          return AirDeckPaletteScope(
            palette: p,
            child: SettingsSheet(
              controller: controller,
              onOpenAbout: () {
                Navigator.of(sheetContext).pop();
                _openAbout(context);
              },
            ),
          );
        },
      ),
    );
  }

  void _openAbout(BuildContext context) {
    showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      builder: (_) => AnimatedBuilder(
        animation: controller,
        builder: (_, _) {
          final s = controller.snapshot.settings;
          final p = AirDeckPalette.resolve(s.themeMode, s.accentColor);
          return AirDeckPaletteScope(
            palette: p,
            child: AboutSheet(controller: controller),
          );
        },
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    final snap = controller.snapshot;
    final tab = controller.selectedTab;
    final status = snap.connection;
    final os = snap.settings.targetOs;

    final dotColor = switch (status.type) {
      'connected' => p.success,
      'connecting' || 'initializing' => p.warning,
      'error' || 'unavailable' => p.danger,
      _ => p.textMuted,
    };

    final statusLabel = switch (status.type) {
      'connected' => status.deviceName,
      'connecting' => 'Connecting…',
      'ready' => 'Not connected',
      'permission' => 'Allow BT',
      'unavailable' => 'BT Off',
      _ => 'Connect',
    };

    return Scaffold(
      backgroundColor: p.background,
      body: SafeArea(
        bottom: false,
        child: Column(
          children: [
            // Top Bar
            Padding(
              padding: const EdgeInsets.fromLTRB(14, 10, 10, 8),
              child: Row(
                children: [
                  Text(
                    'AirDeck',
                    style: TextStyle(
                      color: p.textPrimary,
                      fontSize: 18,
                      fontWeight: FontWeight.w700,
                      letterSpacing: -0.3,
                    ),
                  ),
                  const Spacer(),
                  GestureDetector(
                    onTap: () => controller.selectTab(RemoteTab.connect),
                    child: Container(
                      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
                      decoration: BoxDecoration(
                        color: p.surfaceElevated,
                        borderRadius: BorderRadius.circular(999),
                        border: Border.all(color: p.border),
                      ),
                      child: Row(
                        children: [
                          Container(
                            width: 7,
                            height: 7,
                            decoration: BoxDecoration(color: dotColor, shape: BoxShape.circle),
                          ),
                          const SizedBox(width: 6),
                          ConstrainedBox(
                            constraints: const BoxConstraints(maxWidth: 110),
                            child: Text(
                              statusLabel,
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: TextStyle(
                                color: p.textPrimary,
                                fontSize: 11,
                                fontWeight: FontWeight.w500,
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                  const SizedBox(width: 8),
                  GestureDetector(
                    onTap: () {
                      final entries = TargetOs.values;
                      final next = entries[(os.index + 1) % entries.length];
                      controller.selectTargetOs(next);
                    },
                    child: Container(
                      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
                      decoration: BoxDecoration(
                        color: p.primaryContainer,
                        borderRadius: BorderRadius.circular(999),
                        border: Border.all(color: p.primary.withValues(alpha: 0.45)),
                      ),
                      child: Text(
                        os.shortLabel,
                        style: TextStyle(
                          color: p.primary,
                          fontSize: 11,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                    ),
                  ),
                  IconButton(
                    onPressed: () => _openSettings(context),
                    icon: Icon(Icons.settings_rounded, color: p.textSecondary, size: 20),
                    tooltip: 'Settings',
                    visualDensity: VisualDensity.compact,
                  ),
                ],
              ),
            ),

            // Screen Body
            Expanded(
              child: switch (tab) {
                RemoteTab.trackpad => TrackpadScreen(controller: controller),
                RemoteTab.air => AirMouseScreen(controller: controller),
                RemoteTab.keyboard => KeyboardScreen(controller: controller),
                RemoteTab.media => MediaScreen(controller: controller),
                RemoteTab.connect => ConnectScreen(controller: controller),
              },
            ),

            // Bottom Navigation Bar
            Container(
              decoration: BoxDecoration(
                color: p.surface,
                border: Border(top: BorderSide(color: p.border)),
              ),
              child: SafeArea(
                top: false,
                child: SizedBox(
                  height: 64,
                  child: Row(
                    children: RemoteTab.values.map((item) {
                      final selected = tab == item;
                      final icon = switch (item) {
                        RemoteTab.trackpad => Icons.mouse_rounded,
                        RemoteTab.air => Icons.screen_rotation_rounded,
                        RemoteTab.keyboard => Icons.keyboard_rounded,
                        RemoteTab.media => Icons.play_circle_rounded,
                        RemoteTab.connect => Icons.bluetooth_rounded,
                      };
                      return Expanded(
                        child: GestureDetector(
                          behavior: HitTestBehavior.opaque,
                          onTap: () => controller.selectTab(item),
                          child: Container(
                            margin: const EdgeInsets.symmetric(horizontal: 4, vertical: 6),
                            decoration: BoxDecoration(
                              color: selected ? p.primaryContainer : Colors.transparent,
                              borderRadius: BorderRadius.circular(14),
                            ),
                            child: Column(
                              mainAxisAlignment: MainAxisAlignment.center,
                              children: [
                                Icon(
                                  icon,
                                  size: 20,
                                  color: selected ? p.primary : p.textMuted,
                                ),
                                const SizedBox(height: 2),
                                Text(
                                  item.label,
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                  style: TextStyle(
                                    color: selected ? p.primary : p.textMuted,
                                    fontSize: 10,
                                    fontWeight: selected ? FontWeight.w600 : FontWeight.w500,
                                  ),
                                ),
                              ],
                            ),
                          ),
                        ),
                      );
                    }).toList(),
                  ),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
