package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessGreen
import com.example.util.AppSettings
import com.example.util.CountryCode
import com.example.util.DelayMode
import com.example.util.PersianUtils
import com.example.util.PhoneNumberNormalizer
import com.example.util.SimSlotInfo

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    draftSettings: AppSettings,
    savedBannerVisible: Boolean,
    activeSims: List<SimSlotInfo>,
    onUpdateDraft: ((AppSettings) -> AppSettings) -> Unit,
    onSaveSettings: () -> Unit,
    onExportBackupJson: () -> Unit,
    onRestoreBackupJson: (Uri) -> Unit,
    onExportContactsCsv: () -> Unit
) {
    val context = LocalContext.current
    var countryExpanded by remember { mutableStateOf(false) }
    var simExpanded by remember { mutableStateOf(false) }
    var testPhoneInput by remember { mutableStateOf("۰۹۱۲-۱۲۳-۴۵۶۷") }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { onRestoreBackupJson(it) }
    }

    val liveTestResult = remember(
        testPhoneInput,
        draftSettings.defaultCountry,
        draftSettings.useInternationalFormat,
        draftSettings.smartNormalizeEnabled
    ) {
        PhoneNumberNormalizer.normalize(
            rawInput = testPhoneInput,
            country = draftSettings.defaultCountry,
            useInternationalFormat = draftSettings.useInternationalFormat,
            smartNormalizeEnabled = draftSettings.smartNormalizeEnabled
        )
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
            AnimatedVisibility(visible = savedBannerVisible) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = SuccessGreen.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_saved_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "تایید ذخیره",
                            tint = SuccessGreen
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "تمامی تغییرات تنظیمات با موفقیت ذخیره و اعمال شدند.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SuccessGreen
                        )
                    }
                }
            }

            // 1. Anti-Block Speed & Delay Card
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
                        Icon(Icons.Filled.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "سرعت و تاخیر ضد مسدودی سیم‌کارت",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = draftSettings.delayMode == DelayMode.QUOTA,
                            onClick = { onUpdateDraft { it.copy(delayMode = DelayMode.QUOTA) } },
                            label = { Text("تعداد در بازه زمانی") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("delay_mode_quota_chip")
                        )
                        FilterChip(
                            selected = draftSettings.delayMode == DelayMode.DIRECT,
                            onClick = { onUpdateDraft { it.copy(delayMode = DelayMode.DIRECT) } },
                            label = { Text("تنظیم مستقیم ثانیه") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("delay_mode_direct_chip")
                        )
                    }

                    if (draftSettings.delayMode == DelayMode.QUOTA) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = draftSettings.quotaCount.toString(),
                                onValueChange = { raw ->
                                    val num = PersianUtils.toEnglishDigits(raw).filter { it.isDigit() }.toIntOrNull() ?: 1
                                    onUpdateDraft { it.copy(quotaCount = num.coerceIn(1, 5000)) }
                                },
                                label = { Text("تعداد پیامک") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quota_count_input")
                            )
                            OutlinedTextField(
                                value = draftSettings.quotaMinutes.toString(),
                                onValueChange = { raw ->
                                    val num = PersianUtils.toEnglishDigits(raw).filter { it.isDigit() }.toIntOrNull() ?: 1
                                    onUpdateDraft { it.copy(quotaMinutes = num.coerceIn(1, 1440)) }
                                },
                                label = { Text("مدت زمان (دقیقه)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quota_minutes_input")
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                Triple("۵۰ پیام در ۱ ساعت", 50, 60),
                                Triple("۳۰ پیام در ۴۵ دقیقه", 30, 45),
                                Triple("۱۰۰ پیام در ۲ ساعت", 100, 120)
                            ).forEach { (label, count, mins) ->
                                AssistChip(
                                    onClick = {
                                        onUpdateDraft { it.copy(quotaCount = count, quotaMinutes = mins) }
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "فاصله بین هر دو پیامک:",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        onUpdateDraft {
                                            it.copy(
                                                directDelaySeconds = (it.directDelaySeconds - 5)
                                                    .coerceAtLeast(AppSettings.MIN_SAFE_DELAY_SECONDS)
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("delay_minus_button")
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "کاهش ۵ ثانیه")
                                }
                                Text(
                                    text = "${PersianUtils.toPersianDigits(draftSettings.directDelaySeconds.toString())} ثانیه",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                IconButton(
                                    onClick = {
                                        onUpdateDraft {
                                            it.copy(directDelaySeconds = (it.directDelaySeconds + 5).coerceAtMost(600))
                                        }
                                    },
                                    modifier = Modifier.testTag("delay_plus_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "افزایش ۵ ثانیه")
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(20, 30, 45, 60, 90, 120).forEach { sec ->
                                FilterChip(
                                    selected = draftSettings.directDelaySeconds == sec,
                                    onClick = { onUpdateDraft { it.copy(directDelaySeconds = sec) } },
                                    label = { Text("${PersianUtils.toPersianDigits(sec.toString())} ثانیه") }
                                )
                            }
                        }
                    }

                    // Effective Delay & Hourly Capacity Summary
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "تاخیر موثر فعلی: ${PersianUtils.toPersianDigits(draftSettings.effectiveDelaySeconds.toString())} ثانیه (کف ایمنی ۲۰ ثانیه رعایت شده)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "ظرفیت ارسال ساعتی: حدود ${PersianUtils.toPersianDigits(draftSettings.hourlyCapacity.toString())} پیامک در ساعت",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // 2. Smart Phone Normalization & Country Card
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
                        Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "اصلاح هوشمند شماره‌های موبایل",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    ExposedDropdownMenuBox(
                        expanded = countryExpanded,
                        onExpandedChange = { countryExpanded = !countryExpanded }
                    ) {
                        OutlinedTextField(
                            value = draftSettings.defaultCountry.persianName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("کشور مقصد پیش‌فرض") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("country_selector_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = countryExpanded,
                            onDismissRequest = { countryExpanded = false }
                        ) {
                            CountryCode.entries.forEach { country ->
                                DropdownMenuItem(
                                    text = { Text(country.persianName) },
                                    onClick = {
                                        onUpdateDraft { it.copy(defaultCountry = country) }
                                        countryExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("فعال‌سازی اصلاح هوشمند شماره‌ها", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "تبدیل ارقام فارسی/عربی و یکسان‌سازی پیش‌شماره",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = draftSettings.smartNormalizeEnabled,
                            onCheckedChange = { checked ->
                                onUpdateDraft { it.copy(smartNormalizeEnabled = checked) }
                            },
                            modifier = Modifier.testTag("smart_normalize_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !draftSettings.useInternationalFormat,
                            onClick = { onUpdateDraft { it.copy(useInternationalFormat = false) } },
                            label = { Text("فرمت محلی (0912...)") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("format_local_chip")
                        )
                        FilterChip(
                            selected = draftSettings.useInternationalFormat,
                            onClick = { onUpdateDraft { it.copy(useInternationalFormat = true) } },
                            label = { Text("بین‌المللی (+98...)") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("format_international_chip")
                        )
                    }

                    // Live Tester Box
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "تست زنده اصلاح شماره",
                                style = MaterialTheme.typography.labelLarge
                            )
                            OutlinedTextField(
                                value = testPhoneInput,
                                onValueChange = { testPhoneInput = it },
                                label = { Text("شماره آزمایشی وارد کنید") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("live_phone_tester_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "نتیجه: ${liveTestResult.normalized.ifBlank { "-" }}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = liveTestResult.statusMessage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (liveTestResult.isValid) SuccessGreen else ErrorRed
                                )
                            }
                        }
                    }
                }
            }

            // 3. Default SIM Card Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.SimCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("سیم‌کارت پیش‌فرض ارسال", style = MaterialTheme.typography.titleMedium)
                    }

                    val selectedLabel = activeSims.firstOrNull { it.subscriptionId == draftSettings.defaultSimSubId }?.label
                        ?: "انتخاب خودکار (اولین سیم‌کارت فعال)"

                    ExposedDropdownMenuBox(
                        expanded = simExpanded,
                        onExpandedChange = { simExpanded = !simExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("سیم‌کارت پیش‌فرض") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = simExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("default_sim_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = simExpanded,
                            onDismissRequest = { simExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("انتخاب خودکار (اولین سیم‌کارت فعال)") },
                                onClick = {
                                    onUpdateDraft { it.copy(defaultSimSubId = -1) }
                                    simExpanded = false
                                }
                            )
                            activeSims.forEach { sim ->
                                DropdownMenuItem(
                                    text = { Text(sim.label) },
                                    onClick = {
                                        onUpdateDraft { it.copy(defaultSimSubId = sim.subscriptionId) }
                                        simExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 4. Explicit Save Settings Button
            Button(
                onClick = onSaveSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_settings_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = "ذخیره تغییرات تنظیمات", modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("ذخیره تغییرات تنظیمات", style = MaterialTheme.typography.titleMedium)
            }

            // 5. Data Preservation & Backup Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("حفظ اطلاعات و پشتیبان‌گیری", style = MaterialTheme.typography.titleMedium)
                    }

                    Button(
                        onClick = onExportBackupJson,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_json_backup_button")
                    ) {
                        Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تهیه فایل پشتیبان کامل (JSON)")
                    }

                    OutlinedButton(
                        onClick = {
                            restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("restore_json_backup_button")
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("بازیابی از فایل پشتیبان")
                    }

                    OutlinedButton(
                        onClick = onExportContactsCsv,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_contacts_csv_button")
                    ) {
                        Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("خروجی اکسل (CSV) کل مخاطبین")
                    }
                }
            }

            // 6. About Us & Developer Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("درباره ما", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "«افرا پیک» دستیار حرفه‌ای و هوشمند ارسال پیامک انبوه از طریق سیم‌کارت‌های گوشی با پشتیبانی کامل از فایل‌های اکسل، تگ‌های متغیر و الگوریتم تاخیر ضد مسدودی است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "طراح و توسعه‌دهنده: رضا درگاهی",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/reza45498"))
                                context.startActivity(intent)
                            }
                            .testTag("telegram_support_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "تلگرام", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("پشتیبانی تلگرام", style = MaterialTheme.typography.labelLarge)
                                    Text("@reza45498", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "باز کردن تلگرام", modifier = Modifier.size(18.dp))
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("http://www.td98.ir"))
                                context.startActivity(intent)
                            }
                            .testTag("website_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Language, contentDescription = "وب‌سایت", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("وب‌سایت رسمی", style = MaterialTheme.typography.labelLarge)
                                    Text("www.td98.ir", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "باز کردن وب‌سایت", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // 7. Safe Sending Tips Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.TipsAndUpdates, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("نکات تکمیلی ارسال ایمن", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        text = "• از تگ <name> برای شخصی‌سازی پیام‌ها استفاده کنید تا متن پیامک‌ها تکراری و اسپم تشخیص داده نشود.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• فاصله ارسال بین ۲۰ تا ۴۵ ثانیه ریسک مسدودیت سیم‌کارت توسط اپراتور را به حداقل می‌رساند.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• پیش از ارسال انبوه، با فایل پشتیبان JSON از گروه‌ها و قالب‌های خود نسخه امن تهیه کنید.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
