package com.example.data.repository

import com.example.analyzer.OtpAnalysisResult
import com.example.analyzer.OtpSecurityAnalyzer
import com.example.crypto.TotpAlgorithm
import com.example.crypto.TotpGenerator
import com.example.data.local.RuleType
import com.example.data.local.ScanRecordDao
import com.example.data.local.ScanRecordEntity
import com.example.data.local.SenderRuleDao
import com.example.data.local.SenderRuleEntity
import com.example.data.local.TotpAccountDao
import com.example.data.local.TotpAccountEntity
import kotlinx.coroutines.flow.Flow

class OtpShieldRepository(
    private val totpAccountDao: TotpAccountDao,
    private val scanRecordDao: ScanRecordDao,
    private val senderRuleDao: SenderRuleDao
) {
    val accounts: Flow<List<TotpAccountEntity>> = totpAccountDao.observeAll()
    val scanHistory: Flow<List<ScanRecordEntity>> = scanRecordDao.observeRecent()
    val senderRules: Flow<List<SenderRuleEntity>> = senderRuleDao.observeAll()

    suspend fun addAccount(
        issuer: String,
        accountName: String,
        secretBase32: String,
        digits: Int,
        periodSeconds: Int,
        algorithm: TotpAlgorithm
    ) {
        totpAccountDao.insert(
            TotpAccountEntity(
                issuer = issuer.trim().ifBlank { "Service" },
                accountName = accountName.trim().ifBlank { "Account" },
                secretBase32 = TotpGenerator.sanitizeSecret(secretBase32),
                digits = digits,
                periodSeconds = periodSeconds,
                algorithm = algorithm.name
            )
        )
    }

    suspend fun toggleAccountPin(account: TotpAccountEntity) {
        totpAccountDao.setPinned(account.id, !account.isPinned)
    }

    suspend fun deleteAccount(id: Long) {
        totpAccountDao.deleteById(id)
    }

    suspend fun analyzeAndRecord(
        message: String,
        sender: String,
        currentRules: List<SenderRuleEntity>
    ): OtpAnalysisResult {
        val result = OtpSecurityAnalyzer.analyze(
            message = message,
            sender = sender,
            rules = currentRules
        )
        val topReason = result.signals.firstOrNull()?.title ?: result.verdict.label
        scanRecordDao.insert(
            ScanRecordEntity(
                senderLabel = result.senderLabel,
                messageSnippet = result.rawMessage.take(160),
                extractedOtp = result.extractedOtp,
                riskScore = result.riskScore,
                verdictName = result.verdict.name,
                summaryReason = topReason
            )
        )
        return result
    }

    suspend fun deleteScanRecord(id: Long) {
        scanRecordDao.deleteById(id)
    }

    suspend fun clearScanHistory() {
        scanRecordDao.clearAll()
    }

    suspend fun addSenderRule(pattern: String, type: RuleType, note: String) {
        val cleaned = pattern.trim()
        if (cleaned.isEmpty()) return
        senderRuleDao.insert(
            SenderRuleEntity(
                pattern = cleaned,
                type = type,
                note = note.trim()
            )
        )
    }

    suspend fun deleteSenderRule(id: Long) {
        senderRuleDao.deleteById(id)
    }
}
