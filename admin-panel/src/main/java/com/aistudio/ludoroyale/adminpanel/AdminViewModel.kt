package com.aistudio.ludoroyale.adminpanel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.ludoroyale.backend.api.LudoBackendApi
import com.aistudio.ludoroyale.backend.api.PlatformStats
import com.aistudio.ludoroyale.backend.db.AdminWithPermissions
import com.aistudio.ludoroyale.backend.db.DepositWithUser
import com.aistudio.ludoroyale.backend.db.MatchEntity
import com.aistudio.ludoroyale.backend.db.TransactionEntity
import com.aistudio.ludoroyale.backend.db.UpiSettingsEntity
import com.aistudio.ludoroyale.backend.db.UserWithWallet
import com.aistudio.ludoroyale.backend.db.WithdrawalWithUser
import com.aistudio.ludoroyale.backend.security.AdminPermission
import com.aistudio.ludoroyale.backend.security.AdminPermissionSet
import com.aistudio.ludoroyale.backend.security.AdminSession
import com.aistudio.ludoroyale.backend.security.ApiResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AdminTab(val label: String, val requiredPermission: AdminPermission?) {
    OVERVIEW("Overview", null),
    DEPOSITS("Deposits", AdminPermission.MANAGE_DEPOSITS),
    WITHDRAWALS("Payouts", AdminPermission.MANAGE_WITHDRAWALS),
    UPI("UPI", AdminPermission.MANAGE_UPI_SETTINGS),
    USERS("Users", AdminPermission.MANAGE_USERS),
    REPORTS("Reports", AdminPermission.VIEW_REPORTS_AND_MATCHES),
    ADMINS("Admins", AdminPermission.MANAGE_ADMINS)
}

data class AdminPanelUiState(
    val session: AdminSession? = null,
    val currentTab: AdminTab = AdminTab.OVERVIEW,
    val stats: PlatformStats = PlatformStats(),
    val activeUpi: UpiSettingsEntity? = null,
    val deposits: List<DepositWithUser> = emptyList(),
    val duplicateUtrMap: Map<String, Int> = emptyMap(),
    val withdrawals: List<WithdrawalWithUser> = emptyList(),
    val users: List<UserWithWallet> = emptyList(),
    val matches: List<MatchEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val admins: List<AdminWithPermissions> = emptyList(),
    val isLoading: Boolean = false,
    val bannerMessage: String? = null,
    val isErrorBanner: Boolean = false
) {
    val allowedTabs: List<AdminTab>
        get() {
            val s = session ?: return emptyList()
            return AdminTab.entries.filter { tab ->
                tab.requiredPermission == null || s.hasPermission(tab.requiredPermission)
            }
        }
}

class AdminViewModel(application: Application) : AndroidViewModel(application) {
    private val api = LudoBackendApi.getInstance(application)

    private val _uiState = MutableStateFlow(AdminPanelUiState())
    val uiState: StateFlow<AdminPanelUiState> = _uiState.asStateFlow()

    private var collectorsJob: Job? = null

    init {
        viewModelScope.launch {
            api.ensureSeeded()
        }
    }

