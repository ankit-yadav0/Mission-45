package com.ankit.mission90.data

import com.ankit.mission90.model.DayPlan
import com.ankit.mission90.model.HabitItem
import com.ankit.mission90.model.RoutineSlot
import com.ankit.mission90.model.WorkoutAnimType
import com.ankit.mission90.model.WorkoutDay
import com.ankit.mission90.model.WorkoutExercise

object MissionRepository {

    val overrides = androidx.compose.runtime.mutableStateMapOf<String, String>()

    val days: List<DayPlan>
        get() = baseDays.map { d ->
            fun o(k: String, base: String) = overrides["plan_${d.dayNumber}_$k"] ?: base
            d.copy(mathsNonCalc = o("nc", d.mathsNonCalc), mathsCalc = o("c", d.mathsCalc), physics = o("phy", d.physics), chemistry = o("chem", d.chemistry), other = o("oth", d.other))
        }

    fun daysUntil(year: Int, month: Int, date: Int): Int {
        val now = java.util.Calendar.getInstance().apply { set(java.util.Calendar.HOUR_OF_DAY, 12) }
        val target = (now.clone() as java.util.Calendar).apply { set(year, month, date) }
        return Math.round((target.timeInMillis - now.timeInMillis) / 86_400_000.0).toInt()
    }

    fun todayDayNumber(): Int = (1 - daysUntil(2026, java.util.Calendar.DECEMBER, 31)).coerceIn(1, baseDays.size)

