package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.util.DeviceContact
import com.example.util.PersianUtils
import com.example.viewmodel.ExcelState

@Composable
fun NewGroupDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ایجاد گروه جدید") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام گروه") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_group_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_group_desc_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onCreate(name, description)
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_group_button")
            ) {
                Text("ایجاد گروه")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
fun AddContactDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, phone: String, nationalId: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var nationalId by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن مخاطب جدید") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام و نام خانوادگی") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_contact_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("شماره موبایل (الزامی)") },
                    placeholder = { Text("09121234567") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_contact_phone_input")
                )
                OutlinedTextField(
                    value = nationalId,
                    onValueChange = { nationalId = it },
                    label = { Text("کد ملی / شناسه (اختیاری)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_contact_id_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (phone.isNotBlank()) {
                        onAdd(name, phone, nationalId)
                        onDismiss()
                    }
                },
                enabled = phone.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_contact_button")
            ) {
                Text("ثبت مخاطب")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
fun DeviceContactsPickerDialog(
    deviceContacts: List<DeviceContact>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onImportSelected: (List<DeviceContact>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val selectedPhones = remember { mutableStateListOf<String>() }

    val filtered = remember(deviceContacts, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) deviceContacts
        else deviceContacts.filter {
            it.name.lowercase().contains(q) ||
                it.normalizedPhone.contains(q) ||
                it.phone.contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب از مخاطبین گوشی") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("جستجو در مخاطبین گوشی...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("device_contacts_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "انتخاب‌شده: ${PersianUtils.toPersianDigits(selectedPhones.size.toString())}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row {
                        TextButton(
                            onClick = {
                                selectedPhones.clear()
                                selectedPhones.addAll(filtered.map { it.normalizedPhone })
                            },
                            modifier = Modifier.testTag("device_contacts_select_all_button")
                        ) {
                            Text("انتخاب همه")
                        }
                        TextButton(
                            onClick = { selectedPhones.clear() },
                            modifier = Modifier.testTag("device_contacts_deselect_all_button")
                        ) {
                            Text("لغو همه")
                        }
                    }
                }

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "مخاطبی در گوشی یافت نشد",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filtered, key = { it.normalizedPhone }) { contact ->
                            val isChecked = contact.normalizedPhone in selectedPhones
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isChecked) selectedPhones.remove(contact.normalizedPhone)
                                        else selectedPhones.add(contact.normalizedPhone)
                                    }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        if (checked && !isChecked) selectedPhones.add(contact.normalizedPhone)
                                        else if (!checked) selectedPhones.remove(contact.normalizedPhone)
                                    }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = PersianUtils.toPersianDigits(contact.normalizedPhone),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = deviceContacts.filter { it.normalizedPhone in selectedPhones }
                    onImportSelected(chosen)
                    onDismiss()
                },
                enabled = selectedPhones.isNotEmpty(),
                modifier = Modifier.testTag("confirm_import_device_contacts_button")
            ) {
                Text("افزودن (${PersianUtils.toPersianDigits(selectedPhones.size.toString())})")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("بستن") }
        }
    )
}

@Composable
fun ContactsExcelMappingDialog(
    excelState: ExcelState,
    targetGroupName: String,
    onUpdateMapping: (phoneCol: Int, nameCol: Int?, idCol: Int?) -> Unit,
    onShareSample: () -> Unit,
    onConfirmImport: () -> Unit,
    onDismiss: () -> Unit
) {
    val parsed = excelState.result ?: return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "افزودن از فایل اکسل به «$targetGroupName»",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${parsed.fileName} (${PersianUtils.toPersianDigits(parsed.rows.size.toString())} ردیف)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(
                        onClick = onShareSample,
                        modifier = Modifier.testTag("dialog_download_sample_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("فایل نمونه")
                    }
                }

                ColumnSelectorDropdown(
                    label = "ستون موبایل",
                    headers = parsed.headers,
                    selectedIndex = excelState.phoneCol,
                    allowNone = false,
                    testTag = "contacts_excel_phone_col",
                    onSelect = { idx ->
                        if (idx != null) onUpdateMapping(idx, excelState.nameCol, excelState.idCol)
                    }
                )
                ColumnSelectorDropdown(
                    label = "ستون نام",
                    headers = parsed.headers,
                    selectedIndex = excelState.nameCol,
                    allowNone = true,
                    testTag = "contacts_excel_name_col",
                    onSelect = { idx ->
                        onUpdateMapping(excelState.phoneCol, idx, excelState.idCol)
                    }
                )
                ColumnSelectorDropdown(
                    label = "ستون کد ملی",
                    headers = parsed.headers,
                    selectedIndex = excelState.idCol,
                    allowNone = true,
                    testTag = "contacts_excel_id_col",
                    onSelect = { idx ->
                        onUpdateMapping(excelState.phoneCol, excelState.nameCol, idx)
                    }
                )

                Text(
                    text = "پیش‌نمایش ۲ ردیف اول:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )

                parsed.rows.take(2).forEach { row ->
                    val phoneVal = row.getOrElse(excelState.phoneCol) { "-" }
                    val nameVal = excelState.nameCol?.let { row.getOrElse(it) { "" } }.orEmpty().ifBlank { "بدون نام" }
                    val idVal = excelState.idCol?.let { row.getOrElse(it) { "" } }.orEmpty()
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(text = "نام: $nameVal", style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "موبایل: ${PersianUtils.toPersianDigits(phoneVal)}${if (idVal.isNotBlank()) " | کد ملی: ${PersianUtils.toPersianDigits(idVal)}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmImport,
                modifier = Modifier.testTag("confirm_contacts_excel_import_button")
            ) {
                Text("ثبت در گروه")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
