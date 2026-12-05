package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AfraDatabase
import com.example.data.db.AfraRepository
import com.example.data.db.Contact
import com.example.data.db.ContactGroup
import com.example.data.db.MessageLog
import com.example.data.db.SmsTemplate
import com.example.util.AppSettings
import com.example.util.BackupRestoreHelper
import com.example.util.ContactPickerHelper
import com.example.util.DelayMode
import com.example.util.DeviceContact
import com.example.util.ExcelParseResult
import com.example.util.ExcelParser
import com.example.util.ExcelTemplateHelper
import com.example.util.PersianUtils
import com.example.util.PhoneNumberNormalizer
import com.example.util.RecipientItem
import com.example.util.SettingsManager
import com.example.util.SimSlotInfo
import com.example.util.SmsSenderEngine
import com.example.util.TagProcessor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class AfraTab(val label: String) {
    SEND("ارسال"),
    EXCEL("اکسل"),
    CONTACTS("مخاطبین"),
    TEMPLATES("قالب‌ها"),
    HISTORY("گزارشات"),
    SETTINGS("تنظیمات")
}

enum class RecipientSource(val label: String) {
    MANUAL("ورود دستی"),
    EXCEL("فایل اکسل"),
    GROUP("گروه مخاطبین")
}

enum class HistoryFilter(val label: String) {
    ALL("همه"),
    SUCCESS("موفق"),
    FAILED("ناموفق")
}

data class ExcelState(
    val result: ExcelParseResult? = null,
    val phoneCol: Int = 0,
    val nameCol: Int? = null,
    val idCol: Int? = null,
    val isLoading: Boolean = false
)

