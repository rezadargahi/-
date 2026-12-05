package com.example.util

import android.content.Context
import android.provider.ContactsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DeviceContact(
    val name: String,
    val phone: String,
    val normalizedPhone: String
)

object ContactPickerHelper {

    suspend fun loadDeviceContacts(
        context: Context,
        defaultCountry: CountryCode,
        useInternationalFormat: Boolean,
        smartNormalizeEnabled: Boolean
    ): List<DeviceContact> = withContext(Dispatchers.IO) {
        val result = mutableListOf<DeviceContact>()
        val seenPhones = HashSet<String>()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) {
                val rawName = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                val rawPhone = if (numIdx >= 0) cursor.getString(numIdx)?.trim().orEmpty() else ""
                if (rawPhone.isBlank()) continue

                val normalized = PhoneNumberNormalizer.normalize(
                    rawInput = rawPhone,
                    country = defaultCountry,
                    useInternationalFormat = useInternationalFormat,
                    smartNormalizeEnabled = smartNormalizeEnabled
                ).normalized.ifBlank { PersianUtils.toEnglishDigits(rawPhone).filter { it.isDigit() || it == '+' } }

                if (normalized.isNotBlank() && seenPhones.add(normalized)) {
                    result.add(
                        DeviceContact(
                            name = rawName.ifBlank { "بدون نام" },
                            phone = rawPhone,
                            normalizedPhone = normalized
                        )
                    )
                }
            }
        }
        result
    }
}
