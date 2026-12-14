# ZacOS Build Instructions

## Debug APK
```bash
./gradlew assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

## Unit & Robolectric Tests
```bash
./gradlew :app:testDebugUnitTest
```

## Release Build
Provide `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables, then run:
```bash
./gradlew assembleRelease
```
