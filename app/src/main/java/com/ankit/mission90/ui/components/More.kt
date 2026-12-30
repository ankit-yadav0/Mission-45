package com.ankit.mission90.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
        CardHeader("Flashcards", "${i % cards.size + 1}/${cards.size}", AccentPurple)
        Chips(DECKS.keys.toList(), deck) { deck = it; i = 0; back = false }
        Box(Modifier.fillMaxWidth().heightIn(min = 120.dp).background(CardElevated).clickable { back = !back }.padding(14.dp), contentAlignment = Alignment.Center) {
            Text(if (back) card.second else card.first, color = if (back) AccentGreen else TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
        Row {
            TextButton(onClick = { i = (i + cards.size - 1) % cards.size; back = false }) { Text("Prev") }
            TextButton(onClick = { back = !back }) { Text("Flip") }
            TextButton(onClick = { i = (i + 1) % cards.size; back = false }) { Text("Next") }
        }
    }
}

private fun topics(p: DayPlan) = listOf("nc" to p.mathsNonCalc, "c" to p.mathsCalc, "phy" to p.physics, "chem" to p.chemistry, "oth" to p.other)

@Composable
fun PlanEditCard(state: AppUiState) {
    val prefs = extrasPrefs(LocalContext.current)
    val d = state.selectedDay
    val days = MissionRepository.days
    val current = topics(days[d - 1])
    var editing by remember { mutableStateOf(false) }
    fun put(day: Int, k: String, v: String) {
        MissionRepository.overrides["plan_${day}_$k"] = v
        prefs.edit().putString("plan_${day}_$k", v).apply()
    }
    SectionCard {
        CardHeader("Practical Day: Edit / Shift", "Day $d", AccentAmber)
        Row {
            TextButton(onClick = { editing = !editing }) { Text(if (editing) "Done" else "Edit") }
            if (d < days.size) TextButton(onClick = {
                val next = topics(days[d]).toMap()
                current.filter { (k, v) -> "d${d}_$k" !in state.completedTasks && !v.startsWith("→") }.forEach { (k, v) ->
                    put(d + 1, k, next[k] + " + " + v)
                    put(d, k, "→ Day ${d + 1} par shift")
                }
            }) { Text("Bache topics kal par") }
            TextButton(onClick = {
                current.forEach { (k, _) ->
                    MissionRepository.overrides.remove("plan_${d}_$k")
                    prefs.edit().remove("plan_${d}_$k").apply()
                }
            }) { Text("Original") }
        }
        if (editing) current.forEach { (k, v) -> OutlinedTextField(v, { put(d, k, it) }, Modifier.fillMaxWidth()) }
    }
}

@Composable
fun ProgressCard(vm: MissionViewModel) {
    val prefs = extrasPrefs(LocalContext.current)
    val metrics = listOf("Weight kg", "Push-ups", "Pull-ups", "Run min")
    var metric by remember { mutableStateOf(metrics[0]) }
    var input by remember { mutableStateOf("") }
    var logs by remember { mutableStateOf(prefs.getStringSet("progress", emptySet())!!.toSet()) }
    val data = logs.map { it.split("|") }.filter { it[0] == metric }.sortedBy { it[1] }.takeLast(8)
    val max = (data.maxOfOrNull { it[2].toFloat() } ?: 1f).coerceAtLeast(1f)
    SectionCard {
        CardHeader("Weekly Progress", metric, AccentBlue)
        Chips(metrics, metric) { metric = it; input = "" }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
            data.forEach { (_, date, v) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(v, color = TextPrimary, fontSize = 10.sp)
                    Box(Modifier.width(22.dp).height((v.toFloat() / max * 80 + 2).dp).background(AccentBlue))
                    Text(date.takeLast(5), color = TextMuted, fontSize = 9.sp)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(input, { input = it }, Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            TextButton(onClick = {
                input.toFloatOrNull()?.let { v ->
                    val key = "$metric|${vm.todayDateKey()}|"
                    logs = logs.filterNot { it.startsWith(key) }.toSet() + (key + v)
                    prefs.edit().putStringSet("progress", logs).apply()
                    input = ""
                }
            }) { Text("Save") }
        }
    }
}

@Composable
fun GroundTimerCard(vm: MissionViewModel) {
    var name by remember { mutableStateOf("Plank") }
    var secs by remember { mutableIntStateOf(60) }
    val status = vm.groundText
    val view = LocalView.current
    SideEffect { view.keepScreenOn = status != "Ready" && status != "Done!" }
    SectionCard {
        CardHeader("Ground Mode", "$name ${secs}s", AccentGreen)
        Chips(listOf("Plank", "Dead Hang", "Rest"), name) {
            name = it
            secs = when (it) { "Plank" -> 60; "Dead Hang" -> 30; else -> 90 }
        }
        Text(status, color = TextPrimary, fontSize = 36.sp, fontWeight = FontWeight.Black, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = { secs = (secs - 10).coerceAtLeast(10) }) { Text("−10s") }
            TextButton(onClick = { secs += 10 }) { Text("+10s") }
            Button(onClick = { vm.startGround(secs) }) { Text("Start") }
            TextButton(onClick = { vm.stopGround() }) { Text("Stop") }
        }
    }
}
