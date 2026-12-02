package com.aistudio.ludoroyale.backend.api

import android.content.Context
import androidx.room.withTransaction
import com.aistudio.ludoroyale.backend.db.AdminEntity
import com.aistudio.ludoroyale.backend.db.AdminRole
import com.aistudio.ludoroyale.backend.db.AdminWithPermissions
import com.aistudio.ludoroyale.backend.db.DepositEntity
import com.aistudio.ludoroyale.backend.db.DepositWithUser
import com.aistudio.ludoroyale.backend.db.LudoPlatformDatabase
import com.aistudio.ludoroyale.backend.db.MatchEntity
import com.aistudio.ludoroyale.backend.db.RequestStatus
import com.aistudio.ludoroyale.backend.db.TransactionEntity
import com.aistudio.ludoroyale.backend.db.TransactionType
import com.aistudio.ludoroyale.backend.db.UpiSettingsEntity
import com.aistudio.ludoroyale.backend.db.UserEntity
import com.aistudio.ludoroyale.backend.db.UserWithWallet
import com.aistudio.ludoroyale.backend.db.WalletEntity
import com.aistudio.ludoroyale.backend.db.WithdrawalEntity
import com.aistudio.ludoroyale.backend.db.WithdrawalWithUser
import com.aistudio.ludoroyale.backend.security.AdminPermission
import com.aistudio.ludoroyale.backend.security.AdminPermissionSet
import com.aistudio.ludoroyale.backend.security.AdminSession
import com.aistudio.ludoroyale.backend.security.ApiResult
import com.aistudio.ludoroyale.backend.security.PasswordHasher
import com.aistudio.ludoroyale.backend.security.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class PlatformStats(
    val totalUsers: Int = 0,
    val totalDepositedPaise: Long = 0L,
    val totalWithdrawnPaise: Long = 0L,
    val totalUserWalletPaise: Long = 0L,
    val pendingDepositsCount: Int = 0,
    val pendingWithdrawalsCount: Int = 0,
    val totalMatchesCount: Int = 0,
    val totalBonusGrantedPaise: Long = 0L
)

class LudoBackendApi private constructor(private val db: LudoPlatformDatabase) {

    private val activeAdminSessions = ConcurrentHashMap<String, Long>()
    private val activeUserSessions = ConcurrentHashMap<String, Long>()

