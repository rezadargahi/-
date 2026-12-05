package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

data class ExcelParseResult(
    val fileName: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val detectedPhoneCol: Int,
    val detectedNameCol: Int?,
    val detectedIdCol: Int?
)

object ExcelParser {

    fun parseUri(context: Context, uri: Uri): ExcelParseResult {
        val fileName = resolveFileName(context, uri)
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("خطا در باز کردن فایل انتخاب‌شده")

        val lower = fileName.lowercase()
        val rawRows: List<List<String>> = when {
            lower.endsWith(".xlsx") || isZipArchive(bytes) -> parseXlsx(ByteArrayInputStream(bytes))
            else -> parseDelimitedText(bytes)
        }

        val nonEmptyRows = rawRows.filter { row -> row.any { it.isNotBlank() } }
        if (nonEmptyRows.isEmpty()) {
            throw IllegalStateException("فایل انتخاب‌شده خالی است یا سطر معتبری ندارد")
        }

        val maxCols = nonEmptyRows.maxOf { it.size }.coerceAtLeast(1)
        val firstRow = nonEmptyRows.first().let { padRow(it, maxCols) }

        // Determine if first row looks like headers or pure data
        val firstRowHasPhone = firstRow.any { PhoneNumberNormalizer.looksLikePhone(it) }
        val headers: List<String>
        val dataRows: List<List<String>>
        if (firstRowHasPhone && nonEmptyRows.size >= 1) {
            headers = (1..maxCols).map { idx -> "ستون $idx" }
            dataRows = nonEmptyRows.map { padRow(it, maxCols) }
        } else {
            headers = firstRow.mapIndexed { idx, h -> h.trim().ifEmpty { "ستون ${idx + 1}" } }
            dataRows = nonEmptyRows.drop(1).map { padRow(it, maxCols) }
        }

        if (dataRows.isEmpty()) {
            throw IllegalStateException("فایل فقط شامل عنوان ستون‌هاست و ردیف داده‌ای ندارد")
        }

        val phoneCol = detectPhoneColumn(headers, dataRows)
        val nameCol = detectNameColumn(headers, phoneCol)
        val idCol = detectIdColumn(headers, phoneCol, nameCol)

        return ExcelParseResult(
            fileName = fileName,
            headers = headers,
            rows = dataRows,
            detectedPhoneCol = phoneCol,
            detectedNameCol = nameCol,
            detectedIdCol = idCol
        )
    }

    private fun padRow(row: List<String>, targetSize: Int): List<String> {
        if (row.size >= targetSize) return row.take(targetSize)
        return row + List(targetSize - row.size) { "" }
    }

    private fun isZipArchive(bytes: ByteArray): Boolean {
        return bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()
    }

