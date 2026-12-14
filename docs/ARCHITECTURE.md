# ZacOS Architecture

ZacOS uses an offline-first **MVVM + Repository** architecture in Jetpack Compose:

- `authentication/`: Credential Manager Google Sign-In, PBKDF2 3x3 Pattern lock, BiometricPrompt, Decoy PIN.
- `launcher/` & `workspace/`: Home shell, PackageManager App Drawer, 9 workspaces stored in Room.
- `windowmanager/`: Internal floating window coordinate engine, hibernation manager, 10 mini-apps, 2/3/4 split panes.
- `filemanager/`: Scoped storage / SAF file engine, search, ZIP tools, ISO-9660 / APK / PDF / Media inspectors.
- `linux/`: Non-root Debian ARM64 PRoot userspace manager, `LinuxSessionService`, `ProcessBuilder` shell.
- `virtualization/`: Separate ISO library and QEMU VM manager.
- `firewall/`: `ZacOsFirewallVpnService` (`VpnService` TUN loop + DNS NXDOMAIN filter).
- `security/`: `CryptoEngine` (Android Keystore AES-256-GCM + PBKDF2), Vault, Permissions Dashboard, USB monitor, Panic Lock.
- `capture/`: `CaptureForegroundService` (`MediaProjection`), `ZacOsCaptureTileService`, `FloatingCaptureBubble`, `ScreenshotEditorScreen`.
- `database/`: Room database (`zacos_core.db`), DataStore preferences, encrypted `.zacosbak` backup/restore.
