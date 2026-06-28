package com.zeroxapp.mynotes.ai.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AISettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: AISettingsViewModel = hiltViewModel()
) {
    val apiKey by viewModel.apiKey.collectAsState()
    val model by viewModel.model.collectAsState()
    val temperature by viewModel.temperature.collectAsState()
    val maxTokens by viewModel.maxTokens.collectAsState()
    val streamingEnabled by viewModel.streamingEnabled.collectAsState()
    val autoTitle by viewModel.autoTitle.collectAsState()
    val autoTags by viewModel.autoTags.collectAsState()
    val savedMessage by viewModel.savedMessage.collectAsState()

    var showKey by remember { mutableStateOf(false) }
    var showModelDropdown by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 48.dp, start = 4.dp, end = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Settings", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("NVIDIA NIMs Configuration", color = Color.Gray, fontSize = 12.sp)
                }
                Button(
                    onClick = { viewModel.saveSettings() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF7E36)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save", color = Color.White, fontSize = 13.sp)
                }
            }

            HorizontalDivider(color = Color(0xFF1E1E1E))
            Spacer(modifier = Modifier.height(8.dp))

            // Save confirmation
            AnimatedVisibility(
                visible = savedMessage != null,
                enter = fadeIn(), exit = fadeOut()
            ) {
                savedMessage?.let {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0A2A0A))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(it, color = Color(0xFF4CAF50), fontSize = 13.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.dismissSavedMessage() }, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }

            // ── API Key Section ──────────────────────────────────────
            SettingsSectionHeader(title = "API Key", icon = Icons.Default.Key)

            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { viewModel.setApiKey(it) },
                    label = { Text("NVIDIA NIMs API Key") },
                    placeholder = { Text("nvapi-...", color = Color.DarkGray) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFF7E36).copy(alpha = 0.6f),
                        unfocusedBorderColor = Color(0xFF2A2A2A),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = Color(0xFFFF7E36),
                        unfocusedLabelColor = Color.Gray,
                        cursorColor = Color(0xFFFF7E36)
                    ),
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null,
                                tint = Color.Gray
                            )
                        }
                    },
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Get your API key at: build.nvidia.com",
                    color = Color.DarkGray,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Model Section ────────────────────────────────────────
            SettingsSectionHeader(title = "Model", icon = Icons.Default.Memory)

            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                ExposedDropdownMenuBox(
                    expanded = showModelDropdown,
                    onExpandedChange = { showModelDropdown = it }
                ) {
                    OutlinedTextField(
                        value = model,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Model") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showModelDropdown) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFF7E36).copy(alpha = 0.6f),
                            unfocusedBorderColor = Color(0xFF2A2A2A),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = Color(0xFFFF7E36),
                            unfocusedLabelColor = Color.Gray
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = showModelDropdown,
                        onDismissRequest = { showModelDropdown = false },
                        modifier = Modifier.background(Color(0xFF1A1A1A))
                    ) {
                        viewModel.availableModels.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m, color = Color.White, fontSize = 13.sp) },
                                onClick = { viewModel.setModel(m); showModelDropdown = false }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Generation Parameters ─────────────────────────────────
            SettingsSectionHeader(title = "Generation", icon = Icons.Default.Tune)

            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "Temperature: ${String.format("%.1f", temperature)}",
                    color = Color.Gray, fontSize = 13.sp
                )
                Slider(
                    value = temperature,
                    onValueChange = { viewModel.setTemperature(it) },
                    valueRange = 0f..1f,
                    steps = 9,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFFF7E36),
                        activeTrackColor = Color(0xFFFF7E36),
                        inactiveTrackColor = Color(0xFF2A2A2A)
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Max Tokens: $maxTokens", color = Color.Gray, fontSize = 13.sp)
                Slider(
                    value = maxTokens.toFloat(),
                    onValueChange = { viewModel.setMaxTokens(it.toInt()) },
                    valueRange = 256f..4096f,
                    steps = 14,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFFF7E36),
                        activeTrackColor = Color(0xFFFF7E36),
                        inactiveTrackColor = Color(0xFF2A2A2A)
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Feature Toggles ──────────────────────────────────────
            SettingsSectionHeader(title = "Features", icon = Icons.Default.Bolt)

            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SettingsToggleRow("Streaming Responses", "See AI responses token by token", streamingEnabled) { viewModel.setStreamingEnabled(it) }
                SettingsToggleRow("Auto-Generate Title", "Let AI suggest note titles", autoTitle) { viewModel.setAutoTitle(it) }
                SettingsToggleRow("Auto-Generate Tags", "Let AI suggest note tags", autoTags) { viewModel.setAutoTags(it) }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFFFF7E36), modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(title, color = Color(0xFFFF7E36), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.width(8.dp))
        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFF1E1E1E))
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Color.Gray, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFFFF7E36),
                uncheckedThumbColor = Color.Gray,
                uncheckedTrackColor = Color(0xFF2A2A2A)
            )
        )
    }
}
