package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import java.io.File

@Composable
fun SettingsScreenCompose(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // Preferences states linked with shared preferences flow
    val defaultQuality by viewModel.defaultQuality.collectAsState()
    val bufferSeconds by viewModel.bufferSeconds.collectAsState()
    val autoplay by viewModel.autoplay.collectAsState()

    // Dialog sheets controllers
    var showQualityDialog by remember { mutableStateOf(false) }
    var showBufferDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    // Grabaciones direct folder paths calculations
    val recordingDirPath = remember {
        val folder = File(Environment.getExternalStorageDirectory(), "VIDEX/Grabaciones")
        if (folder.exists()) folder.absolutePath else context.getExternalFilesDir(null)?.absolutePath + "/VIDEX/Grabaciones"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 80.dp)
                .verticalScroll(scrollState)
        ) {
            // Section Header
            Text(
                text = "CONFIGURACIÓN",
                color = Accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.08.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
            )

            // --- REPRODUCCIÓN GROUP ---
            SettingsSectionHeader("REPRODUCCIÓN")
            
            SettingsListItem(
                title = "Calidad por defecto",
                subtitle = "Resolución máxima ajustada para tu teléfono: $defaultQuality",
                onClick = { showQualityDialog = true },
                testTag = "setting_quality_item"
            )

            SettingsListItem(
                title = "Búfer de red",
                subtitle = "Minimiza cortes en redes inestables: $bufferSeconds",
                onClick = { showBufferDialog = true },
                testTag = "setting_buffer_item"
            )

            SettingsSwitchItem(
                title = "Reproducción automática",
                subtitle = "Inicia el reproductor al entrar en un canal",
                checked = autoplay,
                onCheckedChange = { viewModel.setAutoplay(it) },
                testTag = "setting_autoplay_switch"
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
            Spacer(modifier = Modifier.height(16.dp))

            // --- GRABACIONES GROUP ---
            SettingsSectionHeader("GRABACIONES")

            SettingsReadOnlyItem(
                title = "Carpeta de grabaciones",
                subtitle = recordingDirPath
            )

            SettingsListItem(
                title = "Limpiar grabaciones",
                subtitle = "Borra todo el contenido temporal descargado en disco",
                onClick = { showClearConfirm = true },
                titleColor = RedLive,
                testTag = "setting_clear_recordings_item"
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
            Spacer(modifier = Modifier.height(16.dp))

            // --- ACERCA DE GROUP ---
            SettingsSectionHeader("ACERCA DE")

            SettingsReadOnlyItem(
                title = "Versión",
                subtitle = "1.0.0 (Optimizada para Gama Media/Baja)"
            )

            SettingsListItem(
                title = "Sitio web",
                subtitle = "videx.lol",
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://videx.lol"))
                    context.startActivity(intent)
                },
                testTag = "setting_website_item"
            )
        }

        // --- DIALOG DICTIONARY OVERLAYS ---

        // DEFAULT QUALITY LIMIT SELECTOR
        if (showQualityDialog) {
            val options = listOf("Auto", "1080p", "720p", "480p", "360p")
            AlertDialog(
                onDismissRequest = { showQualityDialog = false },
                containerColor = Surface,
                titleContentColor = Accent,
                textContentColor = TextPrimary,
                title = { Text("Asignar Calidad por defecto", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Consejo: En teléfonos de gama baja, elegir 480p o 360p reduce drásticamente el consumo de CPU y batería.",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 12.dp),
                            lineHeight = 16.sp
                        )
                        options.forEach { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        viewModel.setDefaultQuality(option)
                                        showQualityDialog = false
                                    }
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = (defaultQuality == option),
                                    onClick = {
                                        viewModel.setDefaultQuality(option)
                                        showQualityDialog = false
                                    },
                                    colors = RadioButtonDefaults.colors(selectedColor = Accent)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(option, color = TextPrimary, fontSize = 14.sp)
                            }
                        }
                    }
                },
                confirmButton = {}
            )
        }

        // BUFFER TIME SELECTOR
        if (showBufferDialog) {
            val options = listOf("15s", "30s", "60s", "120s")
            AlertDialog(
                onDismissRequest = { showBufferDialog = false },
                containerColor = Surface,
                titleContentColor = Accent,
                textContentColor = TextPrimary,
                title = { Text("Asignar Búfer de Red", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Un búfer más pequeño (15s) ocupa menos RAM. Uno más grande (120s) ayuda en conexiones inestables.",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 12.dp),
                            lineHeight = 16.sp
                        )
                        options.forEach { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        viewModel.setBufferSeconds(option)
                                        showBufferDialog = false
                                    }
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = (bufferSeconds == option),
                                    onClick = {
                                        viewModel.setBufferSeconds(option)
                                        showBufferDialog = false
                                    },
                                    colors = RadioButtonDefaults.colors(selectedColor = Accent)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(option, color = TextPrimary, fontSize = 14.sp)
                            }
                        }
                    }
                },
                confirmButton = {}
            )
        }

        // CONFIRM CLEAN DIRECTORIES DIALOG
        if (showClearConfirm) {
            AlertDialog(
                onDismissRequest = { showClearConfirm = false },
                containerColor = Surface,
                titleContentColor = Accent,
                textContentColor = TextPrimary,
                icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = RedLive) },
                title = { Text("Limpiar Grabaciones", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "¿Estás seguro de que deseas eliminar todas tus grabaciones en el almacenamiento? " +
                                "Esta acción liberará espacio de almacenamiento de inmediato.",
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                },
                confirmButton = {
                    TextButton(
                        colors = ButtonDefaults.textButtonColors(contentColor = RedLive),
                        onClick = {
                            viewModel.clearAllRecordings()
                            showClearConfirm = false
                        }
                    ) {
                        Text("Borrar Todo", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary),
                        onClick = { showClearConfirm = false }
                    ) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        color = Accent,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
fun SettingsListItem(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    titleColor: Color = TextPrimary,
    testTag: String = ""
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag)
    ) {
        Text(text = title, color = titleColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = subtitle, color = TextSecondary, fontSize = 12.sp, lineHeight = 16.sp)
    }
}

@Composable
fun SettingsReadOnlyItem(
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(text = title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = subtitle, color = TextSecondary, fontSize = 12.sp, lineHeight = 16.sp)
    }
}

@Composable
fun SettingsSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = subtitle, color = TextSecondary, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Accent,
                checkedTrackColor = Accent.copy(alpha = 0.5f),
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceVariant
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
