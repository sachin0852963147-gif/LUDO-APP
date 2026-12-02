package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.res.painterResource
import com.aistudio.ludoroyale.adminpanel.AdminPanelRoot
import com.example.ui.theme.LudoAdminTheme

/**
 * Isolated Admin Panel entry point ("Ludo Admin").
 * Separate launcher task with protected Admin / Sub-Admin RBAC login.
 */
class AdminPanelActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LudoAdminTheme {
                AdminPanelRoot(
                    adminBannerPainter = painterResource(id = R.drawable.img_admin_shield)
                )
            }
        }
    }
}
