package com.example.ui

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SavedEvent
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onStartSimulation: () -> Unit
) {
    val context = LocalContext.current

    // Observe active states
    val activeTheme by viewModel.themeSelection.collectAsState()
    val rawPowerW by viewModel.nominalPower.collectAsState()
    val customTrackName by viewModel.customSoundName.collectAsState()
    val customTrackUri by viewModel.customSoundUri.collectAsState()

    val eqBass by viewModel.eqBass.collectAsState()
    val eqMid by viewModel.eqMid.collectAsState()
    val eqTreble by viewModel.eqTreble.collectAsState()

    val lightsOn by viewModel.lightsEnabled.collectAsState()
    val smokeOn by viewModel.smokeEnabled.collectAsState()
    val nightMode by viewModel.nightMode.collectAsState()

    val savedEvents by viewModel.savedEventsList.collectAsState()

    // Screen local UI state strings
    var saveNameInput by remember { mutableStateOf("") }
    var importJsonInput by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }

    // Intent file selector to import real Audio files from Android storage
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            // Retrieve file name
            var fileName = "Pista Importada"
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1 && cursor.moveToFirst()) {
                        fileName = cursor.getString(nameIndex)
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }
            viewModel.selectCustomAudio(uri.toString(), fileName)
            Toast.makeText(context, "Audio importado: $fileName", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = ProfessionalSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // E3D brand logo block
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(ProfessionalViolet, shape = RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "E3D",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            Column {
                                Text(
                                    text = "EventMaster 3D",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "ORGANIZADOR MODE • LIVE",
                                    color = Color(0xFFA78BFA), // violet-400
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                        // Right side badge: SYMMETRIC AUDIO
                        Box(
                            modifier = Modifier
                                .background(Color(0x3322C55E), shape = RoundedCornerShape(50))
                                .border(1.dp, Color(0x4D22C55E), shape = RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "SYMMETRIC AUDIO",
                                color = Color(0xFF4ADE80),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    // Bottom border (border-white/5)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color(0x0DFFFFFF))
                    )
                }
            }
        },
        containerColor = Color(0xFF1C1B1F)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                contentPadding = PaddingValues(bottom = 90.dp)
            ) {
            // 1. HERO GRADIENT BANNER
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF3B82F6), Color(0xFF8B5CF6), Color(0xFFEC4899))
                            )
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column {
                        Text(
                            text = "CONCIERTOS & FERIAS 3D",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Crea, ecualiza y explota",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Camina en primera persona con audio espacial inmersivo",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // 2. INTERACTIVE EVENT CATEGORIES SELECTOR
            item {
                Column {
                    Text(
                        "1. SELECCIONAR TIPO DE EVENTO",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // ORCHESTRA BUTTON CARD
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(95.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(ProfessionalSurface)
                                .border(
                                    width = if (activeTheme == "ORQUESTRA") 2.dp else 1.dp,
                                    color = if (activeTheme == "ORQUESTRA") Color(0xFF3B82F6) else Color(0x0DFFFFFF),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { viewModel.changeTheme("ORQUESTRA") }
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Orquesta",
                                    tint = if (activeTheme == "ORQUESTRA") Color(0xFF3B82F6) else Color.Gray
                                )
                                Column {
                                    Text("ORQUESTA", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("Escenarios y LEDs", color = Color.Gray, fontSize = 9.sp)
                                }
                            }
                        }

                        // CARRETA BUTTON CARD
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(95.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(ProfessionalSurface)
                                .border(
                                    width = if (activeTheme == "CARRETA") 2.dp else 1.dp,
                                    color = if (activeTheme == "CARRETA") Color(0xFF10B981) else Color(0x0DFFFFFF),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { viewModel.changeTheme("CARRETA") }
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = Icons.Default.Face,
                                    contentDescription = "Carreta",
                                    tint = if (activeTheme == "CARRETA") Color(0xFF10B981) else Color.Gray
                                )
                                Column {
                                    Text("CARRETA", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("Camión de sonido", color = Color.Gray, fontSize = 9.sp)
                                }
                            }
                        }

                        // FIESTA GALLEGA BUTTON CARD
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(95.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(ProfessionalSurface)
                                .border(
                                    width = if (activeTheme == "FIESTA") 2.dp else 1.dp,
                                    color = if (activeTheme == "FIESTA") Color(0xFFF59E0B) else Color(0x0DFFFFFF),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { viewModel.changeTheme("FIESTA") }
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Verbena",
                                    tint = if (activeTheme == "FIESTA") Color(0xFFF59E0B) else Color.Gray
                                )
                                Column {
                                    Text("VERBENA", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("Noria y Casetas", color = Color.Gray, fontSize = 9.sp)
                                }
                            }
                        }
                    }
                }
            }

            // 3. SOUND ENGINE: MUSIC IMPORT & PRESET INTEGRATION
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = ProfessionalSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ProfessionalBorderWhite5),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "2. REPRODUCTOR / IMPORTACIÓN DE AUDIO",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        // Selected Audio track label indicator info
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF1F2937),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF3B82F6)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Disc",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = customTrackName,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (customTrackUri == null) "Audio sintetizado procedimental modular" else "Cargado desde el almacenamiento",
                                        color = Color.Gray,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // File Picker Import trigger button
                            Button(
                                onClick = { audioPickerLauncher.launch("audio/*") },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = "Import", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Importar Archivo", fontSize = 11.sp)
                            }

                            // Restore defaults button
                            if (customTrackUri != null) {
                                Button(
                                    onClick = { viewModel.resetToProceduralSound() },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Reset Synth", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            // 4. POWER SELECTOR (Watts configuration)
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = ProfessionalSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ProfessionalBorderWhite5),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "3. POTENCIA SIMULADA DE SONIDO",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        val powerLevels = listOf(
                            Pair(5000.0, "5K W"),
                            Pair(50000.0, "50K W"),
                            Pair(100000.0, "100K W"),
                            Pair(10000000.0, "10M W")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            powerLevels.forEach { (pw, lbl) ->
                                Button(
                                    onClick = { viewModel.changeNominalPower(pw) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (rawPowerW == pw) ProfessionalViolet else ProfessionalBackground,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = when {
                                rawPowerW <= 5000.0 -> "Apto para recintos pequeños o carpas. Alcance de 50 metros. Vibración sutil."
                                rawPowerW <= 50000.0 -> "Estándar de orquestas profesionales. Alcance de 100 metros. Los subwoofers vibran con fuerza."
                                rawPowerW <= 100000.0 -> "Concierto masivo al aire libre. Alcance de 150 metros. Vibración y luces sincronizadas intensas."
                                else -> "¡Potencia extrema e irreal de 10 millones de Watts! Los subwoofers vibrarán salvajemente y encenderán la pantalla."
                            },
                            color = Color.Gray,
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            // 5. EQUALIZATION DIALS (EQ 3 sliders)
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = ProfessionalSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ProfessionalBorderWhite5),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "4. ECUALIZACIÓN",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // BASS
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Graves (Subwoofers / Bombos)", color = Color.White, fontSize = 11.sp)
                                Text("${String.format("%.1f", eqBass)}x", color = Color.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = eqBass,
                                onValueChange = { viewModel.updateEq(it, eqMid, eqTreble) },
                                valueRange = 0f..2f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.Red,
                                    activeTrackColor = Color.Red
                                )
                            )
                        }

                        // MIDS
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Medios (Voces / Melodía / Luces)", color = Color.White, fontSize = 11.sp)
                                Text("${String.format("%.1f", eqMid)}x", color = Color.Yellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = eqMid,
                                onValueChange = { viewModel.updateEq(eqBass, it, eqTreble) },
                                valueRange = 0f..2f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.Yellow,
                                    activeTrackColor = Color.Yellow
                                )
                            )
                        }

                        // TREBLES
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Agudos (Metales / Platillos / Láseres)", color = Color.White, fontSize = 11.sp)
                                Text("${String.format("%.1f", eqTreble)}x", color = Color.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = eqTreble,
                                onValueChange = { viewModel.updateEq(eqBass, eqMid, it) },
                                valueRange = 0f..2f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.Cyan,
                                    activeTrackColor = Color.Cyan
                                )
                            )
                        }
                    }
                }
            }

            // 6. DB SAVE SCENARIOS FORM
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = ProfessionalSurface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ProfessionalBorderWhite5),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "5. GUARDAR CONFIGURACIÓN ACTUAL",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextField(
                                value = saveNameInput,
                                onValueChange = { saveNameInput = it },
                                placeholder = { Text("Ej. Orquesta Panorama Súper", fontSize = 12.sp, color = Color.Gray) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                colors = TextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedContainerColor = ProfessionalBackground,
                                    unfocusedContainerColor = ProfessionalBackground
                                ),
                                shape = RoundedCornerShape(8.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Button(
                                onClick = {
                                    if (saveNameInput.isNotBlank()) {
                                        viewModel.saveCurrentEventSetup(saveNameInput) {
                                            saveNameInput = ""
                                            Toast.makeText(context, "Escenario guardado!", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        Toast.makeText(context, "Asigna un nombre", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ProfessionalViolet),
                                modifier = Modifier.height(52.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = "Grabar")
                            }
                        }
                    }
                }
            }

            // 7. RESTORE SAVED SCENARIOS LIST (Reactive Flow)
            if (savedEvents.isNotEmpty()) {
                item {
                    Text(
                        "ESCENARIOS GUARDADOS LOCALMENTE",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(savedEvents) { ev ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = ProfessionalSurface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ProfessionalBorderWhite5),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.0f).clickable {
                                viewModel.loadEventSetup(ev)
                                Toast.makeText(context, "Cargado: ${ev.name}", Toast.LENGTH_SHORT).show()
                            }) {
                                Text(ev.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(ev.eventType, color = Color(0xFFA78BFA), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${String.format("%.0f", ev.nominalPowerWatts / 1000)} kW", color = Color.LightGray, fontSize = 10.sp)
                                    Text(ev.selectedSongName, color = Color.Gray, fontSize = 10.sp, maxLines = 1)
                                }
                            }

                            Row {
                                // Delete
                                IconButton(onClick = { viewModel.deleteSavedEvent(ev) }) {
                                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Eliminar", tint = Color.Red.copy(alpha = 0.8f))
                                }
                            }
                        }
                    }
                }
            }

            // 8. EXPORT AND IMPORT PROJECTS BUTTON PANEL
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Export JSON code
                    Button(
                        onClick = {
                            val jsonString = viewModel.serializeEventSetupToJSON()
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("EventMaster Setup JSON", jsonString))
                            Toast.makeText(context, "JSON copiado al portapapeles", Toast.LENGTH_LONG).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF475569)),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = "Export")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exportar JSON", fontSize = 11.sp)
                    }

                    // Import JSON text trigger
                    Button(
                        onClick = { showImportDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF475569)),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Star, contentDescription = "Import JSON")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Importar JSON", fontSize = 11.sp)
                    }
                }
            }

            // Spacer item to let layout breathe
            item {
                Spacer(modifier = Modifier.height(55.dp))
            }
        }

        // 9. GRAND BOTTOM CALL-TO-ACTION PLAY FLOATING BAR
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            color = ProfessionalSurface,
            tonalElevation = 16.dp
        ) {
            Column {
                // Top border for separation
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color(0x0DFFFFFF))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = {
                            // Launch spatial synthesizer automatic engine play on teleport
                            viewModel.audioEngine.stop()
                            viewModel.audioEngine.play(customTrackUri)
                            onStartSimulation()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ProfessionalViolet
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Launch", modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "INICIAR SIMULACIÓN 3D",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }

        // F. IMPORT POPUP DIALOG
        if (showImportDialog) {
            AlertDialog(
                onDismissRequest = { showImportDialog = false },
                title = { Text("Pegar JSON de Configuración", color = Color.White) },
                text = {
                    Column {
                        Text("Pega el texto JSON de un escenario exportado para cargarlo instantáneamente.", fontSize = 12.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(10.dp))
                        TextField(
                            value = importJsonInput,
                            onValueChange = { importJsonInput = it },
                            placeholder = { Text("Coloca el texto aquí...", color = Color.Gray) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            colors = TextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedContainerColor = ProfessionalBackground,
                                unfocusedContainerColor = ProfessionalBackground
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (importJsonInput.isNotBlank()) {
                                val ok = viewModel.deserializeAndLoadEventSetup(importJsonInput)
                                showImportDialog = false
                                importJsonInput = ""
                                if (ok) {
                                    Toast.makeText(context, "Cargado correctamente!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Error al importar el formato JSON", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ProfessionalViolet)
                    ) {
                        Text("Cargar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showImportDialog = false }) {
                        Text("Cancelar", color = Color.LightGray)
                    }
                },
                containerColor = ProfessionalSurface
            )
        }
        }
    }
}
