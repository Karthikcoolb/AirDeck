import 'dart:async';

import 'package:airdeck/main.dart';
import 'package:airdeck/models/airdeck_models.dart';
import 'package:airdeck/services/hid_bridge.dart';
import 'package:airdeck/theme/airdeck_theme.dart';
import 'package:material_ui/material_ui.dart';
import 'package:flutter_test/flutter_test.dart';

class FakeHidBridge implements HidBridge {
  final StreamController<AirDeckSnapshot> _controller =
      StreamController<AirDeckSnapshot>.broadcast();

  AirDeckSnapshot currentSnapshot = const AirDeckSnapshot(
    connection: ConnectionStatus(
      type: 'connected',
      title: 'ThinkPad',
      subtitle: 'Connected via Bluetooth HID',
      deviceName: 'ThinkPad',
      deviceAddress: 'AA:BB:CC:DD:EE:FF',
      isConnected: true,
    ),
    targets: [
      TargetDevice(
        id: 'AA:BB:CC:DD:EE:FF',
        name: 'ThinkPad',
        address: 'AA:BB:CC:DD:EE:FF',
        kind: TransportKind.bluetoothHid,
        isConnected: true,
        subtitle: 'Connected',
      ),
    ],
  );

  final List<String> calls = [];
  final List<(int, int)> keyPresses = [];
  final List<String> liveChars = [];

  @override
  Stream<AirDeckSnapshot> get events => _controller.stream;

  @override
  Future<AirDeckSnapshot> getSnapshot() async => currentSnapshot;

  @override
  Future<void> initialize() async => calls.add('initialize');

  @override
  Future<void> selectTransport(TransportKind kind) async =>
      calls.add('selectTransport:${kind.wireName}');

  @override
  Future<void> refreshTargets() async => calls.add('refreshTargets');

  @override
  Future<void> connect(TargetDevice target) async => calls.add('connect:${target.address}');

  @override
  Future<void> disconnect() async => calls.add('disconnect');

  @override
  Future<void> requestBluetoothPermissions() async => calls.add('requestPermissions');

  @override
  Future<void> makeDiscoverable() async => calls.add('makeDiscoverable');

  @override
  Future<void> openBluetoothSettings() async => calls.add('openBluetoothSettings');

  @override
  Future<void> openUrl(String url) async => calls.add('openUrl:$url');

  @override
  Future<void> sendMouseMove(int dx, int dy, {int wheel = 0, int pan = 0}) async =>
      calls.add('move:$dx,$dy,$wheel,$pan');

  @override
  Future<void> sendMouseButtons(int mask) async => calls.add('buttons:$mask');

  @override
  Future<void> clickMouseButton(int mask) async => calls.add('click:$mask');

  @override
  Future<void> sendKeyPress(int modifiers, int keyCode) async {
    keyPresses.add((modifiers, keyCode));
  }

  @override
  Future<void> sendMediaKey(int usageId) async => calls.add('media:$usageId');

  @override
  Future<void> sendSystemKey(int mask) async => calls.add('system:$mask');

  @override
  Future<void> sendLiveChar(String ch, {int modifiers = 0}) async {
    liveChars.add(ch);
  }

  @override
  Future<void> sendText(String text) async => calls.add('text:$text');

  @override
  Future<void> setAirMouseActive(bool active) async => calls.add('air:$active');

  @override
  Future<void> calibrateAirMouse() async => calls.add('calibrate');

  @override
  Future<void> startAirMouseSensor() async => calls.add('startSensor');

  @override
  Future<void> stopAirMouseSensor() async => calls.add('stopSensor');

  @override
  Future<void> updateSettings(AirDeckSettings settings) async {
    currentSnapshot = AirDeckSnapshot(
      transportKind: currentSnapshot.transportKind,
      connection: currentSnapshot.connection,
      targets: currentSnapshot.targets,
      leds: currentSnapshot.leds,
      airMouse: currentSnapshot.airMouse,
      settings: settings,
      appVersion: currentSnapshot.appVersion,
    );
    _controller.add(currentSnapshot);
  }

  void dispose() {
    _controller.close();
  }
}

