package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.MessageLog
import com.example.viewmodel.AfraTab
import com.example.viewmodel.MainViewModel

@Composable
fun MainAppScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()

    val savedSettings by viewModel.savedSettings.collectAsStateWithLifecycle()
    val draftSettings by viewModel.draftSettings.collectAsStateWithLifecycle()
    val savedBannerVisible by viewModel.settingsSavedBanner.collectAsStateWithLifecycle()

    val activeSims by viewModel.activeSims.collectAsStateWithLifecycle()
    val selectedSimSubId by viewModel.selectedSimSubId.collectAsStateWithLifecycle()

    val recipientSource by viewModel.recipientSource.collectAsStateWithLifecycle()
    val manualNumbersText by viewModel.manualNumbersText.collectAsStateWithLifecycle()
    val selectedSendGroupId by viewModel.selectedSendGroupId.collectAsStateWithLifecycle()
    val messageDraft by viewModel.messageDraft.collectAsStateWithLifecycle()
    val previewIndex by viewModel.previewIndex.collectAsStateWithLifecycle()
    val excelState by viewModel.excelState.collectAsStateWithLifecycle()

    val selectedContactsGroupId by viewModel.selectedContactsGroupId.collectAsStateWithLifecycle()
    val contactsSearchQuery by viewModel.contactsSearchQuery.collectAsStateWithLifecycle()
    val deviceContacts by viewModel.deviceContacts.collectAsStateWithLifecycle()
    val isLoadingDeviceContacts by viewModel.isLoadingDeviceContacts.collectAsStateWithLifecycle()
    val contactsExcelState by viewModel.contactsExcelImportState.collectAsStateWithLifecycle()

    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val bulkProgress by viewModel.bulkProgress.collectAsStateWithLifecycle()

    var pendingRetryLogs by remember { mutableStateOf<List<MessageLog>?>(null) }

    val recipients = remember(
        recipientSource,
        manualNumbersText,
        selectedSendGroupId,
        groups,
        contacts,
        excelState,
        savedSettings
    ) {
        viewModel.computeRecipients()
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        viewModel.refreshActiveSims()
        val smsGranted = permissions[Manifest.permission.SEND_SMS] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        if (smsGranted) {
            val retryList = pendingRetryLogs
            if (retryList != null) {
                pendingRetryLogs = null
                viewModel.retryFailedLogs(retryList)
            } else {
                viewModel.startBulkSend(recipients, messageDraft)
            }
        } else {
            pendingRetryLogs = null
            viewModel.emitToast("برای ارسال پیامک، مجوز SEND_SMS ضروری است")
        }
    }

    val phoneStateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.refreshActiveSims()
        }
    }

    LaunchedEffect(Unit) {
        val hasPhoneState = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPhoneState) {
            phoneStateLauncher.launch(Manifest.permission.READ_PHONE_STATE)
        } else {
            viewModel.refreshActiveSims()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = currentTab != AfraTab.SEND) {
        viewModel.selectTab(AfraTab.SEND)
    }

    fun launchBulkWithPermissionCheck(retryLogs: List<MessageLog>? = null) {
        val hasSms = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (hasSms) {
            if (retryLogs != null) {
                viewModel.retryFailedLogs(retryLogs)
            } else {
                viewModel.startBulkSend(recipients, messageDraft)
            }
        } else {
            pendingRetryLogs = retryLogs
            smsPermissionLauncher.launch(
                arrayOf(Manifest.permission.SEND_SMS, Manifest.permission.READ_PHONE_STATE)
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            AfraTopBar(
                activeSimLabel = viewModel.activeSimDisplayLabel(),
                onSimBadgeClick = { viewModel.selectTab(AfraTab.SETTINGS) }
            )
        },
        bottomBar = {
            AfraBottomNavBar(
                currentTab = currentTab,
                onSelectTab = { viewModel.selectTab(it) }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                when (tab) {
                    AfraTab.SEND -> SendSmsScreen(
                        recipientSource = recipientSource,
                        manualNumbersText = manualNumbersText,
                        selectedSendGroupId = selectedSendGroupId,
                        groups = groups,
                        contacts = contacts,
                        excelState = excelState,
                        templates = templates,
                        messageDraft = messageDraft,
                        previewIndex = previewIndex,
                        activeSims = activeSims,
                        selectedSimSubId = selectedSimSubId,
                        settings = savedSettings,
                        recipients = recipients,
                        onSelectSource = viewModel::setRecipientSource,
                        onManualTextChange = viewModel::setManualNumbersText,
                        onSelectGroup = viewModel::setSelectedSendGroupId,
                        onGoToExcelTab = { viewModel.selectTab(AfraTab.EXCEL) },
                        onMessageChange = viewModel::setMessageDraft,
                        onAppendTag = viewModel::appendTagToDraft,
                        onPreviewIndexChange = viewModel::setPreviewIndex,
                        onSelectSim = viewModel::selectSendSim,
                        onRequestBulkSend = { launchBulkWithPermissionCheck() }
                    )

                    AfraTab.EXCEL -> ExcelImportScreen(
                        excelState = excelState,
                        onPickExcelUri = viewModel::parseExcelFile,
                        onShareSample = viewModel::shareSampleExcelFile,
                        onUpdateMapping = viewModel::updateExcelMapping,
                        onSendToExcelList = viewModel::sendToExcelList,
                        onSaveToGroup = viewModel::saveExcelListAsGroup
                    )

                    AfraTab.CONTACTS -> ContactsScreen(
                        groups = groups,
                        contacts = contacts,
                        selectedGroupId = selectedContactsGroupId,
                        searchQuery = contactsSearchQuery,
                        deviceContacts = deviceContacts,
                        isLoadingDeviceContacts = isLoadingDeviceContacts,
                        contactsExcelState = contactsExcelState,
                        onSelectGroup = viewModel::selectContactsGroup,
                        onSearchChange = viewModel::setContactsSearchQuery,
                        onCreateGroup = viewModel::createGroup,
                        onDeleteGroup = viewModel::deleteGroup,
                        onSendToGroup = viewModel::sendToContactsGroup,
                        onAddContact = viewModel::addSingleContact,
                        onDeleteContact = viewModel::deleteContact,
                        onLoadDeviceContacts = viewModel::loadDeviceContacts,
                        onImportDeviceContacts = viewModel::importDeviceContacts,
                        onPickExcelForContacts = viewModel::parseExcelForContactsDialog,
                        onUpdateContactsExcelMapping = viewModel::updateContactsExcelMapping,
                        onConfirmContactsExcelImport = viewModel::confirmContactsExcelImport,
                        onDismissContactsExcelDialog = viewModel::dismissContactsExcelDialog,
                        onShareSample = viewModel::shareSampleExcelFile,
                        onPermissionDeniedMessage = viewModel::emitToast
                    )

                    AfraTab.TEMPLATES -> TemplatesScreen(
                        templates = templates,
                        onUseTemplate = viewModel::useTemplateInSend,
                        onAddTemplate = viewModel::addTemplate,
                        onDeleteTemplate = viewModel::deleteTemplate
                    )

                    AfraTab.HISTORY -> HistoryScreen(
                        logs = logs,
                        filter = historyFilter,
                        onSelectFilter = viewModel::setHistoryFilter,
                        onRetryFailed = { failedList -> launchBulkWithPermissionCheck(failedList) },
                        onClearHistory = viewModel::clearHistory
                    )

                    AfraTab.SETTINGS -> SettingsScreen(
                        draftSettings = draftSettings,
                        savedBannerVisible = savedBannerVisible,
                        activeSims = activeSims,
                        onUpdateDraft = viewModel::updateDraftSettings,
                        onSaveSettings = viewModel::saveDraftSettings,
                        onExportBackupJson = viewModel::exportBackupJson,
                        onRestoreBackupJson = viewModel::restoreBackupJson,
                        onExportContactsCsv = viewModel::exportContactsCsv
                    )
                }
            }
        }
    }

    BulkProgressDialog(
        state = bulkProgress,
        onTogglePause = viewModel::togglePauseBulkSend,
        onCancel = viewModel::cancelBulkSend,
        onDismiss = viewModel::dismissBulkProgressDialog
    )
}
