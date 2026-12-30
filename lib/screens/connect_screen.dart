import 'package:material_ui/material_ui.dart';

import '../models/airdeck_models.dart';
import '../services/hid_bridge.dart';
import '../theme/airdeck_theme.dart';

class ConnectScreen extends StatelessWidget {
  const ConnectScreen({
    super.key,
    required this.controller,
  });

  final AirDeckController controller;

  @override
  Widget build(BuildContext context) {
    final p = AirDeckPaletteScope.of(context);
    final snap = controller.snapshot;
    final activeKind = snap.transportKind;
    final status = snap.connection;
    final os = snap.settings.targetOs;

    return SingleChildScrollView(
      padding: const EdgeInsets.fromLTRB(14, 12, 14, 16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Text(
            'CONNECTION',
            style: TextStyle(
              color: p.textMuted,
              fontSize: 11,
              fontWeight: FontWeight.w600,
              letterSpacing: 0.8,
            ),
          ),
          const SizedBox(height: 8),
          Row(
            children: [
              Expanded(
                child: _TransportCard(
                  title: 'Bluetooth HID',
                  subtitle: 'Direct pairing',
                  badge: 'ACTIVE',
                  icon: Icons.bluetooth_rounded,
                  selected: activeKind == TransportKind.bluetoothHid,
                  badgeColor: p.success,
                  palette: p,
                  onTap: () => controller.selectTransport(TransportKind.bluetoothHid),
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: _TransportCard(
                  title: 'Wi-Fi Hotspot',
                  subtitle: 'Requires PC receiver',
                  badge: 'PLANNED',
                  icon: Icons.wifi_rounded,
                  selected: activeKind == TransportKind.wifiHotspot,
                  badgeColor: p.warning,
                  palette: p,
                  onTap: () => controller.selectTransport(TransportKind.wifiHotspot),
                ),
              ),
            ],
          ),
          const SizedBox(height: 14),
          if (activeKind == TransportKind.wifiHotspot)
            Container(
              padding: const EdgeInsets.all(18),
              decoration: BoxDecoration(
                color: p.surface,
                borderRadius: BorderRadius.circular(20),
                border: Border.all(color: p.border),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Icon(Icons.info_outline_rounded, color: p.warning),
                      const SizedBox(width: 10),
                      Text(
                        'Wi-Fi Hotspot Mode',
                        style: TextStyle(
                          color: p.textPrimary,
                          fontSize: 16,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 10),
                  Text(
                    'Windows and macOS require a companion receiver running on the PC for Wi-Fi input. Use Bluetooth HID for zero-setup control.',
                    style: TextStyle(color: p.textSecondary, fontSize: 14, height: 1.4),
                  ),
                  const SizedBox(height: 12),
                  FilledButton.icon(
                    onPressed: () => controller.selectTransport(TransportKind.bluetoothHid),
                    style: FilledButton.styleFrom(
                      backgroundColor: p.primary,
                      foregroundColor: p.onPrimary,
                      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                    ),
                    icon: const Icon(Icons.bluetooth_rounded, size: 16),
                    label: const Text('Switch to Bluetooth HID'),
                  ),
                ],
              ),
            )
          else ...[
            _StatusCard(
              status: status,
              palette: p,
              onRequestPermissions: controller.requestPermissions,
              onOpenSettings: controller.openBluetoothSettings,
              onRetry: controller.refreshAndRetry,
              onDisconnect: controller.disconnect,
            ),
            const SizedBox(height: 12),
            Row(
              children: [
                Expanded(
                  child: SizedBox(
                    height: 46,
                    child: FilledButton.icon(
                      onPressed: controller.makeDiscoverable,
                      style: FilledButton.styleFrom(
                        backgroundColor: p.primary,
                        foregroundColor: p.onPrimary,
                        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                      ),
                      icon: const Icon(Icons.visibility_rounded, size: 18),
                      label: const Text(
                        'Make Discoverable',
                        style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600),
                      ),
                    ),
                  ),
                ),
                const SizedBox(width: 10),
                SizedBox(
                  height: 46,
                  child: OutlinedButton(
                    onPressed: controller.openBluetoothSettings,
                    style: OutlinedButton.styleFrom(
                      side: BorderSide(color: p.border),
                      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                    ),
                    child: Icon(Icons.settings_bluetooth_rounded, color: p.textPrimary, size: 20),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 14),
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text(
                  'PAIRED DEVICES',
                  style: TextStyle(
                    color: p.textMuted,
                    fontSize: 11,
                    fontWeight: FontWeight.w600,
                    letterSpacing: 0.8,
                  ),
                ),
                IconButton(
                  onPressed: controller.refreshTargets,
                  icon: Icon(Icons.refresh_rounded, color: p.textSecondary, size: 18),
                  tooltip: 'Refresh paired devices',
                  visualDensity: VisualDensity.compact,
                ),
              ],
            ),
            if (snap.targets.isEmpty)
              Container(
                padding: const EdgeInsets.all(18),
                decoration: BoxDecoration(
                  color: p.surface,
                  borderRadius: BorderRadius.circular(18),
                  border: Border.all(color: p.border),
                ),
                child: Text(
                  'No paired devices found. Tap "Make Discoverable" above, then pair this phone from your PC or TV Bluetooth settings.',
                  style: TextStyle(color: p.textSecondary, fontSize: 14, height: 1.4),
                ),
              )
            else
              Column(
                children: [
                  for (var i = 0; i < snap.targets.length; i++) ...[
                    if (i > 0) const SizedBox(height: 8),
                    _DeviceRow(
                      target: snap.targets[i],
                      isConnecting: status.isConnecting && status.deviceName == snap.targets[i].name,
                      palette: p,
                      onTap: () {
                        if (snap.targets[i].isConnected) {
                          controller.disconnect();
                        } else {
                          controller.connect(snap.targets[i]);
                        }
                      },
                    ),
                  ],
                ],
              ),
            const SizedBox(height: 14),
            Container(
              padding: const EdgeInsets.all(16),
              decoration: BoxDecoration(
                color: p.surface,
                borderRadius: BorderRadius.circular(20),
                border: Border.all(color: p.border),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'Pairing on ${os.displayName}',
                    style: TextStyle(
                      color: p.textPrimary,
                      fontSize: 15,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                  const SizedBox(height: 8),
                  for (final step in _setupSteps(os)) ...[
                    Text(
                      step,
                      style: TextStyle(color: p.textSecondary, fontSize: 13, height: 1.45),
                    ),
                    const SizedBox(height: 4),
                  ],
                ],
              ),
            ),
            const SizedBox(height: 14),
            _SetupDoctorCard(
              diagnostics: snap.diagnostics,
              palette: p,
              onFixPermissions: controller.requestPermissions,
              onOpenBtSettings: controller.openBluetoothSettings,
              onReregisterHid: controller.refreshAndRetry,
            ),
          ],
        ],
      ),
    );
  }