    private val baseDays: List<DayPlan> = listOf(
        DayPlan(1, "31 Dec", 1, "Relations & Functions (Revise + NCERT)", "Continuity (Basics + Ex 5.1)", "Semiconductors (Revise + PYQs)", "Solutions Part 1 (Raoult, Henry Law)", "Practical files complete"),
        DayPlan(2, "1 Jan", 1, "Relations & Functions (PYQs)", "Differentiability, Chain, Implicit & ITF", "Atoms (Revise + PYQs)", "Solutions Part 2 (Colligative + Num)", "Practical files complete"),
        DayPlan(3, "2 Jan", 1, "Inverse Trig Functions (NCERT + PYQs)", "Log, Parametric & 2nd Order Derivatives", "Nuclei (Binding Energy + PYQs)", "Electrochemistry Part 1 (Nernst + Num)", "Physics Practical Viva"),
        DayPlan(4, "3 Jan", 1, "Matrices (Operations, Symmetric + NCERT)", "Continuity & Diff (PYQs)", "Dual Nature (Photoelectric + Graphs)", "Electrochemistry Part 2 (Conductance)", "Physics Practical Viva"),
        DayPlan(5, "4 Jan", 1, "Matrices (PYQs) + Determinants Basics", "AOD: Rate of Change, Inc/Dec", "EM Waves (Spectrum + PYQs)", "Chemical Kinetics Part 1 (Zero/1st Order)", "Chemistry Salt Analysis Viva"),
        DayPlan(6, "5 Jan", 1, "Determinants (Adjoint, Inverse, Matrix)", "AOD: Maxima & Minima (1st & 2nd Test)", "Ray Optics Part 1 (TIR, Prism)", "Chemical Kinetics Part 2 (Arrhenius)", "Chemistry Titration Viva"),
        DayPlan(7, "6 Jan", 1, "Matrices & Determinants (Mixed PYQs)", "AOD: Maxima & Minima Word Problems", "Ray Optics Part 2 (Lens Maker, Instr.)", "Physical Chem Rev (25 Mixed Num)", "PE & Yoga Practical Viva"),
        DayPlan(8, "7 Jan", 1, "Linear Programming (Graphical + PYQs)", "AOD: Full PYQs & Case Studies", "Wave Optics Part 1 (Huygens, YDSE)", "d & f Block Part 1 (Trends, Lanthanoids)", "Practical Viva Full Revision"),
        DayPlan(9, "8 Jan", 1, "Vectors (Basics, Dot Product + NCERT)", "Integrals: Basic Formulas & Subst.", "Wave Optics Part 2 (Diffraction + PYQs)", "d & f Block Part 2 (KMnO4, K2Cr2O7)", "Practical Viva / Buffer"),
        DayPlan(10, "9 Jan", 1, "Vectors (Cross Product + PYQs)", "Integrals: Trig & Special Integrals", "Electric Charges Part 1 (Field, Dipole)", "Coordination Part 1 (IUPAC, Isomerism)", "Practical Viva / Buffer"),
        DayPlan(11, "10 Jan", 1, "3D Geometry (DCs, DRs, Line Eq)", "Integrals: Partial Fractions", "Electric Charges Part 2 (Gauss Law)", "Coordination Part 2 (VBT, CFT + PYQs)", "English Flamingo Ch 1–2"),
        DayPlan(12, "11 Jan", 1, "3D Geometry (Angle & Shortest Dist)", "Integrals: Integration by Parts", "Potential & Cap Part 1 (Dipole)", "Inorganic Rev (Reasoning + VBT/CFT)", "English Flamingo Ch 3–4"),
        DayPlan(13, "12 Jan", 1, "3D Geometry (Foot of Perp + PYQs)", "Integrals: Indefinite Mixed PYQs", "Potential & Cap Part 2 (Capacitors)", "Haloalkanes Part 1 (SN1/SN2 Mech)", "English Flamingo Ch 5–6"),
        DayPlan(14, "13 Jan", 1, "Vectors + 3D (Combined PYQ Drill)", "Integrals: Definite Basics Ex 7.8–7.9", "Current Elec Part 1 (Drift, Ohm, Cells)", "Haloalkanes Part 2 (Haloarenes + PYQs)", "English Flamingo Ch 7–8"),
        DayPlan(15, "14 Jan", 1, "Probability (Conditional & Mult.)", "Integrals: Definite Props (King, Mod)", "Current Elec Part 2 (Kirchhoff, Bridge)", "Alcohols & Phenols Part 1 (Acidity)", "English All Poems (Part 1)"),
        DayPlan(16, "15 Jan", 1, "Probability (Independent + Total Prob)", "Integrals: Definite PYQs", "Moving Charges Part 1 (Biot-Savart)", "Alcohols & Phenols Part 2 (Ethers)", "English All Poems (Part 2)"),
        DayPlan(17, "16 Jan", 1, "Probability (Bayes Theorem 5-Mark)", "Integrals: Full Chapter Mixed PYQs", "Moving Charges Part 2 (Galvanometer)", "Aldehydes & Ketones Part 1 (Prep)", "English Vistas Ch 1–3"),
        DayPlan(18, "17 Jan", 1, "Probability (Random Var + PYQs)", "Application of Integrals (Circle/Parab)", "Magnetism & Matter (Dia/Para/Ferro)", "Aldehydes & Ketones Part 2 (Aldol/Tests)", "English Vistas Ch 4–6"),
        DayPlan(19, "18 Jan", 1, "Rev: Relations, ITF, LPP PYQs", "AOI (Ellipse, Line + PYQs)", "EMI Part 1 (Faraday, Lenz, Motional)", "Carboxylic Acids + Conversions", "English Writing Formats"),
        DayPlan(20, "19 Jan", 1, "Rev: Matrices & Det PYQs", "Diff Eq (Order, Degree, Var Sep)", "EMI Part 2 (Self/Mutual Inductance)", "Amines Part 1 (Basicity, Hinsberg)", "PE Unit 1 & 2"),
        DayPlan(21, "20 Jan", 1, "Rev: Vectors & 3D PYQs", "Diff Eq (Homogeneous DE)", "AC Part 1 (RMS, LCR, Phasors)", "Amines Part 2 (Diazonium + PYQs)", "PE Unit 3 & 4"),
        DayPlan(22, "21 Jan", 1, "Rev: Probability PYQs", "Diff Eq (Linear DE + IF)", "AC Part 2 (Resonance, Transformer)", "Biomolecules Part 1 (Carbohydrates)", "PE Unit 5 & 6"),
        DayPlan(23, "22 Jan", 1, "Non-Calc: 20 Mixed MCQs + Case Study", "Diff Equations (Full PYQs)", "Book 1 Rev: Ch 1 & 2 Derivations", "Biomolecules Part 2 (Proteins, DNA)", "PE Unit 7 & 8"),
        DayPlan(24, "23 Jan", 1, "Non-Calc: 5-Mark Matrix & Bayes", "Calc Rev: C&D + AOD Mixed PYQs", "Book 1 Rev: Ch 3 & 4 Derivations", "Organic: All Named Reactions Sheet", "PE Unit 9 & 10"),
        DayPlan(25, "24 Jan", 1, "Non-Calc: 5-Mark 3D & LPP Drill", "Calc Rev: Indefinite Tough Qs", "Book 1 Rev: Ch 5, 6, 7 Derivations", "Organic: All Distinguishing Tests", "Yoga Unit 1 & 2"),
        DayPlan(26, "25 Jan", 1, "Non-Calc: Relations & Vectors PYQs", "Calc Rev: Definite + AOI PYQs", "Book 2 Rev: Ray & Wave Optics", "Organic: 30 Conversions & Roadmaps", "Yoga Unit 3 & 4"),
        DayPlan(27, "26 Jan", 1, "Non-Calc: Weak Topics Fix", "Calc Rev: Differential Eq PYQs", "Book 2 Rev: Modern Phy + Semi", "NCERT Back Qs (Physical + Inorg)", "Yoga Remaining + PYQs"),
        DayPlan(28, "27 Jan", 1, "Non-Calc: Full Formula + 20 PYQs", "Calculus: Full Formula + 20 PYQs", "Complete Formula & Derivation Sheet", "NCERT Back Qs (Organic + Biomol)", "Eng/PE/Yoga Weak Topics"),
        DayPlan(29, "28 Jan", 2, "Rel & Func + ITF (10-Yr PYQs)", "C&D (10-Yr PYQs)", "Ch 1 & 2 (10-Yr PYQs + Case Study)", "Solutions (10-Yr PYQs)", "English Flamingo PYQs"),
        DayPlan(30, "29 Jan", 2, "Matrices (10-Yr PYQs)", "AOD (10-Yr PYQs + Case Study)", "Ch 3 & 4 (10-Yr PYQs + Num)", "Electrochemistry (10-Yr PYQs)", "English Poetry PYQs"),
        DayPlan(31, "30 Jan", 2, "Determinants + LPP (10-Yr PYQs)", "Indefinite Integrals (10-Yr PYQs)", "Ch 5 & 6 (10-Yr PYQs)", "Chemical Kinetics (10-Yr PYQs)", "English Vistas PYQs"),
        DayPlan(32, "31 Jan", 2, "Vectors (10-Yr PYQs)", "Definite Integrals (10-Yr PYQs)", "Ch 7 & 8 (10-Yr PYQs + Num)", "d & f Block (10-Yr PYQs)", "English Writing Practice"),
        DayPlan(33, "1 Feb", 2, "3D Geometry (10-Yr PYQs)", "AOI (10-Yr PYQs)", "Ray Optics (10-Yr + Ray Diagrams)", "Coordination (10-Yr PYQs)", "PE Unit 1–5 PYQs"),
        DayPlan(34, "2 Feb", 2, "Probability (10-Yr + Case Study)", "Differential Eq (10-Yr PYQs)", "Wave Optics (10-Yr PYQs)", "Haloalkanes + Alcohols (10-Yr)", "PE Unit 6–10 PYQs"),
        DayPlan(35, "3 Feb", 2, "Non-Calc: Assertion-Reason + MCQs", "Calculus: 5-Mark Long Qs Drill", "Modern Physics (Ch 11–13 PYQs)", "Aldehydes & Ketones (10-Yr PYQs)", "Yoga Full PYQs"),
        DayPlan(36, "4 Feb", 2, "Non-Calc: Hardest PYQs Re-solve", "Calculus: Integrals + AOD Hard Qs", "Semiconductors + Assertion-Reason", "Amines + Biomolecules (10-Yr)", "English Unseen Passages"),
        DayPlan(37, "5 Feb", 2, "Full Maths Non-Calc Rapid Test", "Full Maths Calculus Rapid Test", "Top 25 Derivations Bina Dekhe", "All Conversions & Tests Drill", "PE + Yoga Key Diagrams"),
        DayPlan(38, "6 Feb", 2, "Maths Mock 1 (10:30–1:30)", "Mock 1 Analysis (Calc vs Non-Calc)", "Physics Numericals Rapid Drill", "Chemistry Reasoning Qs Drill", "Light Reading / Relax"),
        DayPlan(39, "7 Feb", 3, "Mock 1 Error Check", "Calculus 15 Mixed PYQs", "Physics Mock 1 (10:30–1:30)", "Physical Chem Formulas Rev", "Mistake Notebook Update"),
        DayPlan(40, "8 Feb", 3, "Non-Calc 15 Mixed PYQs", "Calc Formulas Rapid", "Physics Book 1 Revision", "Chemistry Mock 1 (10:30–1:30)", "Mistake Notebook Update"),
        DayPlan(41, "9 Feb", 3, "Maths Mock 2 (10:30–1:30)", "Maths Mock 2 Analysis", "Physics Book 2 Revision", "Organic Named Reactions", "Mistake Notebook Update"),
        DayPlan(42, "10 Feb", 3, "Weak Non-Calc Qs", "Weak Calculus Qs", "Physics Mock 2 (10:30–1:30)", "Inorganic + Biomolecules", "English Sample Paper"),
        DayPlan(43, "11 Feb", 3, "Top 3 Weak Maths Chapters", "Top 3 Weak Maths Chapters", "Physics Formula Sheet", "Chemistry Mock 2 (10:30–1:30)", "PE Sample Paper"),
        DayPlan(44, "12 Feb", 3, "Maths Mock 3 (10:30–1:30)", "Maths Mock 3 Analysis", "All Graphs & Formulas", "All Tests & Equations", "Yoga Sample Paper"),
        DayPlan(45, "13 Feb", 3, "Mistake Notebook Re-solve", "Mistake Notebook Re-solve", "Mistake Notebook Re-solve", "Mistake Notebook Re-solve", "Final Confidence Check"),
        DayPlan(46, "14–15 Feb", 3, "16 Feb First Paper Rapid Rev", "Formula Sheets Only", "16 Feb Paper Sample Paper", "High-Yield Notes Only", "8 Hr Sleep & Calm Mind"),
    )