    private fun parseXlsx(inputStream: InputStream): List<List<String>> {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    entries[entry.name] = zip.readBytes()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val sharedStrings = entries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()

        // Prefer sheet1.xml, otherwise first xl/worksheets/sheet*.xml sorted naturally
        val sheetBytes = entries["xl/worksheets/sheet1.xml"]
            ?: entries.entries
                .filter { it.key.startsWith("xl/worksheets/sheet") && it.key.endsWith(".xml") }
                .minByOrNull { it.key }?.value
            ?: throw IllegalStateException("ساختار فایل اکسل (.xlsx) معتبر نیست و شیت کاری یافت نشد")

        return parseWorksheet(sheetBytes, sharedStrings)
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val result = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var inSi = false
        var inText = false
        val currentText = StringBuilder()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            inSi = true
                            currentText.clear()
                        }
                        "t" -> if (inSi) inText = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inSi && inText) {
                        currentText.append(parser.text ?: "")
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "t" -> inText = false
                        "si" -> {
                            result.add(currentText.toString())
                            inSi = false
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return result
    }

    private fun parseWorksheet(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var currentRow = mutableListOf<String>()
        var cellType = ""
        var cellColIndex = -1
        var inValue = false
        var inInlineText = false
        val valueBuilder = StringBuilder()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> currentRow = mutableListOf()
                        "c" -> {
                            cellType = parser.getAttributeValue(null, "t") ?: ""
                            val ref = parser.getAttributeValue(null, "r") ?: ""
                            cellColIndex = columnIndexFromRef(ref).takeIf { it >= 0 } ?: currentRow.size
                            valueBuilder.clear()
                        }
                        "v" -> inValue = true
                        "t" -> if (cellType == "inlineStr") inInlineText = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inValue || inInlineText) {
                        valueBuilder.append(parser.text ?: "")
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "v" -> inValue = false
                        "t" -> inInlineText = false
                        "c" -> {
                            while (currentRow.size < cellColIndex) {
                                currentRow.add("")
                            }
                            val raw = valueBuilder.toString().trim()
                            val resolved = when (cellType) {
                                "s" -> raw.toIntOrNull()?.let { idx ->
                                    sharedStrings.getOrElse(idx) { "" }
                                } ?: ""
                                else -> cleanNumericCell(raw)
                            }
                            if (cellColIndex == currentRow.size) {
                                currentRow.add(resolved)
                            } else if (cellColIndex in currentRow.indices) {
                                currentRow[cellColIndex] = resolved
                            }
                        }
                        "row" -> rows.add(currentRow)
                    }
                }
            }
            eventType = parser.next()
        }
        return rows
    }

    private fun cleanNumericCell(raw: String): String {
        // Avoid trailing .0 on numeric phone/ID cells stored as Excel floats
        if (raw.endsWith(".0") && raw.dropLast(2).all { it.isDigit() }) {
            return raw.dropLast(2)
        }
        return raw
    }

    private fun columnIndexFromRef(ref: String): Int {
        if (ref.isEmpty()) return -1
        var col = 0
        var hasLetters = false
        for (ch in ref) {
            if (ch in 'A'..'Z' || ch in 'a'..'z') {
                hasLetters = true
                col = col * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else {
                break
            }
        }
        return if (hasLetters) col - 1 else -1
    }

    private fun parseDelimitedText(bytes: ByteArray): List<List<String>> {
        var text = bytes.toString(Charsets.UTF_8)
        if (text.startsWith("\uFEFF")) {
            text = text.removePrefix("\uFEFF")
        }
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        val sample = lines.take(5).joinToString("\n")
        val delimiter = listOf(',', ';', '\t').maxByOrNull { delim ->
            sample.count { it == delim }
        } ?: ','

        return lines.map { parseCsvLine(it, delimiter) }
    }

    private fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val cells = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    cells.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        cells.add(current.toString().trim())
        return cells
    }

    private fun detectPhoneColumn(headers: List<String>, rows: List<List<String>>): Int {
        val headerKeywords = listOf("موبایل", "شماره", "تلفن", "همراه", "phone", "mobile", "tel", "cell")
        headers.forEachIndexed { index, header ->
            val lower = header.lowercase()
            if (headerKeywords.any { lower.contains(it) }) {
                return index
            }
        }

        // Fallback: inspect data pattern across first 25 rows
        val sampleRows = rows.take(25)
        var bestCol = 0
        var bestScore = -1
        for (col in headers.indices) {
            val score = sampleRows.count { row ->
                val cell = row.getOrElse(col) { "" }
                PhoneNumberNormalizer.looksLikePhone(cell)
            }
            if (score > bestScore) {
                bestScore = score
                bestCol = col
            }
        }
        return bestCol
    }

    private fun detectNameColumn(headers: List<String>, phoneCol: Int): Int? {
        val nameKeywords = listOf("نام", "اسم", "مشتری", "کاربر", "name", "customer", "client")
        headers.forEachIndexed { index, header ->
            if (index != phoneCol) {
                val lower = header.lowercase()
                if (nameKeywords.any { lower.contains(it) }) {
                    return index
                }
            }
        }
        return headers.indices.firstOrNull { it != phoneCol }
    }

    private fun detectIdColumn(headers: List<String>, phoneCol: Int, nameCol: Int?): Int? {
        val idKeywords = listOf("کد ملی", "کدملی", "شناسه", "کد", "national", "id", "code")
        headers.forEachIndexed { index, header ->
            if (index != phoneCol && index != nameCol) {
                val lower = header.lowercase()
                if (idKeywords.any { lower.contains(it) }) {
                    return index
                }
            }
        }
        return null
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(nameIdx) ?: "contacts.xlsx"
            }
        }
        return uri.lastPathSegment ?: "contacts.xlsx"
    }
}
