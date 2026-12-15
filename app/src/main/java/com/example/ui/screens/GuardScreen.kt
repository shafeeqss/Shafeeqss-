package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.ScreenshotMonitor
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.SecurityPreferences
import com.example.ui.components.ReadinessRing
import com.example.ui.theme.LocalShieldColors

@Composable
fun GuardScreen(
    preferences: SecurityPreferences,
    readinessScore: Int,
    hasVaultAccount: Boolean,
    onToggleScreenshotProtection: (Boolean) -> Unit,
    onSelectClipboardTimer: (Int) -> Unit,
    onToggleTapToReveal: (Boolean) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleAuditNeverShare: (Boolean) -> Unit,
    onToggleAuditPreferApp2Fa: (Boolean) -> Unit,
    onToggleAuditSimPin: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val shieldColors = LocalShieldColors.current

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item(key = "guard_header") {
            Text(
                text = stringResource(R.string.guard_title),
                style = MaterialTheme.typography.headlineMedium
            )
        }

        item(key = "readiness_summary") {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, shieldColors.cardBorder.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(18.dp)
                ) {
                    ReadinessRing(score = readinessScore, size = 78.dp)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = when {
                                readinessScore >= 80 -> "Hardened OTP Defense"
                                readinessScore >= 50 -> "Strong Foundation"
                                else -> "Needs Hardening"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Enable device-level screenshot blocking, auto-wiping clipboard, and offline TOTP keys to maximize your OTP posture.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item(key = "device_hardening_card") {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Active Device Hardening",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    GuardToggleRow(
                        icon = Icons.Filled.ScreenshotMonitor,
                        title = "Block Screenshots & Screen Recording",
                        subtitle = "Enforces Android FLAG_SECURE across all OTP screens",
                        checked = preferences.screenshotProtection,
                        onCheckedChange = onToggleScreenshotProtection,
                        testTag = "toggle_screenshot_protection"
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )

                    GuardToggleRow(
                        icon = Icons.Filled.VisibilityOff,
                        title = "Tap-to-Reveal 2FA Codes",
                        subtitle = "Mask codes in public until you explicitly tap a card",
                        checked = preferences.tapToRevealCodes,
                        onCheckedChange = onToggleTapToReveal,
                        testTag = "toggle_tap_to_reveal"
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CleaningServices,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Clipboard Auto-Wipe",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Automatically clears copied OTP codes after a timeout",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf(0 to "Off", 15 to "15s", 30 to "30s", 60 to "60s").forEach { (sec, label) ->
                            FilterChip(
                                selected = preferences.clipboardAutoClearSeconds == sec,
                                onClick = { onSelectClipboardTimer(sec) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("clipboard_timer_${sec}s")
                            )
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { onSelectThemeMode(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        item(key = "hygiene_checklist") {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "OTP Defense Checklist",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    ChecklistRow(
                        title = "Never read or forward OTPs to callers",
                        subtitle = "Legitimate support agents never request one-time codes",
                        checked = preferences.auditNeverShareOtp,
                        onCheckedChange = onToggleAuditNeverShare
                    )
                    ChecklistRow(
                        title = "Migrated critical accounts from SMS to TOTP",
                        subtitle = "App-based TOTP keys resist SIM-swap hijacking",
                        checked = preferences.auditPreferApp2Fa,
                        onCheckedChange = onToggleAuditPreferApp2Fa
                    )
                    ChecklistRow(
                        title = "Carrier SIM PIN / Port-Out Lock enabled",
                        subtitle = "Protects your phone number from unauthorized transfers",
                        checked = preferences.auditSimPinEnabled,
                        onCheckedChange = onToggleAuditSimPin
                    )
                    ChecklistRow(
                        title = "At least one local 2FA key stored in Vault",
                        subtitle = if (hasVaultAccount) "Completed automatically" else "Add a key in the Vault tab",
                        checked = hasVaultAccount,
                        enabled = false,
                        onCheckedChange = {}
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun GuardToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun ChecklistRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 6.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = if (enabled) onCheckedChange else null,
            enabled = enabled
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
