import 'dart:math' as math;

enum RemoteTab {
  trackpad('Trackpad'),
  air('Air / TV'),
  keyboard('Keyboard'),
  media('Media'),
  connect('Connect');

  const RemoteTab(this.label);
  final String label;
}

enum TargetOs {
  windows('WINDOWS', 'Windows', 'Win', 'Ctrl', 'Alt', 'Win', false),
  macos('MACOS', 'macOS', 'Mac', '⌃ Ctrl', '⌥ Opt', '⌘ Cmd', true),
  androidTv('ANDROID_TV', 'Android TV', 'TV', 'Ctrl', 'Alt', 'Home', false);

  const TargetOs(
    this.wireName,
    this.displayName,
    this.shortLabel,
    this.ctrlLabel,
    this.altLabel,
    this.superLabel,
    this.defaultNaturalScroll,
  );

  final String wireName;
  final String displayName;
  final String shortLabel;
  final String ctrlLabel;
  final String altLabel;
  final String superLabel;
  final bool defaultNaturalScroll;

  static TargetOs fromWire(String? raw) {
    for (final os in TargetOs.values) {
      if (os.wireName == raw) return os;
    }
    return TargetOs.windows;
  }
}

enum AppThemeMode {
  midnight('MIDNIGHT', 'Midnight'),
  amoled('AMOLED', 'AMOLED'),
  light('LIGHT', 'Light');

  const AppThemeMode(this.wireName, this.label);
  final String wireName;
  final String label;

  static AppThemeMode fromWire(String? raw) {
    for (final mode in AppThemeMode.values) {
      if (mode.wireName == raw) return mode;
    }
    return AppThemeMode.midnight;
  }
}

enum AppAccentColor {
  cyan('CYAN', 'Cyan', 0xFF38BDF8),
  emerald('EMERALD', 'Emerald', 0xFF34D399),
  violet('VIOLET', 'Violet', 0xFFA78BFA),
  amber('AMBER', 'Amber', 0xFFFBBF24),
  rose('ROSE', 'Rose', 0xFFFB7185);

  const AppAccentColor(this.wireName, this.label, this.argb);
  final String wireName;
  final String label;
  final int argb;

  static AppAccentColor fromWire(String? raw) {
    for (final accent in AppAccentColor.values) {
      if (accent.wireName == raw) return accent;
    }
    return AppAccentColor.cyan;
  }
}

enum TransportKind {
  bluetoothHid('BLUETOOTH_HID'),
  wifiHotspot('WIFI_HOTSPOT');

  const TransportKind(this.wireName);
  final String wireName;

  static TransportKind fromWire(String? raw) {
    for (final kind in TransportKind.values) {
      if (kind.wireName == raw) return kind;
    }
    return TransportKind.bluetoothHid;
  }
}

enum ModifierState { off, latched, locked }

class ActiveModifiers {
  const ActiveModifiers({
    this.ctrl = ModifierState.off,
    this.shift = ModifierState.off,
    this.alt = ModifierState.off,
    this.gui = ModifierState.off,
  });

  final ModifierState ctrl;
  final ModifierState shift;
  final ModifierState alt;
  final ModifierState gui;

  int toBitmask() {
    var mask = 0;
    if (ctrl != ModifierState.off) mask |= HidKeyCodes.modLCtrl;
    if (shift != ModifierState.off) mask |= HidKeyCodes.modLShift;
    if (alt != ModifierState.off) mask |= HidKeyCodes.modLAlt;
    if (gui != ModifierState.off) mask |= HidKeyCodes.modLGui;
    return mask;
  }

  ActiveModifiers afterKeyPress() => ActiveModifiers(
        ctrl: ctrl == ModifierState.latched ? ModifierState.off : ctrl,
        shift: shift == ModifierState.latched ? ModifierState.off : shift,
        alt: alt == ModifierState.latched ? ModifierState.off : alt,
        gui: gui == ModifierState.latched ? ModifierState.off : gui,
      );

  ActiveModifiers copyWith({
    ModifierState? ctrl,
    ModifierState? shift,
    ModifierState? alt,
    ModifierState? gui,
  }) =>
      ActiveModifiers(
        ctrl: ctrl ?? this.ctrl,
        shift: shift ?? this.shift,
        alt: alt ?? this.alt,
        gui: gui ?? this.gui,
      );
}

