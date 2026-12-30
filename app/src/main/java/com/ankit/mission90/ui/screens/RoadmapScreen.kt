package com.ankit.mission90.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankit.mission90.data.MissionRepository
import com.ankit.mission90.model.AppUiState
import com.ankit.mission90.ui.components.CardHeader
import com.ankit.mission90.ui.components.PillBadge
import com.ankit.mission90.ui.components.SectionCard
import com.ankit.mission90.ui.theme.AccentAmber
import com.ankit.mission90.ui.theme.AccentBlue
import com.ankit.mission90.ui.theme.AccentGreen
import com.ankit.mission90.ui.theme.AccentPink
import com.ankit.mission90.ui.theme.AccentPurple
import com.ankit.mission90.ui.theme.BgSurface
import com.ankit.mission90.ui.theme.BorderColor
import com.ankit.mission90.ui.theme.CardElevated
import com.ankit.mission90.ui.theme.TextMuted
import com.ankit.mission90.ui.theme.TextPrimary
import com.ankit.mission90.viewmodel.MissionViewModel

@Composable
fun RoadmapScreen(
    state: AppUiState,
    vm: MissionViewModel,
    onJumpToToday: () -> Unit
) {
    var phaseFilter by remember { mutableIntStateOf(0) } // 0 = All, 1/2/3 = Phase
    val allDays = MissionRepository.days
    val totalPossible = allDays.size * 5
    val totalDone = allDays.sumOf { vm.dayTaskDoneCount(it.dayNumber, state) }
    val overallPct = if (totalPossible > 0) (totalDone * 100) / totalPossible else 0

    val filteredDays = remember(phaseFilter, allDays) {
        if (phaseFilter == 0) allDays else allDays.filter { it.phase == phaseFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Digital Wall Grid (6 columns x 8 rows)
        item {
            SectionCard {
                CardHeader(
                    title = "Wall Tracker (31 Dec → 15 Feb)",
                    badgeText = "$overallPct% Done",
                    badgeColor = AccentGreen
                )
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { overallPct / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = AccentGreen,
                    trackColor = Color(0xFF0C1426)
                )
                Spacer(modifier = Modifier.height(12.dp))

                val rows = allDays.chunked(6)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowItems.forEach { day ->
                                val c = vm.dayTaskDoneCount(day.dayNumber, state)
                                val isSel = day.dayNumber == state.selectedDay
                                val bg = when {
                                    c == 5 -> AccentGreen.copy(alpha = 0.28f)
                                    c >= 3 -> AccentBlue.copy(alpha = 0.22f)
                                    c >= 1 -> AccentAmber.copy(alpha = 0.20f)
                                    else -> BgSurface
                                }
                                val brd = when {
                                    isSel -> Color.White
                                    c == 5 -> AccentGreen
                                    c >= 3 -> AccentBlue
                                    c >= 1 -> AccentAmber
                                    else -> BorderColor
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(bg)
                                        .border(if (isSel) 2.dp else 1.dp, brd, RoundedCornerShape(9.dp))
                                        .clickable {
                                            vm.vibrate(15L)
                                            vm.selectDay(day.dayNumber)
                                            onJumpToToday()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = if (day.dayNumber == 46) "BUF" else "D${day.dayNumber}",
                                            color = if (c == 5) Color(0xFF6EE7B7) else TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "$c/5",
                                            color = TextMuted,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            repeat(6 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Phase Filters
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0 to "All", 1 to "Phase 1", 2 to "Phase 2", 3 to "Phase 3").forEach { (p, lbl) ->
                    val active = phaseFilter == p
                    OutlinedButton(
                        onClick = { phaseFilter = p },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (active) AccentBlue.copy(alpha = 0.18f) else CardElevated,
                            contentColor = if (active) AccentBlue else TextMuted
                        ),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Day-wise cards
        items(filteredDays, key = { it.dayNumber }) { day ->
            val done = vm.dayTaskDoneCount(day.dayNumber, state)
            SectionCard(
                modifier = Modifier.clickable {
                    vm.selectDay(day.dayNumber)
                    onJumpToToday()
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${day.shortTitle} • ${day.dateLabel}",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    PillBadge(
                        text = "$done / 5 Done",
                        accent = if (done == 5) AccentGreen else if (done > 0) AccentBlue else TextMuted
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                RoadmapLine("Non-Calc:", day.mathsNonCalc, AccentBlue)
                RoadmapLine("Calculus:", day.mathsCalc, AccentPurple)
                RoadmapLine("Physics:", day.physics, AccentGreen)
                RoadmapLine("Chem:", day.chemistry, AccentAmber)
                RoadmapLine("Other:", day.other, AccentPink)
            }
        }
    }
}

@Composable
private fun RoadmapLine(label: String, value: String, color: Color) {
    Row(modifier = Modifier.padding(vertical = 1.dp)) {
        Text(
            text = "$label ",
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            color = TextMuted,
            fontSize = 12.sp
        )
    }
}
