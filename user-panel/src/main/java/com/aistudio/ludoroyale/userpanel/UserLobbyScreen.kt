package com.aistudio.ludoroyale.userpanel

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.ludoroyale.backend.db.WalletEntity
import com.aistudio.ludoroyale.backend.game.LudoMatchMode
import java.util.Locale

data class LudoTableTier(
    val id: String,
    val title: String,
    val mode: LudoMatchMode,
    val entryRupees: Long,
    val prizeRupees: Long,
    val badge: String,
    val accent: Color
)

private val MATCH_TABLES = listOf(
    LudoTableTier(
        id = "practice_free",
        title = "Practice Warmup",
        mode = LudoMatchMode.ONE_VS_ONE,
        entryRupees = 0L,
        prizeRupees = 0L,
        badge = "FREE PRACTICE",
        accent = Color(0xFF34D399)
    ),
    LudoTableTier(
        id = "quick_25",
        title = "Bronze Duel",
        mode = LudoMatchMode.ONE_VS_ONE,
        entryRupees = 25L,
        prizeRupees = 45L,
        badge = "1v1 FAST",
        accent = Color(0xFF38BDF8)
    ),
    LudoTableTier(
        id = "silver_50",
        title = "Emerald Classic",
        mode = LudoMatchMode.FOUR_PLAYER,
        entryRupees = 50L,
        prizeRupees = 180L,
        badge = "4 PLAYERS",
        accent = Color(0xFF10B981)
    ),
    LudoTableTier(
        id = "gold_100",
        title = "Gold Arena",
        mode = LudoMatchMode.ONE_VS_ONE,
        entryRupees = 100L,
        prizeRupees = 185L,
        badge = "POPULAR",
        accent = Color(0xFFF5B82E)
    ),
    LudoTableTier(
        id = "royale_500",
        title = "Grandmaster Pot",
        mode = LudoMatchMode.FOUR_PLAYER,
        entryRupees = 500L,
        prizeRupees = 1800L,
        badge = "HIGH STAKES",
        accent = Color(0xFFF43F5E)
    )
)

@Composable
fun UserLobbyScreen(
    playerName: String,
    wallet: WalletEntity?,
    heroBannerPainter: Painter,
    onDepositClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    onJoinTable: (LudoTableTier) -> Unit
) {
    val balancePaise = wallet?.balancePaise ?: 0L
    val balanceRupees = balancePaise / 100.0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = heroBannerPainter,
                        contentDescription = "Ludo Royale Lobby Banner",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xDD071518), Color(0x55071518))
                                )
                            )
                            .padding(18.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Welcome back, $playerName",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Roll smart, capture rivals, win real cash pots.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                    }
                }

                // Wallet Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF132C32)),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalanceWallet,
                                        contentDescription = "Wallet Balance",
                                        tint = Color(0xFFF5B82E),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "WALLET BALANCE",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                                Text(
                                    text = "₹${String.format(Locale.US, "%.2f", balanceRupees)}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.testTag("user_wallet_balance_text")
                                )
                            }

                            Surface(
                                color = Color(0xFF193C38),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "Bonus: ₹0",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF6EE7B7),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onDepositClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFF5B82E),
                                    contentColor = Color(0xFF0A191C)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("lobby_deposit_button")
                            ) {
                                Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Add Money", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onWithdrawClick,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("lobby_withdraw_button")
                            ) {
                                Icon(Icons.Default.ArrowOutward, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Withdraw")
                            }
                        }
                    }
                }

                Text(
                    text = "Ludo Match Tables",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        items(MATCH_TABLES, key = { it.id }) { tier ->
            val canAfford = balancePaise >= tier.entryRupees * 100L
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF112328)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = tier.accent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = tier.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tier.accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (tier.mode == LudoMatchMode.ONE_VS_ONE) Icons.Default.Person else Icons.Default.Groups,
                                    contentDescription = null,
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = tier.mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }
                        Text(
                            text = tier.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (tier.entryRupees == 0L) "Entry: Free" else "Entry: ₹${tier.entryRupees}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = Color(0xFFF5B82E),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (tier.prizeRupees == 0L) "Practice" else "Win ₹${tier.prizeRupees}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF5B82E)
                                )
                            }
                        }
                    }

                    if (canAfford) {
                        Button(
                            onClick = { onJoinTable(tier) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tier.accent,
                                contentColor = Color(0xFF071316)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("join_table_${tier.id}")
                        ) {
                            Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Play", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        FilledTonalButton(
                            onClick = onDepositClick,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("deposit_for_${tier.id}")
                        ) {
                            Text("Add ₹${tier.entryRupees}")
                        }
                    }
                }
            }
        }
    }
}
