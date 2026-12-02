package com.aistudio.ludoroyale.userpanel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aistudio.ludoroyale.backend.api.LudoBackendApi
import com.aistudio.ludoroyale.backend.db.WalletEntity
import com.aistudio.ludoroyale.backend.db.WithdrawalEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UserWithdrawalScreen(
    wallet: WalletEntity?,
    withdrawals: List<WithdrawalEntity>,
    isLoading: Boolean,
    onSubmitWithdrawal: (amountRupees: Long, method: String, destination: String, onSuccess: () -> Unit) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var payoutMethod by remember { mutableStateOf("UPI") }
    var destinationText by remember { mutableStateOf("") }

    val availableRupees = (wallet?.balancePaise ?: 0L) / 100.0
    val parsedAmount = amountText.toLongOrNull() ?: 0L

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Withdraw Funds",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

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
                                text = "Withdrawable Balance",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF94A3B8)
                            )
                            Text(
                                text = "₹${String.format(Locale.US, "%.2f", availableRupees)}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF6EE7B7)
                            )
                        }
                        Text(
                            text = "Min ₹${LudoBackendApi.MIN_WITHDRAWAL_RUPEES}\nMax ₹${LudoBackendApi.MAX_WITHDRAWAL_RUPEES}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF12262B)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = payoutMethod == "UPI",
                                onClick = {
                                    payoutMethod = "UPI"
                                    destinationText = ""
                                },
                                shape = SegmentedButtonDefaults.itemShape(0, 2),
                                modifier = Modifier.testTag("withdraw_method_upi")
                            ) {
                                Text("UPI ID")
                            }
                            SegmentedButton(
                                selected = payoutMethod == "BANK",
                                onClick = {
                                    payoutMethod = "BANK"
                                    destinationText = ""
                                },
                                shape = SegmentedButtonDefaults.itemShape(1, 2),
                                modifier = Modifier.testTag("withdraw_method_bank")
                            ) {
                                Text("Bank Transfer")
                            }
                        }

                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it.filter { ch -> ch.isDigit() }.take(6) },
                            label = { Text("Withdrawal Amount (₹)") },
                            prefix = { Text("₹ ", fontWeight = FontWeight.Bold) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdraw_amount_input")
                        )

                        OutlinedTextField(
                            value = destinationText,
                            onValueChange = { destinationText = it },
                            label = {
                                Text(
                                    if (payoutMethod == "UPI") "Your UPI ID (e.g. player@okicici)"
                                    else "Bank A/C No. & IFSC (e.g. 5010023456 / HDFC0001234)"
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.AccountBalance, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdraw_destination_input")
                        )

                        Button(
                            onClick = {
                                onSubmitWithdrawal(parsedAmount, payoutMethod, destinationText) {
                                    amountText = ""
                                    destinationText = ""
                                }
                            },
                            enabled = !isLoading && parsedAmount > 0,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFF5B82E),
                                contentColor = Color(0xFF0A191C)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("submit_withdrawal_button")
                        ) {
                            Text("Request Withdrawal", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Text(
                    text = "Withdrawal History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        if (withdrawals.isEmpty()) {
            item {
                Text(
                    text = "No withdrawal requests yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        } else {
            items(withdrawals, key = { it.id }) { wd ->
                WithdrawalHistoryCard(wd)
            }
        }
    }
}

@Composable
private fun WithdrawalHistoryCard(wd: WithdrawalEntity) {
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val (label, badgeBg, badgeText) = when (wd.status) {
        "APPROVED" -> Triple("APPROVED / PAID", Color(0xFF133A2E), Color(0xFF6EE7B7))
        "REJECTED" -> Triple("REJECTED (REFUNDED)", Color(0xFF4C1D24), Color(0xFFFCA5A5))
        else -> Triple("PENDING", Color(0xFF3E3012), Color(0xFFFCD34D))
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF112328)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "₹${wd.amountPaise / 100}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Surface(color = badgeBg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = "${wd.payoutMethod}: ${wd.payoutDestination}",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFCBD5E1)
            )
            Text(
                text = dateFmt.format(Date(wd.createdAt)) +
                    if (wd.adminNote.isNotBlank()) " • ${wd.adminNote}" else "",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8)
            )
        }
    }
}
