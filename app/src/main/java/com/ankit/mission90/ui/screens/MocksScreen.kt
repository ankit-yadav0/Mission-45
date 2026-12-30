package com.ankit.mission90.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankit.mission90.model.AppUiState
import com.ankit.mission90.ui.components.CardHeader
import com.ankit.mission90.ui.components.PillBadge
import com.ankit.mission90.ui.components.SectionCard
import com.ankit.mission90.ui.theme.AccentAmber
import com.ankit.mission90.ui.theme.AccentBlue
import com.ankit.mission90.ui.theme.AccentGreen
import com.ankit.mission90.ui.theme.AccentRed
import com.ankit.mission90.ui.theme.BgSurface
import com.ankit.mission90.ui.theme.BorderColor
import com.ankit.mission90.ui.theme.TextMuted
import com.ankit.mission90.ui.theme.TextPrimary
import com.ankit.mission90.viewmodel.MissionViewModel

@Composable
fun MocksScreen(
    state: AppUiState,
    vm: MissionViewModel
) {
    val context = LocalContext.current

    val mockSubjects = listOf("Maths", "Physics", "Chemistry", "English", "PE", "Yoga")
    var selectedMockSubj by remember { mutableStateOf("Maths") }
    var mockTitle by remember { mutableStateOf("") }
    var mockScored by remember { mutableStateOf("") }
    var mockMax by remember { mutableStateOf("70") }

    val mistakeSubjects = listOf("Maths Calculus", "Maths Non-Calc", "Physics", "Chemistry", "Other")
    var selectedMisSubj by remember { mutableStateOf("Maths Calculus") }
    var misChapter by remember { mutableStateOf("") }
    var misNote by remember { mutableStateOf("") }

    val avgPct = if (state.mocks.isEmpty()) "--%" else {
        "${state.mocks.sumOf { it.percentage } / state.mocks.size}%"
    }
    val openMistakes = state.mistakes.count { !it.isFixed }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Mock Test Tracker
        item {
            SectionCard {
                CardHeader(
                    title = "Mock Test Tracker (Target: 90%+)",
                    badgeText = "Avg: $avgPct",
                    badgeColor = AccentGreen
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    mockSubjects.forEach { subj ->
                        val active = subj == selectedMockSubj
                        OutlinedButton(
                            onClick = {
                                selectedMockSubj = subj
                                mockMax = if (subj == "Maths" || subj == "English") "80" else "70"
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) AccentBlue.copy(alpha = 0.18f) else BgSurface,
                                contentColor = if (active) AccentBlue else TextMuted
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(subj, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = mockTitle,
                    onValueChange = { mockTitle = it },
                    label = { Text("Mock Name (e.g. Mock 1 / SQP)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = mockScored,
                        onValueChange = { mockScored = it },
                        label = { Text("Scored") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = mockMax,
                        onValueChange = { mockMax = it },
                        label = { Text("Max (70/80)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        val s = mockScored.toFloatOrNull()
                        val m = mockMax.toFloatOrNull()
                        if (s == null || m == null || m <= 0f) {
                            Toast.makeText(context, "Valid marks enter karo", Toast.LENGTH_SHORT).show()
                        } else {
                            vm.addMock(selectedMockSubj, mockTitle, s, m)
                            mockTitle = ""
                            mockScored = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color(0xFF052E16)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("+ Save Mock Score", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (state.mocks.isEmpty()) {
                    Text("Abhi koi mock score save nahi hai.", color = TextMuted, fontSize = 12.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.mocks.forEach { m ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BgSurface)
                                    .border(1.dp, BorderColor, RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${m.subject} — ${m.title}", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("${m.scored} / ${m.maxMarks}", color = TextMuted, fontSize = 11.sp)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PillBadge(
                                        text = "${m.percentage}%",
                                        accent = when {
                                            m.percentage >= 90 -> AccentGreen
                                            m.percentage >= 75 -> AccentBlue
                                            else -> AccentAmber
                                        }
                                    )
                                    IconButton(onClick = { vm.deleteMock(m.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AccentRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Mistake Notebook
        item {
            SectionCard {
                CardHeader(
                    title = "Mistake Notebook (Calc / Derivations / Organic)",
                    badgeText = "$openMistakes Open",
                    badgeColor = AccentAmber
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    mistakeSubjects.forEach { subj ->
                        val active = subj == selectedMisSubj
                        OutlinedButton(
                            onClick = { selectedMisSubj = subj },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) AccentAmber.copy(alpha = 0.18f) else BgSurface,
                                contentColor = if (active) AccentAmber else TextMuted
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(subj, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = misChapter,
                    onValueChange = { misChapter = it },
                    label = { Text("Chapter (e.g. Integrals / Ray Optics)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = misNote,
                    onValueChange = { misNote = it },
                    label = { Text("Kya galti hui / formula jo bhoola...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        if (misNote.isBlank()) {
                            Toast.makeText(context, "Mistake note likho", Toast.LENGTH_SHORT).show()
                        } else {
                            vm.addMistake(selectedMisSubj, misChapter, misNote)
                            misChapter = ""
                            misNote = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Color(0xFF052E16)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("+ Add to Mistake Notebook", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (state.mistakes.isEmpty()) {
                    Text("Roz raat atke hue formulas / reactions yahan add karo.", color = TextMuted, fontSize = 12.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.mistakes.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (item.isFixed) AccentGreen.copy(alpha = 0.09f) else BgSurface)
                                    .border(1.dp, if (item.isFixed) AccentGreen.copy(alpha = 0.4f) else BorderColor, RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (item.isFixed) AccentGreen else Color.Transparent)
                                        .border(2.dp, if (item.isFixed) AccentGreen else Color(0xFF475569), RoundedCornerShape(6.dp))
                                        .clickable { vm.toggleMistakeFixed(item.id) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (item.isFixed) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF052E16), modifier = Modifier.size(14.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${item.subject} • ${item.chapter}", color = AccentAmber, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(
                                        text = item.note,
                                        color = if (item.isFixed) TextMuted else TextPrimary,
                                        fontSize = 13.sp,
                                        textDecoration = if (item.isFixed) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                }
                                IconButton(onClick = { vm.deleteMistake(item.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AccentRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