    fun selectTab(tab: AdminTab) {
        val allowed = _uiState.value.allowedTabs
        if (tab in allowed) {
            _uiState.update { it.copy(currentTab = tab) }
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null, isErrorBanner = false) }
    }

    private fun showMessage(message: String, isError: Boolean = false) {
        _uiState.update { it.copy(bannerMessage = message, isErrorBanner = isError) }
    }

    fun loginAdmin(usernameOrEmail: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, bannerMessage = null) }
            when (val res = api.loginAdmin(usernameOrEmail, password)) {
                is ApiResult.Success -> onAuthenticated(res.data)
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false) }
                    showMessage(res.message, isError = true)
                }
            }
        }
    }

    fun logoutAdmin() {
        val token = _uiState.value.session?.token
        if (token != null) api.logoutAdmin(token)
        collectorsJob?.cancel()
        _uiState.value = AdminPanelUiState()
    }

    private fun onAuthenticated(session: AdminSession) {
        collectorsJob?.cancel()
        _uiState.update {
            it.copy(
                session = session,
                isLoading = false,
                currentTab = AdminTab.OVERVIEW
            )
        }
        collectorsJob = viewModelScope.launch {
            launch {
                api.observePlatformStats(session.token).collectLatest { stats ->
                    _uiState.update { it.copy(stats = stats) }
                }
            }
            if (session.hasPermission(AdminPermission.MANAGE_UPI_SETTINGS)) {
                launch {
                    api.observeActiveUpiForAdmin(session.token).collectLatest { upi ->
                        _uiState.update { it.copy(activeUpi = upi) }
                    }
                }
            }
            if (session.hasPermission(AdminPermission.MANAGE_DEPOSITS)) {
                launch {
                    api.observeAllDeposits(session.token).collectLatest { list ->
                        val utrCounts = list.groupingBy { it.deposit.utrNumber.uppercase() }.eachCount()
                        _uiState.update { it.copy(deposits = list, duplicateUtrMap = utrCounts) }
                    }
                }
            }
            if (session.hasPermission(AdminPermission.MANAGE_WITHDRAWALS)) {
                launch {
                    api.observeAllWithdrawals(session.token).collectLatest { list ->
                        _uiState.update { it.copy(withdrawals = list) }
                    }
                }
            }
            if (session.hasPermission(AdminPermission.MANAGE_USERS)) {
                launch {
                    api.observeUsersWithWallets(session.token).collectLatest { list ->
                        _uiState.update { it.copy(users = list) }
                    }
                }
            }
            if (session.hasPermission(AdminPermission.VIEW_REPORTS_AND_MATCHES)) {
                launch {
                    api.observeAllMatches(session.token).collectLatest { list ->
                        _uiState.update { it.copy(matches = list) }
                    }
                }
                launch {
                    api.observeAllTransactions(session.token).collectLatest { list ->
                        _uiState.update { it.copy(transactions = list) }
                    }
                }
            }
            if (session.hasPermission(AdminPermission.MANAGE_ADMINS)) {
                launch {
                    api.observeAllAdmins(session.token).collectLatest { list ->
                        _uiState.update { it.copy(admins = list) }
                    }
                }
            }
        }
    }

    fun updateUpiSettings(upiId: String, merchantName: String) {
        val token = _uiState.value.session?.token ?: return
        viewModelScope.launch {
            when (val res = api.updateUpiSettings(token, upiId, merchantName)) {
                is ApiResult.Success -> showMessage("Active UPI updated! User QR codes updated immediately.")
                is ApiResult.Error -> showMessage(res.message, isError = true)
            }
        }
    }

    fun approveDeposit(depositId: Long, note: String) {
        val token = _uiState.value.session?.token ?: return
        viewModelScope.launch {
            when (val res = api.approveDeposit(token, depositId, note)) {
                is ApiResult.Success -> showMessage("Deposit #$depositId approved & user wallet credited.")
                is ApiResult.Error -> showMessage(res.message, isError = true)
            }
        }
    }

    fun rejectDeposit(depositId: Long, reason: String) {
        val token = _uiState.value.session?.token ?: return
        viewModelScope.launch {
            when (val res = api.rejectDeposit(token, depositId, reason)) {
                is ApiResult.Success -> showMessage("Deposit #$depositId rejected.")
                is ApiResult.Error -> showMessage(res.message, isError = true)
            }
        }
    }

    fun approveWithdrawal(withdrawalId: Long, note: String) {
        val token = _uiState.value.session?.token ?: return
        viewModelScope.launch {
            when (val res = api.approveWithdrawal(token, withdrawalId, note)) {
                is ApiResult.Success -> showMessage("Withdrawal #$withdrawalId marked Approved / Paid.")
                is ApiResult.Error -> showMessage(res.message, isError = true)
            }
        }
    }

    fun rejectWithdrawal(withdrawalId: Long, reason: String) {
        val token = _uiState.value.session?.token ?: return
        viewModelScope.launch {
            when (val res = api.rejectWithdrawal(token, withdrawalId, reason)) {
                is ApiResult.Success -> showMessage("Withdrawal #$withdrawalId rejected & balance refunded.")
                is ApiResult.Error -> showMessage(res.message, isError = true)
            }
        }
    }

    fun setUserBlocked(userId: Long, blocked: Boolean) {
        val token = _uiState.value.session?.token ?: return
        viewModelScope.launch {
            when (val res = api.setUserBlocked(token, userId, blocked)) {
                is ApiResult.Success -> showMessage(if (blocked) "User blocked." else "User unblocked.")
                is ApiResult.Error -> showMessage(res.message, isError = true)
            }
        }
    }

    fun createSubAdmin(
        name: String,
        usernameOrEmail: String,
        password: String,
        isActive: Boolean,
        permissions: AdminPermissionSet,
        onSuccess: () -> Unit
    ) {
        val token = _uiState.value.session?.token ?: return
        viewModelScope.launch {
            when (val res = api.createSubAdmin(token, name, usernameOrEmail, password, isActive, permissions)) {
                is ApiResult.Success -> {
                    showMessage("Sub-Admin created with RBAC permissions.")
                    onSuccess()
                }
                is ApiResult.Error -> showMessage(res.message, isError = true)
            }
        }
    }

    fun updateSubAdmin(
        targetAdminId: Long,
        name: String,
        newPasswordOrNull: String?,
        isActive: Boolean,
        permissions: AdminPermissionSet,
        onSuccess: () -> Unit
    ) {
        val token = _uiState.value.session?.token ?: return
        viewModelScope.launch {
            when (
                val res = api.updateSubAdmin(
                    token, targetAdminId, name, newPasswordOrNull, isActive, permissions
                )
            ) {
                is ApiResult.Success -> {
                    showMessage("Sub-Admin permissions & status updated.")
                    onSuccess()
                }
                is ApiResult.Error -> showMessage(res.message, isError = true)
            }
        }
    }

    fun deleteSubAdmin(targetAdminId: Long) {
        val token = _uiState.value.session?.token ?: return
        viewModelScope.launch {
            when (val res = api.deleteSubAdmin(token, targetAdminId)) {
                is ApiResult.Success -> showMessage("Sub-Admin deleted.")
                is ApiResult.Error -> showMessage(res.message, isError = true)
            }
        }
    }
}