class HidKeyCodes {
  static const int modNone = 0x00;
  static const int modLCtrl = 0x01;
  static const int modLShift = 0x02;
  static const int modLAlt = 0x04;
  static const int modLGui = 0x08;

  static const int buttonLeft = 0x01;
  static const int buttonRight = 0x02;
  static const int buttonMiddle = 0x04;

  static const int keyA = 0x04;
  static const int keyB = 0x05;
  static const int keyC = 0x06;
  static const int keyD = 0x07;
  static const int keyL = 0x0F;
  static const int keyQ = 0x14;
  static const int keyS = 0x16;
  static const int keyV = 0x19;
  static const int keyW = 0x1A;
  static const int keyX = 0x1B;
  static const int keyY = 0x1C;
  static const int keyZ = 0x1D;

  static const int keyEnter = 0x28;
  static const int keyEsc = 0x29;
  static const int keyBackspace = 0x2A;
  static const int keyTab = 0x2B;
  static const int keySpace = 0x2C;

  static const int keyF4 = 0x3D;
  static const int keyF5 = 0x3E;
  static const int keyF1 = 0x3A;
  static const int keyPrintScreen = 0x46;

  static const int keyHome = 0x4A;
  static const int keyPageUp = 0x4B;
  static const int keyDelete = 0x4C;
  static const int keyEnd = 0x4D;
  static const int keyPageDown = 0x4E;
  static const int keyRight = 0x4F;
  static const int keyLeft = 0x50;
  static const int keyDown = 0x51;
  static const int keyUp = 0x52;

  static const int mediaNext = 0x00B5;
  static const int mediaPrevious = 0x00B6;
  static const int mediaStop = 0x00B7;
  static const int mediaPlayPause = 0x00CD;
  static const int mediaMute = 0x00E2;
  static const int mediaVolumeUp = 0x00E9;
  static const int mediaVolumeDown = 0x00EA;
  static const int acSearch = 0x0221;
  static const int acHome = 0x0223;
  static const int acBack = 0x0224;

  static const int systemPowerDown = 0x01;
  static const int systemSleep = 0x02;
  static const int systemWakeUp = 0x04;
}

class ShortcutPreset {
  const ShortcutPreset({
    required this.id,
    required this.label,
    required this.subtitle,
    required this.modifiers,
    required this.keyCode,
  });

  final String id;
  final String label;
  final String subtitle;
  final int modifiers;
  final int keyCode;
}

