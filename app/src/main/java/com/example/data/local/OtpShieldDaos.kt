package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TotpAccountDao {
    @Query("SELECT * FROM totp_accounts ORDER BY isPinned DESC, issuer ASC, accountName ASC")
    fun observeAll(): Flow<List<TotpAccountEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: TotpAccountEntity): Long

    @Update
    suspend fun update(account: TotpAccountEntity)

    @Query("UPDATE totp_accounts SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM totp_accounts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ScanRecordDao {
    @Query("SELECT * FROM scan_records ORDER BY scannedAt DESC LIMIT 50")
    fun observeRecent(): Flow<List<ScanRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: ScanRecordEntity): Long

    @Query("DELETE FROM scan_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM scan_records")
    suspend fun clearAll()
}

@Dao
interface SenderRuleDao {
    @Query("SELECT * FROM sender_rules ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SenderRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: SenderRuleEntity): Long

    @Query("DELETE FROM sender_rules WHERE id = :id")
    suspend fun deleteById(id: Long)
}
