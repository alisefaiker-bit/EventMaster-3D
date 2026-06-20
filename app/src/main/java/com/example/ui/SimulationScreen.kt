package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.*
import com.example.ui.theme.*

@Composable
fun SimulationScreen(
    viewModel: MainViewModel,
    onExit: () -> Unit
) {
    val theme by viewModel.themeSelection.collectAsState()
    val isPlaying by viewModel.audioEngine.isPlaying.collectAsState()
    val elapsed by viewModel.audioEngine.elapsedSeconds.collectAsState()
    val duration by viewModel.audioEngine.simulatedDurationSeconds.collectAsState()

    val db by viewModel.audioEngine.decibels.collectAsState()
    val maxDb by viewModel.audioEngine.maxDb.collectAsState()
    val avgDb by viewModel.audioEngine.avgDb.collectAsState()

    val bass by viewModel.audioEngine.bassLevel.collectAsState()
    val mids by viewModel.audioEngine.midLevel.collectAsState()
    val trebles by viewModel.audioEngine.trebleLevel.collectAsState()

    val lightsOn by viewModel.lightsEnabled.collectAsState()
    val smokeOn by viewModel.smokeEnabled.collectAsState()
    val nightMode by viewModel.nightMode.collectAsState()

    val carretaX by viewModel.carretaX.collectAsState()
    val carretaZ by viewModel.carretaZ.collectAsState()

    val timeSec by viewModel.simulationTimeSeconds.collectAsState()

    // Touch variables to control Joystick position locally
    var joystickOffset by remember { mutableStateOf(Offset.Zero) }
    val maxJoystickDragRadius = 150f

    // Organizer quick control panel visibility status
    var showOrganizerQuickBar by remember { mutableStateOf(true) }

    // Final show countdown state variables
    var countdownValue by remember { mutableStateOf(-1) }
    var countdownActive by remember { mutableStateOf(false) }

    // Start gravity final show countdown side effect
    LaunchedEffect(countdownValue) {
        if (countdownValue > 0) {
            delay(1000)
            countdownValue--
        } else if (countdownValue == 0) {
            // Trigger mega fireworks finale!
            viewModel.triggerFireworks()
            delay(400)
            viewModel.triggerFireworks()
            delay(500)
            viewModel.triggerFireworks()
            countdownValue = -1
            countdownActive = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (nightMode) Color(0xFF070B18) else Color(0xFF87CEEB))
    ) {
        // A. 3D RENDER CANVAS VIEWPORT
        // User drags horizontally/vertically over the canvas backdrop to adjust yaw (camera angle)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        // Look/Rotate camera yaw & pitch
                        viewModel.camera.yaw += dragAmount.x * 0.18f
                        viewModel.camera.pitch = (viewModel.camera.pitch - dragAmount.y * 0.12f).coerceIn(-45f, 45f)
                    }
                }
        ) {
            viewModel.scene3D.drawScene(
                scope = this,
                camera = viewModel.camera,
                theme = theme,
                bass = bass,
                mids = mids,
                trebles = trebles,
                timeSec = timeSec,
                lightsOn = lightsOn,
                smokeOn = smokeOn,
                carretaX = carretaX,
                carretaZ = carretaZ
            )
        }

        // B. TOP OVERLAY PANELS (HUD)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 44.dp, start = 16.dp, end = 16.dp)
                .align(Alignment.TopCenter)
        ) {
            // Header Row: Theme tag and exit button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ProfessionalSurface.copy(alpha = 0.85f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x1AFFFFFF)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isPlaying) Color.Green else Color.Red)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (theme) {
                                "ORQUESTRA" -> "Modo: Orquesta 3D"
                                "CARRETA" -> "Modo: Carreta Brasileña"
                                else -> "Modo: Fiesta Gallega"
                            },
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = {
                        viewModel.audioEngine.stop()
                        onExit()
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Red.copy(alpha = 0.8f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "Salir al editor",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // SONÓMETRO PROFESIONAL HUD BAR
            Card(
                colors = CardDefaults.cardColors(containerColor = ProfessionalSurface.copy(alpha = 0.85f)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x1AFFFFFF)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    // Decibel Level
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text("SONÓMETRO VIRTUAL", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = String.format("%.1f", db),
                                    color = when {
                                        db > 115f -> Color.Red
                                        db > 95f -> Color(0xFFFF9800)
                                        else -> Color.Green
                                    },
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(" dB SPL", color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
                            }
                        }

                        // Average & Max dB logs
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text("PROMEDIO", color = Color.Gray, fontSize = 8.sp)
                                Text(String.format("%.1f dB", avgDb), color = Color.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("PEAK MÁX", color = Color.Gray, fontSize = 8.sp)
                                Text(String.format("%.1f dB", maxDb), color = Color.Red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Real-time Graphic Multi-Band Wave Spectrum Level
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Bass block
                        Column(modifier = Modifier.weight(1f)) {
                            Text("GRAVES (30-150Hz)", color = Color.LightGray, fontSize = 7.sp, maxLines = 1)
                            LinearProgressIndicator(
                                progress = { (bass / 1.2f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = Color.Red,
                                trackColor = Color.Red.copy(alpha = 0.15f)
                            )
                        }

                        // Mids block
                        Column(modifier = Modifier.weight(1f)) {
                            Text("MEDIOS (150-2kHz)", color = Color.LightGray, fontSize = 7.sp, maxLines = 1)
                            LinearProgressIndicator(
                                progress = { (mids / 1.2f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = Color.Yellow,
                                trackColor = Color.Yellow.copy(alpha = 0.15f)
                            )
                        }

                        // Trebles block
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AGUDOS (2k-15kHz)", color = Color.LightGray, fontSize = 7.sp, maxLines = 1)
                            LinearProgressIndicator(
                                progress = { (trebles / 1.2f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = Color.Cyan,
                                trackColor = Color.Cyan.copy(alpha = 0.15f)
                            )
                        }
                    }
                }
            }
        }

        // C. SCREEN CENTER METRIC COUNTDOWN OVERLAY
        if (countdownValue >= 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (countdownValue > 0) "$countdownValue" else "FINALE!",
                        color = Color.Yellow,
                        fontSize = 110.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text("COMIENZA EL GRAN ESPECTÁCULO DE FUEGOS", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // D. MOBILE ANALOG VIRTUAL JOYSTICK & ACTION OVERLAYS
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (showOrganizerQuickBar) 140.dp else 24.dp, start = 24.dp, end = 24.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // LEFT SIDE: Walking Thumb touch Joystick pad
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .background(Color.White.copy(alpha = 0.15f), shape = CircleShape)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = {
                                    joystickOffset = Offset.Zero
                                    viewModel.setJoystickWalk(0f, 0f)
                                },
                                onDragCancel = {
                                    joystickOffset = Offset.Zero
                                    viewModel.setJoystickWalk(0f, 0f)
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                val rawNew = joystickOffset + dragAmount
                                val len = sqrt(rawNew.x * rawNew.x + rawNew.y * rawNew.y)

                                joystickOffset = if (len > maxJoystickDragRadius) {
                                    val unitX = rawNew.x / len
                                    val unitY = rawNew.y / len
                                    Offset(unitX * maxJoystickDragRadius, unitY * maxJoystickDragRadius)
                                } else {
                                    rawNew
                                }

                                // Send walk percentages
                                viewModel.setJoystickWalk(
                                    dx = joystickOffset.x / maxJoystickDragRadius,
                                    dy = joystickOffset.y / maxJoystickDragRadius
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Inner floating thumb knob
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    joystickOffset.x.roundToInt() / 3,
                                    joystickOffset.y.roundToInt() / 3
                                )
                            }
                            .size(38.dp)
                            .background(Color.White.copy(alpha = 0.7f), shape = CircleShape)
                    )
                }

                // RIGHT SIDE: Action Buttons: JUMP ('Saltar') and fireworks quick triggers
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Fireworks Burst button
                    IconButton(
                        onClick = { viewModel.triggerFireworks() },
                        modifier = Modifier
                            .size(54.dp)
                            .background(Color(0xFF8B5CF6).copy(alpha = 0.85f), shape = CircleShape)
                    ) {
                        Icon(imageVector = Icons.Default.Star, contentDescription = "Fuegos", tint = Color.White)
                    }

                    // Jump Cylinder action button
                    IconButton(
                        onClick = { viewModel.triggerJump() },
                        modifier = Modifier
                            .size(54.dp)
                            .background(Color(0xFF3B82F6).copy(alpha = 0.85f), shape = CircleShape)
                    ) {
                        Icon(imageVector = Icons.Default.KeyboardArrowUp, contentDescription = "Saltar", tint = Color.White)
                    }
                }
            }
        }

        // E. ORGANIZER QUICK CONSOLE PANEL (BOTTOM BAR)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
                // Toggle visibility tab
                Button(
                    onClick = { showOrganizerQuickBar = !showOrganizerQuickBar },
                    colors = ButtonDefaults.buttonColors(containerColor = ProfessionalSurface.copy(alpha = 0.9f)),
                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                    modifier = Modifier
                        .padding(end = 16.dp)
                        .height(32.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = if (showOrganizerQuickBar) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                        contentDescription = "Desplegar",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showOrganizerQuickBar) "Ocultar Controles" else "Mostrar Controles", fontSize = 11.sp, color = Color.White)
                }

                AnimatedVisibility(
                    visible = showOrganizerQuickBar,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    Surface(
                        color = ProfessionalSurface.copy(alpha = 0.95f),
                        tonalElevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Top thin border
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color(0x0DFFFFFF))
                            )
                            // Stage Sound Master Playback Controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { viewModel.togglePlay() },
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(
                                                if (isPlaying) Color.Red.copy(0.8f) else Color.Green.copy(
                                                    0.8f
                                                ), shape = CircleShape
                                            )
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Default.PlayArrow else Icons.Default.PlayArrow, // simpler icons
                                            contentDescription = if (isPlaying) "Stop" else "Play",
                                            tint = Color.White
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = if (isPlaying) "REPRODUCIENDO..." else "AUDIO PAUSADO",
                                            color = if (isPlaying) Color.Green else Color.Gray,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        // Timer progress bar
                                        Text(
                                            text = String.format("%02d:%02d / %02d:%02d", elapsed / 60, elapsed % 60, duration / 60, duration % 60),
                                            color = Color.LightGray,
                                            fontSize = 10.sp
                                        )
                                    }
                                }

                                // Quick FX toggle actions
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    // Lights toggle
                                    Button(
                                        onClick = { viewModel.setLights(!lightsOn) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (lightsOn) Color(0xFF2563EB) else Color.DarkGray
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Build, contentDescription = "Lights", modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Focos", fontSize = 10.sp)
                                    }

                                    // Smoke toggle
                                    Button(
                                        onClick = { viewModel.setSmoke(!smokeOn) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (smokeOn) Color(0xFF0D9488) else Color.DarkGray
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Info, contentDescription = "Smoke", modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Humo", fontSize = 10.sp)
                                    }

                                    // Night / Day toggle
                                    IconButton(
                                        onClick = { viewModel.setNightMode(!nightMode) },
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(
                                                if (nightMode) Color(0xFFFACC15) else Color.DarkGray,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                    ) {
                                        Icon(
                                            imageVector = if (nightMode) Icons.Default.Share else Icons.Default.List,
                                            contentDescription = "Night",
                                            tint = Color.Black,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            // Interactive final countdown launcher & db stats logs
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        if (!countdownActive) {
                                            countdownValue = 5
                                            countdownActive = true
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFDC2626)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(36.dp),
                                    enabled = !countdownActive
                                ) {
                                    Icon(imageVector = Icons.Default.Notifications, contentDescription = "Chupinazo", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("FIN DE FIESTA (TRACA)", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { viewModel.audioEngine.resetDbStats() },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                        modifier = Modifier.height(32.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Text("Reset Db Logs", color = Color.LightGray, fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
