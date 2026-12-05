package com.example.util

enum class CountryCode(
    val code: String,
    val dialPrefix: String,
    val localPrefix: String,
    val persianName: String,
    val nationalLength: IntRange,
    val exampleLocal: String
) {
    IRAN("IR", "+98", "0", "ایران (+98)", 10..10, "09121234567"),
    IRAQ("IQ", "+964", "0", "عراق (+964)", 10..10, "07701234567"),
    TURKEY("TR", "+90", "0", "ترکیه (+90)", 10..10, "05321234567"),
    UAE("AE", "+971", "0", "امارات (+971)", 9..9, "0501234567"),
    AFGHANISTAN("AF", "+93", "0", "افغانستان (+93)", 9..9, "0701234567"),
    OTHER("OTHER", "", "", "سایر کشورها", 7..15, "+447911123456");

    companion object {
        fun fromCode(code: String): CountryCode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: IRAN
    }
}

data class NormalizedPhoneResult(
    val original: String,
    val normalized: String,
    val isValid: Boolean,
    val statusMessage: String
)

object PhoneNumberNormalizer {

    fun normalize(
        rawInput: String,
        country: CountryCode = CountryCode.IRAN,
        useInternationalFormat: Boolean = false,
        smartNormalizeEnabled: Boolean = true
    ): NormalizedPhoneResult {
        val english = PersianUtils.toEnglishDigits(rawInput).trim()
        val hasLeadingPlus = english.startsWith("+")
        val digitsOnly = english.filter { it.isDigit() }

        if (digitsOnly.isEmpty()) {
            return NormalizedPhoneResult(
                original = rawInput,
                normalized = "",
                isValid = false,
                statusMessage = "شماره‌ای وارد نشده است"
            )
        }

        if (!smartNormalizeEnabled) {
            val cleaned = if (hasLeadingPlus) "+$digitsOnly" else digitsOnly
            val valid = digitsOnly.length in 7..15
            return NormalizedPhoneResult(
                original = rawInput,
                normalized = cleaned,
                isValid = valid,
                statusMessage = if (valid) "شماره معتبر (بدون اصلاح خودکار)" else "طول شماره نامعتبر است"
            )
        }

        if (country == CountryCode.OTHER) {
            val cleaned = when {
                digitsOnly.startsWith("00") && digitsOnly.length > 4 -> "+${digitsOnly.drop(2)}"
                hasLeadingPlus -> "+$digitsOnly"
                else -> digitsOnly
            }
            val valid = digitsOnly.length in 7..15
            return NormalizedPhoneResult(
                original = rawInput,
                normalized = cleaned,
                isValid = valid,
                statusMessage = if (valid) "شماره بین‌المللی معتبر" else "شماره نامعتبر است"
            )
        }

        val countryDigits = country.dialPrefix.removePrefix("+")
        var subscriber = digitsOnly

        // Strip 00<country>, +<country>, or <country>
        if (subscriber.startsWith("00$countryDigits")) {
            subscriber = subscriber.removePrefix("00$countryDigits")
        } else if (subscriber.startsWith(countryDigits) && subscriber.length > country.nationalLength.first) {
            subscriber = subscriber.removePrefix(countryDigits)
        }

        // Strip leading 0 if present
        if (country.localPrefix.isNotEmpty() && subscriber.startsWith(country.localPrefix)) {
            subscriber = subscriber.removePrefix(country.localPrefix)
        }

        val isLengthValid = subscriber.length in country.nationalLength
        val isCountryPatternValid = when (country) {
            CountryCode.IRAN -> isLengthValid && subscriber.startsWith("9")
            CountryCode.IRAQ -> isLengthValid && subscriber.startsWith("7")
            CountryCode.TURKEY -> isLengthValid && subscriber.startsWith("5")
            CountryCode.UAE -> isLengthValid && subscriber.startsWith("5")
            CountryCode.AFGHANISTAN -> isLengthValid && subscriber.startsWith("7")
            CountryCode.OTHER -> isLengthValid
        }

        val formatted = if (useInternationalFormat) {
            "${country.dialPrefix}$subscriber"
        } else {
            "${country.localPrefix}$subscriber"
        }

        val status = when {
            isCountryPatternValid -> "معتبر (${country.persianName})"
            isLengthValid -> "طول شماره با پیش‌شماره موبایل ${country.persianName} همخوانی ندارد"
            else -> "تعداد ارقام نامعتبر است"
        }

        return NormalizedPhoneResult(
            original = rawInput,
            normalized = formatted,
            isValid = isCountryPatternValid,
            statusMessage = status
        )
    }

    fun looksLikePhone(rawValue: String): Boolean {
        val digits = PersianUtils.toEnglishDigits(rawValue).filter { it.isDigit() }
        if (digits.length < 9 || digits.length > 14) return false
        return digits.startsWith("09") ||
            digits.startsWith("989") ||
            digits.startsWith("00989") ||
            (digits.length == 10 && digits.startsWith("9")) ||
            digits.startsWith("07") ||
            digits.startsWith("9647") ||
            digits.startsWith("05") ||
            digits.startsWith("905") ||
            digits.startsWith("9715") ||
            digits.startsWith("937")
    }
}
