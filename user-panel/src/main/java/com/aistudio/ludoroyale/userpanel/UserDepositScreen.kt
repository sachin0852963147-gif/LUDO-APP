package com.aistudio.ludoroyale.userpanel

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aistudio.ludoroyale.backend.db.DepositEntity
import com.aistudio.ludoroyale.backend.db.UpiSettingsEntity
import com.aistudio.ludoroyale.backend.qr.UpiQrGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val QUICK_DEPOSIT_AMOUNTS = listOf(50L, 100L, 200L, 500L, 1000L)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserDepositScreen(
    activeUpi: UpiSettingsEntity?,
    deposits: List<DepositEntity>,
    isLoading: Boolean,
    onSubmitDeposit: (amountRupees: Long, utrNumber: String, onSuccess: () -> Unit) -> Unit,
    onToastMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var amountText by remember { mutableStateOf("100") }
    var utrText by remember { mutableStateOf("") }

    val parsedAmount = amountText.toLongOrNull() ?: 0L
    val upiId = activeUpi?.upiId ?: "ludoroyale@okaxis"
    val merchantName = activeUpi?.merchantName ?: "Ludo Royale Gaming"

    val upiUri = remember(upiId, merchantName, parsedAmount) {
        if (parsedAmount > 0) {
            UpiQrGenerator.buildUpiPaymentUri(
                upiId = upiId,
                merchantName = merchantName,
                amountRupees = parsedAmount.toDouble()
            )
        } else {
            ""
        }
    }

    val qrBitmap = remember(upiUri) {
        if (upiUri.isNotBlank()) UpiQrGenerator.generateQrBitmap(upiUri, 520) else null
    }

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
                    text = "Deposit / Add Money",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                // Step 1: Amount Selection
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF12262B)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "1. Enter or Select Amount (INR)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF5B82E)
                        )
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { input ->
                                amountText = input.filter { it.isDigit() }.take(6)
                            },
                            label = { Text("Deposit Amount (₹)") },
                            prefix = { Text("₹ ", fontWeight = FontWeight.Bold) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("deposit_amount_input")
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QUICK_DEPOSIT_AMOUNTS.forEach { preset ->
                                FilterChip(
                                    selected = parsedAmount == preset,
                                    onClick = { amountText = preset.toString() },
                                    label = { Text("₹$preset", fontWeight = FontWeight.SemiBold) },
                                    modifier = Modifier.testTag("quick_deposit_$preset")
                                )
                            }
                        }
                    }
                }

                // Step 2: Dynamic UPI QR Code
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF12262B)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "2. Scan & Pay via UPI",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF5B82E)
                            )
                            Surface(
                                color = Color(0xFF1A3A34),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (parsedAmount > 0) "₹$parsedAmount" else "Enter Amount",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6EE7B7),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (qrBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .size(210.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White)
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "Dynamic UPI QR Code for ₹$parsedAmount",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("dynamic_upi_qr_image")
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(180.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF1E373D)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.QrCode2,
                                        contentDescription = null,
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = "Enter ₹10+ to generate QR",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }
                        }

                        // Active Merchant & UPI ID row
                        Surface(
                            color = Color(0xFF0D1D21),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = merchantName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF94A3B8)
                                    )
                                    Text(
                                        text = upiId,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.testTag("deposit_active_upi_text")
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("UPI ID", upiId))
                                        onToastMessage("Copied UPI ID: $upiId")
                                    },
                                    modifier = Modifier.testTag("copy_upi_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy UPI ID",
                                        tint = Color(0xFFF5B82E)
                                    )
                                }
                            }
                        }

                        if (upiUri.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri))
                                        context.startActivity(intent)
                                    }.onFailure {
                                        onToastMessage("No UPI app detected on device. Scan QR or pay to $upiId and submit UTR below.")
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_upi_app_button")
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text("Pay ₹$parsedAmount in UPI App")
                            }
                        }
                    }
                }

                // Step 3: UTR Verification Submission
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF12262B)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "3. Submit UTR / Transaction Ref ID",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF5B82E)
                        )
                        OutlinedTextField(
                            value = utrText,
                            onValueChange = { utrText = it.uppercase().take(24) },
                            label = { Text("12-digit UTR / Reference Number") },
                            leadingIcon = { Icon(Icons.Default.ReceiptLong, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("deposit_utr_input")
                        )
                        Button(
                            onClick = {
                                onSubmitDeposit(parsedAmount, utrText) {
                                    utrText = ""
                                }
                            },
                            enabled = !isLoading && parsedAmount >= 10,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFF5B82E),
                                contentColor = Color(0xFF0A191C)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("submit_deposit_button")
                        ) {
                            Text("Submit Deposit Request", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Text(
                    text = "Deposit History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        if (deposits.isEmpty()) {
            item {
                Text(
                    text = "No deposits yet. Your wallet credits once Admin approves your UTR.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        } else {
            items(deposits, key = { it.id }) { dep ->
                DepositHistoryCard(dep)
            }
        }
    }
}

@Composable
private fun DepositHistoryCard(deposit: DepositEntity) {
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val (badgeBg, badgeText) = when (deposit.status) {
        "APPROVED" -> Color(0xFF133A2E) to Color(0xFF6EE7B7)
        "REJECTED" -> Color(0xFF4C1D24) to Color(0xFFFCA5A5)
        else -> Color(0xFF3E3012) to Color(0xFFFCD34D)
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
                    text = "₹${deposit.amountPaise / 100}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Surface(color = badgeBg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = deposit.status,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = "UTR: ${deposit.utrNumber} • To: ${deposit.upiIdUsed}",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFCBD5E1)
            )
            Text(
                text = dateFmt.format(Date(deposit.createdAt)) +
                    if (deposit.adminNote.isNotBlank()) " • ${deposit.adminNote}" else "",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8)
            )
        }
    }
}
