package com.example.util

import java.util.Calendar
import kotlin.math.ceil

data class SmsLengthInfo(
    val charCount: Int,
    val smsParts: Int,
    val isUnicode: Boolean,
    val singlePartLimit: Int,
    val multiPartLimit: Int,
    val remainingInCurrentPart: Int
)

object PersianUtils {

    private val GSM_7_BASIC = setOf(
        '@', '£', '$', '¥', 'è', 'é', 'ù', 'ì', 'ò', 'Ç', '\n', 'Ø', 'ø', '\r', 'Å', 'å',
        'Δ', '_', 'Φ', 'Γ', 'Λ', 'Ω', 'Π', 'Ψ', 'Σ', 'Θ', 'Ξ', 'Æ', 'æ', 'ß', 'É',
        ' ', '!', '"', '#', '¤', '%', '&', '\'', '(', ')', '*', '+', ',', '-', '.', '/',
        '0', '1', '2', '3', '4', '5', '6', '7', '8', '9', ':', ';', '<', '=', '>', '?',
        '¡', 'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'I', 'J', 'K', 'L', 'M', 'N', 'O',
        'P', 'Q', 'R', 'S', 'T', 'U', 'V', 'W', 'X', 'Y', 'Z', 'Ä', 'Ö', 'Ñ', 'Ü', '§',
        '¿', 'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i', 'j', 'k', 'l', 'm', 'n', 'o',
        'p', 'q', 'r', 's', 't', 'u', 'v', 'w', 'x', 'y', 'z', 'ä', 'ö', 'ñ', 'ü', 'à'
    )

    private val GSM_7_EXTENDED = setOf('^', '{', '}', '\\', '[', '~', ']', '|', '€')

    fun analyzeSmsLength(text: String): SmsLengthInfo {
        if (text.isEmpty()) {
            return SmsLengthInfo(
                charCount = 0,
                smsParts = 0,
                isUnicode = false,
                singlePartLimit = 160,
                multiPartLimit = 153,
                remainingInCurrentPart = 160
            )
        }

        var isUnicode = false
        var gsmLength = 0
        for (ch in text) {
            when {
                ch in GSM_7_BASIC -> gsmLength += 1
                ch in GSM_7_EXTENDED -> gsmLength += 2
                else -> {
                    isUnicode = true
                    break
                }
            }
        }

        val effectiveCount = if (isUnicode) text.length else gsmLength
        val singleLimit = if (isUnicode) 70 else 160
        val multiLimit = if (isUnicode) 67 else 153

        val parts = if (effectiveCount <= singleLimit) {
            1
        } else {
            ceil(effectiveCount.toDouble() / multiLimit.toDouble()).toInt()
        }

        val currentCapacity = if (parts == 1) singleLimit else parts * multiLimit
        val remaining = (currentCapacity - effectiveCount).coerceAtLeast(0)

        return SmsLengthInfo(
            charCount = text.length,
            smsParts = parts,
            isUnicode = isUnicode,
            singlePartLimit = singleLimit,
            multiPartLimit = multiLimit,
            remainingInCurrentPart = remaining
        )
    }

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    in '0'..'9' -> ('۰'.code + (ch - '0')).toChar()
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    fun toEnglishDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    in '۰'..'۹' -> ('0'.code + (ch - '۰')).toChar()
                    in '٠'..'٩' -> ('0'.code + (ch - '٠')).toChar()
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    fun formatDurationPersian(totalSeconds: Int): String {
        if (totalSeconds <= 0) return "۰ ثانیه"
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        val parts = mutableListOf<String>()
        if (hours > 0) parts.add("$hours ساعت")
        if (minutes > 0) parts.add("$minutes دقیقه")
        if (seconds > 0 && hours == 0) parts.add("$seconds ثانیه")
        return toPersianDigits(parts.joinToString(" و "))
    }

    fun formatPersianDateTime(timestampMillis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val gy = cal.get(Calendar.YEAR)
        val gm = cal.get(Calendar.MONTH) + 1
        val gd = cal.get(Calendar.DAY_OF_MONTH)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val (jy, jm, jd) = gregorianToJalali(gy, gm, gd)
        val formatted = String.format(
            java.util.Locale.US,
            "%04d/%02d/%02d - %02d:%02d",
            jy, jm, jd, hour, minute
        )
        return toPersianDigits(formatted)
    }

    private fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return Triple(jy, jm, jd)
    }
}
