package com.ankit.mission90.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankit.mission90.data.MissionRepository
import com.ankit.mission90.model.AppUiState
import com.ankit.mission90.model.DayPlan
import com.ankit.mission90.ui.theme.*
import com.ankit.mission90.viewmodel.MissionViewModel

private val DECKS = mapOf(
    "Calculus" to listOf(
        "∫ dx/(x²+a²)" to "(1/a) tan⁻¹(x/a) + C",
        "∫ dx/(x²−a²)" to "(1/2a) ln|(x−a)/(x+a)| + C",
        "∫ dx/√(a²−x²)" to "sin⁻¹(x/a) + C",
        "∫ dx/√(x²±a²)" to "ln|x + √(x²±a²)| + C",
        "∫ √(a²−x²) dx" to "(x/2)√(a²−x²) + (a²/2) sin⁻¹(x/a) + C",
        "∫ eˣ [f(x) + f′(x)] dx" to "eˣ f(x) + C",
        "∫ u·v dx (by parts)" to "u∫v dx − ∫(u′ ∫v dx) dx",
        "King property: ∫ₐᵇ f(x) dx" to "∫ₐᵇ f(a+b−x) dx",
        "dy/dx + Py = Q" to "IF = e^∫P dx\ny·IF = ∫Q·IF dx + C"
    ),
    "Physics" to listOf(
        "Dipole: axial field (r ≫ a)" to "E = 2kp/r³, p ki direction me",
        "Dipole: equatorial field (r ≫ a)" to "E = kp/r³, p ke opposite",
        "Parallel plate capacitor" to "E = σ/ε₀ → V = Ed → C = ε₀A/d",
        "Circular loop: B on axis" to "B = μ₀IR² / 2(R²+x²)^(3/2)",
        "Lens maker formula" to "1/f = (n−1)(1/R₁ − 1/R₂)\nDono surfaces ka refraction jodo",
        "YDSE fringe width" to "Path diff = yd/D → β = λD/d",
        "Drift velocity and current" to "v_d = eEτ/m, I = neAv_d",
        "Photoelectric equation" to "K_max = hν − φ₀ = eV₀",
        "Series LCR" to "Z = √(R² + (X_L−X_C)²)\nResonance: ω = 1/√(LC)"
    ),
    "Organic" to listOf(
        "Reimer–Tiemann" to "Phenol + CHCl₃ + aq. NaOH, then H⁺ → Salicylaldehyde",
        "Kolbe" to "Sodium phenoxide + CO₂, then H⁺ → Salicylic acid",
        "Williamson" to "RONa + R′X (1°) → R–O–R′",
        "Sandmeyer" to "ArN₂⁺ + CuCl/HCl, CuBr/HBr, CuCN/KCN → ArCl, ArBr, ArCN",
        "Finkelstein / Swarts" to "R–Cl/Br + NaI (acetone) → R–I\nR–Cl/Br + AgF → R–F",
        "Rosenmund" to "RCOCl + H₂, Pd/BaSO₄ → RCHO",
        "Stephen" to "RCN + SnCl₂/HCl, then H₃O⁺ → RCHO",
        "Etard" to "Toluene + CrO₂Cl₂, then H₃O⁺ → Benzaldehyde",
        "Clemmensen / Wolff–Kishner" to "C=O → CH₂\nZn–Hg/HCl  |  N₂H₄, KOH, glycol, heat",
        "Aldol" to "α-H wale aldehyde/ketone + dil. NaOH → β-hydroxy carbonyl",
        "Cannizzaro" to "α-H nahi + conc. alkali → alcohol + acid salt",
        "HVZ" to "RCH₂COOH + X₂/red P, then H₂O → α-halo acid",
        "Hoffmann bromamide" to "RCONH₂ + Br₂ + NaOH → RNH₂ (1 carbon kam)",
        "Carbylamine" to "1° amine + CHCl₃ + alc. KOH → isocyanide (badbu)"
    )
)

@Composable
fun FlashcardsCard() {
    var deck by remember { mutableStateOf("Calculus") }
    var i by remember { mutableIntStateOf(0) }
    var back by remember { mutableStateOf(false) }
    val cards = DECKS.getValue(deck)
    val card = cards[i % cards.size]
    SectionCard {
        CardHeader("Formula & Reaction Flashcards", "${i % cards.size + 1}/${cards.size}", AccentPurple)
        Spacer(Modifier.height(6.dp))
        Chips(DECKS.keys.toList(), deck) { deck = it; i = 0; back = false }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp)
                .background(CardElevated, RoundedCornerShape(10.dp))
                .clickable { back = !back }
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (back) card.second else card.first,
                color = if (back) AccentGreen else TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = { i = (i + cards.size - 1) % cards.size; back = false }) { Text("Prev") }
            TextButton(onClick = { back = !back }) { Text(if (back) "Question" else "Show Answer") }
            TextButton(onClick = { i = (i + 1) % cards.size; back = false }) { Text("Next") }
        }
    }
}

private val TOPIC_LABELS = mapOf(
    "nc" to "Maths: Non-Calculus",
    "c" to "Maths: Calculus",
    "phy" to "Physics",
    "chem" to "Chemistry",
    "oth" to "Practical / Eng / PE / Yoga"
)

