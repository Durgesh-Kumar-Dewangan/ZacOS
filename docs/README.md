# ZacOS

**Tagline:** *"Your Android. Your Workspaces. Your Operating Environment."*

ZacOS is a native Android application built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, Android Keystore, Storage Access Framework, Android VpnService, and MediaProjection.

## Core Modules
- **Authentication & App Security**: Google OAuth via Android Credential Manager, 3x3 PBKDF2-salted pattern lock, exponential lockout, optional `BiometricPrompt`, decoy workspace PIN, and account recovery.
- **ZacOS Home Launcher & Multi-Workspace System**: Android `HOME` launcher intent support, 9 customizable workspaces (`Personal`, `Work`, `Environment`, `Sandbox 01`, `Sandbox 02`, `Pipeline 01`, `Development`, `Focus`, `Debian Lab`), app drawer with real installed Android apps + adjacent multi-window launch.
- **Floating Window Manager & 10 Mini-Apps**: Draggable/resizable windows, snap L/R/T/B, cascade, grid, 2/3/4 split panes, hibernation guardrails, and saved layout snapshots.
- **ZacOS Explorer**: Multi-tab & dual-pane file manager with scoped storage/SAF, search, duplicate detection, ZIP create/extract, SHA-256/MD5 checksums, PDF/Image/Text/Code/APK/ISO inspection.
- **Debian ARM64 & ZacOS VM**: Non-root PRoot Debian userspace wizard/shell/desktop and separate QEMU ISO Virtual Machine manager with ISO-9660 compatibility checks.
- **ZacOS Firewall & AES-256-GCM Vault**: Local `VpnService` packet/DNS filter and Android Keystore encrypted file vault + Panic Lock.
- **Capture Studio**: Buttonless gesture/bubble screenshots, `MediaProjection` screen recording with pause/resume, and full annotation editor.