    val habits: List<HabitItem> = listOf(
        HabitItem("h1", "6:30 AM Wake Up (Zero Phone First 30 Min)"),
        HabitItem("h2", "40/60 Rule Followed (60% Hand-Solved PYQs)"),
        HabitItem("h3", "5:30–7:30 PM Outdoor Workout Completed"),
        HabitItem("h4", "Clean Day (Zero Porn / Triggers Controlled)"),
        HabitItem("h5", "10:15 PM Phone Bed Se Door Charge Par")
    )

    val dietChecklist: List<String> = listOf(
        "Subah: Soaked Kala Chana + Moong Dal + Peanuts",
        "Post-Workout: 2 Boiled Eggs / Omelet ya 2 Bananas",
        "Lunch/Dinner: Ghar ki Roti, Dal, Sabzi, Chawal + Desi Ghee",
        "Protein Boost: Home-cooked Non-Fried Soya Chunks / Paneer",
        "Night Fuel: Warm Milk + Kaju / Badam",
        "3.5L Paani + Zero Maida / Outside Junk Food"
    )

    val dailyRoutine: List<RoutineSlot> = listOf(
        RoutineSlot(390, 435, "6:30 – 7:15 AM", "Wake up & Fresh", "Paani piyo, light breakfast; phone haath mat lagao"),
        RoutineSlot(435, 495, "7:15 – 8:15 AM", "Maths: Non-Calculus (1 hr)", "NCERT + PYQs hand-solved"),
        RoutineSlot(495, 585, "8:15 – 9:45 AM", "Maths: Calculus (1.5 hr)", "Concepts + 15–20 PYQs bina dekhe"),
        RoutineSlot(585, 615, "9:45 – 10:15 AM", "Break", "Breakfast + thoda walk (No Shorts/Reels)"),
        RoutineSlot(615, 765, "10:15 – 12:45 PM", "Physics (2.5 hr)", "1 hr notes + 1.5 hr derivations & PYQs"),
        RoutineSlot(765, 825, "12:45 – 1:45 PM", "Lunch & Power Nap", "20–30 min nap bina phone ke"),
        RoutineSlot(825, 975, "1:45 – 4:15 PM", "Chemistry (2.5 hr)", "NCERT line-by-line + numericals/reactions"),
        RoutineSlot(975, 1035, "4:15 – 5:15 PM", "Practical / Eng / PE / Yoga", "Viva prep, English, PE & Yoga"),
        RoutineSlot(1050, 1170, "5:30 – 7:30 PM", "Outdoor Workout & Run", "Sports ground calisthenics + shower"),
        RoutineSlot(1170, 1230, "7:30 – 8:30 PM", "Dinner & Family Time", "Clean ghar ka khana, screen off"),
        RoutineSlot(1230, 1335, "8:30 – 10:15 PM", "Daily Revision & Mistake Book", "Din bhar ke formulas & 15 PYQs bina dekhe"),
        RoutineSlot(1335, 1350, "10:15 – 10:30 PM", "Phone Away & Sleep", "Phone bed se door charge par, kal ke 3 topics likho")
    )

