package com.example

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ClipboardAutoWipeBanner
import com.example.ui.screens.AddTotpAccountSheet
import com.example.ui.screens.GuardScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.screens.ShieldScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.OtpShieldTheme
import com.example.ui.viewmodel.OtpShieldViewModel
import com.example.ui.viewmodel.ShieldTab

class MainActivity : ComponentActivity() {

    private val viewModel: OtpShieldViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()

            LaunchedEffect(preferences.screenshotProtection) {
                if (preferences.screenshotProtection) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            OtpShieldTheme(themeMode = preferences.themeMode) {
                OtpShieldRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!sharedText.isNullOrBlank()) {
                viewModel.onIncomingSharedText(sharedText)
            }
        }
    }
}

private data class NavDestination(
    val tab: ShieldTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navDestinations = listOf(
    NavDestination(
        tab = ShieldTab.SHIELD,
        labelRes = R.string.nav_shield,
        selectedIcon = Icons.Filled.Shield,
        unselectedIcon = Icons.Outlined.Shield,
        testTag = "nav_tab_shield"
    ),
    NavDestination(
        tab = ShieldTab.VAULT,
        labelRes = R.string.nav_vault,
        selectedIcon = Icons.Filled.Key,
        unselectedIcon = Icons.Outlined.Key,
        testTag = "nav_tab_vault"
    ),
    NavDestination(
        tab = ShieldTab.RULES,
        labelRes = R.string.nav_rules,
        selectedIcon = Icons.Filled.Policy,
        unselectedIcon = Icons.Outlined.Policy,
        testTag = "nav_tab_rules"
    ),
    NavDestination(
        tab = ShieldTab.GUARD,
        labelRes = R.string.nav_guard,
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_tab_guard"
    )
)

@Composable
private fun OtpShieldRoot(viewModel: OtpShieldViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val scanHistory by viewModel.scanHistory.collectAsStateWithLifecycle()
    val senderRules by viewModel.senderRules.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val epochSeconds by viewModel.epochSeconds.collectAsStateWithLifecycle()
    val messageInput by viewModel.messageInput.collectAsStateWithLifecycle()
    val senderInput by viewModel.senderInput.collectAsStateWithLifecycle()
    val currentAnalysis by viewModel.currentAnalysis.collectAsStateWithLifecycle()
    val vaultSearch by viewModel.vaultSearchQuery.collectAsStateWithLifecycle()
    val revealedIds by viewModel.revealedAccountIds.collectAsStateWithLifecycle()
    val clipboardTimer by viewModel.clipboardTimer.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var showAddAccountSheet by remember { mutableStateOf(false) }
    var showAddRuleDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearStatusBanner()
        }
    }

    // Return to Shield home screen before exiting the app when on secondary tabs
    BackHandler(enabled = selectedTab != ShieldTab.SHIELD) {
        viewModel.selectTab(ShieldTab.SHIELD)
    }

    val readinessScore = preferences.computeReadinessScore(hasVaultAccount = accounts.isNotEmpty())

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        navDestinations.forEach { dest ->
                            val selected = selectedTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                when (selectedTab) {
                    ShieldTab.VAULT -> {
                        FloatingActionButton(
                            onClick = { showAddAccountSheet = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_totp_account")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.vault_add_account)
                            )
                        }
                    }
                    ShieldTab.RULES -> {
                        FloatingActionButton(
                            onClick = { showAddRuleDialog = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_sender_rule")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.rules_add_action)
                            )
                        }
                    }
                    else -> Unit
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = selectedTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 680.dp)
                    ) {
                        ClipboardAutoWipeBanner(
                            state = clipboardTimer,
                            onWipeNow = { viewModel.wipeClipboardNow() }
                        )

                        Box(modifier = Modifier.weight(1f)) {
                            when (selectedTab) {
                                ShieldTab.SHIELD -> ShieldScreen(
                                    messageInput = messageInput,
                                    senderInput = senderInput,
                                    currentAnalysis = currentAnalysis,
                                    scanHistory = scanHistory,
                                    readinessScore = readinessScore,
                                    vaultCount = accounts.size,
                                    onMessageChange = viewModel::updateMessageInput,
                                    onSenderChange = viewModel::updateSenderInput,
                                    onPasteClipboard = {
                                        val pasted = viewModel.readClipboardText()
                                        if (pasted.isNullOrBlank()) {
                                            viewModel.showStatus("Clipboard is empty")
                                        } else {
                                            viewModel.updateMessageInput(pasted)
                                        }
                                    },
                                    onClearInput = viewModel::clearMessageInput,
                                    onInspect = viewModel::analyzeCurrentMessage,
                                    onTrySample = viewModel::loadSampleAndAnalyze,
                                    onCopyOtp = viewModel::copyOtpSecurely,
                                    onQuickAddRule = { pattern, type ->
                                        viewModel.addSenderRule(pattern, type)
                                    },
                                    onDeleteRecord = viewModel::deleteScanRecord,
                                    onClearHistory = viewModel::clearScanHistory
                                )

                                ShieldTab.VAULT -> VaultScreen(
                                    accounts = accounts,
                                    epochSeconds = epochSeconds,
                                    searchQuery = vaultSearch,
                                    tapToRevealEnabled = preferences.tapToRevealCodes,
                                    revealedAccountIds = revealedIds,
                                    onSearchChange = viewModel::updateVaultSearch,
                                    onToggleReveal = viewModel::toggleRevealAccount,
                                    onCopyCode = viewModel::copyOtpSecurely,
                                    onTogglePin = viewModel::togglePinAccount,
                                    onDeleteAccount = viewModel::deleteAccount,
                                    onOpenAddSheet = { showAddAccountSheet = true }
                                )

                                ShieldTab.RULES -> RulesScreen(
                                    rules = senderRules,
                                    onAddRule = viewModel::addSenderRule,
                                    onDeleteRule = viewModel::deleteSenderRule,
                                    showAddDialog = showAddRuleDialog,
                                    onDismissAddDialog = { showAddRuleDialog = false },
                                    onOpenAddDialog = { showAddRuleDialog = true }
                                )

                                ShieldTab.GUARD -> GuardScreen(
                                    preferences = preferences,
                                    readinessScore = readinessScore,
                                    hasVaultAccount = accounts.isNotEmpty(),
                                    onToggleScreenshotProtection = viewModel::setScreenshotProtection,
                                    onSelectClipboardTimer = viewModel::setClipboardAutoClearSeconds,
                                    onToggleTapToReveal = viewModel::setTapToRevealCodes,
                                    onSelectThemeMode = viewModel::setThemeMode,
                                    onToggleAuditNeverShare = viewModel::setAuditNeverShare,
                                    onToggleAuditPreferApp2Fa = viewModel::setAuditPreferApp2Fa,
                                    onToggleAuditSimPin = viewModel::setAuditSimPin
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddAccountSheet) {
        AddTotpAccountSheet(
            onDismiss = { showAddAccountSheet = false },
            onSave = viewModel::addTotpAccount
        )
    }
}
