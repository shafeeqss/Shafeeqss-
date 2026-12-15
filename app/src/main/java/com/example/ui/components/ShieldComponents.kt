package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.analyzer.RiskVerdict
import com.example.ui.theme.LocalShieldColors
import com.example.ui.theme.MonoBadgeTextStyle
import com.example.ui.viewmodel.ClipboardCountdownState

@Composable
fun ClipboardAutoWipeBanner(
    state: ClipboardCountdownState?,
    onWipeNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shieldColors = LocalShieldColors.current
    AnimatedVisibility(
        visible = state != null,
        enter = fadeIn(tween(200)) + expandVertically(),
        exit = fadeOut(tween(180)) + shrinkVertically(),
        modifier = modifier
    ) {
        if (state != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("clipboard_wipe_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CleaningServices,
                                contentDescription = "Clipboard auto-wipe active",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "${state.label} copied privately",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Auto-wiping clipboard in ${state.secondsRemaining}s",
                                style = MonoBadgeTextStyle,
                                color = shieldColors.safe
                            )
                        }
                    }
                    TextButton(
                        onClick = onWipeNow,
                        modifier = Modifier.testTag("wipe_clipboard_now_button")
                    ) {
                        Text(
                            text = "Wipe Now",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VerdictBadge(
    verdict: RiskVerdict,
    riskScore: Int,
    modifier: Modifier = Modifier
) {
    val shieldColors = LocalShieldColors.current
    val (fg, bg, icon) = when (verdict) {
        RiskVerdict.SAFE -> Triple(shieldColors.safe, shieldColors.safeContainer, Icons.Filled.GppGood)
        RiskVerdict.CAUTION -> Triple(shieldColors.caution, shieldColors.cautionContainer, Icons.Filled.GppMaybe)
        RiskVerdict.DANGER -> Triple(shieldColors.danger, shieldColors.dangerContainer, Icons.Filled.GppBad)
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = verdict.label,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "${verdict.label} · $riskScore/100",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = fg
            )
        }
    }
}

@Composable
fun TotpCountdownRing(
    remainingSeconds: Int,
    periodSeconds: Int,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val shieldColors = LocalShieldColors.current
    val targetFraction = (remainingSeconds.toFloat() / periodSeconds.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 350),
        label = "totp_ring_progress"
    )

    val ringColor: Color = when {
        remainingSeconds <= 5 -> shieldColors.danger
        remainingSeconds <= 10 -> shieldColors.caution
        else -> shieldColors.safe
    }
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = 4.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "${remainingSeconds}s",
            style = MaterialTheme.typography.labelSmall,
            color = ringColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ReadinessRing(
    score: Int,
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    val shieldColors = LocalShieldColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = (score / 100f).coerceIn(0f, 1f),
        animationSpec = tween(550),
        label = "readiness_score"
    )
    val accent = when {
        score >= 75 -> shieldColors.safe
        score >= 45 -> shieldColors.caution
        else -> shieldColors.danger
    }
    val track = MaterialTheme.colorScheme.outlineVariant

    Box(contentAlignment = Alignment.Center, modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = 6.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = "Readiness score $score percent",
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "$score%",
                style = MonoBadgeTextStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
