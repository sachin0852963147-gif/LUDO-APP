package com.aistudio.ludoroyale.userpanel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.ludoroyale.backend.api.LudoBackendApi
import com.aistudio.ludoroyale.backend.db.DepositEntity
import com.aistudio.ludoroyale.backend.db.MatchEntity
import com.aistudio.ludoroyale.backend.db.TransactionEntity
import com.aistudio.ludoroyale.backend.db.UpiSettingsEntity
import com.aistudio.ludoroyale.backend.db.WalletEntity
import com.aistudio.ludoroyale.backend.db.WithdrawalEntity
import com.aistudio.ludoroyale.backend.game.LudoColor
import com.aistudio.ludoroyale.backend.game.LudoGameEngine
import com.aistudio.ludoroyale.backend.game.LudoGameState
import com.aistudio.ludoroyale.backend.game.LudoMatchMode
import com.aistudio.ludoroyale.backend.security.ApiResult
import com.aistudio.ludoroyale.backend.security.UserSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class UserTab(val label: String) {
    PLAY("Play"),
    DEPOSIT("Deposit"),
    WITHDRAW("Withdraw"),
    LEDGER("Passbook")
}

data class UserPanelUiState(
    val session: UserSession? = null,
    val wallet: WalletEntity? = null,
    val activeUpi: UpiSettingsEntity? = null,
    val deposits: List<DepositEntity> = emptyList(),
    val withdrawals: List<WithdrawalEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val matches: List<MatchEntity> = emptyList(),
    val currentTab: UserTab = UserTab.PLAY,
    val activeGame: LudoGameState? = null,
    val isLoading: Boolean = false,
    val bannerMessage: String? = null,
    val isErrorBanner: Boolean = false
)

class UserViewModel(application: Application) : AndroidViewModel(application) {
    private val api = LudoBackendApi.getInstance(application)

    private val _uiState = MutableStateFlow(UserPanelUiState())
    val uiState: StateFlow<UserPanelUiState> = _uiState.asStateFlow()

    private var userCollectorsJob: Job? = null
    private var botTurnJob: Job? = null

    init {
        viewModelScope.launch {
            api.ensureSeeded()
            api.observeActiveUpiSettings().collectLatest { upi ->
                _uiState.update { it.copy(activeUpi = upi) }
            }
        }
    }

