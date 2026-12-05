package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.db.AfraRepository
import com.example.data.db.Contact
import com.example.data.db.ContactGroup
import com.example.data.db.MessageLog
import com.example.data.db.SmsTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RestoreSummary(
    val groupsCount: Int,
    val contactsCount: Int,
    val templatesCount: Int,
    val logsCount: Int,
    val restoredSettings: AppSettings
)

object BackupRestoreHelper {

    suspend fun exportJsonBackupAndShare(
        context: Context,
        repository: AfraRepository,
        settingsManager: SettingsManager
    ) = withContext(Dispatchers.IO) {
        val groups = repository.getAllGroupsSync()
        val contacts = repository.getAllContactsSync()
        val templates = repository.getAllTemplatesSync()
        val logs = repository.getRecentLogsSync(500)
        val settingsJson = settingsManager.toJson()

        val root = JSONObject().apply {
            put("app", "AfraPeyk")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("settings", settingsJson)

            put("groups", JSONArray().apply {
                groups.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("name", g.name)
                        put("description", g.description)
                        put("createdAt", g.createdAt)
                    })
                }
            })

            put("contacts", JSONArray().apply {
                contacts.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("groupId", c.groupId)
                        put("name", c.name)
                        put("phone", c.phone)
                        put("nationalId", c.nationalId)
                        put("extraInfo", c.extraInfo)
                        put("createdAt", c.createdAt)
                    })
                }
            })

            put("templates", JSONArray().apply {
                templates.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("content", t.content)
                        put("tags", t.tags)
                        put("createdAt", t.createdAt)
                    })
                }
            })

            put("logs", JSONArray().apply {
                logs.forEach { l ->
                    put(JSONObject().apply {
                        put("id", l.id)
                        put("batchId", l.batchId)
                        put("phone", l.phone)
                        put("name", l.name)
                        put("message", l.message)
                        put("timestamp", l.timestamp)
                        put("status", l.status)
                        put("errorMessage", l.errorMessage ?: JSONObject.NULL)
                        put("simName", l.simName)
                    })
                }
            })
        }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val file = File(exportDir, "afra_peyk_backup_$stamp.json")
        file.writeText(root.toString(2), Charsets.UTF_8)

        withContext(Dispatchers.Main) {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "پشتیبان کامل افرا پیک")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "ذخیره یا اشتراک‌گذاری فایل پشتیبان")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
    }

    suspend fun restoreFromJsonUri(
        context: Context,
        uri: Uri,
        repository: AfraRepository,
        settingsManager: SettingsManager
    ): RestoreSummary = withContext(Dispatchers.IO) {
        val raw = context.contentResolver.openInputStream(uri)?.use {
            it.bufferedReader(Charsets.UTF_8).readText()
        } ?: throw IllegalStateException("خطا در خواندن فایل پشتیبان")

        val root = JSONObject(raw)
        val groupsArr = root.optJSONArray("groups") ?: JSONArray()
        val contactsArr = root.optJSONArray("contacts") ?: JSONArray()
        val templatesArr = root.optJSONArray("templates") ?: JSONArray()
        val logsArr = root.optJSONArray("logs") ?: JSONArray()

        val groups = mutableListOf<Pair<Long, ContactGroup>>()
        for (i in 0 until groupsArr.length()) {
            val obj = groupsArr.getJSONObject(i)
            val oldId = obj.optLong("id", (i + 1).toLong())
            groups.add(
                oldId to ContactGroup(
                    name = obj.optString("name", "گروه ${i + 1}"),
                    description = obj.optString("description", ""),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        val contacts = mutableListOf<Contact>()
        for (i in 0 until contactsArr.length()) {
            val obj = contactsArr.getJSONObject(i)
            contacts.add(
                Contact(
                    groupId = obj.optLong("groupId", 0L),
                    name = obj.optString("name", ""),
                    phone = obj.optString("phone", ""),
                    nationalId = obj.optString("nationalId", ""),
                    extraInfo = obj.optString("extraInfo", ""),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        val templates = mutableListOf<SmsTemplate>()
        for (i in 0 until templatesArr.length()) {
            val obj = templatesArr.getJSONObject(i)
            templates.add(
                SmsTemplate(
                    title = obj.optString("title", "قالب"),
                    content = obj.optString("content", ""),
                    tags = obj.optString("tags", ""),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        val logs = mutableListOf<MessageLog>()
        for (i in 0 until logsArr.length()) {
            val obj = logsArr.getJSONObject(i)
            val err = if (obj.isNull("errorMessage")) null else obj.optString("errorMessage")
            logs.add(
                MessageLog(
                    batchId = obj.optString("batchId", ""),
                    phone = obj.optString("phone", ""),
                    name = obj.optString("name", ""),
                    message = obj.optString("message", ""),
                    timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                    status = obj.optString("status", "SUCCESS"),
                    errorMessage = err,
                    simName = obj.optString("simName", "")
                )
            )
        }

        repository.replaceAllData(groups, contacts, templates, logs)

        val settingsObj = root.optJSONObject("settings")
        val restoredSettings = if (settingsObj != null) {
            settingsManager.fromJson(settingsObj)
        } else {
            settingsManager.load()
        }

        RestoreSummary(
            groupsCount = groups.size,
            contactsCount = contacts.size,
            templatesCount = templates.size,
            logsCount = logs.size,
            restoredSettings = restoredSettings
        )
    }

    suspend fun exportContactsCsvAndShare(
        context: Context,
        repository: AfraRepository
    ) = withContext(Dispatchers.IO) {
        val groups = repository.getAllGroupsSync().associateBy { it.id }
        val contacts = repository.getAllContactsSync()

        val csv = buildString {
            append('\uFEFF') // UTF-8 BOM for Microsoft Excel Persian compatibility
            appendLine("گروه,نام,شماره موبایل,کد ملی,اطلاعات اضافه")
            contacts.forEach { c ->
                val groupName = groups[c.groupId]?.name ?: "عمومی"
                appendLine(
                    listOf(groupName, c.name, c.phone, c.nationalId, c.extraInfo)
                        .joinToString(",") { escapeCsv(it) }
                )
            }
        }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val file = File(exportDir, "afra_peyk_contacts_$stamp.csv")
        file.writeText(csv, Charsets.UTF_8)

        withContext(Dispatchers.Main) {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "خروجی مخاطبین افرا پیک")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "ذخیره یا اشتراک‌گذاری فایل CSV مخاطبین")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
    }

    private fun escapeCsv(value: String): String {
        val cleaned = value.replace("\"", "\"\"")
        return "\"$cleaned\""
    }
}
