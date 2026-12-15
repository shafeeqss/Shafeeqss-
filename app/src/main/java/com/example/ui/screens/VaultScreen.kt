package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.crypto.TotpAlgorithm
import com.example.crypto.TotpGenerator
import com.example.data.local.TotpAccountEntity
import com.example.ui.components.TotpCountdownRing
import com.example.ui.theme.LocalShieldColors
import com.example.ui.theme.OtpCodeTextStyle

@Composable
fun VaultScreen(
    accounts: List<TotpAccountEntity>,
    epochSeconds: Long,
    searchQuery: String,
    tapToRevealEnabled: Boolean,
    revealedAccountIds: Set<Long>,
    onSearchChange: (String) -> Unit,
    onToggleReveal: (Long) -> Unit,
    onCopyCode: (code: String, label: String) -> Unit,
    onTogglePin: (TotpAccountEntity) -> Unit,
    onDeleteAccount: (Long) -> Unit,
    onOpenAddSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<TotpAccountEntity?>(null) }

    val filtered = remember(accounts, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) accounts
        else accounts.filter {
            it.issuer.lowercase().contains(q) || it.accountName.lowercase().contains(q)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item(key = "vault_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.vault_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Offline RFC 6238 Authenticator · ${accounts.size} keys",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (tapToRevealEnabled) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = "Privacy mask active",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Masked",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        if (accounts.isNotEmpty()) {
            item(key = "vault_search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search accounts"
                        )
                    },
                    placeholder = { Text("Search issuer or account") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_search_input")
                )
            }
        }

        if (accounts.isEmpty()) {
            item(key = "vault_empty") {
                VaultEmptyState(onAddClick = onOpenAddSheet)
            }
        } else if (filtered.isEmpty()) {
            item(key = "vault_no_match") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No 2FA accounts match \"$searchQuery\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { account ->
                val isRevealed = !tapToRevealEnabled || account.id in revealedAccountIds
                TotpAccountCard(
                    account = account,
                    epochSeconds = epochSeconds,
                    isRevealed = isRevealed,
                    tapToRevealEnabled = tapToRevealEnabled,
                    onToggleReveal = { onToggleReveal(account.id) },
                    onCopyCode = onCopyCode,
                    onTogglePin = { onTogglePin(account) },
                    onRequestDelete = { pendingDelete = account }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove ${target.issuer}?") },
            text = {
                Text(
                    "Make sure you have backup recovery codes saved before removing ${target.accountName} from this device."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAccount(target.id)
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun VaultEmptyState(onAddClick: () -> Unit) {
    val shieldColors = LocalShieldColors.current
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, shieldColors.cardBorder.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_vault_empty_1797263416918),
                contentDescription = "Secure offline 2FA padlock illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(156.dp)
                    .clip(RoundedCornerShape(28.dp))
            )
            Text(
                text = stringResource(R.string.vault_empty_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.vault_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onAddClick,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("vault_empty_add_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.vault_add_account))
            }
        }
    }
}

@Composable
private fun TotpAccountCard(
    account: TotpAccountEntity,
    epochSeconds: Long,
    isRevealed: Boolean,
    tapToRevealEnabled: Boolean,
    onToggleReveal: () -> Unit,
    onCopyCode: (code: String, label: String) -> Unit,
    onTogglePin: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val shieldColors = LocalShieldColors.current
    val algorithm = TotpAlgorithm.fromString(account.algorithm)
    val rawCode = remember(account.secretBase32, epochSeconds / account.periodSeconds, account.digits, algorithm) {
        TotpGenerator.generateCode(
            secretBase32 = account.secretBase32,
            timeSeconds = epochSeconds,
            periodSeconds = account.periodSeconds,
            digits = account.digits,
            algorithm = algorithm
        )
    }
    val remaining = TotpGenerator.remainingSeconds(epochSeconds, account.periodSeconds)
    val displayCode = if (isRevealed) {
        TotpGenerator.formatOtp(rawCode)
    } else {
        if (account.digits == 8) "•••• ••••" else "••• •••"
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            width = if (account.isPinned) 1.5.dp else 1.dp,
            color = if (account.isPinned) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            } else {
                shieldColors.cardBorder.copy(alpha = 0.5f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (tapToRevealEnabled && !isRevealed) {
                    onToggleReveal()
                } else {
                    onCopyCode(rawCode, account.issuer)
                }
            }
            .testTag("totp_card_${account.id}")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Text(
                            text = account.issuer.take(2).uppercase(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = account.issuer,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = account.accountName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (tapToRevealEnabled) {
                        IconButton(onClick = onToggleReveal) {
                            Icon(
                                imageVector = if (isRevealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (isRevealed) "Hide code" else "Reveal code",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = if (account.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (account.isPinned) "Unpin account" else "Pin account",
                            tint = if (account.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onRequestDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Remove account",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = displayCode,
                        style = OtpCodeTextStyle,
                        color = when {
                            !isRevealed -> MaterialTheme.colorScheme.onSurfaceVariant
                            remaining <= 5 -> shieldColors.danger
                            else -> MaterialTheme.colorScheme.primary
                        }
                    )
                    Text(
                        text = if (isRevealed) "Tap card to copy · ${algorithm.label}" else "Tap to reveal code",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { onCopyCode(rawCode, account.issuer) },
                        modifier = Modifier.testTag("copy_totp_${account.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy ${account.issuer} OTP",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    TotpCountdownRing(
                        remainingSeconds = remaining,
                        periodSeconds = account.periodSeconds
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTotpAccountSheet(
    onDismiss: () -> Unit,
    onSave: (
        issuer: String,
        accountName: String,
        secret: String,
        digits: Int,
        period: Int,
        algorithm: TotpAlgorithm
    ) -> Boolean
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var useUriMode by remember { mutableStateOf(false) }
    var otpAuthUri by remember { mutableStateOf("") }
    var issuer by remember { mutableStateOf("") }
    var accountName by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var digits by remember { mutableIntStateOf(6) }
    var period by remember { mutableIntStateOf(30) }
    var algorithm by remember { mutableStateOf(TotpAlgorithm.SHA1) }
    var uriError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "Add 2FA Authenticator Key",
                style = MaterialTheme.typography.headlineSmall
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = !useUriMode,
                    onClick = { useUriMode = false },
                    label = { Text("Manual Key") },
                    leadingIcon = {
                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("mode_manual_chip")
                )
                FilterChip(
                    selected = useUriMode,
                    onClick = { useUriMode = true },
                    label = { Text("otpauth:// URI") },
                    leadingIcon = {
                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("mode_uri_chip")
                )
            }

            if (useUriMode) {
                OutlinedTextField(
                    value = otpAuthUri,
                    onValueChange = {
                        otpAuthUri = it
                        uriError = null
                    },
                    label = { Text("Paste otpauth://totp/... URI") },
                    placeholder = { Text("otpauth://totp/GitHub:alex@example.com?secret=JBSWY3DPEHPK3PXP&issuer=GitHub") },
                    minLines = 3,
                    isError = uriError != null,
                    supportingText = uriError?.let { msg -> { Text(msg) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("otpauth_uri_input")
                )

                Button(
                    onClick = {
                        val parsed = TotpGenerator.parseOtpAuthUri(otpAuthUri)
                        if (parsed == null) {
                            uriError = "Invalid otpauth://totp/ URI or Base32 secret"
                        } else {
                            issuer = parsed.issuer
                            accountName = parsed.accountName
                            secret = parsed.secret
                            digits = parsed.digits
                            period = parsed.period
                            algorithm = parsed.algorithm
                            useUriMode = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("parse_uri_button")
                ) {
                    Text("Parse & Review Fields")
                }
            } else {
                OutlinedTextField(
                    value = issuer,
                    onValueChange = { issuer = it },
                    label = { Text("Service / Issuer") },
                    placeholder = { Text("e.g. GitHub, Google, AWS") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_issuer_input")
                )

                OutlinedTextField(
                    value = accountName,
                    onValueChange = { accountName = it },
                    label = { Text("Account / Email") },
                    placeholder = { Text("e.g. alex@company.com") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_account_input")
                )

                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it.uppercase() },
                    label = { Text("Base32 Secret Key") },
                    placeholder = { Text("e.g. JBSWY3DPEHPK3PXP") },
                    singleLine = true,
                    supportingText = {
                        val valid = secret.isBlank() || TotpGenerator.isValidBase32(secret)
                        Text(
                            if (valid) "Stored locally on this device only"
                            else "Must contain only A–Z and 2–7 (min 8 chars)"
                        )
                    },
                    isError = secret.isNotBlank() && !TotpGenerator.isValidBase32(secret),
                    trailingIcon = {
                        IconButton(
                            onClick = { secret = TotpGenerator.generateRandomSecret(20) },
                            modifier = Modifier.testTag("generate_random_secret_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Generate random Base32 key"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_secret_input")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    Text("Digits:", style = MaterialTheme.typography.labelLarge)
                    FilterChip(selected = digits == 6, onClick = { digits = 6 }, label = { Text("6") })
                    FilterChip(selected = digits == 8, onClick = { digits = 8 }, label = { Text("8") })
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Period:", style = MaterialTheme.typography.labelLarge)
                    FilterChip(selected = period == 30, onClick = { period = 30 }, label = { Text("30s") })
                    FilterChip(selected = period == 60, onClick = { period = 60 }, label = { Text("60s") })
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    Text("HMAC:", style = MaterialTheme.typography.labelLarge)
                    TotpAlgorithm.entries.forEach { algo ->
                        FilterChip(
                            selected = algorithm == algo,
                            onClick = { algorithm = algo },
                            label = { Text(algo.label) }
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (onSave(issuer, accountName, secret, digits, period, algorithm)) {
                                onDismiss()
                            }
                        },
                        enabled = issuer.isNotBlank() && TotpGenerator.isValidBase32(secret),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_totp_account_button")
                    ) {
                        Text("Save Key")
                    }
                }
            }
        }
    }
}
