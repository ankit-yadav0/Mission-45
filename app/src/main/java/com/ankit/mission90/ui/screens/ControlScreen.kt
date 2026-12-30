package com.ankit.mission90.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.ankit.mission90.ui.components.SectionCard
import com.ankit.mission90.ui.theme.AccentAmber
import com.ankit.mission90.ui.theme.AccentBlue
import com.ankit.mission90.ui.theme.AccentGreen
import com.ankit.mission90.ui.theme.AccentPink
import com.ankit.mission90.ui.theme.AccentPurple
import com.ankit.mission90.ui.theme.BgSurface
import com.ankit.mission90.ui.theme.BorderColor
import com.ankit.mission90.ui.theme.TextMuted
import com.ankit.mission90.ui.theme.TextPrimary
import java.util.Calendar

@Composable
fun ControlScreen(state: AppUiState) {
    val days = MissionRepository.days
    val cleanDays = days.count { state.completedHabits.contains("d${it.dayNumber}_h4") }
    val workoutDays = days.count { state.completedHabits.contains("d${it.dayNumber}_h3") }
    val phoneAwayDays = days.count { state.completedHabits.contains("d${it.dayNumber}_h5") }

    val nowMinutes = remember {
        val cal = Calendar.getInstance()
        cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }
    val clockStr = remember {
        val cal = Calendar.getInstance()
        val hr = cal.get(Calendar.HOUR_OF_DAY)
        val mn = cal.get(Calendar.MINUTE)
        val amPm = if (hr >= 12) "PM" else "AM"
        val h12 = if (hr % 12 == 0) 12 else hr % 12
        "%02d:%02d %s".format(h12, mn, amPm)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 3 Stat Tiles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile("Clean Days", cleanDays.toString(), AccentGreen, Modifier.weight(1f))
                StatTile("Workouts", workoutDays.toString(), AccentBlue, Modifier.weight(1f))
                StatTile("10:15 Away", phoneAwayDays.toString(), AccentAmber, Modifier.weight(1f))
            }
        }

        // Subject-Wise 45-Day Progress
        item {
            SectionCard {
                Text("Subject-Wise 45-Day Progress", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))

                val subjects = listOf(
                    Triple("nc", "Maths: Non-Calculus", AccentBlue),
                    Triple("c", "Maths: Calculus", AccentPurple),
                    Triple("phy", "Physics", AccentGreen),
                    Triple("chem", "Chemistry", AccentAmber),
                    Triple("oth", "Practicals / Eng / PE / Yoga", AccentPink)
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    subjects.forEach { (key, title, color) ->
                        val count = days.count { state.completedTasks.contains("d${it.dayNumber}_$key") }
                        val pct = (count * 100) / days.size
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("$count/${days.size} ($pct%)", color = TextMuted, fontSize = 11.sp)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { count.toFloat() / days.size.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = color,
                                trackColor = Color(0xFF0C1426)
                            )
                        }
                    }
                }
            }
        }

        // Daily Routine (Live Current Slot Highlighted)
        item {
            SectionCard {
                CardHeader(
                    title = "Daily 10+ Hour Routine",
                    badgeText = clockStr,
                    badgeColor = AccentGreen
                )
                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    MissionRepository.dailyRoutine.forEach { slot ->
                        val isNow = nowMinutes in slot.startMinute until slot.endMinute
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isNow) AccentGreen.copy(alpha = 0.14f) else BgSurface)
                                .border(
                                    width = 1.dp,
                                    color = if (isNow) AccentGreen else BorderColor,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .padding(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = slot.timeRange,
                                color = AccentBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.width(108.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isNow) "${slot.title} • NOW" else slot.title,
                                    color = if (isNow) AccentGreen else TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(slot.subtitle, color = TextMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(BgSurface)
            .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = color, fontSize = 24.sp, fontWeight = FontWeight.Black)
        Text(label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
