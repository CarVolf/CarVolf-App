package com.carvolf.carvolfapp.shared

import com.carvolf.carvolfapp.shared.validation.Email
import com.carvolf.carvolfapp.shared.validation.Mobile
import com.carvolf.carvolfapp.shared.validation.OneTimeCode
import com.carvolf.carvolfapp.shared.validation.Password
import com.carvolf.carvolfapp.shared.validation.PersonName
import com.carvolf.carvolfapp.shared.validation.Problem
import com.carvolf.carvolfapp.shared.validation.Registration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ValidationTest {
    @Test
    fun emailsAreReadHoweverTheyAreTyped() {
        assertEquals("asha@example.com", Email.normalise(" Asha@Example.com "))
        listOf("asha@example.com", " A.b+c@mail.example.co.in ").forEach { assertNull(Email.error(it), it) }
        listOf("", "asha", "asha@", "@example.com", "asha@example", "asha@example.", "a b@example.com", "a@b@example.com", "a@example..com").forEach { assertNotNull(Email.error(it), it) }
    }

    @Test
    fun mobileNumbersAreReadHoweverTheyArePasted() {
        listOf("9829012345", "98290 12345", "+91 98290-12345", "098290 12345", "919829012345", "0091 9829012345").forEach {
            assertEquals("9829012345", Mobile.normalise(it), it)
            assertNull(Mobile.error(it), it)
        }
    }

    @Test
    fun aNumberThatHappensToStartWith91KeepsAllItsDigits() {
        assertEquals("9198290123", Mobile.normalise("9198290123"))
        assertNull(Mobile.error("9198290123"))
    }

    @Test
    fun wrongMobileNumbersAreRefused() {
        listOf("", "98290", "98290123456", "5829012345", "0000000000", "abcdefghij", "1234567890").forEach { assertNotNull(Mobile.error(it), it) }
    }

    @Test
    fun mobileIsShownInTwoGroups() = assertEquals("98290 12345", Mobile.display("9829012345"))

    @Test
    fun registrationNumbersAreAcceptedAndSpaced() {
        mapOf(
            "rj14cb7781" to "RJ 14 CB 7781",
            "RJ-14 CB 7781" to "RJ 14 CB 7781",
            "DL1CAB1234" to "DL 1C AB 1234",
            "DL10CA1234" to "DL 10 CA 1234",
            "MH01A1" to "MH 01 A 1",
            "KA05MAB9999" to "KA 05 MAB 9999",
            "22BH1234AA" to "22 BH 1234 AA",
            "21 bh 0905 c" to "21 BH 0905 C",
        ).forEach { (typed, shown) ->
            assertNull(Registration.error(typed), typed)
            assertEquals(shown, Registration.display(typed))
        }
    }

    @Test
    fun wrongRegistrationNumbersAreRefused() {
        listOf("", "RJ14", "ZZ14CB7781", "RJ14CB77812", "RJ00CB7781", "RJ14CB0000", "7781", "22BH123AA", "22BH1234IO", "RJ14ABCD7781")
            .forEach { assertNotNull(Registration.error(it), it) }
    }

    @Test
    fun aHalfTypedRegistrationIsShownAsTyped() = assertEquals("RJ14C", Registration.display("rj 14 c"))

    @Test
    fun namesCodesAndProblems() {
        assertNull(PersonName.error("Ramesh Sharma"))
        assertNull(PersonName.error("रमेश शर्मा"))
        listOf("", "  ", "R", "..", "Ramesh2").forEach { assertNotNull(PersonName.error(it), it) }
        assertTrue(OneTimeCode.isComplete("417283"))
        listOf("", "41728", "4172834", "41728a").forEach { assertFalse(OneTimeCode.isComplete(it), it) }
        assertNull(Problem.error("Clutch slips on hills"))
        listOf("", "   ", "noise").forEach { assertNotNull(Problem.error(it), it) }
    }

    @Test
    fun newPasswords() {
        val email = "asha.verma@example.com"
        listOf("Monsoon-42x", "मेरी गाड़ी तेज", "a b c d e f", " 12 spaces ").forEach { assertNull(Password.error(it, email), it) }
        listOf("", "short-1", "x1y2".repeat(33), "Password123", "aaaaaaaa", "asha.verma", " Asha.Verma@example.com".trim()).forEach { assertNotNull(Password.error(it, email), it) }
        assertNull(Password.missing("1"), "signing in accepts whatever was once set")
        assertNotNull(Password.missing(""))
    }
}