class ShortcutPresets {
  static List<ShortcutPreset> forOs(TargetOs os) {
    switch (os) {
      case TargetOs.windows:
        return const [
          ShortcutPreset(id: 'copy', label: 'Copy', subtitle: 'Ctrl+C', modifiers: HidKeyCodes.modLCtrl, keyCode: HidKeyCodes.keyC),
          ShortcutPreset(id: 'paste', label: 'Paste', subtitle: 'Ctrl+V', modifiers: HidKeyCodes.modLCtrl, keyCode: HidKeyCodes.keyV),
          ShortcutPreset(id: 'cut', label: 'Cut', subtitle: 'Ctrl+X', modifiers: HidKeyCodes.modLCtrl, keyCode: HidKeyCodes.keyX),
          ShortcutPreset(id: 'undo', label: 'Undo', subtitle: 'Ctrl+Z', modifiers: HidKeyCodes.modLCtrl, keyCode: HidKeyCodes.keyZ),
          ShortcutPreset(id: 'redo', label: 'Redo', subtitle: 'Ctrl+Y', modifiers: HidKeyCodes.modLCtrl, keyCode: HidKeyCodes.keyY),
          ShortcutPreset(id: 'select_all', label: 'All', subtitle: 'Ctrl+A', modifiers: HidKeyCodes.modLCtrl, keyCode: HidKeyCodes.keyA),
          ShortcutPreset(id: 'switch_app', label: 'Switch', subtitle: 'Alt+Tab', modifiers: HidKeyCodes.modLAlt, keyCode: HidKeyCodes.keyTab),
          ShortcutPreset(id: 'desktop', label: 'Desktop', subtitle: 'Win+D', modifiers: HidKeyCodes.modLGui, keyCode: HidKeyCodes.keyD),
          ShortcutPreset(id: 'close', label: 'Close', subtitle: 'Alt+F4', modifiers: HidKeyCodes.modLAlt, keyCode: HidKeyCodes.keyF4),
          ShortcutPreset(id: 'lock', label: 'Lock', subtitle: 'Win+L', modifiers: HidKeyCodes.modLGui, keyCode: HidKeyCodes.keyL),
          ShortcutPreset(id: 'task_mgr', label: 'Tasks', subtitle: 'Ctrl+Shift+Esc', modifiers: HidKeyCodes.modLCtrl | HidKeyCodes.modLShift, keyCode: HidKeyCodes.keyEsc),
          ShortcutPreset(id: 'save', label: 'Save', subtitle: 'Ctrl+S', modifiers: HidKeyCodes.modLCtrl, keyCode: HidKeyCodes.keyS),
        ];
      case TargetOs.macos:
        return const [
          ShortcutPreset(id: 'copy', label: 'Copy', subtitle: '⌘C', modifiers: HidKeyCodes.modLGui, keyCode: HidKeyCodes.keyC),
          ShortcutPreset(id: 'paste', label: 'Paste', subtitle: '⌘V', modifiers: HidKeyCodes.modLGui, keyCode: HidKeyCodes.keyV),
          ShortcutPreset(id: 'cut', label: 'Cut', subtitle: '⌘X', modifiers: HidKeyCodes.modLGui, keyCode: HidKeyCodes.keyX),
          ShortcutPreset(id: 'undo', label: 'Undo', subtitle: '⌘Z', modifiers: HidKeyCodes.modLGui, keyCode: HidKeyCodes.keyZ),
          ShortcutPreset(id: 'redo', label: 'Redo', subtitle: '⌘⇧Z', modifiers: HidKeyCodes.modLGui | HidKeyCodes.modLShift, keyCode: HidKeyCodes.keyZ),
          ShortcutPreset(id: 'select_all', label: 'All', subtitle: '⌘A', modifiers: HidKeyCodes.modLGui, keyCode: HidKeyCodes.keyA),
          ShortcutPreset(id: 'switch_app', label: 'Switch', subtitle: '⌘Tab', modifiers: HidKeyCodes.modLGui, keyCode: HidKeyCodes.keyTab),
          ShortcutPreset(id: 'spotlight', label: 'Search', subtitle: '⌘Space', modifiers: HidKeyCodes.modLGui, keyCode: HidKeyCodes.keySpace),
          ShortcutPreset(id: 'close', label: 'Close', subtitle: '⌘W', modifiers: HidKeyCodes.modLGui, keyCode: HidKeyCodes.keyW),
          ShortcutPreset(id: 'quit', label: 'Quit', subtitle: '⌘Q', modifiers: HidKeyCodes.modLGui, keyCode: HidKeyCodes.keyQ),
          ShortcutPreset(id: 'lock', label: 'Lock', subtitle: '⌃⌘Q', modifiers: HidKeyCodes.modLCtrl | HidKeyCodes.modLGui, keyCode: HidKeyCodes.keyQ),
          ShortcutPreset(id: 'force_quit', label: 'Force Quit', subtitle: '⌘⌥Esc', modifiers: HidKeyCodes.modLGui | HidKeyCodes.modLAlt, keyCode: HidKeyCodes.keyEsc),
        ];
      case TargetOs.androidTv:
        return const [
          ShortcutPreset(id: 'select', label: 'OK', subtitle: 'Enter', modifiers: HidKeyCodes.modNone, keyCode: HidKeyCodes.keyEnter),
          ShortcutPreset(id: 'back', label: 'Back', subtitle: 'Esc', modifiers: HidKeyCodes.modNone, keyCode: HidKeyCodes.keyEsc),
          ShortcutPreset(id: 'space', label: 'Play/Pause', subtitle: 'Space', modifiers: HidKeyCodes.modNone, keyCode: HidKeyCodes.keySpace),
          ShortcutPreset(id: 'left', label: 'Left', subtitle: '←', modifiers: HidKeyCodes.modNone, keyCode: HidKeyCodes.keyLeft),
          ShortcutPreset(id: 'up', label: 'Up', subtitle: '↑', modifiers: HidKeyCodes.modNone, keyCode: HidKeyCodes.keyUp),
          ShortcutPreset(id: 'right', label: 'Right', subtitle: '→', modifiers: HidKeyCodes.modNone, keyCode: HidKeyCodes.keyRight),
          ShortcutPreset(id: 'down', label: 'Down', subtitle: '↓', modifiers: HidKeyCodes.modNone, keyCode: HidKeyCodes.keyDown),
          ShortcutPreset(id: 'del', label: 'Delete', subtitle: 'Bksp', modifiers: HidKeyCodes.modNone, keyCode: HidKeyCodes.keyBackspace),
          ShortcutPreset(id: 'tab', label: 'Next Item', subtitle: 'Tab', modifiers: HidKeyCodes.modNone, keyCode: HidKeyCodes.keyTab),
        ];
    }
  }
}

