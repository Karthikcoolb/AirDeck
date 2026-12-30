import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

import '../models/airdeck_models.dart';

abstract class HidBridge {
  Stream<AirDeckSnapshot> get events;
  Future<AirDeckSnapshot> getSnapshot();
  Future<void> initialize();
  Future<void> selectTransport(TransportKind kind);
  Future<void> refreshTargets();
  Future<void> connect(TargetDevice target);
  Future<void> disconnect();
  Future<void> requestBluetoothPermissions();
  Future<void> makeDiscoverable();
  Future<void> openBluetoothSettings();
  Future<void> openUrl(String url);
  Future<void> sendMouseMove(int dx, int dy, {int wheel = 0, int pan = 0});
  Future<void> sendMouseButtons(int mask);
  Future<void> clickMouseButton(int mask);
  Future<void> sendKeyPress(int modifiers, int keyCode);
  Future<void> sendMediaKey(int usageId);
  Future<void> sendSystemKey(int mask);
  Future<void> sendLiveChar(String ch, {int modifiers = 0});
  Future<void> sendText(String text);
  Future<void> setAirMouseActive(bool active);
  Future<void> calibrateAirMouse();
  Future<void> startAirMouseSensor();
  Future<void> stopAirMouseSensor();
  Future<void> updateSettings(AirDeckSettings settings);
}

class MethodChannelHidBridge implements HidBridge {
  static const MethodChannel _method = MethodChannel('com.airdeck.remote/hid');
  static const EventChannel _event = EventChannel('com.airdeck.remote/events');

  Stream<AirDeckSnapshot>? _cachedStream;

  @override
  Stream<AirDeckSnapshot> get events {
    _cachedStream ??= _event.receiveBroadcastStream().map((raw) {
      if (raw is Map<Object?, Object?>) {
        return AirDeckSnapshot.fromMap(raw);
      }
      return const AirDeckSnapshot();
    }).asBroadcastStream();
    return _cachedStream!;
  }

  @override
  Future<AirDeckSnapshot> getSnapshot() async {
    final raw = await _method.invokeMethod<Map<Object?, Object?>>('getSnapshot');
    return raw != null ? AirDeckSnapshot.fromMap(raw) : const AirDeckSnapshot();
  }

  @override
  Future<void> initialize() => _method.invokeMethod<void>('initialize');

  @override
  Future<void> selectTransport(TransportKind kind) =>
      _method.invokeMethod<void>('selectTransport', {'kind': kind.wireName});

  @override
  Future<void> refreshTargets() => _method.invokeMethod<void>('refreshTargets');

  @override
  Future<void> connect(TargetDevice target) => _method.invokeMethod<void>('connect', {
        'address': target.address,
        'name': target.name,
        'kind': target.kind.wireName,
      });

  @override
  Future<void> disconnect() => _method.invokeMethod<void>('disconnect');

  @override
  Future<void> requestBluetoothPermissions() =>
      _method.invokeMethod<void>('requestBluetoothPermissions');

  @override
  Future<void> makeDiscoverable() => _method.invokeMethod<void>('makeDiscoverable');

  @override
  Future<void> openBluetoothSettings() =>
      _method.invokeMethod<void>('openBluetoothSettings');

  @override
  Future<void> openUrl(String url) =>
      _method.invokeMethod<void>('openUrl', {'url': url});

  @override
  Future<void> sendMouseMove(int dx, int dy, {int wheel = 0, int pan = 0}) =>
      _method.invokeMethod<void>('sendMouseMove', {
        'dx': dx,
        'dy': dy,
        'wheel': wheel,
        'pan': pan,
      });

  @override
  Future<void> sendMouseButtons(int mask) =>
      _method.invokeMethod<void>('sendMouseButtons', {'mask': mask});

  @override
  Future<void> clickMouseButton(int mask) =>
      _method.invokeMethod<void>('clickMouseButton', {'mask': mask});

  @override
  Future<void> sendKeyPress(int modifiers, int keyCode) =>
      _method.invokeMethod<void>('sendKeyPress', {
        'modifiers': modifiers,
        'keyCode': keyCode,
      });

