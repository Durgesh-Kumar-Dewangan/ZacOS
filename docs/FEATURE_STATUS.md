# ZacOS Feature Implementation Status

| Feature Area | Status | Notes / Platform Boundaries |
|---|---|---|
| Google OAuth (Credential Manager) | Implemented | Uses `GetGoogleIdOption` / `GetSignInWithGoogleOption`; requires `GOOGLE_WEB_CLIENT_ID` in Secrets, with explicit offline profile option when unconfigured. |
| 3x3 Pattern Lock + Biometrics + Decoy | Implemented | PBKDF2 salted verifier, lockout delay, `BiometricPrompt`, decoy PIN, account-verified recovery. |
| ZacOS Home Launcher & App Drawer | Implemented | Real `HOME` intent filter, `PackageManager` installed apps, `FLAG_ACTIVITY_LAUNCH_ADJACENT` split launch. |
| Multi-Workspace System (9 presets + CRUD) | Implemented | Room-persisted workspaces, snapshots, accent/wallpaper customization, clear distinction from Android Work Profiles. |
| Floating Window Manager & 10 Mini-Apps | Implemented | Draggable/resizable windows, snap L/R/T/B, cascade, grid, 2/3/4 split panes, hibernation limit, all 10 mini-apps. |
| ZacOS Explorer & Dual-Pane Browser | Implemented | Multi-tab, dual-pane, SAF import, ZIP create/extract, Zip-Slip protection, SHA-256/MD5, duplicate scan, PDF/Image/Text/APK/ISO inspection. |
| Encrypted AES-GCM Vault & Panic Lock | Implemented | Android Keystore AES-256-GCM, `FLAG_SECURE`, USB receiver, Panic Lock window/clipboard/session teardown. |
| Local VpnService Firewall | Implemented | Real `VpnService` TUN loop, per-app routing, IPv4/UDP DNS NXDOMAIN blocking, connection logs. |
| Capture Studio & Editor | Implemented | Internal Compose capture + `MediaProjection` service, pause/resume recording, Quick Settings tile, movable bubble, full annotation editor. |
| Debian ARM64 Userspace | Partial (Engine Dependent) | Full installer wizard, persistent `HOME`, and local `/system/bin/sh` execution implemented; full Debian `apt` / XFCE requires bundling/installing ARM64 `libproot.so` + Debian rootfs tarball. |
| ZacOS Virtual Machine (QEMU) | Partial (Engine Dependent) | Real ISO-9660 metadata parser, sparse virtual disk creation, and QEMU process launcher implemented; guest execution requires bundling `libqemu-system-*.so` native binaries (no KVM on non-rooted Android 10). |
