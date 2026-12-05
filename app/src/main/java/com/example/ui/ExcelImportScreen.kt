package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.util.PersianUtils
import com.example.viewmodel.ExcelState

@Composable
fun ExcelImportScreen(
    excelState: ExcelState,
    onPickExcelUri: (Uri) -> Unit,
    onShareSample: () -> Unit,
    onUpdateMapping: (phoneCol: Int, nameCol: Int?, idCol: Int?) -> Unit,
    onSendToExcelList: () -> Unit,
    onSaveToGroup: (groupName: String) -> Unit
) {
    var showSaveGroupDialog by remember { mutableStateOf(false) }
    var groupNameDraft by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { onPickExcelUri(it) }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Action Header Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.TableChart,
                            contentDescription = "ورود از اکسل",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "ورود مخاطبین از اکسل و CSV",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "پشتیبانی بومی از فایل‌های .xlsx، .csv، .tsv و .txt",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                filePicker.launch(
                                    arrayOf(
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "text/csv",
                                        "text/comma-separated-values",
                                        "text/tab-separated-values",
                                        "text/plain",
                                        "*/*"
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("pick_excel_file_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FileOpen,
                                contentDescription = "انتخاب فایل اکسل",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("انتخاب فایل اکسل")
                        }

                        OutlinedButton(
                            onClick = onShareSample,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("download_sample_excel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = "دانلود نمونه",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("دانلود نمونه")
                        }
                    }
                }
            }

            if (excelState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            val parsed = excelState.result
            if (parsed == null && !excelState.isLoading) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TableChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "فایلی انتخاب نشده است",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "فایل اکسل (.xlsx) یا CSV خود را انتخاب کنید تا ستون‌های شماره، نام و کد ملی به‌صورت هوشمند شناسایی شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (parsed != null) {
                // Column Mapping Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "تطبیق ستون‌ها (${parsed.fileName})",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${PersianUtils.toPersianDigits(parsed.rows.size.toString())} ردیف",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        ColumnSelectorDropdown(
                            label = "ستون شماره موبایل (الزامی)",
                            headers = parsed.headers,
                            selectedIndex = excelState.phoneCol,
                            allowNone = false,
                            testTag = "excel_phone_col_dropdown",
                            onSelect = { idx ->
                                if (idx != null) {
                                    onUpdateMapping(idx, excelState.nameCol, excelState.idCol)
                                }
                            }
                        )

                        ColumnSelectorDropdown(
                            label = "ستون نام مخاطب",
                            headers = parsed.headers,
                            selectedIndex = excelState.nameCol,
                            allowNone = true,
                            testTag = "excel_name_col_dropdown",
                            onSelect = { idx ->
                                onUpdateMapping(excelState.phoneCol, idx, excelState.idCol)
                            }
                        )

                        ColumnSelectorDropdown(
                            label = "ستون کد ملی / شناسه",
                            headers = parsed.headers,
                            selectedIndex = excelState.idCol,
                            allowNone = true,
                            testTag = "excel_id_col_dropdown",
                            onSelect = { idx ->
                                onUpdateMapping(excelState.phoneCol, excelState.nameCol, idx)
                            }
                        )
                    }
                }

                // Preview Table (first 5 rows)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "پیش‌نمایش ۵ ردیف اول",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            // Header Row
                            Row(
                                modifier = Modifier.padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                parsed.headers.forEachIndexed { idx, header ->
                                    val roleTag = when (idx) {
                                        excelState.phoneCol -> " [موبایل]"
                                        excelState.nameCol -> " [نام]"
                                        excelState.idCol -> " [کد ملی]"
                                        else -> ""
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (roleTag.isNotEmpty())
                                            MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.width(120.dp)
                                    ) {
                                        Text(
                                            text = "$header$roleTag",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider()
                            parsed.rows.take(5).forEach { row ->
                                Row(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    parsed.headers.indices.forEach { colIdx ->
                                        Text(
                                            text = row.getOrElse(colIdx) { "" }.ifBlank { "-" },
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .width(120.dp)
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }

                // Bottom Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onSendToExcelList,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("send_to_excel_list_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "ارسال پیام به این لیست",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ارسال پیام به این لیست")
                    }

                    OutlinedButton(
                        onClick = {
                            groupNameDraft = parsed.fileName.substringBeforeLast(".")
                            showSaveGroupDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("save_excel_to_contacts_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = "ذخیره در مخاطبین",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ذخیره در مخاطبین")
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showSaveGroupDialog) {
        AlertDialog(
            onDismissRequest = { showSaveGroupDialog = false },
            title = { Text("ذخیره لیست در گروه مخاطبین") },
            text = {
                OutlinedTextField(
                    value = groupNameDraft,
                    onValueChange = { groupNameDraft = it },
                    label = { Text("نام گروه جدید") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("excel_new_group_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveToGroup(groupNameDraft)
                        showSaveGroupDialog = false
                    },
                    modifier = Modifier.testTag("confirm_save_excel_group_button")
                ) {
                    Text("ذخیره مخاطبین")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSaveGroupDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColumnSelectorDropdown(
    label: String,
    headers: List<String>,
    selectedIndex: Int?,
    allowNone: Boolean,
    testTag: String,
    onSelect: (Int?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val displayText = if (selectedIndex != null && selectedIndex in headers.indices) {
        headers[selectedIndex]
    } else {
        "انتخاب نشده"
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .testTag(testTag)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            if (allowNone) {
                DropdownMenuItem(
                    text = { Text("انتخاب نشده") },
                    onClick = {
                        onSelect(null)
                        expanded = false
                    }
                )
            }
            headers.forEachIndexed { idx, header ->
                DropdownMenuItem(
                    text = { Text("${PersianUtils.toPersianDigits((idx + 1).toString())}. $header") },
                    onClick = {
                        onSelect(idx)
                        expanded = false
                    }
                )
            }
        }
    }
}
