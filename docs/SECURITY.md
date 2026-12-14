# ZacOS Security Model

- **Cryptography**: Vault files use `AES/GCM/NoPadding` (256-bit) with keys generated inside `AndroidKeyStore` (`ZacOSVaultMasterKey`).
- **Pattern & Decoy Verification**: Never stores raw patterns or PINs. Uses 16-byte `SecureRandom` salts and `PBKDF2WithHmacSHA256` (120,000 iterations) with constant-time `MessageDigest.isEqual` checks.
- **Screen Protection**: Applies `WindowManager.LayoutParams.FLAG_SECURE` dynamically on Auth, Vault, Security Dashboard, and Backup/Restore screens.
- **Encrypted Backups**: `.zacosbak` exports use passphrase-derived PBKDF2 + AES-GCM and explicitly exclude pattern hashes, decoy hashes, OAuth credentials, and Keystore keys.
- **Platform Boundaries**:
  - App pattern lock secures ZacOS itself and is not a replacement for the Android OS lockscreen.
  - Local `VpnService` runs purely on-device with no remote proxy servers.
  - Non-rooted Android prevents blocking system ADB/MTP globally or universally revoking third-party app permissions.
