# Rules for this project

The CarVolf customer app. Read `docs/decisions.md` first: it wins over everything else, then the Figma design it links to, then `docs/plan.md`. The pictures in `design/` are the old look, kept as a record. The pnpm, Next.js and docs-export rules in the parent folder are for other projects.

## Fixed

- Name **CarVolf**, application ID `com.carvolf.carvolfapp` (debug adds `.debug`). The owner chose both. Never change them; the ID is set only in `androidApp/build.gradle.kts`.
- One launcher `MainActivity` with the `Theme.SplashScreen` starting theme, calling `installSplashScreen()` before `super.onCreate()`. Never add a splash activity.
- Never edit the sibling projects from here.
- Ask the owner before creating a GitHub repository, pushing, publishing, or making a release key. No secrets or real customer data in the repository.

## Before calling a change done

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew :shared:testAndroidHostTest :composeApp:testAndroidHostTest :androidApp:assembleDebug :composeApp:compileKotlinIosSimulatorArm64
```

Then look at it on a phone. Rules and logic go in `shared`, with tests.

## Design

- Screens use `Cv*` components and tokens only (`composeApp/.../design`). No hex colours, `dp` or `sp` in a screen.
- `#FFD600` is a fill with near-black on it: never text, a link or a thin icon on a light background.
- Buttons, chips and time choices are pills. Fields and search have 8dp corners. Cards have 16dp corners.
- Links, the back arrow and the field being typed in are blue (`CvColors.accent`). Section titles are slate.
- Figma's grey-blue, green and red are too faint to read on white: use the darker ones in `CvColors`.
- `CvPlate` is the only way to show a registration number as a plate, `BrandLogo` the only way to show the logo. The colour logo appears only on the launcher icon (`ic_launcher_foreground.xml`, from `design/app-icon.svg`), inside the Sign In photo (`CvSignInPhoto`), in the launch intro (`SplashIntro`) and while a page loads (`CvLogoLoader`, through `CvLoading`).
- `BrandArt.kt` and `splash_car.xml` are generated: change the SVGs in `design/` and run `node design/tools/brand-art.js`.
- One yellow button per screen. Chosen chips, days, times, fuel and the current tab are yellow with near-black text.
- Light only: no dark design is approved.
- Icons are Lucide, in `CvIcons`. The one exception is the G in `CvGoogleButton`, which follows Google's own rules.

## Words

Title Case for labels and buttons, sentence case for messages. Plain and specific. No emoji, no exclamation marks. ₹3,499 and 2 Jan 2027.

## Behaviour

- A booking is a request; only the garage confirms it. Status changes go through `AppointmentStatus.canBecome`.
- The cancel reason is picked from a list with Other, never typed.
- Show a price only through `Garage.visiblePrice`, which gives the text to show. Leave out blank parts of a place with `placeLine`, and show no Call without a number.
- Before sending, say that the garage sees the name, mobile number and that car.
- All times are India time (`IndiaTime`). Take the time from the injected `Clock`.
- Screens see data only through the interfaces in `shared/.../data`. Debug controls are behind `AppEnvironment.sampleData`.
- Never store a password in the app or keep one in saved screen state. Fingerprint sign-in goes through `FingerprintSignIn`.
- The API client is `shared/.../api`. Never log a token, password, code, number, name or answer. A release never uses sample data.