  @override
  Future<void> sendMediaKey(int usageId) =>
      _method.invokeMethod<void>('sendMediaKey', {'usageId': usageId});

  @override
  Future<void> sendSystemKey(int mask) =>
      _method.invokeMethod<void>('sendSystemKey', {'mask': mask});

  @override
  Future<void> sendLiveChar(String ch, {int modifiers = 0}) =>
      _method.invokeMethod<void>('sendLiveChar', {
        'char': ch,
        'modifiers': modifiers,
      });

  @override
  Future<void> sendText(String text) =>
      _method.invokeMethod<void>('sendText', {'text': text});

  @override
  Future<void> setAirMouseActive(bool active) =>
      _method.invokeMethod<void>('setAirMouseActive', {'active': active});

  @override
  Future<void> calibrateAirMouse() =>
      _method.invokeMethod<void>('calibrateAirMouse');

  @override
  Future<void> startAirMouseSensor() =>
      _method.invokeMethod<void>('startAirMouseSensor');

  @override
  Future<void> stopAirMouseSensor() =>
      _method.invokeMethod<void>('stopAirMouseSensor');

  @override
  Future<void> updateSettings(AirDeckSettings settings) =>
      _method.invokeMethod<void>('updateSettings', settings.toMap());
}

class AirDeckController extends ChangeNotifier {
  AirDeckController({HidBridge? bridge}) : _bridge = bridge ?? MethodChannelHidBridge();

  final HidBridge _bridge;
  StreamSubscription<AirDeckSnapshot>? _sub;

  AirDeckSnapshot _snapshot = const AirDeckSnapshot();
  AirDeckSnapshot get snapshot => _snapshot;

  RemoteTab _selectedTab = RemoteTab.trackpad;
  RemoteTab get selectedTab => _selectedTab;

  bool _isDragLocked = false;
  bool get isDragLocked => _isDragLocked;

  ActiveModifiers _modifiers = const ActiveModifiers();
  ActiveModifiers get modifiers => _modifiers;

  int _pressedButtonsMask = 0;

  Future<void> init() async {
    _sub = _bridge.events.listen((next) {
      _snapshot = next;
      if (!next.connection.isConnected && _isDragLocked) {
        _isDragLocked = false;
        _pressedButtonsMask = 0;
      }
      notifyListeners();
    });
    try {
      _snapshot = await _bridge.getSnapshot();
      notifyListeners();
      await _bridge.initialize();
    } catch (_) {
      // Safe fallback in headless test environments
    }
  }

  void selectTab(RemoteTab tab) {
    if (_selectedTab == tab) return;
    final previous = _selectedTab;
    _selectedTab = tab;
    if (tab == RemoteTab.air) {
      _bridge.startAirMouseSensor();
    } else if (previous == RemoteTab.air) {
      _bridge.stopAirMouseSensor();
    }
    notifyListeners();
  }

  void selectTransport(TransportKind kind) => _bridge.selectTransport(kind);
  void refreshTargets() => _bridge.refreshTargets();
  void refreshAndRetry() => _bridge.initialize();
  void connect(TargetDevice target) => _bridge.connect(target);

  void disconnect() {
    _isDragLocked = false;
    _pressedButtonsMask = 0;
    _bridge.disconnect();
    notifyListeners();
  }

  void requestPermissions() => _bridge.requestBluetoothPermissions();
  void makeDiscoverable() => _bridge.makeDiscoverable();
  void openBluetoothSettings() => _bridge.openBluetoothSettings();
  void openUrl(String url) => _bridge.openUrl(url);

  void selectTargetOs(TargetOs os) {
    final cur = _snapshot.settings;
    if (cur.targetOs == os) return;
    updateSettings(cur.copyWith(
      targetOs: os,
      naturalScroll: os.defaultNaturalScroll,
    ));
  }

  void updateSettings(AirDeckSettings next) {
    _snapshot = AirDeckSnapshot(
      transportKind: _snapshot.transportKind,
      connection: _snapshot.connection,
      targets: _snapshot.targets,
      leds: _snapshot.leds,
      airMouse: _snapshot.airMouse,
      diagnostics: _snapshot.diagnostics,
      settings: next,
      appVersion: _snapshot.appVersion,
    );
    notifyListeners();
    _bridge.updateSettings(next);
  }

