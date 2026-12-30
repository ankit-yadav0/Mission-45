package com.ankit.mission90.ui.components

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankit.mission90.model.AppUiState
import com.ankit.mission90.ui.theme.AccentBlue
import com.ankit.mission90.ui.theme.AccentGreen
import com.ankit.mission90.ui.theme.AccentRed
import com.ankit.mission90.ui.theme.BgSurface
import com.ankit.mission90.ui.theme.BorderColor
import com.ankit.mission90.ui.theme.CardBg
import com.ankit.mission90.ui.theme.TextMuted
import com.ankit.mission90.ui.theme.TextPrimary
import com.ankit.mission90.viewmodel.MissionViewModel

@Composable
fun SosResetDialog(
    state: AppUiState,
    vm: MissionViewModel,
    onDismiss: () -> Unit
) {
    val expand = state.sosRunning && (state.sosPhaseText.startsWith("Inhale") || state.sosPhaseText.startsWith("Hold"))
    val scale by animateFloatAsState(
        targetValue = if (expand) 1.15f else 0.90f,
        animationSpec = tween(durationMillis = 1200),
        label = "breathScale"
    )

    Dialog(onDismissRequest = {
        vm.stopSosBreathing()
        onDismiss()
    }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardBg)
                .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SOS Urge & Overthinking Reset", color = Color(0xFFFCA5A5), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                OutlinedButton(
                    onClick = {
                        vm.stopSosBreathing()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Close", fontSize = 11.sp, color = TextPrimary)
                }
            }

            UrgeTags()
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Guilt mat lo — bas agle 60 second is loop ko break karo. Phone neeche rakh kar saans par dhyan do:",
                color = TextMuted,
                fontSize = 12.sp
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(AccentGreen.copy(alpha = 0.45f), AccentBlue.copy(alpha = 0.14f))
                            )
                        )
                        .border(2.dp, AccentGreen, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.sosPhaseText, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("${state.sosSecondsLeft}s", color = AccentGreen, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            Button(
                onClick = { vm.startSosBreathing() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color(0xFF052E16)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = if (state.sosRunning) "Restart 60s Box Breathing" else "Start 60s Box Breathing",
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val steps = listOf(
                "1. Abhi uth kar khade ho jao" to "Bed par lete rehne se urge 10x badhti hai.",
                "2. 1 glass thanda paani piyo" to "Aur chehre par paani ke chhinte maaro.",
                "3. 10 Push-ups ya 20 Squats maaro" to "Energy turant body me shift ho jayegi.",
                "4. 16 Feb Yaad Karo" to "5 min ka dopamine vs 90%+ ka confidence."
            )
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                steps.forEach { (title, sub) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BgSurface)
                            .border(1.dp, BorderColor, RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(sub, color = TextMuted, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsBackupDialog(
    vm: MissionViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var importText by remember { mutableStateOf("") }
    var confirmReset by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardBg)
                .border(1.dp, BorderColor, RoundedCornerShape(16.dp))
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Backup & App Data", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(8.dp)) {
                    Text("Close", fontSize = 11.sp, color = TextPrimary)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Saara progress phone me 100% offline auto-save hota hai. Hafte me ek baar JSON backup save kar lo:",
                color = TextMuted,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { com.ankit.mission90.launcher.openDefaultLauncherSettings(context) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Set / Change Default Launcher", color = AccentGreen, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))

            val store = remember { com.ankit.mission90.data.LocalStorage(context) }
            var apiKey by remember { mutableStateOf(store.youtubeKey) }
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it; store.youtubeKey = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("YouTube Data API v3 key (optional)") },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = {
                    val json = vm.exportBackupJson()
                    try {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Mission 90+ Backup JSON")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Save / Share Backup"))
                    } catch (_: Exception) {
                        Toast.makeText(context, "Share menu open nahi ho paya", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color(0xFF052E16)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Share / Export Backup JSON", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = importText,
                onValueChange = { importText = it },
                label = { Text("Paste Backup JSON to Restore") },
                minLines = 3,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (vm.importBackupJson(importText.trim())) {
                            com.ankit.mission90.MainActivity.settingsTick++
                            Toast.makeText(context, "Backup Restore Ho Gaya!", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        } else {
                            Toast.makeText(context, "Invalid JSON format", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Restore", color = TextPrimary, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        if (!confirmReset) {
                            confirmReset = true
                            Toast.makeText(context, "Pakka reset karne ke liye dobara tap karo", Toast.LENGTH_SHORT).show()
                        } else {
                            vm.resetAllData()
                            com.ankit.mission90.MainActivity.settingsTick++
                            confirmReset = false
                            Toast.makeText(context, "All Data Reset Done", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentRed),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (confirmReset) "Confirm Reset" else "Reset All", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
