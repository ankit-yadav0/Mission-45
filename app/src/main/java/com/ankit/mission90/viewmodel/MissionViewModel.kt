package com.ankit.mission90.viewmodel

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ankit.mission90.data.LocalStorage
import com.ankit.mission90.data.MissionRepository
import com.ankit.mission90.model.AppUiState
import com.ankit.mission90.model.MistakeEntry
import com.ankit.mission90.model.MockEntry
import java.util.Calendar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MissionViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = LocalStorage(application)
    private val _uiState = MutableStateFlow(storage.load())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private var studyTimerJob: Job? = null
    private var restTimerJob: Job? = null
    private var sosTimerJob: Job? = null

    init {
        application.getSharedPreferences("mission90_extras", Context.MODE_PRIVATE).all.forEach { (k, v) ->
            if (k.startsWith("plan_") && v is String) MissionRepository.overrides[k] = v
        }
    }

    var groundText by mutableStateOf("Ready")
        private set
    private var groundJob: Job? = null

    fun startGround(seconds: Int) {
        groundJob?.cancel()
        groundJob = viewModelScope.launch {
            for (i in 3 downTo 1) { groundText = "$i"; beep(200); delay(1000L) }
            beep(600)
            for (s in seconds downTo 1) { groundText = "GO • ${s}s"; if (s <= 3) beep(150); delay(1000L) }
            groundText = "Done!"; beep(900); vibrate(300L)
        }
    }

    fun stopGround() { groundJob?.cancel(); groundText = "Ready" }

    fun vibrate(ms: Long = 20L) {
        try {
            val ctx = getApplication<Application>()
            val safeMs = ms.coerceIn(10L, 350L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(safeMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(
                        VibrationEffect.createOneShot(safeMs, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(safeMs)
                }
            }
        } catch (_: Exception) {
        }
    }

    private val tone by lazy {
        try { android.media.ToneGenerator(android.media.AudioManager.STREAM_ALARM, 100) } catch (_: Exception) { null }
    }

    private fun beep(ms: Int) { tone?.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, ms) }

    fun selectDay(dayNumber: Int) {
        val safeDay = dayNumber.coerceIn(1, MissionRepository.days.size)
        updateAndSave { it.copy(selectedDay = safeDay) }
    }

    fun toggleTask(dayNumber: Int, subjectKey: String) {
        vibrate(18L)
        val key = "d${dayNumber}_$subjectKey"
        updateAndSave { st ->
            val updated = st.completedTasks.toMutableSet()
            if (!updated.add(key)) updated.remove(key)
            st.copy(completedTasks = updated)
        }
    }

    fun toggleHabit(dayNumber: Int, habitId: String) {
        vibrate(18L)
        val key = "d${dayNumber}_$habitId"
        updateAndSave { st ->
            val updated = st.completedHabits.toMutableSet()
            if (!updated.add(key)) updated.remove(key)
            st.copy(completedHabits = updated)
        }
    }

    fun dayTaskDoneCount(dayNumber: Int, state: AppUiState = _uiState.value): Int {
        val keys = listOf("nc", "c", "phy", "chem", "oth")
        return keys.count { state.completedTasks.contains("d${dayNumber}_$it") }
    }

    // Focus Study Timer
    fun setStudyPreset(minutes: Int) {
        studyTimerJob?.cancel()
        _uiState.update {
            it.copy(
                timerSecondsLeft = minutes * 60,
                timerRunning = false,
                timerStatus = "${minutes}m Preset"
            )
        }
    }

    fun startStudyTimer() {
        if (_uiState.value.timerRunning) return
        vibrate(25L)
        _uiState.update { it.copy(timerRunning = true, timerStatus = "Focusing...") }
        studyTimerJob?.cancel()
        studyTimerJob = viewModelScope.launch {
            while (_uiState.value.timerSecondsLeft > 0) {
                delay(1000L)
                val p = getApplication<Application>().getSharedPreferences("mission90_extras", Context.MODE_PRIVATE)
                val k = "study_" + todayDateKey()
                p.edit().putInt(k, p.getInt(k, 0) + 1).apply()
                _uiState.update { st ->
                    val next = (st.timerSecondsLeft - 1).coerceAtLeast(0)
                    st.copy(timerSecondsLeft = next)
                }
            }
            vibrate(300L)
            _uiState.update { it.copy(timerRunning = false, timerStatus = "Slot Complete!") }
        }
    }

    fun pauseStudyTimer() {
        studyTimerJob?.cancel()
        _uiState.update { it.copy(timerRunning = false, timerStatus = "Paused") }
    }

    fun resetStudyTimer() {
        studyTimerJob?.cancel()
        _uiState.update {
            it.copy(timerSecondsLeft = 25 * 60, timerRunning = false, timerStatus = "Ready")
        }
    }

    // Workout Set Logger + Auto Rest Timer
    fun todayDateKey(): String {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(y, m, d)
    }

    fun toggleWorkoutSet(
        exerciseId: String,
        setIndex: Int,
        restSeconds: Int,
        workoutDayIdx: Int
    ) {
        vibrate(20L)
        val dateKey = todayDateKey()
        val key = "${dateKey}_${exerciseId}_$setIndex"
        var turnedOn = false
        updateAndSave { st ->
            val updatedSets = st.completedWorkoutSets.toMutableSet()
            if (updatedSets.add(key)) {
                turnedOn = true
            } else {
                updatedSets.remove(key)
            }

            // Auto-tick Today's workout habit if >= 75% sets for selected workout day are done
            val dayPlan = MissionRepository.workoutSplit.getOrNull(workoutDayIdx)
            val updatedHabits = st.completedHabits.toMutableSet()
            if (dayPlan != null) {
                var total = 0
                var done = 0
                dayPlan.exercises.forEach { ex ->
                    for (s in 0 until ex.sets) {
                        total++
                        if (updatedSets.contains("${dateKey}_${ex.id}_$s")) done++
                    }
                }
                if (total > 0 && done * 4 >= total * 3) {
                    updatedHabits.add("d${st.selectedDay}_h3")
                }
            }
            st.copy(completedWorkoutSets = updatedSets, completedHabits = updatedHabits)
        }
        if (turnedOn) {
            startRestTimer(restSeconds)
        }
    }

    private fun startRestTimer(seconds: Int) {
        restTimerJob?.cancel()
        _uiState.update { it.copy(restSecondsLeft = seconds, restRunning = true) }
        restTimerJob = viewModelScope.launch {
            while (_uiState.value.restSecondsLeft > 0) {
                if (_uiState.value.restSecondsLeft <= 3) beep(150)
                delay(1000L)
                _uiState.update { it.copy(restSecondsLeft = (it.restSecondsLeft - 1).coerceAtLeast(0)) }
            }
            beep(800)
            vibrate(250L)
            _uiState.update { it.copy(restRunning = false) }
        }
    }

    fun setPullUpCount(count: Int) {
        val safe = count.coerceIn(0, 10)
        if (safe > _uiState.value.pullUpCount) vibrate(22L)
        updateAndSave { it.copy(pullUpCount = safe) }
    }

    fun toggleDietItem(index: Int) {
        vibrate(15L)
        val key = "${todayDateKey()}_diet_$index"
        updateAndSave { st ->
            val updated = st.completedDietItems.toMutableSet()
            if (!updated.add(key)) updated.remove(key)
            st.copy(completedDietItems = updated)
        }
    }

    // Mocks & Mistakes
    fun addMock(subject: String, title: String, scored: Float, maxMarks: Float) {
        vibrate(22L)
        val entry = MockEntry(
            id = System.currentTimeMillis(),
            subject = subject,
            title = title.ifBlank { "Board Mock" },
            scored = scored,
            maxMarks = maxMarks
        )
        updateAndSave { it.copy(mocks = listOf(entry) + it.mocks) }
    }

    fun deleteMock(id: Long) {
        updateAndSave { st -> st.copy(mocks = st.mocks.filterNot { it.id == id }) }
    }

    fun addMistake(subject: String, chapter: String, note: String) {
        vibrate(22L)
        val entry = MistakeEntry(
            id = System.currentTimeMillis(),
            subject = subject,
            chapter = chapter.ifBlank { "General" },
            note = note.trim(),
            isFixed = false
        )
        updateAndSave { it.copy(mistakes = listOf(entry) + it.mistakes) }
    }

    fun toggleMistakeFixed(id: Long) {
        vibrate(18L)
        updateAndSave { st ->
            st.copy(
                mistakes = st.mistakes.map { if (it.id == id) it.copy(isFixed = !it.isFixed) else it }
            )
        }
    }

    fun deleteMistake(id: Long) {
        updateAndSave { st -> st.copy(mistakes = st.mistakes.filterNot { it.id == id }) }
    }

    // SOS 60s Box Breathing
    fun startSosBreathing() {
        sosTimerJob?.cancel()
        val phases = listOf("Inhale (4s)", "Hold (4s)", "Exhale (4s)", "Hold (4s)")
        _uiState.update { it.copy(sosSecondsLeft = 60, sosRunning = true, sosPhaseText = phases[0]) }
        vibrate(30L)
        sosTimerJob = viewModelScope.launch {
            var remaining = 60
            while (remaining > 0) {
                val elapsed = 60 - remaining
                val phaseIdx = (elapsed % 16) / 4
                if (elapsed > 0 && elapsed % 4 == 0) vibrate(28L)
                _uiState.update {
                    it.copy(
                        sosSecondsLeft = remaining,
                        sosPhaseText = phases[phaseIdx],
                        sosRunning = true
                    )
                }
                delay(1000L)
                remaining--
            }
            vibrate(220L)
            _uiState.update {
                it.copy(sosSecondsLeft = 0, sosRunning = false, sosPhaseText = "Reset Done!")
            }
        }
    }

    fun stopSosBreathing() {
        sosTimerJob?.cancel()
        _uiState.update { it.copy(sosSecondsLeft = 60, sosRunning = false, sosPhaseText = "Ready") }
    }

    // Backup / Restore / Reset
    fun exportBackupJson(): String = storage.toJson(_uiState.value)

    fun importBackupJson(raw: String): Boolean {
        val parsed = storage.fromJson(raw) ?: return false
        _uiState.value = parsed
        storage.save(parsed)
        return true
    }

    fun resetAllData() {
        studyTimerJob?.cancel()
        restTimerJob?.cancel()
        sosTimerJob?.cancel()
        storage.clear()
        MissionRepository.overrides.clear()
        stopGround()
        getApplication<Application>().getSharedPreferences("mission90_extras", Context.MODE_PRIVATE).edit().clear().apply()
        _uiState.value = AppUiState()
    }

    private fun updateAndSave(transform: (AppUiState) -> AppUiState) {
        _uiState.update { current ->
            val next = transform(current)
            storage.save(next)
            next
        }
    }
}
