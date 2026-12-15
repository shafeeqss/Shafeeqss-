package com.example.ui.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.analyzer.OtpAnalysisResult
import com.example.crypto.TotpAlgorithm
import com.example.crypto.TotpGenerator
import com.example.data.local.OtpShieldDatabase
import com.example.data.local.RuleType
import com.example.data.local.ScanRecordEntity
import com.example.data.local.SenderRuleEntity
import com.example.data.local.TotpAccountEntity
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.SecurityPreferences
import com.example.data.preferences.SecurityPreferencesRepository
import com.example.data.repository.OtpShieldRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class ShieldTab {
    SHIELD,
    VAULT,
    RULES,
    GUARD
}

data class ClipboardCountdownState(
    val label: String,
    val secondsRemaining: Int,
    val totalSeconds: Int
)

class OtpShieldViewModel(application: Application) : AndroidViewModel(application) {

    private val database = OtpShieldDatabase.getInstance(application)
    private val repository = OtpShieldRepository(
        totpAccountDao = database.totpAccountDao(),
        scanRecordDao = database.scanRecordDao(),
        senderRuleDao = database.senderRuleDao()
    )
    private val prefsRepo = SecurityPreferencesRepository(application)

    val accounts: StateFlow<List<TotpAccountEntity>> = repository.accounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val scanHistory: StateFlow<List<ScanRecordEntity>> = repository.scanHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val senderRules: StateFlow<List<SenderRuleEntity>> = repository.senderRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val preferences: StateFlow<SecurityPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SecurityPreferences())

    private val _selectedTab = MutableStateFlow(ShieldTab.SHIELD)
    val selectedTab: StateFlow<ShieldTab> = _selectedTab.asStateFlow()

    private val _epochSeconds = MutableStateFlow(System.currentTimeMillis() / 1000L)
    val epochSeconds: StateFlow<Long> = _epochSeconds.asStateFlow()

    private val _messageInput = MutableStateFlow("")
    val messageInput: StateFlow<String> = _messageInput.asStateFlow()

    private val _senderInput = MutableStateFlow("")
    val senderInput: StateFlow<String> = _senderInput.asStateFlow()

    private val _currentAnalysis = MutableStateFlow<OtpAnalysisResult?>(null)
    val currentAnalysis: StateFlow<OtpAnalysisResult?> = _currentAnalysis.asStateFlow()

    private val _vaultSearchQuery = MutableStateFlow("")
    val vaultSearchQuery: StateFlow<String> = _vaultSearchQuery.asStateFlow()

    private val _revealedAccountIds = MutableStateFlow<Set<Long>>(emptySet())
    val revealedAccountIds: StateFlow<Set<Long>> = _revealedAccountIds.asStateFlow()

    private val _clipboardTimer = MutableStateFlow<ClipboardCountdownState?>(null)
    val clipboardTimer: StateFlow<ClipboardCountdownState?> = _clipboardTimer.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var clipboardJob: Job? = null

    init {
        viewModelScope.launch {
            while (isActive) {
                val nowMs = System.currentTimeMillis()
                _epochSeconds.value = nowMs / 1000L
                val delayMs = 1000L - (nowMs % 1000L)
                delay(delayMs.coerceAtLeast(100L))
            }
        }
    }

    fun selectTab(tab: ShieldTab) {
        _selectedTab.value = tab
    }

    fun updateMessageInput(value: String) {
        _messageInput.value = value
    }

    fun updateSenderInput(value: String) {
        _senderInput.value = value
    }

    fun clearMessageInput() {
        _messageInput.value = ""
        _senderInput.value = ""
        _currentAnalysis.value = null
    }

    fun onIncomingSharedText(sharedText: String) {
        val cleaned = sharedText.trim()
        if (cleaned.isEmpty()) return
        _selectedTab.value = ShieldTab.SHIELD
        _messageInput.value = cleaned
        analyzeCurrentMessage()
    }

    fun loadSampleAndAnalyze(sender: String, sampleMessage: String) {
        _senderInput.value = sender
        _messageInput.value = sampleMessage
        analyzeCurrentMessage()
    }

    fun analyzeCurrentMessage() {
        val text = _messageInput.value.trim()
        if (text.isEmpty()) {
            showStatus("Paste or enter an OTP message first")
            return
        }
        viewModelScope.launch {
            val result = repository.analyzeAndRecord(
                message = text,
                sender = _senderInput.value,
                currentRules = senderRules.value
            )
            _currentAnalysis.value = result
        }
    }

    fun deleteScanRecord(id: Long) {
        viewModelScope.launch {
            repository.deleteScanRecord(id)
        }
    }

    fun clearScanHistory() {
        viewModelScope.launch {
            repository.clearScanHistory()
            showStatus("Scan history cleared")
        }
    }

    fun updateVaultSearch(query: String) {
        _vaultSearchQuery.value = query
    }

    fun toggleRevealAccount(id: Long) {
        val current = _revealedAccountIds.value
        _revealedAccountIds.value = if (id in current) current - id else current + id
    }

    fun addTotpAccount(
        issuer: String,
        accountName: String,
        secretBase32: String,
        digits: Int,
        periodSeconds: Int,
        algorithm: TotpAlgorithm
    ): Boolean {
        if (!TotpGenerator.isValidBase32(secretBase32)) {
            showStatus("Secret key must be valid Base32 (A-Z, 2-7, at least 8 chars)")
            return false
        }
        viewModelScope.launch {
            repository.addAccount(
                issuer = issuer,
                accountName = accountName,
                secretBase32 = secretBase32,
                digits = digits,
                periodSeconds = periodSeconds,
                algorithm = algorithm
            )
            showStatus("Added ${issuer.ifBlank { "Account" }} to 2FA Vault")
        }
        return true
    }

    fun togglePinAccount(account: TotpAccountEntity) {
        viewModelScope.launch {
            repository.toggleAccountPin(account)
        }
    }

    fun deleteAccount(id: Long) {
        viewModelScope.launch {
            repository.deleteAccount(id)
            showStatus("Account removed from Vault")
        }
    }

    fun addSenderRule(pattern: String, type: RuleType, note: String = "") {
        val cleaned = pattern.trim()
        if (cleaned.isEmpty()) {
            showStatus("Enter a sender ID, brand, or domain")
            return
        }
        viewModelScope.launch {
            repository.addSenderRule(cleaned, type, note)
            val label = if (type == RuleType.TRUSTED) "Trusted" else "Blocked"
            showStatus("$label rule added for \"$cleaned\"")
        }
    }

    fun deleteSenderRule(id: Long) {
        viewModelScope.launch {
            repository.deleteSenderRule(id)
        }
    }

    fun copyOtpSecurely(code: String, label: String) {
        val context = getApplication<Application>()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("OTP Code", code)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        clipboard.setPrimaryClip(clip)

        val autoClearSeconds = preferences.value.clipboardAutoClearSeconds
        clipboardJob?.cancel()
        if (autoClearSeconds > 0) {
            clipboardJob = viewModelScope.launch {
                for (sec in autoClearSeconds downTo 1) {
                    _clipboardTimer.value = ClipboardCountdownState(
                        label = label,
                        secondsRemaining = sec,
                        totalSeconds = autoClearSeconds
                    )
                    delay(1000L)
                }
                wipeClipboardNow(silent = false)
            }
        } else {
            _clipboardTimer.value = null
            showStatus("Copied $label code")
        }
    }

    fun wipeClipboardNow(silent: Boolean = false) {
        clipboardJob?.cancel()
        _clipboardTimer.value = null
        val context = getApplication<Application>()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            clipboard.clearPrimaryClip()
        } else {
            clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
        }
        if (!silent) {
            showStatus("Clipboard wiped for your safety")
        }
    }

    fun readClipboardText(): String? {
        val context = getApplication<Application>()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val item = clipboard.primaryClip?.getItemAt(0) ?: return null
        return item.coerceToText(context)?.toString()
    }

    fun setScreenshotProtection(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setScreenshotProtection(enabled) }
    }

    fun setClipboardAutoClearSeconds(seconds: Int) {
        viewModelScope.launch { prefsRepo.setClipboardAutoClearSeconds(seconds) }
    }

    fun setTapToRevealCodes(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setTapToRevealCodes(enabled)
            if (enabled) _revealedAccountIds.value = emptySet()
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setAuditNeverShare(checked: Boolean) {
        viewModelScope.launch { prefsRepo.setAuditNeverShare(checked) }
    }

    fun setAuditPreferApp2Fa(checked: Boolean) {
        viewModelScope.launch { prefsRepo.setAuditPreferApp2Fa(checked) }
    }

    fun setAuditSimPin(checked: Boolean) {
        viewModelScope.launch { prefsRepo.setAuditSimPin(checked) }
    }

    fun showStatus(message: String) {
        _statusBanner.value = message
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }
}