  List<String> _setupSteps(TargetOs os) {
    switch (os) {
      case TargetOs.windows:
        return const [
          '1. Tap "Make Discoverable" above.',
          '2. On Windows, open Settings → Bluetooth & devices → Add device → Bluetooth.',
          '3. Select your phone and confirm the pairing PIN.',
          '4. If a previously paired laptop stops connecting, remove it in Bluetooth settings and pair again.',
        ];
      case TargetOs.macos:
        return const [
          '1. Tap "Make Discoverable" above.',
          '2. On macOS, open System Settings → Bluetooth.',
          '3. Click Connect next to your phone and confirm the code.',
          '4. Return to Trackpad or Air / TV to control your Mac.',
        ];
      case TargetOs.androidTv:
        return const [
          '1. Tap "Make Discoverable" above.',
          '2. On Android TV / Google TV, open Settings → Remotes & Accessories → Pair accessory.',
          '3. Select your phone and confirm the pairing prompt.',
          '4. Open the Air / TV tab to steer with the gyro pointer, D-Pad, Back, Home & Volume.',
        ];
    }
  }
}

class _TransportCard extends StatelessWidget {
  const _TransportCard({
    required this.title,
    required this.subtitle,
    required this.badge,
    required this.icon,
    required this.selected,
    required this.badgeColor,
    required this.palette,
    required this.onTap,
  });

  final String title;
  final String subtitle;
  final String badge;
  final IconData icon;
  final bool selected;
  final Color badgeColor;
  final AirDeckPalette palette;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.all(14),
        decoration: BoxDecoration(
          color: selected ? palette.primaryContainer : palette.surface,
          borderRadius: BorderRadius.circular(18),
          border: Border.all(color: selected ? palette.primary : palette.border),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Icon(icon, size: 22, color: selected ? palette.primary : palette.textSecondary),
                Text(
                  badge,
                  style: TextStyle(
                    color: badgeColor,
                    fontSize: 9,
                    fontWeight: FontWeight.w700,
                    letterSpacing: 0.5,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 8),
            Text(
              title,
              style: TextStyle(
                color: palette.textPrimary,
                fontSize: 14,
                fontWeight: FontWeight.w600,
              ),
            ),
            const SizedBox(height: 2),
            Text(
              subtitle,
              style: TextStyle(color: palette.textMuted, fontSize: 11),
            ),
          ],
        ),
      ),
    );
  }
}