    companion object {
        const val MIN_DEPOSIT_RUPEES = 10L
        const val MAX_DEPOSIT_RUPEES = 100_000L
        const val MIN_WITHDRAWAL_RUPEES = 100L
        const val MAX_WITHDRAWAL_RUPEES = 25_000L

        @Volatile
        private var INSTANCE: LudoBackendApi? = null

        fun getInstance(context: Context): LudoBackendApi {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: LudoBackendApi(LudoPlatformDatabase.getInstance(context)).also {
                    INSTANCE = it
                }
            }
        }
    }

    suspend fun ensureSeeded() {
        LudoPlatformDatabase.seedInitialPlatformConfig(db)
    }

    // ==================== USER PANEL APIs ====================

    suspend fun registerUser(
        name: String,
        phone: String,
        email: String,
        password: String
    ): ApiResult<UserSession> {
        val cleanName = name.trim()
        val cleanPhone = phone.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) return ApiResult.Error("Please enter your full name.")
        if (cleanPhone.length < 10) return ApiResult.Error("Enter a valid 10-digit mobile number.")
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return ApiResult.Error("Enter a valid email address.")
        }
        if (password.length < 6) return ApiResult.Error("Password must be at least 6 characters.")

        if (db.userDao().findByEmailOrPhone(cleanEmail) != null ||
            db.userDao().findByEmailOrPhone(cleanPhone) != null
        ) {
            return ApiResult.Error("An account with this email or mobile number already exists.")
        }

        val session = db.withTransaction {
            val userId = db.userDao().insertUser(
                UserEntity(
                    name = cleanName,
                    phone = cleanPhone,
                    email = cleanEmail,
                    passwordHash = PasswordHasher.hash(password),
                    isBlocked = false
                )
            )
            // STRICT NO BONUS POLICY: New users start with ₹0 balance and ₹0 bonus.
            db.walletDao().insertWallet(
                WalletEntity(
                    userId = userId,
                    balancePaise = 0L,
                    totalDepositedPaise = 0L,
                    totalWithdrawnPaise = 0L,
                    totalWinningsPaise = 0L,
                    bonusGrantedPaise = 0L
                )
            )
            val token = "usr_${UUID.randomUUID()}"
            activeUserSessions[token] = userId
            UserSession(
                token = token,
                userId = userId,
                name = cleanName,
                phone = cleanPhone,
                email = cleanEmail
            )
        }
        return ApiResult.Success(session)
    }

    suspend fun loginUser(identifier: String, password: String): ApiResult<UserSession> {
        val cleanIdentifier = identifier.trim()
        if (cleanIdentifier.isBlank() || password.isBlank()) {
            return ApiResult.Error("Enter email/mobile and password.")
        }
        val user = db.userDao().findByEmailOrPhone(cleanIdentifier)
            ?: return ApiResult.Error("Invalid credentials. Please check your email or phone.")
        if (!PasswordHasher.verify(password, user.passwordHash)) {
            return ApiResult.Error("Incorrect password.")
        }
        if (user.isBlocked) {
            return ApiResult.Error("Your account has been suspended by Admin. Contact support.", 403)
        }
        val token = "usr_${UUID.randomUUID()}"
        activeUserSessions[token] = user.id
        return ApiResult.Success(
            UserSession(
                token = token,
                userId = user.id,
                name = user.name,
                phone = user.phone,
                email = user.email
            )
        )
    }

    fun logoutUser(token: String) {
        activeUserSessions.remove(token)
    }

    fun observeUser(userId: Long): Flow<UserEntity?> = db.userDao().observeById(userId)

    fun observeUserWallet(userId: Long): Flow<WalletEntity?> = db.walletDao().observeWallet(userId)

    fun observeActiveUpiSettings(): Flow<UpiSettingsEntity?> = db.upiSettingsDao().observeActiveSettings()

    fun observeUserDeposits(userId: Long): Flow<List<DepositEntity>> = db.depositDao().observeUserDeposits(userId)

    fun observeUserWithdrawals(userId: Long): Flow<List<WithdrawalEntity>> =
        db.withdrawalDao().observeUserWithdrawals(userId)

    fun observeUserTransactions(userId: Long): Flow<List<TransactionEntity>> =
        db.transactionDao().observeUserTransactions(userId)

    fun observeUserMatches(userId: Long): Flow<List<MatchEntity>> = db.matchDao().observeUserMatches(userId)

    suspend fun submitDepositRequest(
        userId: Long,
        amountRupees: Long,
        utrNumber: String
    ): ApiResult<Long> {
        val user = db.userDao().findById(userId) ?: return ApiResult.Error("User not found.", 404)
        if (user.isBlocked) return ApiResult.Error("Account is blocked.", 403)
        if (amountRupees !in MIN_DEPOSIT_RUPEES..MAX_DEPOSIT_RUPEES) {
            return ApiResult.Error("Deposit amount must be between ₹$MIN_DEPOSIT_RUPEES and ₹$MAX_DEPOSIT_RUPEES.")
        }
        val cleanUtr = utrNumber.trim().uppercase()
        if (cleanUtr.length < 8 || !cleanUtr.all { it.isLetterOrDigit() }) {
            return ApiResult.Error("Enter a valid UTR / Transaction Reference ID (8+ alphanumeric chars).")
        }
        val existingCount = db.depositDao().countActiveByUtr(cleanUtr)
        if (existingCount > 0) {
            return ApiResult.Error("Duplicate UTR detected! This reference ID has already been submitted.")
        }
        val activeUpi = db.upiSettingsDao().getActiveSettings()
            ?: return ApiResult.Error("UPI payments are temporarily unavailable.")

        val id = db.depositDao().insertDeposit(
            DepositEntity(
                userId = userId,
                amountPaise = amountRupees * 100L,
                upiIdUsed = activeUpi.upiId,
                utrNumber = cleanUtr,
                status = RequestStatus.PENDING.name
            )
        )
        return ApiResult.Success(id)
    }

    suspend fun submitWithdrawalRequest(
        userId: Long,
        amountRupees: Long,
        payoutMethod: String,
        payoutDestination: String
    ): ApiResult<Long> {
        val user = db.userDao().findById(userId) ?: return ApiResult.Error("User not found.", 404)
        if (user.isBlocked) return ApiResult.Error("Account is blocked.", 403)
        if (amountRupees < MIN_WITHDRAWAL_RUPEES || amountRupees > MAX_WITHDRAWAL_RUPEES) {
            return ApiResult.Error("Withdrawal must be between ₹$MIN_WITHDRAWAL_RUPEES and ₹$MAX_WITHDRAWAL_RUPEES.")
        }
        val cleanDest = payoutDestination.trim()
        if (payoutMethod == "UPI" && (!cleanDest.contains("@") || cleanDest.length < 5)) {
            return ApiResult.Error("Enter a valid UPI ID (e.g. name@okicici).")
        }
        if (payoutMethod == "BANK" && cleanDest.length < 8) {
            return ApiResult.Error("Enter valid Bank Account Number & IFSC details.")
        }
        val pendingCount = db.withdrawalDao().countPendingForUser(userId)
        if (pendingCount >= 2) {
            return ApiResult.Error("You already have pending withdrawal requests under review.")
        }

        val amountPaise = amountRupees * 100L
        return db.withTransaction {
            val wallet = db.walletDao().getWallet(userId)
                ?: return@withTransaction ApiResult.Error("Wallet not found.", 404)
            if (wallet.balancePaise < amountPaise) {
                return@withTransaction ApiResult.Error(
                    "Insufficient wallet balance. Available: ₹${wallet.balancePaise / 100}"
                )
            }
            val newBalance = wallet.balancePaise - amountPaise
            db.walletDao().updateWallet(wallet.copy(balancePaise = newBalance))
            val withdrawalId = db.withdrawalDao().insertWithdrawal(
                WithdrawalEntity(
                    userId = userId,
                    amountPaise = amountPaise,
                    payoutMethod = payoutMethod,
                    payoutDestination = cleanDest,
                    status = RequestStatus.PENDING.name
                )
            )
            db.transactionDao().insertTransaction(
                TransactionEntity(
                    userId = userId,
                    type = TransactionType.WITHDRAWAL_DEBIT.name,
                    amountPaise = amountPaise,
                    balanceAfterPaise = newBalance,
                    referenceId = "WD-$withdrawalId",
                    description = "Withdrawal requested ($payoutMethod: $cleanDest)"
                )
            )
            ApiResult.Success(withdrawalId)
        }
    }

    suspend fun startMatch(
        userId: Long,
        tableName: String,
        mode: String,
        entryFeeRupees: Long,
        prizePoolRupees: Long,
        opponentName: String
    ): ApiResult<Long> {
        val user = db.userDao().findById(userId) ?: return ApiResult.Error("User not found.", 404)
        if (user.isBlocked) return ApiResult.Error("Account is blocked.", 403)
        val entryPaise = entryFeeRupees * 100L
        val prizePaise = prizePoolRupees * 100L

        return db.withTransaction {
            val wallet = db.walletDao().getWallet(userId)
                ?: return@withTransaction ApiResult.Error("Wallet not found.", 404)
            if (wallet.balancePaise < entryPaise) {
                return@withTransaction ApiResult.Error(
                    "Insufficient balance (₹${wallet.balancePaise / 100}). Deposit ₹$entryFeeRupees+ to join."
                )
            }
            val newBalance = wallet.balancePaise - entryPaise
            if (entryPaise > 0L) {
                db.walletDao().updateWallet(wallet.copy(balancePaise = newBalance))
            }
            val matchId = db.matchDao().insertMatch(
                MatchEntity(
                    tableName = tableName,
                    mode = mode,
                    entryFeePaise = entryPaise,
                    prizePoolPaise = prizePaise,
                    playerUserId = userId,
                    opponentName = opponentName,
                    status = "IN_PROGRESS"
                )
            )
            if (entryPaise > 0L) {
                db.transactionDao().insertTransaction(
                    TransactionEntity(
                        userId = userId,
                        type = TransactionType.MATCH_ENTRY_DEBIT.name,
                        amountPaise = entryPaise,
                        balanceAfterPaise = newBalance,
                        referenceId = "MATCH-$matchId",
                        description = "Entry fee for $tableName ($mode)"
                    )
                )
            }
            ApiResult.Success(matchId)
        }
    }

    suspend fun completeMatch(
        matchId: Long,
        userWon: Boolean,
        winnerLabel: String,
        turnsPlayed: Int
    ): ApiResult<Unit> {
        return db.withTransaction {
            val match = db.matchDao().getById(matchId)
                ?: return@withTransaction ApiResult.Error("Match not found.", 404)
            if (match.status != "IN_PROGRESS") {
                return@withTransaction ApiResult.Success(Unit)
            }
            db.matchDao().updateMatch(
                match.copy(
                    status = if (userWon) "WON" else "LOST",
                    winnerLabel = winnerLabel,
                    turnsPlayed = turnsPlayed,
                    finishedAt = System.currentTimeMillis()
                )
            )
            if (userWon && match.prizePoolPaise > 0L) {
                val wallet = db.walletDao().getWallet(match.playerUserId)
                    ?: return@withTransaction ApiResult.Error("Wallet not found.", 404)
                val newBalance = wallet.balancePaise + match.prizePoolPaise
                db.walletDao().updateWallet(
                    wallet.copy(
                        balancePaise = newBalance,
                        totalWinningsPaise = wallet.totalWinningsPaise + match.prizePoolPaise
                    )
                )
                db.transactionDao().insertTransaction(
                    TransactionEntity(
                        userId = match.playerUserId,
                        type = TransactionType.MATCH_WIN_CREDIT.name,
                        amountPaise = match.prizePoolPaise,
                        balanceAfterPaise = newBalance,
                        referenceId = "MATCH-$matchId",
                        description = "Won ${match.tableName} prize pool"
                    )
                )
            }
            ApiResult.Success(Unit)
        }
    }

    // ==================== ADMIN PANEL AUTH & RBAC ====================

    suspend fun loginAdmin(usernameOrEmail: String, password: String): ApiResult<AdminSession> {
        ensureSeeded()
        val cleanUser = usernameOrEmail.trim()
        if (cleanUser.isBlank() || password.isBlank()) {
            return ApiResult.Error("Enter Admin username/email and password.")
        }
        val record = db.adminDao().findByUsernameOrEmail(cleanUser)
            ?: return ApiResult.Error("Invalid admin credentials.", 401)
        if (!PasswordHasher.verify(password, record.admin.passwordHash)) {
            return ApiResult.Error("Invalid admin credentials.", 401)
        }
        if (!record.admin.isActive) {
            return ApiResult.Error("This Admin account has been disabled by Super Admin.", 403)
        }
        val role = AdminRole.valueOf(record.admin.role)
        val perms = AdminPermissionSet.fromEntity(record.permissions, record.admin.role)
        val token = "adm_${UUID.randomUUID()}"
        activeAdminSessions[token] = record.admin.id
        return ApiResult.Success(
            AdminSession(
                token = token,
                adminId = record.admin.id,
                name = record.admin.name,
                usernameOrEmail = record.admin.usernameOrEmail,
                role = role,
                permissions = perms
            )
        )
    }

    fun logoutAdmin(token: String) {
        activeAdminSessions.remove(token)
    }

    private suspend fun authorizeAdmin(
        sessionToken: String,
        requiredPermission: AdminPermission? = null
    ): ApiResult<AdminWithPermissions> {
        val adminId = activeAdminSessions[sessionToken]
            ?: return ApiResult.Error("401 Unauthorized: Admin session expired or invalid.", 401)
        val adminRecord = db.adminDao().findByIdWithPermissions(adminId)
            ?: return ApiResult.Error("401 Unauthorized: Admin account no longer exists.", 401)
        if (!adminRecord.admin.isActive) {
            activeAdminSessions.remove(sessionToken)
            return ApiResult.Error("403 Forbidden: Admin account is inactive.", 403)
        }
        if (requiredPermission != null) {
            val permSet = AdminPermissionSet.fromEntity(adminRecord.permissions, adminRecord.admin.role)
            if (!permSet.has(requiredPermission)) {
                return ApiResult.Error(
                    "403 Forbidden: Missing '${requiredPermission.key}' permission.",
                    403
                )
            }
        }
        return ApiResult.Success(adminRecord)
    }

    // ==================== PROTECTED ADMIN APIs ====================

    fun observeActiveUpiForAdmin(sessionToken: String): Flow<UpiSettingsEntity?> = flow {
        val auth = authorizeAdmin(sessionToken, AdminPermission.MANAGE_UPI_SETTINGS)
        if (auth is ApiResult.Success) {
            db.upiSettingsDao().observeActiveSettings().collect { emit(it) }
        }
    }

    suspend fun updateUpiSettings(
        sessionToken: String,
        upiId: String,
        merchantName: String
    ): ApiResult<Unit> {
        val auth = authorizeAdmin(sessionToken, AdminPermission.MANAGE_UPI_SETTINGS)
        if (auth is ApiResult.Error) return auth
        val admin = (auth as ApiResult.Success).data.admin

        val cleanUpi = upiId.trim()
        val cleanName = merchantName.trim()
        if (!cleanUpi.contains("@") || cleanUpi.length < 5) {
            return ApiResult.Error("Enter a valid UPI ID (e.g. merchant@okaxis).")
        }
        if (cleanName.length < 2) {
            return ApiResult.Error("Enter a valid Merchant / Display Name.")
        }

        db.withTransaction {
            db.upiSettingsDao().deactivateAll()
            db.upiSettingsDao().insertSettings(
                UpiSettingsEntity(
                    upiId = cleanUpi,
                    merchantName = cleanName,
                    isActive = true,
                    updatedByAdminId = admin.id
                )
            )
        }
        return ApiResult.Success(Unit)
    }

    fun observeAllDeposits(sessionToken: String): Flow<List<DepositWithUser>> = flow {
        val auth = authorizeAdmin(sessionToken, AdminPermission.MANAGE_DEPOSITS)
        if (auth is ApiResult.Success) {
            db.depositDao().observeAllDepositsWithUser().collect { emit(it) }
        }
    }

    suspend fun checkDuplicateUtrCount(sessionToken: String, utr: String): Int {
        val auth = authorizeAdmin(sessionToken, AdminPermission.MANAGE_DEPOSITS)
        if (auth !is ApiResult.Success) return 0
        return db.depositDao().countTotalByUtr(utr)
    }

    suspend fun approveDeposit(
        sessionToken: String,
        depositId: Long,
        adminNote: String = "Verified UTR"
    ): ApiResult<Unit> {
        val auth = authorizeAdmin(sessionToken, AdminPermission.MANAGE_DEPOSITS)
        if (auth is ApiResult.Error) return auth
        val admin = (auth as ApiResult.Success).data.admin

        return db.withTransaction {
            val deposit = db.depositDao().getById(depositId)
                ?: return@withTransaction ApiResult.Error("Deposit request not found.", 404)
            if (deposit.status != RequestStatus.PENDING.name) {
                return@withTransaction ApiResult.Error("Deposit already ${deposit.status.lowercase()}.")
            }
            val wallet = db.walletDao().getWallet(deposit.userId)
                ?: return@withTransaction ApiResult.Error("User wallet not found.", 404)
            val newBalance = wallet.balancePaise + deposit.amountPaise
            db.walletDao().updateWallet(
                wallet.copy(
                    balancePaise = newBalance,
                    totalDepositedPaise = wallet.totalDepositedPaise + deposit.amountPaise
                )
            )
            db.depositDao().updateDeposit(
                deposit.copy(
                    status = RequestStatus.APPROVED.name,
                    adminNote = adminNote.trim().ifBlank { "Approved" },
                    reviewedByAdminId = admin.id,
                    reviewedAt = System.currentTimeMillis()
                )
            )
            db.transactionDao().insertTransaction(
                TransactionEntity(
                    userId = deposit.userId,
                    type = TransactionType.DEPOSIT_CREDIT.name,
                    amountPaise = deposit.amountPaise,
                    balanceAfterPaise = newBalance,
                    referenceId = deposit.utrNumber,
                    description = "Deposit approved (UTR: ${deposit.utrNumber})"
                )
            )
            ApiResult.Success(Unit)
        }
    }

    suspend fun rejectDeposit(
        sessionToken: String,
        depositId: Long,
        reason: String
    ): ApiResult<Unit> {
        val auth = authorizeAdmin(sessionToken, AdminPermission.MANAGE_DEPOSITS)
        if (auth is ApiResult.Error) return auth
        val admin = (auth as ApiResult.Success).data.admin

        return db.withTransaction {
            val deposit = db.depositDao().getById(depositId)
                ?: return@withTransaction ApiResult.Error("Deposit request not found.", 404)
            if (deposit.status != RequestStatus.PENDING.name) {
                return@withTransaction ApiResult.Error("Deposit already ${deposit.status.lowercase()}.")
            }
            db.depositDao().updateDeposit(
                deposit.copy(
                    status = RequestStatus.REJECTED.name,
                    adminNote = reason.trim().ifBlank { "Invalid or unverified UTR" },
                    reviewedByAdminId = admin.id,
                    reviewedAt = System.currentTimeMillis()
                )
            )
            ApiResult.Success(Unit)
        }
    }

    fun observeAllWithdrawals(sessionToken: String): Flow<List<WithdrawalWithUser>> = flow {
        val auth = authorizeAdmin(sessionToken, AdminPermission.MANAGE_WITHDRAWALS)
        if (auth is ApiResult.Success) {
            db.withdrawalDao().observeAllWithdrawalsWithUser().collect { emit(it) }
        }
    }

    suspend fun approveWithdrawal(
        sessionToken: String,
        withdrawalId: Long,
        payoutRefNote: String = "Paid via UPI/IMPS"
    ): ApiResult<Unit> {
        val auth = authorizeAdmin(sessionToken, AdminPermission.MANAGE_WITHDRAWALS)
        if (auth is ApiResult.Error) return auth
        val admin = (auth as ApiResult.Success).data.admin

        return db.withTransaction {
            val withdrawal = db.withdrawalDao().getById(withdrawalId)
                ?: return@withTransaction ApiResult.Error("Withdrawal not found.", 404)
            if (withdrawal.status != RequestStatus.PENDING.name) {
                return@withTransaction ApiResult.Error("Withdrawal already ${withdrawal.status.lowercase()}.")
            }
            val wallet = db.walletDao().getWallet(withdrawal.userId)
                ?: return@withTransaction ApiResult.Error("User wallet not found.", 404)
            db.walletDao().updateWallet(
                wallet.copy(totalWithdrawnPaise = wallet.totalWithdrawnPaise + withdrawal.amountPaise)
            )
            db.withdrawalDao().updateWithdrawal(
                withdrawal.copy(
                    status = RequestStatus.APPROVED.name,
                    adminNote = payoutRefNote.trim().ifBlank { "Paid" },
                    reviewedByAdminId = admin.id,
                    reviewedAt = System.currentTimeMillis()
                )
            )
            ApiResult.Success(Unit)
        }
    }

    suspend fun rejectWithdrawal(
        sessionToken: String,
        withdrawalId: Long,
        reason: String
    ): ApiResult<Unit> {
        val auth = authorizeAdmin(sessionToken, AdminPermission.MANAGE_WITHDRAWALS)
        if (auth is ApiResult.Error) return auth
        val admin = (auth as ApiResult.Success).data.admin

        return db.withTransaction {
            val withdrawal = db.withdrawalDao().getById(withdrawalId)
                ?: return@withTransaction ApiResult.Error("Withdrawal not found.", 404)
            if (withdrawal.status != RequestStatus.PENDING.name) {
                return@withTransaction ApiResult.Error("Withdrawal already ${withdrawal.status.lowercase()}.")
            }
            val wallet = db.walletDao().getWallet(withdrawal.userId)
                ?: return@withTransaction ApiResult.Error("User wallet not found.", 404)
            val refundedBalance = wallet.balancePaise + withdrawal.amountPaise
            db.walletDao().updateWallet(wallet.copy(balancePaise = refundedBalance))
            db.withdrawalDao().updateWithdrawal(
                withdrawal.copy(
                    status = RequestStatus.REJECTED.name,
                    adminNote = reason.trim().ifBlank { "Rejected — amount refunded" },
                    reviewedByAdminId = admin.id,
                    reviewedAt = System.currentTimeMillis()
                )
            )
            db.transactionDao().insertTransaction(
                TransactionEntity(
                    userId = withdrawal.userId,
                    type = TransactionType.WITHDRAWAL_REFUND.name,
                    amountPaise = withdrawal.amountPaise,
                    balanceAfterPaise = refundedBalance,
                    referenceId = "WD-${withdrawal.id}",
                    description = "Withdrawal rejected & refunded: ${reason.ifBlank { "N/A" }}"
                )
            )
            ApiResult.Success(Unit)
        }
    }

    fun observeUsersWithWallets(sessionToken: String): Flow<List<UserWithWallet>> = flow {
        val auth = authorizeAdmin(sessionToken, AdminPermission.MANAGE_USERS)
        if (auth is ApiResult.Success) {
            db.userDao().observeAllUsersWithWallets().collect { emit(it) }
        }
    }

    suspend fun setUserBlocked(
        sessionToken: String,
        userId: Long,
        blocked: Boolean
    ): ApiResult<Unit> {
        val auth = authorizeAdmin(sessionToken, AdminPermission.MANAGE_USERS)
        if (auth is ApiResult.Error) return auth
        db.userDao().setBlocked(userId, blocked)
        return ApiResult.Success(Unit)
    }

    fun observePlatformStats(sessionToken: String): Flow<PlatformStats> = flow {
        val auth = authorizeAdmin(sessionToken, null)
        if (auth is ApiResult.Success) {
            combine<Number, PlatformStats>(
                listOf(
                    db.userDao().observeUserCount(),
                    db.depositDao().observeTotalApprovedDeposits(),
                    db.withdrawalDao().observeTotalApprovedWithdrawals(),
                    db.walletDao().observeTotalUserBalances(),
                    db.depositDao().observePendingDepositsCount(),
                    db.withdrawalDao().observePendingWithdrawalsCount(),
                    db.matchDao().observeTotalMatchesCount(),
                    db.walletDao().observeTotalBonusGranted()
                )
            ) { values ->
                PlatformStats(
                    totalUsers = values[0] as Int,
                    totalDepositedPaise = values[1] as Long,
                    totalWithdrawnPaise = values[2] as Long,
                    totalUserWalletPaise = values[3] as Long,
                    pendingDepositsCount = values[4] as Int,
                    pendingWithdrawalsCount = values[5] as Int,
                    totalMatchesCount = values[6] as Int,
                    totalBonusGrantedPaise = values[7] as Long
                )
            }.collect { emit(it) }
        }
    }

    fun observeAllMatches(sessionToken: String): Flow<List<MatchEntity>> = flow {
        val auth = authorizeAdmin(sessionToken, AdminPermission.VIEW_REPORTS_AND_MATCHES)
        if (auth is ApiResult.Success) {
            db.matchDao().observeAllMatches().collect { emit(it) }
        }
    }

    fun observeAllTransactions(sessionToken: String): Flow<List<TransactionEntity>> = flow {
        val auth = authorizeAdmin(sessionToken, AdminPermission.VIEW_REPORTS_AND_MATCHES)
        if (auth is ApiResult.Success) {
            db.transactionDao().observeAllTransactions().collect { emit(it) }
        }
    }

    // ==================== RBAC SUB-ADMIN MANAGEMENT APIs ====================

    fun observeAllAdmins(sessionToken: String): Flow<List<AdminWithPermissions>> = flow {
        val auth = authorizeAdmin(sessionToken, AdminPermission.MANAGE_ADMINS)
        if (auth is ApiResult.Success) {
            db.adminDao().observeAllAdminsWithPermissions().collect { emit(it) }
        }
    }

    suspend fun createSubAdmin(
        sessionToken: String,
        name: String,
        usernameOrEmail: String,
        password: String,
        isActive: Boolean,
        permissions: AdminPermissionSet
    ): ApiResult<Long> {
        val auth = authorizeAdmin(sessionToken, AdminPermission.MANAGE_ADMINS)
        if (auth is ApiResult.Error) return auth
        val creator = (auth as ApiResult.Success).data.admin

        val cleanName = name.trim()
        val cleanUser = usernameOrEmail.trim().lowercase()
        if (cleanName.length < 2) return ApiResult.Error("Enter Sub-Admin name.")
        if (cleanUser.length < 3) return ApiResult.Error("Enter valid username or email (3+ chars).")
        if (password.length < 6) return ApiResult.Error("Password must be at least 6 characters.")
        if (db.adminDao().findByUsernameOrEmail(cleanUser) != null) {
            return ApiResult.Error("An admin with this username/email already exists.")
        }

        val id = db.withTransaction {
            val newId = db.adminDao().insertAdmin(
                AdminEntity(
                    name = cleanName,
                    usernameOrEmail = cleanUser,
                    passwordHash = PasswordHasher.hash(password),
                    role = AdminRole.SUB_ADMIN.name,
                    isActive = isActive,
                    createdByAdminId = creator.id
                )
            )
            db.adminDao().insertPermissions(permissions.toEntity(newId))
            newId
        }
        return ApiResult.Success(id)
    }

    suspend fun updateSubAdmin(
        sessionToken: String,
        targetAdminId: Long,
        name: String,
        newPasswordOrNull: String?,
        isActive: Boolean,
        permissions: AdminPermissionSet
    ): ApiResult<Unit> {
        val auth = authorizeAdmin(sessionToken, AdminPermission.MANAGE_ADMINS)
        if (auth is ApiResult.Error) return auth
        val caller = (auth as ApiResult.Success).data.admin

        val existing = db.adminDao().findByIdWithPermissions(targetAdminId)
            ?: return ApiResult.Error("Admin account not found.", 404)
        if (existing.admin.role == AdminRole.SUPER_ADMIN.name) {
            return ApiResult.Error("Super Admin account permissions cannot be restricted or disabled.", 403)
        }
        if (existing.admin.id == caller.id && !isActive) {
            return ApiResult.Error("You cannot disable your own active admin session.", 400)
        }

        val updatedHash = if (!newPasswordOrNull.isNullOrBlank()) {
            if (newPasswordOrNull.length < 6) {
                return ApiResult.Error("New password must be at least 6 characters.")
            }
            PasswordHasher.hash(newPasswordOrNull)
        } else {
            existing.admin.passwordHash
        }

        db.withTransaction {
            db.adminDao().updateAdmin(
                existing.admin.copy(
                    name = name.trim().ifBlank { existing.admin.name },
                    passwordHash = updatedHash,
                    isActive = isActive
                )
            )
            db.adminDao().insertPermissions(permissions.toEntity(targetAdminId))
        }
        return ApiResult.Success(Unit)
    }

    suspend fun deleteSubAdmin(
        sessionToken: String,
        targetAdminId: Long
    ): ApiResult<Unit> {
        val auth = authorizeAdmin(sessionToken, AdminPermission.MANAGE_ADMINS)
        if (auth is ApiResult.Error) return auth
        val caller = (auth as ApiResult.Success).data.admin

        val existing = db.adminDao().findByIdWithPermissions(targetAdminId)
            ?: return ApiResult.Error("Admin account not found.", 404)
        if (existing.admin.role == AdminRole.SUPER_ADMIN.name) {
            return ApiResult.Error("Super Admin account cannot be deleted.", 403)
        }
        if (existing.admin.id == caller.id) {
            return ApiResult.Error("You cannot delete your own active session.", 400)
        }
        db.adminDao().deleteAdminById(targetAdminId)
        return ApiResult.Success(Unit)
    }
}
