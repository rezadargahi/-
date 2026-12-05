package com.example.util

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class SimSlotInfo(
    val subscriptionId: Int,
    val slotIndex: Int,
    val displayName: String,
    val carrierName: String
) {
    val label: String
        get() {
            val simNum = PersianUtils.toPersianDigits((slotIndex + 1).toString())
            val carrier = carrierName.ifBlank { displayName }.ifBlank { "سیم‌کارت" }
            return "سیم‌کارت $simNum ($carrier)"
        }
}

data class SmsSendOutcome(
    val success: Boolean,
    val errorMessage: String? = null
)

object SmsSenderEngine {

    fun getActiveSims(context: Context): List<SimSlotInfo> {
        val hasPhonePerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPhonePerm) return emptyList()

        return try {
            val subManager =
                context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
                    ?: return emptyList()
            val list = subManager.activeSubscriptionInfoList ?: emptyList()
            list.sortedBy { it.simSlotIndex }.map { info ->
                SimSlotInfo(
                    subscriptionId = info.subscriptionId,
                    slotIndex = info.simSlotIndex,
                    displayName = info.displayName?.toString().orEmpty(),
                    carrierName = info.carrierName?.toString().orEmpty()
                )
            }
        } catch (_: SecurityException) {
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun sendSms(
        context: Context,
        phone: String,
        message: String,
        subscriptionId: Int,
        uniqueKey: String
    ): SmsSendOutcome = withContext(Dispatchers.IO) {
        if (phone.isBlank()) {
            return@withContext SmsSendOutcome(false, "شماره موبایل خالی است")
        }
        if (message.isBlank()) {
            return@withContext SmsSendOutcome(false, "متن پیامک خالی است")
        }

        val hasSmsPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasSmsPerm) {
            return@withContext SmsSendOutcome(false, "مجوز ارسال پیامک (SEND_SMS) صادر نشده است")
        }

        val smsManager = resolveSmsManager(context, subscriptionId)
            ?: return@withContext SmsSendOutcome(false, "سرویس پیامک در این دستگاه در دسترس نیست")

        val parts: ArrayList<String> = try {
            smsManager.divideMessage(message)
        } catch (e: Exception) {
            arrayListOf(message)
        }

        if (parts.isEmpty()) {
            return@withContext SmsSendOutcome(false, "متن پیامک قابل بخش‌بندی نیست")
        }

        val action = "${context.packageName}.SMS_SENT_$uniqueKey"
        val partCount = parts.size
        val partResults = MutableList<Int?>(partCount) { null }
        val completionDeferred = CompletableDeferred<Int>()

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val partIndex = intent?.getIntExtra("part_index", 0) ?: 0
                if (partIndex in 0 until partCount) {
                    partResults[partIndex] = resultCode
                }
                if (partResults.all { it != null } && !completionDeferred.isCompleted) {
                    val failedCode = partResults.firstOrNull { it != Activity.RESULT_OK }
                    completionDeferred.complete(failedCode ?: Activity.RESULT_OK)
                }
            }
        }

        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(action),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        try {
            val sentIntents = ArrayList<PendingIntent>(partCount)
            for (i in 0 until partCount) {
                val intent = Intent(action).apply {
                    setPackage(context.packageName)
                    putExtra("part_index", i)
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    (uniqueKey.hashCode() * 31) + i,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                sentIntents.add(pi)
            }

            if (partCount == 1) {
                smsManager.sendTextMessage(phone, null, parts[0], sentIntents[0], null)
            } else {
                smsManager.sendMultipartTextMessage(phone, null, parts, sentIntents, null)
            }

            val resultCode = withTimeoutOrNull(25_000L) {
                completionDeferred.await()
            }

            return@withContext when (resultCode) {
                Activity.RESULT_OK -> SmsSendOutcome(true, null)
                null -> SmsSendOutcome(false, "پاسخی از شبکه مخابراتی دریافت نشد (اتمام مهلت)")
                else -> SmsSendOutcome(false, mapSmsError(resultCode))
            }
        } catch (se: SecurityException) {
            return@withContext SmsSendOutcome(false, "عدم دسترسی مجاز برای ارسال پیامک: ${se.localizedMessage ?: "SecurityException"}")
        } catch (e: Exception) {
            return@withContext SmsSendOutcome(false, "خطا در ارسال پیامک: ${e.localizedMessage ?: "خطای نامشخص"}")
        } finally {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveSmsManager(context: Context, subscriptionId: Int): SmsManager? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val defaultMgr = context.getSystemService(SmsManager::class.java)
                if (subscriptionId > 0) {
                    defaultMgr?.createForSubscriptionId(subscriptionId) ?: defaultMgr
                } else {
                    defaultMgr
                }
            } else {
                if (subscriptionId > 0) {
                    SmsManager.getSmsManagerForSubscriptionId(subscriptionId)
                } else {
                    SmsManager.getDefault()
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun mapSmsError(code: Int): String {
        return when (code) {
            SmsManager.RESULT_ERROR_GENERIC_FAILURE -> "خطای عمومی اپراتور یا سیم‌کارت (ممکن است شارژ/بسته کافی نباشد)"
            SmsManager.RESULT_ERROR_RADIO_OFF -> "آنتن موبایل یا حالت پرواز فعال است"
            SmsManager.RESULT_ERROR_NULL_PDU -> "خطا در ساختار بسته پیامک (Null PDU)"
            SmsManager.RESULT_ERROR_NO_SERVICE -> "سرویس شبکه مخابراتی در دسترس نیست"
            SmsManager.RESULT_ERROR_LIMIT_EXCEEDED -> "محدودیت تعداد ارسال پیامک سیستم عامل فعال شده است"
            SmsManager.RESULT_ERROR_SHORT_CODE_NOT_ALLOWED -> "ارسال به سرشماره کوتاه مجاز نیست"
            else -> "ارسال با خطای شبکه مواجه شد (کد $code)"
        }
    }

    fun vibrateCompletion(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(140L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(140L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(140L)
                }
            }
        } catch (_: Exception) {
        }
    }
}
