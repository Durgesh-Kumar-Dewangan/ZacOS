# ZacOS Installation & OAuth Configuration

## 1. Prerequisites
- Android 7.0+ (API 24+); tested target profile: Xiaomi Mi A2, Android 10 (API 29, ARM64).
- JDK 17+ and Android SDK (API 36 compileSdk).

## 2. Google OAuth Configuration (Credential Manager)
1. Open Google Cloud Console -> APIs & Services -> Credentials.
2. Create an **OAuth 2.0 Client ID** of type **Web application** (this is your `GOOGLE_WEB_CLIENT_ID`).
3. Also register an **Android** OAuth 2.0 Client ID matching package `com.aistudio.zacos.kxmpzq` and your signing SHA-1 fingerprint.
4. Set `GOOGLE_WEB_CLIENT_ID` in the AI Studio **Secrets panel** (or `.env` locally; never commit `.env`).
5. Rebuild the APK so `BuildConfig.GOOGLE_WEB_CLIENT_ID` is injected via the Secrets Gradle Plugin.

## 3. Setting ZacOS as Default Launcher
- Open **ZacOS Settings -> Set ZacOS as Default Home Launcher** (or Android Settings -> Apps -> Default apps -> Home app -> ZacOS).
