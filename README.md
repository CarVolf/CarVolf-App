# CarVolf customer app

The app for car owners: sign in with Google or an emailed code, add a car, choose a garage, request a service and follow the booking. Kotlin Multiplatform with Compose Multiplatform; Android now, iOS later.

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

The API needs Google and email sign-in, which is on API-CarVolf's branch `Sufiyan/customer-email-google-signin-bd0305` and not on its `main` yet. An older API asks for a mobile number and refuses this app.

Remove the line and build again to go back to sample data. Plain HTTP works in debug builds only, and only to those two addresses.

The API is off unless it runs with `CUSTOMER_API_ENABLED=true`. In development it writes each sign-in email to `.emails/` instead of sending it. A garage appears only when its Online Bookings are on, CarVolf turned on `appointments` for it, and it has an active branch; its services need `job_services`.

## Google sign-in

On sample data the button signs in a made-up customer and never asks Google. On an API it needs the owner's client IDs; without one the button is hidden and email still works.

1. In Google Cloud, set up the Google Auth Platform and create a **Web** client. The app and the API both use its ID.
2. Create an **Android** client for `com.carvolf.carvolfapp.debug` with the debug key's SHA-1 (`./gradlew :androidApp:signingReport`), and later one for `com.carvolf.carvolfapp` with the Play signing key's.
3. Debug: `carvolf.googleWebClientId=…apps.googleusercontent.com` in `local.properties`. Release: `liveGoogleWebClientId` in `androidApp/build.gradle.kts`.

If the chooser closes by itself, the Android client's package name or SHA-1 is usually wrong.

## Try the sample data

- Any 6-digit code signs in. `ramesh@example.com` is a customer with a car and appointments. Any other email is a new customer; sign out and in again with it and nothing is asked twice.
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