class _StatusCard extends StatelessWidget {
  const _StatusCard({
    required this.status,
    required this.palette,
    required this.onRequestPermissions,
    required this.onOpenSettings,
    required this.onRetry,
    required this.onDisconnect,
  });

  final ConnectionStatus status;
  final AirDeckPalette palette;
  final VoidCallback onRequestPermissions;
  final VoidCallback onOpenSettings;
  final VoidCallback onRetry;
  final VoidCallback onDisconnect;

  @override
  Widget build(BuildContext context) {
    final dotColor = switch (status.type) {
      'connected' => palette.success,
      'connecting' || 'initializing' || 'permission' => palette.warning,
      'error' || 'unavailable' => palette.danger,
      'ready' => palette.primary,
      _ => palette.textMuted,
    };

    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: palette.surface,
        borderRadius: BorderRadius.circular(20),
        border: Border.all(color: palette.border),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                width: 10,
                height: 10,
                decoration: BoxDecoration(color: dotColor, shape: BoxShape.circle),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      status.title,
                      style: TextStyle(
                        color: palette.textPrimary,
                        fontSize: 15,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                    const SizedBox(height: 2),
                    Text(
                      status.subtitle,
                      style: TextStyle(color: palette.textSecondary, fontSize: 13),
                    ),
                  ],
                ),
              ),
              if (status.isConnected)
                IconButton(
                  onPressed: onDisconnect,
                  icon: Icon(Icons.link_off_rounded, color: palette.danger),
                  tooltip: 'Disconnect',
                ),
            ],
          ),
          if (status.type == 'permission') ...[
            const SizedBox(height: 10),
            FilledButton(
              onPressed: onRequestPermissions,
              style: FilledButton.styleFrom(
                backgroundColor: palette.primary,
                foregroundColor: palette.onPrimary,
                shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
              ),
              child: const Text('Grant Bluetooth Permission'),
            ),
          ] else if (status.type == 'unavailable' || status.type == 'error') ...[
            const SizedBox(height: 10),
            Wrap(
              spacing: 8,
              runSpacing: 8,
              children: [
                if (status.type == 'error')
                  FilledButton.icon(
                    onPressed: onRetry,
                    style: FilledButton.styleFrom(
                      backgroundColor: palette.primary,
                      foregroundColor: palette.onPrimary,
                      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                    ),
                    icon: const Icon(Icons.refresh_rounded, size: 16),
                    label: const Text('Retry'),
                  ),
                OutlinedButton(
                  onPressed: onOpenSettings,
                  style: OutlinedButton.styleFrom(
                    side: BorderSide(color: palette.border),
                    shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                  ),
                  child: Text('Open Bluetooth Settings', style: TextStyle(color: palette.textPrimary)),
                ),
              ],
            ),
          ],
        ],
      ),
    );
  }
}

class _DeviceRow extends StatelessWidget {
  const _DeviceRow({
    required this.target,
    required this.isConnecting,
    required this.palette,
    required this.onTap,
  });

