package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ContactGroup::class,
        Contact::class,
        SmsTemplate::class,
        MessageLog::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AfraDatabase : RoomDatabase() {
    abstract fun contactGroupDao(): ContactGroupDao
    abstract fun contactDao(): ContactDao
    abstract fun smsTemplateDao(): SmsTemplateDao
    abstract fun messageLogDao(): MessageLogDao

    companion object {
        @Volatile
        private var INSTANCE: AfraDatabase? = null

        fun getInstance(context: Context): AfraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): AfraDatabase {
            return Room.databaseBuilder(
                context,
                AfraDatabase::class.java,
                "afra_sms_database"
            )
                .fallbackToDestructiveMigration(false)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            INSTANCE?.let { database ->
                                populateInitialData(database)
                            }
                        }
                    }
                })
                .build()
        }

        private suspend fun populateInitialData(database: AfraDatabase) {
            val groupDao = database.contactGroupDao()
            val templateDao = database.smsTemplateDao()

            if (groupDao.getAllGroupsSync().isEmpty()) {
                groupDao.insertGroup(
                    ContactGroup(
                        name = "مشتریان وفادار",
                        description = "گروه پیش‌فرض مشتریان ویژه افرا پیک"
                    )
                )
            }

            if (templateDao.getAllTemplatesSync().isEmpty()) {
                val now = System.currentTimeMillis()
                templateDao.insertTemplates(
                    listOf(
                        SmsTemplate(
                            title = "یادآوری ثبت‌نام",
                            content = "سلام <name> عزیز، ثبت‌نام شما با کد ملی <id> با موفقیت در سامانه ثبت شد. با تشکر از همراهی شما.",
                            tags = "<name>,<id>",
                            createdAt = now
                        ),
                        SmsTemplate(
                            title = "اطلاع‌رسانی پرداخت و فاکتور",
                            content = "کاربر گرامی <name>، صورتحساب مربوط به شماره <phone> صادر گردید. لطفاً جهت بررسی و پرداخت اقدام فرمایید.",
                            tags = "<name>,<phone>",
                            createdAt = now - 1000
                        ),
                        SmsTemplate(
                            title = "تبریک مناسبت و تخفیف",
                            content = "<name> گرامی، ضمن تبریک این مناسبت فرخنده، کد تخفیف ویژه برای خرید بعدی شما فعال شد. منتظر حضور سبزتان هستیم.",
                            tags = "<name>",
                            createdAt = now - 2000
                        ),
                        SmsTemplate(
                            title = "پیامک عمومی با نام",
                            content = "با سلام و احترام خدمت <name> گرامی (شماره: <phone>، شناسه: <id>)، این پیام جهت اطلاع‌رسانی ارسال گردید.",
                            tags = "<name>,<phone>,<id>",
                            createdAt = now - 3000
                        )
                    )
                )
            }
        }
    }
}
