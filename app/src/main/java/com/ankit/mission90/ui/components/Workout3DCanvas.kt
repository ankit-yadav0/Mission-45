package com.ankit.mission90.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
private data class Projected(val x: Float, val y: Float, val z: Float, val scale: Float)

private data class SkeletonPose(
    val propType: String,
    val glowGroups: Set<String>,
    val joints: Map<String, Vec3>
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

    LaunchedEffect(isPlaying, animSpeed) {
        while (isPlaying) {
            delay(16L)
            animPhase = (animPhase + 0.0085f * animSpeed) % 1f
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(265.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF172540), Color(0xFF070D19))
                    )
                )
                .border(1.dp, BorderColor, RoundedCornerShape(14.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        camYaw += dragAmount.x * 0.011f
                        camPitch = (camPitch + dragAmount.y * 0.009f).coerceIn(-0.45f, 1.25f)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                fun project(p: Vec3): Projected {
                    val cy = cos(camYaw)
                    val sy = sin(camYaw)
                    val cp = cos(camPitch)
                    val sp = sin(camPitch)
                    val x1 = p.x * cy - p.z * sy
                    val z1 = p.x * sy + p.z * cy
                    val y2 = p.y * cp - z1 * sp
                    val z2 = p.y * sp + z1 * cp + 4.4f
                    val scale = (min(w, h) * 0.90f) / max(1.2f, z2)
                    return Projected(
                        x = w * 0.5f + x1 * scale,
                        y = h * 0.64f - y2 * scale,
                        z = z2,
                        scale = scale
                    )
                }

                // 3D Floor Grid
                var g = -1.2f
                while (g <= 1.21f) {
                    val a = project(Vec3(g, 0f, -1.2f))
                    val b = project(Vec3(g, 0f, 1.2f))
                    drawLine(
                        color = Color(0x2638BDF8),
                        start = Offset(a.x, a.y),
                        end = Offset(b.x, b.y),
                        strokeWidth = 1.5f
                    )
                    val c = project(Vec3(-1.2f, 0f, g))
                    val d = project(Vec3(1.2f, 0f, g))
                    drawLine(
                        color = Color(0x2638BDF8),
                        start = Offset(c.x, c.y),
                        end = Offset(d.x, d.y),
                        strokeWidth = 1.5f
                    )
                    g += 0.4f
                }

                val pose = computePose(exercise.animType, animPhase)

                // Props (Pull-Up Bar / Low Bar / Bench)
                when (pose.propType) {
                    "bar", "lowbar" -> {
                        val barY = if (pose.propType == "bar") 1.85f else 1.15f
                        val barX = if (pose.propType == "bar") 0f else -0.36f
                        val p1 = project(Vec3(barX, 0f, -0.85f))
                        val p2 = project(Vec3(barX, barY, -0.85f))
                        val p3 = project(Vec3(barX, barY, 0.85f))
                        val p4 = project(Vec3(barX, 0f, 0.85f))
                        val barColor = Color(0xFF64748B)
                        drawLine(barColor, Offset(p1.x, p1.y), Offset(p2.x, p2.y), 7f, StrokeCap.Round)
                        drawLine(barColor, Offset(p2.x, p2.y), Offset(p3.x, p3.y), 8f, StrokeCap.Round)
                        drawLine(barColor, Offset(p3.x, p3.y), Offset(p4.x, p4.y), 7f, StrokeCap.Round)
                    }
                    "bench" -> {
                        val benchColor = Color(0xFF475569)
                        if (exercise.animType == WorkoutAnimType.DIPS) {
                            val b1 = project(Vec3(-0.22f, 0.48f, -0.45f))
                            val b2 = project(Vec3(-0.22f, 0.48f, 0.45f))
                            drawLine(benchColor, Offset(b1.x, b1.y), Offset(b2.x, b2.y), 11f, StrokeCap.Round)
                        } else {
                            val b1 = project(Vec3(-0.98f, 0.36f, -0.45f))
                            val b2 = project(Vec3(-0.98f, 0.36f, 0.45f))
                            drawLine(benchColor, Offset(b1.x, b1.y), Offset(b2.x, b2.y), 11f, StrokeCap.Round)
                        }
                    }
                }

                val projected = pose.joints.mapValues { project(it.value) }
                val glow = pose.glowGroups

                data class BoneSeg(
                    val a: Projected,
                    val b: Projected,
                    val color: Color,
                    val stroke: Float,
                    val depth: Float
                )

                val boneDefs = listOf(
                    Triple("neck" to "hip", if (glow.any { it in setOf("back", "core", "chest") }) AccentGreen else Color(0xFF94A3B8), 18f),
                    Triple("lSh" to "rSh", if (glow.any { it in setOf("chest", "shoulders") }) AccentGreen else Color(0xFFCBD5E1), 14f),
                    Triple("lSh" to "lEl", if (glow.any { it in setOf("arms", "shoulders") }) AccentAmber else Color(0xFF94A3B8), 11f),
                    Triple("rSh" to "rEl", if (glow.any { it in setOf("arms", "shoulders") }) AccentAmber else Color(0xFF94A3B8), 11f),
                    Triple("lEl" to "lHa", if (glow.contains("arms")) AccentGreen else Color(0xFFCBD5E1), 10f),
                    Triple("rEl" to "rHa", if (glow.contains("arms")) AccentGreen else Color(0xFFCBD5E1), 10f),
                    Triple("hip" to "lKn", if (glow.contains("legs")) AccentGreen else Color(0xFF94A3B8), 13f),
                    Triple("hip" to "rKn", if (glow.contains("legs")) AccentGreen else Color(0xFF94A3B8), 13f),
                    Triple("lKn" to "lFt", if (glow.contains("legs")) AccentAmber else Color(0xFFCBD5E1), 10f),
                    Triple("rKn" to "rFt", if (glow.contains("legs")) AccentAmber else Color(0xFFCBD5E1), 10f)
                )

                boneDefs.mapNotNull { (pair, col, width) ->
                    val pa = projected[pair.first]
                    val pb = projected[pair.second]
                    if (pa != null && pb != null) {
                        BoneSeg(pa, pb, col, width, (pa.z + pb.z) * 0.5f)
                    } else null
                }.sortedByDescending { it.depth }.forEach { seg ->
                    drawLine(
                        color = seg.color,
                        start = Offset(seg.a.x, seg.a.y),
                        end = Offset(seg.b.x, seg.b.y),
                        strokeWidth = seg.stroke,
                        cap = StrokeCap.Round
                    )
                }

                // Head
                projected["head"]?.let { hd ->
                    drawCircle(
                        color = Color(0xFFE2E8F0),
                        radius = max(14f, hd.scale * 0.14f),
                        center = Offset(hd.x, hd.y)
                    )
                }

                // Joint highlight dots
                listOf("lSh", "rSh", "lEl", "rEl", "hip", "lKn", "rKn").forEach { key ->
                    projected[key]?.let { pt ->
                        drawCircle(
                            color = AccentBlue,
                            radius = 6f,
                            center = Offset(pt.x, pt.y)
                        )
                    }
                }
            }

            // Top HUD Overlay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = exercise.name,
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(BgDark.copy(alpha = 0.82f), RoundedCornerShape(8.dp))
                        .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
                Text(
                    text = exercise.angleTag,
                    color = AccentAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(BgDark.copy(alpha = 0.82f), RoundedCornerShape(8.dp))
                        .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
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
                    .background(BgDark.copy(alpha = 0.86f), RoundedCornerShape(9.dp))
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
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(if (isPlaying) "Pause" else "Play", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("${animSpeed}x", fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Camera Presets + YouTube Video Form Link
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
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
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(preset.label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Button(
                onClick = { onWatchYoutube(exercise.youtubeUrl) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentAmber, contentColor = Color(0xFF451A03)),
                shape = RoundedCornerShape(9.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("▶ YouTube", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

private fun computePose(type: WorkoutAnimType, t: Float): SkeletonPose {
    val s = 0.5f - 0.5f * cos(t * 2f * PI.toFloat())
    return when (type) {
        WorkoutAnimType.PUSHUP, WorkoutAnimType.DECLINE -> {
            val elev = if (type == WorkoutAnimType.DECLINE) 0.35f else 0f
            val drop = s * 0.36f
            val chestY = 0.55f - drop
            val hipY = 0.48f + elev * 0.45f - drop * 0.45f
            SkeletonPose(
                propType = if (type == WorkoutAnimType.DECLINE) "bench" else "floor",
                glowGroups = setOf("chest", "arms"),
                joints = mapOf(
                    "head" to Vec3(0.72f, chestY + 0.08f, 0f),
                    "neck" to Vec3(0.52f, chestY, 0f),
                    "hip" to Vec3(-0.18f, hipY, 0f),
                    "lSh" to Vec3(0.48f, chestY, 0.24f),
                    "rSh" to Vec3(0.48f, chestY, -0.24f),
                    "lEl" to Vec3(0.34f, chestY * 0.55f, 0.42f + s * 0.08f),
                    "rEl" to Vec3(0.34f, chestY * 0.55f, -0.42f - s * 0.08f),
                    "lHa" to Vec3(0.52f, 0.02f, 0.34f),
                    "rHa" to Vec3(0.52f, 0.02f, -0.34f),
                    "lKn" to Vec3(-0.58f, 0.24f + elev * 0.7f, 0.14f),
                    "rKn" to Vec3(-0.58f, 0.24f + elev * 0.7f, -0.14f),
                    "lFt" to Vec3(-0.95f, 0.03f + elev, 0.14f),
                    "rFt" to Vec3(-0.95f, 0.03f + elev, -0.14f)
                )
            )
        }
        WorkoutAnimType.PIKE -> {
            val drop = s * 0.34f
            SkeletonPose(
                propType = "floor",
                glowGroups = setOf("shoulders", "arms"),
                joints = mapOf(
                    "head" to Vec3(0.56f, 0.54f - drop, 0f),
                    "neck" to Vec3(0.42f, 0.68f - drop, 0f),
                    "hip" to Vec3(-0.08f, 1.12f - drop * 0.2f, 0f),
                    "lSh" to Vec3(0.40f, 0.66f - drop, 0.23f),
                    "rSh" to Vec3(0.40f, 0.66f - drop, -0.23f),
                    "lEl" to Vec3(0.28f, 0.36f - drop * 0.4f, 0.38f),
                    "rEl" to Vec3(0.28f, 0.36f - drop * 0.4f, -0.38f),
                    "lHa" to Vec3(0.46f, 0.02f, 0.30f),
                    "rHa" to Vec3(0.46f, 0.02f, -0.30f),
                    "lKn" to Vec3(-0.45f, 0.55f, 0.14f),
                    "rKn" to Vec3(-0.45f, 0.55f, -0.14f),
                    "lFt" to Vec3(-0.78f, 0.02f, 0.14f),
                    "rFt" to Vec3(-0.78f, 0.02f, -0.14f)
                )
            )
        }
        WorkoutAnimType.PULLUP, WorkoutAnimType.HANG -> {
            val lift = if (type == WorkoutAnimType.HANG) s * 0.08f else s * 0.62f
            val base = 0.75f + lift
            SkeletonPose(
                propType = "bar",
                glowGroups = setOf("back", "arms"),
                joints = mapOf(
                    "head" to Vec3(0f, base + 0.52f, 0.05f),
                    "neck" to Vec3(0f, base + 0.34f, 0f),
                    "hip" to Vec3(0f, base - 0.26f, 0f),
                    "lSh" to Vec3(0f, base + 0.32f, 0.25f),
                    "rSh" to Vec3(0f, base + 0.32f, -0.25f),
                    "lEl" to Vec3(0.08f, base + 0.62f - lift * 0.45f, 0.44f + lift * 0.18f),
                    "rEl" to Vec3(0.08f, base + 0.62f - lift * 0.45f, -0.44f - lift * 0.18f),
                    "lHa" to Vec3(0f, 1.85f, 0.36f),
                    "rHa" to Vec3(0f, 1.85f, -0.36f),
                    "lKn" to Vec3(0.06f, base - 0.66f, 0.12f),
                    "rKn" to Vec3(0.06f, base - 0.66f, -0.12f),
                    "lFt" to Vec3(-0.12f, base - 1.02f, 0.12f),
                    "rFt" to Vec3(-0.12f, base - 1.02f, -0.12f)
                )
            )
        }
        WorkoutAnimType.ROW -> {
            val pull = s * 0.34f
            SkeletonPose(
                propType = "lowbar",
                glowGroups = setOf("back", "arms"),
                joints = mapOf(
                    "head" to Vec3(-0.55f, 0.70f + pull, 0f),
                    "neck" to Vec3(-0.38f, 0.62f + pull, 0f),
                    "hip" to Vec3(0.18f, 0.38f + pull * 0.5f, 0f),
                    "lSh" to Vec3(-0.36f, 0.60f + pull, 0.23f),
                    "rSh" to Vec3(-0.36f, 0.60f + pull, -0.23f),
                    "lEl" to Vec3(-0.45f - pull * 0.4f, 0.80f + pull * 0.2f, 0.38f),
                    "rEl" to Vec3(-0.45f - pull * 0.4f, 0.80f + pull * 0.2f, -0.38f),
                    "lHa" to Vec3(-0.36f, 1.15f, 0.32f),
                    "rHa" to Vec3(-0.36f, 1.15f, -0.32f),
                    "lKn" to Vec3(0.58f, 0.22f + pull * 0.2f, 0.14f),
                    "rKn" to Vec3(0.58f, 0.22f + pull * 0.2f, -0.14f),
                    "lFt" to Vec3(0.95f, 0.03f, 0.14f),
                    "rFt" to Vec3(0.95f, 0.03f, -0.14f)
                )
            )
        }
        WorkoutAnimType.DIPS -> {
            val drop = s * 0.34f
            SkeletonPose(
                propType = "bench",
                glowGroups = setOf("arms", "chest"),
                joints = mapOf(
                    "head" to Vec3(0.18f, 1.16f - drop, 0f),
                    "neck" to Vec3(0.14f, 0.98f - drop, 0f),
                    "hip" to Vec3(0.16f, 0.48f - drop, 0f),
                    "lSh" to Vec3(0.12f, 0.96f - drop, 0.23f),
                    "rSh" to Vec3(0.12f, 0.96f - drop, -0.23f),
                    "lEl" to Vec3(-0.18f, 0.82f - drop * 0.5f, 0.28f),
                    "rEl" to Vec3(-0.18f, 0.82f - drop * 0.5f, -0.28f),
                    "lHa" to Vec3(-0.20f, 0.50f, 0.26f),
                    "rHa" to Vec3(-0.20f, 0.50f, -0.26f),
                    "lKn" to Vec3(0.58f, 0.34f - drop * 0.2f, 0.14f),
                    "rKn" to Vec3(0.58f, 0.34f - drop * 0.2f, -0.14f),
                    "lFt" to Vec3(0.94f, 0.03f, 0.14f),
                    "rFt" to Vec3(0.94f, 0.03f, -0.14f)
                )
            )
        }
        WorkoutAnimType.KNEE_RAISE -> {
            SkeletonPose(
                propType = "bar",
                glowGroups = setOf("core"),
                joints = mapOf(
                    "head" to Vec3(0f, 1.32f, 0f),
                    "neck" to Vec3(0f, 1.14f, 0f),
                    "hip" to Vec3(0f, 0.56f, 0f),
                    "lSh" to Vec3(0f, 1.12f, 0.24f),
                    "rSh" to Vec3(0f, 1.12f, -0.24f),
                    "lEl" to Vec3(0f, 1.48f, 0.30f),
                    "rEl" to Vec3(0f, 1.48f, -0.30f),
                    "lHa" to Vec3(0f, 1.85f, 0.32f),
                    "rHa" to Vec3(0f, 1.85f, -0.32f),
                    "lKn" to Vec3(0.42f * s, 0.18f + 0.58f * s, 0.14f),
                    "rKn" to Vec3(0.42f * s, 0.18f + 0.58f * s, -0.14f),
                    "lFt" to Vec3(0.12f * s, -0.22f + 0.60f * s, 0.14f),
                    "rFt" to Vec3(0.12f * s, -0.22f + 0.60f * s, -0.14f)
                )
            )
        }
        WorkoutAnimType.PLANK, WorkoutAnimType.SUPERMAN -> {
            val isSup = type == WorkoutAnimType.SUPERMAN
            val arch = if (isSup) s * 0.32f else 0f
            val yBase = if (isSup) 0.12f else 0.42f
            SkeletonPose(
                propType = "floor",
                glowGroups = setOf("core", "back"),
                joints = mapOf(
                    "head" to Vec3(0.76f, yBase + 0.08f + arch, 0f),
                    "neck" to Vec3(0.56f, yBase + arch * 0.7f, 0f),
                    "hip" to Vec3(-0.12f, yBase, 0f),
                    "lSh" to Vec3(0.52f, yBase + arch * 0.6f, 0.22f),
                    "rSh" to Vec3(0.52f, yBase + arch * 0.6f, -0.22f),
                    "lEl" to Vec3(0.52f, if (isSup) yBase + 0.1f + arch else 0.05f, 0.24f),
                    "rEl" to Vec3(0.52f, if (isSup) yBase + 0.1f + arch else 0.05f, -0.24f),
                    "lHa" to Vec3(if (isSup) 0.92f else 0.78f, if (isSup) yBase + 0.18f + arch * 1.3f else 0.05f, 0.20f),
                    "rHa" to Vec3(if (isSup) 0.92f else 0.78f, if (isSup) yBase + 0.18f + arch * 1.3f else 0.05f, -0.20f),
                    "lKn" to Vec3(-0.54f, yBase * 0.6f + arch * 0.4f, 0.14f),
                    "rKn" to Vec3(-0.54f, yBase * 0.6f + arch * 0.4f, -0.14f),
                    "lFt" to Vec3(-0.95f, if (isSup) 0.08f + arch * 1.1f else 0.03f, 0.14f),
                    "rFt" to Vec3(-0.95f, if (isSup) 0.08f + arch * 1.1f else 0.03f, -0.14f)
                )
            )
        }
        WorkoutAnimType.SQUAT, WorkoutAnimType.LUNGE -> {
            val depth = s * 0.48f
            val isLunge = type == WorkoutAnimType.LUNGE
            SkeletonPose(
                propType = "floor",
                glowGroups = setOf("legs"),
                joints = mapOf(
                    "head" to Vec3(0.12f * s, 1.66f - depth, 0f),
                    "neck" to Vec3(0.08f * s, 1.48f - depth, 0f),
                    "hip" to Vec3(-0.22f * s, 0.92f - depth, 0f),
                    "lSh" to Vec3(0.06f * s, 1.46f - depth, 0.24f),
                    "rSh" to Vec3(0.06f * s, 1.46f - depth, -0.24f),
                    "lEl" to Vec3(0.36f * s, 1.18f - depth, 0.28f),
                    "rEl" to Vec3(0.36f * s, 1.18f - depth, -0.28f),
                    "lHa" to Vec3(0.64f * s, 1.24f - depth, 0.20f),
                    "rHa" to Vec3(0.64f * s, 1.24f - depth, -0.20f),
                    "lKn" to Vec3(if (isLunge) 0.42f else 0.28f * s, 0.48f - depth * 0.35f, 0.18f),
                    "rKn" to Vec3(if (isLunge) -0.34f else 0.28f * s, if (isLunge) 0.42f - depth * 0.75f else 0.48f - depth * 0.35f, -0.18f),
                    "lFt" to Vec3(if (isLunge) 0.44f else 0.04f, 0.02f, 0.18f),
                    "rFt" to Vec3(if (isLunge) -0.58f else 0.04f, 0.02f, -0.18f)
                )
            )
        }
    }
}
