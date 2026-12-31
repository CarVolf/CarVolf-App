# Rules for this project

The CarVolf customer app. Read `docs/decisions.md` first: it wins over everything else, then the pictures in `design/`, then `docs/plan.md`. The pnpm, Next.js and docs-export rules in the parent folder are for other projects.

## Fixed

- Name **CarVolf**, application ID `com.carvolf.carvolfapp` (debug adds `.debug`). The owner chose both. Never change them; the ID is set only in `androidApp/build.gradle.kts`.
- One launcher `MainActivity` with the `Theme.SplashScreen` starting theme, calling `installSplashScreen()` before `super.onCreate()`. Never add a splash activity.
- Never edit the sibling projects from here.
- Ask the owner before creating a GitHub repository, pushing, publishing, or making a release key. No secrets or real customer data in the repository.

## Before calling a change done

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew :shared:testAndroidHostTest :androidApp:assembleDebug :composeApp:compileKotlinIosSimulatorArm64
```

Then look at it on a phone. Rules and logic go in `shared`, with tests.

## Design

- Screens use `Cv*` components and tokens only (`composeApp/.../design`). No hex colours, `dp` or `sp` in a screen.
- `#FFD600` is a fill with near-black on it: never text, a link or a thin icon on a light background.
- Buttons, inputs, search, chips and time choices are pills. Cards have rounded corners. A many-line field has large corners.
- `CvPlate` is the only way to show a registration number as a plate, `BrandLogo` the only way to show the logo.
- One yellow button per screen. Chosen chips, days and times are black.
- Light only: no dark design is approved.
- Icons are Lucide, in `CvIcons`.

## Words

Title Case for labels and buttons, sentence case for messages. Plain and specific. No emoji, no exclamation marks. ₹3,499 and 2 Jan 2027.

## Behaviour

- A booking is a request; only the garage confirms it. Status changes go through `AppointmentStatus.canBecome`.
- The cancel reason is picked from a list with Other, never typed.
- Show a price only through `Garage.visiblePrice`, which gives the text to show. Leave out blank parts of a place with `placeLine`, and show no Call without a number.
- Before sending, say that the garage sees the name, mobile number and that car.
- All times are India time (`IndiaTime`). Take the time from the injected `Clock`.
- Screens see data only through the interfaces in `shared/.../data`. Debug controls are behind `AppEnvironment.sampleData`.
- The API client is `shared/.../api`. Never log a token, code, number, name or answer. A release never uses sample data.
