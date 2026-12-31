# CarVolf customer app

The app for car owners: sign in with a mobile number and one-time code, add a car, choose a garage, request a service and follow the booking. Kotlin Multiplatform with Compose Multiplatform; Android now, iOS later.

**It runs on sample data.** There is no server yet. Nothing is sent anywhere (the app has no internet permission), and everything resets when the app closes.

| Folder | Holds |
|---|---|
| `shared` | Models, validation, booking rules, the repository interfaces and the sample data. No UI |
| `composeApp` | Design tokens, `Cv*` components, screens and view models |
| `androidApp` | `MainActivity`, the splash, the launcher icon and the application ID |
| `design`, `docs` | The approved pictures, the logo, the owner's decisions and the plan |

## Build

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew :shared:testAndroidHostTest :composeApp:testAndroidHostTest :androidApp:assembleDebug :composeApp:compileKotlinIosSimulatorArm64
```

The APK is `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

## Try it

- Any 6-digit code signs in. `98290 12345` is a customer with a car and appointments; any other valid number is a new customer.
- Open an appointment to answer for the garage: confirm, change the time, decline, check in or mark a no show.
- Account, Sample Data, Make loading fail shows the error screens.
- Sample garages: Shree Auto Care shows prices, Rajasthan Motors hides them, Balaji Motor Works has no service list.

These controls are in debug builds only. A release build refuses to start until the sample data is replaced.

## Connecting the API

Implement the four interfaces in `shared/.../data/Repositories.kt`, throw only `DataException`, and give `CarVolfApplication` that module instead of `sampleDataModule`. Screens do not change. Add the `INTERNET` permission then.
