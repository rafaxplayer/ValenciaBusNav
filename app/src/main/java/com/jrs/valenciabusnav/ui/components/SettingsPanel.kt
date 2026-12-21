package com.jrs.valenciabusnav.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.FormatLineSpacing
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jrs.valenciabusnav.R
import com.jrs.valenciabusnav.ui.BusViewModel
import com.jrs.valenciabusnav.ui.theme.ValenciaPrimary
import com.jrs.valenciabusnav.utils.AppUtils

@Composable
fun SettingsPanel(viewModel: BusViewModel) {
    val stopSoundEnabled by viewModel.stopSoundEnabled.collectAsState()
    val showLineInfo by viewModel.showLineInfo.collectAsState()
    val outboundColor by viewModel.outboundColor.collectAsState()
    val inboundColor by viewModel.inboundColor.collectAsState()
    val isNightModeEnabled by viewModel.isNightModeEnabled.collectAsState()
    val isSubscribed by viewModel.isSubscribed.collectAsState()
    val uiState by viewModel.mapUiState.collectAsState()

    val configuration = LocalConfiguration.current
    val panelHeight = configuration.screenHeightDp.dp * 0.75f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(
                Color(0xFF0F172A),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            )
            .border(
                1.dp,
                Color(0xFF334155),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            )
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF64748B))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            if (!isSubscribed) {
                val context = LocalContext.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(52.dp),
                        tint = ValenciaPrimary
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    Text(
                        text = stringResource(R.string.settings_locked_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.settings_locked_desc),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = Color(0xFF94A3B8)
                    )
                    Spacer(modifier = Modifier.size(20.dp))
                    Button(
                        onClick = {
                            AppUtils.findActivity(context)?.let { viewModel.buyPremium(it) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ValenciaPrimary)
                    ) {
                        Text(
                            stringResource(R.string.premium_button_buy),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.padding(top = 4.dp))
                    Text(
                        text = stringResource(R.string.three_days),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = Color(0xFF94A3B8),
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    Text(
                        stringResource(R.string.nav_map_section),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ValenciaPrimary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    SettingsRow(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        label = stringResource(R.string.stop_sound_label),
                        control = {
                            Switch(
                                checked = stopSoundEnabled,
                                onCheckedChange = { viewModel.setStopSoundEnabled(it) }
                            )
                        }
                    )

                    SettingsRow(
                        icon = Icons.Default.Palette,
                        label = stringResource(R.string.night_mode_label),
                        control = {
                            Switch(
                                checked = isNightModeEnabled,
                                onCheckedChange = { viewModel.setNightModeEnabled(it) }
                            )
                        }
                    )

                    SettingsRow(
                        icon = Icons.Default.Navigation,
                        label = stringResource(R.string.show_arrows_label),
                        control = {
                            Switch(
                                checked = uiState.showArrows,
                                onCheckedChange = { viewModel.setShowArrows(it) }
                            )
                        }
                    )

                    SettingsRow(
                        icon = Icons.Default.Info,
                        label = stringResource(R.string.show_next_stop_detail_label),
                        control = {
                            Switch(
                                checked = uiState.showNextStopDetail,
                                onCheckedChange = { viewModel.setShowNextStopDetail(it) }
                            )
                        }
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 16.dp),
                        thickness = 0.5.dp,
                        color = Color(0xFF334155)
                    )

                    Text(
                        stringResource(R.string.visual_settings_section),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ValenciaPrimary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Column(modifier = Modifier.padding(bottom = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.stop_size_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                            Text(
                                "${uiState.stopIconSize.toInt()} dp",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = ValenciaPrimary
                            )
                        }
                        Slider(
                            value = uiState.stopIconSize,
                            onValueChange = { viewModel.setStopSize(it) },
                            valueRange = 20f..44f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column(modifier = Modifier.padding(bottom = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.FormatLineSpacing,
                                    null,
                                    modifier = Modifier.size(20.dp),
                                    tint = Color(0xFF94A3B8)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    stringResource(R.string.line_width_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )
                            }
                            Text(
                                "${uiState.lineWidth.toInt()} px",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = ValenciaPrimary
                            )
                        }
                        Slider(
                            value = uiState.lineWidth,
                            onValueChange = { viewModel.setLineWidth(it) },
                            valueRange = 5f..30f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    SettingsRow(
                        icon = Icons.Default.Info,
                        label = stringResource(R.string.line_info_label),
                        control = {
                            Switch(
                                checked = showLineInfo,
                                onCheckedChange = { viewModel.setShowLineInfo(it) }
                            )
                        }
                    )

                    ColorPickerRow(
                        label = stringResource(R.string.outbound_color_label),
                        selectedColor = outboundColor,
                        onColorSelected = { viewModel.setOutboundColor(it) }
                    )

                    ColorPickerRow(
                        label = stringResource(R.string.inbound_color_label),
                        selectedColor = inboundColor,
                        onColorSelected = { viewModel.setInboundColor(it) }
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    OutlinedButton(
                        onClick = { viewModel.resetSettings() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF94A3B8)),
                        border = BorderStroke(1.dp, Color(0xFF334155))
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.reset_settings_button),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsRow(
    icon: ImageVector,
    label: String,
    control: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, null, modifier = Modifier.size(20.dp), tint = Color(0xFF94A3B8))
            Spacer(Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
        }
        Box(modifier = Modifier.scale(0.8f)) {
            control()
        }
    }
}

@Composable
fun ColorPickerRow(
    label: String,
    selectedColor: Color,
    onColorSelected: (Color) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showDialog = true }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.Palette,
                null,
                modifier = Modifier.size(20.dp),
                tint = Color(0xFF94A3B8)
            )
            Spacer(Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(selectedColor)
                .border(1.dp, Color.LightGray.copy(alpha = 0.5f), CircleShape)
        )
    }

    if (showDialog) {
        ColorPickerDialog(
            title = label,
            onDismiss = { showDialog = false },
            onColorSelected = {
                onColorSelected(it)
                showDialog = false
            }
        )
    }
}

@Composable
fun ColorPickerDialog(
    title: String,
    onDismiss: () -> Unit,
    onColorSelected: (Color) -> Unit
) {
    val colors = listOf(
        Color(0xFFE91E63),
        Color(0xFF4CAF50),
        Color(0xFFFF9800),
        Color(0xFF2196F3),
        Color(0xFF9C27B0),
        Color(0xFF000000),
        Color(0xFF8BC34A),
        Color(0xFFFFC107),
        Color(0xFFFF5722),
        Color(0xFF607D8B)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        shape = RoundedCornerShape(16.dp),
        text = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                colors.forEach { color ->
                    ColorSquare(
                        color = color,
                        onClick = { onColorSelected(color) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close_button)) }
        }
    )
}

@Composable
fun ColorSquare(
    color: Color,
    onClick: () -> Unit,
    size: Int = 38
) {
    Box(
        modifier = Modifier
            .width(size.dp)
            .height(size.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, Color.Black.copy(alpha = 0.1f), CircleShape)
            .clickable { onClick() }
    )
}
