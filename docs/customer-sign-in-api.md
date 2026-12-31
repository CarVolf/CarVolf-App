# Customer sign-in: what the API has to change

Status: 31 Dec 2026. Built in the app and in API-CarVolf, on its branch `Sufiyan/customer-email-google-signin-bd0305`, not merged or released. Service history is not built. Not tried yet: a real Google account and a real email. The API's own `docs/architecture/customer-api-v1.md` is the reference from here on.

The owner decided: Google and an emailed code for now, no SMS. A customer CarVolf already knows is not asked for their details again and gets everything saved for them.

## Who a customer is

The **verified email** is the customer, by either route. The mobile number is a contact detail for garages. Nobody checks it, so it must never sign anyone in, find an account, or show anyone's records: otherwise typing another person's number would open their cars and history.

## Endpoints

| Call | Body | Answer |
|---|---|---|
| `POST /auth/code` | `{ email }` | The same whether or not the email is known |
| `POST /auth/verify` | `{ email, code }` | The session, with `token` |
| `POST /auth/google` | `{ idToken }` | The session, with `token` |
| `GET /me` | | The session |
| `PATCH /me` | `{ name, mobile, consentVersion? }` | The session |

The session is `{ state, customer: { email, mobile, name }, token? }`.

- `signed_in`: a name, a mobile number and consent are all saved. The app goes straight in.
- `needs_details`: one of them is missing. Send what is known; the app fills it in and asks for the rest. `mobile` may be null.
- `consentVersion` is needed to finish registering, not to change details later. The app sends `draft-2026-12-31-2`.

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

- `customer_account.email` holds the real address. `phone_number` is unique today and must stop being so: families share numbers, and anyone could otherwise block a number by typing it.
- `asCustomer` throws without a mobile number; it must allow one that is missing.
- `codes.ts` hashes and stores codes by number: do it by email, keeping the 5-minute life, 5 wrong tries and single use.
- Send limits per email and per address, with a daily total. Resend's free plan stops at 100 emails a day, so alert before that.
- The daily limits on bookings and registrations count by number. Count by email, or changing the number resets them.
- Send codes with `server/email/send.ts`. In production an email that can't be sent must be an error, not skipped.
- Garage screens must show the number as not verified, and weaken "Possible existing customer".
- The website's `lib/consent.ts` takes the new wording and version from `Consent.kt`.

## Tests

Google tokens that are expired, for another audience, unverified, or used twice; the same email by both routes; two sign-ins at once making one account; two customers with one mobile number seeing nothing of each other's; a known email answering `signed_in`; links for a matching email staying `requested`.

## Order and rollback

Schema first (BMS-CarVolf migrates), then the API, then the app. The customer API is off and unreleased, so no account needs converting. Rollback is `CUSTOMER_API_ENABLED=false`.
