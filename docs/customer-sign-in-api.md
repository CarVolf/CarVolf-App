# Customer sign-in: what the API has to change

Status: 31 Dec 2026. Built in the app and in API-CarVolf, on its branch `Sufiyan/customer-email-google-signin-bd0305`, not merged or released. Service history is not built. Not tried yet: a real Google account and a real email. The API's own `docs/architecture/customer-api-v1.md` is the reference from here on.

**Passwords and fingerprints are built in the app only** (agreed by the owner on 31 Dec 2026). API-CarVolf has none of the endpoints marked New yet, so against an API only Google works in this app until they exist. Sample data has every step.

The owner decided: Google, or email and password, no SMS. An emailed code comes before a first or a forgotten password. A customer CarVolf already knows is not asked for their details again and gets everything saved for them.

## Who a customer is

The **verified email** is the customer, by either route. The mobile number is a contact detail for garages. Nobody checks it, so it must never sign anyone in, find an account, or show anyone's records: otherwise typing another person's number would open their cars and history.

## Endpoints

| Call | Body | Answer |
|---|---|---|
| `POST /auth/code` | `{ email }` | The same whether or not the email is known |
| `POST /auth/verify` | `{ email, code }` | The session, with `token`. The app no longer calls it; the customer website does |
| `POST /auth/password/verify` **New** | `{ email, code }` | `{ ticket, expiresAt }`, and no session |
| `POST /auth/password` **New** | `{ ticket, password }` | The session, with `token`. Makes the account the first time |
| `POST /auth/sign-in` **New** | `{ email, password }` | The session, with `token` |
| `POST /auth/fingerprint` **New**, signed in | `{ publicKey }` | `{ trustedUntil }` |
| `POST /auth/fingerprint/forget` **New**, signed in | `{ publicKey }` | |
| `POST /auth/fingerprint/challenge` **New** | `{ publicKey }` | `{ challenge, challengeExpiresAt }` |
| `POST /auth/fingerprint/sign-in` **New** | `{ publicKey, challenge, signature }` | The session, with `token` |
| `POST /auth/google` | `{ idToken }` | The session, with `token` |
| `GET /me` | | The session |
| `PATCH /me` | `{ name, mobile, consentVersion? }` | The session |

The session is `{ state, customer: { email, mobile, name }, token? }`.

- `signed_in`: a name, a mobile number and consent are all saved. The app goes straight in.
- `needs_details`: one of them is missing. Send what is known; the app fills it in and asks for the rest. `mobile` may be null.
- `consentVersion` is needed to finish registering, not to change details later. The app sends `draft-2026-12-31-2`.

## Passwords

A first password and a forgotten one are the same steps: `auth/code`, `auth/password/verify`, `auth/password`. So a customer from before passwords, or one who uses Google, sets one the same way, and nothing on screen says whether an email has an account.

- **Ticket:** random, 10 minutes, one use, stored as a keyed hash. A refused password doesn't use it up. After that: `422 invalid_ticket`.
- **Setting a password** ends every other session and every fingerprint key of the account, and emails the customer that it changed.
- **Rules:** 8 to 128 characters, any kind, taken exactly as typed. Refuse common ones and the customer's own email. The app checks a short list (`Password` in `Validation.kt`); the API needs the long one. Refusal: `422 weak_password`.
- **Storage:** Better Auth's password hash in `customer_auth_account.password`, provider `credential`. The column exists.
- **Signing in:** one answer, `422 invalid_credentials`, for a wrong password, an unknown email and an account without a password, and a hash worked out each time so all three take as long. Never 401: to the app that means the session ended.
- **Limits:** 10 tries for an email in 15 minutes, as for staff, and a limit per IP address. Forgot Password, Google and the fingerprint keep working meanwhile. Codes keep today's limits.

## Fingerprint

As the CarVolf Console's (`packages/core/src/server/auth/fingerprint.ts` on API-CarVolf's branch `Sufiyan/fingerprint-sign-in`, not on its `main`), on the customer tables. The phone makes a P-256 key whose private half can't leave it and signs only after a fingerprint.