private fun topics(p: DayPlan) = listOf(
    "nc" to p.mathsNonCalc,
    "c" to p.mathsCalc,
    "phy" to p.physics,
    "chem" to p.chemistry,
    "oth" to p.other
)

@Composable
fun PlanEditCard(state: AppUiState) {
    val prefs = extrasPrefs(LocalContext.current)
    val d = state.selectedDay
    val days = MissionRepository.days
    val current = topics(days.getOrElse(d - 1) { days.first() })
    var editing by remember { mutableStateOf(false) }
    fun put(day: Int, k: String, v: String) {
        MissionRepository.overrides["plan_${day}_$k"] = v
        prefs.edit().putString("plan_${day}_$k", v).apply()
    }
    SectionCard {
        CardHeader("Practical Day: Edit / Shift", "Day $d", AccentAmber)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = { editing = !editing }) { Text(if (editing) "Done" else "Edit Topics") }
            if (d < days.size) TextButton(onClick = {
                val next = topics(days[d]).toMap()
                current.filter { (k, v) -> "d${d}_$k" !in state.completedTasks && !v.startsWith("→") }.forEach { (k, v) ->
                    put(d + 1, k, (next[k] ?: "") + " + " + v)
                    put(d, k, "→ Day ${d + 1} par shift")
                }
            }) { Text("Bache kal par") }
            TextButton(onClick = {
                current.forEach { (k, _) ->
                    MissionRepository.overrides.remove("plan_${d}_$k")
                    prefs.edit().remove("plan_${d}_$k").apply()
                }
            }) { Text("Original") }
        }
        if (editing) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                current.forEach { (k, v) ->
                    OutlinedTextField(
                        value = v,
                        onValueChange = { put(d, k, it) },
                        label = { Text(TOPIC_LABELS[k] ?: k) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun ProgressCard(vm: MissionViewModel) {
    val prefs = extrasPrefs(LocalContext.current)
    val metrics = listOf("Weight kg", "Push-ups", "Pull-ups", "Run min")
    var metric by remember { mutableStateOf(metrics[0]) }
    var input by remember { mutableStateOf("") }
    var logs by remember { mutableStateOf((prefs.getStringSet("progress", emptySet()) ?: emptySet()).toSet()) }
    val data = logs.mapNotNull { entry ->
        val parts = entry.split("|")
        val v = parts.getOrNull(2)?.toFloatOrNull()
        if (parts.size >= 3 && parts[0] == metric && v != null) Triple(parts[1], parts[2], v) else null
    }.sortedBy { it.first }.takeLast(8)
    val maxVal = (data.maxOfOrNull { it.third } ?: 1f).coerceAtLeast(1f)

    SectionCard {
        CardHeader("Weekly Strength & Weight", metric, AccentBlue)
        Spacer(Modifier.height(6.dp))
        Chips(metrics, metric) { metric = it; input = "" }
        if (data.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                data.forEach { (date, raw, num) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(raw, color = TextPrimary, fontSize = 10.sp)
                        Box(
                            Modifier
                                .width(22.dp)
                                .height((num / maxVal * 80f + 2f).dp)
                                .background(AccentBlue, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        )
                        Text(date.takeLast(5), color = TextMuted, fontSize = 9.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("Enter $metric") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            Button(
                onClick = {
                    input.toFloatOrNull()?.let { v ->
                        val key = "$metric|${vm.todayDateKey()}|"
                        logs = logs.filterNot { it.startsWith(key) }.toSet() + (key + v)
                        prefs.edit().putStringSet("progress", logs).apply()
                        input = ""
                    }
                },
                shape = RoundedCornerShape(9.dp)
            ) { Text("Save") }
        }
    }
}

@Composable
fun GroundTimerCard(vm: MissionViewModel) {
    var name by remember { mutableStateOf("Plank") }
    var secs by remember { mutableIntStateOf(60) }
    val status = vm.groundText
    val view = LocalView.current
    val keepAwake = status != "Ready" && status != "Done!"
    DisposableEffect(keepAwake) {
        if (keepAwake) view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    SectionCard {
        CardHeader("Ground Mode (Audio Beeps)", "$name ${secs}s", AccentGreen)
        Spacer(Modifier.height(6.dp))
        Chips(listOf("Plank", "Dead Hang", "Rest"), name) {
            name = it
            secs = when (it) {
                "Plank" -> 60
                "Dead Hang" -> 30
                else -> 90
            }
        }
        Text(
            status,
            color = TextPrimary,
            fontSize = 36.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            textAlign = TextAlign.Center
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { secs = (secs - 10).coerceAtLeast(10) },
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) { Text("−10s", maxLines = 1, softWrap = false, fontSize = 12.sp) }
            OutlinedButton(
                onClick = { secs += 10 },
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) { Text("+10s", maxLines = 1, softWrap = false, fontSize = 12.sp) }
            Button(
                onClick = { vm.startGround(secs) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = androidx.compose.ui.graphics.Color(0xFF052E16)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) { Text("Start", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            OutlinedButton(
                onClick = { vm.stopGround() },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentRed),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) { Text("Stop", maxLines = 1, softWrap = false, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        }
    }
}
