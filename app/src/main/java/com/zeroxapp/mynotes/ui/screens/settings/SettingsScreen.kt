package com.zeroxapp.mynotes.ui.screens.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeroxapp.mynotes.ui.components.GlassyCard
import com.zeroxapp.mynotes.ui.components.GlassyDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    
    val theme by viewModel.theme.collectAsState()
    val accentColor by viewModel.accentColor.collectAsState()
    val fontSize by viewModel.fontSize.collectAsState()
    val biometricsEnabled by viewModel.biometricsEnabled.collectAsState()
    val autoLockTime by viewModel.autoLockTime.collectAsState()
    val pinHash by viewModel.pinHash.collectAsState()
    val backupStatus by viewModel.backupStatus.collectAsState()

    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    
    var showAutoLockDialog by remember { mutableStateOf(false) }

    // Backup launchers
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        uri?.let { viewModel.exportBackup(it) }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.restoreBackup(it) }
    }

    // Monitor backup/restore notifications
    LaunchedEffect(backupStatus) {
        when (backupStatus) {
            is SettingsViewModel.BackupStatus.SUCCESS -> {
                val msg = (backupStatus as SettingsViewModel.BackupStatus.SUCCESS).message
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                viewModel.clearBackupStatus()
            }
            is SettingsViewModel.BackupStatus.ERROR -> {
                val msg = (backupStatus as SettingsViewModel.BackupStatus.ERROR).message
                Toast.makeText(context, "Error: $msg", Toast.LENGTH_LONG).show()
                viewModel.clearBackupStatus()
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Theme selection card
            item {
                Text(text = "Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                
                GlassyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(text = "Select Theme Mode", fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("AMOLED", "DARK", "LIGHT").forEach { mode ->
                                val active = theme == mode
                                Button(
                                    onClick = { viewModel.setTheme(mode) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (active) MaterialTheme.colorScheme.primary else Color.DarkGray.copy(alpha = 0.5f)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(text = mode, fontSize = 12.sp, color = if (active) Color.Black else Color.White)
                                }
                            }
                        }
                    }
                }
            }

            // Security Lock Card
            item {
                Text(text = "Security & Privacy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))

                GlassyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Passcode lock toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "PIN Passcode Protection", fontWeight = FontWeight.Bold)
                                Text(text = if (pinHash == null) "Inactive (Tap to setup)" else "Active Lock Screen", fontSize = 12.sp, color = Color.Gray)
                            }
                            Switch(
                                checked = pinHash != null,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        showPinDialog = true
                                    } else {
                                        viewModel.setPin(null)
                                        viewModel.setBiometrics(false)
                                        Toast.makeText(context, "Lock Removed", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }

                        // Fingerprint toggle (active only if PIN is active)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "Fingerprint Biometric Authentication", fontWeight = FontWeight.Bold)
                                Text(text = "Use fingerprints for quick unlock", fontSize = 12.sp, color = Color.Gray)
                            }
                            Switch(
                                checked = biometricsEnabled,
                                onCheckedChange = { viewModel.setBiometrics(it) },
                                enabled = pinHash != null
                            )
                        }

                        // Auto lock duration timer option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAutoLockDialog = true }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "Auto Lock Interval", fontWeight = FontWeight.Bold)
                                val desc = when (autoLockTime) {
                                    0 -> "Immediately on backgrounding"
                                    60 -> "After 1 minute of inactivity"
                                    300 -> "After 5 minutes of inactivity"
                                    -1 -> "Disabled"
                                    else -> "Custom duration"
                                }
                                Text(text = desc, fontSize = 12.sp, color = Color.Gray)
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
                        }
                    }
                }
            }

            // Local Backups Card
            item {
                Text(text = "Data Management (Backup & Restore)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))

                GlassyCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "Create Local ZIP Backup", fontWeight = FontWeight.Bold)
                                Text(text = "Export all notes, sketches and recordings locally.", fontSize = 12.sp, color = Color.Gray)
                            }
                            Button(onClick = { exportLauncher.launch("noteflow_backup.zip") }) {
                                Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Export")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "Restore from ZIP Backup", fontWeight = FontWeight.Bold)
                                Text(text = "Re-import notes and media from ZIP package.", fontSize = 12.sp, color = Color.Gray)
                            }
                            Button(onClick = { importLauncher.launch(arrayOf("application/zip")) }) {
                                Icon(Icons.Default.RestorePage, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Import")
                            }
                        }
                    }
                }
            }
        }
    }

    // Set PIN dialog
    if (showPinDialog) {
        GlassyDialog(
            onDismissRequest = { showPinDialog = false; pinInput = "" },
            title = "Set 4-Digit Passcode"
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pinInput = it },
                    placeholder = { Text("Enter 4 digits...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { showPinDialog = false; pinInput = "" }) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (pinInput.length == 4) {
                                viewModel.setPin(pinInput)
                                showPinDialog = false
                                pinInput = ""
                                Toast.makeText(context, "Passcode configured successfully!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "PIN must be exactly 4 digits.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }

    // Auto lock interval dialog
    if (showAutoLockDialog) {
        val durations = listOf(
            0 to "Lock Immediately",
            60 to "After 1 minute",
            300 to "After 5 minutes",
            -1 to "Never Lock"
        )
        GlassyDialog(
            onDismissRequest = { showAutoLockDialog = false },
            title = "Auto Lock Interval"
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                durations.forEach { (sec, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                viewModel.setAutoLockDuration(sec)
                                showAutoLockDialog = false
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = label, fontWeight = FontWeight.Medium)
                        if (autoLockTime == sec) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
