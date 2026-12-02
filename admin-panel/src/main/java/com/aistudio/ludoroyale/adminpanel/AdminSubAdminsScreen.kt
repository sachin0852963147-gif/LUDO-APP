package com.aistudio.ludoroyale.adminpanel

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aistudio.ludoroyale.backend.db.AdminRole
import com.aistudio.ludoroyale.backend.db.AdminWithPermissions
import com.aistudio.ludoroyale.backend.security.AdminPermission
import com.aistudio.ludoroyale.backend.security.AdminPermissionSet

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminSubAdminsScreen(
    admins: List<AdminWithPermissions>,
    onCreateSubAdmin: (
        name: String,
        usernameOrEmail: String,
        password: String,
        isActive: Boolean,
        permissions: AdminPermissionSet,
        onSuccess: () -> Unit
    ) -> Unit,
    onUpdateSubAdmin: (
        adminId: Long,
        name: String,
        newPasswordOrNull: String?,
        isActive: Boolean,
        permissions: AdminPermissionSet,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteSubAdmin: (adminId: Long) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingAdmin by remember { mutableStateOf<AdminWithPermissions?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Role-Based Admins",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Grant granular permissions per Sub-Admin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF59E0B),
                        contentColor = Color(0xFF090E1A)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("create_sub_admin_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("New Sub-Admin", fontWeight = FontWeight.Bold)
                }
            }
        }

        items(admins, key = { it.admin.id }) { item ->
            val admin = item.admin
            val isSuper = admin.role == AdminRole.SUPER_ADMIN.name
            val perms = AdminPermissionSet.fromEntity(item.permissions, admin.role)

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = admin.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Surface(
                                    color = if (isSuper) Color(0xFF451A03) else Color(0xFF1E3A8A),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = admin.role,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSuper) Color(0xFFFBBF24) else Color(0xFF93C5FD),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    color = if (admin.isActive) Color(0xFF064E3B) else Color(0xFF4C1D24),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (admin.isActive) "ACTIVE" else "INACTIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = admin.usernameOrEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8)
                            )
                        }

                        if (!isSuper) {
                            Row {
                                IconButton(
                                    onClick = { editingAdmin = item },
                                    modifier = Modifier.testTag("edit_admin_${admin.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Sub-Admin",
                                        tint = Color(0xFF93C5FD)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteSubAdmin(admin.id) },
                                    modifier = Modifier.testTag("delete_admin_${admin.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Sub-Admin",
                                        tint = Color(0xFFFCA5A5)
                                    )
                                }
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val granted = perms.grantedList()
                        if (granted.isEmpty()) {
                            Text(
                                text = "No module permissions granted",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8)
                            )
                        } else {
                            granted.forEach { perm ->
                                Surface(
                                    color = Color(0xFF0F172A),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = perm.key,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFA7F3D0),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        SubAdminEditorDialog(
            existing = null,
            onDismiss = { showCreateDialog = false },
            onSave = { name, username, password, isActive, permSet ->
                onCreateSubAdmin(name, username, password, isActive, permSet) {
                    showCreateDialog = false
                }
            }
        )
    }

    val target = editingAdmin
    if (target != null) {
        SubAdminEditorDialog(
            existing = target,
            onDismiss = { editingAdmin = null },
            onSave = { name, _, password, isActive, permSet ->
                onUpdateSubAdmin(
                    target.admin.id,
                    name,
                    password.ifBlank { null },
                    isActive,
                    permSet
                ) {
                    editingAdmin = null
                }
            }
        )
    }
}

@Composable
private fun SubAdminEditorDialog(
    existing: AdminWithPermissions?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        usernameOrEmail: String,
        password: String,
        isActive: Boolean,
        permissions: AdminPermissionSet
    ) -> Unit
) {
    val isEdit = existing != null
    var name by remember { mutableStateOf(existing?.admin?.name ?: "") }
    var username by remember { mutableStateOf(existing?.admin?.usernameOrEmail ?: "") }
    var password by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(existing?.admin?.isActive ?: true) }
    var permSet by remember {
        mutableStateOf(
            if (existing != null) AdminPermissionSet.fromEntity(existing.permissions, existing.admin.role)
            else AdminPermissionSet()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Sub-Admin" else "Create Sub-Admin") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subadmin_name_input")
                )
                if (!isEdit) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Email or Username") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subadmin_username_input")
                    )
                }
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(if (isEdit) "New Password (leave blank to keep)" else "Password (6+ chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subadmin_password_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Account Active", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        modifier = Modifier.testTag("subadmin_active_switch")
                    )
                }

                Text(
                    text = "Granular Module Permissions:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                AdminPermission.entries.forEach { perm ->
                    val checked = permSet.has(perm)
                    val toggle = {
                        permSet = when (perm) {
                            AdminPermission.MANAGE_UPI_SETTINGS -> permSet.copy(manageUpiSettings = !checked)
                            AdminPermission.MANAGE_DEPOSITS -> permSet.copy(manageDeposits = !checked)
                            AdminPermission.MANAGE_WITHDRAWALS -> permSet.copy(manageWithdrawals = !checked)
                            AdminPermission.MANAGE_USERS -> permSet.copy(manageUsers = !checked)
                            AdminPermission.VIEW_REPORTS_AND_MATCHES -> permSet.copy(viewReportsAndMatches = !checked)
                            AdminPermission.MANAGE_ADMINS -> permSet.copy(manageAdmins = !checked)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { toggle() }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { toggle() },
                            modifier = Modifier.testTag("perm_checkbox_${perm.key}")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = perm.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${perm.key} — ${perm.description}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, username, password, isActive, permSet) },
                modifier = Modifier.testTag("save_subadmin_button")
            ) {
                Text(if (isEdit) "Save Changes" else "Create Sub-Admin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
