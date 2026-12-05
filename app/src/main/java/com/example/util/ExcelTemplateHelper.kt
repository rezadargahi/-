package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

object ExcelTemplateHelper {

    fun shareSampleCsv(context: Context) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "afra_peyk_sample_contacts.csv")

        val csvContent = buildString {
            // UTF-8 BOM for proper Persian rendering in Microsoft Excel
            append('\uFEFF')
            appendLine("نام,شماره موبایل,کد ملی,مبلغ,توضیحات")
            appendLine("علی رضایی,09121234567,0012345678,250000,مشتری ویژه")
            appendLine("سارا محمدی,09359876543,0098765432,480000,ثبت‌نام پاییز")
            appendLine("امیرحسین کریمی,9127654321,1234567890,120000,تمدید اشتراک")
        }

        file.writeText(csvContent, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "فایل نمونه مخاطبین افرا پیک")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "دریافت یا اشتراک‌گذاری فایل نمونه اکسل")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
