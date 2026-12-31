package com.carvolf.carvolfapp.shared.validation

/** Email addresses, for signing in. The code sent to one is the real check; this catches typing mistakes. */
object Email {
    const val MAX_LENGTH = 254
    private val valid = Regex("[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+")

    /** The same address however it was typed: " Asha@Example.com " is "asha@example.com". */
    fun normalise(input: String): String = input.trim().lowercase()

    fun error(input: String): String? {
        val email = normalise(input)
        return when {
            email.isEmpty() -> "Enter your email."
            email.length > MAX_LENGTH || !valid.matches(email) -> "Enter a full email, such as name@example.com."
            else -> null
        }
    }
}

/** Indian mobile numbers. */
object Mobile {
    private val valid = Regex("[6-9][0-9]{9}")

    /** The ten digits from anything typed or pasted: "+91 98290-12345", "098290 12345", "9829012345". */
    fun normalise(input: String): String {
        val digits = input.filter { it in '0'..'9' }
        return when {
            digits.length == 12 && digits.startsWith("91") -> digits.drop(2)
            digits.length == 13 && digits.startsWith("091") -> digits.drop(3)
            digits.length == 14 && digits.startsWith("0091") -> digits.drop(4)
            digits.length == 11 && digits.startsWith("0") -> digits.drop(1)
            else -> digits
        }
    }

    /** What is wrong with it, or null. */
    fun error(input: String): String? {
        val number = normalise(input)
        return when {
            number.isEmpty() -> "Enter your mobile number."
            number.length != 10 -> "Enter a 10-digit mobile number."
            !valid.matches(number) -> "Indian mobile numbers start with 6, 7, 8 or 9."
            else -> null
        }
    }

    /** "98290 12345". */
    fun display(number: String): String = if (number.length > 5) "${number.take(5)} ${number.drop(5)}" else number
}

/** Indian registration numbers: state series ("RJ 14 CB 7781", "DL 1C AB 1234") and Bharat series ("22 BH 1234 AA"). */
object Registration {
    /** The longest one without spaces: "RJ14CAB7781". */
    const val MAX_LENGTH = 11

    private val state = Regex("([A-Z]{2})([0-9]{1,2})([A-Z]{0,3})([0-9]{1,4})")
    private val bharat = Regex("([0-9]{2})(BH)([0-9]{4})([A-HJ-NP-Z]{1,2})")
    private val states = setOf(
        "AN", "AP", "AR", "AS", "BR", "CG", "CH", "DD", "DL", "DN", "GA", "GJ", "HP", "HR", "JH", "JK", "KA", "KL", "LA", "LD", "MH", "ML",
        "MN", "MP", "MZ", "NL", "OD", "OR", "PB", "PY", "RJ", "SK", "TG", "TN", "TR", "TS", "UA", "UK", "UP", "WB",
    )

    /** "rj-14 cb 7781" → "RJ14CB7781". */
    fun normalise(input: String): String = input.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }

    fun error(input: String): String? {
        val number = normalise(input)
        return when {
            number.isEmpty() -> "Enter the registration number."
            parts(number) == null -> "Enter it as on the number plate, such as RJ 14 CB 7781."
            else -> null
        }
    }

    /** With its spaces when it is a full number, else as typed so far. */
    fun display(input: String): String = normalise(input).let { parts(it)?.joinToString(" ") ?: it }

    private fun parts(number: String): List<String>? {
        bharat.matchEntire(number)?.let { return it.groupValues.drop(1) }
        val (code, rto, series, serial) = state.matchEntire(number)?.destructured ?: return null
        if (code !in states || rto.all { it == '0' } || serial.all { it == '0' }) return null
        // Without series letters only the full form is a plate, so a half-typed "RJ14" is not taken for RJ 1 4.
        if (series.isEmpty() && (rto.length < 2 || serial.length < 4)) return null
        // Delhi puts the vehicle class right after a one-digit office: DL 1C AB 1234.
        val delhi = code == "DL" && rto.length == 1 && series.isNotEmpty()
        val office = if (delhi) rto + series.first() else rto
        return listOf(code, office, if (delhi) series.drop(1) else series, serial).filter { it.isNotEmpty() }
    }
}

object PersonName {
    const val MAX_LENGTH = 60

    fun error(input: String): String? {
        val name = input.trim()
        return when {
            name.isEmpty() -> "Enter your name."
            name.length < 2 || name.none { it.isLetter() } -> "Enter your full name."
            name.any { it.isDigit() } -> "A name cannot have numbers in it."
            else -> null
        }
    }
}

object OneTimeCode {
    const val LENGTH = 6
    const val RESEND_SECONDS = 30

    fun isComplete(code: String): Boolean = code.length == LENGTH && code.all { it in '0'..'9' }
}

/** The customer's CarVolf password. It is never trimmed, changed, stored or logged. The API has the longer list of common ones. */
object Password {
    const val MIN_LENGTH = 8
    const val MAX_LENGTH = 128

    private val common = setOf(
        "password", "password1", "password12", "password123", "passw0rd", "p@ssw0rd", "p@ssword", "admin123", "abcd1234", "abc12345", "abcdefgh",
        "12345678", "123456789", "1234567890", "87654321", "qwerty123", "qwertyui", "qwertyuiop", "1q2w3e4r", "1qaz2wsx", "iloveyou",
        "india123", "india@123", "welcome1", "welcome123", "sunshine", "princess", "football", "carvolf1", "carvolf123",
    )

    /** Signing in only asks that there is one: the rules may have been different when it was set. */
    fun missing(password: String): String? = if (password.isEmpty()) "Enter your password." else null

    /** What is wrong with a new password for [email], or null. */
    fun error(password: String, email: String): String? {
        val lower = password.lowercase()
        val address = Email.normalise(email)
        return when {
            password.isEmpty() -> "Enter a new password."
            password.length < MIN_LENGTH -> "Use at least $MIN_LENGTH characters."
            password.length > MAX_LENGTH -> "Use at most $MAX_LENGTH characters."
            lower in common || lower.toSet().size < 3 -> "This password is easy to guess. Choose another."
            lower == address || lower == address.substringBefore('@') -> "Don't use your email as the password."
            else -> null
        }
    }
}

object Problem {
    const val MIN_LENGTH = 10
    const val MAX_LENGTH = 500

    fun error(input: String): String? = when {
        input.isBlank() -> "Describe the problem."
        input.trim().length < MIN_LENGTH -> "Add a little more detail."
        else -> null
    }
}