    fun selectTab(tab: UserTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null, isErrorBanner = false) }
    }

    fun showMessage(message: String, isError: Boolean = false) {
        _uiState.update { it.copy(bannerMessage = message, isErrorBanner = isError) }
    }

    fun register(name: String, phone: String, email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, bannerMessage = null) }
            when (val res = api.registerUser(name, phone, email, password)) {
                is ApiResult.Success -> {
                    onUserAuthenticated(res.data)
                    showMessage("Account created with ₹0.00 wallet (No Bonus Policy).")
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false) }
                    showMessage(res.message, isError = true)
                }
            }
        }
    }

    fun login(identifier: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, bannerMessage = null) }
            when (val res = api.loginUser(identifier, password)) {
                is ApiResult.Success -> onUserAuthenticated(res.data)
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false) }
                    showMessage(res.message, isError = true)
                }
            }
        }
    }

    fun logout() {
        val token = _uiState.value.session?.token
        if (token != null) api.logoutUser(token)
        userCollectorsJob?.cancel()
        botTurnJob?.cancel()
        _uiState.update {
            UserPanelUiState(activeUpi = it.activeUpi)
        }
    }

    private fun onUserAuthenticated(session: UserSession) {
        userCollectorsJob?.cancel()
        _uiState.update { it.copy(session = session, isLoading = false, currentTab = UserTab.PLAY) }
        userCollectorsJob = viewModelScope.launch {
            launch {
                api.observeUser(session.userId).collectLatest { user ->
                    if (user != null && user.isBlocked) {
                        logout()
                        showMessage("Your account was blocked by Admin.", isError = true)
                    }
                }
            }
            launch {
                api.observeUserWallet(session.userId).collectLatest { wallet ->
                    _uiState.update { it.copy(wallet = wallet) }
                }
            }
            launch {
                api.observeUserDeposits(session.userId).collectLatest { list ->
                    _uiState.update { it.copy(deposits = list) }
                }
            }
            launch {
                api.observeUserWithdrawals(session.userId).collectLatest { list ->
                    _uiState.update { it.copy(withdrawals = list) }
                }
            }
            launch {
                api.observeUserTransactions(session.userId).collectLatest { list ->
                    _uiState.update { it.copy(transactions = list) }
                }
            }
            launch {
                api.observeUserMatches(session.userId).collectLatest { list ->
                    _uiState.update { it.copy(matches = list) }
                }
            }
        }
    }

    fun submitDeposit(amountRupees: Long, utrNumber: String, onSuccess: () -> Unit) {
        val userId = _uiState.value.session?.userId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val res = api.submitDepositRequest(userId, amountRupees, utrNumber)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    showMessage("Deposit #${res.data} submitted! Wallet credits after Admin approval.")
                    onSuccess()
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false) }
                    showMessage(res.message, isError = true)
                }
            }
        }
    }

    fun submitWithdrawal(
        amountRupees: Long,
        payoutMethod: String,
        destination: String,
        onSuccess: () -> Unit
    ) {
        val userId = _uiState.value.session?.userId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val res = api.submitWithdrawalRequest(userId, amountRupees, payoutMethod, destination)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    showMessage("Withdrawal #${res.data} submitted & under Admin review.")
                    onSuccess()
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false) }
                    showMessage(res.message, isError = true)
                }
            }
        }
    }

    fun startLudoMatch(
        tableName: String,
        mode: LudoMatchMode,
        entryFeeRupees: Long,
        prizePoolRupees: Long
    ) {
        val userId = _uiState.value.session?.userId ?: return
        val opponentLabel = if (mode == LudoMatchMode.ONE_VS_ONE) "Gold Bot" else "3 Royal Bots"
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (
                val res = api.startMatch(
                    userId = userId,
                    tableName = tableName,
                    mode = mode.label,
                    entryFeeRupees = entryFeeRupees,
                    prizePoolRupees = prizePoolRupees,
                    opponentName = opponentLabel
                )
            ) {
                is ApiResult.Success -> {
                    val game = LudoGameEngine.createNewGame(
                        matchId = res.data,
                        tableName = tableName,
                        mode = mode,
                        entryFeeRupees = entryFeeRupees,
                        prizePoolRupees = prizePoolRupees
                    )
                    _uiState.update { it.copy(isLoading = false, activeGame = game) }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isLoading = false) }
                    showMessage(res.message, isError = true)
                }
            }
        }
    }

    fun rollHumanDice() {
        val current = _uiState.value.activeGame ?: return
        if (current.currentTurnColor != LudoColor.RED || current.awaitingMove || current.winner != null) {
            return
        }
        val next = LudoGameEngine.rollDice(current)
        _uiState.update { it.copy(activeGame = next) }
        if (next.currentTurnColor != LudoColor.RED && next.winner == null) {
            scheduleBotTurn()
        }
    }

    fun moveHumanToken(tokenIndex: Int) {
        val current = _uiState.value.activeGame ?: return
        if (current.currentTurnColor != LudoColor.RED || !current.awaitingMove) return
        val next = LudoGameEngine.moveToken(current, tokenIndex)
        _uiState.update { it.copy(activeGame = next) }
        if (next.winner != null) {
            finalizeMatch(next)
        } else if (next.currentTurnColor != LudoColor.RED) {
            scheduleBotTurn()
        }
    }

    private fun scheduleBotTurn() {
        botTurnJob?.cancel()
        botTurnJob = viewModelScope.launch {
            while (true) {
                val state = _uiState.value.activeGame ?: break
                if (state.winner != null || state.currentTurnColor == LudoColor.RED) break
                delay(520L)
                val afterRoll = LudoGameEngine.rollDice(_uiState.value.activeGame ?: break)
                _uiState.update { it.copy(activeGame = afterRoll) }
                if (afterRoll.winner != null) {
                    finalizeMatch(afterRoll)
                    break
                }
                if (afterRoll.awaitingMove) {
                    delay(480L)
                    val moveIdx = LudoGameEngine.chooseBotMove(afterRoll)
                    if (moveIdx != null) {
                        val afterMove = LudoGameEngine.moveToken(afterRoll, moveIdx)
                        _uiState.update { it.copy(activeGame = afterMove) }
                        if (afterMove.winner != null) {
                            finalizeMatch(afterMove)
                            break
                        }
                    }
                }
            }
        }
    }

    private fun finalizeMatch(finalState: LudoGameState) {
        val userWon = finalState.winner == LudoColor.RED
        val winnerLabel = finalState.winner?.displayName ?: "Unknown"
        viewModelScope.launch {
            api.completeMatch(
                matchId = finalState.matchId,
                userWon = userWon,
                winnerLabel = winnerLabel,
                turnsPlayed = finalState.turnsPlayed
            )
        }
    }

    fun exitGame(forfeitIfInProgress: Boolean) {
        botTurnJob?.cancel()
        val game = _uiState.value.activeGame
        if (forfeitIfInProgress && game != null && game.winner == null) {
            viewModelScope.launch {
                api.completeMatch(
                    matchId = game.matchId,
                    userWon = false,
                    winnerLabel = "Forfeited",
                    turnsPlayed = game.turnsPlayed
                )
            }
        }
        _uiState.update { it.copy(activeGame = null) }
    }
}
