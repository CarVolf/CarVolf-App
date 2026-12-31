# Decisions

All made by the owner on 31 Dec 2026.

| Topic | Decision |
|---|---|
| Platform | Native Android first, not a web app |
| App name | CarVolf (home screen and Google Play) |
| Application ID | `com.carvolf.carvolfapp` (debug builds add `.debug`). Permanent once published |
| Logo | The CarVolf logo in one black colour, without the word GARAGE |
| Brand colour | `#FFD600`, with near-black text and icons on it. This app only |
| Shape | Buttons and input fields are pills. This app only; the other CarVolf apps keep their own shapes |
| Service prices | Each garage decides whether customers see them |
| Order of work | The app with sample data first, then the database and API |
| Folder | Its own project folder beside the API and the other apps |

The approved screens are `design/customer-app-screens-1.png` and `design/customer-app-screens-2.png`. `docs/plan.md` is a copy of `docs/architecture/customer-app.md` in BMS-CarVolf, taken the same day. Where the two disagree, this file wins.

Not decided: SMS provider, and whether garages on the Free plan can take bookings.
