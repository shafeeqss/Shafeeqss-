package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.analyzer.OtpAnalysisResult
import com.example.analyzer.RiskVerdict
import com.example.analyzer.SecuritySignal
import com.example.analyzer.SignalSeverity
import com.example.data.local.RuleType
import com.example.data.local.ScanRecordEntity
import com.example.ui.components.VerdictBadge
import com.example.ui.theme.LocalShieldColors
import com.example.ui.theme.MonoBadgeTextStyle
import com.example.ui.theme.OtpCodeTextStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ShieldScreen(
    messageInput: String,
    senderInput: String,
    currentAnalysis: OtpAnalysisResult?,
    scanHistory: List<ScanRecordEntity>,
    readinessScore: Int,
    vaultCount: Int,
    onMessageChange: (String) -> Unit,
    onSenderChange: (String) -> Unit,
    onPasteClipboard: () -> Unit,
    onClearInput: () -> Unit,
    onInspect: () -> Unit,
    onTrySample: (sender: String, message: String) -> Unit,
    onCopyOtp: (code: String, label: String) -> Unit,
    onQuickAddRule: (pattern: String, type: RuleType) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shieldColors = LocalShieldColors.current
    val threatsCaught = scanHistory.count { it.verdictName == RiskVerdict.DANGER.name }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item(key = "hero_banner") {
            ShieldHeroCard(
                readinessScore = readinessScore,
                threatsCaught = threatsCaught,
                vaultCount = vaultCount
            )
        }

        item(key = "inspector_card") {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, shieldColors.cardBorder.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "OTP Message Inspector",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        if (messageInput.isNotBlank() || senderInput.isNotBlank()) {
                            TextButton(
                                onClick = onClearInput,
                                modifier = Modifier.testTag("shield_clear_button")
                            ) {
                                Text(stringResource(R.string.shield_clear_action))
                            }
                        }
                    }

                    OutlinedTextField(
                        value = senderInput,
                        onValueChange = onSenderChange,
                        label = { Text("Sender ID or number (optional)") },
                        placeholder = { Text("e.g. CHASE, +1-800-555-0199") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shield_sender_input")
                    )

                    OutlinedTextField(
                        value = messageInput,
                        onValueChange = onMessageChange,
                        label = { Text(stringResource(R.string.shield_input_label)) },
                        placeholder = { Text(stringResource(R.string.shield_input_placeholder)) },
                        minLines = 3,
                        maxLines = 6,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shield_message_input")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onPasteClipboard,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("shield_paste_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentPaste,
                                contentDescription = "Paste from clipboard",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.shield_paste_action))
                        }

                        Button(
                            onClick = onInspect,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("shield_inspect_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.shield_analyze_action))
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Test analyzer with sample scenarios",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            AssistChip(
                                onClick = {
                                    onTrySample(
                                        "GitHub",
                                        "Your GitHub sign-in verification code is 482917. Never share this code with anyone."
                                    )
                                },
                                label = { Text("Legit OTP") },
                                modifier = Modifier.testTag("sample_legit_chip")
                            )
                            AssistChip(
                                onClick = {
                                    onTrySample(
                                        "PayPal Alert",
                                        "URGENT: PayPal account suspended in 5 minutes! Use code 739104 and verify immediately at http://paypal-verify.secure-check.xyz/login"
                                    )
                                },
                                label = { Text("Phishing Link") },
                                modifier = Modifier.testTag("sample_phish_chip")
                            )
                            AssistChip(
                                onClick = {
                                    onTrySample(
                                        "Bank Desk",
                                        "Unauthorized transaction detected. Read this code 619204 to our support agent on +1-800-555-0192 to confirm refund."
                                    )
                                },
                                label = { Text("Agent Trap") },
                                modifier = Modifier.testTag("sample_trap_chip")
                            )
                        }
                    }
                }
            }
        }

        item(key = "analysis_result") {
            AnimatedVisibility(
                visible = currentAnalysis != null,
                enter = fadeIn() + expandVertically()
            ) {
                currentAnalysis?.let { result ->
                    AnalysisVerdictCard(
                        result = result,
                        onCopyOtp = onCopyOtp,
                        onQuickAddRule = onQuickAddRule
                    )
                }
            }
        }

        item(key = "history_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Text(
                    text = "Recent Inspections",
                    style = MaterialTheme.typography.titleLarge
                )
                if (scanHistory.isNotEmpty()) {
                    TextButton(
                        onClick = onClearHistory,
                        modifier = Modifier.testTag("clear_history_button")
                    ) {
                        Text("Clear All")
                    }
                }
            }
        }

        if (scanHistory.isEmpty()) {
            item(key = "empty_history") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No inspected messages yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Paste any OTP SMS above or share text directly from your messaging app to OTP Shield.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(scanHistory, key = { it.id }) { record ->
                ScanHistoryRow(
                    record = record,
                    onCopyOtp = onCopyOtp,
                    onDelete = { onDeleteRecord(record.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ShieldHeroCard(
    readinessScore: Int,
    threatsCaught: Int,
    vaultCount: Int
) {
    val shieldColors = LocalShieldColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_shield_hero_1797263416545),
            contentDescription = "OTP Shield security banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            shieldColors.heroOverlayStart,
                            shieldColors.heroOverlayEnd
                        )
                    )
                )
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = shieldColors.safe.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, shieldColors.safe.copy(alpha = 0.45f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(shieldColors.safe)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ON-DEVICE SHIELD ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = shieldColors.safe
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.shield_hero_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = stringResource(R.string.shield_hero_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.80f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HeroStatChip(
                    label = "Readiness",
                    value = "$readinessScore%",
                    accent = shieldColors.safe,
                    modifier = Modifier.weight(1f)
                )
                HeroStatChip(
                    label = "Threats",
                    value = threatsCaught.toString(),
                    accent = if (threatsCaught > 0) shieldColors.danger else shieldColors.accentCyan,
                    modifier = Modifier.weight(1f)
                )
                HeroStatChip(
                    label = "2FA Keys",
                    value = vaultCount.toString(),
                    accent = shieldColors.accentCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = Color.Black.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun AnalysisVerdictCard(
    result: OtpAnalysisResult,
    onCopyOtp: (code: String, label: String) -> Unit,
    onQuickAddRule: (pattern: String, type: RuleType) -> Unit
) {
    val shieldColors = LocalShieldColors.current
    val borderAccent = when (result.verdict) {
        RiskVerdict.SAFE -> shieldColors.safe
        RiskVerdict.CAUTION -> shieldColors.caution
        RiskVerdict.DANGER -> shieldColors.danger
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.5.dp, borderAccent.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("analysis_verdict_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                VerdictBadge(verdict = result.verdict, riskScore = result.riskScore)
                Text(
                    text = result.senderLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (result.extractedOtp != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Column {
                            Text(
                                text = "ISOLATED OTP DIGITS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = result.extractedOtp,
                                style = OtpCodeTextStyle,
                                color = borderAccent
                            )
                        }
                        Button(
                            onClick = { onCopyOtp(result.extractedOtp, result.senderLabel) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (result.verdict == RiskVerdict.DANGER) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                contentColor = if (result.verdict == RiskVerdict.DANGER) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onPrimary
                                }
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("safe_copy_otp_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Safe copy OTP code",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Safe Copy")
                        }
                    }
                }
            }

            Text(
                text = result.recommendedAction,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Security Breakdown (${result.signals.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                result.signals.forEach { signal ->
                    SignalItemRow(signal = signal)
                }
            }

            val ruleTarget = result.extractedUrls.firstOrNull()?.let { url ->
                runCatching {
                    java.net.URI(if (url.startsWith("http")) url else "https://$url").host
                }.getOrNull()
            }?.takeIf { it.isNotBlank() } ?: result.senderLabel

            if (ruleTarget.isNotBlank() && ruleTarget != "Unknown Sender") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { onQuickAddRule(ruleTarget, RuleType.TRUSTED) },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_trust_rule_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = shieldColors.safe,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Trust", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onQuickAddRule(ruleTarget, RuleType.BLOCKED) },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_block_rule_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Block,
                            contentDescription = null,
                            tint = shieldColors.danger,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Block", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SignalItemRow(signal: SecuritySignal) {
    val shieldColors = LocalShieldColors.current
    val (icon, tint) = when (signal.severity) {
        SignalSeverity.POSITIVE -> Icons.Filled.CheckCircle to shieldColors.safe
        SignalSeverity.INFO -> Icons.Filled.Info to shieldColors.accentCyan
        SignalSeverity.WARNING -> Icons.Filled.Warning to shieldColors.caution
        SignalSeverity.CRITICAL -> Icons.Filled.Error to shieldColors.danger
    }

    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = signal.severity.name,
            tint = tint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = signal.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = signal.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ScanHistoryRow(
    record: ScanRecordEntity,
    onCopyOtp: (String, String) -> Unit,
    onDelete: () -> Unit
) {
    val verdict = runCatching { RiskVerdict.valueOf(record.verdictName) }.getOrDefault(RiskVerdict.CAUTION)
    val timeText = SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date(record.scannedAt))

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                VerdictBadge(verdict = verdict, riskScore = record.riskScore)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete inspection record",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Text(
                text = record.senderLabel,
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = record.messageSnippet,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (record.extractedOtp != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "OTP: ${record.extractedOtp}",
                        style = MonoBadgeTextStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = { onCopyOtp(record.extractedOtp, record.senderLabel) }) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy OTP",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy")
                    }
                }
            }
        }
    }
}
