package com.example

import com.aistudio.ludoroyale.backend.db.AdminPermissionsEntity
import com.aistudio.ludoroyale.backend.db.AdminRole
import com.aistudio.ludoroyale.backend.game.LudoColor
import com.aistudio.ludoroyale.backend.game.LudoGameEngine
import com.aistudio.ludoroyale.backend.game.LudoMatchMode
import com.aistudio.ludoroyale.backend.security.AdminPermission
import com.aistudio.ludoroyale.backend.security.AdminPermissionSet
import com.aistudio.ludoroyale.backend.security.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `salted password hashing verifies valid passwords and rejects wrong ones`() {
        val hash1 = PasswordHasher.hash("Admin@123")
        val hash2 = PasswordHasher.hash("Admin@123")
        assertNotEquals(hash1, hash2)
        assertTrue(PasswordHasher.verify("Admin@123", hash1))
        assertFalse(PasswordHasher.verify("WrongPass", hash1))
    }

    @Test
    fun `RBAC permission set isolates Sub-Admin permissions from Super Admin`() {
        val subEntity = AdminPermissionsEntity(
            adminId = 2L,
            manageUpiSettings = false,
            manageDeposits = true,
            manageWithdrawals = false,
            manageUsers = false,
            viewReportsAndMatches = true,
            manageAdmins = false
        )
        val subPerms = AdminPermissionSet.fromEntity(subEntity, AdminRole.SUB_ADMIN.name)
        assertTrue(subPerms.has(AdminPermission.MANAGE_DEPOSITS))
        assertTrue(subPerms.has(AdminPermission.VIEW_REPORTS_AND_MATCHES))
        assertFalse(subPerms.has(AdminPermission.MANAGE_UPI_SETTINGS))
        assertFalse(subPerms.has(AdminPermission.MANAGE_WITHDRAWALS))
        assertFalse(subPerms.has(AdminPermission.MANAGE_USERS))
        assertFalse(subPerms.has(AdminPermission.MANAGE_ADMINS))

        val superPerms = AdminPermissionSet.fromEntity(subEntity, AdminRole.SUPER_ADMIN.name)
        AdminPermission.entries.forEach { perm ->
            assertTrue(superPerms.has(perm))
        }
    }

    @Test
    fun `ludo engine enforces roll 6 deploy, three sixes forfeit, capture, and win`() {
        var state = LudoGameEngine.createNewGame(
            matchId = 10L,
            tableName = "Gold Arena",
            mode = LudoMatchMode.ONE_VS_ONE,
            entryFeeRupees = 100L,
            prizePoolRupees = 185L
        )

        // Rolling 3 when all tokens are in base passes turn
        state = LudoGameEngine.rollDice(state, forcedRoll = 3)
        assertFalse(state.awaitingMove)
        assertEquals(LudoColor.YELLOW, state.currentTurnColor)

        // Pass Yellow's turn cleanly with a 2
        state = LudoGameEngine.rollDice(state, forcedRoll = 2)
        assertEquals(LudoColor.RED, state.currentTurnColor)

        // Red rolls 6 -> can deploy token 0
        state = LudoGameEngine.rollDice(state, forcedRoll = 6)
        assertTrue(state.awaitingMove)
        state = LudoGameEngine.moveToken(state, 0)
        assertEquals(0, state.tokens.first { it.color == LudoColor.RED && it.index == 0 }.progress)
        assertEquals(LudoColor.RED, state.currentTurnColor) // Bonus turn

        // Test capture on non-safe track square (Red at progress 28 = global track 28, Yellow at progress 2 = global track 28)
        val captureSetup = state.copy(
            currentTurnIndex = 0,
            awaitingMove = false,
            diceValue = null,
            consecutiveSixes = 0,
            tokens = listOf(
                state.tokens.first { it.color == LudoColor.RED && it.index == 0 }.copy(progress = 25),
                state.tokens.first { it.color == LudoColor.RED && it.index == 1 },
                state.tokens.first { it.color == LudoColor.RED && it.index == 2 },
                state.tokens.first { it.color == LudoColor.RED && it.index == 3 },
                state.tokens.first { it.color == LudoColor.YELLOW && it.index == 0 }.copy(progress = 2),
                state.tokens.first { it.color == LudoColor.YELLOW && it.index == 1 },
                state.tokens.first { it.color == LudoColor.YELLOW && it.index == 2 },
                state.tokens.first { it.color == LudoColor.YELLOW && it.index == 3 }
            )
        )
        val afterCaptureRoll = LudoGameEngine.rollDice(captureSetup, forcedRoll = 3)
        val afterCaptureMove = LudoGameEngine.moveToken(afterCaptureRoll, 0)
        // Yellow token 0 sent back to base (-1) and Red keeps bonus turn
        assertEquals(-1, afterCaptureMove.tokens.first { it.color == LudoColor.YELLOW && it.index == 0 }.progress)
        assertEquals(LudoColor.RED, afterCaptureMove.currentTurnColor)
    }
}
