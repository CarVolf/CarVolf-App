# CarVolf customer app

The app for car owners: sign in with a mobile number and one-time code, add a car, choose a garage, request a service and follow the booking. Kotlin Multiplatform with Compose Multiplatform; Android now, iOS later.

It runs on made-up sample data or on CarVolf's customer API (`/api/customer/v1` in API-CarVolf). See [Which data](#which-data). Nothing is live yet.

| Folder | Holds |
|---|---|
| `shared` | Models, validation, booking rules, the repository interfaces, the API client and the sample data. No UI |
| `composeApp` | Design tokens, `Cv*` components, screens and view models |
| `androidApp` | `MainActivity`, the splash, the launcher icon, the application ID, the encrypted token and the choice of data |
| `design`, `docs` | The approved pictures, the logo, the owner's decisions and the plan |

## Build

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew :shared:testAndroidHostTest :composeApp:testAndroidHostTest :androidApp:assembleDebug :composeApp:compileKotlinIosSimulatorArm64
```

The APK is `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

## Which data

| Build | Setting | Data |
|---|---|---|
| Debug | nothing | Sample data, with its notes and controls. Nothing is sent anywhere, and everything resets when the app closes |
| Debug | `carvolf.customerApiBaseUrl` in `local.properties` | That API |
| Release | `liveCustomerApi` in `androidApp/build.gradle.kts` | The live API. Until the owner confirms its address, building a release stops with a message |

`local.properties` is in the project root and is never committed. For an API running on your computer:

```properties
# The emulator
carvolf.customerApiBaseUrl=http://10.0.2.2:6003
# A phone on USB, after: adb reverse tcp:6003 tcp:6003
carvolf.customerApiBaseUrl=http://localhost:6003
```

Remove the line and build again to go back to sample data. Plain HTTP works in debug builds only, and only to those two addresses.

The API is off unless it runs with `CUSTOMER_API_ENABLED=true`. In development it prints each sign-in code in its console. A garage appears only when its Online Bookings are on, CarVolf turned on `appointments` for it, and it has an active branch; its services need `job_services`.

## Try the sample data

- Any 6-digit code signs in. `98290 12345` is a customer with a car and appointments; any other valid number is a new customer.
- Open an appointment to answer for the garage: confirm, change the time, decline, cancel, check in or mark a no show.
- Account, Sample Data, Make loading fail shows the error screens.
- Sample garages: Shree Auto Care shows prices, Rajasthan Motors hides them, Balaji Motor Works has no service list, Marwar Car Care in Jodhpur has three branches.

## How the API client works

`ApiBackend` in `shared/.../api` implements the interfaces in `shared/.../data/Repositories.kt`; screens don't know which data they show.

- The token is encrypted with a key in the Android Keystore and left out of backups. A 401 clears it and returns to Sign In.
- A booking sent again after no answer carries the same `Idempotency-Key`, so it can't book twice.
- Screens load again when the customer returns to the app, and an open active appointment every 30 seconds.
- The consent wording and version are in `Consent.kt`, the same as the website's `lib/consent.ts`. Change both together.

`CustomerApiJourneyTest` runs the whole journey against a local API. It is skipped unless its two environment variables are set; its comment says which.
