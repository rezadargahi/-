package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.Contact
import com.example.data.db.ContactGroup
import com.example.data.db.SmsTemplate
import com.example.util.AppSettings
import com.example.util.PersianUtils
import com.example.util.RecipientItem
import com.example.util.SimSlotInfo
import com.example.util.TagProcessor
import com.example.viewmodel.ExcelState
import com.example.viewmodel.RecipientSource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SendSmsScreen(
    recipientSource: RecipientSource,
    manualNumbersText: String,
    selectedSendGroupId: Long?,
    groups: List<ContactGroup>,
    contacts: List<Contact>,
    excelState: ExcelState,
    templates: List<SmsTemplate>,
    messageDraft: String,
    previewIndex: Int,
    activeSims: List<SimSlotInfo>,
    selectedSimSubId: Int,
    settings: AppSettings,
    recipients: List<RecipientItem>,
    onSelectSource: (RecipientSource) -> Unit,
    onManualTextChange: (String) -> Unit,
    onSelectGroup: (Long) -> Unit,
    onGoToExcelTab: () -> Unit,
    onMessageChange: (String) -> Unit,
    onAppendTag: (String) -> Unit,
    onPreviewIndexChange: (Int) -> Unit,
    onSelectSim: (Int) -> Unit,
    onRequestBulkSend: () -> Unit
) {
    var templateMenuExpanded by remember { mutableStateOf(false) }
    var simMenuExpanded by remember { mutableStateOf(false) }

    val smsLength = remember(messageDraft) { PersianUtils.analyzeSmsLength(messageDraft) }
    val safePreviewIdx = if (recipients.isEmpty()) 0 else previewIndex.coerceIn(0, recipients.lastIndex)
    val previewRecipient = recipients.getOrElse(safePreviewIdx) {
        RecipientItem(name = "علی رضایی", phone = "09121234567", nationalId = "0012345678", custom1 = "نمونه")
    }
    val previewText = remember(messageDraft, previewRecipient) {
        if (messageDraft.isBlank()) "پیش‌نمایش متن پیامک در این کادر نمایش داده می‌شود..."
        else TagProcessor.process(messageDraft, previewRecipient)
    }

    val totalDelaySec = if (recipients.size > 1) (recipients.size - 1) * settings.effectiveDelaySeconds else 0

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
            // 1. Recipient Source Card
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
                            text = "منبع گیرندگان",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${PersianUtils.toPersianDigits(recipients.size.toString())} مخاطب",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RecipientSource.entries.forEach { source ->
                            val selected = source == recipientSource
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectSource(source) },
                                label = {
                                    Text(
                                        text = source.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("source_chip_${source.name.lowercase()}")
                            )
                        }
                    }

                    when (recipientSource) {
                        RecipientSource.MANUAL -> {
                            OutlinedTextField(
                                value = manualNumbersText,
                                onValueChange = onManualTextChange,
                                label = { Text("شماره‌های موبایل (با اینتر، کاما، ویرگول یا سمیکالن جدا کنید)") },
                                placeholder = { Text("09121234567\n09359876543") },
                                minLines = 3,
                                maxLines = 5,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("manual_numbers_input")
                            )
                        }

                        RecipientSource.EXCEL -> {
                            val parsed = excelState.result
                            if (parsed == null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "هنوز فایل اکسل یا CSV بارگذاری نشده است",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        OutlinedButton(
                                            onClick = onGoToExcelTab,
                                            modifier = Modifier.testTag("go_to_excel_tab_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.TableChart,
                                                contentDescription = "رفتن به تب اکسل",
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("بارگذاری فایل اکسل")
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = parsed.fileName,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${PersianUtils.toPersianDigits(recipients.size.toString())} گیرنده آماده ارسال",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = onGoToExcelTab,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.testTag("change_excel_file_button")
                                        ) {
                                            Text("تغییر فایل")
                                        }
                                    }
                                }
                            }
                        }

                        RecipientSource.GROUP -> {
                            if (groups.isEmpty()) {
                                Text(
                                    text = "هیچ گروهی یافت نشد. از تب مخاطبین یک گروه ایجاد کنید.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                val effectiveGroupId = selectedSendGroupId ?: groups.first().id
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(groups, key = { it.id }) { group ->
                                        val count = contacts.count { it.groupId == group.id }
                                        FilterChip(
                                            selected = group.id == effectiveGroupId,
                                            onClick = { onSelectGroup(group.id) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.Group,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = {
                                                Text("${group.name} (${PersianUtils.toPersianDigits(count.toString())})")
                                            },
                                            modifier = Modifier.testTag("send_group_chip_${group.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Message Composer Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "متن پیامک",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Box {
                            OutlinedButton(
                                onClick = { templateMenuExpanded = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("saved_templates_dropdown_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Description,
                                    contentDescription = "قالب‌های ذخیره شده",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("قالب‌های ذخیره شده")
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = templateMenuExpanded,
                                onDismissRequest = { templateMenuExpanded = false }
                            ) {
                                if (templates.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("قالبی ذخیره نشده است") },
                                        onClick = { templateMenuExpanded = false }
                                    )
                                } else {
                                    templates.forEach { tpl ->
                                        DropdownMenuItem(
                                            text = { Text(tpl.title) },
                                            onClick = {
                                                onMessageChange(tpl.content)
                                                templateMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = messageDraft,
                        onValueChange = onMessageChange,
                        label = { Text("متن پیام ارسالی") },
                        placeholder = { Text("سلام <name> عزیز، ...") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sms_message_input")
                    )

                    // Variable Tags
                    val excelColumnTags = remember(excelState.result, recipientSource) {
                        if (recipientSource == RecipientSource.EXCEL && excelState.result != null) {
                            excelState.result.headers.map { "<$it>" }
                        } else emptyList()
                    }
                    val allTags = remember(excelColumnTags) {
                        (listOf("<name>", "<id>", "<phone>") + excelColumnTags).distinct()
                    }

                    Text(
                        text = "درج سریع تگ متغیر:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        allTags.forEach { tag ->
                            AssistChip(
                                onClick = { onAppendTag(tag) },
                                label = { Text(tag, style = MaterialTheme.typography.labelMedium) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "افزودن تگ $tag",
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                modifier = Modifier.testTag("tag_chip_${tag.replace("<", "").replace(">", "")}")
                            )
                        }
                    }

                    // Live SMS Counter
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val encodingLabel = if (smsLength.isUnicode) "فارسی / یونیکد" else "انگلیسی (GSM)"
                        Text(
                            text = "$encodingLabel • ${PersianUtils.toPersianDigits(smsLength.charCount.toString())} کاراکتر",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${PersianUtils.toPersianDigits(smsLength.smsParts.toString())} صفحه پیامک (باقی‌مانده: ${PersianUtils.toPersianDigits(smsLength.remainingInCurrentPart.toString())})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 3. Live SMS Bubble Preview Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Sms,
                                contentDescription = "پیش‌نمایش زنده",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "پیش‌نمایش زنده پیامک",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        if (recipients.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onPreviewIndexChange((safePreviewIdx - 1).coerceAtLeast(0)) },
                                    enabled = safePreviewIdx > 0,
                                    modifier = Modifier.testTag("preview_prev_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "گیرنده قبلی"
                                    )
                                }
                                Text(
                                    text = "${PersianUtils.toPersianDigits((safePreviewIdx + 1).toString())}/${PersianUtils.toPersianDigits(recipients.size.toString())}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                IconButton(
                                    onClick = { onPreviewIndexChange((safePreviewIdx + 1).coerceAtMost(recipients.lastIndex)) },
                                    enabled = safePreviewIdx < recipients.lastIndex,
                                    modifier = Modifier.testTag("preview_next_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "گیرنده بعدی"
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(
                                RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = 4.dp,
                                    bottomEnd = 18.dp
                                )
                            )
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "به: ${previewRecipient.name.ifBlank { "گیرنده" }} (${PersianUtils.toPersianDigits(previewRecipient.phone)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = previewText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // 4. SIM Selection & Delay Summary Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        val currentSimLabel = activeSims.firstOrNull { it.subscriptionId == selectedSimSubId }?.label
                            ?: activeSims.firstOrNull()?.label
                            ?: "سیم‌کارت پیش‌فرض دستگاه"

                        OutlinedButton(
                            onClick = { simMenuExpanded = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("select_send_sim_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SimCard,
                                contentDescription = "انتخاب سیم‌کارت",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = currentSimLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(
                            expanded = simMenuExpanded,
                            onDismissRequest = { simMenuExpanded = false }
                        ) {
                            if (activeSims.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("سیم‌کارت پیش‌فرض سیستم") },
                                    onClick = {
                                        onSelectSim(-1)
                                        simMenuExpanded = false
                                    }
                                )
                            } else {
                                activeSims.forEach { sim ->
                                    DropdownMenuItem(
                                        text = { Text(sim.label) },
                                        onClick = {
                                            onSelectSim(sim.subscriptionId)
                                            simMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = "تاخیر فعلی",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "تاخیر: ${PersianUtils.toPersianDigits(settings.effectiveDelaySeconds.toString())} ثانیه",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            // 5. Big Bulk Send Button + Estimated Time
            Button(
                onClick = onRequestBulkSend,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("start_bulk_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "شروع ارسال انبوه",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "شروع ارسال انبوه به ${PersianUtils.toPersianDigits(recipients.size.toString())} مخاطب",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (recipients.size > 1) {
                Text(
                    text = "مدت زمان تقریبی کل ارسال: ${PersianUtils.formatDurationPersian(totalDelaySec)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
