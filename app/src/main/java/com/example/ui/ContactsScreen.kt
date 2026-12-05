package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.db.Contact
import com.example.data.db.ContactGroup
import com.example.ui.theme.ErrorRed
import com.example.util.DeviceContact
import com.example.util.PersianUtils
import com.example.viewmodel.ExcelState

@Composable
fun ContactsScreen(
    groups: List<ContactGroup>,
    contacts: List<Contact>,
    selectedGroupId: Long?,
    searchQuery: String,
    deviceContacts: List<DeviceContact>,
    isLoadingDeviceContacts: Boolean,
    contactsExcelState: ExcelState?,
    onSelectGroup: (Long?) -> Unit,
    onSearchChange: (String) -> Unit,
    onCreateGroup: (name: String, description: String) -> Unit,
    onDeleteGroup: (Long) -> Unit,
    onSendToGroup: (Long) -> Unit,
    onAddContact: (groupId: Long?, name: String, phone: String, nationalId: String) -> Unit,
    onDeleteContact: (Long) -> Unit,
    onLoadDeviceContacts: () -> Unit,
    onImportDeviceContacts: (List<DeviceContact>, Long?) -> Unit,
    onPickExcelForContacts: (Uri) -> Unit,
    onUpdateContactsExcelMapping: (Int, Int?, Int?) -> Unit,
    onConfirmContactsExcelImport: (Long?) -> Unit,
    onDismissContactsExcelDialog: () -> Unit,
    onShareSample: () -> Unit,
    onPermissionDeniedMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showNewGroupDialog by remember { mutableStateOf(false) }
    var showAddContactDialog by remember { mutableStateOf(false) }
    var showDeviceContactsDialog by remember { mutableStateOf(false) }

    val readContactsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onLoadDeviceContacts()
            showDeviceContactsDialog = true
        } else {
            onPermissionDeniedMessage("برای خواندن مخاطبین گوشی، مجوز دسترسی به مخاطبین لازم است")
        }
    }

    val excelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { onPickExcelForContacts(it) }
    }

    val selectedGroup = remember(groups, selectedGroupId) {
        groups.firstOrNull { it.id == selectedGroupId }
    }

    val filteredContacts = remember(contacts, selectedGroupId, searchQuery) {
        val byGroup = if (selectedGroupId == null) contacts else contacts.filter { it.groupId == selectedGroupId }
        val q = searchQuery.trim().lowercase()
        val engQ = PersianUtils.toEnglishDigits(q)
        if (q.isEmpty()) byGroup
        else byGroup.filter {
            it.name.lowercase().contains(q) ||
                it.phone.lowercase().contains(engQ) ||
                it.nationalId.lowercase().contains(engQ)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Groups Filter Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedGroupId == null,
                                onClick = { onSelectGroup(null) },
                                label = {
                                    Text("همه مخاطبین (${PersianUtils.toPersianDigits(contacts.size.toString())})")
                                },
                                modifier = Modifier.testTag("group_chip_all")
                            )
                        }
                        items(groups, key = { it.id }) { group ->
                            val count = contacts.count { it.groupId == group.id }
                            FilterChip(
                                selected = selectedGroupId == group.id,
                                onClick = { onSelectGroup(group.id) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Group, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = {
                                    Text("${group.name} (${PersianUtils.toPersianDigits(count.toString())})")
                                },
                                modifier = Modifier.testTag("group_chip_${group.id}")
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showNewGroupDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("new_group_button")
                    ) {
                        Icon(Icons.Filled.CreateNewFolder, contentDescription = "گروه جدید", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("گروه جدید")
                    }
                }
            }

            // 2. Selected Group Banner
            if (selectedGroup != null) {
                item {
                    val groupCount = contacts.count { it.groupId == selectedGroup.id }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedGroup.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${PersianUtils.toPersianDigits(groupCount.toString())} مخاطب در این گروه",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { onSendToGroup(selectedGroup.id) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("send_to_group_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "ارسال پیام به گروه", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ارسال پیام به گروه")
                                }
                                IconButton(
                                    onClick = { onDeleteGroup(selectedGroup.id) },
                                    modifier = Modifier.testTag("delete_group_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "حذف گروه",
                                        tint = ErrorRed
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Four Quick Action Buttons (2x2 clean grid)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAddContactDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("add_contact_button")
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = "افزودن مخاطب", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("افزودن مخاطب", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.READ_CONTACTS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    onLoadDeviceContacts()
                                    showDeviceContactsDialog = true
                                } else {
                                    readContactsLauncher.launch(Manifest.permission.READ_CONTACTS)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_phone_contacts_button")
                        ) {
                            Icon(Icons.Filled.ContactPhone, contentDescription = "انتخاب از مخاطبین گوشی", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("مخاطبین گوشی", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                excelPickerLauncher.launch(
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
                                .weight(1f)
                                .height(48.dp)
                                .testTag("add_from_excel_contacts_button")
                        ) {
                            Icon(Icons.Filled.TableChart, contentDescription = "افزودن از لیست اکسل", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("افزودن از اکسل", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onShareSample,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("contacts_download_sample_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = "دانلود فایل نمونه", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("دانلود فایل نمونه", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // 4. Live Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    label = { Text("جستجو بر اساس نام، شماره موبایل یا کد ملی") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "جستجو") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contacts_search_input")
                )
            }

            // 5. Contacts List or Empty State
            if (filteredContacts.isEmpty()) {
                item {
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
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "مخاطبی یافت نشد",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "می‌توانید به‌صورت دستی، از مخاطبین گوشی یا با فایل اکسل مخاطب اضافه کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredContacts, key = { it.id }) { contact ->
                    val firstChar = contact.name.trim().firstOrNull()?.toString() ?: "م"
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.medium,
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = firstChar,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = contact.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = PersianUtils.toPersianDigits(contact.phone),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (contact.nationalId.isNotBlank()) {
                                    Text(
                                        text = "کد ملی: ${PersianUtils.toPersianDigits(contact.nationalId)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onDeleteContact(contact.id) },
                                modifier = Modifier.testTag("delete_contact_${contact.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "حذف مخاطب",
                                    tint = ErrorRed.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewGroupDialog) {
        NewGroupDialog(
            onDismiss = { showNewGroupDialog = false },
            onCreate = onCreateGroup
        )
    }

    if (showAddContactDialog) {
        AddContactDialog(
            onDismiss = { showAddContactDialog = false },
            onAdd = { name, phone, natId -> onAddContact(selectedGroupId, name, phone, natId) }
        )
    }

    if (showDeviceContactsDialog) {
        DeviceContactsPickerDialog(
            deviceContacts = deviceContacts,
            isLoading = isLoadingDeviceContacts,
            onDismiss = { showDeviceContactsDialog = false },
            onImportSelected = { chosen -> onImportDeviceContacts(chosen, selectedGroupId) }
        )
    }

    if (contactsExcelState != null) {
        val targetName = selectedGroup?.name ?: groups.firstOrNull()?.name ?: "گروه عمومی"
        ContactsExcelMappingDialog(
            excelState = contactsExcelState,
            targetGroupName = targetName,
            onUpdateMapping = onUpdateContactsExcelMapping,
            onShareSample = onShareSample,
            onConfirmImport = { onConfirmContactsExcelImport(selectedGroupId) },
            onDismiss = onDismissContactsExcelDialog
        )
    }
}