class TextRelayDiff {
  const TextRelayDiff({required this.backspaces, required this.insert});

  final int backspaces;
  final String insert;

  static TextRelayDiff compute(String previous, String next) {
    if (previous == next) return const TextRelayDiff(backspaces: 0, insert: '');
    var common = 0;
    final limit = math.min(previous.length, next.length);
    while (common < limit && previous.codeUnitAt(common) == next.codeUnitAt(common)) {
      common++;
    }
    return TextRelayDiff(
      backspaces: previous.length - common,
      insert: next.substring(common),
    );
  }
}

class PointerProcessor {
  double _accumX = 0;
  double _accumY = 0;
  double _smoothX = 0;
  double _smoothY = 0;
  double _accumScrollV = 0;
  double _accumScrollH = 0;

  void reset() {
    _accumX = 0;
    _accumY = 0;
    _smoothX = 0;
    _smoothY = 0;
    _accumScrollV = 0;
    _accumScrollH = 0;
  }

  (int, int) processMove(
    double rawDx,
    double rawDy, {
    required double sensitivity,
    bool precisionMode = false,
  }) {
    final mag = math.sqrt(rawDx * rawDx + rawDy * rawDy);
    final accel = 1.0 + (mag / 180.0).clamp(0.0, 1.0) * 0.55;
    final modeFactor = precisionMode ? 0.42 : 1.0;
    final gain = sensitivity * 0.85 * accel * modeFactor;

    final scaledX = rawDx * gain;
    final scaledY = rawDy * gain;

    final alpha = 0.28 * (1.0 - (mag / 180.0).clamp(0.0, 1.0) * 0.7);
    _smoothX = _smoothX * alpha + scaledX * (1.0 - alpha);
    _smoothY = _smoothY * alpha + scaledY * (1.0 - alpha);

    _accumX += _smoothX;
    _accumY += _smoothY;
    final outX = _accumX.truncate();
    final outY = _accumY.truncate();
    _accumX -= outX;
    _accumY -= outY;
    return (outX, outY);
  }

  (int, int) processScroll(
    double rawDx,
    double rawDy, {
    required double scrollSpeed,
  }) {
    final pxPerStep =
        (54.0 - ((scrollSpeed.clamp(0.5, 3.0) - 0.5) / 2.5) * 38.0).clamp(14.0, 54.0);
    _accumScrollV += rawDy / pxPerStep;
    _accumScrollH += rawDx / pxPerStep;

    final outV = _accumScrollV.truncate();
    final outH = _accumScrollH.truncate();
    _accumScrollV -= outV;
    _accumScrollH -= outH;
    return (outV, outH);
  }
}

class ConnectionStatus {
  const ConnectionStatus({
    this.type = 'idle',
    this.title = 'Idle',
    this.subtitle = 'Initializing Bluetooth HID',
    this.deviceName = '',
    this.deviceAddress = '',
    this.isConnected = false,
    this.isConnecting = false,
  });

  final String type;
  final String title;
  final String subtitle;
  final String deviceName;
  final String deviceAddress;
  final bool isConnected;
  final bool isConnecting;

  factory ConnectionStatus.fromMap(Map<Object?, Object?>? map) {
    if (map == null) return const ConnectionStatus();
    return ConnectionStatus(
      type: (map['type'] as String?) ?? 'idle',
      title: (map['title'] as String?) ?? 'Idle',
      subtitle: (map['subtitle'] as String?) ?? '',
      deviceName: (map['deviceName'] as String?) ?? '',
      deviceAddress: (map['deviceAddress'] as String?) ?? '',
      isConnected: (map['isConnected'] as bool?) ?? false,
      isConnecting: (map['isConnecting'] as bool?) ?? false,
    );
  }
}

class TargetDevice {
  const TargetDevice({
    required this.id,
    required this.name,
    required this.address,
    required this.kind,
    required this.isConnected,
    required this.subtitle,
  });

