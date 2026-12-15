package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class OtpShieldConverters {
    @TypeConverter
    fun fromRuleType(type: RuleType): String = type.name

    @TypeConverter
    fun toRuleType(value: String): RuleType =
        runCatching { RuleType.valueOf(value) }.getOrDefault(RuleType.BLOCKED)
}

@Database(
    entities = [
        TotpAccountEntity::class,
        ScanRecordEntity::class,
        SenderRuleEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(OtpShieldConverters::class)
abstract class OtpShieldDatabase : RoomDatabase() {
    abstract fun totpAccountDao(): TotpAccountDao
    abstract fun scanRecordDao(): ScanRecordDao
    abstract fun senderRuleDao(): SenderRuleDao

    companion object {
        @Volatile
        private var INSTANCE: OtpShieldDatabase? = null

        fun getInstance(context: Context): OtpShieldDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OtpShieldDatabase::class.java,
                    "otp_shield_vault.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
