package com.example.util

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject
import kotlin.math.ceil
import kotlin.math.max

enum class DelayMode(val key: String) {
    QUOTA("QUOTA"),
    DIRECT("DIRECT");

    companion object {
        fun fromKey(key: String?): DelayMode =
            entries.firstOrNull { it.key == key } ?: QUOTA
    }
}

data class AppSettings(
    val delayMode: DelayMode = DelayMode.QUOTA,
    val quotaCount: Int = 50,
    val quotaMinutes: Int = 60,
    val directDelaySeconds: Int = 25,
    val defaultCountry: CountryCode = CountryCode.IRAN,
    val smartNormalizeEnabled: Boolean = true,
    val useInternationalFormat: Boolean = false,
    val defaultSimSubId: Int = -1
) {
    val effectiveDelaySeconds: Int
        get() {
            val raw = when (delayMode) {
                DelayMode.QUOTA -> {
                    val safeCount = max(1, quotaCount)
                    val safeMinutes = max(1, quotaMinutes)
                    ceil((safeMinutes * 60.0) / safeCount).toInt()
                }
                DelayMode.DIRECT -> directDelaySeconds
            }
            return max(MIN_SAFE_DELAY_SECONDS, raw)
        }

    val hourlyCapacity: Int
        get() = (3600 / effectiveDelaySeconds).coerceAtLeast(1)

    companion object {
        const val MIN_SAFE_DELAY_SECONDS = 20
    }
}

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppSettings {
        return AppSettings(
            delayMode = DelayMode.fromKey(prefs.getString(KEY_DELAY_MODE, DelayMode.QUOTA.key)),
            quotaCount = prefs.getInt(KEY_QUOTA_COUNT, 50).coerceAtLeast(1),
            quotaMinutes = prefs.getInt(KEY_QUOTA_MINUTES, 60).coerceAtLeast(1),
            directDelaySeconds = prefs.getInt(KEY_DIRECT_DELAY_SECONDS, 25)
                .coerceAtLeast(AppSettings.MIN_SAFE_DELAY_SECONDS),
            defaultCountry = CountryCode.fromCode(
                prefs.getString(KEY_COUNTRY_CODE, CountryCode.IRAN.code) ?: CountryCode.IRAN.code
            ),
            smartNormalizeEnabled = prefs.getBoolean(KEY_SMART_NORMALIZE, true),
            useInternationalFormat = prefs.getBoolean(KEY_INTERNATIONAL_FORMAT, false),
            defaultSimSubId = prefs.getInt(KEY_DEFAULT_SIM_SUB_ID, -1)
        )
    }

    fun save(settings: AppSettings) {
        val safeSettings = settings.copy(
            quotaCount = settings.quotaCount.coerceAtLeast(1),
            quotaMinutes = settings.quotaMinutes.coerceAtLeast(1),
            directDelaySeconds = settings.directDelaySeconds.coerceAtLeast(AppSettings.MIN_SAFE_DELAY_SECONDS)
        )
        prefs.edit()
            .putString(KEY_DELAY_MODE, safeSettings.delayMode.key)
            .putInt(KEY_QUOTA_COUNT, safeSettings.quotaCount)
            .putInt(KEY_QUOTA_MINUTES, safeSettings.quotaMinutes)
            .putInt(KEY_DIRECT_DELAY_SECONDS, safeSettings.directDelaySeconds)
            .putString(KEY_COUNTRY_CODE, safeSettings.defaultCountry.code)
            .putBoolean(KEY_SMART_NORMALIZE, safeSettings.smartNormalizeEnabled)
            .putBoolean(KEY_INTERNATIONAL_FORMAT, safeSettings.useInternationalFormat)
            .putInt(KEY_DEFAULT_SIM_SUB_ID, safeSettings.defaultSimSubId)
            .apply()
    }

    fun toJson(settings: AppSettings = load()): JSONObject {
        return JSONObject().apply {
            put("delayMode", settings.delayMode.key)
            put("quotaCount", settings.quotaCount)
            put("quotaMinutes", settings.quotaMinutes)
            put("directDelaySeconds", settings.directDelaySeconds)
            put("defaultCountry", settings.defaultCountry.code)
            put("smartNormalizeEnabled", settings.smartNormalizeEnabled)
            put("useInternationalFormat", settings.useInternationalFormat)
            put("defaultSimSubId", settings.defaultSimSubId)
        }
    }

    fun fromJson(json: JSONObject): AppSettings {
        val parsed = AppSettings(
            delayMode = DelayMode.fromKey(json.optString("delayMode", DelayMode.QUOTA.key)),
            quotaCount = json.optInt("quotaCount", 50).coerceAtLeast(1),
            quotaMinutes = json.optInt("quotaMinutes", 60).coerceAtLeast(1),
            directDelaySeconds = json.optInt("directDelaySeconds", 25)
                .coerceAtLeast(AppSettings.MIN_SAFE_DELAY_SECONDS),
            defaultCountry = CountryCode.fromCode(json.optString("defaultCountry", CountryCode.IRAN.code)),
            smartNormalizeEnabled = json.optBoolean("smartNormalizeEnabled", true),
            useInternationalFormat = json.optBoolean("useInternationalFormat", false),
            defaultSimSubId = json.optInt("defaultSimSubId", -1)
        )
        save(parsed)
        return parsed
    }

    companion object {
        private const val PREFS_NAME = "afra_peyk_settings"
        private const val KEY_DELAY_MODE = "delay_mode"
        private const val KEY_QUOTA_COUNT = "quota_count"
        private const val KEY_QUOTA_MINUTES = "quota_minutes"
        private const val KEY_DIRECT_DELAY_SECONDS = "direct_delay_seconds"
        private const val KEY_COUNTRY_CODE = "country_code"
        private const val KEY_SMART_NORMALIZE = "smart_normalize"
        private const val KEY_INTERNATIONAL_FORMAT = "international_format"
        private const val KEY_DEFAULT_SIM_SUB_ID = "default_sim_sub_id"
    }
}
