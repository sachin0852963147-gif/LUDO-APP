package com.aistudio.ludoroyale.backend.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["phone"], unique = true),
        Index(value = ["email"], unique = true)
    ]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String,
    val email: String,
    @ColumnInfo(name = "password_hash") val passwordHash: String,
    @ColumnInfo(name = "is_blocked") val isBlocked: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "wallets",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class WalletEntity(
    @PrimaryKey @ColumnInfo(name = "user_id") val userId: Long,
    @ColumnInfo(name = "balance_paise") val balancePaise: Long = 0L,
    @ColumnInfo(name = "total_deposited_paise") val totalDepositedPaise: Long = 0L,
    @ColumnInfo(name = "total_withdrawn_paise") val totalWithdrawnPaise: Long = 0L,
    @ColumnInfo(name = "total_winnings_paise") val totalWinningsPaise: Long = 0L,
    @ColumnInfo(name = "bonus_granted_paise") val bonusGrantedPaise: Long = 0L
)

@Entity(tableName = "upi_settings")
data class UpiSettingsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "upi_id") val upiId: String,
    @ColumnInfo(name = "merchant_name") val merchantName: String,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "updated_by_admin_id") val updatedByAdminId: Long? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "deposits",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["user_id"]),
        Index(value = ["utr_number"])
    ]
)
data class DepositEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "user_id") val userId: Long,
    @ColumnInfo(name = "amount_paise") val amountPaise: Long,
    @ColumnInfo(name = "upi_id_used") val upiIdUsed: String,
    @ColumnInfo(name = "utr_number") val utrNumber: String,
    val status: String = RequestStatus.PENDING.name,
    @ColumnInfo(name = "admin_note") val adminNote: String = "",
    @ColumnInfo(name = "reviewed_by_admin_id") val reviewedByAdminId: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "reviewed_at") val reviewedAt: Long? = null
)

@Entity(
    tableName = "withdrawals",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["user_id"])]
)
data class WithdrawalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "user_id") val userId: Long,
    @ColumnInfo(name = "amount_paise") val amountPaise: Long,
    @ColumnInfo(name = "payout_method") val payoutMethod: String,
    @ColumnInfo(name = "payout_destination") val payoutDestination: String,
    val status: String = RequestStatus.PENDING.name,
    @ColumnInfo(name = "admin_note") val adminNote: String = "",
    @ColumnInfo(name = "reviewed_by_admin_id") val reviewedByAdminId: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "reviewed_at") val reviewedAt: Long? = null
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["user_id"])]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "user_id") val userId: Long,
    val type: String,
    @ColumnInfo(name = "amount_paise") val amountPaise: Long,
    @ColumnInfo(name = "balance_after_paise") val balanceAfterPaise: Long,
    @ColumnInfo(name = "reference_id") val referenceId: String,
    val description: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "matches",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["player_user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["player_user_id"])]
)
data class MatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "table_name") val tableName: String,
    val mode: String,
    @ColumnInfo(name = "entry_fee_paise") val entryFeePaise: Long,
    @ColumnInfo(name = "prize_pool_paise") val prizePoolPaise: Long,
    @ColumnInfo(name = "player_user_id") val playerUserId: Long,
    @ColumnInfo(name = "opponent_name") val opponentName: String,
    val status: String,
    @ColumnInfo(name = "winner_label") val winnerLabel: String = "",
    @ColumnInfo(name = "turns_played") val turnsPlayed: Int = 0,
    @ColumnInfo(name = "started_at") val startedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "finished_at") val finishedAt: Long? = null
)

@Entity(
    tableName = "admins",
    indices = [Index(value = ["username_or_email"], unique = true)]
)
data class AdminEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    @ColumnInfo(name = "username_or_email") val usernameOrEmail: String,
    @ColumnInfo(name = "password_hash") val passwordHash: String,
    val role: String,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "created_by_admin_id") val createdByAdminId: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "admin_permissions",
    foreignKeys = [
        ForeignKey(
            entity = AdminEntity::class,
            parentColumns = ["id"],
            childColumns = ["admin_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class AdminPermissionsEntity(
    @PrimaryKey @ColumnInfo(name = "admin_id") val adminId: Long,
    @ColumnInfo(name = "manage_upi_settings") val manageUpiSettings: Boolean = false,
    @ColumnInfo(name = "manage_deposits") val manageDeposits: Boolean = false,
    @ColumnInfo(name = "manage_withdrawals") val manageWithdrawals: Boolean = false,
    @ColumnInfo(name = "manage_users") val manageUsers: Boolean = false,
    @ColumnInfo(name = "view_reports_and_matches") val viewReportsAndMatches: Boolean = false,
    @ColumnInfo(name = "manage_admins") val manageAdmins: Boolean = false
)

data class AdminWithPermissions(
    @Embedded val admin: AdminEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "admin_id"
    )
    val permissions: AdminPermissionsEntity?
)

data class UserWithWallet(
    @Embedded val user: UserEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "user_id"
    )
    val wallet: WalletEntity?
)

data class DepositWithUser(
    @Embedded val deposit: DepositEntity,
    @Relation(
        parentColumn = "user_id",
        entityColumn = "id"
    )
    val user: UserEntity?
)

data class WithdrawalWithUser(
    @Embedded val withdrawal: WithdrawalEntity,
    @Relation(
        parentColumn = "user_id",
        entityColumn = "id"
    )
    val user: UserEntity?
)

enum class RequestStatus {
    PENDING, APPROVED, REJECTED
}

enum class TransactionType {
    DEPOSIT_CREDIT,
    WITHDRAWAL_DEBIT,
    WITHDRAWAL_REFUND,
    MATCH_ENTRY_DEBIT,
    MATCH_WIN_CREDIT
}

enum class AdminRole {
    SUPER_ADMIN,
    SUB_ADMIN
}