data class BulkSendProgressState(
    val isVisible: Boolean = false,
    val isFinished: Boolean = false,
    val isCancelled: Boolean = false,
    val isPaused: Boolean = false,
    val total: Int = 0,
    val currentIndex: Int = 0,
    val currentName: String = "",
    val currentPhone: String = "",
    val countdownSeconds: Int = 0,
    val successCount: Int = 0,
    val failedCount: Int = 0
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = AfraRepository(AfraDatabase.getInstance(appContext))
    private val settingsManager = SettingsManager(appContext)

    val groups: StateFlow<List<ContactGroup>> = repository.groups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contacts: StateFlow<List<Contact>> = repository.contacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val templates: StateFlow<List<SmsTemplate>> = repository.templates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logs: StateFlow<List<MessageLog>> = repository.logs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentTab = MutableStateFlow(AfraTab.SEND)
    val currentTab: StateFlow<AfraTab> = _currentTab.asStateFlow()

    private val _savedSettings = MutableStateFlow(settingsManager.load())
    val savedSettings: StateFlow<AppSettings> = _savedSettings.asStateFlow()

    private val _draftSettings = MutableStateFlow(_savedSettings.value)
    val draftSettings: StateFlow<AppSettings> = _draftSettings.asStateFlow()

    private val _settingsSavedBanner = MutableStateFlow(false)
    val settingsSavedBanner: StateFlow<Boolean> = _settingsSavedBanner.asStateFlow()

    private val _activeSims = MutableStateFlow<List<SimSlotInfo>>(emptyList())
    val activeSims: StateFlow<List<SimSlotInfo>> = _activeSims.asStateFlow()

    private val _selectedSimSubId = MutableStateFlow(_savedSettings.value.defaultSimSubId)
    val selectedSimSubId: StateFlow<Int> = _selectedSimSubId.asStateFlow()

    // Send Tab State
    private val _recipientSource = MutableStateFlow(RecipientSource.MANUAL)
    val recipientSource: StateFlow<RecipientSource> = _recipientSource.asStateFlow()

    private val _manualNumbersText = MutableStateFlow("")
    val manualNumbersText: StateFlow<String> = _manualNumbersText.asStateFlow()

    private val _selectedSendGroupId = MutableStateFlow<Long?>(null)
    val selectedSendGroupId: StateFlow<Long?> = _selectedSendGroupId.asStateFlow()

    private val _messageDraft = MutableStateFlow("")
    val messageDraft: StateFlow<String> = _messageDraft.asStateFlow()

    private val _previewIndex = MutableStateFlow(0)
    val previewIndex: StateFlow<Int> = _previewIndex.asStateFlow()

    // Excel Tab State
    private val _excelState = MutableStateFlow(ExcelState())
    val excelState: StateFlow<ExcelState> = _excelState.asStateFlow()

    // Contacts Tab State
    private val _selectedContactsGroupId = MutableStateFlow<Long?>(null)
    val selectedContactsGroupId: StateFlow<Long?> = _selectedContactsGroupId.asStateFlow()

    private val _contactsSearchQuery = MutableStateFlow("")
    val contactsSearchQuery: StateFlow<String> = _contactsSearchQuery.asStateFlow()

    private val _deviceContacts = MutableStateFlow<List<DeviceContact>>(emptyList())
    val deviceContacts: StateFlow<List<DeviceContact>> = _deviceContacts.asStateFlow()

    private val _isLoadingDeviceContacts = MutableStateFlow(false)
    val isLoadingDeviceContacts: StateFlow<Boolean> = _isLoadingDeviceContacts.asStateFlow()

    private val _contactsExcelImportState = MutableStateFlow<ExcelState?>(null)
    val contactsExcelImportState: StateFlow<ExcelState?> = _contactsExcelImportState.asStateFlow()

    // History Tab State
    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    val historyFilter: StateFlow<HistoryFilter> = _historyFilter.asStateFlow()

    // Bulk Send State
    private val _bulkProgress = MutableStateFlow(BulkSendProgressState())
    val bulkProgress: StateFlow<BulkSendProgressState> = _bulkProgress.asStateFlow()
    private var bulkSendJob: Job? = null

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    init {
        refreshActiveSims()
    }

    fun selectTab(tab: AfraTab) {
        _currentTab.value = tab
    }

    fun refreshActiveSims() {
        val sims = SmsSenderEngine.getActiveSims(appContext)
        _activeSims.value = sims
        if (sims.isNotEmpty() && sims.none { it.subscriptionId == _selectedSimSubId.value }) {
            _selectedSimSubId.value = sims.first().subscriptionId
        }
    }

    fun selectSendSim(subId: Int) {
        _selectedSimSubId.value = subId
    }

    fun activeSimDisplayLabel(): String {
        val sims = _activeSims.value
        val selected = sims.firstOrNull { it.subscriptionId == _selectedSimSubId.value } ?: sims.firstOrNull()
        return selected?.label ?: "سیم‌کارت پیش‌فرض"
    }

    // --- Send Tab Actions ---
    fun setRecipientSource(source: RecipientSource) {
        _recipientSource.value = source
        _previewIndex.value = 0
    }

    fun setManualNumbersText(text: String) {
        _manualNumbersText.value = text
        _previewIndex.value = 0
    }

    fun setSelectedSendGroupId(groupId: Long?) {
        _selectedSendGroupId.value = groupId
        _previewIndex.value = 0
    }

    fun setMessageDraft(text: String) {
        _messageDraft.value = text
    }

    fun appendTagToDraft(tag: String) {
        val current = _messageDraft.value
        val spacer = if (current.isEmpty() || current.endsWith(" ") || current.endsWith("\n")) "" else " "
        _messageDraft.value = "$current$spacer$tag "
    }

    fun setPreviewIndex(index: Int) {
        _previewIndex.value = index.coerceAtLeast(0)
    }

    fun computeRecipients(): List<RecipientItem> {
        val settings = _savedSettings.value
        return when (_recipientSource.value) {
            RecipientSource.MANUAL -> {
                _manualNumbersText.value
                    .split('\n', ',', '،', ';', '؛')
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .map { raw ->
                        val norm = PhoneNumberNormalizer.normalize(
                            rawInput = raw,
                            country = settings.defaultCountry,
                            useInternationalFormat = settings.useInternationalFormat,
                            smartNormalizeEnabled = settings.smartNormalizeEnabled
                        )
                        val phone = norm.normalized.ifBlank { raw }
                        RecipientItem(name = "کاربر گرامی", phone = phone)
                    }
                    .distinctBy { it.phone }
            }

            RecipientSource.EXCEL -> {
                val ex = _excelState.value
                val parsed = ex.result ?: return emptyList()
                parsed.rows.mapNotNull { row ->
                    val rawPhone = row.getOrElse(ex.phoneCol) { "" }.trim()
                    if (rawPhone.isBlank()) return@mapNotNull null
                    val phone = PhoneNumberNormalizer.normalize(
                        rawInput = rawPhone,
                        country = settings.defaultCountry,
                        useInternationalFormat = settings.useInternationalFormat,
                        smartNormalizeEnabled = settings.smartNormalizeEnabled
                    ).normalized.ifBlank { rawPhone }

                    val name = ex.nameCol?.let { row.getOrElse(it) { "" }.trim() }.orEmpty()
                    val natId = ex.idCol?.let { row.getOrElse(it) { "" }.trim() }.orEmpty()
                    val colMap = buildMap {
                        parsed.headers.forEachIndexed { idx, header ->
                            put(header, row.getOrElse(idx) { "" }.trim())
                        }
                    }
                    RecipientItem(
                        name = name,
                        phone = phone,
                        nationalId = natId,
                        columns = colMap
                    )
                }
            }

            RecipientSource.GROUP -> {
                val targetGroupId = _selectedSendGroupId.value ?: groups.value.firstOrNull()?.id ?: return emptyList()
                contacts.value.filter { it.groupId == targetGroupId }.map { contact ->
                    val phone = PhoneNumberNormalizer.normalize(
                        rawInput = contact.phone,
                        country = settings.defaultCountry,
                        useInternationalFormat = settings.useInternationalFormat,
                        smartNormalizeEnabled = settings.smartNormalizeEnabled
                    ).normalized.ifBlank { contact.phone }
                    RecipientItem(
                        name = contact.name,
                        phone = phone,
                        nationalId = contact.nationalId,
                        custom1 = contact.extraInfo
                    )
                }
            }
        }
    }

    // --- Bulk Sending Engine ---
    fun startBulkSend(recipients: List<RecipientItem>, templateText: String) {
        if (recipients.isEmpty()) {
            emitToast("هیچ گیرنده‌ای برای ارسال انتخاب نشده است")
            return
        }
        if (templateText.isBlank()) {
            emitToast("متن پیامک نمی‌تواند خالی باشد")
            return
        }
        if (bulkSendJob?.isActive == true) return

        val delaySeconds = _savedSettings.value.effectiveDelaySeconds
        val simSubId = _selectedSimSubId.value
        val simName = activeSimDisplayLabel()
        val batchId = UUID.randomUUID().toString().take(8)

        _bulkProgress.value = BulkSendProgressState(
            isVisible = true,
            total = recipients.size,
            currentIndex = 0,
            currentName = recipients.first().name.ifBlank { "مخاطب" },
            currentPhone = recipients.first().phone
        )

        bulkSendJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                for (index in recipients.indices) {
                    while (_bulkProgress.value.isPaused && isActive) {
                        delay(200L)
                    }
                    if (!isActive) break

                    val recipient = recipients[index]
                    val finalMessage = TagProcessor.process(templateText, recipient)

                    _bulkProgress.update {
                        it.copy(
                            currentIndex = index + 1,
                            currentName = recipient.name.ifBlank { "مخاطب" },
                            currentPhone = recipient.phone,
                            countdownSeconds = 0
                        )
                    }

                    val outcome = SmsSenderEngine.sendSms(
                        context = appContext,
                        phone = recipient.phone,
                        message = finalMessage,
                        subscriptionId = simSubId,
                        uniqueKey = "${batchId}_$index"
                    )

                    repository.insertLog(
                        MessageLog(
                            batchId = batchId,
                            phone = recipient.phone,
                            name = recipient.name.ifBlank { "بدون نام" },
                            message = finalMessage,
                            timestamp = System.currentTimeMillis(),
                            status = if (outcome.success) "SUCCESS" else "FAILED",
                            errorMessage = outcome.errorMessage,
                            simName = simName
                        )
                    )

                    _bulkProgress.update {
                        it.copy(
                            successCount = it.successCount + if (outcome.success) 1 else 0,
                            failedCount = it.failedCount + if (outcome.success) 0 else 1
                        )
                    }

                    // Delay with live countdown between messages (anti-block floor >= 20s)
                    if (index < recipients.lastIndex && isActive) {
                        for (sec in delaySeconds downTo 1) {
                            while (_bulkProgress.value.isPaused && isActive) {
                                delay(200L)
                            }
                            if (!isActive) break
                            _bulkProgress.update { it.copy(countdownSeconds = sec) }
                            delay(1000L)
                        }
                        _bulkProgress.update { it.copy(countdownSeconds = 0) }
                    }
                }

                if (isActive) {
                    _bulkProgress.update { it.copy(isFinished = true, countdownSeconds = 0) }
                    SmsSenderEngine.vibrateCompletion(appContext)
                }
            } catch (_: CancellationException) {
                _bulkProgress.update { it.copy(isCancelled = true, isFinished = true, countdownSeconds = 0) }
            }
        }
    }

    fun retryFailedLogs(failedLogs: List<MessageLog>) {
        if (failedLogs.isEmpty()) {
            emitToast("پیامک ناموفقی برای ارسال مجدد وجود ندارد")
            return
        }
        if (bulkSendJob?.isActive == true) return

        val delaySeconds = _savedSettings.value.effectiveDelaySeconds
        val simSubId = _selectedSimSubId.value
        val simName = activeSimDisplayLabel()
        val batchId = UUID.randomUUID().toString().take(8)

        _bulkProgress.value = BulkSendProgressState(
            isVisible = true,
            total = failedLogs.size,
            currentIndex = 0,
            currentName = failedLogs.first().name,
            currentPhone = failedLogs.first().phone
        )

        bulkSendJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                for (index in failedLogs.indices) {
                    while (_bulkProgress.value.isPaused && isActive) {
                        delay(200L)
                    }
                    if (!isActive) break

                    val item = failedLogs[index]
                    _bulkProgress.update {
                        it.copy(
                            currentIndex = index + 1,
                            currentName = item.name,
                            currentPhone = item.phone,
                            countdownSeconds = 0
                        )
                    }

                    val outcome = SmsSenderEngine.sendSms(
                        context = appContext,
                        phone = item.phone,
                        message = item.message,
                        subscriptionId = simSubId,
                        uniqueKey = "${batchId}_retry_$index"
                    )

                    repository.insertLog(
                        MessageLog(
                            batchId = batchId,
                            phone = item.phone,
                            name = item.name,
                            message = item.message,
                            timestamp = System.currentTimeMillis(),
                            status = if (outcome.success) "SUCCESS" else "FAILED",
                            errorMessage = outcome.errorMessage,
                            simName = simName
                        )
                    )

                    _bulkProgress.update {
                        it.copy(
                            successCount = it.successCount + if (outcome.success) 1 else 0,
                            failedCount = it.failedCount + if (outcome.success) 0 else 1
                        )
                    }

                    if (index < failedLogs.lastIndex && isActive) {
                        for (sec in delaySeconds downTo 1) {
                            while (_bulkProgress.value.isPaused && isActive) {
                                delay(200L)
                            }
                            if (!isActive) break
                            _bulkProgress.update { it.copy(countdownSeconds = sec) }
                            delay(1000L)
                        }
                        _bulkProgress.update { it.copy(countdownSeconds = 0) }
                    }
                }

                if (isActive) {
                    _bulkProgress.update { it.copy(isFinished = true, countdownSeconds = 0) }
                    SmsSenderEngine.vibrateCompletion(appContext)
                }
            } catch (_: CancellationException) {
                _bulkProgress.update { it.copy(isCancelled = true, isFinished = true, countdownSeconds = 0) }
            }
        }
    }

    fun togglePauseBulkSend() {
        _bulkProgress.update { it.copy(isPaused = !it.isPaused) }
    }

    fun cancelBulkSend() {
        bulkSendJob?.cancel()
        _bulkProgress.update { it.copy(isCancelled = true, isFinished = true, countdownSeconds = 0) }
    }

    fun dismissBulkProgressDialog(goToHistory: Boolean = false) {
        _bulkProgress.value = BulkSendProgressState()
        if (goToHistory) {
            _currentTab.value = AfraTab.HISTORY
        }
    }

    // --- Excel Tab Actions ---
    fun parseExcelFile(uri: Uri) {
        viewModelScope.launch {
            _excelState.update { it.copy(isLoading = true) }
            try {
                val parsed = withContext(Dispatchers.IO) {
                    ExcelParser.parseUri(appContext, uri)
                }
                _excelState.value = ExcelState(
                    result = parsed,
                    phoneCol = parsed.detectedPhoneCol,
                    nameCol = parsed.detectedNameCol,
                    idCol = parsed.detectedIdCol,
                    isLoading = false
                )
                emitToast("فایل ${parsed.fileName} با ${PersianUtils.toPersianDigits(parsed.rows.size.toString())} ردیف بارگذاری شد")
            } catch (e: Exception) {
                _excelState.update { it.copy(isLoading = false) }
                emitToast(e.localizedMessage ?: "خطا در خواندن فایل اکسل")
            }
        }
    }

    fun updateExcelMapping(phoneCol: Int, nameCol: Int?, idCol: Int?) {
        _excelState.update { it.copy(phoneCol = phoneCol, nameCol = nameCol, idCol = idCol) }
    }

    fun sendToExcelList() {
        _recipientSource.value = RecipientSource.EXCEL
        _previewIndex.value = 0
        _currentTab.value = AfraTab.SEND
    }

    fun saveExcelListAsGroup(groupName: String) {
        val ex = _excelState.value
        val parsed = ex.result ?: return
        val settings = _savedSettings.value
        viewModelScope.launch {
            val cleanName = groupName.trim().ifEmpty { "لیست اکسل" }
            val newGroupId = repository.insertGroup(
                ContactGroup(name = cleanName, description = "واردشده از فایل ${parsed.fileName}")
            )
            val newContacts = parsed.rows.mapNotNull { row ->
                val rawPhone = row.getOrElse(ex.phoneCol) { "" }.trim()
                if (rawPhone.isBlank()) return@mapNotNull null
                val phone = PhoneNumberNormalizer.normalize(
                    rawInput = rawPhone,
                    country = settings.defaultCountry,
                    useInternationalFormat = settings.useInternationalFormat,
                    smartNormalizeEnabled = settings.smartNormalizeEnabled
                ).normalized.ifBlank { rawPhone }
                val name = ex.nameCol?.let { row.getOrElse(it) { "" }.trim() }.orEmpty().ifBlank { "بدون نام" }
                val natId = ex.idCol?.let { row.getOrElse(it) { "" }.trim() }.orEmpty()
                Contact(groupId = newGroupId, name = name, phone = phone, nationalId = natId)
            }
            if (newContacts.isNotEmpty()) {
                repository.insertContacts(newContacts)
            }
            _selectedContactsGroupId.value = newGroupId
            emitToast("${PersianUtils.toPersianDigits(newContacts.size.toString())} مخاطب در گروه «$cleanName» ذخیره شد")
        }
    }

    fun shareSampleExcelFile() {
        try {
            ExcelTemplateHelper.shareSampleCsv(appContext)
        } catch (e: Exception) {
            emitToast("خطا در ساخت فایل نمونه: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    // --- Contacts Tab Actions ---
    fun selectContactsGroup(groupId: Long?) {
        _selectedContactsGroupId.value = groupId
    }

    fun setContactsSearchQuery(query: String) {
        _contactsSearchQuery.value = query
    }

    fun createGroup(name: String, description: String = "") {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val id = repository.insertGroup(ContactGroup(name = trimmed, description = description.trim()))
            _selectedContactsGroupId.value = id
            emitToast("گروه «$trimmed» ایجاد شد")
        }
    }

    fun deleteGroup(groupId: Long) {
        viewModelScope.launch {
            repository.deleteGroupById(groupId)
            if (_selectedContactsGroupId.value == groupId) {
                _selectedContactsGroupId.value = null
            }
            if (_selectedSendGroupId.value == groupId) {
                _selectedSendGroupId.value = null
            }
            emitToast("گروه و مخاطبین آن حذف شدند")
        }
    }

    fun sendToContactsGroup(groupId: Long) {
        _selectedSendGroupId.value = groupId
        _recipientSource.value = RecipientSource.GROUP
        _previewIndex.value = 0
        _currentTab.value = AfraTab.SEND
    }

    fun addSingleContact(groupId: Long?, name: String, rawPhone: String, nationalId: String) {
        viewModelScope.launch {
            val targetGroupId = ensureTargetGroupId(groupId)
            val settings = _savedSettings.value
            val phone = PhoneNumberNormalizer.normalize(
                rawInput = rawPhone,
                country = settings.defaultCountry,
                useInternationalFormat = settings.useInternationalFormat,
                smartNormalizeEnabled = settings.smartNormalizeEnabled
            ).normalized.ifBlank { rawPhone.trim() }

            repository.insertContact(
                Contact(
                    groupId = targetGroupId,
                    name = name.trim().ifBlank { "بدون نام" },
                    phone = phone,
                    nationalId = PersianUtils.toEnglishDigits(nationalId.trim())
                )
            )
            emitToast("مخاطب با موفقیت اضافه شد")
        }
    }

    fun deleteContact(contactId: Long) {
        viewModelScope.launch {
            repository.deleteContactById(contactId)
            emitToast("مخاطب حذف شد")
        }
    }

    fun loadDeviceContacts() {
        viewModelScope.launch {
            _isLoadingDeviceContacts.value = true
            try {
                val settings = _savedSettings.value
                val list = ContactPickerHelper.loadDeviceContacts(
                    context = appContext,
                    defaultCountry = settings.defaultCountry,
                    useInternationalFormat = settings.useInternationalFormat,
                    smartNormalizeEnabled = settings.smartNormalizeEnabled
                )
                _deviceContacts.value = list
            } catch (e: Exception) {
                emitToast("خطا در خواندن مخاطبین گوشی")
            } finally {
                _isLoadingDeviceContacts.value = false
            }
        }
    }

    fun importDeviceContacts(selected: List<DeviceContact>, groupId: Long?) {
        if (selected.isEmpty()) return
        viewModelScope.launch {
            val targetGroupId = ensureTargetGroupId(groupId)
            val entities = selected.map {
                Contact(groupId = targetGroupId, name = it.name, phone = it.normalizedPhone)
            }
            repository.insertContacts(entities)
            emitToast("${PersianUtils.toPersianDigits(entities.size.toString())} مخاطب از گوشی وارد شد")
        }
    }

    fun parseExcelForContactsDialog(uri: Uri) {
        viewModelScope.launch {
            try {
                val parsed = withContext(Dispatchers.IO) {
                    ExcelParser.parseUri(appContext, uri)
                }
                _contactsExcelImportState.value = ExcelState(
                    result = parsed,
                    phoneCol = parsed.detectedPhoneCol,
                    nameCol = parsed.detectedNameCol,
                    idCol = parsed.detectedIdCol,
                    isLoading = false
                )
            } catch (e: Exception) {
                emitToast(e.localizedMessage ?: "خطا در خواندن فایل اکسل")
            }
        }
    }

    fun updateContactsExcelMapping(phoneCol: Int, nameCol: Int?, idCol: Int?) {
        _contactsExcelImportState.update {
            it?.copy(phoneCol = phoneCol, nameCol = nameCol, idCol = idCol)
        }
    }

    fun dismissContactsExcelDialog() {
        _contactsExcelImportState.value = null
    }

    fun confirmContactsExcelImport(groupId: Long?) {
        val state = _contactsExcelImportState.value ?: return
        val parsed = state.result ?: return
        val settings = _savedSettings.value
        viewModelScope.launch {
            val targetGroupId = ensureTargetGroupId(groupId)
            val newContacts = parsed.rows.mapNotNull { row ->
                val rawPhone = row.getOrElse(state.phoneCol) { "" }.trim()
                if (rawPhone.isBlank()) return@mapNotNull null
                val phone = PhoneNumberNormalizer.normalize(
                    rawInput = rawPhone,
                    country = settings.defaultCountry,
                    useInternationalFormat = settings.useInternationalFormat,
                    smartNormalizeEnabled = settings.smartNormalizeEnabled
                ).normalized.ifBlank { rawPhone }
                val name = state.nameCol?.let { row.getOrElse(it) { "" }.trim() }.orEmpty().ifBlank { "بدون نام" }
                val natId = state.idCol?.let { row.getOrElse(it) { "" }.trim() }.orEmpty()
                Contact(groupId = targetGroupId, name = name, phone = phone, nationalId = natId)
            }
            if (newContacts.isNotEmpty()) {
                repository.insertContacts(newContacts)
            }
            _contactsExcelImportState.value = null
            emitToast("${PersianUtils.toPersianDigits(newContacts.size.toString())} مخاطب به گروه اضافه شد")
        }
    }

    private suspend fun ensureTargetGroupId(preferredGroupId: Long?): Long {
        if (preferredGroupId != null) return preferredGroupId
        val existing = repository.getAllGroupsSync()
        if (existing.isNotEmpty()) return existing.first().id
        return repository.insertGroup(ContactGroup(name = "گروه عمومی"))
    }

    // --- Templates Tab Actions ---
    fun useTemplateInSend(template: SmsTemplate) {
        _messageDraft.value = template.content
        _currentTab.value = AfraTab.SEND
        emitToast("قالب «${template.title}» در بخش ارسال قرار گرفت")
    }

    fun addTemplate(title: String, content: String) {
        if (title.isBlank() || content.isBlank()) return
        val detectedTags = Regex("<([^<>]+)>").findAll(content).map { it.value }.distinct().joinToString(",")
        viewModelScope.launch {
            repository.insertTemplate(
                SmsTemplate(title = title.trim(), content = content.trim(), tags = detectedTags)
            )
            emitToast("قالب جدید ذخیره شد")
        }
    }

    fun deleteTemplate(id: Long) {
        viewModelScope.launch {
            repository.deleteTemplateById(id)
            emitToast("قالب حذف شد")
        }
    }

    // --- History Tab Actions ---
    fun setHistoryFilter(filter: HistoryFilter) {
        _historyFilter.value = filter
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearAllLogs()
            emitToast("تاریخچه ارسال پاکسازی شد")
        }
    }

    // --- Settings & Backup Actions ---
    fun updateDraftSettings(transform: (AppSettings) -> AppSettings) {
        _draftSettings.update { transform(it) }
        _settingsSavedBanner.value = false
    }

    fun saveDraftSettings() {
        val current = _draftSettings.value
        val enforced = current.copy(
            quotaCount = current.quotaCount.coerceAtLeast(1),
            quotaMinutes = current.quotaMinutes.coerceAtLeast(1),
            directDelaySeconds = current.directDelaySeconds.coerceAtLeast(AppSettings.MIN_SAFE_DELAY_SECONDS)
        )
        settingsManager.save(enforced)
        _savedSettings.value = enforced
        _draftSettings.value = enforced
        _selectedSimSubId.value = enforced.defaultSimSubId
        _settingsSavedBanner.value = true
        emitToast("تنظیمات با موفقیت ذخیره شد")
    }

    fun exportBackupJson() {
        viewModelScope.launch {
            try {
                BackupRestoreHelper.exportJsonBackupAndShare(appContext, repository, settingsManager)
            } catch (e: Exception) {
                emitToast("خطا در تهیه پشتیبان: ${e.localizedMessage ?: "نامشخص"}")
            }
        }
    }

    fun restoreBackupJson(uri: Uri) {
        viewModelScope.launch {
            try {
                val summary = BackupRestoreHelper.restoreFromJsonUri(
                    appContext, uri, repository, settingsManager
                )
                _savedSettings.value = summary.restoredSettings
                _draftSettings.value = summary.restoredSettings
                _selectedSimSubId.value = summary.restoredSettings.defaultSimSubId
                emitToast(
                    "بازیابی کامل شد: ${PersianUtils.toPersianDigits(summary.contactsCount.toString())} مخاطب و ${PersianUtils.toPersianDigits(summary.templatesCount.toString())} قالب"
                )
            } catch (e: Exception) {
                emitToast("خطا در بازیابی فایل پشتیبان: ${e.localizedMessage ?: "فرمت نامعتبر"}")
            }
        }
    }

    fun exportContactsCsv() {
        viewModelScope.launch {
            try {
                BackupRestoreHelper.exportContactsCsvAndShare(appContext, repository)
            } catch (e: Exception) {
                emitToast("خطا در خروجی CSV: ${e.localizedMessage ?: "نامشخص"}")
            }
        }
    }

    fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    override fun onCleared() {
        super.onCleared()
        bulkSendJob?.cancel()
    }
}
