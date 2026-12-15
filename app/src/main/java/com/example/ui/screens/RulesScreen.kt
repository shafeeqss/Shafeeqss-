package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.RuleType
import com.example.data.local.SenderRuleEntity
import com.example.ui.theme.LocalShieldColors

private enum class RuleFilter(val label: String) {
    ALL("All"),
    TRUSTED("Trusted"),
    BLOCKED("Blocked")
}

@Composable
fun RulesScreen(
    rules: List<SenderRuleEntity>,
    onAddRule: (pattern: String, type: RuleType, note: String) -> Unit,
    onDeleteRule: (Long) -> Unit,
    showAddDialog: Boolean,
    onDismissAddDialog: () -> Unit,
    onOpenAddDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(RuleFilter.ALL) }
    val filteredRules = remember(rules, activeFilter) {
        when (activeFilter) {
            RuleFilter.ALL -> rules
            RuleFilter.TRUSTED -> rules.filter { it.type == RuleType.TRUSTED }
            RuleFilter.BLOCKED -> rules.filter { it.type == RuleType.BLOCKED }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item(key = "rules_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.rules_title),
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Custom allowlists and blocklists applied live during every OTP inspection.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "rules_filters") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                RuleFilter.entries.forEach { filter ->
                    val count = when (filter) {
                        RuleFilter.ALL -> rules.size
                        RuleFilter.TRUSTED -> rules.count { it.type == RuleType.TRUSTED }
                        RuleFilter.BLOCKED -> rules.count { it.type == RuleType.BLOCKED }
                    }
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text("${filter.label} ($count)") },
                        modifier = Modifier.testTag("rules_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        if (filteredRules.isEmpty()) {
            item(key = "rules_empty") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Policy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No custom rules yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Add trusted banking domains or block scam short-codes to personalize your OTP Threat Shield.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onOpenAddDialog,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("rules_empty_add_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.rules_add_action))
                        }
                    }
                }
            }
        } else {
            items(filteredRules, key = { it.id }) { rule ->
                SenderRuleCard(
                    rule = rule,
                    onDelete = { onDeleteRule(rule.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    if (showAddDialog) {
        AddRuleDialog(
            onDismiss = onDismissAddDialog,
            onSave = { pattern, type, note ->
                onAddRule(pattern, type, note)
                onDismissAddDialog()
            }
        )
    }
}

@Composable
private fun SenderRuleCard(
    rule: SenderRuleEntity,
    onDelete: () -> Unit
) {
    val shieldColors = LocalShieldColors.current
    val isTrusted = rule.type == RuleType.TRUSTED
    val accent = if (isTrusted) shieldColors.safe else shieldColors.danger

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isTrusted) Icons.Filled.CheckCircle else Icons.Filled.Block,
                    contentDescription = rule.type.name,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = rule.pattern,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (rule.note.isNotBlank()) rule.note else if (isTrusted) "Trusted sender or domain" else "Blocked sender or domain",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete rule",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AddRuleDialog(
    onDismiss: () -> Unit,
    onSave: (pattern: String, type: RuleType, note: String) -> Unit
) {
    var pattern by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(RuleType.BLOCKED) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Sender / Domain Rule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedType == RuleType.BLOCKED,
                        onClick = { selectedType = RuleType.BLOCKED },
                        label = { Text("Blocked") },
                        modifier = Modifier.testTag("rule_type_blocked_chip")
                    )
                    FilterChip(
                        selected = selectedType == RuleType.TRUSTED,
                        onClick = { selectedType = RuleType.TRUSTED },
                        label = { Text("Trusted") },
                        modifier = Modifier.testTag("rule_type_trusted_chip")
                    )
                }

                OutlinedTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    label = { Text("Domain, Sender ID, or Keyword") },
                    placeholder = { Text("e.g. secure-check.xyz or chase.com") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rule_pattern_input")
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("Why this rule was added") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(pattern, selectedType, note) },
                enabled = pattern.isNotBlank(),
                modifier = Modifier.testTag("save_rule_button")
            ) {
                Text("Save Rule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
