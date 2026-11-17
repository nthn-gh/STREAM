# Build and install STREAM Android

Set `SUPABASE_URL=https://bxunyqjcjpfarjcywmlx.supabase.co` and `SUPABASE_ANON_KEY` to the matching v2 public anon key in the Android project’s `local.properties`. Keep the existing `sdk.dir` entry. Gradle reads these values into `BuildConfig` when it builds the app.

With JDK 21, the Android SDK, and Gradle dependencies already installed, build a debug APK from the Android project root:

```powershell
.\gradlew.bat --offline clean assembleDebug
```

The APK is at `app/build/outputs/apk/debug/app-debug.apk`. Enable USB debugging on the phone, connect it by USB, and accept the phone’s debugging prompt. From the project root, run:

```powershell
adb devices
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
```

`adb devices` should list the phone as `device`. If ADB reports a signing mismatch, uninstalling the previous app will allow the debug APK to install and will erase the app’s local data. If an in-place update succeeds but the app still has the previous project’s sign-in state, sign out and sign back in with a v2 account.
