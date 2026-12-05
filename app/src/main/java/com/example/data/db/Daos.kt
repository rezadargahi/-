package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactGroupDao {
    @Query("SELECT * FROM contact_groups ORDER BY createdAt ASC")
    fun getAllGroups(): Flow<List<ContactGroup>>

    @Query("SELECT * FROM contact_groups ORDER BY createdAt ASC")
    suspend fun getAllGroupsSync(): List<ContactGroup>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: ContactGroup): Long

    @Query("DELETE FROM contact_groups WHERE id = :id")
    suspend fun deleteGroupById(id: Long)

    @Query("DELETE FROM contact_groups")
    suspend fun deleteAllGroups()
}

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY createdAt DESC, id DESC")
    fun getAllContacts(): Flow<List<Contact>>

    @Query("SELECT * FROM contacts WHERE groupId = :groupId ORDER BY createdAt DESC, id DESC")
    fun getContactsByGroup(groupId: Long): Flow<List<Contact>>

    @Query("SELECT * FROM contacts ORDER BY id ASC")
    suspend fun getAllContactsSync(): List<Contact>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: Contact): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContacts(contacts: List<Contact>): List<Long>

    @Query("DELETE FROM contacts WHERE id = :id")
    suspend fun deleteContactById(id: Long)

    @Query("DELETE FROM contacts")
    suspend fun deleteAllContacts()
}

@Dao
interface SmsTemplateDao {
    @Query("SELECT * FROM sms_templates ORDER BY createdAt DESC, id DESC")
    fun getAllTemplates(): Flow<List<SmsTemplate>>

    @Query("SELECT * FROM sms_templates ORDER BY id ASC")
    suspend fun getAllTemplatesSync(): List<SmsTemplate>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: SmsTemplate): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplates(templates: List<SmsTemplate>)

    @Query("DELETE FROM sms_templates WHERE id = :id")
    suspend fun deleteTemplateById(id: Long)

    @Query("DELETE FROM sms_templates")
    suspend fun deleteAllTemplates()
}

@Dao
interface MessageLogDao {
    @Query("SELECT * FROM message_logs ORDER BY timestamp DESC, id DESC")
    fun getAllLogs(): Flow<List<MessageLog>>

    @Query("SELECT * FROM message_logs ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun getRecentLogsSync(limit: Int = 500): List<MessageLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: MessageLog): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<MessageLog>)

    @Query("DELETE FROM message_logs")
    suspend fun clearAllLogs()
}
