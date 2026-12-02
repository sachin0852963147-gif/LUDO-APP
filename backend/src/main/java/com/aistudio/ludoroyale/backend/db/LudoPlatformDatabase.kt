package com.aistudio.ludoroyale.backend.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.aistudio.ludoroyale.backend.security.PasswordHasher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        WalletEntity::class,
        UpiSettingsEntity::class,
        DepositEntity::class,
        WithdrawalEntity::class,
        TransactionEntity::class,
        MatchEntity::class,
        AdminEntity::class,
        AdminPermissionsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LudoPlatformDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun walletDao(): WalletDao
    abstract fun upiSettingsDao(): UpiSettingsDao
    abstract fun depositDao(): DepositDao
    abstract fun withdrawalDao(): WithdrawalDao
    abstract fun transactionDao(): TransactionDao
    abstract fun matchDao(): MatchDao
    abstract fun adminDao(): AdminDao

    companion object {
        @Volatile
        private var INSTANCE: LudoPlatformDatabase? = null

        const val DEFAULT_SUPER_ADMIN_USERNAME = "superadmin@ludoroyale.in"
        const val DEFAULT_SUPER_ADMIN_PASS = "Admin@123"

        fun getInstance(context: Context): LudoPlatformDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { db ->
                    INSTANCE = db
                }
            }
        }

        private fun buildDatabase(context: Context): LudoPlatformDatabase {
            val dbScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            return Room.databaseBuilder(
                context,
                LudoPlatformDatabase::class.java,
                "ludo_royale_platform.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        dbScope.launch {
                            seedInitialPlatformConfig(getInstance(context))
                        }
                    }
                })
                .build()
        }

        suspend fun seedInitialPlatformConfig(db: LudoPlatformDatabase) {
            val adminDao = db.adminDao()
            if (adminDao.findByUsernameOrEmail(DEFAULT_SUPER_ADMIN_USERNAME) == null) {
                val superAdminId = adminDao.insertAdmin(
                    AdminEntity(
                        name = "Super Admin",
                        usernameOrEmail = DEFAULT_SUPER_ADMIN_USERNAME,
                        passwordHash = PasswordHasher.hash(DEFAULT_SUPER_ADMIN_PASS),
                        role = AdminRole.SUPER_ADMIN.name,
                        isActive = true,
                        createdByAdminId = null
                    )
                )
                adminDao.insertPermissions(
                    AdminPermissionsEntity(
                        adminId = superAdminId,
                        manageUpiSettings = true,
                        manageDeposits = true,
                        manageWithdrawals = true,
                        manageUsers = true,
                        viewReportsAndMatches = true,
                        manageAdmins = true
                    )
                )
                val upiDao = db.upiSettingsDao()
                if (upiDao.getActiveSettings() == null) {
                    upiDao.insertSettings(
                        UpiSettingsEntity(
                            upiId = "ludoroyale@okaxis",
                            merchantName = "Ludo Royale Gaming",
                            isActive = true,
                            updatedByAdminId = superAdminId
                        )
                    )
                }
            }
        }
    }
}