- `publicKey` is base64 SPKI. The signature is ECDSA with SHA-256, DER in base64, over `carvolf-customer-fingerprint-v1:` followed by the challenge.
- A key is accepted only within 15 minutes of signing in (`403 recent_sign_in_required`), so a stolen token can't add one. Later, the Profile switch asks for the password and calls `auth/sign-in` first; someone with only Google logs out and in again. It lasts 30 days from its last use.
- A challenge lasts 2 minutes and works once.
- Anything refused is `401 fingerprint_refused`. From `challenge` it means the key has ended, and the app forgets it. From `sign-in` it can be a late challenge, so the app keeps the key.
- Logging out doesn't end the key. A new password, deleting the account and turning it off in Profile do.

| On the phone | What happens |
|---|---|
| No fingerprint saved, or Android 10 or older | Not offered |
| A fingerprint is added | The key dies; the customer signs in another way once and turns it on again |
| Someone else signs in and turns it on | Their key replaces the one before |

## Google

Check the token on the server with Google's published keys: signature, `iss`, `exp`, `aud` equal to the Web client ID, and `email_verified` true. Accept each token once. Store Google's `sub` and find a returning Google customer by it first, because an address can change; otherwise match the verified email.

## Existing details, cars and service history

On sign-in, load by account: name, mobile, vehicles, garages and appointments. These endpoints exist already.

**Service history** is in each garage's own records and has no endpoint or screen yet. Build it on `customer_link`:

1. After sign-in, find garage customer records whose email equals the verified one. Create a `requested` link for each. Match on email only, never on the unverified mobile number.
2. The garage accepts the link, as `docs/plan.md` section 4 has it. Staff type these emails, and a mistake would otherwise show one person's history to another.
3. Once linked, show that garage's jobs and invoices for the customer, and offer its cars to add.

**Open, for the owner:** whether an exact email match may link without the garage accepting. It is quicker, but one mistyped email shows a stranger's history.

## What has to change in API-CarVolf and BMS-CarVolf

For passwords and fingerprints, still to do:

- The seven new endpoints, `openapi.json` and the rate limits.
- `customer-api-v1.md` says the customer instance has no sign-in method of its own, and a guardrail test checks it. Both change.
- An email that says the password changed. It counts towards Resend's 100 a day; password sign-ins send none.
- `DELETE /me` has to remove the fingerprint keys and tickets: `customer_verification` isn't tied to the account.
- When Google moves an account to a new address, its password moves with it. End its other sessions then, too.
- Merge order: the customer sign-in branch first, then this. No database change is expected.

For Google and emailed codes, built on the branch:

- `customer_account.email` holds the real address. `phone_number` is unique today and must stop being so: families share numbers, and anyone could otherwise block a number by typing it.
- `asCustomer` throws without a mobile number; it must allow one that is missing.
- `codes.ts` hashes and stores codes by number: do it by email, keeping the 5-minute life, 5 wrong tries and single use.
- Send limits per email and per address, with a daily total. Resend's free plan stops at 100 emails a day, so alert before that.
- The daily limits on bookings and registrations count by number. Count by email, or changing the number resets them.
- Send codes with `server/email/send.ts`. In production an email that can't be sent must be an error, not skipped.
- Garage screens must show the number as not verified, and weaken "Possible existing customer".
- The website's `lib/consent.ts` takes the new wording and version from `Consent.kt`.

## Tests

For passwords and fingerprints: the same answer and time for a wrong password, an unknown email and no password; the 11th try refused; a ticket used twice, late, or for another email; every other session and key ending with a new password; a key added late or for someone else; a challenge used twice, late, or signed by another key; a deleted account's key refused.

For the rest:

Google tokens that are expired, for another audience, unverified, or used twice; the same email by both routes; two sign-ins at once making one account; two customers with one mobile number seeing nothing of each other's; a known email answering `signed_in`; links for a matching email staying `requested`.

## Order and rollback

Schema first (BMS-CarVolf migrates), then the API, then the app. The customer API is off and unreleased, so no account needs converting. Rollback is `CUSTOMER_API_ENABLED=false`.
