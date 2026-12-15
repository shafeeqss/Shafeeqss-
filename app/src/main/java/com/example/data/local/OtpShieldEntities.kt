package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "totp_accounts")
data class TotpAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val issuer: String,
    val accountName: String,
    val secretBase32: String,
    val digits: Int = 6,
    val periodSeconds: Int = 30,
    val algorithm: String = "SHA1",
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "scan_records")
data class ScanRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val senderLabel: String,
    val messageSnippet: String,
    val extractedOtp: String?,
    val riskScore: Int,
    val verdictName: String,
    val summaryReason: String,
    val scannedAt: Long = System.currentTimeMillis()
)

enum class RuleType {
    TRUSTED,
    BLOCKED
}

@Entity(tableName = "sender_rules")
data class SenderRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pattern: String,
    val type: RuleType,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
