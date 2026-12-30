package com.ankit.mission90.model

enum class AppTab(val label: String) {
    TODAY("Today"),
    ROADMAP("45-Day"),
    WORKOUT("3D Fit"),
    CONTROL("Control"),
    MOCKS("Mocks")
}

enum class WorkoutAnimType {
    PUSHUP,
    DECLINE,
    PIKE,
    DIPS,
    PULLUP,
    ROW,
    HANG,
    SUPERMAN,
    SQUAT,
    LUNGE,
    KNEE_RAISE,
    PLANK
}

enum class CameraPreset(val label: String, val yaw: Float, val pitch: Float) {
    ISO("3/4", 0.65f, 0.25f),
    SIDE("Side", 1.55f, 0.12f),
    FRONT("Front", 0.0f, 0.15f),
    TOP("Top", 0.0f, 1.25f)
}

data class DayPlan(
    val dayNumber: Int,
    val dateLabel: String,
    val phase: Int,
    val mathsNonCalc: String,
    val mathsCalc: String,
    val physics: String,
    val chemistry: String,
    val other: String
) {
    val shortTitle: String
        get() = if (dayNumber == 46) "Buffer" else "Day $dayNumber"
}

data class HabitItem(
    val id: String,
    val label: String
)

data class WorkoutExercise(
    val id: String,
    val name: String,
    val sets: Int,
    val reps: String,
    val restSeconds: Int,
    val angleTag: String,
    val animType: WorkoutAnimType,
    val formCue: String,
    val youtubeUrl: String
)

data class WorkoutDay(
    val shortName: String,
    val focusTitle: String,
    val exercises: List<WorkoutExercise>
)

data class RoutineSlot(
    val startMinute: Int,
    val endMinute: Int,
    val timeRange: String,
    val title: String,
    val subtitle: String
)

data class MockEntry(
    val id: Long,
    val subject: String,
    val title: String,
    val scored: Float,
    val maxMarks: Float
) {
    val percentage: Int
        get() = if (maxMarks > 0f) ((scored / maxMarks) * 100f).toInt() else 0
}

data class MistakeEntry(
    val id: Long,
    val subject: String,
    val chapter: String,
    val note: String,
    val isFixed: Boolean
)

data class AppUiState(
    val selectedDay: Int = 1,
    val completedTasks: Set<String> = emptySet(),
    val completedHabits: Set<String> = emptySet(),
    val completedWorkoutSets: Set<String> = emptySet(),
    val completedDietItems: Set<String> = emptySet(),
    val pullUpCount: Int = 0,
    val mocks: List<MockEntry> = emptyList(),
    val mistakes: List<MistakeEntry> = emptyList(),
    val timerSecondsLeft: Int = 25 * 60,
    val timerRunning: Boolean = false,
    val zenClockVisible: Boolean = false,
    val studyHoursVersion: Int = 0,
    val timerStatus: String = "Ready",
    val restSecondsLeft: Int = 0,
    val restRunning: Boolean = false,
    val sosSecondsLeft: Int = 60,
    val sosRunning: Boolean = false,
    val sosPhaseText: String = "Ready"
)
