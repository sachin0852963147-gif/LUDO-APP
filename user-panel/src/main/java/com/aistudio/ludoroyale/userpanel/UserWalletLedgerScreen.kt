package com.aistudio.ludoroyale.userpanel

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.ludoroyale.backend.db.MatchEntity
import com.aistudio.ludoroyale.backend.db.TransactionEntity
import com.aistudio.ludoroyale.backend.db.TransactionType
import com.aistudio.ludoroyale.backend.security.UserSession
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UserWalletLedgerScreen(
    session: UserSession,
    transactions: List<TransactionEntity>,
    matches: List<MatchEntity>,
    onLogout: () -> Unit,
    onVersionSecretTrigger: () -> Unit = {}
) {
    var subTab by remember { mutableIntStateOf(0) }
    var versionTapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = Color(0xFF132C32),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = session.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${session.phone} • ${session.email}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier.testTag("user_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sign Out",
                                tint = Color(0xFFFCA5A5)
                            )
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = subTab == 0,
                        onClick = { subTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) {
                        Text("Transactions (${transactions.size})")
                    }
                    SegmentedButton(
                        selected = subTab == 1,
                        onClick = { subTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) {
                        Text("Matches (${matches.size})")
                    }
                }
            }
        }

        if (subTab == 0) {
            if (transactions.isEmpty()) {
                item {
                    Text(
                        text = "No wallet transactions recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8),
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            } else {
                items(transactions, key = { it.id }) { tx ->
                    val isCredit = tx.type == TransactionType.DEPOSIT_CREDIT.name ||
                        tx.type == TransactionType.MATCH_WIN_CREDIT.name ||
                        tx.type == TransactionType.WITHDRAWAL_REFUND.name
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF112328)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "${dateFmt.format(Date(tx.createdAt))} • Bal ₹${tx.balanceAfterPaise / 100}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Text(
                                text = (if (isCredit) "+" else "-") + "₹${tx.amountPaise / 100}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isCredit) Color(0xFF6EE7B7) else Color(0xFFFCA5A5)
                            )
                        }
                    }
                }
            }
        } else {
            if (matches.isEmpty()) {
                item {
                    Text(
                        text = "No Ludo matches played yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8),
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            } else {
                items(matches, key = { it.id }) { m ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF112328)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${m.tableName} (${m.mode})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Entry ₹${m.entryFeePaise / 100} • Prize ₹${m.prizePoolPaise / 100} • ${m.turnsPlayed} turns",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Surface(
                                color = when (m.status) {
                                    "WON" -> Color(0xFF133A2E)
                                    "LOST" -> Color(0xFF4C1D24)
                                    else -> Color(0xFF3E3012)
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = m.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when (m.status) {
                                        "WON" -> Color(0xFF6EE7B7)
                                        "LOST" -> Color(0xFFFCA5A5)
                                        else -> Color(0xFFFCD34D)
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Ludo Royale • v1.0.0",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF64748B),
                modifier = Modifier
                    .padding(top = 12.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapMs > 2500L) {
                            versionTapCount = 1
                        } else {
                            versionTapCount += 1
                        }
                        lastTapMs = now
                        if (versionTapCount >= 5) {
                            versionTapCount = 0
                            onVersionSecretTrigger()
                        }
                    }
                    .testTag("user_ledger_version_footer")
            )
        }
    }
}
