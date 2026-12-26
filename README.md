# ResQ

ResQ is an Android personal-safety app (Kotlin + Jetpack Compose). When Protection Mode is on, it monitors for a possible crash, shows a confirmation countdown, and can alert your saved emergency contacts if you don't cancel.

## Features
- **Protection Mode** — start/stop safety monitoring with a persistent foreground notification.
- **Emergency contacts** — save and manage contacts ResQ can reach.
- **Incident history** — review past crash-alert outcomes on device.
- **Permissions & settings** — view permission status (notifications, location, SMS, phone) and manage app settings.
- **Account** — login/register flow with a local session.

## Tech
- Kotlin, Jetpack Compose, Material 3
- Hilt (DI), Room (local database), DataStore, Retrofit/OkHttp
- Min SDK 23, Target/Compile SDK 35

## Build
1. Open the project in Android Studio.
2. Ensure `local.properties` points to your Android SDK (`sdk.dir=...`).
3. Build a debug APK:

```powershell
.\gradlew.bat :app:assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Tests

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

## Notes
- Package/application ID: `com.sentinel` (internal identifier; display name is **ResQ**).
- Some features (SMS/location/calls/notifications) depend on granted permissions and device capabilities.

## License
See [LICENSE](LICENSE).