  final TargetDevice target;
  final bool isConnecting;
  final AirDeckPalette palette;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
        decoration: BoxDecoration(
          color: target.isConnected ? palette.primaryContainer : palette.surface,
          borderRadius: BorderRadius.circular(16),
          border: Border.all(color: target.isConnected ? palette.primary : palette.border),
        ),
        child: Row(
          children: [
            Icon(
              Icons.computer_rounded,
              size: 24,
              color: target.isConnected ? palette.primary : palette.textSecondary,
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    target.name,
                    style: TextStyle(
                      color: palette.textPrimary,
                      fontSize: 14,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                  Text(
                    target.subtitle,
                    style: TextStyle(
                      color: target.isConnected ? palette.primary : palette.textMuted,
                      fontSize: 12,
                    ),
                  ),
                ],
              ),
            ),
            if (isConnecting)
              SizedBox(
                width: 20,
                height: 20,
                child: CircularProgressIndicator(strokeWidth: 2, color: palette.primary),
              )
            else if (target.isConnected)
              Icon(Icons.check_circle_rounded, color: palette.success, size: 22)
            else
              Text(
                'Connect',
                style: TextStyle(
                  color: palette.primary,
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

class _SetupDoctorCard extends StatelessWidget {
  const _SetupDoctorCard({
    required this.diagnostics,
    required this.palette,
    required this.onFixPermissions,
    required this.onOpenBtSettings,
    required this.onReregisterHid,
  });

  final HidDiagnostics diagnostics;
  final AirDeckPalette palette;
  final VoidCallback onFixPermissions;
  final VoidCallback onOpenBtSettings;
  final VoidCallback onReregisterHid;

  @override
  Widget build(BuildContext context) {
    final p = palette;
    final allReady = diagnostics.btSupported &&
        diagnostics.btEnabled &&
        diagnostics.permissionsGranted &&
        diagnostics.proxyConnected &&
        diagnostics.hidRegistered;

    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: p.surface,
        borderRadius: BorderRadius.circular(20),
        border: Border.all(color: p.border),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                'SETUP DOCTOR',
                style: TextStyle(
                  color: p.textMuted,
                  fontSize: 11,
                  fontWeight: FontWeight.w600,
                  letterSpacing: 0.8,
                ),
              ),
              Text(
                allReady ? 'ALL CHECKS OK' : 'ACTION NEEDED',
                style: TextStyle(
                  color: allReady ? p.success : p.warning,
                  fontSize: 10,
                  fontWeight: FontWeight.w700,
                ),
              ),
            ],
          ),
          const SizedBox(height: 10),
          _DiagRow('Bluetooth Adapter', diagnostics.btEnabled ? 'On' : 'Off', diagnostics.btEnabled, p),
          _DiagRow('Nearby Devices Permission', diagnostics.permissionsGranted ? 'Granted' : 'Missing', diagnostics.permissionsGranted, p),
          _DiagRow('HID Device Proxy', diagnostics.proxyConnected ? 'Connected' : 'Pending', diagnostics.proxyConnected, p),
          _DiagRow('HID Profile Registered', diagnostics.hidRegistered ? 'Active' : 'Not registered', diagnostics.hidRegistered, p),
          _DiagRow('Host Link', diagnostics.hostConnected ? 'Connected' : 'Idle', diagnostics.hostConnected, p),
          if (!diagnostics.permissionsGranted || !diagnostics.btEnabled || !diagnostics.hidRegistered) ...[
            const SizedBox(height: 10),
            Wrap(
              spacing: 8,
              runSpacing: 8,
              children: [
                if (!diagnostics.permissionsGranted)
                  FilledButton(
                    onPressed: onFixPermissions,
                    style: FilledButton.styleFrom(
                      backgroundColor: p.primary,
                      foregroundColor: p.onPrimary,
                      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
                    ),
                    child: const Text('Grant Permissions'),
                  )
                else if (!diagnostics.btEnabled)
                  OutlinedButton(
                    onPressed: onOpenBtSettings,
                    style: OutlinedButton.styleFrom(
                      side: BorderSide(color: p.border),
                      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
                    ),
                    child: Text('Enable Bluetooth', style: TextStyle(color: p.textPrimary)),
                  )
                else
                  OutlinedButton(
                    onPressed: onReregisterHid,
                    style: OutlinedButton.styleFrom(
                      side: BorderSide(color: p.border),
                      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
                    ),
                    child: Text('Re-register HID', style: TextStyle(color: p.textPrimary)),
                  ),
              ],
            ),
          ],
        ],
      ),
    );
  }
}

class _DiagRow extends StatelessWidget {
  const _DiagRow(this.label, this.value, this.ok, this.palette);

  final String label;
  final String value;
  final bool ok;
  final AirDeckPalette palette;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 4),
      child: Row(
        children: [
          Icon(
            ok ? Icons.check_circle_rounded : Icons.radio_button_unchecked_rounded,
            size: 16,
            color: ok ? palette.success : palette.textMuted,
          ),
          const SizedBox(width: 8),
          Expanded(
            child: Text(
              label,
              style: TextStyle(color: palette.textSecondary, fontSize: 13),
            ),
          ),
          Text(
            value,
            style: TextStyle(
              color: ok ? palette.textPrimary : palette.warning,
              fontSize: 12,
              fontWeight: FontWeight.w600,
            ),
          ),
        ],
      ),
    );
  }
}
