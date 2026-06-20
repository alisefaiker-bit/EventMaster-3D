package com.example.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import java.util.Random
import kotlin.math.*

// 3D vector point
data class Vector3D(val x: Float, val y: Float, val z: Float)

// Simulated gravity firework particle
data class FireworkParticle(
    var pos: Vector3D,
    var vel: Vector3D,
    val color: Color,
    var alpha: Float = 1.0f,
    val lifeTime: Float = 1.0f,
    var elapsed: Float = 0f
)

// Crowd assistant representation
class Assistant(
    val initialPos: Vector3D,
    val danceStyle: Int, // 0 = standard jump, 1 = hand sway, 2 = photo shoot
    val shirtColor: Color
) {
    var curPos = initialPos
    var phoneActive = false
    var jumpOffset = 0f
    var swayOffset = 0f

    fun update(timeSec: Float, bpm: Float, bass: Float) {
        val beatFreq = (bpm / 60.0) * 2.0 * PI
        val phase = timeSec * beatFreq

        when (danceStyle) {
            0 -> {
                // Energetic jump to the bass frequency
                jumpOffset = (sin(phase).coerceAtLeast(0.0).toFloat()) * (0.4f + bass * 0.8f)
                swayOffset = cos(phase).toFloat() * 0.15f
            }
            1 -> {
                // Smooth sway
                jumpOffset = (sin(phase * 0.5).coerceAtLeast(0.0).toFloat()) * 0.3f
                swayOffset = sin(phase * 0.5).toFloat() * 0.4f
            }
            2 -> {
                // Photography mode - less dancing, holds light/phone high
                jumpOffset = 0f
                swayOffset = sin(phase * 0.2).toFloat() * 0.1f
                phoneActive = (timeSec % 4.0 < 2.5) && (bass > 0.4f)
            }
        }
        curPos = Vector3D(initialPos.x + swayOffset, initialPos.y + jumpOffset, initialPos.z)
    }
}

// 3D Camera mapping projection
class Camera3D {
    var cx = 0f
    var cy = 1.65f // eye level in meters
    var cz = 10f
    var yaw = 0f   // horizontal angle in degrees
    var pitch = 0f // vertical angle in degrees

    var fov = 400f // Focal length zoom factor

    // Projects 3D world coordinate to 2D screen coordinate
    // Returns null if the point is behind the camera clip plane
    fun project(pt: Vector3D, width: Float, height: Float): Offset? {
        val centerX = width / 2f
        val centerY = height / 2f

        // Translate
        val dx = pt.x - cx
        val dy = pt.y - cy
        val dz = pt.z - cz

        // Rotate horizontal Yaw
        val yawRad = (yaw * PI / 180.0)
        val cosY = cos(yawRad).toFloat()
        val sinY = sin(yawRad).toFloat()

        val rx = dx * cosY - dz * sinY
        val rz = dx * sinY + dz * cosY

        // Rotate vertical Pitch
        val pitchRad = (pitch * PI / 180.0)
        val cosP = cos(pitchRad).toFloat()
        val sinP = sin(pitchRad).toFloat()

        val ry = dy * cosP - rz * sinP
        val rz2 = dy * sinP + rz * cosP

        // Near-plane clipping threshold
        if (rz2 < 0.1f) return null

        val sx = centerX + rx * (fov / rz2)
        val sy = centerY - ry * (fov / rz2) // typical screen Y is inverted

        return Offset(sx, sy)
    }
}

// Visual asset details representing the 3D scene elements
class Event3DScene {
    val random = Random(42)
    val assistants = mutableListOf<Assistant>()
    val fireworks = mutableListOf<FireworkParticle>()

    init {
        // Generate thousands of assistants dynamically (250 for top-tier render balance)
        for (i in 0 until 240) {
            // Scattered in front of the stage (stage is at z = -45, x = 0)
            // Range: z in [-40 to -10], x in [-25 to 25]
            val x = (random.nextFloat() * 50f) - 25f
            val z = -40f + (random.nextFloat() * 30f)
            val dance = random.nextInt(3)
            val clr = Color(
                red = 0.4f + random.nextFloat() * 0.6f,
                green = 0.2f + random.nextFloat() * 0.6f,
                blue = 0.5f + random.nextFloat() * 0.5f
            )
            assistants.add(Assistant(Vector3D(x, 0f, z), dance, clr))
        }
    }

