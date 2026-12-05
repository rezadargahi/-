package com.example.util

data class RecipientItem(
    val name: String = "",
    val phone: String = "",
    val nationalId: String = "",
    val custom1: String = "",
    val custom2: String = "",
    val columns: Map<String, String> = emptyMap()
)

object TagProcessor {

    private val TAG_REGEX = Regex("<([^<>]+)>|\\{([^{}]+)\\}")

    fun process(template: String, recipient: RecipientItem): String {
        if (template.isEmpty()) return ""
        return TAG_REGEX.replace(template) { match ->
            val rawKey = (match.groupValues[1].ifEmpty { match.groupValues[2] }).trim()
            val resolved = resolveKey(rawKey, recipient)
            resolved ?: match.value
        }
    }

    private fun resolveKey(key: String, recipient: RecipientItem): String? {
        val normalizedKey = key.lowercase().replace("_", " ").replace("-", " ").trim()

        // Direct column map match (case-insensitive)
        recipient.columns.entries.firstOrNull { (colName, _) ->
            colName.trim().equals(key, ignoreCase = true) ||
                colName.trim().replace("_", " ").equals(normalizedKey, ignoreCase = true)
        }?.let { return it.value }

        return when (normalizedKey) {
            "name", "نام", "اسم", "نام و نام خانوادگی", "نام کامل", "مشتری" ->
                recipient.name.ifBlank { "کاربر گرامی" }

            "id", "code", "national id", "nationalid", "کد ملی", "کدملی", "شناسه", "کد" ->
                recipient.nationalId

            "phone", "mobile", "tel", "cell", "شماره", "موبایل", "شماره موبایل", "تلفن", "همراه" ->
                recipient.phone

            "custom1", "متغیر1", "فیلد1", "اطلاعات1" ->
                recipient.custom1

            "custom2", "متغیر2", "فیلد2", "اطلاعات2" ->
                recipient.custom2

            else -> null
        }
    }
}
