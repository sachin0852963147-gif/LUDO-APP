package com.aistudio.ludoroyale.backend.security

import com.aistudio.ludoroyale.backend.db.AdminPermissionsEntity
import com.aistudio.ludoroyale.backend.db.AdminRole

enum class AdminPermission(
    val key: String,
    val title: String,
    val description: String
) {
    MANAGE_UPI_SETTINGS(
        key = "manage_upi_settings",
        title = "Manage UPI Settings",
        description = "Can view and change active UPI ID & Merchant Name."
    ),
    MANAGE_DEPOSITS(
        key = "manage_deposits",
        title = "Manage Deposits",
        description = "Can view and Approve/Reject user Deposit requests."
    ),
    MANAGE_WITHDRAWALS(
        key = "manage_withdrawals",
        title = "Manage Withdrawals",
        description = "Can view and Approve/Reject user Withdrawal requests."
    ),
    MANAGE_USERS(
        key = "manage_users",
        title = "Manage Users",
        description = "Can view user list, wallet balances, and block/unblock users."
    ),
    VIEW_REPORTS_AND_MATCHES(
        key = "view_reports_and_matches",
        title = "Reports & Matches",
        description = "Can view match history and financial reports/stats."
    ),
    MANAGE_ADMINS(
        key = "manage_admins",
        title = "Manage Sub-Admins",
        description = "Can create, edit, disable, or delete Sub-Admins."
    )
}

data class AdminPermissionSet(
    val manageUpiSettings: Boolean = false,
    val manageDeposits: Boolean = false,
    val manageWithdrawals: Boolean = false,
    val manageUsers: Boolean = false,
    val viewReportsAndMatches: Boolean = false,
    val manageAdmins: Boolean = false
) {
    fun has(permission: AdminPermission): Boolean = when (permission) {
        AdminPermission.MANAGE_UPI_SETTINGS -> manageUpiSettings
        AdminPermission.MANAGE_DEPOSITS -> manageDeposits
        AdminPermission.MANAGE_WITHDRAWALS -> manageWithdrawals
        AdminPermission.MANAGE_USERS -> manageUsers
        AdminPermission.VIEW_REPORTS_AND_MATCHES -> viewReportsAndMatches
        AdminPermission.MANAGE_ADMINS -> manageAdmins
    }

    fun grantedList(): List<AdminPermission> = AdminPermission.entries.filter { has(it) }

    fun toEntity(adminId: Long): AdminPermissionsEntity = AdminPermissionsEntity(
        adminId = adminId,
        manageUpiSettings = manageUpiSettings,
        manageDeposits = manageDeposits,
        manageWithdrawals = manageWithdrawals,
        manageUsers = manageUsers,
        viewReportsAndMatches = viewReportsAndMatches,
        manageAdmins = manageAdmins
    )

    companion object {
        fun fullAccess(): AdminPermissionSet = AdminPermissionSet(
            manageUpiSettings = true,
            manageDeposits = true,
            manageWithdrawals = true,
            manageUsers = true,
            viewReportsAndMatches = true,
            manageAdmins = true
        )

        fun fromEntity(entity: AdminPermissionsEntity?, role: String): AdminPermissionSet {
            if (role == AdminRole.SUPER_ADMIN.name) return fullAccess()
            if (entity == null) return AdminPermissionSet()
            return AdminPermissionSet(
                manageUpiSettings = entity.manageUpiSettings,
                manageDeposits = entity.manageDeposits,
                manageWithdrawals = entity.manageWithdrawals,
                manageUsers = entity.manageUsers,
                viewReportsAndMatches = entity.viewReportsAndMatches,
                manageAdmins = entity.manageAdmins
            )
        }
    }
}

data class AdminSession(
    val token: String,
    val adminId: Long,
    val name: String,
    val usernameOrEmail: String,
    val role: AdminRole,
    val permissions: AdminPermissionSet
) {
    fun hasPermission(permission: AdminPermission): Boolean {
        return role == AdminRole.SUPER_ADMIN || permissions.has(permission)
    }
}

data class UserSession(
    val token: String,
    val userId: Long,
    val name: String,
    val phone: String,
    val email: String
)

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: Int = 400) : ApiResult<Nothing>()
}