    // Update simulation positions
    fun update(timeSec: Float, bpm: Float, bass: Float) {
        // Update crowd
        for (a in assistants) {
            a.update(timeSec, bpm, bass)
        }

        // Update fireworks under physics gravity
        val iterator = fireworks.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.elapsed += 0.03f
            if (p.elapsed >= p.lifeTime) {
                iterator.remove()
            } else {
                // Gravity acceleration downward
                p.vel = Vector3D(p.vel.x, p.vel.y - 0.2f, p.vel.z)
                p.pos = Vector3D(
                    p.pos.x + p.vel.x * 0.1f,
                    p.pos.y + p.vel.y * 0.1f,
                    p.pos.z + p.vel.z * 0.1f
                )
                p.alpha = 1.0f - (p.elapsed / p.lifeTime)
            }
        }
    }

    // Trigger fireworks explosion at coordinates
    fun launchFirework(targetX: Float, targetY: Float, targetZ: Float) {
        val colors = listOf(Color.Cyan, Color.Yellow, Color.Red, Color.Green, Color.Magenta, Color(0xFFFFA500))
        val selectedColor = colors[random.nextInt(colors.size)]
        for (i in 0 until 40) {
            val angle = random.nextFloat() * 2f * PI
            val speed = 2f + random.nextFloat() * 4f
            val pitch = (random.nextFloat() - 0.5f) * PI

            val vx = (speed * cos(pitch) * cos(angle)).toFloat()
            val vy = (speed * sin(pitch)).toFloat()
            val vz = (speed * cos(pitch) * sin(angle)).toFloat()

            fireworks.add(
                FireworkParticle(
                    pos = Vector3D(targetX, targetY, targetZ),
                    vel = Vector3D(vx, vy, vz),
                    color = selectedColor,
                    lifeTime = 1.5f + random.nextFloat() * 1.5f
                )
            )
        }
    }

    // Standard draw helper for 3D boxes/wireframes
    private fun DrawScope.drawCubeWire(
        camera: Camera3D,
        center: Vector3D,
        sizeX: Float, sizeY: Float, sizeZ: Float,
        color: Color, strokeWidth: Float = 2f,
        fillBrush: Brush? = null
    ) {
        val hx = sizeX / 2f
        val hy = sizeY / 2f
        val hz = sizeZ / 2f

        // 8 points
        val corners = listOf(
            Vector3D(center.x - hx, center.y - hy, center.z - hz),
            Vector3D(center.x + hx, center.y - hy, center.z - hz),
            Vector3D(center.x + hx, center.y + hy, center.z - hz),
            Vector3D(center.x - hx, center.y + hy, center.z - hz),
            Vector3D(center.x - hx, center.y - hy, center.z + hz),
            Vector3D(center.x + hx, center.y - hy, center.z + hz),
            Vector3D(center.x + hx, center.y + hy, center.z + hz),
            Vector3D(center.x - hx, center.y + hy, center.z + hz)
        )

        val screenPts = corners.map { camera.project(it, size.width, size.height) }

        // Draw fill if specified (using front/back projected polygon)
        if (fillBrush != null) {
            val polyPath = Path()
            val validPts = screenPts.filterNotNull()
            if (validPts.size >= 4) {
                // Just trace some walls to give solid feel
                // Front Wall
                if (screenPts[0] != null && screenPts[1] != null && screenPts[2] != null && screenPts[3] != null) {
                    polyPath.reset()
                    polyPath.moveTo(screenPts[0]!!.x, screenPts[0]!!.y)
                    polyPath.lineTo(screenPts[1]!!.x, screenPts[1]!!.y)
                    polyPath.lineTo(screenPts[2]!!.x, screenPts[2]!!.y)
                    polyPath.lineTo(screenPts[3]!!.x, screenPts[3]!!.y)
                    polyPath.close()
                    drawPath(polyPath, fillBrush, alpha = 0.15f)
                }
            }
        }

        // Draw lines
        val edges = listOf(
            Pair(0, 1), Pair(1, 2), Pair(2, 3), Pair(3, 0), // back face
            Pair(4, 5), Pair(5, 6), Pair(6, 7), Pair(7, 4), // front face
            Pair(0, 4), Pair(1, 5), Pair(2, 6), Pair(3, 7)  // connectors
        )

        for (e in edges) {
            val p1 = screenPts[e.first]
            val p2 = screenPts[e.second]
            if (p1 != null && p2 != null) {
                drawLine(color, p1, p2, strokeWidth = strokeWidth)
            }
        }
    }

    // Render entire continuous scene
    fun drawScene(
        scope: DrawScope,
        camera: Camera3D,
        theme: String, // "VERBENA", "CARRETA", "ORQUESTRA"
        bass: Float,
        mids: Float,
        trebles: Float,
        timeSec: Float,
        lightsOn: Boolean,
        smokeOn: Boolean,
        carretaX: Float,
        carretaZ: Float
    ) {
        val width = scope.size.width
        val height = scope.size.height

        with(scope) {
            // 1. Draw Ground Plaza with glowing grids
            val gridColor = if (lightsOn) Color(0xFF1E2640) else Color(0xFF111424)
            for (z in -100..40 step 10) {
                // Horizontal lines across Z
                val pLeft = camera.project(Vector3D(-60f, 0f, z.toFloat()), width, height)
                val pRight = camera.project(Vector3D(60f, 0f, z.toFloat()), width, height)
                if (pLeft != null && pRight != null) {
                    drawLine(gridColor, pLeft, pRight, strokeWidth = 1f)
                }
            }
            for (x in -60..60 step 10) {
                // Vertical lines across X
                val pNear = camera.project(Vector3D(x.toFloat(), 0f, 40f), width, height)
                val pFar = camera.project(Vector3D(x.toFloat(), 0f, -100f), width, height)
                if (pNear != null && pFar != null) {
                    drawLine(gridColor, pNear, pFar, strokeWidth = 1f)
                }
            }

            // 2. Draw Promenade Harbor (Zona Portuaria) - Water to the Far Back/Right
            val seaZ = 25f
            val harborPierColor = Color(0xFF3E2D23)
            val pPierL1 = camera.project(Vector3D(-60f, 0f, seaZ), width, height)
            val pPierR1 = camera.project(Vector3D(60f, 0f, seaZ), width, height)
            if (pPierL1 != null && pPierR1 != null) {
                drawLine(harborPierColor, pPierL1, pPierR1, strokeWidth = 6f)
            }
            // Water plane effect
            for (wz in 26..50 step 4) {
                val waveY = sin(timeSec * 2f + wz).toFloat() * 0.12f
                val pWaveL = camera.project(Vector3D(-60f, -0.2f + waveY, wz.toFloat()), width, height)
                val pWaveR = camera.project(Vector3D(60f, -0.2f + waveY, wz.toFloat()), width, height)
                if (pWaveL != null && pWaveR != null) {
                    drawLine(Color(0xFF0F3E6C), pWaveL, pWaveR, strokeWidth = 2f)
                }
            }

            // Draw Harbor food stalls (Casetas portuarias in FIESTA mode)
            if (theme == "FIESTA") {
                val stallColor = Color(0xFFFFA500)
                for (i in 0..2) {
                    val sx = -35f + i * 15f
                    val sz = 20f
                    // Draw a little market tent structure
                    drawCubeWire(camera, Vector3D(sx, 1.2f, sz), 4f, 2.4f, 3f, stallColor, strokeWidth = 2.5f)
                    // Canvas flags on top
                    val pTent = camera.project(Vector3D(sx, 2.4f, sz), width, height)
                    val pLeft = camera.project(Vector3D(sx - 2f, 1.8f, sz), width, height)
                    val pRight = camera.project(Vector3D(sx + 2f, 1.8f, sz), width, height)
                    if (pTent != null && pLeft != null && pRight != null) {
                        drawLine(Color.Red, pTent, pLeft, strokeWidth = 2f)
                        drawLine(Color.Red, pTent, pRight, strokeWidth = 2f)
                    }
                }
            }

            // 3. Draw Main Stage (Escenario Orquesta / Verbena) at (0, 0, -45)
            val isStageActive = (theme == "ORQUESTRA" || theme == "FIESTA")
            if (isStageActive) {
                val stageCenter = Vector3D(0f, 0.4f, -45f)
                // Platform bed
                drawCubeWire(camera, stageCenter, 28f, 0.8f, 14f, Color.White, strokeWidth = 3f, fillBrush = SolidColor(Color.DarkGray))

                // Frame pillars/overhead
                val roofTopY = 7.5f
                val pPillarLFar = camera.project(Vector3D(-14f, 0f, -50f), width, height)
                val pPillarLNear = camera.project(Vector3D(-14f, 0f, -38f), width, height)
                val pPillarRFar = camera.project(Vector3D(14f, 0f, -50f), width, height)
                val pPillarRNear = camera.project(Vector3D(14f, 0f, -38f), width, height)

                val pRoofLFar = camera.project(Vector3D(-14f, roofTopY, -50f), width, height)
                val pRoofLNear = camera.project(Vector3D(-14f, roofTopY, -38f), width, height)
                val pRoofRFar = camera.project(Vector3D(14f, roofTopY, -50f), width, height)
                val pRoofRNear = camera.project(Vector3D(14f, roofTopY, -38f), width, height)

                // Vertical posts
                val roofColor = Color(0xFFAABBCC)
                if (pPillarLFar != null && pRoofLFar != null) drawLine(roofColor, pPillarLFar, pRoofLFar, strokeWidth = 4f)
                if (pPillarLNear != null && pRoofLNear != null) drawLine(roofColor, pPillarLNear, pRoofLNear, strokeWidth = 4f)
                if (pPillarRFar != null && pRoofRFar != null) drawLine(roofColor, pPillarRFar, pRoofRFar, strokeWidth = 4f)
                if (pPillarRNear != null && pRoofRNear != null) drawLine(roofColor, pPillarRNear, pRoofRNear, strokeWidth = 4f)

                // Horizontal beams
                if (pRoofLFar != null && pRoofRFar != null) drawLine(roofColor, pRoofLFar, pRoofRFar, strokeWidth = 4f)
                if (pRoofLNear != null && pRoofRNear != null) drawLine(roofColor, pRoofLNear, pRoofRNear, strokeWidth = 4f)
                if (pRoofLFar != null && pRoofLNear != null) drawLine(roofColor, pRoofLFar, pRoofLNear, strokeWidth = 4f)
                if (pRoofRFar != null && pRoofRNear != null) drawLine(roofColor, pRoofRFar, pRoofRNear, strokeWidth = 4f)

                // 4. Large LED Wall Screen
                // Vibrates and displays spectrum bars based on sound frequency bands
                val screenW = 16f
                val screenH = 4.8f
                val screenY = 3.6f
                val screenZ = -49.5f
                val screenBorderColor = Color(0xFF1E3A8A)
                drawCubeWire(camera, Vector3D(0f, screenY, screenZ), screenW, screenH, 0.4f, screenBorderColor, strokeWidth = 2f)

                // Draw inside spectral visualizer blocks on screen
                val colCount = 12
                val colSpacing = screenW / colCount
                val startX = -screenW / 2f + colSpacing / 2f
                for (col in 0 until colCount) {
                    val colX = startX + col * colSpacing
                    // compute simulated height based on bands
                    val noiseOffset = sin(timeSec * 10f + col).toFloat() * 0.15f
                    val amp = when (col % 3) {
                        0 -> (bass * 0.8f + noiseOffset).coerceAtLeast(0.1f)
                        1 -> (mids * 0.7f + noiseOffset).coerceAtLeast(0.1f)
                        else -> (trebles * 0.6f + noiseOffset).coerceAtLeast(0.1f)
                    }
                    val barHeight = (screenH * 0.85f) * amp.coerceIn(0.1f, 1f)

                    // Draw vertical visualizer line glow
                    val pBarBottom = camera.project(Vector3D(colX, screenY - screenH / 2f + 0.2f, screenZ + 0.1f), width, height)
                    val pBarTop = camera.project(Vector3D(colX, screenY - screenH / 2f + 0.2f + barHeight, screenZ + 0.1f), width, height)

                    if (pBarBottom != null && pBarTop != null) {
                        val barColor = when {
                            amp > 0.8f -> Color.Red
                            amp > 0.5f -> Color.Yellow
                            else -> Color.Cyan
                        }
                        drawLine(barColor, pBarBottom, pBarTop, strokeWidth = 10f)
                    }
                }

                // 5. Sound systems (Line Arrays column pairs)
                // Left array stack
                val arrayX1 = -13.5f
                val arrayZ = -44f
                for (stack in 0 until 4) {
                    val arrayY = roofTopY - 1f - (stack * 1f)
                    val swayVal = sin(timeSec * 3f + stack).toFloat() * (0.01f + bass * 0.03f) // wind and bass vibration
                    drawCubeWire(
                        camera,
                        Vector3D(arrayX1 + swayVal, arrayY, arrayZ),
                        1.2f, 0.6f, 0.9f,
                        Color.Black,
                        strokeWidth = 2f,
                        fillBrush = SolidColor(Color.DarkGray)
                    )
                }

                // Right array stack
                val arrayX2 = 13.5f
                for (stack in 0 until 4) {
                    val arrayY = roofTopY - 1f - (stack * 1f)
                    val swayVal = cos(timeSec * 3f + stack).toFloat() * (0.01f + bass * 0.03f)
                    drawCubeWire(
                        camera,
                        Vector3D(arrayX2 + swayVal, arrayY, arrayZ),
                        1.2f, 0.6f, 0.9f,
                        Color.Black,
                        strokeWidth = 2f,
                        fillBrush = SolidColor(Color.DarkGray)
                    )
                }

                // 6. Subwoofers on floor (vibrating size scaled with Bass amplitude!)
                val subSway = 1.0f + bass * 0.28f // 28% physically vibrating expansion!
                val subW = 2.4f * subSway
                val subH = 1.4f * subSway
                val subD = 1.8f * subSway

                // Subs on the ground margins
                drawCubeWire(camera, Vector3D(-11f, 0.7f, -38f), subW, subH, subD, Color.DarkGray, strokeWidth = 3f)
                drawCubeWire(camera, Vector3D(11f, 0.7f, -38f), subW, subH, subD, Color.DarkGray, strokeWidth = 3f)

                // Subwoofer center speakers round cone vectors
                val pConeL = camera.project(Vector3D(-11f, 0.7f, -37.1f), width, height)
                val pConeR = camera.project(Vector3D(11f, 0.7f, -37.1f), width, height)
                if (pConeL != null) {
                    drawCircle(Color.Red, radius = 10f * subSway, center = pConeL, alpha = 0.8f)
                    drawCircle(Color.White, radius = 4f * subSway, center = pConeL, alpha = 0.9f)
                }
                if (pConeR != null) {
                    drawCircle(Color.Red, radius = 10f * subSway, center = pConeR, alpha = 0.8f)
                    drawCircle(Color.White, radius = 4f * subSway, center = pConeR, alpha = 0.9f)
                }

                // 7. Spotlights & Cones of light
                if (lightsOn) {
                    val spotlightColors = listOf(Color.Cyan, Color.Magenta, Color.Yellow)
                    for (spot in 0 until 4) {
                        val spotX = -10f + spot * 6.6f
                        val spotY = roofTopY - 0.2f
                        val spotZ = -44f

                        val sweepAngle = sin(timeSec * 1.5f + spot).toFloat() * 25f // rotation swing
                        val rads = (sweepAngle * PI / 180f)
                        // project light beam extending forward down onto crowd
                        val beamEndX = spotX + sin(rads).toFloat() * 32f
                        val beamEndY = 0f
                        val beamEndZ = spotZ + cos(rads).toFloat() * 32f

                        val pSpotSource = camera.project(Vector3D(spotX, spotY, spotZ), width, height)
                        val pSpotBeamEnd = camera.project(Vector3D(beamEndX, beamEndY, beamEndZ), width, height)

                        if (pSpotSource != null && pSpotBeamEnd != null) {
                            val activeColor = spotlightColors[spot % spotlightColors.size]
                            // Draw dynamic spotlight cone path
                            drawLine(
                                activeColor,
                                pSpotSource,
                                pSpotBeamEnd,
                                strokeWidth = 4f + (15f * mids), // reacts directly to song mid intensity!
                                alpha = 0.15f + (0.35f * mids)
                            )
                        }
                    }

                    // 8. Laser Beams (Teal/Green lines slicing the sky)
                    if (trebles > 0.5f) {
                        val pLaser1Src = camera.project(Vector3D(-13f, roofTopY - 0.5f, -44f), width, height)
                        val pLaser2Src = camera.project(Vector3D(13f, roofTopY - 0.5f, -44f), width, height)

                        val laserAngle1 = sin(timeSec * 5f).toFloat() * 45f
                        val l1Rad = (laserAngle1 * PI / 180f)
                        val pLaser1Dst = camera.project(
                            Vector3D(
                                -13f + sin(l1Rad).toFloat() * 80f,
                                roofTopY + cos(l1Rad).toFloat() * 40f,
                                20f
                            ), width, height
                        )

                        val laserAngle2 = cos(timeSec * 5f).toFloat() * 45f
                        val l2Rad = (laserAngle2 * PI / 180f)
                        val pLaser2Dst = camera.project(
                            Vector3D(
                                13f + sin(l2Rad).toFloat() * 80f,
                                roofTopY + cos(l2Rad).toFloat() * 40f,
                                20f
                            ), width, height
                        )

                        if (pLaser1Src != null && pLaser1Dst != null) {
                            drawLine(Color.Green, pLaser1Src, pLaser1Dst, strokeWidth = 3f, alpha = 0.8f)
                        }
                        if (pLaser2Src != null && pLaser2Dst != null) {
                            drawLine(Color(0xFF00FFFF), pLaser2Src, pLaser2Dst, strokeWidth = 3f, alpha = 0.8f)
                        }
                    }
                }

                // 9. Stage Smoke Effects (Haze circles floating up)
                if (smokeOn && bass > 0.6f && (timeSec.toInt() % 3 == 0)) {
                    for (smokeIdx in 0..4) {
                        val smokeX = -12f + (smokeIdx * 6f) + sin(timeSec + smokeIdx).toFloat() * 2f
                        val smokeY = 0.5f + (timeSec % 3.0f) * 1.5f
                        val smokeZ = -40f
                        val pSmoke = camera.project(Vector3D(smokeX, smokeY, smokeZ), width, height)
                        if (pSmoke != null) {
                            drawCircle(Color.LightGray, radius = 35f * (timeSec % 3.0f), center = pSmoke, alpha = 0.15f * (1.0f - (smokeY / 5f)))
                        }
                    }
                }
            }

            // 4. Draw Brazilian Carreta (Carreta Brasileña)
            val isCarretaActive = (theme == "CARRETA" || theme == "FIESTA")
            if (isCarretaActive) {
                // Moving Sound Truck at coordinates (carretaX, carretaZ)
                // Draw a massive glowing semi-truck trailer with speakers
                val truckCenter = Vector3D(carretaX, 1.8f, carretaZ)
                // Frame shell
                drawCubeWire(
                    camera,
                    truckCenter,
                    4.5f, 3.2f, 9f,
                    Color(0xFF00FFCC),
                    strokeWidth = 3f,
                    fillBrush = SolidColor(Color.Black)
                )

                // Head cabin at front
                val pCabinFront = camera.project(Vector3D(carretaX, 1f, carretaZ - 5f), width, height)
                val pCabinBack = camera.project(Vector3D(carretaX, 2f, carretaZ - 4.5f), width, height)

                // Neon trim stripes
                val neonTrimColor = Color(0xFFFF00FF) // pink neon
                drawCubeWire(
                    camera,
                    Vector3D(carretaX, 3.4f, carretaZ),
                    4.6f, 0.2f, 9.2f,
                    neonTrimColor,
                    strokeWidth = 2f
                )

                // Draw a Grid of 24 vibrating circular subwoofer circles on the BACK panel (z = carretaZ + 4.5)
                val speakerSphereDecay = 1.0f + bass * 0.25f
                val spCols = 4
                val spRows = 6
                val spWidth = 4.2f
                val spHeight = 2.8f
                val dx = spWidth / (spCols - 1)
                val dy = spHeight / (spRows - 1)

                for (row in 0 until spRows) {
                    for (col in 0 until spCols) {
                        val spX = carretaX - (spWidth / 2f) + (col * dx)
                        val spY = 1.8f - (spHeight / 2f) + (row * dy)
                        val spZ = carretaZ + 4.51f // back wall

                        val pSp = camera.project(Vector3D(spX, spY, spZ), width, height)
                        if (pSp != null) {
                            // vibrating speaker rim
                            drawCircle(Color.Red, radius = 4f * speakerSphereDecay, center = pSp, alpha = 0.9f)
                            drawCircle(Color.White, radius = 1.5f * speakerSphereDecay, center = pSp, alpha = 0.95f)
                        }
                    }
                }

                // Cabin light cones (Headlights projecting forward Z-)
                if (lightsOn) {
                    val pLightL = camera.project(Vector3D(carretaX - 1.5f, 0.6f, carretaZ - 5.1f), width, height)
                    val pLightR = camera.project(Vector3D(carretaX + 1.5f, 0.6f, carretaZ - 5.1f), width, height)

                    val pBeamL = camera.project(Vector3D(carretaX - 3.5f, 0f, carretaZ - 20f), width, height)
                    val pBeamR = camera.project(Vector3D(carretaX + 3.5f, 0f, carretaZ - 20f), width, height)

                    val headlightColor = Color(0xFFFFFF99)
                    if (pLightL != null && pBeamL != null) drawLine(headlightColor, pLightL, pBeamL, strokeWidth = 12f, alpha = 0.18f)
                    if (pLightR != null && pBeamR != null) drawLine(headlightColor, pLightR, pBeamR, strokeWidth = 12f, alpha = 0.18f)
                }
            }

            // 5. Draw Gala Summer Fair attractions (Zona de Feria in FIESTA mode) at Z > 0, X < 0
            if (theme == "FIESTA") {
                // A. SPINNING NORIA (Ferris Wheel) at (-40, 0, 10)
                val noriaCenter = Vector3D(-38f, 15f, 8f)
                val noriaSpinAngle = timeSec * 20f // degrees
                val wheelRadius = 11f

                // Draw central pillar mast base
                val pCenterPin = camera.project(noriaCenter, width, height)
                val pMastL = camera.project(Vector3D(-43f, 0f, 8f), width, height)
                val pMastR = camera.project(Vector3D(-33f, 0f, 8f), width, height)

                val structureColor = Color(0xFF90CAF9)
                if (pCenterPin != null && pMastL != null) drawLine(structureColor, pCenterPin, pMastL, strokeWidth = 4f)
                if (pCenterPin != null && pMastR != null) drawLine(structureColor, pCenterPin, pMastR, strokeWidth = 4f)

                // Draw Ferris wheel circular rings with radial spokes
                val spokeCount = 8
                for (sp in 0 until spokeCount) {
                    val angleDeg = noriaSpinAngle + (sp * (360f / spokeCount))
                    val rad = (angleDeg * PI / 180.0)
                    val edgeX = noriaCenter.x + cos(rad).toFloat() * wheelRadius
                    val edgeY = noriaCenter.y + sin(rad).toFloat() * wheelRadius
                    val pEdgeOuter = camera.project(Vector3D(edgeX, edgeY, noriaCenter.z), width, height)

                    if (pCenterPin != null && pEdgeOuter != null) {
                        // Spoke line
                        drawLine(Color.White, pCenterPin, pEdgeOuter, strokeWidth = 1.5f)
                        // Cabin passenger capsule
                        drawCircle(Color.Magenta, radius = 8f, center = pEdgeOuter)
                    }
                }

                // Spin circle rim glow
                for (rimDeg in 0..360 step 15) {
                    val rad1 = (rimDeg * PI / 180.0)
                    val rad2 = ((rimDeg + 15) * PI / 180.0)

                    val p1 = camera.project(Vector3D(noriaCenter.x + cos(rad1).toFloat() * wheelRadius, noriaCenter.y + sin(rad1).toFloat() * wheelRadius, noriaCenter.z), width, height)
                    val p2 = camera.project(Vector3D(noriaCenter.x + cos(rad2).toFloat() * wheelRadius, noriaCenter.y + sin(rad2).toFloat() * wheelRadius, noriaCenter.z), width, height)

                    if (p1 != null && p2 != null) {
                        val neonClr = if (timeSec.toInt() % 2 == 0) Color.Yellow else Color.Cyan
                        drawLine(neonClr, p1, p2, strokeWidth = 2f)
                    }
                }

                // B. AUTOS DE CHOQUE (Bumper cars) tent pavilion at (-45, 0, -20)
                drawCubeWire(camera, Vector3D(-42f, 1.8f, -18f), 10f, 3f, 12f, Color.Yellow, strokeWidth = 3f)
                // Draw a tiny neon text placeholder representation or cars inside
                val car1Pos = Vector3D(-44f + sin(timeSec * 2f).toFloat() * 2f, 0.2f, -18f)
                val car2Pos = Vector3D(-40f, 0.2f, -18f + cos(timeSec * 1.5f).toFloat() * 3f)
                drawCubeWire(camera, car1Pos, 1.5f, 0.6f, 2.2f, Color.Red, strokeWidth = 2f)
                drawCubeWire(camera, car2Pos, 1.5f, 0.6f, 2.2f, Color.Blue, strokeWidth = 2f)

                // C. SALTAMONTES bouncy arms spinner at (32, 0, -15)
                val saltamontesCenter = Vector3D(34f, 1f, -15f)
                drawCubeWire(camera, saltamontesCenter, 3f, 2f, 3f, Color.Green, strokeWidth = 3f)
                val sArms = 6
                for (s in 0 until sArms) {
                    val angleDeg = (timeSec * 35f) + (s * (360f / sArms))
                    val rad = (angleDeg * PI / 180.0)
                    // bouncing vertical wave offset
                    val bounce = sin(timeSec * 4f + s).toFloat() * 1.2f + 1f

                    val armEndX = saltamontesCenter.x + cos(rad).toFloat() * 4.5f
                    val armEndY = saltamontesCenter.y + bounce
                    val armEndZ = saltamontesCenter.z + sin(rad).toFloat() * 4.5f

                    val pBase = camera.project(saltamontesCenter, width, height)
                    val pEnd = camera.project(Vector3D(armEndX.toFloat(), armEndY, armEndZ.toFloat()), width, height)

                    if (pBase != null && pEnd != null) {
                        drawLine(Color.White, pBase, pEnd, strokeWidth = 3f)
                        drawCircle(Color.Yellow, radius = 6f, center = pEnd) // Passenger cabin bubble
                    }
                }
            }

            // 6. Draw Intelligent Crowd Assistants
            for (a in assistants) {
                val pFeet = camera.project(a.curPos, width, height)
                val pHead = camera.project(Vector3D(a.curPos.x, a.curPos.y + 1.2f, a.curPos.z), width, height)

                if (pFeet != null && pHead != null) {
                    val wRad = (pFeet.y - pHead.y) * 0.25f // capsule width
                    // Draw body capsule
                    drawLine(
                        a.shirtColor,
                        Offset(pFeet.x, pFeet.y - wRad),
                        Offset(pHead.x, pHead.y + wRad),
                        strokeWidth = wRad * 1.8f,
                        cap = StrokeCap.Round
                    )
                    // Draw face head circle
                    drawCircle(Color(0xFFE0AC69), radius = wRad * 0.8f, center = pHead)

                    // Blinking camera flash lights
                    if (a.phoneActive && timeSec.toInt() % 2 == 0) {
                        val pPhone = camera.project(Vector3D(a.curPos.x + 0.12f, a.curPos.y + 1.4f, a.curPos.z), width, height)
                        if (pPhone != null) {
                            drawCircle(Color.White, radius = 4f, center = pPhone)
                            drawCircle(Color.Cyan, radius = 8f, center = pPhone, alpha = 0.4f)
                        }
                    }
                }
            }

            // 7. Draw gravity particle Fireworks (Fuegos Artificiales)
            for (p in fireworks) {
                val pCoord = camera.project(p.pos, width, height)
                if (pCoord != null) {
                    drawCircle(
                        color = p.color,
                        radius = 4f,
                        center = pCoord,
                        alpha = p.alpha
                    )
                }
            }
        }
    }
}
