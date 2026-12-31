# Decisions

All made by the owner on 31 Dec 2026.

| Topic | Decision |
|---|---|
| Platform | Native Android first, not a web app |
| App name | CarVolf (home screen and Google Play) |
| Application ID | `com.carvolf.carvolfapp` (debug builds add `.debug`). Permanent once published |
| Logo | The CarVolf logo in one black colour, without the word GARAGE. The colour logo with GARAGE appears in four places only: the launcher icon, the garage photo on Sign In, the launch intro and the loading logo |
| Launcher icon | The colour logo on `#F6F8F9`, from the owner's `design/app-icon.svg`. It replaces the black logo on yellow |
| Brand colour | `#FFD600`, with near-black text and icons on it. This app only |
| Design | The owner's Figma design system is the reference: [CarVolf App](https://www.figma.com/design/z93WE43TVTY6tWh3uuSdjT/Mobile-App-Design-System?node-id=745-5409). Its look applies to the screens this app has; its other features (payments, estimates, tracking, membership, reviews) are not in this version |
| Launch | An animated intro on white, from the owner's `design/splash-screen.svg`. It replaces the black logo on yellow |
| Loading | The garage app's loading logo: the colour logo with its stripes filling from the left |
| Sign-in | Email and password, or Google. No SMS. A code sent by email comes first, to set the first password or replace a forgotten one. The verified email is the customer; the mobile number is asked for once so garages can call, and is not verified |
| Saved sign-in | The app never stores the password: it offers it to the phone's own password manager. Fingerprint sign-in is a key kept in the phone's secure hardware, turned on after signing in or in Profile. It is asked for on Sign In only (after Log Out, or 30 unused days), not each time the app opens |
| New password | Setting one signs the customer out everywhere else and ends fingerprint sign-in on every phone |
| Known customers | Someone whose details are saved goes straight in, with their cars, garages and appointments. Only missing details are asked for |
| Shape | Buttons, chips and time choices are pills. Fields have 8dp corners. This app only |
| Google button | White with Google's own colours and G, as its branding rules require. The only icon that is not Lucide |
| Chosen items | Chips, days, times, fuel and the current tab are yellow with near-black text |
| Text colours | Figma's grey-blue, green and red are darkened in the app, because as drawn they are too faint to read on white |
| Service prices | Each garage decides whether customers see them |
| Order of work | The app with sample data first, then the database and API |
| Customer API | Connected to this app. Sample data stays as a choice in debug builds, and a release never uses it |
| Folder | Its own project folder beside the API and the other apps |

The Figma design above replaces the look in `design/customer-app-screens-1.png` and `design/customer-app-screens-2.png`, which stay as a record. `docs/plan.md` is a copy of `docs/architecture/customer-app.md` in BMS-CarVolf, taken the same day. Where the two disagree, this file wins.

How to run on sample data or on an API is in the README, under Which data.

Not decided:

- whether a garage's service history links by a matching email alone, or only once the garage accepts (`docs/customer-sign-in-api.md`);
- the Google Web client ID. No release can be built until it is set;
- whether garages on the Free plan can take bookings;
- the live address of the customer API. No release can be built until it is set;
- the consent wording on Your Details. It is a draft that a lawyer has to approve, and the Terms and Privacy Policy are not written.
