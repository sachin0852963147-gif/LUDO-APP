package com.aistudio.ludoroyale.backend.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:identifier) OR phone = :identifier LIMIT 1")
    suspend fun findByEmailOrPhone(identifier: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun findById(userId: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeById(userId: Long): Flow<UserEntity?>

    @Query("UPDATE users SET is_blocked = :blocked WHERE id = :userId")
    suspend fun setBlocked(userId: Long, blocked: Boolean)

    @Transaction
    @Query("SELECT * FROM users ORDER BY created_at DESC")
    fun observeAllUsersWithWallets(): Flow<List<UserWithWallet>>

    @Query("SELECT COUNT(*) FROM users")
    fun observeUserCount(): Flow<Int>
}

@Dao
interface WalletDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWallet(wallet: WalletEntity)

    @Query("SELECT * FROM wallets WHERE user_id = :userId LIMIT 1")
    suspend fun getWallet(userId: Long): WalletEntity?

    @Query("SELECT * FROM wallets WHERE user_id = :userId LIMIT 1")
    fun observeWallet(userId: Long): Flow<WalletEntity?>

    @Update
    suspend fun updateWallet(wallet: WalletEntity)

    @Query("SELECT COALESCE(SUM(bonus_granted_paise), 0) FROM wallets")
    fun observeTotalBonusGranted(): Flow<Long>

    @Query("SELECT COALESCE(SUM(balance_paise), 0) FROM wallets")
    fun observeTotalUserBalances(): Flow<Long>
}

@Dao
interface UpiSettingsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettings(settings: UpiSettingsEntity): Long

    @Query("UPDATE upi_settings SET is_active = 0")
    suspend fun deactivateAll()

    @Query("SELECT * FROM upi_settings WHERE is_active = 1 ORDER BY updated_at DESC LIMIT 1")
    fun observeActiveSettings(): Flow<UpiSettingsEntity?>

    @Query("SELECT * FROM upi_settings WHERE is_active = 1 ORDER BY updated_at DESC LIMIT 1")
    suspend fun getActiveSettings(): UpiSettingsEntity?
}

@Dao
interface DepositDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDeposit(deposit: DepositEntity): Long

    @Query("SELECT * FROM deposits WHERE id = :depositId LIMIT 1")
    suspend fun getById(depositId: Long): DepositEntity?

    @Query("SELECT COUNT(*) FROM deposits WHERE UPPER(utr_number) = UPPER(:utr) AND status != 'REJECTED'")
    suspend fun countActiveByUtr(utr: String): Int

    @Query("SELECT COUNT(*) FROM deposits WHERE UPPER(utr_number) = UPPER(:utr)")
    suspend fun countTotalByUtr(utr: String): Int

    @Query("SELECT * FROM deposits WHERE user_id = :userId ORDER BY created_at DESC")
    fun observeUserDeposits(userId: Long): Flow<List<DepositEntity>>

    @Transaction
    @Query("SELECT * FROM deposits ORDER BY created_at DESC")
    fun observeAllDepositsWithUser(): Flow<List<DepositWithUser>>

    @Update
    suspend fun updateDeposit(deposit: DepositEntity)

    @Query("SELECT COALESCE(SUM(amount_paise), 0) FROM deposits WHERE status = 'APPROVED'")
    fun observeTotalApprovedDeposits(): Flow<Long>

    @Query("SELECT COUNT(*) FROM deposits WHERE status = 'PENDING'")
    fun observePendingDepositsCount(): Flow<Int>
}

@Dao
interface WithdrawalDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWithdrawal(withdrawal: WithdrawalEntity): Long

    @Query("SELECT * FROM withdrawals WHERE id = :withdrawalId LIMIT 1")
    suspend fun getById(withdrawalId: Long): WithdrawalEntity?

    @Query("SELECT COUNT(*) FROM withdrawals WHERE user_id = :userId AND status = 'PENDING'")
    suspend fun countPendingForUser(userId: Long): Int

    @Query("SELECT * FROM withdrawals WHERE user_id = :userId ORDER BY created_at DESC")
    fun observeUserWithdrawals(userId: Long): Flow<List<WithdrawalEntity>>

    @Transaction
    @Query("SELECT * FROM withdrawals ORDER BY created_at DESC")
    fun observeAllWithdrawalsWithUser(): Flow<List<WithdrawalWithUser>>

    @Update
    suspend fun updateWithdrawal(withdrawal: WithdrawalEntity)

    @Query("SELECT COALESCE(SUM(amount_paise), 0) FROM withdrawals WHERE status = 'APPROVED'")
    fun observeTotalApprovedWithdrawals(): Flow<Long>

    @Query("SELECT COUNT(*) FROM withdrawals WHERE status = 'PENDING'")
    fun observePendingWithdrawalsCount(): Flow<Int>
}

@Dao
interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Query("SELECT * FROM transactions WHERE user_id = :userId ORDER BY created_at DESC")
    fun observeUserTransactions(userId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY created_at DESC LIMIT 200")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>
}

@Dao
interface MatchDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMatch(match: MatchEntity): Long

    @Query("SELECT * FROM matches WHERE id = :matchId LIMIT 1")
    suspend fun getById(matchId: Long): MatchEntity?

    @Update
    suspend fun updateMatch(match: MatchEntity)

    @Query("SELECT * FROM matches WHERE player_user_id = :userId ORDER BY started_at DESC")
    fun observeUserMatches(userId: Long): Flow<List<MatchEntity>>

    @Query("SELECT * FROM matches ORDER BY started_at DESC LIMIT 200")
    fun observeAllMatches(): Flow<List<MatchEntity>>

    @Query("SELECT COUNT(*) FROM matches")
    fun observeTotalMatchesCount(): Flow<Int>
}

@Dao
interface AdminDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAdmin(admin: AdminEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPermissions(permissions: AdminPermissionsEntity)

    @Update
    suspend fun updateAdmin(admin: AdminEntity)

    @Query("DELETE FROM admins WHERE id = :adminId")
    suspend fun deleteAdminById(adminId: Long)

    @Transaction
    @Query("SELECT * FROM admins WHERE LOWER(username_or_email) = LOWER(:usernameOrEmail) LIMIT 1")
    suspend fun findByUsernameOrEmail(usernameOrEmail: String): AdminWithPermissions?

    @Transaction
    @Query("SELECT * FROM admins WHERE id = :adminId LIMIT 1")
    suspend fun findByIdWithPermissions(adminId: Long): AdminWithPermissions?

    @Transaction
    @Query("SELECT * FROM admins WHERE id = :adminId LIMIT 1")
    fun observeAdminWithPermissions(adminId: Long): Flow<AdminWithPermissions?>

    @Transaction
    @Query("SELECT * FROM admins ORDER BY CASE WHEN role = 'SUPER_ADMIN' THEN 0 ELSE 1 END, created_at ASC")
    fun observeAllAdminsWithPermissions(): Flow<List<AdminWithPermissions>>
}
