package com.example.people

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.common.ZacPanelCard
import com.example.common.ZacScreenHeader
import com.example.common.ZacStatusBadge
import com.example.database.PeopleContactEntity
import com.example.ui.theme.ZacBgPrimary
import com.example.ui.theme.ZacCrimson
import com.example.ui.theme.ZacCyan
import com.example.ui.theme.ZacEmerald
import com.example.ui.theme.ZacTextSecondary
import com.example.ui.theme.ZacViolet
import java.util.UUID

@Composable
fun PeopleHubScreen(
    contacts: List<PeopleContactEntity>,
    activeWorkspaceId: String,
    onAddContact: (PeopleContactEntity) -> Unit,
    onDeleteContact: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var sharedFile by remember { mutableStateOf("") }

    val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                        val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                        val cid = if (idIdx >= 0) cursor.getString(idIdx) else ""
                        val cname = if (nameIdx >= 0) cursor.getString(nameIdx) else "Contact"
                        var cphone = ""
                        if (cid.isNotBlank()) {
                            context.contentResolver.query(
                                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                                null,
                                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                                arrayOf(cid),
                                null
                            )?.use { pCursor ->
                                if (pCursor.moveToFirst()) {
                                    val numIdx = pCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                                    if (numIdx >= 0) cphone = pCursor.getString(numIdx)
                                }
                            }
                        }
                        onAddContact(
                            PeopleContactEntity(
                                id = UUID.randomUUID().toString(),
                                displayName = cname,
                                phone = cphone,
                                workspaceId = activeWorkspaceId
                            )
                        )
                    }
                }
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) contactPicker.launch(null)
    }

    Scaffold(
        containerColor = ZacBgPrimary,
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }, containerColor = ZacCyan, contentColor = ZacBgPrimary) {
                Icon(Icons.Default.Add, contentDescription = "Pin Person")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).safeDrawingPadding()) {
            ZacScreenHeader("People Hub", subtitle = "Workspace communication shortcuts & pinned contacts", onBack = onBack) {
                OutlinedButton(onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                        contactPicker.launch(null)
                    } else {
                        permLauncher.launch(Manifest.permission.READ_CONTACTS)
                    }
                }) { Text("Import") }
            }

            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    ZacPanelCard(borderColor = ZacCyan.copy(alpha = 0.45f)) {
                        Text(
                            "Uses standard Android Dial/SMS/Email intents and optional READ_CONTACTS consent. Does not access private messages from third-party messaging apps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZacTextSecondary
                        )
                    }
                }
                if (contacts.isEmpty()) {
                    item {
                        ZacPanelCard {
                            Text("No Pinned Contacts Yet", style = MaterialTheme.typography.titleMedium)
                            Text("Tap + to pin a contact or Import from Android Contacts.", style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                        }
                    }
                }
                items(contacts, key = { it.id }) { person ->
                    ZacPanelCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(person.displayName, style = MaterialTheme.typography.titleMedium)
                                    ZacStatusBadge(person.workspaceId, ZacViolet)
                                }
                                if (person.phone.isNotBlank()) Text(person.phone, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                                if (person.email.isNotBlank()) Text(person.email, style = MaterialTheme.typography.bodySmall, color = ZacTextSecondary)
                                if (person.sharedFilePath.isNotBlank()) Text("Shared: ${person.sharedFilePath}", style = MaterialTheme.typography.labelSmall, color = ZacCyan)
                            }
                            if (person.phone.isNotBlank()) {
                                IconButton(onClick = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${person.phone}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                }) { Icon(Icons.Default.Call, contentDescription = "Dial", tint = ZacEmerald) }
                                IconButton(onClick = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${person.phone}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                }) { Icon(Icons.AutoMirrored.Filled.Message, contentDescription = "SMS", tint = ZacCyan) }
                            }
                            if (person.email.isNotBlank()) {
                                IconButton(onClick = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${person.email}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                }) { Icon(Icons.Default.Email, contentDescription = "Email", tint = ZacCyan) }
                            }
                            IconButton(onClick = { onDeleteContact(person.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Unpin", tint = ZacCrimson)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Pin Contact to $activeWorkspaceId") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                    OutlinedTextField(value = sharedFile, onValueChange = { sharedFile = it }, label = { Text("Shared File Bookmark") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onAddContact(
                            PeopleContactEntity(
                                id = UUID.randomUUID().toString(),
                                displayName = name.trim(),
                                phone = phone.trim(),
                                email = email.trim(),
                                workspaceId = activeWorkspaceId,
                                sharedFilePath = sharedFile.trim()
                            )
                        )
                    }
                    name = ""; phone = ""; email = ""; sharedFile = ""
                    showAddDialog = false
                }) { Text("Pin") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}
