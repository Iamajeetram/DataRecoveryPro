# How to Build the Installable APK (1-Minute Guide)

1. Extract `DataRecovery_Pro_Android_Project.zip` on your Windows/Mac/Linux PC.
2. Open **Android Studio** (Ladybug or newer) and click **Open** → select the `DataRecovery_Pro_Android` folder.
3. Wait for Gradle Sync to finish (downloads Jetpack Compose Material 3 & `libaums` USB OTG library automatically).
4. In the top menu, click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. Your installable APK will be generated at:
   `app/build/outputs/apk/debug/app-debug.apk`
6. Copy `app-debug.apk` to your Android phone/tablet and install it!
