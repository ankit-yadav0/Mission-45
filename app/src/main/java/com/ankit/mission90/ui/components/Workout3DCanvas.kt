package com.ankit.mission90.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankit.mission90.model.CameraPreset
import com.ankit.mission90.model.WorkoutAnimType
import com.ankit.mission90.model.WorkoutExercise
import com.ankit.mission90.ui.theme.AccentAmber
import com.ankit.mission90.ui.theme.AccentBlue
import com.ankit.mission90.ui.theme.AccentGreen
import com.ankit.mission90.ui.theme.BgDark
import com.ankit.mission90.ui.theme.BorderColor
import com.ankit.mission90.ui.theme.CardElevated
import com.ankit.mission90.ui.theme.TextMuted
import com.ankit.mission90.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.delay

private data class Vec3(val x: Float, val y: Float, val z: Float)
private data class Proj(val x: Float, val y: Float, val z: Float, val scale: Float)

private data class HumanoidPose(
    val propType: String,
    val glowGroups: Set<String>,
    val head: Vec3,
    val faceDir: Vec3,
    val neck: Vec3,
    val lSh: Vec3,
    val rSh: Vec3,
    val lHip: Vec3,
    val rHip: Vec3,
    val lEl: Vec3,
    val rEl: Vec3,
    val lHa: Vec3,
    val rHa: Vec3,
    val lKn: Vec3,
    val rKn: Vec3,
    val lFt: Vec3,
    val rFt: Vec3
)

private data class LimbDraw(
    val a: Proj,
    val b: Proj,
    val coreColor: Color,
    val width: Float,
    val depth: Float
)

