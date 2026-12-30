package com.ankit.mission90.data

import android.content.Context
import com.ankit.mission90.model.AppUiState
import com.ankit.mission90.model.MistakeEntry
import com.ankit.mission90.model.MockEntry
import org.json.JSONArray
import org.json.JSONObject

class LocalStorage(context: Context) {

    private val prefs = context.getSharedPreferences("mission90_native_prefs", Context.MODE_PRIVATE)

    fun save(state: AppUiState) {
        prefs.edit().putString(KEY_PAYLOAD, toJson(state)).apply()
    }

    fun load(): AppUiState {
        val raw = prefs.getString(KEY_PAYLOAD, null) ?: return AppUiState()
        return fromJson(raw) ?: AppUiState()
    }

    fun clear() {
        prefs.edit().remove(KEY_PAYLOAD).apply()
    }

    fun toJson(state: AppUiState): String {
        val root = JSONObject()
        root.put("selectedDay", state.selectedDay)
        root.put("pullUpCount", state.pullUpCount)
        root.put("tasks", JSONArray(state.completedTasks.toList()))
        root.put("habits", JSONArray(state.completedHabits.toList()))
        root.put("workoutSets", JSONArray(state.completedWorkoutSets.toList()))
        root.put("dietItems", JSONArray(state.completedDietItems.toList()))

        val mocksArr = JSONArray()
        state.mocks.forEach { m ->
            mocksArr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("subject", m.subject)
                    put("title", m.title)
                    put("scored", m.scored.toDouble())
                    put("maxMarks", m.maxMarks.toDouble())
                }
            )
        }
        root.put("mocks", mocksArr)

        val misArr = JSONArray()
        state.mistakes.forEach { item ->
            misArr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("subject", item.subject)
                    put("chapter", item.chapter)
                    put("note", item.note)
                    put("isFixed", item.isFixed)
                }
            )
        }
        root.put("mistakes", misArr)
        return root.toString()
    }

    fun fromJson(raw: String): AppUiState? {
        return try {
            val root = JSONObject(raw)
            val mocks = mutableListOf<MockEntry>()
            val mocksArr = root.optJSONArray("mocks")
            if (mocksArr != null) {
                for (i in 0 until mocksArr.length()) {
                    val o = mocksArr.optJSONObject(i) ?: continue
                    mocks.add(
                        MockEntry(
                            id = o.optLong("id", System.currentTimeMillis() + i),
                            subject = o.optString("subject", "Maths"),
                            title = o.optString("title", "Mock"),
                            scored = o.optDouble("scored", 0.0).toFloat(),
                            maxMarks = o.optDouble("maxMarks", 70.0).toFloat()
                        )
                    )
                }
            }

            val mistakes = mutableListOf<MistakeEntry>()
            val misArr = root.optJSONArray("mistakes")
            if (misArr != null) {
                for (i in 0 until misArr.length()) {
                    val o = misArr.optJSONObject(i) ?: continue
                    mistakes.add(
                        MistakeEntry(
                            id = o.optLong("id", System.currentTimeMillis() + i),
                            subject = o.optString("subject", "Physics"),
                            chapter = o.optString("chapter", "General"),
                            note = o.optString("note", ""),
                            isFixed = o.optBoolean("isFixed", false)
                        )
                    )
                }
            }

            AppUiState(
                selectedDay = root.optInt("selectedDay", 1).coerceIn(1, MissionRepository.days.size),
                completedTasks = readStringSet(root.optJSONArray("tasks")),
                completedHabits = readStringSet(root.optJSONArray("habits")),
                completedWorkoutSets = readStringSet(root.optJSONArray("workoutSets")),
                completedDietItems = readStringSet(root.optJSONArray("dietItems")),
                pullUpCount = root.optInt("pullUpCount", 0).coerceIn(0, 10),
                mocks = mocks,
                mistakes = mistakes
            )
        } catch (_: Exception) {
            null
        }
    }

    // Launcher settings
    fun getList(key: String): List<String>? = prefs.getString(key, null)?.split(",")?.filter { it.isNotBlank() }

    fun putList(key: String, values: List<String>) {
        prefs.edit().putString(key, values.joinToString(",")).apply()
    }

    var youtubeKey: String
        get() = prefs.getString("yt_key", "") ?: ""
        set(value) {
            prefs.edit().putString("yt_key", value.trim()).apply()
        }

    private fun readStringSet(arr: JSONArray?): Set<String> {
        if (arr == null) return emptySet()
        val set = mutableSetOf<String>()
        for (i in 0 until arr.length()) {
            val v = arr.optString(i, "")
            if (v.isNotEmpty()) set.add(v)
        }
        return set
    }

    companion object {
        private const val KEY_PAYLOAD = "state_json_v1"
    }
}