void main() {
  group('Dart HID & Theme Models', () {
    test('TextRelayDiff handles append, backspace, and autocorrect', () {
      expect(TextRelayDiff.compute('hello', 'hello').insert, '');
      expect(TextRelayDiff.compute('hello', 'hello world').insert, ' world');
      expect(TextRelayDiff.compute('hello', 'hel').backspaces, 2);
      final ac = TextRelayDiff.compute('heplo', 'hello');
      expect(ac.backspaces, 3);
      expect(ac.insert, 'llo');
    });

    test('PointerProcessor accumulates sub-pixel movement and precision mode slows cursor', () {
      final normal = PointerProcessor();
      final fine = PointerProcessor();
      var normalSum = 0;
      var fineSum = 0;
      for (var i = 0; i < 6; i++) {
        normalSum += normal.processMove(20, 0, sensitivity: 1.5, precisionMode: false).$1;
        fineSum += fine.processMove(20, 0, sensitivity: 1.5, precisionMode: true).$1;
      }
      expect(normalSum, greaterThan(0));
      expect(fineSum, lessThan(normalSum));
    });

    test('ActiveModifiers clears latched and preserves locked', () {
      const mods = ActiveModifiers(
        ctrl: ModifierState.latched,
        shift: ModifierState.locked,
        gui: ModifierState.latched,
      );
      expect(
        mods.toBitmask(),
        HidKeyCodes.modLCtrl | HidKeyCodes.modLShift | HidKeyCodes.modLGui,
      );
      final next = mods.afterKeyPress();
      expect(next.ctrl, ModifierState.off);
      expect(next.shift, ModifierState.locked);
      expect(next.gui, ModifierState.off);
    });

    test('AirDeckSettings round-trips themeMode and accentColor', () {
      const settings = AirDeckSettings(
        targetOs: TargetOs.androidTv,
        themeMode: AppThemeMode.amoled,
        accentColor: AppAccentColor.emerald,
      );
      final restored = AirDeckSettings.fromMap(settings.toMap());
      expect(restored.targetOs, TargetOs.androidTv);
      expect(restored.themeMode, AppThemeMode.amoled);
      expect(restored.accentColor, AppAccentColor.emerald);
    });

    test('AirDeckPalette resolves Midnight, AMOLED, and Light modes', () {
      final midnight = AirDeckPalette.resolve(AppThemeMode.midnight, AppAccentColor.cyan);
      final amoled = AirDeckPalette.resolve(AppThemeMode.amoled, AppAccentColor.emerald);
      final light = AirDeckPalette.resolve(AppThemeMode.light, AppAccentColor.rose);
      expect(midnight.brightness, Brightness.dark);
      expect(amoled.background, const Color(0xFF000000));
      expect(light.brightness, Brightness.light);
    });
  });

  group('AirDeck Flutter UI Widget Tests', () {
    testWidgets('Navigates all 5 tabs, toggles OS, customizes theme, and opens About',
        (tester) async {
      final bridge = FakeHidBridge();
      final controller = AirDeckController(bridge: bridge);

      await tester.pumpWidget(AirDeckRoot(controller: controller));
      await tester.pumpAndSettle();

      // Trackpad screen + Combo toggle
      expect(find.text('AirDeck'), findsOneWidget);
      expect(find.text('ThinkPad'), findsOneWidget);
      expect(find.text('LEFT'), findsOneWidget);
      expect(find.text('RIGHT'), findsOneWidget);
      await tester.tap(find.text('Combo'));
      await tester.pumpAndSettle();
      expect(find.text('Quick type to PC…'), findsOneWidget);

      // Cycle OS pill: Win -> Mac -> TV
      expect(find.text('Win'), findsOneWidget);
      await tester.tap(find.text('Win'));
      await tester.pumpAndSettle();
      expect(find.text('Mac'), findsOneWidget);
      await tester.tap(find.text('Mac'));
      await tester.pumpAndSettle();
      expect(find.text('TV'), findsOneWidget);

      // Air / TV tab
      await tester.tap(find.text('Air / TV'));
      await tester.pumpAndSettle();
      expect(find.text('AIR MOUSE'), findsOneWidget);
      expect(find.text('TV & NAVIGATION'), findsOneWidget);
      expect(bridge.calls.contains('startSensor'), isTrue);

      // Keyboard tab + Live Type
      await tester.tap(find.text('Keyboard'));
      await tester.pumpAndSettle();
      expect(find.text('Live Type'), findsOneWidget);
      await tester.enterText(find.byType(TextField), 'hi');
      await tester.pumpAndSettle();
      expect(bridge.liveChars, ['h', 'i']);

      // Media tab + System & Power card
      await tester.tap(find.text('Media'));
      await tester.pumpAndSettle();
      expect(find.text('MEDIA PLAYBACK'), findsOneWidget);
      expect(find.text('PRESENTATION'), findsOneWidget);
      expect(find.text('PC SYSTEM & POWER'), findsOneWidget);

      // Connect tab + Setup Doctor
      await tester.tap(find.text('Connect'));
      await tester.pumpAndSettle();
      expect(find.text('PAIRED DEVICES'), findsOneWidget);
      expect(find.text('Make Discoverable'), findsOneWidget);
      expect(find.text('SETUP DOCTOR'), findsOneWidget);

      // Open Settings & customize Theme + Accent
      await tester.tap(find.byIcon(Icons.settings_rounded));
      await tester.pumpAndSettle();
      expect(find.text('THEME'), findsOneWidget);
      expect(find.text('ACCENT COLOR'), findsOneWidget);

      await tester.tap(find.text('AMOLED'));
      await tester.pumpAndSettle();
      expect(controller.snapshot.settings.themeMode, AppThemeMode.amoled);

      await tester.tap(find.text('Emerald'));
      await tester.pumpAndSettle();
      expect(controller.snapshot.settings.accentColor, AppAccentColor.emerald);

      // Scroll to About AirDeck & open About modal
      await tester.scrollUntilVisible(
        find.text('About AirDeck'),
        250,
        scrollable: find.byType(Scrollable).last,
      );
      await tester.pumpAndSettle();
      await tester.tap(find.text('About AirDeck'));
      await tester.pumpAndSettle();

      expect(find.text('Created by KarthikCool'), findsOneWidget);
      expect(find.text('@Karthikcoolb'), findsOneWidget);

      controller.dispose();
      bridge.dispose();
    });
  });
}