  final String id;
  final String name;
  final String address;
  final TransportKind kind;
  final bool isConnected;
  final String subtitle;

  factory TargetDevice.fromMap(Map<Object?, Object?> map) {
    return TargetDevice(
      id: (map['id'] as String?) ?? '',
      name: (map['name'] as String?) ?? 'Unknown Device',
      address: (map['address'] as String?) ?? '',
      kind: TransportKind.fromWire(map['kind'] as String?),
      isConnected: (map['isConnected'] as bool?) ?? false,
      subtitle: (map['subtitle'] as String?) ?? '',
    );
  }
}

class HidLedState {
  const HidLedState({
    this.numLock = false,
    this.capsLock = false,
    this.scrollLock = false,
  });

  final bool numLock;
  final bool capsLock;
  final bool scrollLock;

  factory HidLedState.fromMap(Map<Object?, Object?>? map) {
    if (map == null) return const HidLedState();
    return HidLedState(
      numLock: (map['numLock'] as bool?) ?? false,
      capsLock: (map['capsLock'] as bool?) ?? false,
      scrollLock: (map['scrollLock'] as bool?) ?? false,
    );
  }
}

class AirMouseStatus {
  const AirMouseStatus({
    this.supported = true,
    this.active = false,
    this.calibrating = false,
  });

  final bool supported;
  final bool active;
  final bool calibrating;

  factory AirMouseStatus.fromMap(Map<Object?, Object?>? map) {
    if (map == null) return const AirMouseStatus();
    return AirMouseStatus(
      supported: (map['supported'] as bool?) ?? true,
      active: (map['active'] as bool?) ?? false,
      calibrating: (map['calibrating'] as bool?) ?? false,
    );
  }
}

class AirDeckSettings {
  const AirDeckSettings({
    this.targetOs = TargetOs.windows,
    this.themeMode = AppThemeMode.midnight,
    this.accentColor = AppAccentColor.cyan,
    this.pointerSensitivity = 1.6,
    this.scrollSpeed = 1.2,
    this.airMouseSensitivity = 1.6,
    this.airMouseInvertY = false,
    this.naturalScroll = false,
    this.tapToClick = true,
    this.twoFingerRightClick = true,
    this.hapticFeedback = true,
    this.keepScreenAwake = true,
  });

  final TargetOs targetOs;
  final AppThemeMode themeMode;
  final AppAccentColor accentColor;
  final double pointerSensitivity;
  final double scrollSpeed;
  final double airMouseSensitivity;
  final bool airMouseInvertY;
  final bool naturalScroll;
  final bool tapToClick;
  final bool twoFingerRightClick;
  final bool hapticFeedback;
  final bool keepScreenAwake;

  AirDeckSettings copyWith({
    TargetOs? targetOs,
    AppThemeMode? themeMode,
    AppAccentColor? accentColor,
    double? pointerSensitivity,
    double? scrollSpeed,
    double? airMouseSensitivity,
    bool? airMouseInvertY,
    bool? naturalScroll,
    bool? tapToClick,
    bool? twoFingerRightClick,
    bool? hapticFeedback,
    bool? keepScreenAwake,
  }) {
    return AirDeckSettings(
      targetOs: targetOs ?? this.targetOs,
      themeMode: themeMode ?? this.themeMode,
      accentColor: accentColor ?? this.accentColor,
      pointerSensitivity: pointerSensitivity ?? this.pointerSensitivity,
      scrollSpeed: scrollSpeed ?? this.scrollSpeed,
      airMouseSensitivity: airMouseSensitivity ?? this.airMouseSensitivity,
      airMouseInvertY: airMouseInvertY ?? this.airMouseInvertY,
      naturalScroll: naturalScroll ?? this.naturalScroll,
      tapToClick: tapToClick ?? this.tapToClick,
      twoFingerRightClick: twoFingerRightClick ?? this.twoFingerRightClick,
      hapticFeedback: hapticFeedback ?? this.hapticFeedback,
      keepScreenAwake: keepScreenAwake ?? this.keepScreenAwake,
    );
  }

  Map<String, Object?> toMap() => {
        'targetOs': targetOs.wireName,
        'themeMode': themeMode.wireName,
        'accentColor': accentColor.wireName,
        'pointerSensitivity': pointerSensitivity,
        'scrollSpeed': scrollSpeed,
        'airMouseSensitivity': airMouseSensitivity,
        'airMouseInvertY': airMouseInvertY,
        'naturalScroll': naturalScroll,
        'tapToClick': tapToClick,
        'twoFingerRightClick': twoFingerRightClick,
        'hapticFeedback': hapticFeedback,
        'keepScreenAwake': keepScreenAwake,
      };

