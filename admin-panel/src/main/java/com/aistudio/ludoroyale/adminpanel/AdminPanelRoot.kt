package com.aistudio.ludoroyale.adminpanel

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelRoot(
    adminBannerPainter: Painter,
    adminViewModel: AdminViewModel = viewModel()
) {
    val state by adminViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.bannerMessage) {
        val msg = state.bannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            adminViewModel.clearBanner()
        }
    }

    val session = state.session
    if (session == null) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = Color(0xFF090E1A)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AdminLoginScreen(
                    adminBannerPainter = adminBannerPainter,
                    isLoading = state.isLoading,
                    bannerMessage = state.bannerMessage,
                    isErrorBanner = state.isErrorBanner,
                    onLogin = adminViewModel::loginAdmin
                )
            }
        }
        return
    }

    val allowedTabs = state.allowedTabs

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090E1A))
    ) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = Color(0xFF090E1A),
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF0F172A),
                        titleContentColor = Color.White
                    ),
                    title = {
                        Column {
                            Text(
                                text = "Ludo Admin • ${session.name}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = session.role.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF59E0B)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = adminViewModel::logoutAdmin,
                            modifier = Modifier.testTag("admin_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Admin Sign Out",
                                tint = Color(0xFFFCA5A5)
                            )
                        }
                    }
                )
            },
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = if (state.isErrorBanner) Color(0xFF7F1D1D) else Color(0xFF065F46),
                        contentColor = Color.White
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    Surface(
                        color = Color(0xFF0F172A),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            allowedTabs.forEach { tab ->
                                FilterChip(
                                    selected = state.currentTab == tab,
                                    onClick = { adminViewModel.selectTab(tab) },
                                    leadingIcon = {
                                        Icon(tabIcon(tab), contentDescription = tab.label)
                                    },
                                    label = { Text(tab.label) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("admin_nav_${tab.name.lowercase()}")
                                )
                            }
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
                    NavigationRail(containerColor = Color(0xFF0F172A)) {
                        allowedTabs.forEach { tab ->
                            NavigationRailItem(
                                selected = state.currentTab == tab,
                                onClick = { adminViewModel.selectTab(tab) },
                                icon = { Icon(tabIcon(tab), contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (state.currentTab) {
                        AdminTab.OVERVIEW -> AdminOverviewScreen(
                            session = session,
                            stats = state.stats
                        )
                        AdminTab.DEPOSITS -> AdminDepositsScreen(
                            deposits = state.deposits,
                            duplicateUtrMap = state.duplicateUtrMap,
                            onApprove = adminViewModel::approveDeposit,
                            onReject = adminViewModel::rejectDeposit
                        )
                        AdminTab.WITHDRAWALS -> AdminWithdrawalsScreen(
                            withdrawals = state.withdrawals,
                            onApprove = adminViewModel::approveWithdrawal,
                            onReject = adminViewModel::rejectWithdrawal
                        )
                        AdminTab.UPI -> AdminUpiSettingsScreen(
                            activeUpi = state.activeUpi,
                            onSaveUpi = adminViewModel::updateUpiSettings
                        )
                        AdminTab.USERS -> AdminUsersScreen(
                            users = state.users,
                            onToggleBlock = adminViewModel::setUserBlocked
                        )
                        AdminTab.REPORTS -> AdminReportsScreen(
                            matches = state.matches,
                            transactions = state.transactions
                        )
                        AdminTab.ADMINS -> AdminSubAdminsScreen(
                            admins = state.admins,
                            onCreateSubAdmin = adminViewModel::createSubAdmin,
                            onUpdateSubAdmin = adminViewModel::updateSubAdmin,
                            onDeleteSubAdmin = adminViewModel::deleteSubAdmin
                        )
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: AdminTab) = when (tab) {
    AdminTab.OVERVIEW -> Icons.Default.Dashboard
    AdminTab.DEPOSITS -> Icons.Default.RequestQuote
    AdminTab.WITHDRAWALS -> Icons.Default.AccountBalance
    AdminTab.UPI -> Icons.Default.QrCode2
    AdminTab.USERS -> Icons.Default.Group
    AdminTab.REPORTS -> Icons.Default.Assessment
    AdminTab.ADMINS -> Icons.Default.AdminPanelSettings
}
