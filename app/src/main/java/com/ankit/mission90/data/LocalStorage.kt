package com.ankit.mission90.data

import android.content.Context
import com.ankit.mission90.model.AppUiState
import com.ankit.mission90.model.MistakeEntry
import com.ankit.mission90.model.MockEntry
import org.json.JSONArray
import org.json.JSONObject

class LocalStorage(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("mission90_native_prefs", Context.MODE_PRIVATE)
    private val extrasPrefs = appContext.getSharedPreferences("mission90_extras", Context.MODE_PRIVATE)

    fun save(state: AppUiState) {
        prefs.edit().putString(KEY_PAYLOAD, toStateJson(state).toString()).apply()
    }

    fun load(): AppUiState {
        val raw = prefs.getString(KEY_PAYLOAD, null) ?: return AppUiState(
            selectedDay = MissionRepository.todayDayNumber()
        )
        return parseStateJson(raw) ?: AppUiState(selectedDay = MissionRepository.todayDayNumber())
    }

    fun clear() {
        prefs.edit().remove(KEY_PAYLOAD).remove(KEY_LAST_SYNC_DATE).apply()
    }

    var lastAutoSyncDate: String
        get() = prefs.getString(KEY_LAST_SYNC_DATE, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_LAST_SYNC_DATE, value).apply()
        }

    // Complete backup JSON including Core State + Launcher Settings + Extras
    fun toJson(state: AppUiState): String {
        val root = toStateJson(state)

        val launcherObj = JSONObject()
        getList("pinned")?.let { launcherObj.put("pinned", JSONArray(it)) }
        getList("hidden")?.let { launcherObj.put("hidden", JSONArray(it)) }
        getList("delayed")?.let { launcherObj.put("delayed", JSONArray(it)) }
        root.put("launcher", launcherObj)

        val extrasStrings = JSONObject()
        val extrasInts = JSONObject()
        val extrasSets = JSONObject()
        extrasPrefs.all.forEach { (k, v) ->
            when (v) {
                is String -> extrasStrings.put(k, v)
                is Int -> extrasInts.put(k, v)
                is Set<*> -> {
                    val arr = JSONArray()
                    v.filterIsInstance<String>().forEach { arr.put(it) }
                    extrasSets.put(k, arr)
                }
            }
        }
        val extrasObj = JSONObject().apply {
            put("strings", extrasStrings)
            put("ints", extrasInts)
            put("sets", extrasSets)
        }
        root.put("extras", extrasObj)

        return root.toString()
    }

    fun fromJson(raw: String): AppUiState? {
        return try {
            val root = JSONObject(raw)
            val parsedState = parseStateFromObject(root)

            root.optJSONObject("launcher")?.let { lObj ->
                lObj.optJSONArray("pinned")?.let { putList("pinned", readStringList(it)) }
                lObj.optJSONArray("hidden")?.let { putList("hidden", readStringList(it)) }
                lObj.optJSONArray("delayed")?.let { putList("delayed", readStringList(it)) }
            }

            root.optJSONObject("extras")?.let { eObj ->
                val editor = extrasPrefs.edit()
                editor.clear()
                eObj.optJSONObject("strings")?.let { sObj ->
                    val keys = sObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        editor.putString(k, sObj.optString(k, ""))
                    }
                }
                eObj.optJSONObject("ints")?.let { iObj ->
                    val keys = iObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        editor.putInt(k, iObj.optInt(k, 0))
                    }
                }
                eObj.optJSONObject("sets")?.let { setObj ->
                    val keys = setObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        editor.putStringSet(k, readStringSet(setObj.optJSONArray(k)))
                    }
                }
                editor.apply()
            }

            parsedState
        } catch (_: Exception) {
            null
        }
    }

    private fun toStateJson(state: AppUiState): JSONObject {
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
        return root
    }

    private fun parseStateJson(raw: String): AppUiState? {
        return try {
            parseStateFromObject(JSONObject(raw))
        } catch (_: Exception) {
            null
        }
    }

    private fun parseStateFromObject(root: JSONObject): AppUiState {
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

        return AppUiState(
            selectedDay = root.optInt("selectedDay", MissionRepository.todayDayNumber())
                .coerceIn(1, MissionRepository.days.size),
            completedTasks = readStringSet(root.optJSONArray("tasks")),
            completedHabits = readStringSet(root.optJSONArray("habits")),
            completedWorkoutSets = readStringSet(root.optJSONArray("workoutSets")),
            completedDietItems = readStringSet(root.optJSONArray("dietItems")),
            pullUpCount = root.optInt("pullUpCount", 0).coerceIn(0, 10),
            mocks = mocks,
            mistakes = mistakes
        )
    }

    fun getList(key: String): List<String>? = prefs.getString(key, null)?.split(",")?.filter { it.isNotBlank() }

    fun putList(key: String, values: List<String>) {
        prefs.edit().putString(key, values.joinToString(",")).apply()
    }

    var youtubeKey: String
        get() = prefs.getString("yt_key", "") ?: ""
        set(value) {
            prefs.edit().putString("yt_key", value.trim()).apply()
        }

    private fun readStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val v = arr.optString(i, "")
            if (v.isNotEmpty()) list.add(v)
        }
        return list
    }

    private fun readStringSet(arr: JSONArray?): Set<String> = readStringList(arr).toSet()

    companion object {
        private const val KEY_PAYLOAD = "state_json_v1"
        private const val KEY_LAST_SYNC_DATE = "last_auto_sync_date"
    }
}