  factory AirDeckSettings.fromMap(Map<Object?, Object?>? map) {
    if (map == null) return const AirDeckSettings();
    return AirDeckSettings(
      targetOs: TargetOs.fromWire(map['targetOs'] as String?),
      themeMode: AppThemeMode.fromWire(map['themeMode'] as String?),
      accentColor: AppAccentColor.fromWire(map['accentColor'] as String?),
      pointerSensitivity: ((map['pointerSensitivity'] as num?) ?? 1.6).toDouble(),
      scrollSpeed: ((map['scrollSpeed'] as num?) ?? 1.2).toDouble(),
      airMouseSensitivity: ((map['airMouseSensitivity'] as num?) ?? 1.6).toDouble(),
      airMouseInvertY: (map['airMouseInvertY'] as bool?) ?? false,
      naturalScroll: (map['naturalScroll'] as bool?) ?? false,
      tapToClick: (map['tapToClick'] as bool?) ?? true,
      twoFingerRightClick: (map['twoFingerRightClick'] as bool?) ?? true,
      hapticFeedback: (map['hapticFeedback'] as bool?) ?? true,
      keepScreenAwake: (map['keepScreenAwake'] as bool?) ?? true,
    );
  }
}

class HidDiagnostics {
  const HidDiagnostics({
    this.btSupported = true,
    this.btEnabled = true,
    this.permissionsGranted = false,
    this.proxyConnected = false,
    this.hidRegistered = false,
    this.pairedCount = 0,
    this.hostConnected = false,
  });

  final bool btSupported;
  final bool btEnabled;
  final bool permissionsGranted;
  final bool proxyConnected;
  final bool hidRegistered;
  final int pairedCount;
  final bool hostConnected;

  factory HidDiagnostics.fromMap(Map<Object?, Object?>? map) {
    if (map == null) return const HidDiagnostics();
    return HidDiagnostics(
      btSupported: (map['btSupported'] as bool?) ?? true,
      btEnabled: (map['btEnabled'] as bool?) ?? true,
      permissionsGranted: (map['permissionsGranted'] as bool?) ?? false,
      proxyConnected: (map['proxyConnected'] as bool?) ?? false,
      hidRegistered: (map['hidRegistered'] as bool?) ?? false,
      pairedCount: (map['pairedCount'] as int?) ?? 0,
      hostConnected: (map['hostConnected'] as bool?) ?? false,
    );
  }
}

class AirDeckSnapshot {
  const AirDeckSnapshot({
    this.transportKind = TransportKind.bluetoothHid,
    this.connection = const ConnectionStatus(),
    this.targets = const [],
    this.leds = const HidLedState(),
    this.airMouse = const AirMouseStatus(),
    this.diagnostics = const HidDiagnostics(),
    this.settings = const AirDeckSettings(),
    this.appVersion = '2.0.0',
  });

  final TransportKind transportKind;
  final ConnectionStatus connection;
  final List<TargetDevice> targets;
  final HidLedState leds;
  final AirMouseStatus airMouse;
  final HidDiagnostics diagnostics;
  final AirDeckSettings settings;
  final String appVersion;

  factory AirDeckSnapshot.fromMap(Map<Object?, Object?> map) {
    final rawTargets = (map['targets'] as List<Object?>?) ?? const [];
    return AirDeckSnapshot(
      transportKind: TransportKind.fromWire(map['transportKind'] as String?),
      connection: ConnectionStatus.fromMap(map['connection'] as Map<Object?, Object?>?),
      targets: rawTargets
          .whereType<Map<Object?, Object?>>()
          .map(TargetDevice.fromMap)
          .toList(),
      leds: HidLedState.fromMap(map['leds'] as Map<Object?, Object?>?),
      airMouse: AirMouseStatus.fromMap(map['airMouse'] as Map<Object?, Object?>?),
      diagnostics: HidDiagnostics.fromMap(map['diagnostics'] as Map<Object?, Object?>?),
      settings: AirDeckSettings.fromMap(map['settings'] as Map<Object?, Object?>?),
      appVersion: (map['appVersion'] as String?) ?? '2.0.0',
    );
  }
}
