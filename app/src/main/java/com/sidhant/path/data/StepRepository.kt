package com.sidhant.path.data

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DailyStepRecord(
    val dateStr: String,
    val date: Date,
    val steps: Int
)

class StepRepository(private val context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("path_prefs", Context.MODE_PRIVATE)

    fun isNotificationEnabled(): Boolean = prefs.getBoolean("notification_enabled", true)
    fun setNotificationEnabled(enabled: Boolean) = prefs.edit().putBoolean("notification_enabled", enabled).apply()

    fun isHealthConnectEnabled(): Boolean = prefs.getBoolean("health_connect_enabled", false)
    fun setHealthConnectEnabled(enabled: Boolean) = prefs.edit().putBoolean("health_connect_enabled", enabled).apply()

    fun isHealthConnectCaloriesEnabled(): Boolean = prefs.getBoolean("health_connect_calories_enabled", false)
    fun setHealthConnectCaloriesEnabled(enabled: Boolean) = prefs.edit().putBoolean("health_connect_calories_enabled", enabled).apply()

    fun isOnboardingComplete(): Boolean = prefs.getBoolean("onboarding_complete", false)
    fun setOnboardingComplete(complete: Boolean) = prefs.edit().putBoolean("onboarding_complete", complete).apply()

    fun getTodaySteps(): Int = prefs.getInt("today_steps", 0)
    fun setTodaySteps(steps: Int) = prefs.edit().putInt("today_steps", steps).apply()

    fun getTodayWalkingSteps(): Int = prefs.getInt("today_walking_steps", 0)
    fun setTodayWalkingSteps(steps: Int) = prefs.edit().putInt("today_walking_steps", steps).apply()

    fun getTodayRunningSteps(): Int = prefs.getInt("today_running_steps", 0)
    fun setTodayRunningSteps(steps: Int) = prefs.edit().putInt("today_running_steps", steps).apply()

    fun getLifetimeSteps(): Int = prefs.getInt("lifetime_steps", 0)
    fun setLifetimeSteps(steps: Int) = prefs.edit().putInt("lifetime_steps", steps).apply()

    fun getPbSteps(): Int = prefs.getInt("pb_steps", 0)
    fun setPbSteps(steps: Int) = prefs.edit().putInt("pb_steps", steps).apply()

    fun getPbStepsDate(): String = prefs.getString("pb_steps_date", "") ?: ""
    fun setPbStepsDate(dateStr: String) = prefs.edit().putString("pb_steps_date", dateStr).apply()

    fun getPbStreak(): Int = prefs.getInt("pb_streak", 0)
    fun setPbStreak(streak: Int) = prefs.edit().putInt("pb_streak", streak).apply()

    fun getTodayHourlyStepsJson(): String = prefs.getString("today_hourly_steps", "{}") ?: "{}"
    fun setTodayHourlyStepsJson(json: String) = prefs.edit().putString("today_hourly_steps", json).apply()

    fun getDailyGoal(): Int = prefs.getInt("daily_goal", 10000)
    fun setDailyGoal(goal: Int) = prefs.edit().putInt("daily_goal", goal).apply()

    fun isFlexibleGoalsEnabled(): Boolean = prefs.getBoolean("flexible_goals_enabled", false)
    fun setFlexibleGoalsEnabled(enabled: Boolean) = prefs.edit().putBoolean("flexible_goals_enabled", enabled).apply()

    fun getGoalWeekday(): Int = prefs.getInt("goal_weekday", 10000)
    fun setGoalWeekday(goal: Int) = prefs.edit().putInt("goal_weekday", goal).apply()

    fun getGoalWeekend(): Int = prefs.getInt("goal_weekend", 6000)
    fun setGoalWeekend(goal: Int) = prefs.edit().putInt("goal_weekend", goal).apply()

    fun getThemeMode(): String = prefs.getString("theme_mode", "system") ?: "system"
    fun setThemeMode(mode: String) = prefs.edit().putString("theme_mode", mode).apply()

    fun getAccentColorName(): String = prefs.getString("accent_color", "Lime") ?: "Lime"
    fun setAccentColorName(name: String) = prefs.edit().putString("accent_color", name).apply()

    fun getMotionSensitivity(): String = prefs.getString("motion_sensitivity", "medium") ?: "medium"
    fun setMotionSensitivity(sens: String) = prefs.edit().putString("motion_sensitivity", sens).apply()

    fun getLastSensorTotal(): Int = prefs.getInt("last_sensor_total", -1)
    fun setLastSensorTotal(total: Int) = prefs.edit().putInt("last_sensor_total", total).apply()

    fun getLastSavedDate(): String = prefs.getString("last_saved_date", "") ?: ""
    fun setLastSavedDate(dateStr: String) = prefs.edit().putString("last_saved_date", dateStr).apply()

    fun getCurrentGoal(): Int {
        if (isFlexibleGoalsEnabled()) {
            val dayOfWeek = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            return if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) {
                getGoalWeekend()
            } else {
                getGoalWeekday()
            }
        }
        return getDailyGoal()
    }

    fun getCurrentDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    private fun parseDate(dateStr: String): Date? {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val legacyFormat = SimpleDateFormat("yyyy-M-d", Locale.US)
        return try {
            isoFormat.parse(dateStr)
        } catch (_: Exception) {
            try {
                legacyFormat.parse(dateStr)
            } catch (_: Exception) {
                null
            }
        }
    }

    fun getHistoricalSteps(days: Int = 14): List<DailyStepRecord> {
        val historySet = prefs.getStringSet("step_history_list", null) ?: emptySet()
        val records = historySet.mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val dateStr = parts[0]
                val steps = parts[1].toIntOrNull() ?: 0
                val date = parseDate(dateStr)
                if (date != null) DailyStepRecord(dateStr, date, steps) else null
            } else null
        }.sortedByDescending { it.date }

        return records.take(days)
    }

    fun storeStepInHistory(dateStr: String, steps: Int) {
        val historySet = prefs.getStringSet("step_history_list", null)?.toMutableSet() ?: mutableSetOf()
        historySet.removeAll { it.startsWith("$dateStr:") }
        historySet.add("$dateStr:$steps")

        val sortedList = historySet.mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val d = parseDate(parts[0])
                if (d != null) Triple(parts[0], d, parts[1]) else null
            } else null
        }.sortedByDescending { it.second }.take(60)

        val newSet = sortedList.map { "${it.first}:${it.third}" }.toSet()
        prefs.edit().putStringSet("step_history_list", newSet).apply()
    }

    fun recordStepDelta(delta: Int, isRunning: Boolean) {
        val currentToday = getTodaySteps() + delta
        setTodaySteps(currentToday)

        if (isRunning) {
            setTodayRunningSteps(getTodayRunningSteps() + delta)
        } else {
            setTodayWalkingSteps(getTodayWalkingSteps() + delta)
        }

        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY).toString()
        val jsonStr = getTodayHourlyStepsJson()
        val json = try { JSONObject(jsonStr) } catch (_: Exception) { JSONObject() }
        val currentHourSteps = json.optInt(currentHour, 0)
        json.put(currentHour, currentHourSteps + delta)
        setTodayHourlyStepsJson(json.toString())

        val newLifetime = getLifetimeSteps() + delta
        setLifetimeSteps(newLifetime)

        val currentPb = getPbSteps()
        if (currentToday > currentPb) {
            setPbSteps(currentToday)
            setPbStepsDate(getCurrentDateString())
        }
    }

    fun handleDateChangeIfNeeded(): Boolean {
        val lastDate = getLastSavedDate()
        val todayStr = getCurrentDateString()
        if (lastDate.isEmpty()) {
            setLastSavedDate(todayStr)
            return false
        }
        if (lastDate != todayStr) {
            val prevSteps = getTodaySteps()
            if (prevSteps > 0) {
                storeStepInHistory(lastDate, prevSteps)
            }

            setTodaySteps(0)
            setTodayWalkingSteps(0)
            setTodayRunningSteps(0)
            setTodayHourlyStepsJson("{}")
            setLastSavedDate(todayStr)
            checkAndPerformAutoBackup()
            return true
        }
        return false
    }

    fun getDistanceUnit(): String = prefs.getString("distance_unit", "km") ?: "km"
    fun setDistanceUnit(unit: String) = prefs.edit().putString("distance_unit", unit).apply()

    fun getDistance(steps: Int): Float {
        val km = getDistanceKm(steps)
        return if (getDistanceUnit() == "mi") km * 0.621371f else km
    }

    fun getDistanceKm(steps: Int): Float {
        return (steps * 0.705f) / 1000.0f
    }

    fun getCalories(steps: Int): Float {
        return steps * 0.042f
    }

    fun getActiveMinutes(steps: Int): Float {
        return steps / 100.0f
    }

    fun getStreak(): Int {
        val todaySteps = getTodaySteps()
        var currentStreak = if (todaySteps > 0) 1 else 0
        val history = getHistoricalSteps(60)
        if (history.isEmpty()) return currentStreak

        val isoSdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val historyMap = history.associateBy { isoSdf.format(it.date) }
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)

        while (true) {
            val targetStr = isoSdf.format(cal.time)
            val record = historyMap[targetStr]
            if (record != null && record.steps > 0) {
                currentStreak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return currentStreak
    }

    fun checkAndSaveStreakPb() {
        val currentStreak = getStreak()
        if (currentStreak > getPbStreak()) {
            setPbStreak(currentStreak)
        }
    }

    fun isAutoBackupEnabled(): Boolean = prefs.getBoolean("auto_backup_enabled", false)
    fun setAutoBackupEnabled(enabled: Boolean) = prefs.edit().putBoolean("auto_backup_enabled", enabled).apply()

    fun getAutoBackupDirectoryUri(): String = prefs.getString("auto_backup_directory_uri", "") ?: ""
    fun setAutoBackupDirectoryUri(uri: String) = prefs.edit().putString("auto_backup_directory_uri", uri).apply()

    fun getLastAutoBackupDate(): String = prefs.getString("last_auto_backup_date", "") ?: ""
    fun setLastAutoBackupDate(date: String) = prefs.edit().putString("last_auto_backup_date", date).apply()

    fun performAutoBackup(): Boolean {
        return try {
            val fileName = "path_auto_backup.json"
            val todayStr = getCurrentDateString()
            val uriString = getAutoBackupDirectoryUri()
            if (uriString.isNotEmpty()) {
                val dir = DocumentFile.fromTreeUri(context, Uri.parse(uriString))
                if (dir != null && dir.exists() && dir.canWrite()) {
                    dir.findFile(fileName)?.delete()
                    dir.listFiles().filter { it.name?.startsWith("path_auto_backup") == true && it.name != fileName }.forEach { it.delete() }
                    val docFile = dir.createFile("application/json", fileName)
                    if (docFile != null) {
                        context.contentResolver.openOutputStream(docFile.uri)?.use { outputStream ->
                            exportBackup(outputStream)
                        }
                        setLastAutoBackupDate(todayStr)
                        return true
                    }
                }
            }
            val backupDir = context.getExternalFilesDir("backups") ?: File(context.filesDir, "backups")
            if (!backupDir.exists()) {
                backupDir.mkdirs()
            }
            backupDir.listFiles { f -> f.name.startsWith("path_auto_backup") && f.name != fileName }?.forEach { it.delete() }
            val file = File(backupDir, fileName)
            FileOutputStream(file).use { outputStream ->
                exportBackup(outputStream)
            }
            setLastAutoBackupDate(todayStr)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun checkAndPerformAutoBackup() {
        if (isAutoBackupEnabled()) {
            val todayStr = getCurrentDateString()
            if (getLastAutoBackupDate() != todayStr) {
                performAutoBackup()
            }
        }
    }

    fun exportBackup(outputStream: OutputStream) {
        val json = JSONObject()
        for ((key, value) in prefs.all) {
            when (value) {
                is Set<*> -> {
                    val array = JSONArray()
                    for (item in value) {
                        array.put(item)
                    }
                    json.put(key, array)
                }
                else -> json.put(key, value)
            }
        }
        outputStream.bufferedWriter().use { writer ->
            writer.write(json.toString(2))
        }
    }

    fun importBackup(inputStream: InputStream): Boolean {
        return try {
            val jsonStr = inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(jsonStr)
            val editor = prefs.edit()
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key == "last_sensor_total") continue
                when (val value = json.get(key)) {
                    is Boolean -> editor.putBoolean(key, value)
                    is Number -> editor.putInt(key, value.toInt())
                    is String -> editor.putString(key, value)
                    is JSONArray -> {
                        val set = mutableSetOf<String>()
                        for (i in 0 until value.length()) {
                            set.add(value.getString(i))
                        }
                        editor.putStringSet(key, set)
                    }
                }
            }
            editor.putInt("last_sensor_total", -1)
            editor.apply()
            handleDateChangeIfNeeded()
            true
        } catch (e: Exception) {
            false
        }
    }
}
