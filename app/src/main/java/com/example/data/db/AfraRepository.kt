package com.example.data.db

import kotlinx.coroutines.flow.Flow

class AfraRepository(private val database: AfraDatabase) {
    private val groupDao = database.contactGroupDao()
    private val contactDao = database.contactDao()
    private val templateDao = database.smsTemplateDao()
    private val logDao = database.messageLogDao()

    val groups: Flow<List<ContactGroup>> = groupDao.getAllGroups()
    val contacts: Flow<List<Contact>> = contactDao.getAllContacts()
    val templates: Flow<List<SmsTemplate>> = templateDao.getAllTemplates()
    val logs: Flow<List<MessageLog>> = logDao.getAllLogs()

    suspend fun insertGroup(group: ContactGroup): Long = groupDao.insertGroup(group)
    suspend fun deleteGroupById(id: Long) = groupDao.deleteGroupById(id)
    suspend fun getAllGroupsSync(): List<ContactGroup> = groupDao.getAllGroupsSync()

    suspend fun insertContact(contact: Contact): Long = contactDao.insertContact(contact)
    suspend fun insertContacts(contacts: List<Contact>): List<Long> = contactDao.insertContacts(contacts)
    suspend fun deleteContactById(id: Long) = contactDao.deleteContactById(id)
    suspend fun getAllContactsSync(): List<Contact> = contactDao.getAllContactsSync()

    suspend fun insertTemplate(template: SmsTemplate): Long = templateDao.insertTemplate(template)
    suspend fun deleteTemplateById(id: Long) = templateDao.deleteTemplateById(id)
    suspend fun getAllTemplatesSync(): List<SmsTemplate> = templateDao.getAllTemplatesSync()

    suspend fun insertLog(log: MessageLog): Long = logDao.insertLog(log)
    suspend fun clearAllLogs() = logDao.clearAllLogs()
    suspend fun getRecentLogsSync(limit: Int = 500): List<MessageLog> = logDao.getRecentLogsSync(limit)

    suspend fun replaceAllData(
        groups: List<Pair<Long, ContactGroup>>,
        contacts: List<Contact>,
        templates: List<SmsTemplate>,
        logs: List<MessageLog>
    ) {
        contactDao.deleteAllContacts()
        groupDao.deleteAllGroups()
        templateDao.deleteAllTemplates()
        logDao.clearAllLogs()

        val idMap = mutableMapOf<Long, Long>()
        for ((oldId, group) in groups) {
            val newId = groupDao.insertGroup(group.copy(id = 0L))
            idMap[oldId] = newId
        }

        val fallbackGroupId = idMap.values.firstOrNull() ?: groupDao.insertGroup(
            ContactGroup(name = "گروه بازیابی‌شده", description = "ایجاد خودکار هنگام بازیابی")
        )

        val remappedContacts = contacts.map { contact ->
            val mappedGroupId = idMap[contact.groupId] ?: fallbackGroupId
            contact.copy(id = 0L, groupId = mappedGroupId)
        }
        if (remappedContacts.isNotEmpty()) {
            contactDao.insertContacts(remappedContacts)
        }
        if (templates.isNotEmpty()) {
            templateDao.insertTemplates(templates.map { it.copy(id = 0L) })
        }
        if (logs.isNotEmpty()) {
            logDao.insertLogs(logs.map { it.copy(id = 0L) })
        }
    }
}
