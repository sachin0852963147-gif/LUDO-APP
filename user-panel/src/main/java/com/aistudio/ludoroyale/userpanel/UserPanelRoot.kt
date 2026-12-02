package com.aistudio.ludoroyale.userpanel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun UserPanelRoot(
    heroBannerPainter: Painter,
    onVersionSecretTrigger: () -> Unit = {},
    userViewModel: UserViewModel = viewModel()
) {
    val state by userViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.bannerMessage) {
        val msg = state.bannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            userViewModel.clearBanner()
        }
    }

    val activeGame = state.activeGame
    if (activeGame != null) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = Color(0xFF0A191C),
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                LudoBoardScreen(
                    gameState = activeGame,
                    onRollDice = userViewModel::rollHumanDice,
                    onMoveToken = userViewModel::moveHumanToken,
                    onExitGame = userViewModel::exitGame
                )
            }
        }
        return
    }

    val session = state.session
    if (session == null) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = Color(0xFF0A191C)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                UserAuthScreen(
                    heroBannerPainter = heroBannerPainter,
                    isLoading = state.isLoading,
                    bannerMessage = state.bannerMessage,
                    isErrorBanner = state.isErrorBanner,
                    onLogin = userViewModel::login,
                    onRegister = userViewModel::register,
                    onVersionSecretTrigger = onVersionSecretTrigger
                )
            }
        }
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A191C))
    ) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = Color(0xFF0A191C),
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = if (state.isErrorBanner) Color(0xFF7F1D1D) else Color(0xFF134E4A),
                        contentColor = Color.White
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = Color(0xFF0F2227),
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        UserTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                UserTab.PLAY -> Icons.Default.Casino
                                UserTab.DEPOSIT -> Icons.Default.AddCard
                                UserTab.WITHDRAW -> Icons.Default.AccountBalance
                                UserTab.LEDGER -> Icons.Default.ReceiptLong
                            }
                            NavigationBarItem(
                                selected = state.currentTab == tab,
                                onClick = { userViewModel.selectTab(tab) },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("user_nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = Color(0xFF0F2227)) {
                        UserTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                UserTab.PLAY -> Icons.Default.Casino
                                UserTab.DEPOSIT -> Icons.Default.AddCard
                                UserTab.WITHDRAW -> Icons.Default.AccountBalance
                                UserTab.LEDGER -> Icons.Default.ReceiptLong
                            }
                            NavigationRailItem(
                                selected = state.currentTab == tab,
                                onClick = { userViewModel.selectTab(tab) },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (state.currentTab) {
                        UserTab.PLAY -> UserLobbyScreen(
                            playerName = session.name,
                            wallet = state.wallet,
                            heroBannerPainter = heroBannerPainter,
                            onDepositClick = { userViewModel.selectTab(UserTab.DEPOSIT) },
                            onWithdrawClick = { userViewModel.selectTab(UserTab.WITHDRAW) },
                            onJoinTable = { tier ->
                                userViewModel.startLudoMatch(
                                    tableName = tier.title,
                                    mode = tier.mode,
                                    entryFeeRupees = tier.entryRupees,
                                    prizePoolRupees = tier.prizeRupees
                                )
                            }
                        )
                        UserTab.DEPOSIT -> UserDepositScreen(
                            activeUpi = state.activeUpi,
                            deposits = state.deposits,
                            isLoading = state.isLoading,
                            onSubmitDeposit = userViewModel::submitDeposit,
                            onToastMessage = { userViewModel.showMessage(it, isError = false) }
                        )
                        UserTab.WITHDRAW -> UserWithdrawalScreen(
                            wallet = state.wallet,
                            withdrawals = state.withdrawals,
                            isLoading = state.isLoading,
                            onSubmitWithdrawal = userViewModel::submitWithdrawal
                        )
                        UserTab.LEDGER -> UserWalletLedgerScreen(
                            session = session,
                            transactions = state.transactions,
                            matches = state.matches,
                            onLogout = userViewModel::logout,
                            onVersionSecretTrigger = onVersionSecretTrigger
                        )
                    }
                }
            }
        }
    }
}