  void moveCursor(int dx, int dy) {
    if (dx == 0 && dy == 0) return;
    _bridge.sendMouseMove(dx, dy);
  }

  void scroll(int vertical, [int horizontal = 0]) {
    if (vertical == 0 && horizontal == 0) return;
    final sign = _snapshot.settings.naturalScroll ? 1 : -1;
    _bridge.sendMouseMove(0, 0, wheel: vertical * sign, pan: horizontal * (-sign));
  }

  void clickLeft() {
    if (_isDragLocked) {
      toggleDragLock();
      return;
    }
    _bridge.clickMouseButton(HidKeyCodes.buttonLeft);
  }

  void clickRight() => _bridge.clickMouseButton(HidKeyCodes.buttonRight);
  void clickMiddle() => _bridge.clickMouseButton(HidKeyCodes.buttonMiddle);

  void setButtonPressed(int buttonMask, bool pressed) {
    if (pressed) {
      _pressedButtonsMask |= buttonMask;
    } else {
      _pressedButtonsMask &= ~buttonMask;
    }
    if (buttonMask == HidKeyCodes.buttonLeft && !pressed && _isDragLocked) {
      _isDragLocked = false;
      notifyListeners();
    }
    final effective = _isDragLocked
        ? (_pressedButtonsMask | HidKeyCodes.buttonLeft)
        : _pressedButtonsMask;
    _bridge.sendMouseButtons(effective);
  }

  void toggleDragLock() {
    _isDragLocked = !_isDragLocked;
    if (_isDragLocked) {
      _pressedButtonsMask |= HidKeyCodes.buttonLeft;
    } else {
      _pressedButtonsMask &= ~HidKeyCodes.buttonLeft;
    }
    _bridge.sendMouseButtons(_pressedButtonsMask);
    notifyListeners();
  }

  void setAirMouseActive(bool active) => _bridge.setAirMouseActive(active);
  void calibrateAirMouse() => _bridge.calibrateAirMouse();

  void cycleModifier(String which) {
    ModifierState next(ModifierState s) {
      switch (s) {
        case ModifierState.off:
          return ModifierState.latched;
        case ModifierState.latched:
          return ModifierState.locked;
        case ModifierState.locked:
          return ModifierState.off;
      }
    }

    switch (which) {
      case 'ctrl':
        _modifiers = _modifiers.copyWith(ctrl: next(_modifiers.ctrl));
      case 'shift':
        _modifiers = _modifiers.copyWith(shift: next(_modifiers.shift));
      case 'alt':
        _modifiers = _modifiers.copyWith(alt: next(_modifiers.alt));
      case 'gui':
        _modifiers = _modifiers.copyWith(gui: next(_modifiers.gui));
    }
    notifyListeners();
  }

  void clearModifiers() {
    _modifiers = const ActiveModifiers();
    notifyListeners();
  }

  void pressKey(int keyCode, {int extraModifiers = 0}) {
    final combined = _modifiers.toBitmask() | extraModifiers;
    _bridge.sendKeyPress(combined, keyCode);
    _modifiers = _modifiers.afterKeyPress();
    notifyListeners();
  }

  void pressShortcut(ShortcutPreset preset) {
    _bridge.sendKeyPress(preset.modifiers, preset.keyCode);
    _modifiers = _modifiers.afterKeyPress();
    notifyListeners();
  }

  void sendLiveChar(String ch) {
    if (ch.isEmpty) return;
    _bridge.sendLiveChar(ch, modifiers: _modifiers.toBitmask());
    _modifiers = _modifiers.afterKeyPress();
    notifyListeners();
  }

  void sendTextBatch(String text) => _bridge.sendText(text);
  void sendMediaKey(int usageId) => _bridge.sendMediaKey(usageId);
  void sendSystemKey(int mask) => _bridge.sendSystemKey(mask);
  void sendKeyPressShortcut(int modifiers, int keyCode) =>
      _bridge.sendKeyPress(modifiers, keyCode);

  @override
  void dispose() {
    _sub?.cancel();
    super.dispose();
  }
}
