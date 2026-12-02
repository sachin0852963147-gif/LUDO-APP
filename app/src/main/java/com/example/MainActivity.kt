package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.res.painterResource
import com.aistudio.ludoroyale.userpanel.UserPanelRoot
import com.example.ui.theme.LudoUserTheme

/**
 * Isolated User Panel entry point ("Ludo Royale").
 * Contains zero visible Admin controls, UPI settings, or approval actions.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LudoUserTheme {
                UserPanelRoot(
                    heroBannerPainter = painterResource(id = R.drawable.img_ludo_hero),
                    onVersionSecretTrigger = {
                        startActivity(Intent(this@MainActivity, AdminPanelActivity::class.java))
                    }
                )
            }
        }
    }
}