    val workoutSplit: List<WorkoutDay> = listOf(
        WorkoutDay(
            shortName = "Mon",
            focusTitle = "Push A (Chest + Triceps)",
            exercises = listOf(
                WorkoutExercise(
                    id = "std_push",
                    name = "Standard Push-Ups",
                    sets = 4,
                    reps = "12–15",
                    restSeconds = 60,
                    angleTag = "45° Elbow Tuck",
                    animType = WorkoutAnimType.PUSHUP,
                    formCue = "Elbows ko 45° andar rakho (90° bahar nahi), chest floor se 2 inch upar.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=proper+push+up+form+45+degree+elbow+angle"
                ),
                WorkoutExercise(
                    id = "dec_push",
                    name = "Decline Push-Ups (Bench)",
                    sets = 3,
                    reps = "10–12",
                    restSeconds = 75,
                    angleTag = "30° Feet Elevated",
                    animType = WorkoutAnimType.DECLINE,
                    formCue = "Upper chest ke liye pair 30° bench par rakho, kamar seedhi.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=decline+push+up+proper+form+upper+chest"
                ),
                WorkoutExercise(
                    id = "pike_push",
                    name = "Pike Push-Ups",
                    sets = 3,
                    reps = "8–10",
                    restSeconds = 75,
                    angleTag = "60° Hip Pike",
                    animType = WorkoutAnimType.PIKE,
                    formCue = "Shoulders ke liye body inverted V (60°) me rakho, sar haathon se aage.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=pike+push+up+form+shoulders+calisthenics"
                ),
                WorkoutExercise(
                    id = "bench_dips",
                    name = "Parallel / Bench Dips",
                    sets = 3,
                    reps = "12–15",
                    restSeconds = 60,
                    angleTag = "90° Elbow Depth",
                    animType = WorkoutAnimType.DIPS,
                    formCue = "Shoulder ko aage roll mat karo, elbows 90° tak jaake push karo.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=parallel+bar+bench+dips+proper+form"
                )
            )
        ),
        WorkoutDay(
            shortName = "Tue",
            focusTitle = "Pull A (Back + Pull-Up Unlock)",
            exercises = listOf(
                WorkoutExercise(
                    id = "neg_pull",
                    name = "Negative Pull-Ups (Bar)",
                    sets = 4,
                    reps = "5 reps (5s slow)",
                    restSeconds = 90,
                    angleTag = "5s Eccentric",
                    animType = WorkoutAnimType.PULLUP,
                    formCue = "Jump karke chin bar ke upar lao aur 5 second me dhire neeche aao.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=negative+pull+ups+for+beginners+unlock+first+pull+up"
                ),
                WorkoutExercise(
                    id = "aus_row",
                    name = "Australian Rows (Low Bar)",
                    sets = 4,
                    reps = "10–12",
                    restSeconds = 75,
                    angleTag = "45° Body Angle",
                    animType = WorkoutAnimType.ROW,
                    formCue = "Chest ko low bar tak khincho, shoulder blades peeche squeeze karo.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=australian+pull+ups+inverted+rows+form"
                ),
                WorkoutExercise(
                    id = "dead_hang",
                    name = "Active Scapular Hang",
                    sets = 3,
                    reps = "35–45 sec",
                    restSeconds = 60,
                    angleTag = "Shoulders Down",
                    animType = WorkoutAnimType.HANG,
                    formCue = "Bar pakad kar kaan se shoulders door kheecho, grip strong hogi.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=scapular+pull+ups+dead+hang+form"
                ),
                WorkoutExercise(
                    id = "superman",
                    name = "Superman Back Hold",
                    sets = 3,
                    reps = "15 reps",
                    restSeconds = 45,
                    angleTag = "Lower Back Lock",
                    animType = WorkoutAnimType.SUPERMAN,
                    formCue = "Pet ke bal let kar haath aur pair upar uthao, 2 sec hold karo.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=superman+exercise+proper+form+lower+back"
                )
            )
        ),
        WorkoutDay(
            shortName = "Wed",
            focusTitle = "Legs + Core + Sprint",
            exercises = listOf(
                WorkoutExercise(
                    id = "squats",
                    name = "Deep Bodyweight Squats",
                    sets = 4,
                    reps = "18–20",
                    restSeconds = 60,
                    angleTag = "90°+ Knee Depth",
                    animType = WorkoutAnimType.SQUAT,
                    formCue = "Chest up, ghutne toes ki line me, hips 90° se thoda neeche.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=bodyweight+squat+proper+form+depth"
                ),
                WorkoutExercise(
                    id = "lunges",
                    name = "Walking / Bulgarian Lunges",
                    sets = 3,
                    reps = "12 each leg",
                    restSeconds = 60,
                    angleTag = "90° / 90° Knees",
                    animType = WorkoutAnimType.LUNGE,
                    formCue = "Torso seedha rakho, peeche wala knee zameen se 1 inch upar.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=walking+lunges+proper+form+calisthenics"
                ),
                WorkoutExercise(
                    id = "hang_knee",
                    name = "Hanging Knee Raises",
                    sets = 3,
                    reps = "12–15",
                    restSeconds = 60,
                    angleTag = "No Swing Core",
                    animType = WorkoutAnimType.KNEE_RAISE,
                    formCue = "Body swing roko, hips curl karke knees chest tak lao.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=hanging+knee+raises+proper+form+no+swing"
                ),
                WorkoutExercise(
                    id = "plank",
                    name = "Hollow Forearm Plank",
                    sets = 3,
                    reps = "45–60 sec",
                    restSeconds = 45,
                    angleTag = "180° Straight",
                    animType = WorkoutAnimType.PLANK,
                    formCue = "Glutes aur core tight rakho, kamar neeche mat girne do.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=hollow+body+plank+proper+form"
                )
            )
        ),
        WorkoutDay(
            shortName = "Thu",
            focusTitle = "Push B (Hypertrophy + Arms)",
            exercises = listOf(
                WorkoutExercise(
                    id = "dia_push",
                    name = "Diamond Push-Ups",
                    sets = 3,
                    reps = "8–12",
                    restSeconds = 75,
                    angleTag = "Close Tricep",
                    animType = WorkoutAnimType.PUSHUP,
                    formCue = "Angootha aur index finger milao, chest haathon ke upar laao.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=diamond+push+ups+proper+form+triceps"
                ),
                WorkoutExercise(
                    id = "wide_push",
                    name = "Wide Chest Push-Ups",
                    sets = 4,
                    reps = "12–15",
                    restSeconds = 60,
                    angleTag = "Wide Chest",
                    animType = WorkoutAnimType.PUSHUP,
                    formCue = "Haath shoulder se thoda bahar, chest stretch feel karo.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=wide+push+ups+chest+proper+form"
                ),
                WorkoutExercise(
                    id = "pike_b",
                    name = "Elevated Pike Push-Ups",
                    sets = 3,
                    reps = "8–10",
                    restSeconds = 75,
                    angleTag = "70° Shoulder",
                    animType = WorkoutAnimType.PIKE,
                    formCue = "Slow 3 sec neeche, explosive upar — shoulders fast grow honge.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=elevated+pike+push+ups+shoulders"
                ),
                WorkoutExercise(
                    id = "dips_b",
                    name = "Slow Tempo Dips",
                    sets = 3,
                    reps = "10–12",
                    restSeconds = 60,
                    angleTag = "3s Down Tempo",
                    animType = WorkoutAnimType.DIPS,
                    formCue = "3 second me neeche, 1 second me upar push karo.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=calisthenics+dips+hypertrophy+form"
                )
            )
        ),
        WorkoutDay(
            shortName = "Fri",
            focusTitle = "Pull B (Full Pull-Up + Biceps)",
            exercises = listOf(
                WorkoutExercise(
                    id = "chin_neg",
                    name = "Chin-Up Negatives (Underhand)",
                    sets = 4,
                    reps = "5–6 (5s down)",
                    restSeconds = 90,
                    angleTag = "Palms Facing You",
                    animType = WorkoutAnimType.PULLUP,
                    formCue = "Underhand grip se biceps + lats dono par max load aata hai.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=chin+up+negatives+biceps+back+form"
                ),
                WorkoutExercise(
                    id = "row_b",
                    name = "Underhand Australian Rows",
                    sets = 4,
                    reps = "12 reps",
                    restSeconds = 75,
                    angleTag = "40° Low Angle",
                    animType = WorkoutAnimType.ROW,
                    formCue = "Lower chest tak pull karo, top par 1 sec squeeze hold.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=underhand+inverted+row+biceps+form"
                ),
                WorkoutExercise(
                    id = "iso_hold",
                    name = "Top Chin-Over-Bar Hold",
                    sets = 3,
                    reps = "15–20 sec",
                    restSeconds = 75,
                    angleTag = "90° Flexed Hold",
                    animType = WorkoutAnimType.PULLUP,
                    formCue = "Chin bar ke upar rok kar rakho — pull-up strength fast badhegi.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=flexed+arm+hang+pull+up+progression"
                ),
                WorkoutExercise(
                    id = "hang_b",
                    name = "Bar Dead Hang",
                    sets = 2,
                    reps = "45–60 sec",
                    restSeconds = 60,
                    angleTag = "Forearm Grip",
                    animType = WorkoutAnimType.HANG,
                    formCue = "Forearms aur posture dono strong honge.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=dead+hang+benefits+proper+form"
                )
            )
        ),
        WorkoutDay(
            shortName = "Sat",
            focusTitle = "Full Body Athletic + Running",
            exercises = listOf(
                WorkoutExercise(
                    id = "run_sprint",
                    name = "Ground Run + 4x100m Sprints",
                    sets = 4,
                    reps = "15m Jog + Sprints",
                    restSeconds = 90,
                    angleTag = "Athletic Drive",
                    animType = WorkoutAnimType.SQUAT,
                    formCue = "Pehle 15 min easy jog, fir 4 fast 100m sprints (NDA + stamina).",
                    youtubeUrl = "https://www.youtube.com/results?search_query=sprint+form+running+technique+tips"
                ),
                WorkoutExercise(
                    id = "sat_push",
                    name = "Explosive Push-Ups",
                    sets = 3,
                    reps = "10–12",
                    restSeconds = 60,
                    angleTag = "45° Explosive",
                    animType = WorkoutAnimType.PUSHUP,
                    formCue = "Control se neeche jao aur tezi se upar push karo.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=explosive+push+ups+proper+form"
                ),
                WorkoutExercise(
                    id = "sat_row",
                    name = "Pull-Up Attempts / Rows",
                    sets = 3,
                    reps = "Max strict",
                    restSeconds = 90,
                    angleTag = "Full ROM",
                    animType = WorkoutAnimType.PULLUP,
                    formCue = "Har Saturday apna max clean pull-up count test karo.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=strict+pull+up+form+full+range+of+motion"
                ),
                WorkoutExercise(
                    id = "sat_core",
                    name = "Plank + Leg Raises",
                    sets = 3,
                    reps = "45s + 12 reps",
                    restSeconds = 45,
                    angleTag = "Tight Core",
                    animType = WorkoutAnimType.PLANK,
                    formCue = "Lower back flat rakho.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=lying+leg+raises+proper+form+lower+abs"
                )
            )
        ),
        WorkoutDay(
            shortName = "Sun",
            focusTitle = "Active Recovery & Mobility",
            exercises = listOf(
                WorkoutExercise(
                    id = "sun_walk",
                    name = "Light Walk / Suryanamaskar",
                    sets = 3,
                    reps = "6 Rounds",
                    restSeconds = 45,
                    angleTag = "Full Mobility",
                    animType = WorkoutAnimType.SUPERMAN,
                    formCue = "Muscle recovery ke liye blood flow + Yoga practical revision.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=surya+namaskar+proper+posture+step+by+step"
                ),
                WorkoutExercise(
                    id = "sun_hang",
                    name = "Relaxed Bar Stretch",
                    sets = 2,
                    reps = "30 sec",
                    restSeconds = 45,
                    angleTag = "Spine Decompress",
                    animType = WorkoutAnimType.HANG,
                    formCue = "Shoulders aur back stretch karo.",
                    youtubeUrl = "https://www.youtube.com/results?search_query=dead+hang+shoulder+mobility+stretch"
                )
            )
        )
    )
}