@Composable
fun Workout3DStudio(
    exercise: WorkoutExercise,
    onWatchYoutube: (String) -> Unit
) {
    var isPlaying by remember { mutableStateOf(true) }
    var animPhase by remember { mutableFloatStateOf(0f) }
    var animSpeed by remember { mutableFloatStateOf(1.0f) }
    var camYaw by remember { mutableFloatStateOf(CameraPreset.ISO.yaw) }
    var camPitch by remember { mutableFloatStateOf(CameraPreset.ISO.pitch) }
    var selectedPreset by remember { mutableStateOf(CameraPreset.ISO) }

    // Smooth 30 FPS loop (cuts CPU/recomposition load in half on budget phones)
    LaunchedEffect(isPlaying, animSpeed) {
        while (isPlaying) {
            delay(33L)
            animPhase = (animPhase + 0.015f * animSpeed) % 1f
        }
    }

    val stageBg = remember {
        Brush.radialGradient(colors = listOf(Color(0xFF1A2B4C), Color(0xFF070D19)))
    }

    val phaseCue = remember(animPhase, exercise.animType) {
        when {
            exercise.animType == WorkoutAnimType.PLANK || exercise.animType == WorkoutAnimType.HANG -> "● ISOMETRIC HOLD"
            animPhase < 0.42f -> "↓ ECCENTRIC (CONTROLLED)"
            animPhase < 0.56f -> "● PEAK CONTRACTION"
            else -> "↑ CONCENTRIC (DRIVE)"
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(275.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(stageBg)
                .border(1.dp, BorderColor, RoundedCornerShape(14.dp))
                // Horizontal drag ONLY rotates left/right; vertical swipes scroll page normally!
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dragX ->
                        change.consume()
                        camYaw += dragX * 0.010f
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cy = cos(camYaw)
                val sy = sin(camYaw)
                val cp = cos(camPitch)
                val sp = sin(camPitch)

                fun project(p: Vec3): Proj {
                    val x1 = p.x * cy - p.z * sy
                    val z1 = p.x * sy + p.z * cy
                    val y2 = p.y * cp - z1 * sp
                    val z2 = p.y * sp + z1 * cp + 4.3f
                    val scale = (min(w, h) * 0.94f) / max(1.2f, z2)
                    return Proj(
                        x = w * 0.5f + x1 * scale,
                        y = h * 0.67f - y2 * scale,
                        z = z2,
                        scale = scale
                    )
                }

                // 1. Perspective Floor Grid + Subtle Mat
                var g = -1.2f
                while (g <= 1.21f) {
                    val a = project(Vec3(g, 0f, -1.2f))
                    val b = project(Vec3(g, 0f, 1.2f))
                    drawLine(Color(0x2438BDF8), Offset(a.x, a.y), Offset(b.x, b.y), 1.4f)
                    val c = project(Vec3(-1.2f, 0f, g))
                    val d = project(Vec3(1.2f, 0f, g))
                    drawLine(Color(0x2438BDF8), Offset(c.x, c.y), Offset(d.x, d.y), 1.4f)
                    g += 0.4f
                }

                val pose = computeHumanoidPose(exercise.animType, animPhase)

                // 2. Ground Drop Shadow (projects body onto y=0 for clear 3D depth)
                val shadowColor = Color(0x55020617)
                fun shadowLine(p1: Vec3, p2: Vec3, sw: Float) {
                    val s1 = project(Vec3(p1.x, 0.005f, p1.z))
                    val s2 = project(Vec3(p2.x, 0.005f, p2.z))
                    drawLine(shadowColor, Offset(s1.x, s1.y), Offset(s2.x, s2.y), sw, StrokeCap.Round)
                }
                shadowLine(pose.lSh, pose.lHip, 18f)
                shadowLine(pose.rSh, pose.rHip, 18f)
                shadowLine(pose.lHip, pose.lFt, 10f)
                shadowLine(pose.rHip, pose.rFt, 10f)

                // 3. Equipment Props (Pull-up Rig / Low Bar / 3D Bench)
                val metalDark = Color(0xFF334155)
                val metalLight = Color(0xFF94A3B8)
                when (pose.propType) {
                    "bar", "lowbar" -> {
                        val barY = if (pose.propType == "bar") 1.86f else 1.16f
                        val barX = if (pose.propType == "bar") 0f else -0.36f
                        val lBot = project(Vec3(barX, 0f, -0.82f))
                        val lTop = project(Vec3(barX, barY, -0.82f))
                        val rTop = project(Vec3(barX, barY, 0.82f))
                        val rBot = project(Vec3(barX, 0f, 0.82f))
                        val lBase1 = project(Vec3(barX - 0.25f, 0f, -0.82f))
                        val lBase2 = project(Vec3(barX + 0.25f, 0f, -0.82f))
                        val rBase1 = project(Vec3(barX - 0.25f, 0f, 0.82f))
                        val rBase2 = project(Vec3(barX + 0.25f, 0f, 0.82f))
                        drawLine(metalDark, Offset(lBase1.x, lBase1.y), Offset(lBase2.x, lBase2.y), 6f, StrokeCap.Round)
                        drawLine(metalDark, Offset(rBase1.x, rBase1.y), Offset(rBase2.x, rBase2.y), 6f, StrokeCap.Round)
                        drawLine(metalDark, Offset(lBot.x, lBot.y), Offset(lTop.x, lTop.y), 9f, StrokeCap.Round)
                        drawLine(metalDark, Offset(rBot.x, rBot.y), Offset(rTop.x, rTop.y), 9f, StrokeCap.Round)
                        drawLine(metalLight, Offset(lTop.x, lTop.y), Offset(rTop.x, rTop.y), 10f, StrokeCap.Round)
                    }
                    "bench" -> {
                        val bx = if (exercise.animType == WorkoutAnimType.DIPS) -0.24f else -0.98f
                        val by = if (exercise.animType == WorkoutAnimType.DIPS) 0.48f else 0.36f
                        val t1 = project(Vec3(bx, by, -0.46f))
                        val t2 = project(Vec3(bx, by, 0.46f))
                        val b1 = project(Vec3(bx, 0f, -0.40f))
                        val b2 = project(Vec3(bx, 0f, 0.40f))
                        drawLine(metalDark, Offset(b1.x, b1.y), Offset(t1.x, t1.y), 8f, StrokeCap.Round)
                        drawLine(metalDark, Offset(b2.x, b2.y), Offset(t2.x, t2.y), 8f, StrokeCap.Round)
                        drawLine(Color(0xFF475569), Offset(t1.x, t1.y), Offset(t2.x, t2.y), 14f, StrokeCap.Round)
                        drawLine(metalLight, Offset(t1.x, t1.y), Offset(t2.x, t2.y), 4f, StrokeCap.Round)
                    }
                }

                // 4. Project All Humanoid Landmarks
                val pHead = project(pose.head)
                val pFace = project(pose.faceDir)
                val pNeck = project(pose.neck)
                val pLSh = project(pose.lSh)
                val pRSh = project(pose.rSh)
                val pLHip = project(pose.lHip)
                val pRHip = project(pose.rHip)
                val pLEl = project(pose.lEl)
                val pREl = project(pose.rEl)
                val pLHa = project(pose.lHa)
                val pRHa = project(pose.rHa)
                val pLKn = project(pose.lKn)
                val pRKn = project(pose.rKn)
                val pLFt = project(pose.lFt)
                val pRFt = project(pose.rFt)

                val glow = pose.glowGroups
                val torsoActive = glow.any { it in setOf("chest", "back", "core") }
                val shoulderActive = "shoulders" in glow || "chest" in glow
                val armActive = "arms" in glow
                val legActive = "legs" in glow

                val neutralLimb = Color(0xFF94A3B8)
                val outlineDark = Color(0xFF0F172A)

                // Helper to draw shaded capsule limb (dark outline + muscular core + highlight)
                fun drawCapsule(a: Proj, b: Proj, color: Color, width: Float) {
                    val start = Offset(a.x, a.y)
                    val end = Offset(b.x, b.y)
                    drawLine(outlineDark, start, end, width + 5f, StrokeCap.Round)
                    drawLine(color, start, end, width, StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = 0.22f), start, end, width * 0.30f, StrokeCap.Round)
                }

                // Depth-sorted limbs + torso
                val torsoDepth = (pLSh.z + pRSh.z + pLHip.z + pRHip.z) * 0.25f

                val limbs = listOf(
                    LimbDraw(pLSh, pLEl, if (armActive || shoulderActive) AccentAmber else neutralLimb, 13f, (pLSh.z + pLEl.z) * 0.5f),
                    LimbDraw(pRSh, pREl, if (armActive || shoulderActive) AccentAmber else neutralLimb, 13f, (pRSh.z + pREl.z) * 0.5f),
                    LimbDraw(pLEl, pLHa, if (armActive) AccentGreen else Color(0xFFCBD5E1), 10f, (pLEl.z + pLHa.z) * 0.5f),
                    LimbDraw(pREl, pRHa, if (armActive) AccentGreen else Color(0xFFCBD5E1), 10f, (pREl.z + pRHa.z) * 0.5f),
                    LimbDraw(pLHip, pLKn, if (legActive) AccentGreen else neutralLimb, 15f, (pLHip.z + pLKn.z) * 0.5f),
                    LimbDraw(pRHip, pRKn, if (legActive) AccentGreen else neutralLimb, 15f, (pRHip.z + pRKn.z) * 0.5f),
                    LimbDraw(pLKn, pLFt, if (legActive) AccentAmber else Color(0xFFCBD5E1), 11f, (pLKn.z + pLFt.z) * 0.5f),
                    LimbDraw(pRKn, pRFt, if (legActive) AccentAmber else Color(0xFFCBD5E1), 11f, (pRKn.z + pRFt.z) * 0.5f)
                ).sortedByDescending { it.depth }

                // Draw back limbs first (behind torso)
                limbs.filter { it.depth >= torsoDepth }.forEach {
                    drawCapsule(it.a, it.b, it.coreColor, it.width)
                }

                // 5. Shaded 3D Torso Polygon (Chest / Abs / Back volume)
                val torsoPath = Path().apply {
                    moveTo(pLSh.x, pLSh.y)
                    lineTo(pRSh.x, pRSh.y)
                    lineTo(pRHip.x, pRHip.y)
                    lineTo(pLHip.x, pLHip.y)
                    close()
                }
                drawPath(
                    path = torsoPath,
                    color = if (torsoActive) AccentGreen.copy(alpha = 0.85f) else Color(0xFF475569)
                )
                drawPath(
                    path = torsoPath,
                    color = if (torsoActive) Color(0xFF6EE7B7) else Color(0xFF94A3B8),
                    style = Stroke(width = 3f)
                )
                // Neck + Shoulder clavicle bar
                drawCapsule(pLSh, pRSh, if (shoulderActive) AccentGreen else Color(0xFF64748B), 13f)
                drawCapsule(pLHip, pRHip, if (legActive || torsoActive) AccentGreen.copy(alpha = 0.8f) else Color(0xFF64748B), 12f)
                drawCapsule(pNeck, pHead, Color(0xFFCBD5E1), 9f)

                // Draw front limbs (in front of torso)
                limbs.filter { it.depth < torsoDepth }.forEach {
                    drawCapsule(it.a, it.b, it.coreColor, it.width)
                }

                // 6. Sculpted Head + Facing Visor Indicator (shows orientation clearly!)
                val headR = max(13f, pHead.scale * 0.145f)
                drawCircle(outlineDark, radius = headR + 2.5f, center = Offset(pHead.x, pHead.y))
                drawCircle(Color(0xFFE2E8F0), radius = headR, center = Offset(pHead.x, pHead.y))
                drawCircle(AccentBlue, radius = headR * 0.34f, center = Offset(pFace.x, pFace.y))

                // 7. Key Biomechanical Joint Markers
                listOf(pLSh, pRSh, pLEl, pREl, pLKn, pRKn).forEach { pt ->
                    drawCircle(outlineDark, radius = 6.5f, center = Offset(pt.x, pt.y))
                    drawCircle(AccentBlue, radius = 4.2f, center = Offset(pt.x, pt.y))
                }
            }

            // Top HUD Overlay
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = exercise.name,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .background(BgDark.copy(alpha = 0.84f), RoundedCornerShape(8.dp))
                            .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = exercise.angleTag,
                        color = AccentAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .background(BgDark.copy(alpha = 0.84f), RoundedCornerShape(8.dp))
                            .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "$phaseCue  •  Swipe ↔ to rotate",
                    color = AccentBlue,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(BgDark.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }

            // Bottom Coaching Caption
            Text(
                text = exercise.formCue,
                color = Color(0xFFD1FAE5),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(8.dp)
                    .background(BgDark.copy(alpha = 0.88f), RoundedCornerShape(9.dp))
                    .border(1.dp, AccentGreen.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Play / Scrubber / Speed Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { isPlaying = !isPlaying },
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color(0xFF052E16)),
                shape = RoundedCornerShape(9.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(if (isPlaying) "Pause" else "Play", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }

            Slider(
                value = animPhase,
                onValueChange = {
                    isPlaying = false
                    animPhase = it
                },
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = AccentGreen,
                    activeTrackColor = AccentGreen
                )
            )

            OutlinedButton(
                onClick = {
                    animSpeed = when (animSpeed) {
                        1.0f -> 0.5f
                        0.5f -> 1.5f
                        else -> 1.0f
                    }
                },
                shape = RoundedCornerShape(9.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("${animSpeed}x", fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Camera Presets + YouTube Video Form Link (Zero wrapping)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CameraPreset.entries.forEach { preset ->
                    val active = selectedPreset == preset
                    OutlinedButton(
                        onClick = {
                            selectedPreset = preset
                            camYaw = preset.yaw
                            camPitch = preset.pitch
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (active) AccentBlue.copy(alpha = 0.18f) else CardElevated,
                            contentColor = if (active) AccentBlue else TextMuted
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(preset.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }

            Button(
                onClick = { onWatchYoutube(exercise.youtubeUrl) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentAmber, contentColor = Color(0xFF451A03)),
                shape = RoundedCornerShape(9.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("▶ YouTube", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
            }
        }
    }
}

private fun computeHumanoidPose(type: WorkoutAnimType, t: Float): HumanoidPose {
    val s = 0.5f - 0.5f * cos(t * 2f * PI.toFloat())
    return when (type) {
        WorkoutAnimType.PUSHUP, WorkoutAnimType.DECLINE -> {
            val elev = if (type == WorkoutAnimType.DECLINE) 0.36f else 0f
            val drop = s * 0.34f
            val chestY = 0.56f - drop
            val hipY = 0.44f + elev * 0.48f - drop * 0.48f
            HumanoidPose(
                propType = if (type == WorkoutAnimType.DECLINE) "bench" else "floor",
                glowGroups = setOf("chest", "arms"),
                head = Vec3(0.76f, chestY + 0.09f, 0f),
                faceDir = Vec3(0.84f, chestY + 0.03f, 0f),
                neck = Vec3(0.56f, chestY + 0.02f, 0f),
                lSh = Vec3(0.52f, chestY, 0.23f),
                rSh = Vec3(0.52f, chestY, -0.23f),
                lHip = Vec3(-0.18f, hipY, 0.15f),
                rHip = Vec3(-0.18f, hipY, -0.15f),
                lEl = Vec3(0.35f, chestY * 0.56f, 0.38f + s * 0.07f),
                rEl = Vec3(0.35f, chestY * 0.56f, -0.38f - s * 0.07f),
                lHa = Vec3(0.54f, 0.02f, 0.30f),
                rHa = Vec3(0.54f, 0.02f, -0.30f),
                lKn = Vec3(-0.58f, 0.23f + elev * 0.72f, 0.14f),
                rKn = Vec3(-0.58f, 0.23f + elev * 0.72f, -0.14f),
                lFt = Vec3(-0.96f, 0.03f + elev, 0.14f),
                rFt = Vec3(-0.96f, 0.03f + elev, -0.14f)
            )
        }
        WorkoutAnimType.PIKE -> {
            val drop = s * 0.34f
            HumanoidPose(
                propType = "floor",
                glowGroups = setOf("shoulders", "arms"),
                head = Vec3(0.58f, 0.52f - drop, 0f),
                faceDir = Vec3(0.62f, 0.44f - drop, 0f),
                neck = Vec3(0.44f, 0.66f - drop, 0f),
                lSh = Vec3(0.42f, 0.65f - drop, 0.22f),
                rSh = Vec3(0.42f, 0.65f - drop, -0.22f),
                lHip = Vec3(-0.08f, 1.12f - drop * 0.18f, 0.15f),
                rHip = Vec3(-0.08f, 1.12f - drop * 0.18f, -0.15f),
                lEl = Vec3(0.28f, 0.36f - drop * 0.35f, 0.36f),
                rEl = Vec3(0.28f, 0.36f - drop * 0.35f, -0.36f),
                lHa = Vec3(0.46f, 0.02f, 0.28f),
                rHa = Vec3(0.46f, 0.02f, -0.28f),
                lKn = Vec3(-0.44f, 0.56f, 0.14f),
                rKn = Vec3(-0.44f, 0.56f, -0.14f),
                lFt = Vec3(-0.78f, 0.02f, 0.14f),
                rFt = Vec3(-0.78f, 0.02f, -0.14f)
            )
        }
        WorkoutAnimType.PULLUP, WorkoutAnimType.HANG -> {
            val lift = if (type == WorkoutAnimType.HANG) s * 0.08f else s * 0.58f
            val base = 0.78f + lift
            HumanoidPose(
                propType = "bar",
                glowGroups = setOf("back", "arms"),
                head = Vec3(0.05f, base + 0.54f, 0f),
                faceDir = Vec3(0.14f, base + 0.54f, 0f),
                neck = Vec3(0f, base + 0.36f, 0f),
                lSh = Vec3(0f, base + 0.34f, 0.24f),
                rSh = Vec3(0f, base + 0.34f, -0.24f),
                lHip = Vec3(0f, base - 0.24f, 0.15f),
                rHip = Vec3(0f, base - 0.24f, -0.15f),
                lEl = Vec3(0.08f, base + 0.64f - lift * 0.48f, 0.42f + lift * 0.16f),
                rEl = Vec3(0.08f, base + 0.64f - lift * 0.48f, -0.42f - lift * 0.16f),
                lHa = Vec3(0f, 1.86f, 0.34f),
                rHa = Vec3(0f, 1.86f, -0.34f),
                lKn = Vec3(0.06f, base - 0.64f, 0.13f),
                rKn = Vec3(0.06f, base - 0.64f, -0.13f),
                lFt = Vec3(-0.10f, max(0.04f, base - 0.98f), 0.13f),
                rFt = Vec3(-0.10f, max(0.04f, base - 0.98f), -0.13f)
            )
        }
        WorkoutAnimType.ROW -> {
            val pull = s * 0.34f
            HumanoidPose(
                propType = "lowbar",
                glowGroups = setOf("back", "arms"),
                head = Vec3(-0.56f, 0.72f + pull, 0f),
                faceDir = Vec3(-0.52f, 0.80f + pull, 0f),
                neck = Vec3(-0.38f, 0.63f + pull, 0f),
                lSh = Vec3(-0.36f, 0.61f + pull, 0.23f),
                rSh = Vec3(-0.36f, 0.61f + pull, -0.23f),
                lHip = Vec3(0.18f, 0.38f + pull * 0.5f, 0.15f),
                rHip = Vec3(0.18f, 0.38f + pull * 0.5f, -0.15f),
                lEl = Vec3(-0.46f - pull * 0.38f, 0.80f + pull * 0.18f, 0.37f),
                rEl = Vec3(-0.46f - pull * 0.38f, 0.80f + pull * 0.18f, -0.37f),
                lHa = Vec3(-0.36f, 1.16f, 0.32f),
                rHa = Vec3(-0.36f, 1.16f, -0.32f),
                lKn = Vec3(0.58f, 0.22f + pull * 0.2f, 0.14f),
                rKn = Vec3(0.58f, 0.22f + pull * 0.2f, -0.14f),
                lFt = Vec3(0.95f, 0.03f, 0.14f),
                rFt = Vec3(0.95f, 0.03f, -0.14f)
            )
        }
        WorkoutAnimType.DIPS -> {
            val drop = s * 0.32f
            HumanoidPose(
                propType = "bench",
                glowGroups = setOf("arms", "chest"),
                head = Vec3(0.18f, 1.16f - drop, 0f),
                faceDir = Vec3(0.28f, 1.16f - drop, 0f),
                neck = Vec3(0.14f, 0.98f - drop, 0f),
                lSh = Vec3(0.12f, 0.95f - drop, 0.22f),
                rSh = Vec3(0.12f, 0.95f - drop, -0.22f),
                lHip = Vec3(0.16f, 0.48f - drop, 0.15f),
                rHip = Vec3(0.16f, 0.48f - drop, -0.15f),
                lEl = Vec3(-0.18f, 0.82f - drop * 0.45f, 0.28f),
                rEl = Vec3(-0.18f, 0.82f - drop * 0.45f, -0.28f),
                lHa = Vec3(-0.24f, 0.49f, 0.26f),
                rHa = Vec3(-0.24f, 0.49f, -0.26f),
                lKn = Vec3(0.58f, 0.34f - drop * 0.2f, 0.14f),
                rKn = Vec3(0.58f, 0.34f - drop * 0.2f, -0.14f),
                lFt = Vec3(0.94f, 0.03f, 0.14f),
                rFt = Vec3(0.94f, 0.03f, -0.14f)
            )
        }
        WorkoutAnimType.KNEE_RAISE -> {
            HumanoidPose(
                propType = "bar",
                glowGroups = setOf("core"),
                head = Vec3(0.03f, 1.34f, 0f),
                faceDir = Vec3(0.13f, 1.34f, 0f),
                neck = Vec3(0f, 1.16f, 0f),
                lSh = Vec3(0f, 1.14f, 0.23f),
                rSh = Vec3(0f, 1.14f, -0.23f),
                lHip = Vec3(0f, 0.58f, 0.15f),
                rHip = Vec3(0f, 0.58f, -0.15f),
                lEl = Vec3(0f, 1.50f, 0.30f),
                rEl = Vec3(0f, 1.50f, -0.30f),
                lHa = Vec3(0f, 1.86f, 0.32f),
                rHa = Vec3(0f, 1.86f, -0.32f),
                lKn = Vec3(0.46f * s, 0.24f + 0.54f * s, 0.14f),
                rKn = Vec3(0.46f * s, 0.24f + 0.54f * s, -0.14f),
                lFt = Vec3(0.16f * s, 0.04f + 0.42f * s, 0.14f),
                rFt = Vec3(0.16f * s, 0.04f + 0.42f * s, -0.14f)
            )
        }
        WorkoutAnimType.PLANK, WorkoutAnimType.SUPERMAN -> {
            val isSup = type == WorkoutAnimType.SUPERMAN
            val arch = if (isSup) s * 0.30f else 0f
            val yBase = if (isSup) 0.12f else 0.40f
            HumanoidPose(
                propType = "floor",
                glowGroups = setOf("core", "back"),
                head = Vec3(0.76f, yBase + 0.08f + arch, 0f),
                faceDir = Vec3(0.84f, yBase + 0.03f + arch, 0f),
                neck = Vec3(0.56f, yBase + arch * 0.7f, 0f),
                lSh = Vec3(0.52f, yBase + arch * 0.6f, 0.22f),
                rSh = Vec3(0.52f, yBase + arch * 0.6f, -0.22f),
                lHip = Vec3(-0.14f, yBase, 0.15f),
                rHip = Vec3(-0.14f, yBase, -0.15f),
                lEl = Vec3(0.52f, if (isSup) yBase + 0.10f + arch else 0.05f, 0.24f),
                rEl = Vec3(0.52f, if (isSup) yBase + 0.10f + arch else 0.05f, -0.24f),
                lHa = Vec3(if (isSup) 0.92f else 0.78f, if (isSup) yBase + 0.18f + arch * 1.3f else 0.05f, 0.20f),
                rHa = Vec3(if (isSup) 0.92f else 0.78f, if (isSup) yBase + 0.18f + arch * 1.3f else 0.05f, -0.20f),
                lKn = Vec3(-0.54f, yBase * 0.6f + arch * 0.4f, 0.14f),
                rKn = Vec3(-0.54f, yBase * 0.6f + arch * 0.4f, -0.14f),
                lFt = Vec3(-0.95f, if (isSup) 0.08f + arch * 1.1f else 0.03f, 0.14f),
                rFt = Vec3(-0.95f, if (isSup) 0.08f + arch * 1.1f else 0.03f, -0.14f)
            )
        }
        WorkoutAnimType.SQUAT, WorkoutAnimType.LUNGE -> {
            val depth = s * 0.46f
            val isLunge = type == WorkoutAnimType.LUNGE
            HumanoidPose(
                propType = "floor",
                glowGroups = setOf("legs"),
                head = Vec3(0.12f * s, 1.66f - depth, 0f),
                faceDir = Vec3(0.22f + 0.12f * s, 1.66f - depth, 0f),
                neck = Vec3(0.08f * s, 1.48f - depth, 0f),
                lSh = Vec3(0.06f * s, 1.46f - depth, 0.23f),
                rSh = Vec3(0.06f * s, 1.46f - depth, -0.23f),
                lHip = Vec3(-0.20f * s, 0.92f - depth, 0.16f),
                rHip = Vec3(-0.20f * s, 0.92f - depth, -0.16f),
                lEl = Vec3(0.36f * s, 1.18f - depth, 0.26f),
                rEl = Vec3(0.36f * s, 1.18f - depth, -0.26f),
                lHa = Vec3(0.64f * s, 1.24f - depth, 0.20f),
                rHa = Vec3(0.64f * s, 1.24f - depth, -0.20f),
                lKn = Vec3(if (isLunge) 0.42f else 0.28f * s, 0.48f - depth * 0.34f, 0.18f),
                rKn = Vec3(if (isLunge) -0.34f else 0.28f * s, if (isLunge) 0.42f - depth * 0.72f else 0.48f - depth * 0.34f, -0.18f),
                lFt = Vec3(if (isLunge) 0.44f else 0.04f, 0.02f, 0.18f),
                rFt = Vec3(if (isLunge) -0.58f else 0.04f, 0.02f, -0.18f)
            )
        }
    }
}
