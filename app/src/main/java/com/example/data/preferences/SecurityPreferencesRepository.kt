package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.securityDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "otp_shield_prefs"
)

enum class AppThemeMode(val label: String) {
    DARK("Obsidian Dark"),
    LIGHT("Daylight"),
    SYSTEM("System")
}

data class SecurityPreferences(
    val screenshotProtection: Boolean = true,
    val clipboardAutoClearSeconds: Int = 30,
    val tapToRevealCodes: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val auditNeverShareOtp: Boolean = true,
    val auditPreferApp2Fa: Boolean = false,
    val auditSimPinEnabled: Boolean = false
) {
    fun computeReadinessScore(hasVaultAccount: Boolean): Int {
        var score = 0
        if (screenshotProtection) score += 25
        if (clipboardAutoClearSeconds > 0) score += 20
        if (tapToRevealCodes) score += 15
        if (hasVaultAccount) score += 15
        if (auditNeverShareOtp) score += 10
        if (auditPreferApp2Fa) score += 8
        if (auditSimPinEnabled) score += 7
        return score.coerceIn(0, 100)
    }
}

class SecurityPreferencesRepository(private val context: Context) {

    private object Keys {
        val SCREENSHOT_PROTECTION = booleanPreferencesKey("screenshot_protection")
        val CLIPBOARD_AUTO_CLEAR = intPreferencesKey("clipboard_auto_clear_seconds")
        val TAP_TO_REVEAL = booleanPreferencesKey("tap_to_reveal_codes")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUDIT_NEVER_SHARE = booleanPreferencesKey("audit_never_share")
        val AUDIT_PREFER_APP_2FA = booleanPreferencesKey("audit_prefer_app_2fa")
        val AUDIT_SIM_PIN = booleanPreferencesKey("audit_sim_pin")
    }

    val preferencesFlow: Flow<SecurityPreferences> = context.securityDataStore.data.map { prefs ->
        SecurityPreferences(
            screenshotProtection = prefs[Keys.SCREENSHOT_PROTECTION] ?: true,
            clipboardAutoClearSeconds = prefs[Keys.CLIPBOARD_AUTO_CLEAR] ?: 30,
            tapToRevealCodes = prefs[Keys.TAP_TO_REVEAL] ?: false,
            themeMode = prefs[Keys.THEME_MODE]?.let { raw ->
                runCatching { AppThemeMode.valueOf(raw) }.getOrDefault(AppThemeMode.DARK)
            } ?: AppThemeMode.DARK,
            auditNeverShareOtp = prefs[Keys.AUDIT_NEVER_SHARE] ?: true,
            auditPreferApp2Fa = prefs[Keys.AUDIT_PREFER_APP_2FA] ?: false,
            auditSimPinEnabled = prefs[Keys.AUDIT_SIM_PIN] ?: false
        )
    }

    suspend fun setScreenshotProtection(enabled: Boolean) {
        context.securityDataStore.edit { it[Keys.SCREENSHOT_PROTECTION] = enabled }
    }

    suspend fun setClipboardAutoClearSeconds(seconds: Int) {
        context.securityDataStore.edit { it[Keys.CLIPBOARD_AUTO_CLEAR] = seconds }
    }

    suspend fun setTapToRevealCodes(enabled: Boolean) {
        context.securityDataStore.edit { it[Keys.TAP_TO_REVEAL] = enabled }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.securityDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAuditNeverShare(checked: Boolean) {
        context.securityDataStore.edit { it[Keys.AUDIT_NEVER_SHARE] = checked }
    }

    suspend fun setAuditPreferApp2Fa(checked: Boolean) {
        context.securityDataStore.edit { it[Keys.AUDIT_PREFER_APP_2FA] = checked }
    }

    suspend fun setAuditSimPin(checked: Boolean) {
        context.securityDataStore.edit { it[Keys.AUDIT_SIM_PIN] = checked }
    }
}
