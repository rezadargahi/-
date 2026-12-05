package com.example

import com.example.util.AppSettings
import com.example.util.CountryCode
import com.example.util.DelayMode
import com.example.util.PersianUtils
import com.example.util.PhoneNumberNormalizer
import com.example.util.RecipientItem
import com.example.util.TagProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `normalize Iranian phone numbers in local and international modes`() {
        val local = PhoneNumberNormalizer.normalize("۰۹۱۲-۱۲۳-۴۵۶۷", CountryCode.IRAN, useInternationalFormat = false)
        assertTrue(local.isValid)
        assertEquals("09121234567", local.normalized)

        val intl = PhoneNumberNormalizer.normalize("00989121234567", CountryCode.IRAN, useInternationalFormat = true)
        assertTrue(intl.isValid)
        assertEquals("+989121234567", intl.normalized)

        val noLeadingZero = PhoneNumberNormalizer.normalize("9121234567", CountryCode.IRAN, useInternationalFormat = false)
        assertTrue(noLeadingZero.isValid)
        assertEquals("09121234567", noLeadingZero.normalized)
    }

    @Test
    fun `tag processor substitutes Persian and English tags`() {
        val recipient = RecipientItem(
            name = "علی رضایی",
            phone = "09121234567",
            nationalId = "0012345678",
            columns = mapOf("مبلغ" to "۲۵۰٬۰۰۰ تومان")
        )
        val result = TagProcessor.process("سلام <name>، کد ملی <id> و مبلغ {مبلغ} ثبت شد.", recipient)
        assertEquals("سلام علی رضایی، کد ملی 0012345678 و مبلغ ۲۵۰٬۰۰۰ تومان ثبت شد.", result)
    }

    @Test
    fun `sms length analyzer detects Persian unicode limits and GSM limits`() {
        val persianShort = PersianUtils.analyzeSmsLength("سلام")
        assertTrue(persianShort.isUnicode)
        assertEquals(70, persianShort.singlePartLimit)
        assertEquals(1, persianShort.smsParts)

        val englishShort = PersianUtils.analyzeSmsLength("Hello Afra")
        assertFalse(englishShort.isUnicode)
        assertEquals(160, englishShort.singlePartLimit)
        assertEquals(1, englishShort.smsParts)
    }

    @Test
    fun `anti-block settings enforce minimum 20 second delay floor`() {
        val fastQuota = AppSettings(delayMode = DelayMode.QUOTA, quotaCount = 1000, quotaMinutes = 10)
        assertEquals(20, fastQuota.effectiveDelaySeconds)

        val directUnderFloor = AppSettings(delayMode = DelayMode.DIRECT, directDelaySeconds = 5)
        assertEquals(20, directUnderFloor.effectiveDelaySeconds)
    }
}
