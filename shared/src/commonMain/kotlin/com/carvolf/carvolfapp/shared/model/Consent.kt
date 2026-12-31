package com.carvolf.carvolfapp.shared.model

/**
 * What a customer agrees to when they register, the same as on the website (its lib/consent.ts). [VERSION] is stored with
 * the account, so change it whenever the wording changes, in both places. DRAFT: a lawyer has to approve it, and the
 * Terms and Privacy Policy have to be written, before real customers register.
 */
object Consent {
    const val VERSION = "draft-2026-12-31-2"
    const val TEXT = "I agree that CarVolf keeps my name, email, mobile number and cars, and shares my name, mobile number and cars with the garages I register with or book."
}
