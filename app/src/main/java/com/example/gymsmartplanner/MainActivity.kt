package com.example.gymsmartplanner

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush

enum class AppPrimaryTab(
    val title: String,
    val shortNavLabel: String,
    val iconEmoji: String
) {
    WORKOUT_HUB("Lịch tập & Buổi tập", "Lịch tập", "🏋️"),
    NUTRITION("Dinh dưỡng & Thực đơn", "Dinh dưỡng", "🍽️"),
    JOURNAL("Nhật ký tập & Sức khoẻ", "Nhật ký", "📊"),
    PROFILE_HUB("Hồ sơ & Cài đặt", "Cá nhân", "⚙️")
}

enum class JournalSubTab(val label: String) {
    WORKOUT_LOG("Nhật ký luyện tập"),
    HEALTH_LOG("Nhật ký sức khoẻ")
}

enum class TrainingPeriodPhase(val label: String) {
    HYPERTROPHY("Tăng cơ (Hypertrophy / Bulking)"),
    RECOMP("Siết / Tái cấu trúc (Recomp)"),
    STRENGTH_PEAKING("Tăng sức mạnh / Đỉnh điểm (Strength / Peaking)"),
    CUTTING("Siết cân / Giảm mỡ (Cutting)"),
    DELOAD("Phục hồi / Giảm tải (Deload Week)")
}

enum class BmrFormulaChoice(val label: String) {
    AUTO_BEST("Tự động theo số liệu cơ thể (LBM / Mifflin)"),
    MIFFLIN_ST_JEOR("Mifflin-St Jeor (Cân nặng, Cao, Tuổi, Giới)"),
    KATCH_MCARDLE("Katch-McArdle (Khối nạc LBM)"),
    CUNNINGHAM("Cunningham (Khối nạc LBM — VĐV / nhiều cơ)")
}

enum class HydrationAlertLevel {
    GREEN,
    YELLOW,
    RED
}

enum class ThemeModeOption(val label: String) {
    SYSTEM("Mặc định hệ thống"),
    LIGHT("Sáng"),
    DARK("Tối")
}

enum class CardioSelectionMode(val label: String) {
    TREADMILL_ONLY("Chỉ máy chạy bộ"),
    BIKE_ONLY("Chỉ máy đạp xe"),
    BOTH("Cả 2 (Máy chạy bộ + Máy đạp xe)")
}

data class HydrationFeedbackBanner(
    val level: HydrationAlertLevel,
    val title: String,
    val message: String,
    val nextTimeLabel: String
)

data class WaterScheduleSlot(
    val minutesFromMidnight: Int,
    val recommendedMl: Int,
    val note: String
)

data class MealIntakeEntry(
    val id: String = UUID.randomUUID().toString(),
    val mealName: String,
    val calories: Int,
    val proteinGrams: Int = 0,
    val carbGrams: Int = 0,
    val fatGrams: Int = 0,
    val timeLabel: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class WaterIntakeEntry(
    val id: String = UUID.randomUUID().toString(),
    val timeLabel: String,
    val amountMl: Int,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class SleepLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val dateLabel: String,
    val inBedMinutesFromMidnight: Int,
    val outOfBedMinutesFromMidnight: Int,
    val solMinutes: Int,
    val wasoMinutes: Int,
    val targetSleepHours: Double,
    val timestampMillis: Long = System.currentTimeMillis()
) {
    val tibHours: Double
        get() {
            val diff = if (outOfBedMinutesFromMidnight >= inBedMinutesFromMidnight) {
                outOfBedMinutesFromMidnight - inBedMinutesFromMidnight
            } else {
                (1440 - inBedMinutesFromMidnight) + outOfBedMinutesFromMidnight
            }
            return (diff.toDouble() / 60.0).coerceAtLeast(0.0)
        }

    val tstHours: Double
        get() = (tibHours - ((solMinutes + wasoMinutes).toDouble() / 60.0)).coerceAtLeast(0.0)

    val sleepEfficiencyPercent: Double
        get() = if (tibHours > 0.0) ((tstHours / tibHours) * 100.0).coerceIn(0.0, 100.0) else 0.0

    val sleepDebtHours: Double
        get() = targetSleepHours - tstHours
}

data class ActiveRestSession(
    val dayIndex: Int,
    val exerciseIndex: Int,
    val exerciseName: String,
    val totalSeconds: Int,
    val remainingSeconds: Int
)

data class WarmupSession(
    val remainingSeconds: Int = 300
)

data class RestFinishedAlertState(
    val exerciseName: String,
    val remainingSetsAfterDeduction: Int
)

data class CurrentBodyStatusAssessment(
    val score: Int,
    val statusTitle: String,
    val inferredPhase: FitnessPhase,
    val waistToHeightRatio: Double,
    val conclusionText: String,
    val factorsBreakdown: List<String>
)

private data class AppHighlightFeature(
    val icon: String,
    val title: String,
    val description: String
)

private data class HealthDaySnapshot(
    val year: Int,
    val dayOfYear: Int,
    val timestampMillis: Long,
    val label: String,
    val caloriesEaten: Int,
    val proteinEatenG: Int,
    val carbEatenG: Int,
    val fatEatenG: Int,
    val calorieTarget: Int,
    val proteinTargetG: Int,
    val waterDrunkMl: Int,
    val waterTargetDirectMl: Int,
    val avgSleepHours: Double?,
    val avgSleepEfficiency: Double?,
    val workoutSetsLogged: Int,
    val workoutBurnedKcal: Int,
    val healthScore: Int,
    val synergyScore: Int,
    val isHealthyDay: Boolean,
    val hasAnyRecord: Boolean
)

private data class HealthWeekBucket(
    val weekLabel: String,
    val dateRangeLabel: String,
    val startMillis: Long,
    val days: List<HealthDaySnapshot>,
    val avgScore: Int,
    val avgSynergy: Int,
    val totalCalories: Int,
    val totalWaterMl: Int,
    val avgSleepHours: Double?,
    val healthyDaysCount: Int,
    val isMet: Boolean
)

private data class HealthMonthBucket(
    val monthLabel: String,
    val weeks: List<HealthWeekBucket>,
    val healthyDaysCount: Int,
    val totalDays: Int,
    val totalCalories: Int,
    val totalWaterMl: Int,
    val avgSleepHours: Double?,
    val avgScore: Int,
    val isMet: Boolean
)

private data class HealthYearBucket(
    val year: Int,
    val yearLabel: String,
    val months: List<HealthMonthBucket>,
    val okMonthsCount: Int,
    val totalCalories: Int,
    val totalWaterMl: Int,
    val avgSleepHours: Double?,
    val avgScore: Int,
    val isMet: Boolean
)

private data class WorkoutDaySnapshot(
    val year: Int,
    val dayOfYear: Int,
    val timestampMillis: Long,
    val label: String,
    val logs: List<WorkoutHistoryLog>,
    val totalSets: Int,
    val cardioMinutes: Int,
    val cardioKcal: Int,
    val steps: Int,
    val isTrained: Boolean
)

private data class WorkoutWeekBucket(
    val weekLabel: String,
    val dateRangeLabel: String,
    val startMillis: Long,
    val days: List<WorkoutDaySnapshot>,
    val trainedDaysCount: Int,
    val totalSets: Int,
    val totalCardioMin: Int,
    val totalCardioKcal: Int,
    val totalSteps: Int,
    val isMet: Boolean
)

private data class WorkoutMonthBucket(
    val monthLabel: String,
    val weeks: List<WorkoutWeekBucket>,
    val trainedDaysCount: Int,
    val totalDays: Int,
    val totalSets: Int,
    val totalCardioMin: Int,
    val totalSteps: Int,
    val isMet: Boolean
)

private data class WorkoutYearBucket(
    val year: Int,
    val yearLabel: String,
    val months: List<WorkoutMonthBucket>,
    val okMonthsCount: Int,
    val totalSets: Int,
    val totalCardioMin: Int,
    val totalSteps: Int,
    val isMet: Boolean
)

private data class QuadStyle(
    val bg: Color,
    val border: Color,
    val text: Color,
    val label: String
)

private const val ACTION_STOP_SLEEP_TRACKING = "com.example.gymsmartplanner.ACTION_STOP_SLEEP_TRACKING"
private const val SLEEP_TRACKING_CHANNEL_ID = "sleep_tracking_live_channel"
private const val SLEEP_TRACKING_NOTIF_ID = 2026
private const val PREF_THEME_MODE = "theme_mode_option"
private const val PREF_FIRST_LAUNCH_CELEBRATION_SHOWN = "first_launch_celebration_shown"

private object SleepTrackingBridge {
    var onStopFromNotification: (() -> Unit)? = null
}

class StopSleepTrackingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == ACTION_STOP_SLEEP_TRACKING) {
            SleepTrackingBridge.onStopFromNotification?.invoke()
        }
    }
}

private fun formatMinutesOfDay(mins: Int): String {
    val normalized = ((mins % 1440) + 1440) % 1440
    val h = normalized / 60
    val m = normalized % 60
    return String.format(Locale.getDefault(), "%02d:%02d", h, m)
}

private fun currentMinutesOfDay(): Int {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

private fun circularMinutesDiff(a: Int, b: Int): Int {
    val diff = abs(((a % 1440) + 1440) % 1440 - (((b % 1440) + 1440) % 1440))
    return minOf(diff, 1440 - diff)
}

private fun mapFitnessPhaseToPeriodPhase(phase: FitnessPhase): TrainingPeriodPhase {
    return when (phase) {
        FitnessPhase.CUTTING -> TrainingPeriodPhase.CUTTING
        FitnessPhase.RECOMP -> TrainingPeriodPhase.RECOMP
        FitnessPhase.BULKING -> TrainingPeriodPhase.HYPERTROPHY
        FitnessPhase.STRENGTH -> TrainingPeriodPhase.STRENGTH_PEAKING
        FitnessPhase.DELOAD -> TrainingPeriodPhase.DELOAD
    }
}

private fun isSameDayCal(a: Calendar, b: Calendar): Boolean {
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

private fun dayCodeFromCal(cal: Calendar): String {
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> "T2"
        Calendar.TUESDAY -> "T3"
        Calendar.WEDNESDAY -> "T4"
        Calendar.THURSDAY -> "T5"
        Calendar.FRIDAY -> "T6"
        Calendar.SATURDAY -> "T7"
        else -> "CN"
    }
}

private fun removeWorkoutLogsInDay(logs: List<WorkoutHistoryLog>, targetMillis: Long): List<WorkoutHistoryLog> {
    val targetCal = Calendar.getInstance().apply { timeInMillis = targetMillis }
    val itemCal = Calendar.getInstance()
    return logs.filterNot {
        itemCal.timeInMillis = it.timestampMillis
        isSameDayCal(targetCal, itemCal)
    }
}

private fun deleteHealthForDay(
    targetMillis: Long,
    mealList: MutableList<MealIntakeEntry>,
    waterList: MutableList<WaterIntakeEntry>,
    sleepList: MutableList<SleepLogEntry>
) {
    val targetCal = Calendar.getInstance().apply { timeInMillis = targetMillis }
    val c = Calendar.getInstance()
    mealList.removeAll { c.timeInMillis = it.timestampMillis; isSameDayCal(targetCal, c) }
    waterList.removeAll { c.timeInMillis = it.timestampMillis; isSameDayCal(targetCal, c) }
    sleepList.removeAll { c.timeInMillis = it.timestampMillis; isSameDayCal(targetCal, c) }
}

private fun replaceHealthForDay(
    targetMillis: Long,
    mealList: MutableList<MealIntakeEntry>,
    waterList: MutableList<WaterIntakeEntry>,
    sleepList: MutableList<SleepLogEntry>,
    newMeals: List<MealIntakeEntry>,
    newWaters: List<WaterIntakeEntry>,
    newSleeps: List<SleepLogEntry>
) {
    deleteHealthForDay(targetMillis, mealList, waterList, sleepList)
    mealList.addAll(0, newMeals)
    waterList.addAll(0, newWaters)
    sleepList.addAll(0, newSleeps)
}

private fun deleteHealthForRange(
    startMillis: Long,
    endMillis: Long,
    mealList: MutableList<MealIntakeEntry>,
    waterList: MutableList<WaterIntakeEntry>,
    sleepList: MutableList<SleepLogEntry>
) {
    mealList.removeAll { it.timestampMillis in startMillis..endMillis }
    waterList.removeAll { it.timestampMillis in startMillis..endMillis }
    sleepList.removeAll { it.timestampMillis in startMillis..endMillis }
}

private fun saveAllHealthRecords(
    context: Context,
    meals: List<MealIntakeEntry>,
    waters: List<WaterIntakeEntry>,
    sleeps: List<SleepLogEntry>
) {
    runCatching {
        val root = JSONObject()
        val mArr = JSONArray()
        meals.forEach { m ->
            mArr.put(JSONObject().apply {
                put("id", m.id)
                put("mealName", m.mealName)
                put("calories", m.calories)
                put("proteinGrams", m.proteinGrams)
                put("carbGrams", m.carbGrams)
                put("fatGrams", m.fatGrams)
                put("timeLabel", m.timeLabel)
                put("timestampMillis", m.timestampMillis)
            })
        }
        val wArr = JSONArray()
        waters.forEach { w ->
            wArr.put(JSONObject().apply {
                put("id", w.id)
                put("timeLabel", w.timeLabel)
                put("amountMl", w.amountMl)
                put("timestampMillis", w.timestampMillis)
            })
        }
        val sArr = JSONArray()
        sleeps.forEach { s ->
            sArr.put(JSONObject().apply {
                put("id", s.id)
                put("dateLabel", s.dateLabel)
                put("inBedMinutesFromMidnight", s.inBedMinutesFromMidnight)
                put("outOfBedMinutesFromMidnight", s.outOfBedMinutesFromMidnight)
                put("solMinutes", s.solMinutes)
                put("wasoMinutes", s.wasoMinutes)
                put("targetSleepHours", s.targetSleepHours)
                put("timestampMillis", s.timestampMillis)
            })
        }
        root.put("meals", mArr)
        root.put("waters", wArr)
        root.put("sleeps", sArr)
        FitnessStorage.saveHealthJsonRaw(context, root.toString())
    }
}

private fun loadAllHealthRecords(
    context: Context
): Triple<List<MealIntakeEntry>, List<WaterIntakeEntry>, List<SleepLogEntry>> {
    val raw = FitnessStorage.loadHealthJsonRaw(context) ?: return Triple(emptyList(), emptyList(), emptyList())
    return runCatching {
        val root = JSONObject(raw)
        val meals = mutableListOf<MealIntakeEntry>()
        val mArr = root.optJSONArray("meals") ?: JSONArray()
        for (i in 0 until mArr.length()) {
            val o = mArr.getJSONObject(i)
            meals.add(
                MealIntakeEntry(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    mealName = o.optString("mealName", "Bữa ăn"),
                    calories = o.optInt("calories", 0),
                    proteinGrams = o.optInt("proteinGrams", 0),
                    carbGrams = o.optInt("carbGrams", 0),
                    fatGrams = o.optInt("fatGrams", 0),
                    timeLabel = o.optString("timeLabel", "12:00"),
                    timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis())
                )
            )
        }
        val waters = mutableListOf<WaterIntakeEntry>()
        val wArr = root.optJSONArray("waters") ?: JSONArray()
        for (i in 0 until wArr.length()) {
            val o = wArr.getJSONObject(i)
            waters.add(
                WaterIntakeEntry(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    timeLabel = o.optString("timeLabel", "08:00"),
                    amountMl = o.optInt("amountMl", 250),
                    timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis())
                )
            )
        }
        val sleeps = mutableListOf<SleepLogEntry>()
        val sArr = root.optJSONArray("sleeps") ?: JSONArray()
        for (i in 0 until sArr.length()) {
            val o = sArr.getJSONObject(i)
            sleeps.add(
                SleepLogEntry(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    dateLabel = o.optString("dateLabel", "Giấc ngủ"),
                    inBedMinutesFromMidnight = o.optInt("inBedMinutesFromMidnight", 22 * 60 + 30),
                    outOfBedMinutesFromMidnight = o.optInt("outOfBedMinutesFromMidnight", 6 * 60 + 30),
                    solMinutes = o.optInt("solMinutes", 15),
                    wasoMinutes = o.optInt("wasoMinutes", 10),
                    targetSleepHours = o.optDouble("targetSleepHours", 8.0),
                    timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis())
                )
            )
        }
        Triple(
            meals.sortedByDescending { it.timestampMillis },
            waters.sortedByDescending { it.timestampMillis },
            sleeps.sortedByDescending { it.timestampMillis }
        )
    }.getOrDefault(Triple(emptyList(), emptyList(), emptyList()))
}

/**
•	Tính khối lượng nạc (Lean Body Mass - LBM) tự động từ cân nặng và tỷ lệ mỡ (BFP).
 */
private fun calculateLbmKg(
    profile: UserProfile,
    manualBfp: Double?,
    defaultBfp: Double
): Double {
    val weightKg = profile.weightKg.toDouble().coerceAtLeast(35.0)
    val effBfp = (manualBfp ?: defaultBfp).coerceIn(4.0, 60.0)
    return (weightKg * (1.0 - (effBfp / 100.0))).coerceIn(25.0, weightKg)
}

/**
•	Tính BMR tự động dựa trên thông số cơ thể của người dùng:
•	- Mifflin-St Jeor: chuẩn lâm sàng phổ biến nhất khi dùng cân nặng, chiều cao, tuổi, giới tính.
•	- Katch-McArdle: BMR = 370 + 21.6 * LBM (tối ưu khi có tỷ lệ mỡ cơ thể BFP).
•	- Cunningham: BMR = 500 + 22.0 * LBM (phù hợp người tập kháng lực lâu năm / khối cơ lớn).
•	- AUTO_BEST: tự chọn công thức phù hợp nhất theo dữ liệu hiện có của người dùng.
 */
private fun calculateBmrKcal(
    profile: UserProfile,
    formula: BmrFormulaChoice,
    manualBfp: Double?,
    defaultBfp: Double
): Double {
    val weightKg = profile.weightKg.toDouble().coerceAtLeast(35.0)
    val heightCm = profile.heightCm.toDouble().coerceAtLeast(100.0)
    val ageYears = profile.age.toDouble().coerceAtLeast(10.0)
    val lbmKg = calculateLbmKg(profile, manualBfp, defaultBfp)

    val mifflin = if (profile.gender == Gender.MALE) {
        (10.0 * weightKg) + (6.25 * heightCm) - (5.0 * ageYears) + 5.0
    } else {
        (10.0 * weightKg) + (6.25 * heightCm) - (5.0 * ageYears) - 161.0
    }
    val katch = 370.0 + (21.6 * lbmKg)
    val cunningham = 500.0 + (22.0 * lbmKg)

    return when (formula) {
        BmrFormulaChoice.MIFFLIN_ST_JEOR -> mifflin
        BmrFormulaChoice.KATCH_MCARDLE -> katch
        BmrFormulaChoice.CUNNINGHAM -> cunningham
        BmrFormulaChoice.AUTO_BEST -> {
            val effBfp = manualBfp ?: defaultBfp
            val isBfpReasonable = effBfp in 6.0..42.0
            if (isBfpReasonable && manualBfp != null) {
                if (profile.experience == ExperienceLevel.ADVANCED) cunningham else katch
            } else {
                mifflin
            }
        }
    }
}

private fun calculateTargetCaloriesForDay(
    profile: UserProfile,
    dayPlan: DayPlan,
    periodPhase: TrainingPeriodPhase,
    bmrFormula: BmrFormulaChoice,
    manualBfp: Double?,
    defaultBfp: Double,
    palBase: Double,
    workoutDurationMinutes: Int,
    loggedWorkoutKcal: Int = 0
): Int {
    val isRest = dayPlan.isRestDay || dayPlan.exercises.isEmpty()
    val weightKg = profile.weightKg.toDouble()
    val bmr = calculateBmrKcal(profile, bmrFormula, manualBfp, defaultBfp)
    val totalSets = dayPlan.exercises.sumOf { it.sets }

    val plannedWorkoutKcal = if (isRest) {
        0.0
    } else {
        val hours = workoutDurationMinutes.toDouble() / 60.0
        (3.5 * weightKg * hours) + (totalSets.toDouble() * 5.0)
    }
    val effectiveWorkoutKcal = max(plannedWorkoutKcal, loggedWorkoutKcal.toDouble()).coerceAtMost(800.0)
    val occEnergyFactor = FitnessEngine.resolveOccupation(profile).energyFactor

    val tdee = (bmr * palBase * occEnergyFactor) + effectiveWorkoutKcal
    val rawTarget = when (periodPhase) {
        TrainingPeriodPhase.HYPERTROPHY -> tdee + 300.0
        TrainingPeriodPhase.STRENGTH_PEAKING -> tdee + 100.0
        TrainingPeriodPhase.RECOMP -> tdee - 100.0
        TrainingPeriodPhase.CUTTING -> max(bmr * 1.10, tdee - 400.0)
        TrainingPeriodPhase.DELOAD -> tdee
    }
    return rawTarget.roundToInt().coerceAtLeast(1100)
}

private fun calculateDirectWaterTargetMl(
    profile: UserProfile,
    dayPlan: DayPlan,
    periodPhase: TrainingPeriodPhase,
    workoutDurationMinutes: Int,
    hotHumidClimate: Boolean,
    loggedCardioMinutes: Int = 0
): Int {
    val isRest = dayPlan.isRestDay || dayPlan.exercises.isEmpty()
    val effMin = (if (isRest) 0 else workoutDurationMinutes) + loggedCardioMinutes
    val baseWater = profile.weightKg.toDouble() * 35.0
    val workoutWater = (effMin.toDouble() / 30.0) * 350.0
    val climateWater = if (hotHumidClimate) 400.0 else 0.0
    val phaseAdj = if (periodPhase == TrainingPeriodPhase.CUTTING) 200.0 else 0.0
    val totalWater = (baseWater + workoutWater + climateWater + phaseAdj).roundToInt()
    return (totalWater.toDouble() * 0.80).roundToInt().coerceAtLeast(500)
}

private fun calculateRecommendedMacros(
    profile: UserProfile,
    effectiveBfp: Double,
    periodPhase: TrainingPeriodPhase,
    targetCaloriesInt: Int
): Triple<Int, Int, Int> {
    val weightKg = profile.weightKg.toDouble()
    val lbmKg = (weightKg * (1.0 - (effectiveBfp / 100.0))).coerceIn(25.0, weightKg)
    val targetCalories = targetCaloriesInt.toDouble()

    var proteinGrams = when (periodPhase) {
        TrainingPeriodPhase.CUTTING -> (lbmKg * 2.4).roundToInt()
        TrainingPeriodPhase.RECOMP -> (lbmKg * 2.2).roundToInt()
        TrainingPeriodPhase.STRENGTH_PEAKING -> (weightKg * 2.0).roundToInt()
        TrainingPeriodPhase.HYPERTROPHY -> (weightKg * 1.9).roundToInt()
        TrainingPeriodPhase.DELOAD -> (weightKg * 1.8).roundToInt()
    }
    // Đảm bảo protein không chiếm quá 55% tổng calo để chừa chỗ cho Carb & Fat
    val maxProteinByCal = ((targetCalories * 0.55) / 4.0).roundToInt().coerceAtLeast(40)
    if (proteinGrams > maxProteinByCal) {
        proteinGrams = maxProteinByCal
    }

    var fatGrams = when (periodPhase) {
        TrainingPeriodPhase.CUTTING -> max((weightKg * 0.65).roundToInt(), ((targetCalories * 0.20) / 9.0).roundToInt())
        TrainingPeriodPhase.RECOMP -> max((weightKg * 0.75).roundToInt(), ((targetCalories * 0.22) / 9.0).roundToInt())
        TrainingPeriodPhase.STRENGTH_PEAKING -> ((targetCalories * 0.26) / 9.0).roundToInt()
        TrainingPeriodPhase.HYPERTROPHY -> ((targetCalories * 0.25) / 9.0).roundToInt()
        TrainingPeriodPhase.DELOAD -> ((targetCalories * 0.25) / 9.0).roundToInt()
    }

    var remainingForCarbCal = targetCalories - (proteinGrams * 4.0) - (fatGrams * 9.0)
    if (remainingForCarbCal < 120.0) {
        // Giảm nhẹ Fat về mức tối thiểu an toàn (~0.55g/kg) để bù Carb tránh hụt calo
        val minSafeFat = max(25, (weightKg * 0.55).roundToInt())
        fatGrams = minOf(fatGrams, minSafeFat)
        remainingForCarbCal = max(80.0, targetCalories - (proteinGrams * 4.0) - (fatGrams * 9.0))
    }

    val carbGrams = max(20, (remainingForCarbCal / 4.0).roundToInt())
    return Triple(proteinGrams, carbGrams, fatGrams)
}

private fun scoreCalorieAdherence(eaten: Int, target: Int): Double {
    if (eaten <= 0 || target <= 0) return 0.0
    val ratio = eaten.toDouble() / target.toDouble()
    return when {
        ratio in 0.88..1.12 -> 100.0
        ratio in 0.75..1.25 -> 75.0
        ratio in 0.50..1.40 -> 50.0
        else -> 25.0
    }
}

private fun scoreHydrationAdherence(drunkMl: Int, targetDirectMl: Int): Double {
    if (drunkMl <= 0 || targetDirectMl <= 0) return 0.0
    val ratio = drunkMl.toDouble() / targetDirectMl.toDouble()
    return when {
        ratio >= 0.90 -> 100.0
        ratio >= 0.70 -> 75.0
        ratio >= 0.45 -> 45.0
        else -> 20.0
    }
}

private fun scoreSleepAdherence(avgSleepHours: Double?, avgEfficiency: Double?, targetHours: Double): Double {
    if (avgSleepHours == null) return 50.0
    val hourScore = when {
        avgSleepHours >= targetHours - 0.5 && avgSleepHours <= targetHours + 1.5 -> 100.0
        avgSleepHours >= 6.5 -> 75.0
        avgSleepHours >= 5.5 -> 50.0
        else -> 20.0
    }
    val effScore = when {
        avgEfficiency == null -> 80.0
        avgEfficiency >= 85.0 -> 100.0
        avgEfficiency >= 75.0 -> 75.0
        else -> 45.0
    }
    return (0.70 * hourScore) + (0.30 * effScore)
}

private fun calculateWorkoutHealthSynergyScore(
    calScore: Double,
    waterScore: Double,
    sleepScore: Double,
    workoutSetsLogged: Int,
    workoutBurnedKcal: Int,
    proteinEatenG: Int,
    proteinTargetG: Int
): Int {
    val hasWorkout = workoutSetsLogged > 0 || workoutBurnedKcal > 0
    val proteinRatio = if (proteinTargetG > 0 && proteinEatenG > 0) {
        (proteinEatenG.toDouble() / proteinTargetG.toDouble()).coerceIn(0.0, 1.2)
    } else if (calScore > 0) {
        (calScore / 100.0).coerceIn(0.0, 1.0)
    } else {
        0.0
    }
    val proteinScore = (proteinRatio * 100.0).coerceIn(0.0, 100.0)
    val baseRecovery = (0.30 * calScore) + (0.20 * proteinScore) + (0.25 * waterScore) + (0.25 * sleepScore)

    return if (!hasWorkout) {
        baseRecovery.roundToInt().coerceIn(0, 100)
    } else {
        val underfuelPenalty = if (calScore < 50.0 || waterScore < 45.0) 15.0 else 0.0
        val synergyBonus = if (calScore >= 75.0 && waterScore >= 75.0 && sleepScore >= 70.0) 8.0 else 0.0
        (baseRecovery + synergyBonus - underfuelPenalty).roundToInt().coerceIn(0, 100)
    }
}

private fun calculateAcsmIntraWorkoutWaterMl(
    profile: UserProfile,
    bodyFatPercent: Double,
    periodPhase: TrainingPeriodPhase,
    workoutDurationMinutes: Int,
    calibratedSweatRateMlPerHour: Double?
): Int {
    val hours = (workoutDurationMinutes.toDouble() / 60.0).coerceAtLeast(0.0)
    if (hours <= 0.0) return 0

    if (calibratedSweatRateMlPerHour != null && calibratedSweatRateMlPerHour > 0.0) {
        val rawCalibrated = calibratedSweatRateMlPerHour * hours
        val capMl = (hours * 4.0) * 250.0
        return rawCalibrated.coerceAtMost(capMl).roundToInt()
    }

    val baseSweatRate = 10.0
    val kGender = if (profile.gender == Gender.MALE) 1.00 else 0.82
    val kBody = if (profile.gender == Gender.MALE) {
        when {
            bodyFatPercent < 15.0 -> 1.10
            bodyFatPercent <= 22.0 -> 1.00
            else -> 0.90
        }
    } else {
        when {
            bodyFatPercent < 22.0 -> 1.10
            bodyFatPercent <= 30.0 -> 1.00
            else -> 0.90
        }
    }
    val kPhase = when (periodPhase) {
        TrainingPeriodPhase.HYPERTROPHY -> 1.12
        TrainingPeriodPhase.CUTTING -> 1.18
        TrainingPeriodPhase.RECOMP -> 1.05
        TrainingPeriodPhase.STRENGTH_PEAKING -> 0.92
        TrainingPeriodPhase.DELOAD -> 0.78
    }
    val kStatus = when (profile.experience) {
        ExperienceLevel.NEVER_TRAINED -> 0.85
        ExperienceLevel.BEGINNER -> 0.90
        ExperienceLevel.INTERMEDIATE -> 1.00
        ExperienceLevel.ADVANCED -> 1.15
    }

    val rawWaterMl = profile.weightKg.toDouble() * baseSweatRate * kGender * kBody * kPhase * kStatus * hours
    val maxCapMl = (hours * 4.0) * 250.0
    return rawWaterMl.coerceAtMost(maxCapMl).roundToInt()
}

private fun buildDailyWaterSchedule(
    wakeMinutes: Int,
    targetSleepHours: Double,
    directWaterMl: Int,
    workoutStartMinutes: Int,
    workoutDurationMinutes: Int,
    isRestDay: Boolean
): List<WaterScheduleSlot> {
    val sleepMins = (targetSleepHours * 60.0).roundToInt()
    val targetBedtime = ((wakeMinutes - sleepMins - 15) % 1440 + 1440) % 1440
    val stopWaterMins = ((targetBedtime - 60) % 1440 + 1440) % 1440

    val activeSpan = if (stopWaterMins >= wakeMinutes) {
        stopWaterMins - wakeMinutes
    } else {
        (1440 - wakeMinutes) + stopWaterMins
    }.coerceAtLeast(120)

    val stepMinutes = if (!isRestDay && workoutDurationMinutes >= 60) 60 else 90
    val times = mutableListOf<Int>()
    var cursor = 0
    while (cursor <= activeSpan) {
        times.add((wakeMinutes + cursor) % 1440)
        cursor += stepMinutes
    }
    if (!isRestDay) {
        val preWorkoutTime = ((workoutStartMinutes - 60) % 1440 + 1440) % 1440
        val postWorkoutTime = ((workoutStartMinutes + workoutDurationMinutes + 15) % 1440 + 1440) % 1440
        if (times.none { circularMinutesDiff(it, preWorkoutTime) < 25 }) {
            times.add(preWorkoutTime)
        }
        if (times.none { circularMinutesDiff(it, postWorkoutTime) < 25 }) {
            times.add(postWorkoutTime)
        }
    }

    val sortedTimes = times.distinct().sortedBy { t ->
        if (t >= wakeMinutes) t - wakeMinutes else (1440 - wakeMinutes) + t
    }
    if (sortedTimes.isEmpty()) {
        return listOf(WaterScheduleSlot(wakeMinutes, directWaterMl.coerceAtLeast(200), "Bắt đầu ngày mới"))
    }

    val perSlotMl = (directWaterMl.toDouble() / sortedTimes.size.toDouble()).roundToInt().coerceAtLeast(150)
    val workoutEndMinutes = (workoutStartMinutes + workoutDurationMinutes) % 1440

    return sortedTimes.mapIndexed { index, timeMin ->
        val note = when {
            index == 0 -> "Khi vừa thức dậy (bù nước sau giấc ngủ đêm)"
            !isRestDay && circularMinutesDiff(timeMin, workoutStartMinutes) <= 75 -> "Chuẩn bị trước buổi tập"
            !isRestDay && circularMinutesDiff(timeMin, workoutEndMinutes) <= 45 -> "Bù nước sau buổi tập"
            index == sortedTimes.lastIndex -> "Mốc cuối trước khi ngừng uống nước 60p trước ngủ"
            else -> "Duy trì hydrat hóa đều đặn trong ngày"
        }
        WaterScheduleSlot(
            minutesFromMidnight = timeMin,
            recommendedMl = perSlotMl,
            note = note
        )
    }
}
private fun applyProfileChangeWithAutoCircumferences(
    current: UserProfile,
    updated: UserProfile
): UserProfile {
    val normalizedUpdated = updated.normalized()
    val bodyInputsChanged =
        current.gender != normalizedUpdated.gender ||
                current.age != normalizedUpdated.age ||
                current.heightCm != normalizedUpdated.heightCm ||
                current.weightKg != normalizedUpdated.weightKg

    return if (bodyInputsChanged && !normalizedUpdated.customMeasurementsExplicitlySet) {
        val est = FitnessEngine.estimateCircumferences(normalizedUpdated)
        normalizedUpdated.copy(
            neckCm = est.neckCm,
            waistCm = est.waistCm,
            hipCm = est.hipCm
        )
    } else {
        normalizedUpdated
    }
}
private fun evaluateCurrentBodyStatus(
    profile: UserProfile,
    metrics: BodyMetricsResult
): CurrentBodyStatusAssessment {
    val wthr = profile.waistCm.toDouble() / (profile.heightCm.coerceAtLeast(100)).toDouble()
    val bfp = metrics.bodyFatPercent
    val bmi = metrics.bmi

    val isMale = profile.gender == Gender.MALE
    val highFatThreshold = if (isMale) 24.0 else 31.0
    val moderateHighFatThreshold = if (isMale) 18.0 else 25.0
    val leanThreshold = if (isMale) 12.0 else 19.0
    val highBmiThreshold = 23.0 // Chuẩn châu Á

    var score = 100.0
    if (bfp > highFatThreshold) {
        score -= ((bfp - highFatThreshold) * 2.0).coerceAtMost(30.0)
    } else if (bfp > moderateHighFatThreshold) {
        score -= ((bfp - moderateHighFatThreshold) * 1.2).coerceAtMost(12.0)
    }

    if (wthr >= 0.60) {
        score -= 22.0
    } else if (wthr >= 0.50) {
        score -= ((wthr - 0.50) * 110.0).coerceAtMost(14.0)
    }

    if (bmi < 18.5) {
        score -= ((18.5 - bmi) * 5.0).coerceAtMost(18.0)
    } else if (bmi > highBmiThreshold) {
        score -= ((bmi - highBmiThreshold) * 4.5).coerceAtMost(20.0)
    }

    when (profile.experience) {
        ExperienceLevel.ADVANCED -> score += 3.0
        ExperienceLevel.INTERMEDIATE -> score += 1.5
        ExperienceLevel.BEGINNER -> score += 0.0
        ExperienceLevel.NEVER_TRAINED -> score -= 2.0
    }

    val finalScore = score.roundToInt().coerceIn(0, 100)

    val bfpStr = String.format(Locale.getDefault(), "%.1f", bfp)
    val wthrStr = String.format(Locale.getDefault(), "%.2f", wthr)
    val bmiStr = String.format(Locale.getDefault(), "%.1f", bmi)

    val highIssues = buildList {
        if (bfp >= highFatThreshold) add("mỡ cơ thể ($bfpStr%)")
        if (wthr >= 0.50) add("tỷ lệ Eo/Cao ($wthrStr)")
        if (bmi >= highBmiThreshold) add("BMI ($bmiStr)")
    }

    val (statusTitle, inferredPhase, conclusionText) = when {
        // Trường hợp nhẹ cân (BMI < 20.0) nhưng mỡ tương đối cao (Skinny Fat) -> ưu tiên Recomp
        bmi < 20.0 && bfp > moderateHighFatThreshold -> Triple(
            "Thể trạng nhẹ cân nhưng tích mỡ (Skinny Fat — Nên tái cấu trúc)",
            FitnessPhase.RECOMP,
            "BMI ($bmiStr) ở mức gầy/nhẹ cân nhưng mỡ cơ thể ($bfpStr%) cao hơn mức săn chắc do khối cơ còn mỏng. Hệ thống ưu tiên giai đoạn Siết / Tái cấu trúc (Recomp) kết hợp tập kháng lực để tăng cơ, giảm mỡ mà không làm sụt cân quá mức."
        )
        // Thừa cân / béo phì rõ ràng (BMI >= 23.0 hoặc BFP cao kèm BMI >= 20.0 hoặc WtHR >= 0.58)
        bmi >= highBmiThreshold || wthr >= 0.58 || (bfp >= highFatThreshold && bmi >= 20.0) -> {
            val issueText = if (highIssues.isNotEmpty()) highIssues.joinToString(", ") else "chỉ số mỡ cơ thể"
            Triple(
                "Thể trạng tích mỡ cao (Cần ưu tiên giảm mỡ)",
                FitnessPhase.CUTTING,
                "Các chỉ số $issueText đang ở mức cao. Hệ thống kết luận thể trạng hiện tại phù hợp nhất với giai đoạn Giảm mỡ (Cutting) để cải thiện chuyển hóa và độ nét cơ thể."
            )
        }
        // Thiếu cân / gầy và mỡ không cao -> ưu tiên Bulking
        bmi < 18.5 || (bfp < leanThreshold && bmi < 20.5) -> Triple(
            "Thể trạng gầy / Khối lượng cơ còn mỏng",
            FitnessPhase.BULKING,
            "BMI ($bmiStr) hoặc khối cơ hiện tại đang thấp. Hệ thống kết luận thể trạng hiện tại cần giai đoạn Tăng cơ (Bulking) có kiểm soát năng lượng để tăng cân nạc và sức mạnh."
        )
        // Mỡ hơi nhỉnh nhẹ (mức trung bình) hoặc WtHR >= 0.50 -> Recomp
        bfp > moderateHighFatThreshold || wthr >= 0.50 -> {
            val issueText = if (highIssues.isNotEmpty()) highIssues.joinToString(", ") else "mỡ cơ thể"
            Triple(
                "Thể trạng trung bình — Có xu hướng tích mỡ nhẹ",
                FitnessPhase.RECOMP,
                "Chỉ số $issueText nhỉnh nhẹ trên mức tối ưu. Hệ thống kết luận giai đoạn hiện tại phù hợp để Siết / Tái cấu trúc (Recomp) nhằm giảm mỡ và tăng cơ song song."
            )
        }
        else -> Triple(
            "Thể trạng cân đối & Săn chắc",
            if (profile.experience == ExperienceLevel.ADVANCED) FitnessPhase.STRENGTH else FitnessPhase.BULKING,
            "Mỡ cơ thể ($bfpStr%), WtHR ($wthrStr) và BMI ($bmiStr) đều cân bằng tốt. Thể trạng hiện tại sẵn sàng cho chu kỳ phát triển hiệu suất và khối cơ ổn định."
        )
    }

    val breakdown = listOf(
        String.format(Locale.getDefault(), "BMI: %.1f (Chiều cao %d cm, Cân nặng %d kg)", bmi, profile.heightCm, profile.weightKg),
        String.format(Locale.getDefault(), "Mỡ cơ thể (Navy BFP): %.1f%% • Eo/Cao (WtHR): %.2f (Eo %d cm)", bfp, wthr, profile.waistCm),
        "Trình độ: ${profile.experience.label} • Chấn thương: ${profile.injury.label}"
    )

    return CurrentBodyStatusAssessment(
        score = finalScore,
        statusTitle = statusTitle,
        inferredPhase = inferredPhase,
        waistToHeightRatio = wthr,
        conclusionText = conclusionText,
        factorsBreakdown = breakdown
    )
}

private fun ensureSleepTrackingChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            SLEEP_TRACKING_CHANNEL_ID,
            "Theo dõi giấc ngủ trực tiếp",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Hiển thị trạng thái đang theo dõi giấc ngủ trên màn hình khóa"
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }
}

@SuppressLint("MissingPermission")
private fun showSleepTrackingLockScreenNotification(
    context: Context,
    startTimeLabel: String
) {
    ensureSleepTrackingChannel(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    val openAppIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val openPendingIntent = PendingIntent.getActivity(
        context,
        10,
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val stopIntent = Intent(context, StopSleepTrackingReceiver::class.java).apply {
        action = ACTION_STOP_SLEEP_TRACKING
    }
    val stopPendingIntent = PendingIntent.getBroadcast(
        context,
        11,
        stopIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Notification.Builder(context, SLEEP_TRACKING_CHANNEL_ID)
    } else {
        @Suppress("DEPRECATION")
        Notification.Builder(context)
    }

    val notification = builder
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle("Đang bật chế độ theo dõi giấc ngủ")
        .setContentText("Bắt đầu lúc $startTimeLabel • Chạm để mở ứng dụng")
        .setContentIntent(openPendingIntent)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setVisibility(Notification.VISIBILITY_PUBLIC)
        .addAction(
            Notification.Action.Builder(
                null,
                "Dừng theo dõi",
                stopPendingIntent
            ).build()
        )
        .build()

    val canPost = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
    if (canPost) {
        nm.notify(SLEEP_TRACKING_NOTIF_ID, notification)
    }
}

private fun cancelSleepTrackingLockScreenNotification(context: Context) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.cancel(SLEEP_TRACKING_NOTIF_ID)
}

private object AppThemeController {
    val mode = mutableStateOf(ThemeModeOption.DARK)
}

private fun loadSavedThemeMode(context: Context): ThemeModeOption {
    val prefs = context.getSharedPreferences("gym_smart_planner_prefs", Context.MODE_PRIVATE)
    val raw = prefs.getString(PREF_THEME_MODE, ThemeModeOption.DARK.name)
    return runCatching { ThemeModeOption.valueOf(raw ?: ThemeModeOption.DARK.name) }
        .getOrDefault(ThemeModeOption.DARK)
}

private fun saveThemeMode(context: Context, mode: ThemeModeOption) {
    val prefs = context.getSharedPreferences("gym_smart_planner_prefs", Context.MODE_PRIVATE)
    prefs.edit().putString(PREF_THEME_MODE, mode.name).apply()
}

private fun hasShownFirstLaunchCelebration(context: Context): Boolean {
    val prefs = context.getSharedPreferences("gym_smart_planner_prefs", Context.MODE_PRIVATE)
    return prefs.getBoolean(PREF_FIRST_LAUNCH_CELEBRATION_SHOWN, false)
}

private fun markFirstLaunchCelebrationShown(context: Context) {
    val prefs = context.getSharedPreferences("gym_smart_planner_prefs", Context.MODE_PRIVATE)
    prefs.edit().putBoolean(PREF_FIRST_LAUNCH_CELEBRATION_SHOWN, true).apply()
}

private class SleepSessionController(
    private val context: Context,
    private val sleepLogs: SnapshotStateList<SleepLogEntry>,
    private val getTargetSleepHours: () -> Double,
    private val onPersist: () -> Unit,
    private val onStopAlarm: () -> Unit
) {
    var customBedtimeMinutes by mutableIntStateOf(0)
    var hasCustomBedtime by mutableStateOf(false)
    var isLiveTracking by mutableStateOf(false)
    var isAodDimmed by mutableStateOf(false)
    var liveStartMin by mutableIntStateOf(0)
    var liveStartMillis by mutableLongStateOf(0L)
    var liveWakeEvents by mutableIntStateOf(0)

    fun startSession(
        nowMinutes: Int,
        onHideAlert: () -> Unit,
        onTouchActivity: (Long) -> Unit
    ) {
        onStopAlarm()
        onHideAlert()
        val nowMs = System.currentTimeMillis()
        liveStartMin = nowMinutes
        liveStartMillis = nowMs
        onTouchActivity(nowMs)
        liveWakeEvents = 0
        isAodDimmed = false
        isLiveTracking = true
        showSleepTrackingLockScreenNotification(context, formatMinutesOfDay(nowMinutes))
    }

    fun stopAndSaveSession(endMinutes: Int) {
        val wakeCount = liveWakeEvents
        isLiveTracking = false
        isAodDimmed = false
        cancelSleepTrackingLockScreenNotification(context)
        val wasoEst = (wakeCount * 12).coerceAtMost(120)
        sleepLogs.add(
            0,
            SleepLogEntry(
                dateLabel = "Theo dõi trực tiếp #${sleepLogs.size + 1}",
                inBedMinutesFromMidnight = liveStartMin,
                outOfBedMinutesFromMidnight = endMinutes,
                solMinutes = 12,
                wasoMinutes = wasoEst,
                targetSleepHours = getTargetSleepHours(),
                timestampMillis = System.currentTimeMillis()
            )
        )
        onPersist()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        setContent {
            val currentMode = AppThemeController.mode.value
            val isDarkTheme = when (currentMode) {
                ThemeModeOption.SYSTEM -> isSystemInDarkTheme()
                ThemeModeOption.LIGHT -> false
                ThemeModeOption.DARK -> true
            }
            MaterialTheme(
                colorScheme = if (isDarkTheme) darkColorScheme() else lightColorScheme()
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    GymPlannerRoot()
                }
            }
        }
    }

    /**
    •	Màn hình chờ chào mừng luôn hiển thị khi mở / load app.
     */
    @Composable
    fun AppSplashWelcomeScreen(
        onContinue: () -> Unit
    ) {
        val infinite = rememberInfiniteTransition(label = "splashFloat")
        val floatY by infinite.animateFloat(
            initialValue = -5f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "splashFloatY"
        )

        var targetProgress by remember { mutableFloatStateOf(0f) }
        var hasTriggeredContinue by remember { mutableStateOf(false) }

        val smoothProgress by animateFloatAsState(
            targetValue = targetProgress.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
            label = "honestSplashBar"
        )

        val currentApp by rememberUpdatedState(onContinue)

        LaunchedEffect(Unit) {
            targetProgress = 0.35f
            delay(320)
            targetProgress = 0.72f
            delay(360)
            targetProgress = 1f
            delay(450)
            if (!hasTriggeredContinue) {
                hasTriggeredContinue = true
                currentApp()
            }
        }

        val colorScheme = MaterialTheme.colorScheme
        val pctText = "${(smoothProgress * 100).roundToInt().coerceIn(0, 100)}%"
        val stageLabel = when {
            smoothProgress < 0.4f -> "Đang khởi tạo hồ sơ..."
            smoothProgress < 0.85f -> "Đang đồng bộ lịch tập & dinh dưỡng..."
            else -> "Đã sẵn sàng • $pctText"
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colorScheme.background,
                            colorScheme.surface,
                            colorScheme.primaryContainer.copy(alpha = 0.26f),
                            colorScheme.background
                        )
                    )
                )
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.offset(y = floatY.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .clip(RoundedCornerShape(30.dp))
                            .background(colorScheme.primary.copy(alpha = 0.22f))
                    )
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colorScheme.primaryContainer,
                        tonalElevation = 6.dp,
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.size(90.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            // Giữ nguyên Image / Icon cử tạ hiện tại của bạn tại đây
                            Text(
                                text = "🏋️",
                                fontSize = 38.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Chào mừng đến với",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colorScheme.onBackground.copy(alpha = 0.85f)
                )

                Text(
                    text = "GymSmartPlanner",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.primary
                )

                Text(
                    text = "Đang tải dữ liệu cá nhân, lịch tập & chỉ số dinh dưỡng...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onBackground.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(0.84f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(colorScheme.onBackground.copy(alpha = 0.14f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(smoothProgress)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            colorScheme.primary,
                                            colorScheme.tertiary.copy(alpha = 0.95f)
                                        )
                                    )
                                )
                        )
                    }

                    Text(
                        text = if (smoothProgress >= 0.995f) "Hoàn tất • 100%" else "$stageLabel • $pctText",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onBackground.copy(alpha = 0.68f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    onClick = {
                        if (!hasTriggeredContinue) {
                            hasTriggeredContinue = true
                            currentApp()
                        }
                    },
                    shape = CircleShape,
                    color = colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.42f))
                ) {
                    Text(
                        text = "Vào ngay",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }

    /**
    •	Màn hình chúc mừng chỉ xuất hiện lần đầu tải app & đã nhập xong toàn bộ dữ liệu cá nhân.
    •	Liệt kê lần lượt từng tính năng nổi bật theo kiểu floating từ trên xuống dưới.
     */
    @Composable
    fun FirstTimeCelebrationScreen(
        userName: String,
        onEnjoyApp: () -> Unit
    ) {
        val highlights = remember {
            listOf(
                AppHighlightFeature(
                    icon = "🏋️",
                    title = "Lịch tập & Đồng hồ khởi động / nghỉ giữa set",
                    description = "Tối ưu lịch tập theo thể trạng, đếm ngược 5 phút khởi động, hẹn giờ nghỉ giữa set, tính cardio & số bước."
                ),
                AppHighlightFeature(
                    icon = "🧮",
                    title = "Tính BMR / TDEE tự động & Thanh Macro trực quan",
                    description = "Tự động tính BMR, BFP và mục tiêu calo/macro; thanh macro lấp đầy theo màu sắc khi ghi nhận món ăn."
                ),
                AppHighlightFeature(
                    icon = "💧",
                    title = "Nhắc nhở & Theo dõi nước uống thông minh",
                    description = "Tính lượng nước cần nạp trong ngày và trong buổi tập, nhắc giờ kèm phản hồi mức độ hoàn thành."
                ),
                AppHighlightFeature(
                    icon = "🌙",
                    title = "Theo dõi & Phân tích giấc ngủ phục hồi",
                    description = "Ghi nhận giờ ngủ, hiệu suất giấc ngủ, nợ giấc ngủ và chế độ theo dõi trực tiếp."
                ),
                AppHighlightFeature(
                    icon = "📊",
                    title = "Nhật ký luyện tập & Sức khoẻ đa tầng",
                    description = "Tổng hợp tiến độ theo Ngày, Tuần, Tháng, Năm và đánh giá sự liên kết giữa tập luyện và phục hồi."
                )
            )
        }

        val visibleStates = remember { List(highlights.size) { mutableStateOf(false) } }
        val infiniteFloat = rememberInfiniteTransition(label = "highlightFloat")
        val bobOffset by infiniteFloat.animateFloat(
            initialValue = -3.5f,
            targetValue = 3.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "highlightBob"
        )

        LaunchedEffect(Unit) {
            for (i in highlights.indices) {
                delay(180L)
                visibleStates[i].value = true
            }
        }

        Scaffold(
            bottomBar = {
                Surface(
                    tonalElevation = 4.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Button(
                            onClick = onEnjoyApp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = "Cùng tận hưởng ngay 🚀",
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "🎉 Chúc mừng ${userName.ifBlank { "bạn" }}!",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Bạn đã hoàn tất toàn bộ dữ liệu cá nhân. Hãy cùng khám phá và tận hưởng các tính năng nổi bật của GymSmartPlanner:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                itemsIndexed(highlights) { idx, item ->
                    val waveSign = if (idx % 2 == 0) 1f else -1f
                    AnimatedVisibility(
                        visible = visibleStates[idx].value,
                        enter = slideInVertically(
                            initialOffsetY = { fullHeight -> -fullHeight - 40 },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            )
                        ) + fadeIn(animationSpec = tween(320))
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    translationY = bobOffset * waveSign
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(text = item.icon, fontSize = 22.sp)
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = item.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun OnboardingWizardScreen(
        step: OnboardingStep,
        totalSteps: Int,
        errorMessage: String?,
        profile: UserProfile,
        onProfileChange: (UserProfile) -> Unit,
        onOpenWheel: (String, IntRange, Int, (Int) -> Unit) -> Unit,
        onBack: () -> Unit,
        onSkipOptional: () -> Unit,
        onJumpToStep: (Int) -> Unit,
        onNextOrFinish: () -> Unit
    ) {
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val resolvedOcc = FitnessEngine.resolveOccupation(profile)
        val previewMetrics = remember(profile) { FitnessEngine.calculateBodyMetrics(profile) }
        val progressFraction =
            ((step.stepIndex + 1).toFloat() / totalSteps.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

        Scaffold(
            bottomBar = {
                Surface(
                    tonalElevation = 3.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (errorMessage != null) {
                            Text(
                                text = errorMessage,
                                color = Color(0xFFFF8A8A),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (step.stepIndex > 0) {
                                OutlinedButton(
                                    onClick = {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        onBack()
                                    },
                                    modifier = Modifier.weight(0.95f),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "Quay lại",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (step.isOptionalStep) {
                                OutlinedButton(
                                    onClick = {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        onSkipOptional()
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("Bỏ qua")
                                }
                            }
                            Button(
                                onClick = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                    onNextOrFinish()
                                },
                                modifier = Modifier.weight(1.3f).height(48.dp)
                            ) {
                                Text(
                                    if (step.stepIndex >= totalSteps - 1) "Tạo lịch ngay" else "Tiếp tục",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = step.visualBadge,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Bước ${step.stepIndex + 1}/$totalSteps",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                        )
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = step.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                when (step) {
                    OnboardingStep.MANDATORY_NAME -> {
                        item {
                            OutlinedTextField(
                                value = profile.userName,
                                onValueChange = { onProfileChange(profile.copy(userName = it)) },
                                label = { Text("Tên của bạn") },
                                placeholder = { Text("Ví dụ: Kiet") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    OnboardingStep.MANDATORY_BODY_1 -> {
                        item {
                            Text("Giới tính", fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Gender.entries.forEach { g ->
                                    FilterChip(
                                        selected = profile.gender == g,
                                        onClick = {
                                            onProfileChange(
                                                applyProfileChangeWithAutoCircumferences(
                                                    current = profile,
                                                    updated = profile.copy(gender = g)
                                                )
                                            )
                                        },
                                        label = { Text(g.label) }
                                    )
                                }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WheelFieldButton(
                                    label = "Tuổi",
                                    valueText = "${profile.age} tuổi",
                                    modifier = Modifier.weight(1f),
                                    bordered = true,
                                    onClick = {
                                        onOpenWheel("Tuổi", 14..85, profile.age.coerceIn(14, 85)) { v ->
                                            onProfileChange(
                                                applyProfileChangeWithAutoCircumferences(
                                                    current = profile,
                                                    updated = profile.copy(age = v)
                                                )
                                            )
                                        }
                                    }
                                )
                                WheelFieldButton(
                                    label = "Chiều cao",
                                    valueText = "${profile.heightCm} cm",
                                    modifier = Modifier.weight(1f),
                                    bordered = true,
                                    onClick = {
                                        onOpenWheel("Chiều cao (cm)", 130..220, profile.heightCm.coerceIn(130, 220)) { v ->
                                            onProfileChange(
                                                applyProfileChangeWithAutoCircumferences(
                                                    current = profile,
                                                    updated = profile.copy(heightCm = v)
                                                )
                                            )
                                        }
                                    }
                                )
                            }
                        }
                        item {
                            WheelFieldButton(
                                label = "Cân nặng",
                                valueText = "${profile.weightKg} kg",
                                modifier = Modifier.fillMaxWidth(),
                                bordered = true,
                                onClick = {
                                    onOpenWheel("Cân nặng (kg)", 30..200, profile.weightKg.coerceIn(30, 200)) { v ->
                                        onProfileChange(
                                            applyProfileChangeWithAutoCircumferences(
                                                current = profile,
                                                updated = profile.copy(weightKg = v)
                                            )
                                        )
                                    }
                                }
                            )
                        }
                    }

                    OnboardingStep.MANDATORY_MEASUREMENTS -> {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WheelFieldButton(
                                    label = "Vòng cổ",
                                    valueText = "${profile.neckCm} cm",
                                    modifier = Modifier.weight(1f),
                                    bordered = true,
                                    onClick = {
                                        onOpenWheel("Chọn Vòng cổ (cm)", 25..65, profile.neckCm) { v ->
                                            onProfileChange(
                                                profile.copy(
                                                    neckCm = v,
                                                    customMeasurementsExplicitlySet = true
                                                ).normalized()
                                            )
                                        }
                                    }
                                )
                                WheelFieldButton(
                                    label = "Vòng eo",
                                    valueText = "${profile.waistCm} cm",
                                    modifier = Modifier.weight(1f),
                                    bordered = true,
                                    onClick = {
                                        onOpenWheel("Chọn Vòng eo (cm)", 45..160, profile.waistCm) { v ->
                                            onProfileChange(
                                                profile.copy(
                                                    waistCm = v,
                                                    customMeasurementsExplicitlySet = true
                                                ).normalized()
                                            )
                                        }
                                    }
                                )
                            }
                        }
                        item {
                            WheelFieldButton(
                                label = "Vòng hông",
                                valueText = "${profile.hipCm} cm",
                                modifier = Modifier.fillMaxWidth(),
                                bordered = true,
                                onClick = {
                                    onOpenWheel("Chọn Vòng hông (cm)", 50..160, profile.hipCm) { v ->
                                        profile.copy(
                                            hipCm = v,
                                            customMeasurementsExplicitlySet = true
                                        ).normalized()
                                    }
                                }
                            )
                        }
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = String.format(
                                        Locale.getDefault(),
                                        "Ước lượng hiện tại: BMI %.1f • Mỡ cơ thể (BFP) ~%.1f%% • TDEE ~%.0f kcal",
                                        previewMetrics.bmi,
                                        previewMetrics.bodyFatPercent,
                                        previewMetrics.tdee
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    OnboardingStep.MANDATORY_TRAINING_BASE -> {
                        item {
                            Text("Trình độ tập luyện", fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ExperienceLevel.entries) { exp ->
                                    FilterChip(
                                        selected = profile.experience == exp,
                                        onClick = { onProfileChange(profile.copy(experience = exp)) },
                                        label = { Text(exp.label) }
                                    )
                                }
                            }
                        }
                        item {
                            Text("Giai đoạn mục tiêu", fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(FitnessPhase.entries) { ph ->
                                    FilterChip(
                                        selected = profile.phase == ph,
                                        onClick = { onProfileChange(profile.copy(phase = ph)) },
                                        label = { Text(ph.label) }
                                    )
                                }
                            }
                        }
                        item {
                            Text("Vùng chấn thương cần tránh", fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(InjuryArea.entries) { inj ->
                                    FilterChip(
                                        selected = profile.injury == inj,
                                        onClick = { onProfileChange(profile.copy(injury = inj)) },
                                        label = { Text(inj.label) }
                                    )
                                }
                            }
                        }
                        item {
                            WheelFieldButton(
                                label = "Số buổi tập mỗi tuần",
                                valueText = "${profile.daysPerWeek} buổi / tuần",
                                modifier = Modifier.fillMaxWidth(),
                                bordered = true,
                                onClick = {
                                    onOpenWheel(
                                        "Số buổi tập / tuần (2 - 6 buổi)",
                                        2..6,
                                        profile.daysPerWeek.coerceIn(2, 6)
                                    ) { v ->
                                        onProfileChange(profile.copy(daysPerWeek = v))
                                    }
                                }
                            )
                        }
                    }

                    OnboardingStep.OPTIONAL_HABITS_HEALTH -> {
                        item {
                            Text("Nghề nghiệp", fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(OccupationType.entries) { occ ->
                                    FilterChip(
                                        selected = resolvedOcc == occ,
                                        onClick = { onProfileChange(profile.copy(occupation = occ)) },
                                        label = { Text(occ.label) }
                                    )
                                }
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = profile.dailyStepsInput?.toString() ?: "",
                                onValueChange = { raw ->
                                    onProfileChange(profile.copy(dailyStepsInput = raw.filter { it.isDigit() }.toIntOrNull()))
                                },
                                label = { Text("Số bước/ngày (để trống = tự ước lượng)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = profile.medicalHistory,
                                onValueChange = { onProfileChange(profile.copy(medicalHistory = it)) },
                                label = { Text("Bệnh nền / lưu ý sức khỏe (nếu có)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    OnboardingStep.OPTIONAL_EQUIPMENT_PREF -> {
                        item {
                            Text("Ưu tiên thiết bị", fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                EquipmentPreference.entries.forEach { pref ->
                                    FilterChip(
                                        selected = profile.equipmentPreference == pref,
                                        onClick = {
                                            onProfileChange(
                                                profile.copy(
                                                    equipmentPreference = pref,
                                                    equipmentPrefExplicitlyChosen = true
                                                )
                                            )
                                        },
                                        label = { Text(pref.label) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    OnboardingStep.SUMMARY_AND_ASSESSMENT -> {
                        val summaryRows = listOf(
                            Triple(0, "Tên", profile.userName.trim().ifEmpty { "Chưa nhập" }),
                            Triple(
                                1,
                                "Thể trạng",
                                "${profile.gender.label} • ${profile.age}t • ${profile.heightCm}cm • ${profile.weightKg}kg"
                            ),
                            Triple(
                                2,
                                "Số đo 3 vòng",
                                "Cổ ${profile.neckCm} • Eo ${profile.waistCm} • Hông ${profile.hipCm} cm"
                            ),
                            Triple(
                                3,
                                "Lịch & Mục tiêu",
                                "${profile.daysPerWeek} buổi/tuần • ${profile.phase.label} • ${profile.injury.label}"
                            ),
                            Triple(
                                4,
                                "Sinh hoạt & Bệnh lý",
                                "${resolvedOcc.label} • ${previewMetrics.effectiveDailySteps} bước • ${profile.medicalHistory.ifBlank { "Không có" }}"
                            ),
                            Triple(5, "Thiết bị", profile.equipmentPreference.label)
                        )
                        items(summaryRows) { (targetIdx, k, v) ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onJumpToStep(targetIdx) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            k,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            v,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text("Sửa", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun GymPlannerRoot() {
        val context = LocalContext.current

        val initialProfile = remember { FitnessStorage.loadProfile(context) }
        val initialSchedule = remember { FitnessStorage.loadSchedule(context, initialProfile) }
        val initialHistory = remember { FitnessStorage.loadHistory(context) }
        val initialHealthTriple = remember { loadAllHealthRecords(context) }

        val hasExistingDataOnDevice = remember {
            FitnessStorage.isOnboardingCompleted(context) ||
                    initialProfile.userName.isNotBlank() ||
                    initialHistory.isNotEmpty()
        }

        var showSplashWelcome by remember { mutableStateOf(true) }
        var showFirstTimeCelebration by remember { mutableStateOf(false) }

        var isOnboardingCompleted by remember { mutableStateOf(hasExistingDataOnDevice) }
        var currentStepIndex by remember { mutableIntStateOf(0) }
        var validationError by remember { mutableStateOf<String?>(null) }

        var profile by remember { mutableStateOf(initialProfile) }
        var schedule by remember { mutableStateOf(initialSchedule) }
        var historyLogs by remember { mutableStateOf(initialHistory) }

        var periodPhase by remember {
            mutableStateOf(mapFitnessPhaseToPeriodPhase(initialProfile.phase))
        }

        var bmrFormula by remember { mutableStateOf(BmrFormulaChoice.AUTO_BEST) }
        var manualBodyFatPercent by remember { mutableStateOf<Double?>(null) }
        var palBase by remember { mutableStateOf(1.25) }
        var workoutStartMinutes by remember { mutableIntStateOf(17 * 60 + 30) }
        var workoutDurationMinutes by remember { mutableIntStateOf(60) }
        var hotHumidClimate by remember { mutableStateOf(true) }
        var preWorkoutWeightKg by remember { mutableStateOf<Double?>(null) }
        var postWorkoutWeightKg by remember { mutableStateOf<Double?>(null) }
        var wakeTargetMinutes by remember { mutableIntStateOf(6 * 60 + 30) }
        var targetSleepHours by remember { mutableStateOf(8.0) }

        var intraWorkoutWaterLoggedMl by remember { mutableIntStateOf(0) }
        var calibratedSweatRateMlPerHour by remember { mutableStateOf<Double?>(null) }
        var showIntraWaterDialog by remember { mutableStateOf(false) }
        var intraWaterInputText by remember { mutableStateOf("") }

        var cupSizeMl by remember { mutableIntStateOf(250) }
        val waterIntakeEntries = remember {
            mutableStateListOf<WaterIntakeEntry>().apply { addAll(initialHealthTriple.second) }
        }
        var hydrationFeedback by remember { mutableStateOf<HydrationFeedbackBanner?>(null) }

        var waterReminderEnabled by remember { mutableStateOf(true) }
        var sleepReminderEnabled by remember { mutableStateOf(true) }

        var blackoutWaterAlertSlot by remember { mutableStateOf<WaterScheduleSlot?>(null) }
        var triggeredWaterAlertSlotsToday by remember { mutableStateOf(setOf<Int>()) }

        var blackoutSleepAlertVisible by remember { mutableStateOf(false) }
        var triggeredSleepAlertToday by remember { mutableStateOf(false) }
        var lastCheckedCalendarDay by remember {
            mutableIntStateOf(Calendar.getInstance().get(Calendar.DAY_OF_YEAR))
        }

        var lastUserActivityMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
        var lastAodTouchMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

        val mealIntakeEntries = remember {
            mutableStateListOf<MealIntakeEntry>().apply { addAll(initialHealthTriple.first) }
        }
        val sleepLogs = remember {
            mutableStateListOf<SleepLogEntry>().apply { addAll(initialHealthTriple.third) }
        }

        val persistHealthRecords = {
            saveAllHealthRecords(
                context = context,
                meals = mealIntakeEntries.toList(),
                waters = waterIntakeEntries.toList(),
                sleeps = sleepLogs.toList()
            )
        }

        val alarmRingtone = remember { FitnessEngine.createLoudAlarmRingtone(context) }

        val stopAlarmAndVibration = {
            runCatching { alarmRingtone?.stop() }
            FitnessEngine.stopVibration(context)
        }

        val startLoudAlarmAndVibration = {
            FitnessEngine.triggerContinuousVibration(context)
            runCatching {
                alarmRingtone?.stop()
                alarmRingtone?.play()
            }
        }

        val sleepSession = remember(context, sleepLogs, targetSleepHours) {
            SleepSessionController(
                context = context,
                sleepLogs = sleepLogs,
                getTargetSleepHours = { targetSleepHours },
                onPersist = { persistHealthRecords() },
                onStopAlarm = { stopAlarmAndVibration() }
            )
        }

        val metrics = remember(profile) { FitnessEngine.calculateBodyMetrics(profile) }
        val evaluation = remember(profile, schedule) { FitnessEngine.evaluateSchedule(profile, schedule) }

        val currentDayPlan = schedule.getOrElse(0) { schedule.first() }
        val isCurrentDayRest = currentDayPlan.isRestDay || currentDayPlan.exercises.isEmpty()
        val effectiveBfpForHydration = manualBodyFatPercent ?: metrics.bodyFatPercent

        val recommendedIntraWaterMl = remember(
            profile,
            effectiveBfpForHydration,
            periodPhase,
            workoutDurationMinutes,
            isCurrentDayRest,
            calibratedSweatRateMlPerHour
        ) {
            if (isCurrentDayRest) 0
            else calculateAcsmIntraWorkoutWaterMl(
                profile = profile,
                bodyFatPercent = effectiveBfpForHydration,
                periodPhase = periodPhase,
                workoutDurationMinutes = workoutDurationMinutes,
                calibratedSweatRateMlPerHour = calibratedSweatRateMlPerHour
            )
        }

        val totalDrunkTodayMl = remember(waterIntakeEntries.toList()) {
            val nowCal = Calendar.getInstance()
            val itemCal = Calendar.getInstance()
            waterIntakeEntries.filter { entry ->
                itemCal.timeInMillis = entry.timestampMillis
                isSameDayCal(nowCal, itemCal)
            }.sumOf { it.amountMl }
        }

        val dailyWaterSchedule = remember(
            wakeTargetMinutes,
            targetSleepHours,
            profile.weightKg,
            workoutDurationMinutes,
            workoutStartMinutes,
            hotHumidClimate,
            periodPhase,
            isCurrentDayRest
        ) {
            val effMin = if (isCurrentDayRest) 0 else workoutDurationMinutes
            val baseWater = profile.weightKg.toDouble() * 35.0
            val workoutWater = (effMin.toDouble() / 30.0) * 350.0
            val climateWater = if (hotHumidClimate) 400.0 else 0.0
            val mult = when {
                periodPhase == TrainingPeriodPhase.CUTTING || (!isCurrentDayRest && effMin >= 60) -> 1.18
                periodPhase == TrainingPeriodPhase.DELOAD || isCurrentDayRest -> 1.0
                else -> 1.05
            }
            val totalWater = ((baseWater + workoutWater + climateWater) * mult).roundToInt()
            val directWater = (totalWater.toDouble() * 0.80).roundToInt()
            buildDailyWaterSchedule(
                wakeMinutes = wakeTargetMinutes,
                targetSleepHours = targetSleepHours,
                directWaterMl = directWater,
                workoutStartMinutes = workoutStartMinutes,
                workoutDurationMinutes = effMin,
                isRestDay = isCurrentDayRest
            )
        }

        val recommendedBedtimeMinutes = remember(wakeTargetMinutes, targetSleepHours) {
            val sleepMins = (targetSleepHours * 60.0).roundToInt()
            ((wakeTargetMinutes - sleepMins - 15) % 1440 + 1440) % 1440
        }
        val effectiveBedtimeReminderMinutes = if (sleepSession.hasCustomBedtime) {
            sleepSession.customBedtimeMinutes
        } else {
            recommendedBedtimeMinutes
        }

        val todayCardioMinutes = remember(historyLogs) {
            val nowCal = Calendar.getInstance()
            val itemCal = Calendar.getInstance()
            historyLogs.filter { log ->
                itemCal.timeInMillis = log.timestampMillis
                log.logKind == HistoryLogKind.CARDIO && isSameDayCal(nowCal, itemCal)
            }.sumOf { it.cardioMinutes }
        }

        val todayRecordedSteps = remember(historyLogs) {
            val nowCal = Calendar.getInstance()
            val itemCal = Calendar.getInstance()
            historyLogs.filter { log ->
                itemCal.timeInMillis = log.timestampMillis
                log.logKind == HistoryLogKind.STEPS && isSameDayCal(nowCal, itemCal)
            }.sumOf { it.stepsCount }
        }

        val effectiveTodaySteps = max(todayRecordedSteps, metrics.effectiveDailySteps)
        val excessWarnings = remember(profile, metrics, todayCardioMinutes, effectiveTodaySteps) {
            FitnessEngine.buildExcessActivityWarnings(
                profile,
                metrics,
                todayCardioMinutes,
                effectiveTodaySteps
            )
        }

        var currentTab by remember { mutableStateOf(AppPrimaryTab.WORKOUT_HUB) }
        var workoutSubMode by remember { mutableIntStateOf(0) }
        var journalSubTab by remember { mutableStateOf(JournalSubTab.WORKOUT_LOG) }

        var selectedDayIndex by remember { mutableIntStateOf(0) }
        var selectedEquipmentFilter by remember { mutableStateOf<EquipmentCategory?>(null) }
        var showAddExerciseDialog by remember { mutableStateOf(false) }

        var showCardioDialog by remember { mutableStateOf(false) }
        var cardioMode by remember { mutableStateOf(CardioSelectionMode.TREADMILL_ONLY) }
        var treadMinutes by remember { mutableIntStateOf(20) }
        var treadmillSpeedTenths by remember { mutableIntStateOf(50) }
        var treadmillIncline by remember { mutableIntStateOf(5) }
        var bikeMinutes by remember { mutableIntStateOf(20) }
        var bikeLevel by remember { mutableIntStateOf(8) }

        var showStepsDialog by remember { mutableStateOf(false) }
        var stepsDraftInput by remember { mutableStateOf("") }

        var workoutStarted by remember { mutableStateOf(false) }
        var warmupSession by remember { mutableStateOf<WarmupSession?>(null) }
        var showBlackoutStartAlert by remember { mutableStateOf(false) }
        var activeRestSession by remember { mutableStateOf<ActiveRestSession?>(null) }
        var restFinishedAlert by remember { mutableStateOf<RestFinishedAlertState?>(null) }

        var activeWheelTitle by remember { mutableStateOf<String?>(null) }
        var activeWheelRange by remember { mutableStateOf(0..0) }
        var activeWheelCurrentValue by remember { mutableIntStateOf(0) }
        var activeWheelLabelFormatter by remember { mutableStateOf<(Int) -> String>({ "$it" }) }
        var onWheelValueSelected by remember { mutableStateOf<(Int) -> Unit>({}) }

        DisposableEffect(Unit) {
            SleepTrackingBridge.onStopFromNotification = {
                sleepSession.stopAndSaveSession(currentMinutesOfDay())
            }
            onDispose {
                SleepTrackingBridge.onStopFromNotification = null
                cancelSleepTrackingLockScreenNotification(context)
                stopAlarmAndVibration()
            }
        }

        LaunchedEffect(Unit) {
            AppThemeController.mode.value = loadSavedThemeMode(context)
        }

        LaunchedEffect(profile.phase) {
            val mapped = mapFitnessPhaseToPeriodPhase(profile.phase)
            if (periodPhase != mapped) {
                periodPhase = mapped
            }
        }

        LaunchedEffect(
            sleepSession.isLiveTracking,
            currentTab,
            workoutSubMode,
            showIntraWaterDialog,
            showCardioDialog,
            showStepsDialog
        ) {
            if (sleepSession.isLiveTracking) {
                val nowMs = System.currentTimeMillis()
                if (sleepSession.liveStartMillis > 0L && nowMs - lastUserActivityMillis > 120_000L) {
                    sleepSession.liveWakeEvents += 1
                }
                lastUserActivityMillis = nowMs
                lastAodTouchMillis = nowMs
                sleepSession.isAodDimmed = false
            }
        }

        LaunchedEffect(
            showSplashWelcome,
            showFirstTimeCelebration,
            isOnboardingCompleted,
            waterReminderEnabled,
            sleepReminderEnabled,
            dailyWaterSchedule,
            effectiveBedtimeReminderMinutes,
            sleepSession.isLiveTracking
        ) {
            while (true) {
                delay(10_000L)
                if (showSplashWelcome || showFirstTimeCelebration || !isOnboardingCompleted) continue

                val todayDayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
                if (todayDayOfYear != lastCheckedCalendarDay) {
                    lastCheckedCalendarDay = todayDayOfYear
                    triggeredWaterAlertSlotsToday = emptySet()
                    triggeredSleepAlertToday = false
                }

                val nowMin = currentMinutesOfDay()

                if (waterReminderEnabled && blackoutWaterAlertSlot == null && !sleepSession.isLiveTracking) {
                    val dueWaterSlot = dailyWaterSchedule.firstOrNull { slot ->
                        val diff = circularMinutesDiff(slot.minutesFromMidnight, nowMin)
                        diff <= 1 && slot.minutesFromMidnight !in triggeredWaterAlertSlotsToday
                    }
                    if (dueWaterSlot != null) {
                        triggeredWaterAlertSlotsToday =
                            triggeredWaterAlertSlotsToday + dueWaterSlot.minutesFromMidnight
                        blackoutWaterAlertSlot = dueWaterSlot
                        startLoudAlarmAndVibration()
                    }
                }

                if (sleepReminderEnabled && !blackoutSleepAlertVisible && !sleepSession.isLiveTracking) {
                    val sleepDiff = circularMinutesDiff(effectiveBedtimeReminderMinutes, nowMin)
                    if (sleepDiff <= 1 && !triggeredSleepAlertToday) {
                        triggeredSleepAlertToday = true
                        blackoutSleepAlertVisible = true
                        startLoudAlarmAndVibration()
                    }
                }

                if (sleepSession.isLiveTracking && !sleepSession.isAodDimmed) {
                    if (System.currentTimeMillis() - lastAodTouchMillis >= 15_000L) {
                        sleepSession.isAodDimmed = true
                    }
                }
            }
        }

        val openNumberWheel: (String, IntRange, Int, ((Int) -> String)?, (Int) -> Unit) -> Unit =
            { title, range, currentValue, labelFormatter, onPick ->
                activeWheelTitle = title
                activeWheelRange = range
                activeWheelCurrentValue = currentValue.coerceIn(range.first, range.last)
                activeWheelLabelFormatter = labelFormatter ?: { "$it" }
                onWheelValueSelected = onPick
            }

        val applyProfileAndOptimize: (Boolean, Boolean) -> Unit = { completeOnboarding, triggerFirstTimeCelebration ->
            periodPhase = mapFitnessPhaseToPeriodPhase(profile.phase)
            val optimized = FitnessEngine.generateOptimizedSchedule(profile)
            schedule = optimized
            selectedDayIndex = 0
            workoutStarted = false
            warmupSession = null
            showBlackoutStartAlert = false
            restFinishedAlert = null
            stopAlarmAndVibration()
            activeRestSession = null
            if (completeOnboarding) {
                isOnboardingCompleted = true
                if (triggerFirstTimeCelebration && !hasShownFirstLaunchCelebration(context)) {
                    showFirstTimeCelebration = true
                }
            }
            FitnessStorage.saveAll(context, profile, optimized, onboardingDone = isOnboardingCompleted)
        }

        val persistSchedule = {
            FitnessStorage.saveAll(
                context,
                profile,
                schedule,
                onboardingDone = isOnboardingCompleted
            )
        }

        val completeOneSetAndFinishRest: (ActiveRestSession, Boolean) -> Unit =
            { session, triggerLoudBlackoutAlert ->
                val targetDay = schedule.getOrNull(session.dayIndex)
                val targetEx = targetDay?.exercises?.getOrNull(session.exerciseIndex)
                var nextSetsCount = 0
                if (targetDay != null && targetEx != null) {
                    nextSetsCount = (targetEx.sets - 1).coerceAtLeast(0)
                    schedule = schedule.mapIndexed { dIdx, d ->
                        if (dIdx == session.dayIndex) {
                            val nextExList = d.exercises.mapIndexed { eIdx, e ->
                                if (eIdx == session.exerciseIndex) e.copy(sets = nextSetsCount) else e
                            }
                            d.copy(exercises = nextExList)
                        } else d
                    }
                    persistSchedule()
                    historyLogs = FitnessStorage.appendHistorySet(
                        context,
                        historyLogs,
                        targetDay.dayLabel,
                        targetEx
                    )
                }
                activeRestSession = null

                if (triggerLoudBlackoutAlert) {
                    restFinishedAlert = RestFinishedAlertState(
                        exerciseName = session.exerciseName,
                        remainingSetsAfterDeduction = nextSetsCount
                    )
                    startLoudAlarmAndVibration()
                }
            }

        val isWarmupRunning = warmupSession != null
        LaunchedEffect(isWarmupRunning) {
            while (warmupSession != null) {
                delay(1000L)
                val latest = warmupSession ?: break
                val nextSec = latest.remainingSeconds - 1
                if (nextSec > 0) {
                    warmupSession = latest.copy(remainingSeconds = nextSec)
                } else {
                    warmupSession = null
                    showBlackoutStartAlert = true
                    startLoudAlarmAndVibration()
                    break
                }
            }
        }

        val isTimerRunning = activeRestSession != null
        LaunchedEffect(isTimerRunning) {
            while (activeRestSession != null) {
                delay(1000L)
                val latestSession = activeRestSession ?: break
                val nextSec = latestSession.remainingSeconds - 1
                if (nextSec > 0) {
                    activeRestSession = latestSession.copy(remainingSeconds = nextSec)
                } else {
                    completeOneSetAndFinishRest(latestSession, true)
                    break
                }
            }
        }

        if (showSplashWelcome) {
            AppSplashWelcomeScreen(
                onContinue = { showSplashWelcome = false }
            )
        } else if (showFirstTimeCelebration) {
            FirstTimeCelebrationScreen(
                userName = profile.userName.trim(),
                onEnjoyApp = {
                    markFirstLaunchCelebrationShown(context)
                    showFirstTimeCelebration = false
                    currentTab = AppPrimaryTab.WORKOUT_HUB
                    workoutSubMode = 0
                }
            )
        } else if (!isOnboardingCompleted) {
            val steps = OnboardingStep.entries
            val currentStep = steps[currentStepIndex]

            OnboardingWizardScreen(
                step = currentStep,
                totalSteps = steps.size,
                errorMessage = validationError,
                profile = profile,
                onProfileChange = {
                    profile = it
                    validationError = null
                },
                onOpenWheel = { title, range, current, pick ->
                    openNumberWheel(title, range, current, null, pick)
                },
                onBack = {
                    validationError = null
                    if (currentStepIndex > 0) currentStepIndex--
                },
                onSkipOptional = {
                    if (currentStep.isOptionalStep) {
                        profile = when (currentStep) {
                            OnboardingStep.OPTIONAL_HABITS_HEALTH -> profile.copy(
                                occupation = null,
                                dailyStepsInput = null,
                                medicalHistory = ""
                            )

                            OnboardingStep.OPTIONAL_EQUIPMENT_PREF -> profile.copy(
                                equipmentPreference = EquipmentPreference.HYBRID,
                                equipmentPrefExplicitlyChosen = false
                            )

                            else -> profile
                        }
                        validationError = null
                        if (currentStepIndex < steps.lastIndex) {
                            currentStepIndex++
                        } else {
                            applyProfileAndOptimize(true, true)
                            currentTab = AppPrimaryTab.WORKOUT_HUB
                            workoutSubMode = 0
                        }
                    }
                },
                onJumpToStep = { targetIdx ->
                    validationError = null
                    currentStepIndex = targetIdx.coerceIn(0, steps.lastIndex)
                },
                onNextOrFinish = {
                    if (currentStep == OnboardingStep.MANDATORY_NAME && profile.userName.trim().isEmpty()) {
                        validationError = "Vui lòng nhập tên của bạn trước khi tiếp tục."
                        return@OnboardingWizardScreen
                    }
                    validationError = null
                    if (currentStepIndex < steps.lastIndex) {
                        currentStepIndex++
                    } else {
                        applyProfileAndOptimize(true, true)
                        currentTab = AppPrimaryTab.WORKOUT_HUB
                        workoutSubMode = 0
                    }
                }
            )
        } else {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(currentTab.title, fontWeight = FontWeight.Bold)
                                if (profile.userName.isNotBlank()) {
                                    Text(
                                        "Xin chào, ${profile.userName.trim()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    NavigationBar {
                        AppPrimaryTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = {
                                    currentTab = tab
                                    if (tab == AppPrimaryTab.WORKOUT_HUB) {
                                        workoutSubMode = 0
                                    }
                                },
                                icon = {
                                    Text(
                                        text = tab.iconEmoji,
                                        fontSize = 20.sp
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.shortNavLabel,
                                        maxLines = 1,
                                        fontSize = 11.sp
                                    )
                                }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AnimatedContent(
                        targetState = currentTab,
                        modifier = Modifier.weight(1f),
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(220)) + expandVertically(animationSpec = tween(220)))
                                .togetherWith(fadeOut(animationSpec = tween(180)))
                        },
                        label = "tabTransition"
                    ) { activeTab ->
                        when (activeTab) {
                            AppPrimaryTab.WORKOUT_HUB -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    LazyRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        item {
                                            FilterChip(
                                                selected = workoutSubMode == 0,
                                                onClick = { workoutSubMode = 0 },
                                                label = { Text("Lịch & Tập luyện") }
                                            )
                                        }
                                        item {
                                            FilterChip(
                                                selected = workoutSubMode == 1,
                                                onClick = { workoutSubMode = 1 },
                                                label = { Text("💧 Nước uống") }
                                            )
                                        }
                                        item {
                                            FilterChip(
                                                selected = workoutSubMode == 2,
                                                onClick = { workoutSubMode = 2 },
                                                label = { Text("🌙 Giấc ngủ") }
                                            )
                                        }
                                    }

                                    AnimatedContent(
                                        targetState = workoutSubMode,
                                        modifier = Modifier.weight(1f),
                                        transitionSpec = {
                                            fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                                        },
                                        label = "workoutSubModeAnim"
                                    ) { subMode ->
                                        when (subMode) {
                                            0 -> {
                                                CombinedScheduleAndWorkoutContent(
                                                    modifier = Modifier.fillMaxSize(),
                                                    profile = profile,
                                                    metrics = metrics,
                                                    evaluation = evaluation,
                                                    schedule = schedule,
                                                    selectedDayIndex = selectedDayIndex,
                                                    onSelectDay = {
                                                        selectedDayIndex = it
                                                        warmupSession = null
                                                        showBlackoutStartAlert = false
                                                        restFinishedAlert = null
                                                        stopAlarmAndVibration()
                                                        activeRestSession = null
                                                    },
                                                    onOpenAddExercise = {
                                                        showAddExerciseDialog = true
                                                    },
                                                    onRemoveExercise = { exIndex ->
                                                        schedule = schedule.mapIndexed { dIdx, day ->
                                                            if (dIdx == selectedDayIndex) {
                                                                val newList = day.exercises.toMutableList().apply {
                                                                    removeAt(exIndex)
                                                                }
                                                                day.copy(
                                                                    exercises = newList,
                                                                    isRestDay = newList.isEmpty()
                                                                )
                                                            } else day
                                                        }
                                                        persistSchedule()
                                                    },
                                                    onChangeSets = { exIndex, delta ->
                                                        schedule = schedule.mapIndexed { dIdx, day ->
                                                            if (dIdx == selectedDayIndex) {
                                                                val newList = day.exercises.mapIndexed { eIdx, ex ->
                                                                    if (eIdx == exIndex) ex.copy(
                                                                        sets = (ex.sets + delta).coerceIn(1, 10)
                                                                    ) else ex
                                                                }
                                                                day.copy(exercises = newList)
                                                            } else day
                                                        }
                                                        persistSchedule()
                                                    },
                                                    onToggleRestDay = {
                                                        val suggestedMap = FitnessEngine.generateOptimizedSchedule(profile)
                                                            .associateBy { it.dayLabel }
                                                        schedule = schedule.mapIndexed { dIdx, day ->
                                                            if (dIdx == selectedDayIndex) {
                                                                val nextRest = !day.isRestDay
                                                                if (nextRest) {
                                                                    day.copy(
                                                                        title = "Nghỉ ngơi & Phục hồi",
                                                                        isRestDay = true,
                                                                        exercises = emptyList()
                                                                    )
                                                                } else {
                                                                    val fallbackDay = suggestedMap[day.dayLabel]
                                                                    val restoredExercises =
                                                                        if (day.exercises.isNotEmpty()) {
                                                                            day.exercises
                                                                        } else if (fallbackDay != null && fallbackDay.exercises.isNotEmpty()) {
                                                                            fallbackDay.exercises
                                                                        } else {
                                                                            FitnessEngine.generateOptimizedSchedule(
                                                                                profile.copy(daysPerWeek = 6)
                                                                            ).firstOrNull { !it.isRestDay && it.exercises.isNotEmpty() }?.exercises.orEmpty()
                                                                        }
                                                                    val restoredTitle =
                                                                        if (fallbackDay != null && !fallbackDay.isRestDay) {
                                                                            fallbackDay.title
                                                                        } else {
                                                                            "Buổi tập ${day.dayLabel}"
                                                                        }
                                                                    day.copy(
                                                                        title = restoredTitle,
                                                                        isRestDay = false,
                                                                        exercises = restoredExercises
                                                                    )
                                                                }
                                                            } else day
                                                        }
                                                        persistSchedule()
                                                    },
                                                    workoutStarted = workoutStarted,
                                                    warmupSession = warmupSession,
                                                    onStartWorkout = {
                                                        workoutStarted = true
                                                        warmupSession = WarmupSession(remainingSeconds = 300)
                                                        showBlackoutStartAlert = false
                                                        restFinishedAlert = null
                                                        stopAlarmAndVibration()
                                                    },
                                                    onStopWorkout = {
                                                        workoutStarted = false
                                                        warmupSession = null
                                                        showBlackoutStartAlert = false
                                                        restFinishedAlert = null
                                                        stopAlarmAndVibration()
                                                        activeRestSession = null
                                                    },
                                                    onAdjustWarmupSeconds = { delta ->
                                                        val cur = warmupSession ?: return@CombinedScheduleAndWorkoutContent
                                                        val nextSec = (cur.remainingSeconds + delta).coerceAtLeast(1)
                                                        warmupSession = cur.copy(remainingSeconds = nextSec)
                                                    },
                                                    onSkipWarmupWithoutAlert = {
                                                        warmupSession = null
                                                        showBlackoutStartAlert = false
                                                        stopAlarmAndVibration()
                                                    },
                                                    activeRestSession = activeRestSession,
                                                    onExerciseClickedAfterSet = { exIdx, ex ->
                                                        if (!workoutStarted) {
                                                            workoutStarted = true
                                                        }
                                                        warmupSession = null
                                                        showBlackoutStartAlert = false
                                                        restFinishedAlert = null
                                                        stopAlarmAndVibration()
                                                        if (ex.sets > 0) {
                                                            activeRestSession = ActiveRestSession(
                                                                dayIndex = selectedDayIndex,
                                                                exerciseIndex = exIdx,
                                                                exerciseName = ex.nameVi,
                                                                totalSeconds = ex.restSeconds,
                                                                remainingSeconds = ex.restSeconds
                                                            )
                                                        }
                                                    },
                                                    onAdjustRestSeconds = { delta ->
                                                        val cur = activeRestSession ?: return@CombinedScheduleAndWorkoutContent
                                                        val nextRem = (cur.remainingSeconds + delta).coerceAtLeast(1)
                                                        val nextTot = max(cur.totalSeconds, nextRem)
                                                        activeRestSession = cur.copy(
                                                            totalSeconds = nextTot,
                                                            remainingSeconds = nextRem
                                                        )
                                                    },
                                                    onSkipRestAndCompleteSet = {
                                                        val cur = activeRestSession ?: return@CombinedScheduleAndWorkoutContent
                                                        completeOneSetAndFinishRest(cur, false)
                                                    },
                                                    onCancelRestWithoutDeduction = {
                                                        activeRestSession = null
                                                    },
                                                    excessWarnings = excessWarnings,
                                                    recommendedIntraWaterMl = recommendedIntraWaterMl,
                                                    intraWorkoutWaterLoggedMl = intraWorkoutWaterLoggedMl,
                                                    calibratedSweatRateMlPerHour = calibratedSweatRateMlPerHour,
                                                    onOpenAddCardio = {
                                                        cardioMode = CardioSelectionMode.TREADMILL_ONLY
                                                        treadMinutes = metrics.recommendedCardioMinutes
                                                        treadmillSpeedTenths = metrics.recommendedTreadmillSpeedTenths
                                                        treadmillIncline = metrics.recommendedTreadmillIncline
                                                        bikeMinutes = metrics.recommendedCardioMinutes
                                                        bikeLevel = metrics.recommendedBikeLevel
                                                        showCardioDialog = true
                                                    },
                                                    onOpenStepsInput = {
                                                        stepsDraftInput = metrics.effectiveDailySteps.toString()
                                                        showStepsDialog = true
                                                    },
                                                    onOpenIntraWaterInput = {
                                                        intraWaterInputText = recommendedIntraWaterMl.toString()
                                                        showIntraWaterDialog = true
                                                    },
                                                    onGoHydration = { workoutSubMode = 1 },
                                                    onGoSleep = { workoutSubMode = 2 }
                                                )
                                            }

                                            1 -> {
                                                HydrationAndReminderContent(
                                                    modifier = Modifier.fillMaxSize(),
                                                    profile = profile,
                                                    schedule = schedule,
                                                    selectedDayIndex = selectedDayIndex,
                                                    periodPhase = periodPhase,
                                                    workoutStartMinutes = workoutStartMinutes,
                                                    onWorkoutStartMinutesChange = { workoutStartMinutes = it },
                                                    workoutDurationMinutes = workoutDurationMinutes,
                                                    onWorkoutDurationMinutesChange = { workoutDurationMinutes = it },
                                                    hotHumidClimate = hotHumidClimate,
                                                    onHotHumidClimateChange = { hotHumidClimate = it },
                                                    preWorkoutWeightKg = preWorkoutWeightKg,
                                                    onPreWorkoutWeightChange = { preWorkoutWeightKg = it },
                                                    postWorkoutWeightKg = postWorkoutWeightKg,
                                                    onPostWorkoutWeightChange = { postWorkoutWeightKg = it },
                                                    wakeTargetMinutes = wakeTargetMinutes,
                                                    targetSleepHours = targetSleepHours,
                                                    cupSizeMl = cupSizeMl,
                                                    onCupSizeChange = { cupSizeMl = it },
                                                    totalDrunkTodayMl = totalDrunkTodayMl,
                                                    waterDrinkLogs = waterIntakeEntries.map {
                                                        Triple(it.id, it.timeLabel, it.amountMl)
                                                    },
                                                    onDeleteWaterLog = { entryId ->
                                                        waterIntakeEntries.removeAll { it.id == entryId }
                                                        persistHealthRecords()
                                                    },
                                                    hydrationFeedback = hydrationFeedback,
                                                    waterReminderEnabled = waterReminderEnabled,
                                                    onWaterReminderEnabledChange = { enabled ->
                                                        waterReminderEnabled = enabled
                                                        if (!enabled) {
                                                            stopAlarmAndVibration()
                                                            blackoutWaterAlertSlot = null
                                                        }
                                                    },
                                                    onDrinkOneCup = {
                                                        stopAlarmAndVibration()
                                                        blackoutWaterAlertSlot = null
                                                        val nowMin = currentMinutesOfDay()
                                                        val nowStr = formatMinutesOfDay(nowMin)
                                                        waterIntakeEntries.add(
                                                            0,
                                                            WaterIntakeEntry(
                                                                timeLabel = nowStr,
                                                                amountMl = cupSizeMl,
                                                                timestampMillis = System.currentTimeMillis()
                                                            )
                                                        )
                                                        persistHealthRecords()

                                                        val nearestSlot = dailyWaterSchedule.minByOrNull {
                                                            circularMinutesDiff(it.minutesFromMidnight, nowMin)
                                                        }
                                                        val timeDiffMin = if (nearestSlot != null) {
                                                            circularMinutesDiff(nearestSlot.minutesFromMidnight, nowMin)
                                                        } else 0
                                                        val recMl = nearestSlot?.recommendedMl ?: cupSizeMl
                                                        val amtDiff = abs(cupSizeMl - recMl)

                                                        val nextSlot = dailyWaterSchedule.firstOrNull { slot ->
                                                            val diffForward = ((slot.minutesFromMidnight - nowMin) + 1440) % 1440
                                                            diffForward > 5
                                                        } ?: dailyWaterSchedule.firstOrNull()

                                                        val nextTimeStr = nextSlot?.let {
                                                            "${formatMinutesOfDay(it.minutesFromMidnight)} (~${it.recommendedMl} ml)"
                                                        } ?: "Hoàn thành lịch hôm nay"

                                                        hydrationFeedback = when {
                                                            timeDiffMin <= 25 && amtDiff <= 60 -> HydrationFeedbackBanner(
                                                                level = HydrationAlertLevel.GREEN,
                                                                title = "Tuyệt vời! Đã uống nước đúng giờ & đúng lượng (${cupSizeMl} ml)",
                                                                message = "Chúc mừng bạn giữ nhịp cấp nước chuẩn xác lúc $nowStr.",
                                                                nextTimeLabel = nextTimeStr
                                                            )

                                                            timeDiffMin <= 50 && amtDiff <= 150 -> HydrationFeedbackBanner(
                                                                level = HydrationAlertLevel.YELLOW,
                                                                title = "Khuyến nghị nhẹ: Đã ghi nhận ${cupSizeMl} ml lúc $nowStr",
                                                                message = "Có lệch nhẹ so với mốc ${
                                                                    nearestSlot?.let { formatMinutesOfDay(it.minutesFromMidnight) } ?: ""
                                                                } (~${recMl} ml). Cố gắng bám sát mốc giờ hơn nhé.",
                                                                nextTimeLabel = nextTimeStr
                                                            )

                                                            else -> HydrationFeedbackBanner(
                                                                level = HydrationAlertLevel.RED,
                                                                title = "Nhắc nhở căng: Lượng hoặc giờ uống lệch nhiều (${cupSizeMl} ml lúc $nowStr)",
                                                                message = "Mốc chuẩn gần nhất là ${
                                                                    nearestSlot?.let { formatMinutesOfDay(it.minutesFromMidnight) } ?: ""
                                                                } (~${recMl} ml). Điều chỉnh lại ngay để tránh mất nước!",
                                                                nextTimeLabel = nextTimeStr
                                                            )
                                                        }
                                                    },
                                                    onOpenWheel = openNumberWheel
                                                )
                                            }

                                            else -> {
                                                SleepTrackingContent(
                                                    bedtimeReminderMinutes = effectiveBedtimeReminderMinutes,
                                                    onBedtimeReminderMinutesChange = { mins ->
                                                        sleepSession.customBedtimeMinutes = mins
                                                        sleepSession.hasCustomBedtime = true
                                                    },
                                                    modifier = Modifier.fillMaxSize(),
                                                    periodPhase = periodPhase,
                                                    wakeTargetMinutes = wakeTargetMinutes,
                                                    onWakeTargetMinutesChange = { wakeTargetMinutes = it },
                                                    targetSleepHours = targetSleepHours,
                                                    onTargetSleepHoursChange = { targetSleepHours = it },
                                                    sleepLogs = sleepLogs,
                                                    onAddSleepLog = { entry ->
                                                        sleepLogs.add(0, entry)
                                                        persistHealthRecords()
                                                    },
                                                    onDeleteSleepLog = { sleepId ->
                                                        sleepLogs.removeAll { it.id == sleepId }
                                                        persistHealthRecords()
                                                    },
                                                    isLiveTracking = sleepSession.isLiveTracking,
                                                    liveSleepWakeEvents = sleepSession.liveWakeEvents,
                                                    sleepReminderEnabled = sleepReminderEnabled,
                                                    onSleepReminderEnabledChange = { enabled ->
                                                        sleepReminderEnabled = enabled
                                                        if (!enabled) {
                                                            stopAlarmAndVibration()
                                                            blackoutSleepAlertVisible = false
                                                        }
                                                    },
                                                    onToggleLiveSleepTracking = {
                                                        if (!sleepSession.isLiveTracking) {
                                                            sleepSession.startSession(
                                                                nowMinutes = currentMinutesOfDay(),
                                                                onHideAlert = { blackoutSleepAlertVisible = false },
                                                                onTouchActivity = { ms ->
                                                                    lastUserActivityMillis = ms
                                                                    lastAodTouchMillis = ms
                                                                }
                                                            )
                                                        } else {
                                                            sleepSession.stopAndSaveSession(currentMinutesOfDay())
                                                        }
                                                    },
                                                    onOpenWheel = openNumberWheel
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            AppPrimaryTab.NUTRITION -> {
                                MealPlanAndTimingContent(
                                    modifier = Modifier.fillMaxSize(),
                                    profile = profile,
                                    defaultMetrics = metrics,
                                    schedule = schedule,
                                    selectedDayIndex = selectedDayIndex,
                                    onSelectDay = { selectedDayIndex = it },
                                    periodPhase = periodPhase,
                                    onSelectPeriodPhase = { periodPhase = it },
                                    bmrFormula = bmrFormula,
                                    onSelectBmrFormula = { bmrFormula = it },
                                    manualBodyFatPercent = manualBodyFatPercent,
                                    onManualBodyFatChange = { manualBodyFatPercent = it },
                                    palBase = palBase,
                                    onPalBaseChange = { palBase = it },
                                    workoutStartMinutes = workoutStartMinutes,
                                    workoutDurationMinutes = workoutDurationMinutes,
                                    hotHumidClimate = hotHumidClimate,
                                    targetSleepHours = targetSleepHours,
                                    historyLogs = historyLogs,
                                    mealIntakeEntries = mealIntakeEntries,
                                    waterIntakeEntries = waterIntakeEntries,
                                    sleepLogs = sleepLogs,
                                    onAddMealIntake = { entry ->
                                        mealIntakeEntries.add(0, entry)
                                        persistHealthRecords()
                                    },
                                    onDeleteMealIntake = { mealId ->
                                        mealIntakeEntries.removeAll { it.id == mealId }
                                        persistHealthRecords()
                                    },
                                    onReplaceHealthDayRecords = { targetTs, newMeals, newWaters, newSleeps ->
                                        replaceHealthForDay(
                                            targetMillis = targetTs,
                                            mealList = mealIntakeEntries,
                                            waterList = waterIntakeEntries,
                                            sleepList = sleepLogs,
                                            newMeals = newMeals,
                                            newWaters = newWaters,
                                            newSleeps = newSleeps
                                        )
                                        persistHealthRecords()
                                    },
                                    onDeleteHealthDay = { targetTs ->
                                        deleteHealthForDay(
                                            targetTs,
                                            mealIntakeEntries,
                                            waterIntakeEntries,
                                            sleepLogs
                                        )
                                        persistHealthRecords()
                                    },
                                    onDeleteHealthWeek = { startTs, endTs ->
                                        deleteHealthForRange(
                                            startTs,
                                            endTs,
                                            mealIntakeEntries,
                                            waterIntakeEntries,
                                            sleepLogs
                                        )
                                        persistHealthRecords()
                                    },
                                    onOpenWheel = openNumberWheel
                                )
                            }

                            AppPrimaryTab.JOURNAL -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        JournalSubTab.entries.forEach { sub ->
                                            FilterChip(
                                                selected = journalSubTab == sub,
                                                onClick = { journalSubTab = sub },
                                                label = { Text(sub.label) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    when (journalSubTab) {
                                        JournalSubTab.WORKOUT_LOG -> {
                                            WorkoutHistoryContent(
                                                modifier = Modifier.weight(1f),
                                                profile = profile,
                                                metrics = metrics,
                                                targetDaysPerWeek = profile.daysPerWeek,
                                                historyLogs = historyLogs,
                                                mealIntakeEntries = mealIntakeEntries,
                                                waterIntakeEntries = waterIntakeEntries,
                                                sleepLogs = sleepLogs,
                                                onDeleteSingleWorkoutLog = { logId ->
                                                    val updated = historyLogs.filterNot { it.id == logId }
                                                    historyLogs = FitnessStorage.saveHistoryList(context, updated)
                                                },
                                                onReplaceWorkoutDayLogs = { targetTs, replacementLogs ->
                                                    val filtered = removeWorkoutLogsInDay(historyLogs, targetTs)
                                                    historyLogs = FitnessStorage.saveHistoryList(
                                                        context,
                                                        replacementLogs + filtered
                                                    )
                                                },
                                                onDeleteWorkoutDayLogs = { targetTs ->
                                                    val filtered = removeWorkoutLogsInDay(historyLogs, targetTs)
                                                    historyLogs = FitnessStorage.saveHistoryList(context, filtered)
                                                },
                                                onDeleteWorkoutWeekLogs = { startTs, endTs ->
                                                    val filtered = historyLogs.filterNot { it.timestampMillis in startTs..endTs }
                                                    historyLogs = FitnessStorage.saveHistoryList(context, filtered)
                                                },
                                                onOpenWheel = openNumberWheel
                                            )
                                        }

                                        JournalSubTab.HEALTH_LOG -> {
                                            HealthJournalContent(
                                                modifier = Modifier.weight(1f),
                                                profile = profile,
                                                defaultBfp = metrics.bodyFatPercent,
                                                schedule = schedule,
                                                selectedDayIndex = selectedDayIndex,
                                                periodPhase = periodPhase,
                                                bmrFormula = bmrFormula,
                                                manualBodyFatPercent = manualBodyFatPercent,
                                                palBase = palBase,
                                                workoutDurationMinutes = workoutDurationMinutes,
                                                hotHumidClimate = hotHumidClimate,
                                                targetSleepHours = targetSleepHours,
                                                historyLogs = historyLogs,
                                                mealIntakeEntries = mealIntakeEntries,
                                                waterIntakeEntries = waterIntakeEntries,
                                                sleepLogs = sleepLogs,
                                                onReplaceHealthDayRecords = { targetTs, newMeals, newWaters, newSleeps ->
                                                    replaceHealthForDay(
                                                        targetMillis = targetTs,
                                                        mealList = mealIntakeEntries,
                                                        waterList = waterIntakeEntries,
                                                        sleepList = sleepLogs,
                                                        newMeals = newMeals,
                                                        newWaters = newWaters,
                                                        newSleeps = newSleeps
                                                    )
                                                    persistHealthRecords()
                                                },
                                                onDeleteHealthDay = { targetTs ->
                                                    deleteHealthForDay(
                                                        targetTs,
                                                        mealIntakeEntries,
                                                        waterIntakeEntries,
                                                        sleepLogs
                                                    )
                                                    persistHealthRecords()
                                                },
                                                onDeleteHealthWeek = { startTs, endTs ->
                                                    deleteHealthForRange(
                                                        startTs,
                                                        endTs,
                                                        mealIntakeEntries,
                                                        waterIntakeEntries,
                                                        sleepLogs
                                                    )
                                                    persistHealthRecords()
                                                },
                                                onOpenWheel = openNumberWheel
                                            )
                                        }
                                    }
                                }
                            }

                            AppPrimaryTab.PROFILE_HUB -> {
                                SettingsOptimizeContent(
                                    themeMode = AppThemeController.mode.value,
                                    onThemeModeChange = { chosen ->
                                        AppThemeController.mode.value = chosen
                                        saveThemeMode(context, chosen)
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                    profile = profile,
                                    onProfileChange = { profile = it },
                                    onOpenWheel = { title, range, current, pick ->
                                        openNumberWheel(title, range, current, null, pick)
                                    },
                                    onSaveAndOptimize = {
                                        applyProfileAndOptimize(true, false)
                                        currentTab = AppPrimaryTab.WORKOUT_HUB
                                        workoutSubMode = 0
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showIntraWaterDialog) {
            val currentDayLabel = schedule.getOrElse(selectedDayIndex) { schedule.first() }.dayLabel
            val focusManager = LocalFocusManager.current
            val keyboardController = LocalSoftwareKeyboardController.current

            AlertDialog(
                onDismissRequest = { showIntraWaterDialog = false },
                title = { Text("Nước đã uống trong buổi tập ($currentDayLabel)") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Lượng nước khuyến nghị theo công thức ACSM: ${recommendedIntraWaterMl} ml. Nếu không nhập gì và bấm OK, hệ thống lưu đúng ${recommendedIntraWaterMl} ml.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedTextField(
                            value = intraWaterInputText,
                            onValueChange = { raw ->
                                intraWaterInputText = raw.filter { it.isDigit() }
                            },
                            label = { Text("Nhập lượng nước đã uống (ml)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val finalWaterMl = intraWaterInputText.trim().toIntOrNull() ?: recommendedIntraWaterMl
                        intraWorkoutWaterLoggedMl = finalWaterMl
                        waterIntakeEntries.add(
                            0,
                            WaterIntakeEntry(
                                timeLabel = "${formatMinutesOfDay(currentMinutesOfDay())} (Buổi tập)",
                                amountMl = finalWaterMl,
                                timestampMillis = System.currentTimeMillis()
                            )
                        )
                        persistHealthRecords()

                        val hours = (workoutDurationMinutes.toDouble() / 60.0).coerceAtLeast(0.25)
                        val wPre = preWorkoutWeightKg
                        val wPost = postWorkoutWeightKg
                        if (wPre != null && wPost != null) {
                            val sweatLossMl = max(0.0, (wPre - wPost) * 1000.0)
                            calibratedSweatRateMlPerHour = ((sweatLossMl + finalWaterMl.toDouble()) / hours).coerceIn(250.0, 2200.0)
                        } else {
                            calibratedSweatRateMlPerHour = (finalWaterMl.toDouble() / hours).coerceIn(250.0, 2200.0)
                        }

                        showIntraWaterDialog = false
                    }) {
                        Text("OK")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showIntraWaterDialog = false }) {
                        Text("Hủy")
                    }
                }
            )
        }

        if (showCardioDialog) {
            val currentDayLabel = schedule.getOrElse(selectedDayIndex) { schedule.first() }.dayLabel
            val speedKmh = treadmillSpeedTenths.toDouble() / 10.0
            val recSpeedKmh = metrics.recommendedTreadmillSpeedTenths.toDouble() / 10.0

            val showTread = cardioMode == CardioSelectionMode.TREADMILL_ONLY || cardioMode == CardioSelectionMode.BOTH
            val showBike = cardioMode == CardioSelectionMode.BIKE_ONLY || cardioMode == CardioSelectionMode.BOTH

            val treadKcal = if (showTread) {
                FitnessEngine.estimateCardioCalories(
                    weightKg = profile.weightKg,
                    cardioType = CardioType.TREADMILL,
                    minutes = treadMinutes,
                    speedKmh = speedKmh,
                    inclinePercent = treadmillIncline,
                    bikeLevel = bikeLevel
                )
            } else 0

            val bikeKcal = if (showBike) {
                FitnessEngine.estimateCardioCalories(
                    weightKg = profile.weightKg,
                    cardioType = CardioType.STATIONARY_BIKE,
                    minutes = bikeMinutes,
                    speedKmh = speedKmh,
                    inclinePercent = treadmillIncline,
                    bikeLevel = bikeLevel
                )
            } else 0

            val totalAddedMin = (if (showTread) treadMinutes else 0) + (if (showBike) bikeMinutes else 0)
            val totalAddedKcal = treadKcal + bikeKcal
            val dialogWarnings = FitnessEngine.buildExcessActivityWarnings(
                profile = profile,
                metrics = metrics,
                todayCardioMinutes = todayCardioMinutes + totalAddedMin,
                todaySteps = effectiveTodaySteps
            )

            AlertDialog(
                onDismissRequest = { showCardioDialog = false },
                title = { Text("Cardio cuối buổi ($currentDayLabel)") },
                text = {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 460.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        "Mức khuyến nghị đã tự điền theo công thức tối ưu:",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Text(
                                        String.format(
                                            Locale.getDefault(),
                                            "• Máy chạy: %dp • %.1f km/h • Dốc %d%%\n• Máy đạp xe: %dp • Level %d",
                                            metrics.recommendedCardioMinutes,
                                            recSpeedKmh,
                                            metrics.recommendedTreadmillIncline,
                                            metrics.recommendedCardioMinutes,
                                            metrics.recommendedBikeLevel
                                        ),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        item {
                            Text(
                                "Chọn kiểu cardio hôm nay (Radio):",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Column {
                                CardioSelectionMode.entries.forEach { mode ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { cardioMode = mode }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = cardioMode == mode,
                                            onClick = { cardioMode = mode }
                                        )
                                        Text(mode.label, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }

                        if (showTread) {
                            item {
                                Text(
                                    "Thông số Máy chạy bộ:",
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                WheelFieldButton(
                                    label = "Thời gian chạy bộ (cuộn phút)",
                                    valueText = "$treadMinutes phút",
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        openNumberWheel("Cuộn Thời gian chạy bộ (phút)", 1..60, treadMinutes, { "$it phút" }) { v -> treadMinutes = v }
                                    }
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                WheelFieldButton(
                                    label = "Tốc độ máy chạy (cuộn x0.1 km/h)",
                                    valueText = String.format(Locale.getDefault(), "%.1f km/h", speedKmh),
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        openNumberWheel(
                                            "Cuộn Tốc độ (20 = 2.0 .. 160 = 16.0)",
                                            20..160,
                                            treadmillSpeedTenths,
                                            { v -> String.format(Locale.getDefault(), "%.1f km/h", v.toDouble() / 10.0) }
                                        ) { v -> treadmillSpeedTenths = v }
                                    }
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                WheelFieldButton(
                                    label = "Độ dốc máy chạy (cuộn %)",
                                    valueText = "$treadmillIncline %",
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        openNumberWheel("Cuộn Độ dốc (%)", 0..15, treadmillIncline, { "$it %" }) { v -> treadmillIncline = v }
                                    }
                                )
                            }
                        }

                        if (showBike) {
                            item {
                                Text(
                                    "Thông số Máy đạp xe:",
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                WheelFieldButton(
                                    label = "Thời gian đạp xe (cuộn phút)",
                                    valueText = "$bikeMinutes phút",
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        openNumberWheel("Cuộn Thời gian đạp xe (phút)", 1..60, bikeMinutes, { "$it phút" }) { v -> bikeMinutes = v }
                                    }
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                WheelFieldButton(
                                    label = "Kháng lực máy đạp xe (cuộn Level)",
                                    valueText = "Level $bikeLevel",
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        openNumberWheel("Cuộn Level xe đạp", 1..20, bikeLevel, { "Level $it" }) { v -> bikeLevel = v }
                                    }
                                )
                            }
                        }

                        item {
                            Text(
                                "Tổng bổ sung: ${totalAddedMin} phút • ~${totalAddedKcal} kcal",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            dialogWarnings.forEach { w ->
                                Text(
                                    w,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        if (showTread) {
                            val descTread = String.format(
                                Locale.getDefault(),
                                "Cardio Máy chạy • %d phút • %.1f km/h • Dốc %d%%",
                                treadMinutes,
                                speedKmh,
                                treadmillIncline
                            )
                            historyLogs = FitnessStorage.appendCardioLog(
                                context = context,
                                currentList = historyLogs,
                                dayLabel = currentDayLabel,
                                summaryName = descTread,
                                minutes = treadMinutes,
                                kcal = treadKcal
                            )
                        }
                        if (showBike) {
                            val descBike = "Cardio Máy đạp xe • $bikeMinutes phút • Level $bikeLevel"
                            historyLogs = FitnessStorage.appendCardioLog(
                                context = context,
                                currentList = historyLogs,
                                dayLabel = currentDayLabel,
                                summaryName = descBike,
                                minutes = bikeMinutes,
                                kcal = bikeKcal
                            )
                        }
                        showCardioDialog = false
                    }) {
                        Text("OK")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCardioDialog = false }) {
                        Text("Hủy")
                    }
                }
            )
        }

        if (showStepsDialog) {
            val currentDayLabel = schedule.getOrElse(selectedDayIndex) { schedule.first() }.dayLabel
            val focusManager = LocalFocusManager.current
            val keyboardController = LocalSoftwareKeyboardController.current
            val enteredSteps = stepsDraftInput.toIntOrNull() ?: effectiveTodaySteps
            val stepsWarnings = FitnessEngine.buildExcessActivityWarnings(
                profile = profile,
                metrics = metrics,
                todayCardioMinutes = todayCardioMinutes,
                todaySteps = enteredSteps
            )

            AlertDialog(
                onDismissRequest = { showStepsDialog = false },
                title = { Text("Số bước hôm nay ($currentDayLabel)") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Mức khuyến nghị/ước lượng hiện tại: ${metrics.effectiveDailySteps} bước/ngày (đã tự điền sẵn, có thể nhập số khác).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedTextField(
                            value = stepsDraftInput,
                            onValueChange = { raw ->
                                stepsDraftInput = raw.filter { it.isDigit() }
                            },
                            label = { Text("Nhập số bước") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        stepsWarnings.forEach { w ->
                            Text(
                                w,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val parsedSteps = stepsDraftInput.toIntOrNull()
                        if (parsedSteps != null && parsedSteps > 0) {
                            profile = profile.copy(dailyStepsInput = parsedSteps)
                            val updatedSchedule = FitnessEngine.generateOptimizedSchedule(profile)
                            schedule = updatedSchedule
                            FitnessStorage.saveAll(context, profile, updatedSchedule, onboardingDone = true)
                            historyLogs = FitnessStorage.appendStepsLog(
                                context = context,
                                currentList = historyLogs,
                                dayLabel = currentDayLabel,
                                steps = parsedSteps
                            )
                        }
                        showStepsDialog = false
                    }) {
                        Text("OK")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showStepsDialog = false }) {
                        Text("Hủy")
                    }
                }
            )
        }

        if (showBlackoutStartAlert) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Text(
                        text = "HẾT GIỜ KHỞI ĐỘNG",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF5252),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "BẮT ĐẦU TẬP LUYỆN",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Đã hoàn tất 5 phút khởi động. Sẵn sàng vào set tập đầu tiên!",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFE0E0E0),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            stopAlarmAndVibration()
                            showBlackoutStartAlert = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF22C55E),
                            contentColor = Color.Black
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "TẮT CHUÔNG & BẮT ĐẦU NGAY",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        val finishedRestAlert = restFinishedAlert
        if (finishedRestAlert != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Text(
                        text = "HẾT GIỜ NGHỈ GIỮA SET",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF5252),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "VÀO SET TẬP TIẾP THEO",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${finishedRestAlert.exerciseName}\nĐã trừ 1 set • Còn ${finishedRestAlert.remainingSetsAfterDeduction} set",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFE0E0E0),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            stopAlarmAndVibration()
                            restFinishedAlert = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFEF4444),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "DỪNG & TẮT CHUÔNG",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        val activeWaterBlackout = blackoutWaterAlertSlot
        if (activeWaterBlackout != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Text(
                        text = "💧 ĐẾN GIỜ UỐNG NƯỚC!",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF38BDF8),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Mốc ${formatMinutesOfDay(activeWaterBlackout.minutesFromMidnight)} • Khuyến nghị ~${activeWaterBlackout.recommendedMl} ml",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = activeWaterBlackout.note,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFE0E0E0),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            stopAlarmAndVibration()
                            val nowMin = currentMinutesOfDay()
                            val nowStr = formatMinutesOfDay(nowMin)
                            waterIntakeEntries.add(
                                0,
                                WaterIntakeEntry(
                                    timeLabel = nowStr,
                                    amountMl = activeWaterBlackout.recommendedMl,
                                    timestampMillis = System.currentTimeMillis()
                                )
                            )
                            persistHealthRecords()
                            blackoutWaterAlertSlot = null
                            currentTab = AppPrimaryTab.WORKOUT_HUB
                            workoutSubMode = 1
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF0284C7),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "💧 Đã uống (~${activeWaterBlackout.recommendedMl} ml) & Tắt chuông",
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            stopAlarmAndVibration()
                            blackoutWaterAlertSlot = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tắt chuông", color = Color(0xFFCBD5E1))
                    }
                }
            }
        }

        if (blackoutSleepAlertVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Text(
                        text = "🌙 ĐẾN GIỜ ĐI NGỦ KHUYẾN NGHỊ!",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFC084FC),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Giờ đi ngủ mục tiêu: ${formatMinutesOfDay(effectiveBedtimeReminderMinutes)} • Dậy lúc ${formatMinutesOfDay(wakeTargetMinutes)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Mục tiêu ngủ ${String.format(Locale.getDefault(), "%.1f", targetSleepHours)} giờ/đêm để cơ bắp và hệ thần kinh phục hồi tốt nhất.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFE0E0E0),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            sleepSession.startSession(
                                nowMinutes = currentMinutesOfDay(),
                                onHideAlert = { blackoutSleepAlertVisible = false },
                                onTouchActivity = { ms ->
                                    lastUserActivityMillis = ms
                                    lastAodTouchMillis = ms
                                }
                            )
                            currentTab = AppPrimaryTab.WORKOUT_HUB
                            workoutSubMode = 2
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF7E22CE),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "🌙 Bắt đầu theo dõi giấc ngủ\n(Always-On Display)",
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }

        if (sleepSession.isLiveTracking) {
            var aodClockText by remember { mutableStateOf(formatMinutesOfDay(currentMinutesOfDay())) }
            LaunchedEffect(sleepSession.isLiveTracking) {
                while (sleepSession.isLiveTracking) {
                    aodClockText = formatMinutesOfDay(currentMinutesOfDay())
                    delay(5_000L)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        lastAodTouchMillis = System.currentTimeMillis()
                        sleepSession.isAodDimmed = false
                    }
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.alpha(if (sleepSession.isAodDimmed) 0.14f else 0.94f)
                ) {
                    Text(
                        text = aodClockText,
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Light,
                        color = Color(0xFFE2E8F0)
                    )
                    Text(
                        text = "🌙 ĐANG TRONG CHẾ ĐỘ THEO DÕI GIẤC NGỦ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF93C5FD),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Bắt đầu ngủ lúc: ${formatMinutesOfDay(sleepSession.liveStartMin)} • Tỉnh giấc: ${sleepSession.liveWakeEvents} lần",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (sleepSession.isAodDimmed) {
                            "Màn hình tự hạ sáng tiết kiệm pin — Chạm vào màn hình để hiển thị rõ AOD"
                        } else {
                            "Always-On Display: Màn hình sẽ tự giảm sáng sau 15 giây không chạm để tiết kiệm pin. Mở khóa lên luôn giữ màn hình này để bạn đối chiếu giờ chính xác."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            sleepSession.stopAndSaveSession(currentMinutesOfDay())
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1D4ED8),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "☀️ Tôi đã dậy — Ngừng theo dõi & Lưu kết quả",
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }

        if (showAddExerciseDialog) {
            val safeDay = schedule.getOrElse(selectedDayIndex) { schedule.first() }
            val filteredExercises = remember(selectedEquipmentFilter) {
                if (selectedEquipmentFilter == null) FitnessEngine.exerciseCatalog
                else FitnessEngine.exerciseCatalog.filter { it.equipment == selectedEquipmentFilter }
            }

            AlertDialog(
                onDismissRequest = { showAddExerciseDialog = false },
                title = { Text("Thêm bài vào ${safeDay.dayLabel}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedEquipmentFilter == null,
                                    onClick = { selectedEquipmentFilter = null },
                                    label = { Text("Tất cả") }
                                )
                            }
                            items(EquipmentCategory.entries) { eq ->
                                FilterChip(
                                    selected = selectedEquipmentFilter == eq,
                                    onClick = { selectedEquipmentFilter = eq },
                                    label = { Text(eq.label) }
                                )
                            }
                        }

                        LazyColumn(modifier = Modifier.heightIn(max = 340.dp)) {
                            items(filteredExercises) { ex ->
                                val customizedEx = ex.copy(
                                    repRange = FitnessEngine.resolveRepRangeForProfile(ex, profile),
                                    restSeconds = FitnessEngine.calculateRestSeconds(ex, profile)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            schedule = schedule.mapIndexed { dIdx, day ->
                                                if (dIdx == selectedDayIndex) {
                                                    day.copy(
                                                        isRestDay = false,
                                                        exercises = day.exercises + customizedEx
                                                    )
                                                } else day
                                            }
                                            persistSchedule()
                                            showAddExerciseDialog = false
                                        }
                                        .padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(customizedEx.nameVi, fontWeight = FontWeight.Medium)
                                        Text(
                                            "${customizedEx.equipment.label} • ${customizedEx.repRange} reps • Nghỉ ${customizedEx.restSeconds}s",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Text(
                                        customizedEx.primaryMuscle.label,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAddExerciseDialog = false }) {
                        Text("Đóng")
                    }
                }
            )
        }

        if (activeWheelTitle != null) {
            NumberWheelDialog(
                title = activeWheelTitle ?: "",
                range = activeWheelRange,
                initialValue = activeWheelCurrentValue,
                labelFormatter = activeWheelLabelFormatter,
                onDismiss = { activeWheelTitle = null },
                onConfirm = { picked ->
                    onWheelValueSelected(picked)
                    activeWheelTitle = null
                }
            )
        }
    }

    @Composable
    fun CombinedScheduleAndWorkoutContent(
        modifier: Modifier,
        profile: UserProfile,
        metrics: BodyMetricsResult,
        evaluation: ScheduleEvaluation,
        schedule: List<DayPlan>,
        selectedDayIndex: Int,
        onSelectDay: (Int) -> Unit,
        onOpenAddExercise: () -> Unit,
        onRemoveExercise: (Int) -> Unit,
        onChangeSets: (Int, Int) -> Unit,
        onToggleRestDay: () -> Unit,
        workoutStarted: Boolean,
        warmupSession: WarmupSession?,
        onStartWorkout: () -> Unit,
        onStopWorkout: () -> Unit,
        onAdjustWarmupSeconds: (Int) -> Unit,
        onSkipWarmupWithoutAlert: () -> Unit,
        activeRestSession: ActiveRestSession?,
        onExerciseClickedAfterSet: (Int, ExerciseItem) -> Unit,
        onAdjustRestSeconds: (Int) -> Unit,
        onSkipRestAndCompleteSet: () -> Unit,
        onCancelRestWithoutDeduction: () -> Unit,
        excessWarnings: List<String>,
        recommendedIntraWaterMl: Int,
        intraWorkoutWaterLoggedMl: Int,
        calibratedSweatRateMlPerHour: Double?,
        onOpenAddCardio: () -> Unit,
        onOpenStepsInput: () -> Unit,
        onOpenIntraWaterInput: () -> Unit,
        onGoHydration: () -> Unit,
        onGoSleep: () -> Unit
    ) {
        val pulseTransition = rememberInfiniteTransition(label = "timerPulse")
        val timerPulseScale by pulseTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseScale"
        )
        val lightColor = when (evaluation.trafficLight) {
            TrafficLight.GREEN -> Color(0xFF1B5E20)
            TrafficLight.YELLOW -> Color(0xFF795500)
            TrafficLight.RED -> Color(0xFF7F1D1D)
        }
        val resolvedOcc = FitnessEngine.resolveOccupation(profile)
        val currentDay = schedule.getOrElse(selectedDayIndex) { schedule.first() }

        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "${profile.gender.label} • ${profile.weightKg}kg • BFP ~${metrics.bodyFatPercent.roundToInt()}% • ${metrics.targetCalories.roundToInt()} kcal",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "${profile.experience.label} • ${resolvedOcc.label} • ~${metrics.effectiveDailySteps} bước/ngày",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = lightColor),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                evaluation.trafficLight.label,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "${evaluation.score}/100 điểm",
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Text(
                            "Gợi ý rep & nghỉ: ${metrics.recommendedRepRangeText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                        evaluation.warnings.forEach { w ->
                            Text(
                                "• $w",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                        evaluation.suggestions.forEach { s ->
                            Text(
                                "→ $s",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onGoHydration) {
                                Text("💧 Lịch nước", color = Color.White)
                            }
                            OutlinedButton(onClick = onGoSleep) {
                                Text("🌙 Giấc ngủ", color = Color.White)
                            }
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(schedule) { idx, day ->
                        FilterChip(
                            selected = idx == selectedDayIndex,
                            onClick = { onSelectDay(idx) },
                            label = { Text(day.dayLabel) }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${currentDay.dayLabel}: ${currentDay.title}",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (workoutStarted) "Đang tập — nhấn bài sau khi xong 1 set"
                            else if (currentDay.isRestDay) "Trạng thái: Ngày nghỉ"
                            else "Tổng số set: ${currentDay.exercises.sumOf { it.sets }} set",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!workoutStarted) {
                            Button(
                                onClick = onStartWorkout,
                                enabled = !currentDay.isRestDay && currentDay.exercises.isNotEmpty()
                            ) {
                                Text("Bắt đầu")
                            }
                        } else {
                            OutlinedButton(onClick = onStopWorkout) {
                                Text("Kết thúc")
                            }
                        }
                        OutlinedButton(onClick = onToggleRestDay) {
                            Text(if (currentDay.isRestDay) "Bỏ nghỉ" else "Nghỉ")
                        }
                        Button(onClick = onOpenAddExercise) {
                            Text("+ Bài")
                        }
                    }
                }
            }

            if (warmupSession != null) {
                item {
                    val mins = warmupSession.remainingSeconds / 60
                    val secs = warmupSession.remainingSeconds % 60
                    val formattedWarmup = String.format(Locale.getDefault(), "%02d:%02d", mins, secs)

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF7C2D12)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "ĐẾM NGƯỢC KHỞI ĐỘNG (5 PHÚT)",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                            Text(
                                formattedWarmup,
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = timerPulseScale
                                    scaleY = timerPulseScale
                                }
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onAdjustWarmupSeconds(-15) }) {
                                    Text("-15s", color = Color.White)
                                }
                                OutlinedButton(onClick = { onAdjustWarmupSeconds(15) }) {
                                    Text("+15s", color = Color.White)
                                }
                                Button(
                                    onClick = onSkipWarmupWithoutAlert,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E))
                                ) { Text("Bỏ qua", color = Color.White) }
                            }
                        }
                    }
                }
            }

            if (activeRestSession != null) {
                item {
                    val mins = activeRestSession.remainingSeconds / 60
                    val secs = activeRestSession.remainingSeconds % 60
                    val formatted = String.format(Locale.getDefault(), "%02d:%02d", mins, secs)

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E3A8A)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "ĐANG NGHỈ NGƠI GIỮA SET",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                            Text(
                                activeRestSession.exerciseName,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                formatted,
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = timerPulseScale
                                    scaleY = timerPulseScale
                                }
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onAdjustRestSeconds(-15) }) {
                                    Text("-15s", color = Color.White)
                                }
                                OutlinedButton(onClick = { onAdjustRestSeconds(15) }) {
                                    Text("+15s", color = Color.White)
                                }
                                Button(
                                    onClick = onSkipRestAndCompleteSet,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D))
                                ) { Text("Bỏ qua (-1 set)", color = Color.White) }
                                TextButton(onClick = onCancelRestWithoutDeduction) {
                                    Text("Hủy", color = Color(0xFFFCA5A5))
                                }
                            }
                        }
                    }
                }
            }

            if (currentDay.isRestDay || currentDay.exercises.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(10.dp)
                            )
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Hôm nay là ngày nghỉ / chưa có bài tập. Bấm 'Bỏ nghỉ' hoặc '+ Bài' để thêm.")
                    }
                }
            } else {
                itemsIndexed(currentDay.exercises) { exIdx, ex ->
                    val isDone = ex.sets <= 0
                    val cardBgColor by animateColorAsState(
                        targetValue = if (isDone) Color(0xFF1B5E20) else MaterialTheme.colorScheme.surfaceVariant,
                        animationSpec = tween(durationMillis = 350),
                        label = "exerciseDoneColor"
                    )
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardBgColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isDone) {
                                onExerciseClickedAfterSet(exIdx, ex)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${exIdx + 1}. ${ex.nameVi}",
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDone) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "${ex.primaryMuscle.label} • ${ex.equipment.label} • ${ex.sets} set (${ex.repRange} reps) • Nghỉ ${ex.restSeconds}s",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isDone) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (workoutStarted) {
                                Text(
                                    if (isDone) "Xong" else "Còn ${ex.sets} set",
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDone) Color.White else MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    SmallFloatingActionButton(onClick = { onChangeSets(exIdx, -1) }) { Text("-") }
                                    Text("${ex.sets}", modifier = Modifier.padding(horizontal = 4.dp))
                                    SmallFloatingActionButton(onClick = { onChangeSets(exIdx, 1) }) { Text("+") }
                                    TextButton(onClick = { onRemoveExercise(exIdx) }) { Text("Xóa") }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Cuối buổi ${currentDay.dayLabel} — Bổ sung cardio, số bước & nước trong buổi",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            String.format(
                                Locale.getDefault(),
                                "Khuyến nghị: Cardio ~%d phút (Chạy %.1f km/h, dốc %d%% | Xe đạp Level %d) • Bước ~%d/ngày • Nước trong buổi ~%d ml.",
                                metrics.recommendedCardioMinutes,
                                metrics.recommendedTreadmillSpeedTenths.toDouble() / 10.0,
                                metrics.recommendedTreadmillIncline,
                                metrics.recommendedBikeLevel,
                                metrics.effectiveDailySteps,
                                recommendedIntraWaterMl
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (intraWorkoutWaterLoggedMl > 0 || calibratedSweatRateMlPerHour != null) {
                            Text(
                                String.format(
                                    Locale.getDefault(),
                                    "Đã ghi nhận nước trong buổi: %d ml%s",
                                    intraWorkoutWaterLoggedMl,
                                    calibratedSweatRateMlPerHour?.let { " • Sweat rate tự học: %.0f ml/h".format(it) } ?: ""
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        excessWarnings.forEach { w ->
                            Text(
                                w,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Button(
                            onClick = onOpenAddCardio,
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("+ Cardio cuối buổi (Xe đạp / Máy chạy)", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = onOpenStepsInput,
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("+ Nhập số bước chạy hôm nay", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = onOpenIntraWaterInput,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)


                        ) {
                            Text(
                                text = "💧 Nhập lượng nước đã uống trong buổi",
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun MacroProgressBarRow(
        icon: String,
        label: String,
        currentGrams: Int,
        targetGrams: Int,
        isDark: Boolean
    ) {
        val safeTarget = max(targetGrams, 1)
        val ratio = currentGrams.toFloat() / safeTarget.toFloat()
        val fillFraction = ratio.coerceIn(0f, 1f)
        val pct = (ratio * 100f).roundToInt()

        val barColor = when {
            currentGrams <= 0 -> if (isDark) Color(0xFF475569) else Color(0xFF94A3B8)
            ratio > 1.12f -> if (isDark) Color(0xFFEF4444) else Color(0xFFDC2626)
            ratio >= 0.75f -> if (isDark) Color(0xFF22C55E) else Color(0xFF16A34A)
            else -> if (isDark) Color(0xFFFACC15) else Color(0xFFD97706)
        }
        val statusText = when {
            currentGrams <= 0 -> "Chưa nạp"
            ratio > 1.12f -> "Vượt mức ($pct%)"
            ratio >= 0.75f -> "Đạt chuẩn ($pct%)"
            else -> "Đang lấp đầy ($pct%)"
        }

        val statusTextColor = when {
            currentGrams <= 0 -> if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
            ratio > 1.12f -> if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
            ratio >= 0.75f -> if (isDark) Color(0xFF86EFAC) else Color(0xFF15803D)
            else -> if (isDark) Color(0xFFFDE047) else Color(0xFFB45309)
        }


        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$icon $label: ${currentGrams}g / ${targetGrams}g",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = statusTextColor
                )
            }
            val trackColor = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
            val borderColor = barColor.copy(alpha = if (isDark) 0.65f else 0.55f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .border(1.dp, borderColor, RoundedCornerShape(999.dp))
                    .background(trackColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction = fillFraction)
                        .clip(RoundedCornerShape(999.dp))
                        .background(barColor)
                )
            }
        }
    }

    @Composable
    fun MealPlanAndTimingContent(
        modifier: Modifier,
        profile: UserProfile,
        defaultMetrics: BodyMetricsResult,
        schedule: List<DayPlan>,
        selectedDayIndex: Int,
        onSelectDay: (Int) -> Unit,
        periodPhase: TrainingPeriodPhase,
        onSelectPeriodPhase: (TrainingPeriodPhase) -> Unit,
        bmrFormula: BmrFormulaChoice,
        onSelectBmrFormula: (BmrFormulaChoice) -> Unit,
        manualBodyFatPercent: Double?,
        onManualBodyFatChange: (Double?) -> Unit,
        palBase: Double,
        onPalBaseChange: (Double) -> Unit,
        workoutStartMinutes: Int,
        workoutDurationMinutes: Int,
        hotHumidClimate: Boolean,
        targetSleepHours: Double,
        historyLogs: List<WorkoutHistoryLog>,
        mealIntakeEntries: List<MealIntakeEntry>,
        waterIntakeEntries: List<WaterIntakeEntry>,
        sleepLogs: List<SleepLogEntry>,
        onAddMealIntake: (MealIntakeEntry) -> Unit,
        onDeleteMealIntake: (String) -> Unit,
        onReplaceHealthDayRecords: (Long, List<MealIntakeEntry>, List<WaterIntakeEntry>, List<SleepLogEntry>) -> Unit,
        onDeleteHealthDay: (Long) -> Unit,
        onDeleteHealthWeek: (Long, Long) -> Unit,
        onOpenWheel: (String, IntRange, Int, ((Int) -> String)?, (Int) -> Unit) -> Unit
    ) {
        val locale = Locale.getDefault()
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val isDark = when (AppThemeController.mode.value) {
            ThemeModeOption.SYSTEM -> isSystemInDarkTheme()
            ThemeModeOption.LIGHT -> false
            ThemeModeOption.DARK -> true
        }

        var showBmrCalculatorDialog by remember { mutableStateOf(false) }

        var mealNameInput by remember { mutableStateOf("") }
        var mealCaloriesInput by remember { mutableStateOf("") }
        var mealProteinInput by remember { mutableStateOf("") }
        var mealCarbInput by remember { mutableStateOf("") }
        var mealFatInput by remember { mutableStateOf("") }
        var mealInputError by remember { mutableStateOf<String?>(null) }

        val activeDayPlan = schedule.getOrElse(selectedDayIndex) { schedule.first() }
        val isRestDay = activeDayPlan.isRestDay || activeDayPlan.exercises.isEmpty()

        val todayWorkoutKcal = remember(historyLogs) {
            val nowCal = Calendar.getInstance()
            val itemCal = Calendar.getInstance()
            val todayLogs = historyLogs.filter { lg ->
                itemCal.timeInMillis = lg.timestampMillis
                isSameDayCal(nowCal, itemCal)
            }
            val setsKcal = todayLogs.filter { it.logKind == HistoryLogKind.RESISTANCE_SET }.sumOf { it.completedSets } * 8
            val cardioKcal = todayLogs.filter { it.logKind == HistoryLogKind.CARDIO }.sumOf { it.cardioKcal }
            setsKcal + cardioKcal
        }

        val effectiveBfp = manualBodyFatPercent ?: defaultMetrics.bodyFatPercent
        val lbmKg = remember(profile, manualBodyFatPercent, defaultMetrics.bodyFatPercent) {
            calculateLbmKg(profile, manualBodyFatPercent, defaultMetrics.bodyFatPercent)
        }
        val bmrValue = remember(profile, bmrFormula, manualBodyFatPercent, defaultMetrics.bodyFatPercent) {
            calculateBmrKcal(profile, bmrFormula, manualBodyFatPercent, defaultMetrics.bodyFatPercent)
        }
        val targetCaloriesInt = remember(
            profile,
            activeDayPlan,
            periodPhase,
            bmrFormula,
            manualBodyFatPercent,
            defaultMetrics.bodyFatPercent,
            defaultMetrics.targetCalories,
            palBase,
            workoutDurationMinutes,
            todayWorkoutKcal
        ) {
            val isUsingEngineDefault =
                bmrFormula == BmrFormulaChoice.AUTO_BEST &&
                        manualBodyFatPercent == null &&
                        abs(palBase - 1.25) < 0.001 &&
                        workoutDurationMinutes == 60
            if (isUsingEngineDefault && profile.phase.name == periodPhase.name) {
                (defaultMetrics.targetCalories + (todayWorkoutKcal * 0.25)).roundToInt().coerceAtLeast(1100)
            } else {
                calculateTargetCaloriesForDay(
                    profile = profile,
                    dayPlan = activeDayPlan,
                    periodPhase = periodPhase,
                    bmrFormula = bmrFormula,
                    manualBfp = manualBodyFatPercent,
                    defaultBfp = defaultMetrics.bodyFatPercent,
                    palBase = palBase,
                    workoutDurationMinutes = workoutDurationMinutes,
                    loggedWorkoutKcal = todayWorkoutKcal
                )
            }
        }
        val (proteinGrams, carbGrams, fatGrams) = remember(
            profile,
            effectiveBfp,
            periodPhase,
            targetCaloriesInt
        ) {
            calculateRecommendedMacros(profile, effectiveBfp, periodPhase, targetCaloriesInt)
        }

        val todayMeals = remember(mealIntakeEntries.toList()) {
            val nowCal = Calendar.getInstance()
            val itemCal = Calendar.getInstance()
            mealIntakeEntries.filter { item ->
                itemCal.timeInMillis = item.timestampMillis
                isSameDayCal(nowCal, itemCal)
            }
        }
        val totalEatenCalories = remember(todayMeals) { todayMeals.sumOf { it.calories } }
        val totalEatenProtein = remember(todayMeals) { todayMeals.sumOf { it.proteinGrams } }
        val totalEatenCarb = remember(todayMeals) { todayMeals.sumOf { it.carbGrams } }
        val totalEatenFat = remember(todayMeals) { todayMeals.sumOf { it.fatGrams } }

        val remainingCalories = targetCaloriesInt - totalEatenCalories
        val calRatio = totalEatenCalories.toFloat() / max(targetCaloriesInt, 1).toFloat()
        val calProgress = calRatio.coerceIn(0f, 1f)
        val calBarColor = when {
            totalEatenCalories <= 0 -> MaterialTheme.colorScheme.primary
            calRatio > 1.12f -> MaterialTheme.colorScheme.error
            calRatio >= 0.85f -> Color(0xFF22C55E)
            else -> MaterialTheme.colorScheme.primary
        }

        val mealCount = when (periodPhase) {
            TrainingPeriodPhase.CUTTING -> 3
            TrainingPeriodPhase.HYPERTROPHY, TrainingPeriodPhase.STRENGTH_PEAKING, TrainingPeriodPhase.RECOMP -> 4
            TrainingPeriodPhase.DELOAD -> 3
        }
        val preWorkoutMin = ((workoutStartMinutes - 90) % 1440 + 1440) % 1440
        val postWorkoutMin = ((workoutStartMinutes + workoutDurationMinutes + 45) % 1440 + 1440) % 1440

        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
// 1. Tiêu đề + Nút nhỏ gọn có icon máy tính (🧮) để mở cấu hình & tính tự động BMR
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "🍽️ Dinh dưỡng & Năng lượng",
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            String.format(
                                locale,
                                "BMR tự động: %.0f kcal • BFP %.1f%%",
                                bmrValue,
                                effectiveBfp
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { showBmrCalculatorDialog = true },
                        modifier = Modifier.size(40.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("🧮", fontSize = 18.sp)
                    }
                }
            }

// 2. Chọn ngày áp dụng & giai đoạn
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(schedule) { idx, d ->
                            FilterChip(
                                selected = idx == selectedDayIndex,
                                onClick = { onSelectDay(idx) },
                                label = { Text(d.dayLabel) }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TrainingPeriodPhase.entries) { ph ->
                            FilterChip(
                                selected = periodPhase == ph,
                                onClick = { onSelectPeriodPhase(ph) },
                                label = { Text(ph.label) }
                            )
                        }
                    }
                }
            }

// 3. Nổi bật: Tiến độ Calo hôm nay & Khuyến nghị vs Đã nạp (kèm icon)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🔥 Tiến độ Calo hôm nay",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${(calRatio * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        val kcalBarColor = Color(0xFFEA580C) // Cam đậm nổi trên nền sáng
                        val kcalTrackColor = Color(0xFFD8D0E8) // Tím xám đậm hơn nền card để thấy rõ rãnh khi 0%
                        val kcalBorderColor = Color(0xFF7C3AED) // Viền tím/cam rõ nét

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .border(1.2.dp, kcalBorderColor.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                                .background(kcalTrackColor)
                        ) {
                            LinearProgressIndicator(
                                progress = { calProgress },
                                color = calBarColor,
                                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "🍽️ Đã nạp: $totalEatenCalories kcal",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "🎯 Khuyến nghị: $targetCaloriesInt kcal",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(
                            text = if (remainingCalories >= 0) {
                                "⚡ Còn lại cần nạp: $remainingCalories kcal • Tập luyện hôm nay: ~$todayWorkoutKcal kcal"
                            } else {
                                "⚠️ Đã vượt khuyến nghị ${abs(remainingCalories)} kcal • Tập luyện hôm nay: ~$todayWorkoutKcal kcal"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (remainingCalories >= 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

// 4. Thanh Macro lấp đầy tới đích khuyến nghị kèm màu sắc theo mức độ đã nạp
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, Color(0xFF059669), RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🥗 Macro hôm nay (Đã nạp / Khuyến nghị)",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "P ${proteinGrams}g • C ${carbGrams}g • F ${fatGrams}g",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        MacroProgressBarRow(
                            icon = "🥩",
                            label = "Đạm (Protein)",
                            currentGrams = totalEatenProtein,
                            targetGrams = proteinGrams,
                            isDark = isDark
                        )
                        MacroProgressBarRow(
                            icon = "🍚",
                            label = "Carb",
                            currentGrams = totalEatenCarb,
                            targetGrams = carbGrams,
                            isDark = isDark
                        )
                        MacroProgressBarRow(
                            icon = "🥑",
                            label = "Chất béo (Fat)",
                            currentGrams = totalEatenFat,
                            targetGrams = fatGrams,
                            isDark = isDark
                        )
                    }
                }
            }

// 5. Thêm món / bữa ăn hôm nay
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("➕ Thêm món / bữa ăn hôm nay", fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = mealNameInput,
                            onValueChange = {
                                mealNameInput = it
                                mealInputError = null
                            },
                            label = { Text("Tên món ăn / bữa ăn (ví dụ: Ức gà + gạo lứt)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = mealCaloriesInput,
                            onValueChange = { raw ->
                                mealCaloriesInput = raw.filter { ch -> ch.isDigit() }
                                mealInputError = null
                            },
                            label = { Text("Số kcal của bữa ăn (ví dụ: 550)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = mealProteinInput,
                                onValueChange = { raw -> mealProteinInput = raw.filter { ch -> ch.isDigit() } },
                                label = { Text("Đạm (g)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = mealCarbInput,
                                onValueChange = { raw -> mealCarbInput = raw.filter { ch -> ch.isDigit() } },
                                label = { Text("Carb (g)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = mealFatInput,
                                onValueChange = { raw -> mealFatInput = raw.filter { ch -> ch.isDigit() } },
                                label = { Text("Fat (g)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (mealInputError != null) {
                            Text(
                                mealInputError ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Button(
                            onClick = {
                                val parsedCal = mealCaloriesInput.trim().toIntOrNull()
                                if (parsedCal == null || parsedCal <= 0) {
                                    mealInputError = "Vui lòng nhập số kcal lớn hơn 0."
                                    return@Button
                                }
                                val finalName = mealNameInput.trim().ifEmpty { "Bữa ăn #${mealIntakeEntries.size + 1}" }
                                val finalPro = mealProteinInput.trim().toIntOrNull() ?: 0
                                val finalCarb = mealCarbInput.trim().toIntOrNull() ?: 0
                                val finalFat = mealFatInput.trim().toIntOrNull() ?: 0

                                onAddMealIntake(
                                    MealIntakeEntry(
                                        mealName = finalName,
                                        calories = parsedCal,
                                        proteinGrams = finalPro,
                                        carbGrams = finalCarb,
                                        fatGrams = finalFat,
                                        timeLabel = formatMinutesOfDay(currentMinutesOfDay())
                                    )
                                )
                                mealNameInput = ""
                                mealCaloriesInput = ""
                                mealProteinInput = ""
                                mealCarbInput = ""
                                mealFatInput = ""
                                mealInputError = null
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("+ Thêm vào thực đơn hôm nay", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (mealIntakeEntries.isNotEmpty()) {
                item {
                    Text("📋 Danh sách món / bữa ăn đã ghi nhận:", fontWeight = FontWeight.Bold)
                }
                items(mealIntakeEntries, key = { it.id }) { meal ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(meal.mealName, fontWeight = FontWeight.Bold)
                                Text(
                                    "${meal.timeLabel} • ${meal.calories} kcal • Đạm ${meal.proteinGrams}g • Carb ${meal.carbGrams}g • Fat ${meal.fatGrams}g",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            TextButton(onClick = { onDeleteMealIntake(meal.id) }) {
                                Text("Xóa", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("⏰ Nhịp bữa ăn & mốc quanh buổi tập", fontWeight = FontWeight.Bold)
                        Text("• Số bữa gợi ý: $mealCount bữa/ngày", style = MaterialTheme.typography.bodySmall)
                        if (isRestDay) {
                            Text("• Ngày nghỉ tập: chia đều lượng đạm & tinh bột hợp lý trong ngày, ưu tiên rau xanh và đủ nước.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text("• Bữa trước tập (60–120 phút trước): ~${formatMinutesOfDay(preWorkoutMin)}", style = MaterialTheme.typography.bodySmall)
                            Text("• Bữa sau tập (30–60 phút sau): ~${formatMinutesOfDay(postWorkoutMin)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

// Dialog máy tính BMR / BFP / LBM tự động từ số liệu cá nhân
        if (showBmrCalculatorDialog) {
            AlertDialog(
                onDismissRequest = { showBmrCalculatorDialog = false },
                title = { Text("🧮 Tính toán tự động BMR & Thể trạng") },
                text = {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 440.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = String.format(locale, "BMR: %.0f kcal/ngày", bmrValue),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = String.format(
                                            locale,
                                            "Mỡ cơ thể (BFP): %.1f%% • Khối nạc (LBM): %.1f kg",
                                            effectiveBfp,
                                            lbmKg
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Số liệu nguồn: ${profile.gender.label}, ${profile.age} tuổi, ${profile.heightCm} cm, ${profile.weightKg} kg",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        item {
                            Text(
                                "Chọn phương pháp tính BMR:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                BmrFormulaChoice.entries.forEach { f ->
                                    FilterChip(
                                        selected = bmrFormula == f,
                                        onClick = { onSelectBmrFormula(f) },
                                        label = { Text(f.label, style = MaterialTheme.typography.bodySmall) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        item {
                            WheelFieldButton(
                                label = "Tỷ lệ mỡ cơ thể (% BFP)",
                                valueText = String.format(
                                    locale,
                                    "%.1f%%%s",
                                    effectiveBfp,
                                    if (manualBodyFatPercent == null) " (Tự động)" else " (Tùy chỉnh)"
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                bordered = true,
                                onClick = {
                                    val initTenths = (effectiveBfp * 10.0).roundToInt().coerceIn(50, 500)
                                    onOpenWheel(
                                        "Mỡ cơ thể (50 = 5.0% .. 500 = 50.0%)",
                                        50..500,
                                        initTenths,
                                        { v -> String.format(locale, "%.1f%%", v.toDouble() / 10.0) }
                                    ) { v -> onManualBodyFatChange(v.toDouble() / 10.0) }
                                }
                            )
                            if (manualBodyFatPercent != null) {
                                TextButton(onClick = { onManualBodyFatChange(null) }) {
                                    Text("Dùng lại % BFP tự động theo hồ sơ")
                                }
                            }
                        }

                        item {
                            WheelFieldButton(
                                label = "Mức vận động nền (PAL)",
                                valueText = String.format(locale, "%.2f", palBase),
                                modifier = Modifier.fillMaxWidth(),
                                bordered = true,
                                onClick = {
                                    val initHundredths = (palBase * 100.0).roundToInt().coerceIn(115, 190)
                                    onOpenWheel(
                                        "PAL nền (115 = 1.15 .. 190 = 1.90)",
                                        115..190,
                                        initHundredths,
                                        { v -> String.format(locale, "%.2f", v.toDouble() / 100.0) }
                                    ) { v -> onPalBaseChange(v.toDouble() / 100.0) }
                                }
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { showBmrCalculatorDialog = false }) {
                        Text("Xong")
                    }
                }
            )
        }
    }

    @Composable
    private fun HealthDayEditorDialog(
        titleText: String,
        targetMillis: Long,
        recommendedCalories: Int,
        recommendedProteinG: Int,
        recommendedCarbG: Int,
        recommendedFatG: Int,
        recommendedWaterMl: Int,
        recommendedSleepHours: Double,
        workoutSetsOnThatDay: Int,
        workoutKcalOnThatDay: Int,
        existingMeals: List<MealIntakeEntry>,
        existingWaters: List<WaterIntakeEntry>,
        existingSleeps: List<SleepLogEntry>,
        onDismiss: () -> Unit,
        onConfirm: (List<MealIntakeEntry>, List<WaterIntakeEntry>, List<SleepLogEntry>) -> Unit,
        onOpenWheel: (String, IntRange, Int, ((Int) -> String)?, (Int) -> Unit) -> Unit
    ) {
        val locale = Locale.getDefault()
        val dateStr = remember(targetMillis) { SimpleDateFormat("dd/MM/yyyy", locale).format(Date(targetMillis)) }

        var calInput by remember {
            mutableStateOf(if (existingMeals.isNotEmpty()) existingMeals.sumOf { it.calories }.toString() else "")
        }
        var proteinInput by remember {
            mutableStateOf(existingMeals.sumOf { it.proteinGrams }.takeIf { it > 0 }?.toString() ?: "")
        }
        var carbInput by remember {
            mutableStateOf(existingMeals.sumOf { it.carbGrams }.takeIf { it > 0 }?.toString() ?: "")
        }
        var fatInput by remember {
            mutableStateOf(existingMeals.sumOf { it.fatGrams }.takeIf { it > 0 }?.toString() ?: "")
        }
        var waterInput by remember {
            mutableStateOf(if (existingWaters.isNotEmpty()) existingWaters.sumOf { it.amountMl }.toString() else "")
        }
        var sleepTenths by remember {
            val avgSleep = if (existingSleeps.isNotEmpty()) existingSleeps.map { it.tstHours }.average() else recommendedSleepHours
            mutableIntStateOf((avgSleep * 10.0).roundToInt().coerceIn(30, 120))
        }
        var sleepEffPercent by remember {
            val avgEff = if (existingSleeps.isNotEmpty()) existingSleeps.map { it.sleepEfficiencyPercent }.average().roundToInt() else 90
            mutableIntStateOf(avgEff.coerceIn(50, 100))
        }

        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text(
                    "$titleText ($dateStr)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    "Liên kết Tập luyện ngày $dateStr: $workoutSetsOnThatDay set tạ • ~$workoutKcalOnThatDay kcal tiêu hao",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "Để trống ô nào = hệ thống tự điền mức khuyến nghị: $recommendedCalories kcal (Đạm ${recommendedProteinG}g • Carb ${recommendedCarbG}g • Fat ${recommendedFatG}g) • Nước $recommendedWaterMl ml • Ngủ ${String.format(locale, "%.1fh", recommendedSleepHours)}.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = calInput,
                            onValueChange = { calInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Tổng Calo nạp (trống = $recommendedCalories kcal)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = proteinInput,
                                onValueChange = { proteinInput = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Đạm (${recommendedProteinG}g)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = carbInput,
                                onValueChange = { carbInput = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Carb (${recommendedCarbG}g)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = fatInput,
                                onValueChange = { fatInput = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Fat (${recommendedFatG}g)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = waterInput,
                            onValueChange = { waterInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Lượng nước uống (trống = $recommendedWaterMl ml)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WheelFieldButton(
                                label = "Giờ ngủ thực tế (TST)",
                                valueText = String.format(locale, "%.1f giờ", sleepTenths / 10.0),
                                modifier = Modifier.weight(1f),
                                bordered = true,
                                onClick = {
                                    onOpenWheel(
                                        "Giờ ngủ (30 = 3.0h .. 120 = 12.0h)",
                                        30..120,
                                        sleepTenths,
                                        { v -> String.format(locale, "%.1f giờ", v.toDouble() / 10.0) }
                                    ) { v -> sleepTenths = v }
                                }
                            )
                            WheelFieldButton(
                                label = "Hiệu suất giấc ngủ",
                                valueText = "$sleepEffPercent%",
                                modifier = Modifier.weight(1f),
                                bordered = true,
                                onClick = {
                                    onOpenWheel(
                                        "Hiệu suất giấc ngủ (%)",
                                        50..100,
                                        sleepEffPercent,
                                        { v -> "$v%" }
                                    ) { v -> sleepEffPercent = v }
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val finalCal = calInput.trim().toIntOrNull() ?: recommendedCalories
                    val finalPro = proteinInput.trim().toIntOrNull() ?: recommendedProteinG
                    val finalCarb = carbInput.trim().toIntOrNull() ?: recommendedCarbG
                    val finalFat = fatInput.trim().toIntOrNull() ?: recommendedFatG
                    val finalWater = waterInput.trim().toIntOrNull() ?: recommendedWaterMl

                    val tstMinutes = ((sleepTenths / 10.0) * 60.0).roundToInt()
                    val tibMinutes = ((tstMinutes.toDouble() / (sleepEffPercent.toDouble() / 100.0))).roundToInt()
                        .coerceAtLeast(tstMinutes + 10)
                    val wakeMin = 6 * 60 + 30
                    val inBedMin = ((wakeMin - tibMinutes) % 1440 + 1440) % 1440
                    val nonSleepMin = (tibMinutes - tstMinutes).coerceAtLeast(0)
                    val solMin = nonSleepMin / 2
                    val wasoMin = nonSleepMin - solMin

                    val newMeals = listOf(
                        MealIntakeEntry(
                            mealName = "Tổng thực đơn ngày ($dateStr)",
                            calories = finalCal,
                            proteinGrams = finalPro,
                            carbGrams = finalCarb,
                            fatGrams = finalFat,
                            timeLabel = "20:00",
                            timestampMillis = targetMillis
                        )
                    )
                    val newWaters = listOf(
                        WaterIntakeEntry(
                            timeLabel = "Cả ngày ($dateStr)",
                            amountMl = finalWater,
                            timestampMillis = targetMillis
                        )
                    )
                    val newSleeps = listOf(
                        SleepLogEntry(
                            dateLabel = "Giấc ngủ ($dateStr)",
                            inBedMinutesFromMidnight = inBedMin,
                            outOfBedMinutesFromMidnight = wakeMin,
                            solMinutes = solMin,
                            wasoMinutes = wasoMin,
                            targetSleepHours = recommendedSleepHours,
                            timestampMillis = targetMillis
                        )
                    )
                    onConfirm(newMeals, newWaters, newSleeps)
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Hủy")
                }
            }
        )
    }

    @Composable
    private fun WorkoutDayEditorDialog(
        titleText: String,
        targetMillis: Long,
        profile: UserProfile,
        metrics: BodyMetricsResult,
        existingLogs: List<WorkoutHistoryLog>,
        onDismiss: () -> Unit,
        onConfirm: (List<WorkoutHistoryLog>) -> Unit,
        onOpenWheel: (String, IntRange, Int, ((Int) -> String)?, (Int) -> Unit) -> Unit
    ) {
        val locale = Locale.getDefault()
        val dateStr = remember(targetMillis) { SimpleDateFormat("dd/MM/yyyy", locale).format(Date(targetMillis)) }
        val dayCode = remember(targetMillis) {
            dayCodeFromCal(Calendar.getInstance().apply { timeInMillis = targetMillis })
        }

        var selectedMuscle by remember { mutableStateOf(MuscleGroup.CHEST) }
        val muscleExercises = remember(selectedMuscle) {
            FitnessEngine.exerciseCatalog.filter { it.primaryMuscle == selectedMuscle }
        }

        val selectedExerciseSets = remember {
            mutableStateMapOf<String, Int>().apply {
                existingLogs.filter { it.logKind == HistoryLogKind.RESISTANCE_SET }.forEach { lg ->
                    val matched = FitnessEngine.exerciseCatalog.firstOrNull { it.nameVi == lg.exerciseName }
                    if (matched != null) {
                        this[matched.id] = (this[matched.id] ?: 0) + lg.completedSets
                    }
                }
            }
        }
        var showExercisePickerModal by remember { mutableStateOf(false) }

        val existingCardioMin = remember(existingLogs) {
            existingLogs.filter { it.logKind == HistoryLogKind.CARDIO }.sumOf { it.cardioMinutes }
        }
        val existingSteps = remember(existingLogs) {
            existingLogs.filter { it.logKind == HistoryLogKind.STEPS }.sumOf { it.stepsCount }
        }

        var optionalCardioMode by remember {
            mutableStateOf(if (existingCardioMin > 0) CardioSelectionMode.TREADMILL_ONLY else null)
        }
        var bfTreadMin by remember { mutableIntStateOf(if (existingCardioMin > 0) existingCardioMin else metrics.recommendedCardioMinutes) }
        var bfTreadSpeedTenths by remember { mutableIntStateOf(metrics.recommendedTreadmillSpeedTenths) }
        var bfTreadIncline by remember { mutableIntStateOf(metrics.recommendedTreadmillIncline) }
        var bfBikeMin by remember { mutableIntStateOf(metrics.recommendedCardioMinutes) }
        var bfBikeLevel by remember { mutableIntStateOf(metrics.recommendedBikeLevel) }
        var optionalStepsText by remember { mutableStateOf(if (existingSteps > 0) existingSteps.toString() else "") }

        val pickedExercisesSummary = remember(selectedExerciseSets.entries.toList()) {
            FitnessEngine.exerciseCatalog.filter { ex ->
                (selectedExerciseSets[ex.id] ?: 0) > 0
            }.map { ex -> ex to (selectedExerciseSets[ex.id] ?: 0) }
        }

        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text(
                    "$titleText ($dateStr)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 440.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            "1. Bài tập & Số set:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        WheelFieldButton(
                            label = "Nhấn để chọn / chỉnh danh sách bài tập",
                            valueText = if (pickedExercisesSummary.isEmpty()) {
                                "Chưa chọn bài nào (0 set)"
                            } else {
                                "Đã chọn ${pickedExercisesSummary.size} bài (${pickedExercisesSummary.sumOf { it.second }} set)"
                            },
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { showExercisePickerModal = true }
                        )

                        if (pickedExercisesSummary.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            pickedExercisesSummary.forEach { (ex, sets) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            MaterialTheme.colorScheme.secondaryContainer,
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        ex.nameVi,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "$sets set",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "2. Cardio:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (optionalCardioMode != null) {
                                TextButton(onClick = { optionalCardioMode = null }) {
                                    Text("Bỏ qua")
                                }
                            }
                        }
                        CardioSelectionMode.entries.forEach { mode ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { optionalCardioMode = mode }
                                    .padding(vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = optionalCardioMode == mode,
                                    onClick = { optionalCardioMode = mode }
                                )
                                Text(mode.label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        val addBfTread = optionalCardioMode == CardioSelectionMode.TREADMILL_ONLY || optionalCardioMode == CardioSelectionMode.BOTH
                        val addBfBike = optionalCardioMode == CardioSelectionMode.BIKE_ONLY || optionalCardioMode == CardioSelectionMode.BOTH

                        if (addBfTread) {
                            WheelFieldButton(
                                label = "Máy chạy — Phút",
                                valueText = "$bfTreadMin phút",
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    onOpenWheel("Phút chạy bộ", 1..60, bfTreadMin, { v -> "$v phút" }) { v -> bfTreadMin = v }
                                }
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            WheelFieldButton(
                                label = "Máy chạy — Tốc độ",
                                valueText = String.format(locale, "%.1f km/h", bfTreadSpeedTenths / 10.0),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    onOpenWheel(
                                        "Tốc độ (20..160)",
                                        20..160,
                                        bfTreadSpeedTenths,
                                        { v -> String.format(locale, "%.1f km/h", v.toDouble() / 10.0) }
                                    ) { v -> bfTreadSpeedTenths = v }
                                }
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            WheelFieldButton(
                                label = "Máy chạy — Độ dốc",
                                valueText = "$bfTreadIncline %",
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    onOpenWheel("Độ dốc (0..15%)", 0..15, bfTreadIncline, { v -> "$v%" }) { v -> bfTreadIncline = v }
                                }
                            )
                        }

                        if (addBfBike) {
                            Spacer(modifier = Modifier.height(4.dp))
                            WheelFieldButton(
                                label = "Máy đạp xe — Phút",
                                valueText = "$bfBikeMin phút",
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    onOpenWheel("Phút đạp xe", 1..60, bfBikeMin, { v -> "$v phút" }) { v -> bfBikeMin = v }
                                }
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            WheelFieldButton(
                                label = "Máy đạp xe — Level",
                                valueText = "Level $bfBikeLevel",
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    onOpenWheel("Level xe đạp (1..20)", 1..20, bfBikeLevel, { v -> "Level $v" }) { v -> bfBikeLevel = v }
                                }
                            )
                        }
                    }

                    item {
                        Text(
                            "3. Số bước chân:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedTextField(
                            value = optionalStepsText,
                            onValueChange = { optionalStepsText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Để trống nếu bỏ qua") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val out = mutableListOf<WorkoutHistoryLog>()
                    pickedExercisesSummary.forEach { (ex, setsCount) ->
                        out.add(
                            WorkoutHistoryLog(
                                id = UUID.randomUUID().toString(),
                                timestampMillis = targetMillis,
                                dayLabel = dayCode,
                                exerciseName = ex.nameVi,
                                muscleGroup = ex.primaryMuscle,
                                completedSets = setsCount,
                                repRange = FitnessEngine.resolveRepRangeForProfile(ex, profile),
                                logKind = HistoryLogKind.RESISTANCE_SET
                            )
                        )
                    }
                    val addBfTread = optionalCardioMode == CardioSelectionMode.TREADMILL_ONLY || optionalCardioMode == CardioSelectionMode.BOTH
                    val addBfBike = optionalCardioMode == CardioSelectionMode.BIKE_ONLY || optionalCardioMode == CardioSelectionMode.BOTH

                    if (addBfTread && bfTreadMin > 0) {
                        val sp = bfTreadSpeedTenths / 10.0
                        val kcal = FitnessEngine.estimateCardioCalories(
                            weightKg = profile.weightKg,
                            cardioType = CardioType.TREADMILL,
                            minutes = bfTreadMin,
                            speedKmh = sp,
                            inclinePercent = bfTreadIncline,
                            bikeLevel = bfBikeLevel
                        )
                        out.add(
                            WorkoutHistoryLog(
                                id = UUID.randomUUID().toString(),
                                timestampMillis = targetMillis,
                                dayLabel = dayCode,
                                exerciseName = String.format(
                                    locale,
                                    "Cardio Máy chạy • %dp • %.1f km/h • Dốc %d%%",
                                    bfTreadMin,
                                    sp,
                                    bfTreadIncline
                                ),
                                muscleGroup = MuscleGroup.LEGS,
                                completedSets = 0,
                                repRange = "$bfTreadMin phút",
                                logKind = HistoryLogKind.CARDIO,
                                cardioMinutes = bfTreadMin,
                                cardioKcal = kcal
                            )
                        )
                    }
                    if (addBfBike && bfBikeMin > 0) {
                        val kcal = FitnessEngine.estimateCardioCalories(
                            weightKg = profile.weightKg,
                            cardioType = CardioType.STATIONARY_BIKE,
                            minutes = bfBikeMin,
                            speedKmh = 5.0,
                            inclinePercent = 0,
                            bikeLevel = bfBikeLevel
                        )
                        out.add(
                            WorkoutHistoryLog(
                                id = UUID.randomUUID().toString(),
                                timestampMillis = targetMillis,
                                dayLabel = dayCode,
                                exerciseName = "Cardio Máy đạp xe • ${bfBikeMin}p • Level $bfBikeLevel",
                                muscleGroup = MuscleGroup.LEGS,
                                completedSets = 0,
                                repRange = "$bfBikeMin phút",
                                logKind = HistoryLogKind.CARDIO,
                                cardioMinutes = bfBikeMin,
                                cardioKcal = kcal
                            )
                        )
                    }
                    val parsedSteps = optionalStepsText.toIntOrNull()
                    if (parsedSteps != null && parsedSteps > 0) {
                        out.add(
                            WorkoutHistoryLog(
                                id = UUID.randomUUID().toString(),
                                timestampMillis = targetMillis,
                                dayLabel = dayCode,
                                exerciseName = "Bước chạy / đi bộ ($parsedSteps bước)",
                                muscleGroup = MuscleGroup.LEGS,
                                completedSets = 0,
                                repRange = "$parsedSteps bước",
                                logKind = HistoryLogKind.STEPS,
                                stepsCount = parsedSteps
                            )
                        )
                    }
                    onConfirm(out)
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Hủy")
                }
            }
        )

        if (showExercisePickerModal) {
            val draftMap = remember {
                mutableStateMapOf<String, Int>().apply { putAll(selectedExerciseSets) }
            }

            AlertDialog(
                onDismissRequest = { showExercisePickerModal = false },
                title = { Text("Chọn bài tập & Số set") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(MuscleGroup.entries) { m ->
                                FilterChip(
                                    selected = selectedMuscle == m,
                                    onClick = { selectedMuscle = m },
                                    label = { Text(m.label) }
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.heightIn(max = 340.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(muscleExercises, key = { it.id }) { ex ->
                                val currentSets = draftMap[ex.id] ?: 0
                                val isSelected = currentSets > 0

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            if (isSelected) draftMap.remove(ex.id) else draftMap[ex.id] = 3
                                        }
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = {
                                            if (isSelected) draftMap.remove(ex.id) else draftMap[ex.id] = 3
                                        }
                                    )
                                    Text(
                                        text = ex.nameVi,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                val next = (currentSets - 1).coerceAtLeast(0)
                                                if (next == 0) draftMap.remove(ex.id) else draftMap[ex.id] = next
                                            },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                            modifier = Modifier.height(30.dp).widthIn(min = 30.dp)
                                        ) { Text("-", fontWeight = FontWeight.Bold) }
                                        Text(
                                            text = "$currentSets set",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.widthIn(min = 38.dp),
                                            textAlign = TextAlign.Center
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                draftMap[ex.id] = (currentSets + 1).coerceAtMost(15)
                                            },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                            modifier = Modifier.height(30.dp).widthIn(min = 30.dp)
                                        ) { Text("+", fontWeight = FontWeight.Bold) }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        selectedExerciseSets.clear()
                        draftMap.filterValues { it > 0 }.forEach { (k, v) -> selectedExerciseSets[k] = v }
                        showExercisePickerModal = false
                    }) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = { showExercisePickerModal = false }) { Text("Hủy") }
                }
            )
        }
    }

    @Composable
    fun HealthJournalContent(
        modifier: Modifier,
        profile: UserProfile,
        defaultBfp: Double,
        schedule: List<DayPlan>,
        selectedDayIndex: Int,
        periodPhase: TrainingPeriodPhase,
        bmrFormula: BmrFormulaChoice,
        manualBodyFatPercent: Double?,
        palBase: Double,
        workoutDurationMinutes: Int,
        hotHumidClimate: Boolean,
        targetSleepHours: Double,
        historyLogs: List<WorkoutHistoryLog>,
        mealIntakeEntries: List<MealIntakeEntry>,
        waterIntakeEntries: List<WaterIntakeEntry>,
        sleepLogs: List<SleepLogEntry>,
        onReplaceHealthDayRecords: (Long, List<MealIntakeEntry>, List<WaterIntakeEntry>, List<SleepLogEntry>) -> Unit,
        onDeleteHealthDay: (Long) -> Unit,
        onDeleteHealthWeek: (Long, Long) -> Unit,
        onOpenWheel: (String, IntRange, Int, ((Int) -> String)?, (Int) -> Unit) -> Unit
    ) {
        var granularity by remember { mutableStateOf(HistoryGranularity.DAY) }
        val locale = Locale.getDefault()
        val dayFmt = remember { SimpleDateFormat("dd/MM/yyyy", locale) }
        val wkDayFmt = remember { SimpleDateFormat("EEE dd/MM", locale) }

        var showAddPastDayDialog by remember { mutableStateOf(false) }
        var pastDaysAgo by remember { mutableIntStateOf(1) }

        var showAddPastWeekDialog by remember { mutableStateOf(false) }
        var pastWeeksAgo by remember { mutableIntStateOf(1) }
        val extraWeekOffsets = remember { mutableStateListOf<Int>() }

        var editingDayMillis by remember { mutableStateOf<Long?>(null) }

        val expandedWeeks = remember { mutableStateMapOf<String, Boolean>() }
        val expandedMonths = remember { mutableStateMapOf<String, Boolean>() }
        val expandedYears = remember { mutableStateMapOf<Int, Boolean>() }

        val baseDayPlan = schedule.getOrElse(selectedDayIndex) { schedule.first() }
        val effectiveBfp = manualBodyFatPercent ?: defaultBfp

        fun buildSnapshotForCal(cal: Calendar, label: String): HealthDaySnapshot {
            val y = cal.get(Calendar.YEAR)
            val doy = cal.get(Calendar.DAY_OF_YEAR)
            val snapMillis = cal.timeInMillis

            val c = Calendar.getInstance()
            val meals = mealIntakeEntries.filter {
                c.timeInMillis = it.timestampMillis
                c.get(Calendar.YEAR) == y && c.get(Calendar.DAY_OF_YEAR) == doy
            }
            val waters = waterIntakeEntries.filter {
                c.timeInMillis = it.timestampMillis
                c.get(Calendar.YEAR) == y && c.get(Calendar.DAY_OF_YEAR) == doy
            }
            val sleeps = sleepLogs.filter {
                c.timeInMillis = it.timestampMillis
                c.get(Calendar.YEAR) == y && c.get(Calendar.DAY_OF_YEAR) == doy
            }
            val wLogs = historyLogs.filter {
                c.timeInMillis = it.timestampMillis
                c.get(Calendar.YEAR) == y && c.get(Calendar.DAY_OF_YEAR) == doy
            }

            val setsLogged = wLogs.filter { it.logKind == HistoryLogKind.RESISTANCE_SET }.sumOf { it.completedSets }
            val cardioMinLogged = wLogs.filter { it.logKind == HistoryLogKind.CARDIO }.sumOf { it.cardioMinutes }
            val cardioKcalLogged = wLogs.filter { it.logKind == HistoryLogKind.CARDIO }.sumOf { it.cardioKcal }
            val setsKcalLogged = (setsLogged * 8) + if (setsLogged > 0) (profile.weightKg * 3.5).roundToInt() else 0
            val totalWorkoutBurnedKcal = cardioKcalLogged + setsKcalLogged

            val calTarget = calculateTargetCaloriesForDay(
                profile = profile,
                dayPlan = baseDayPlan,
                periodPhase = periodPhase,
                bmrFormula = bmrFormula,
                manualBfp = manualBodyFatPercent,
                defaultBfp = defaultBfp,
                palBase = palBase,
                workoutDurationMinutes = workoutDurationMinutes,
                loggedWorkoutKcal = totalWorkoutBurnedKcal
            )
            val waterTargetMl = calculateDirectWaterTargetMl(
                profile = profile,
                dayPlan = baseDayPlan,
                periodPhase = periodPhase,
                workoutDurationMinutes = workoutDurationMinutes,
                hotHumidClimate = hotHumidClimate,
                loggedCardioMinutes = cardioMinLogged
            )
            val (recProG, _, _) = calculateRecommendedMacros(
                profile,
                effectiveBfp,
                periodPhase,
                calTarget
            )

            val eatenCal = meals.sumOf { it.calories }
            val proEaten = meals.sumOf { it.proteinGrams }
            val carbEaten = meals.sumOf { it.carbGrams }
            val fatEaten = meals.sumOf { it.fatGrams }
            val drunkMl = waters.sumOf { it.amountMl }
            val avgSleepH = if (sleeps.isNotEmpty()) sleeps.map { it.tstHours }.average() else null
            val avgEff = if (sleeps.isNotEmpty()) sleeps.map { it.sleepEfficiencyPercent }.average() else null

            val calScore = scoreCalorieAdherence(eatenCal, calTarget)
            val waterScore = scoreHydrationAdherence(drunkMl, waterTargetMl)
            val sleepScore = scoreSleepAdherence(avgSleepH, avgEff, targetSleepHours)

            val totalScore = ((0.35 * calScore) + (0.35 * waterScore) + (0.30 * sleepScore)).roundToInt().coerceIn(0, 100)
            val synergyScore = calculateWorkoutHealthSynergyScore(
                calScore = calScore,
                waterScore = waterScore,
                sleepScore = sleepScore,
                workoutSetsLogged = setsLogged,
                workoutBurnedKcal = totalWorkoutBurnedKcal,
                proteinEatenG = proEaten,
                proteinTargetG = recProG
            )
            val hasAny = eatenCal > 0 || drunkMl > 0 || sleeps.isNotEmpty()
            val isHealthy = hasAny && totalScore >= 70

            return HealthDaySnapshot(
                year = y,
                dayOfYear = doy,
                timestampMillis = snapMillis,
                label = label,
                caloriesEaten = eatenCal,
                proteinEatenG = proEaten,
                carbEatenG = carbEaten,
                fatEatenG = fatEaten,
                calorieTarget = calTarget,
                proteinTargetG = recProG,
                waterDrunkMl = drunkMl,
                waterTargetDirectMl = waterTargetMl,
                avgSleepHours = avgSleepH,
                avgSleepEfficiency = avgEff,
                workoutSetsLogged = setsLogged,
                workoutBurnedKcal = totalWorkoutBurnedKcal,
                healthScore = totalScore,
                synergyScore = synergyScore,
                isHealthyDay = isHealthy,
                hasAnyRecord = hasAny
            )
        }

        val todaySnap = remember(
            mealIntakeEntries.toList(),
            waterIntakeEntries.toList(),
            sleepLogs.toList(),
            historyLogs,
            periodPhase,
            bmrFormula,
            manualBodyFatPercent,
            palBase,
            workoutDurationMinutes,
            hotHumidClimate,
            targetSleepHours
        ) {
            val now = Calendar.getInstance()
            buildSnapshotForCal(now, "Hôm nay (${dayFmt.format(now.time)})")
        }

        val recordedDaySnapshots = remember(
            mealIntakeEntries.toList(),
            waterIntakeEntries.toList(),
            sleepLogs.toList(),
            historyLogs
        ) {
            val allMillis = (mealIntakeEntries.map { it.timestampMillis } +
                    waterIntakeEntries.map { it.timestampMillis } +
                    sleepLogs.map { it.timestampMillis } +
                    listOf(System.currentTimeMillis()))

            val distinctDays = linkedMapOf<String, Calendar>()
            allMillis.sortedDescending().forEach { ms ->
                val cal = Calendar.getInstance().apply {
                    timeInMillis = ms
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val key = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
                if (!distinctDays.containsKey(key)) {
                    distinctDays[key] = cal
                }
            }

            distinctDays.values.map { cal ->
                buildSnapshotForCal(cal, "${wkDayFmt.format(cal.time)}/${cal.get(Calendar.YEAR)}")
            }
        }

        val healthWeeksList = remember(
            mealIntakeEntries.toList(),
            waterIntakeEntries.toList(),
            sleepLogs.toList(),
            historyLogs,
            extraWeekOffsets.toList()
        ) {
            val baseMonday = Calendar.getInstance().apply {
                firstDayOfWeek = Calendar.MONDAY
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            }

            val weekOffsets = mutableSetOf(0)
            weekOffsets.addAll(extraWeekOffsets)

            val allTimestamps = mealIntakeEntries.map { it.timestampMillis } +
                    waterIntakeEntries.map { it.timestampMillis } +
                    sleepLogs.map { it.timestampMillis }
            allTimestamps.forEach { ms ->
                val diffDays = TimeUnit.MILLISECONDS.toDays(baseMonday.timeInMillis - ms).toInt()
                val offset = if (diffDays >= 0) (diffDays / 7) + 1 else 0
                weekOffsets.add(offset.coerceIn(0, 52))
            }

            weekOffsets.sorted().map { wOffset ->
                val wkStart = (baseMonday.clone() as Calendar).apply { add(Calendar.WEEK_OF_YEAR, -wOffset) }
                val wkEnd = (wkStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
                val days = (0..6).map { dOff ->
                    val dCal = (wkStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dOff) }
                    buildSnapshotForCal(dCal, wkDayFmt.format(dCal.time))
                }
                val activeDays = days.filter { it.hasAnyRecord }
                val avgSc = if (activeDays.isNotEmpty()) activeDays.map { it.healthScore }.average().roundToInt() else 0
                val avgSyn = if (activeDays.isNotEmpty()) activeDays.map { it.synergyScore }.average().roundToInt() else 0
                val healthyCnt = days.count { it.isHealthyDay }
                val sleepList = days.mapNotNull { it.avgSleepHours }

                val titlePrefix = if (wOffset == 0) "Tuần này" else "$wOffset tuần trước"
                HealthWeekBucket(
                    weekLabel = titlePrefix,
                    dateRangeLabel = "${dayFmt.format(wkStart.time)} – ${dayFmt.format(wkEnd.time)}",
                    startMillis = wkStart.timeInMillis - TimeUnit.HOURS.toMillis(12),
                    days = days,
                    avgScore = avgSc,
                    avgSynergy = avgSyn,
                    totalCalories = days.sumOf { it.caloriesEaten },
                    totalWaterMl = days.sumOf { it.waterDrunkMl },
                    avgSleepHours = if (sleepList.isNotEmpty()) sleepList.average() else null,
                    healthyDaysCount = healthyCnt,
                    isMet = avgSc >= 70 && healthyCnt >= 3
                )
            }
        }

        val healthMonthsList = remember(
            mealIntakeEntries.toList(),
            waterIntakeEntries.toList(),
            sleepLogs.toList(),
            historyLogs
        ) {
            val now = Calendar.getInstance()
            val y = now.get(Calendar.YEAR)
            (0..11).map { mIdx ->
                val mCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, y)
                    set(Calendar.MONTH, mIdx)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val maxD = mCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val weeksInM = mutableListOf<HealthWeekBucket>()
                var dCursor = 1
                var wNum = 1
                while (dCursor <= maxD) {
                    val sD = dCursor
                    val eD = (dCursor + 6).coerceAtMost(maxD)
                    val wDays = (sD..eD).map { d ->
                        val dc = Calendar.getInstance().apply {
                            set(Calendar.YEAR, y)
                            set(Calendar.MONTH, mIdx)
                            set(Calendar.DAY_OF_MONTH, d)
                            set(Calendar.HOUR_OF_DAY, 12)
                        }
                        buildSnapshotForCal(dc, String.format(locale, "%02d/%02d", d, mIdx + 1))
                    }
                    val active = wDays.filter { it.hasAnyRecord }
                    val avgSc = if (active.isNotEmpty()) active.map { it.healthScore }.average().roundToInt() else 0
                    val avgSyn = if (active.isNotEmpty()) active.map { it.synergyScore }.average().roundToInt() else 0
                    val hCnt = wDays.count { it.isHealthyDay }
                    val sl = wDays.mapNotNull { it.avgSleepHours }
                    weeksInM.add(
                        HealthWeekBucket(
                            weekLabel = "Tuần $wNum",
                            dateRangeLabel = String.format(locale, "%02d/%02d – %02d/%02d", sD, mIdx + 1, eD, mIdx + 1),
                            startMillis = wDays.first().timestampMillis,
                            days = wDays,
                            avgScore = avgSc,
                            avgSynergy = avgSyn,
                            totalCalories = wDays.sumOf { it.caloriesEaten },
                            totalWaterMl = wDays.sumOf { it.waterDrunkMl },
                            avgSleepHours = if (sl.isNotEmpty()) sl.average() else null,
                            healthyDaysCount = hCnt,
                            isMet = avgSc >= 70 && hCnt >= 2
                        )
                    )
                    dCursor += 7
                    wNum++
                }
                val allDaysInMonth = weeksInM.flatMap { it.days }
                val activeM = allDaysInMonth.filter { it.hasAnyRecord }
                val mAvgSc = if (activeM.isNotEmpty()) activeM.map { it.healthScore }.average().roundToInt() else 0
                val mHealthyCnt = allDaysInMonth.count { it.isHealthyDay }
                val mSl = allDaysInMonth.mapNotNull { it.avgSleepHours }

                HealthMonthBucket(
                    monthLabel = String.format(locale, "Tháng %02d/%d", mIdx + 1, y),
                    weeks = weeksInM,
                    healthyDaysCount = mHealthyCnt,
                    totalDays = maxD,
                    totalCalories = allDaysInMonth.sumOf { it.caloriesEaten },
                    totalWaterMl = allDaysInMonth.sumOf { it.waterDrunkMl },
                    avgSleepHours = if (mSl.isNotEmpty()) mSl.average() else null,
                    avgScore = mAvgSc,
                    isMet = mHealthyCnt >= 10
                )
            }
        }

        val healthYearsList = remember(healthMonthsList) {
            val nowYear = Calendar.getInstance().get(Calendar.YEAR)
            val okMonths = healthMonthsList.count { it.isMet }
            val activeM = healthMonthsList.filter { it.totalCalories > 0 || it.totalWaterMl > 0 || it.avgSleepHours != null }
            val avgYScore = if (activeM.isNotEmpty()) activeM.map { it.avgScore }.average().roundToInt() else 0
            val ySl = healthMonthsList.mapNotNull { it.avgSleepHours }
            listOf(
                HealthYearBucket(
                    year = nowYear,
                    yearLabel = "Năm $nowYear",
                    months = healthMonthsList,
                    okMonthsCount = okMonths,
                    totalCalories = healthMonthsList.sumOf { it.totalCalories },
                    totalWaterMl = healthMonthsList.sumOf { it.totalWaterMl },
                    avgSleepHours = if (ySl.isNotEmpty()) ySl.average() else null,
                    avgScore = avgYScore,
                    isMet = okMonths >= 6
                )
            )
        }

        fun buildRecommendations(snap: HealthDaySnapshot): List<String> {
            val recs = mutableListOf<String>()
            if (snap.caloriesEaten <= 0) {
                recs.add("Dinh dưỡng: Chưa có dữ liệu calo — bấm '+ Nhập bổ sung ngày trước' hoặc nhập trong tab Dinh dưỡng.")
            } else {
                val diff = snap.caloriesEaten - snap.calorieTarget
                if (abs(diff) > 250) {
                    recs.add(
                        if (diff < 0) "Dinh dưỡng: Thiếu ${abs(diff)} kcal so với nhu cầu gắn với buổi tập (${snap.calorieTarget} kcal)."
                        else "Dinh dưỡng: Dư $diff kcal so với mục tiêu (${snap.calorieTarget} kcal)."
                    )
                } else {
                    recs.add("Dinh dưỡng: Calo (${snap.caloriesEaten}/${snap.calorieTarget} kcal) & Đạm (${snap.proteinEatenG}/${snap.proteinTargetG}g) cân bằng tốt với khối lượng tập.")
                }
            }

            if (snap.waterDrunkMl <= 0) {
                recs.add("Nước uống: Chưa ghi nhận nước — bổ sung đủ ${snap.waterTargetDirectMl} ml để tránh giảm sức bền.")
            } else if (snap.waterDrunkMl < (snap.waterTargetDirectMl * 0.75).roundToInt()) {
                recs.add("Nước uống: Mới đạt ${snap.waterDrunkMl}/${snap.waterTargetDirectMl} ml (đã tính cả bù mồ hôi tập luyện).")
            } else {
                recs.add("Nước uống: Đã đạt ${snap.waterDrunkMl}/${snap.waterTargetDirectMl} ml — duy trì hydrat hóa tốt.")
            }

            if (snap.avgSleepHours == null) {
                recs.add(
                    "Giấc ngủ: Chưa ghi nhận — cần ngủ ~${String.format(locale, "%.1fh", targetSleepHours)} để phục hồi cơ & hệ thần kinh."
                )
            } else if (snap.avgSleepHours < targetSleepHours - 0.5) {
                recs.add(
                    String.format(
                        locale,
                        "Giấc ngủ: %.1fh (mục tiêu %.1fh) — thiếu ngủ làm giảm phục hồi buổi tập (%d set).",
                        snap.avgSleepHours,
                        targetSleepHours,
                        snap.workoutSetsLogged
                    )
                )
            } else {
                recs.add(
                    String.format(
                        locale,
                        "Giấc ngủ: %.1fh — đảm bảo nền tảng phục hồi tối ưu.",
                        snap.avgSleepHours
                    )
                )
            }
            return recs
        }

        val greenBg = Color(0xFF14532D)
        val greenBorder = Color(0xFF22C55E)
        val greenText = Color(0xFF86EFAC)

        val redBg = Color(0xFF450A0A)
        val redBorder = Color(0xFFEF4444)
        val redText = Color(0xFFFCA5A5)

        val yellowBg = Color(0xFF713F12)
        val yellowBorder = Color(0xFFFACC15)
        val yellowText = Color(0xFFFEF08A)

        LazyColumn(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(HistoryGranularity.entries) { g ->
                        FilterChip(
                            selected = granularity == g,
                            onClick = { granularity = g },
                            label = { Text("Theo ${g.label}", maxLines = 1) }
                        )
                    }
                }
            }

            when (granularity) {
                HistoryGranularity.DAY -> {
                    item {
                        Button(
                            onClick = { showAddPastDayDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                "+ Nhập bổ sung ngày trước (Nước, Dinh dưỡng, Giấc ngủ)",
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    val (bg, bd, tc, statusLabel) = when {
                        todaySnap.healthScore >= 75 -> QuadStyle(greenBg, greenBorder, greenText, "TỐT (XANH)")
                        todaySnap.healthScore >= 50 -> QuadStyle(yellowBg, yellowBorder, yellowText, "CẦN CHÚ Ý (VÀNG)")
                        else -> QuadStyle(redBg, redBorder, redText, "CẢNH BÁO (ĐỎ)")
                    }
                    val recs = buildRecommendations(todaySnap)

                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = bg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, bd, RoundedCornerShape(12.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "SỨC KHOẺ NGÀY — ${todaySnap.label}",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "$statusLabel • ${todaySnap.healthScore}/100",
                                        fontWeight = FontWeight.ExtraBold,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tc,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                Text(
                                    "• Liên kết Tập luyện ↔ Sức khoẻ: ${todaySnap.workoutSetsLogged} set (~${todaySnap.workoutBurnedKcal} kcal) • Synergy ${todaySnap.synergyScore}/100",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tc
                                )
                                Text(
                                    "• Thực đơn: ${todaySnap.caloriesEaten} / ${todaySnap.calorieTarget} kcal (Đạm ${todaySnap.proteinEatenG}/${todaySnap.proteinTargetG}g)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White
                                )
                                Text(
                                    "• Nước uống: ${todaySnap.waterDrunkMl} / ${todaySnap.waterTargetDirectMl} ml",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White
                                )
                                Text(
                                    todaySnap.avgSleepHours?.let { h ->
                                        String.format(
                                            locale,
                                            "• Giấc ngủ: %.1fh (hiệu suất %.0f%%)",
                                            h,
                                            todaySnap.avgSleepEfficiency ?: 0.0
                                        )
                                    } ?: "• Giấc ngủ: Chưa ghi nhận hôm nay",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White
                                )
                                HorizontalDivider()
                                Text(
                                    "Khuyến nghị hiện tại:",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tc
                                )
                                recs.forEach { r ->
                                    Text(
                                        "→ $r",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            "Lịch sử theo ngày (nhấn vào ngày để sửa thông số hoặc xóa):",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    items(recordedDaySnapshots, key = { "${it.year}-${it.dayOfYear}" }) { snap ->
                        val sBg = if (snap.isHealthyDay) greenBg else redBg
                        val sBd = if (snap.isHealthyDay) greenBorder else redBorder
                        val sTc = if (snap.isHealthyDay) greenText else redText

                        Card(
                            colors = CardDefaults.cardColors(containerColor = sBg),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, sBd, RoundedCornerShape(10.dp))
                                .clickable { editingDayMillis = snap.timestampMillis }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        snap.label,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        "Calo: ${snap.caloriesEaten}/${snap.calorieTarget} kcal • Nước: ${snap.waterDrunkMl} ml • Ngủ: ${
                                            snap.avgSleepHours?.let { String.format(locale, "%.1fh", it) } ?: "--"
                                        }",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFE2E8F0)
                                    )
                                    Text(
                                        "Điểm: ${snap.healthScore}/100 • Liên kết tập: ${snap.synergyScore}/100 (Nhấn để sửa)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = sTc
                                    )
                                }
                                TextButton(onClick = { onDeleteHealthDay(snap.timestampMillis) }) {
                                    Text(
                                        "Xóa",
                                        color = Color(0xFFFCA5A5),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                HistoryGranularity.WEEK -> {
                    item {
                        Button(
                            onClick = { showAddPastWeekDialog = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                "+ Nhập bổ sung tuần trước đó",
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    item {
                        Text(
                            "Lịch sử gộp theo tuần (nhấn vào tuần để thu/mở danh sách ngày):",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    items(healthWeeksList, key = { it.dateRangeLabel }) { wk ->
                        val isExpanded = expandedWeeks[wk.dateRangeLabel] == true
                        val wBg = if (wk.isMet) greenBg else redBg
                        val wBd = if (wk.isMet) greenBorder else redBorder
                        val wTc = if (wk.isMet) greenText else redText

                        Card(
                            colors = CardDefaults.cardColors(containerColor = wBg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.2.dp, wBd, RoundedCornerShape(12.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedWeeks[wk.dateRangeLabel] = !isExpanded },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${if (isExpanded) "▼" else "▶"} ${wk.weekLabel} (${wk.dateRangeLabel})",
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            "Điểm TB: ${wk.avgScore}/100 • Liên kết tập: ${wk.avgSynergy}/100 • Đạt ${wk.healthyDaysCount}/7 ngày",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = wTc
                                        )
                                        Text(
                                            "Calo: ${wk.totalCalories} kcal • Nước: ${wk.totalWaterMl} ml • Ngủ TB: ${
                                                wk.avgSleepHours?.let { String.format(locale, "%.1fh", it) } ?: "--"
                                            }",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFE2E8F0)
                                        )
                                    }
                                    TextButton(onClick = {
                                        onDeleteHealthWeek(
                                            wk.startMillis,
                                            wk.startMillis + TimeUnit.DAYS.toMillis(7)
                                        )
                                    }) {
                                        Text(
                                            "Xóa tuần",
                                            color = Color(0xFFFCA5A5),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                if (isExpanded) {
                                    HorizontalDivider()
                                    wk.days.forEach { dSnap ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    Color.Black.copy(alpha = 0.28f),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .clickable { editingDayMillis = dSnap.timestampMillis }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    dSnap.label,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White
                                                )
                                                Text(
                                                    "Calo: ${dSnap.caloriesEaten} kcal • Nước: ${dSnap.waterDrunkMl} ml • Ngủ: ${
                                                        dSnap.avgSleepHours?.let { String.format(locale, "%.1fh", it) } ?: "--"
                                                    } (${dSnap.healthScore}/100)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color(0xFFE2E8F0)
                                                )
                                            }
                                            TextButton(onClick = { onDeleteHealthDay(dSnap.timestampMillis) }) {
                                                Text("Xóa", color = Color(0xFFFCA5A5))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HistoryGranularity.MONTH -> {
                    item {
                        Text(
                            "Tổng hợp theo Tháng (tự động từ Ngày & Tuần — nhấn để thu/mở các Tuần):",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    items(healthMonthsList, key = { it.monthLabel }) { mBucket ->
                        val isMExpanded = expandedMonths[mBucket.monthLabel] == true
                        val mBg = if (mBucket.isMet) greenBg else redBg
                        val mBd = if (mBucket.isMet) greenBorder else redBorder
                        val mTc = if (mBucket.isMet) greenText else redText

                        Card(
                            colors = CardDefaults.cardColors(containerColor = mBg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, mBd, RoundedCornerShape(12.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedMonths[mBucket.monthLabel] = !isMExpanded },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${if (isMExpanded) "▼" else "▶"} ${mBucket.monthLabel}",
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            "Đạt chuẩn: ${mBucket.healthyDaysCount}/${mBucket.totalDays} ngày • Calo: ${mBucket.totalCalories} kcal • Nước: ${mBucket.totalWaterMl} ml",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFE2E8F0)
                                        )
                                    }
                                    Text(
                                        "${mBucket.avgScore}/100",
                                        fontWeight = FontWeight.Bold,
                                        color = mTc
                                    )
                                }

                                if (isMExpanded) {
                                    HorizontalDivider()
                                    mBucket.weeks.forEach { wk ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    Color.Black.copy(alpha = 0.25f),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "${wk.weekLabel} (${wk.dateRangeLabel}): ${wk.healthyDaysCount} ngày đạt • ${wk.totalCalories} kcal • ${wk.totalWaterMl} ml",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                "${wk.avgScore}/100",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (wk.isMet) greenText else redText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HistoryGranularity.YEAR -> {
                    item {
                        Text(
                            "Tổng hợp theo Năm (tự động từ Tháng — nhấn để thu/mở 12 Tháng):",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    items(healthYearsList, key = { it.year }) { yBucket ->
                        val isYExpanded = expandedYears[yBucket.year] ?: true
                        val yBg = if (yBucket.isMet) greenBg else redBg
                        val yBd = if (yBucket.isMet) greenBorder else redBorder
                        val yTc = if (yBucket.isMet) greenText else redText

                        Card(
                            colors = CardDefaults.cardColors(containerColor = yBg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.2.dp, yBd, RoundedCornerShape(12.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedYears[yBucket.year] = !isYExpanded },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${if (isYExpanded) "▼" else "▶"} ${yBucket.yearLabel} (${yBucket.okMonthsCount}/12 tháng đạt chuẩn)",
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            "Tổng Calo năm: ${yBucket.totalCalories} kcal • Tổng Nước: ${yBucket.totalWaterMl} ml • Ngủ TB: ${
                                                yBucket.avgSleepHours?.let { String.format(locale, "%.1fh", it) } ?: "--"
                                            }",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFE2E8F0)
                                        )
                                    }
                                    Text(
                                        "${yBucket.avgScore}/100",
                                        fontWeight = FontWeight.Bold,
                                        color = yTc
                                    )
                                }

                                if (isYExpanded) {
                                    HorizontalDivider()
                                    yBucket.months.forEach { m ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    Color.Black.copy(alpha = 0.25f),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "${m.monthLabel}: ${m.healthyDaysCount}/${m.totalDays} ngày đạt • ${m.totalCalories} kcal • ${m.totalWaterMl} ml",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                "${m.avgScore}/100",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (m.isMet) greenText else redText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAddPastDayDialog) {
            AlertDialog(
                onDismissRequest = { showAddPastDayDialog = false },
                title = { Text("Bổ sung dữ liệu ngày trước") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Chọn ngày cần bổ sung (1 = Hôm qua, 2 = 2 ngày trước...):",
                            style = MaterialTheme.typography.bodySmall
                        )
                        WheelFieldButton(
                            label = "Số ngày trước hôm nay",
                            valueText = "$pastDaysAgo ngày trước",
                            modifier = Modifier.fillMaxWidth(),
                            bordered = true,
                            onClick = {
                                onOpenWheel("Chọn số ngày trước", 1..30, pastDaysAgo, { v -> "$v ngày trước" }) { v -> pastDaysAgo = v }
                            }
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val targetMs = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(pastDaysAgo.toLong())
                        showAddPastDayDialog = false
                        editingDayMillis = targetMs
                    }) { Text("Tiếp tục nhập") }
                },
                dismissButton = {
                    TextButton(onClick = { showAddPastDayDialog = false }) { Text("Hủy") }
                }
            )
        }

        if (showAddPastWeekDialog) {
            AlertDialog(
                onDismissRequest = { showAddPastWeekDialog = false },
                title = { Text("Bổ sung tuần trước đó") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Chọn tuần trước cần mở & nhập bổ sung (1 = 1 tuần trước...):",
                            style = MaterialTheme.typography.bodySmall
                        )
                        WheelFieldButton(
                            label = "Số tuần trước",
                            valueText = "$pastWeeksAgo tuần trước",
                            modifier = Modifier.fillMaxWidth(),
                            bordered = true,
                            onClick = {
                                onOpenWheel("Chọn số tuần trước", 1..12, pastWeeksAgo, { v -> "$v tuần trước" }) { v -> pastWeeksAgo = v }
                            }
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        if (!extraWeekOffsets.contains(pastWeeksAgo)) {
                            extraWeekOffsets.add(pastWeeksAgo)
                        }
                        val targetMs = System.currentTimeMillis() - TimeUnit.DAYS.toMillis((pastWeeksAgo * 7).toLong())
                        showAddPastWeekDialog = false
                        editingDayMillis = targetMs
                    }) { Text("Mở tuần & Nhập") }
                },
                dismissButton = {
                    TextButton(onClick = { showAddPastWeekDialog = false }) { Text("Hủy") }
                }
            )
        }

        val editMs = editingDayMillis
        if (editMs != null) {
            val editCal = Calendar.getInstance().apply { timeInMillis = editMs }
            val c = Calendar.getInstance()
            val dayMeals = mealIntakeEntries.filter {
                c.timeInMillis = it.timestampMillis
                isSameDayCal(editCal, c)
            }
            val dayWaters = waterIntakeEntries.filter {
                c.timeInMillis = it.timestampMillis
                isSameDayCal(editCal, c)
            }
            val daySleeps = sleepLogs.filter {
                c.timeInMillis = it.timestampMillis
                isSameDayCal(editCal, c)
            }
            val dayWLogs = historyLogs.filter {
                c.timeInMillis = it.timestampMillis
                isSameDayCal(editCal, c)
            }
            val daySets = dayWLogs.filter { it.logKind == HistoryLogKind.RESISTANCE_SET }.sumOf { it.completedSets }
            val dayCardioMin = dayWLogs.filter { it.logKind == HistoryLogKind.CARDIO }.sumOf { it.cardioMinutes }
            val dayCardioKcal = dayWLogs.filter { it.logKind == HistoryLogKind.CARDIO }.sumOf { it.cardioKcal }
            val daySetsKcal = (daySets * 8) + if (daySets > 0) (profile.weightKg * 3.5).roundToInt() else 0
            val dayBurnedKcal = dayCardioKcal + daySetsKcal

            val recCal = calculateTargetCaloriesForDay(
                profile = profile,
                dayPlan = baseDayPlan,
                periodPhase = periodPhase,
                bmrFormula = bmrFormula,
                manualBfp = manualBodyFatPercent,
                defaultBfp = defaultBfp,
                palBase = palBase,
                workoutDurationMinutes = workoutDurationMinutes,
                loggedWorkoutKcal = dayBurnedKcal
            )
            val recWater = calculateDirectWaterTargetMl(
                profile = profile,
                dayPlan = baseDayPlan,
                periodPhase = periodPhase,
                workoutDurationMinutes = workoutDurationMinutes,
                hotHumidClimate = hotHumidClimate,
                loggedCardioMinutes = dayCardioMin
            )
            val (recPro, recCarb, recFat) = calculateRecommendedMacros(
                profile,
                effectiveBfp,
                periodPhase,
                recCal
            )

            HealthDayEditorDialog(
                titleText = "Thông tin Sức khoẻ ngày",
                targetMillis = editMs,
                recommendedCalories = recCal,
                recommendedProteinG = recPro,
                recommendedCarbG = recCarb,
                recommendedFatG = recFat,
                recommendedWaterMl = recWater,
                recommendedSleepHours = targetSleepHours,
                workoutSetsOnThatDay = daySets,
                workoutKcalOnThatDay = dayBurnedKcal,
                existingMeals = dayMeals,
                existingWaters = dayWaters,
                existingSleeps = daySleeps,
                onDismiss = { editingDayMillis = null },
                onConfirm = { newM, newW, newS ->
                    onReplaceHealthDayRecords(editMs, newM, newW, newS)
                    editingDayMillis = null
                },
                onOpenWheel = onOpenWheel
            )
        }
    }

    @Composable
    fun WorkoutHistoryContent(
        modifier: Modifier,
        profile: UserProfile,
        metrics: BodyMetricsResult,
        targetDaysPerWeek: Int,
        historyLogs: List<WorkoutHistoryLog>,
        mealIntakeEntries: List<MealIntakeEntry>,
        waterIntakeEntries: List<WaterIntakeEntry>,
        sleepLogs: List<SleepLogEntry>,
        onDeleteSingleWorkoutLog: (String) -> Unit,
        onReplaceWorkoutDayLogs: (Long, List<WorkoutHistoryLog>) -> Unit,
        onDeleteWorkoutDayLogs: (Long) -> Unit,
        onDeleteWorkoutWeekLogs: (Long, Long) -> Unit,
        onOpenWheel: (String, IntRange, Int, ((Int) -> String)?, (Int) -> Unit) -> Unit
    ) {
        var granularity by remember { mutableStateOf(HistoryGranularity.DAY) }
        val locale = Locale.getDefault()
        val dayFmt = remember { SimpleDateFormat("dd/MM/yyyy", locale) }
        val wkDayFmt = remember { SimpleDateFormat("EEE dd/MM", locale) }

        var showAddPastDayDialog by remember { mutableStateOf(false) }
        var pastDaysAgo by remember { mutableIntStateOf(1) }

        var showAddPastWeekDialog by remember { mutableStateOf(false) }
        var pastWeeksAgo by remember { mutableIntStateOf(1) }
        val extraWeekOffsets = remember { mutableStateListOf<Int>() }

        var editingDayMillis by remember { mutableStateOf<Long?>(null) }

        val expandedWeeks = remember { mutableStateMapOf<String, Boolean>() }
        val expandedMonths = remember { mutableStateMapOf<String, Boolean>() }
        val expandedYears = remember { mutableStateMapOf<Int, Boolean>() }

        fun buildWorkoutDaySnapshot(cal: Calendar, label: String): WorkoutDaySnapshot {
            val y = cal.get(Calendar.YEAR)
            val doy = cal.get(Calendar.DAY_OF_YEAR)
            val c = Calendar.getInstance()
            val logs = historyLogs.filter {
                c.timeInMillis = it.timestampMillis
                c.get(Calendar.YEAR) == y && c.get(Calendar.DAY_OF_YEAR) == doy
            }
            val sets = logs.filter { it.logKind == HistoryLogKind.RESISTANCE_SET }.sumOf { it.completedSets }
            val cMin = logs.filter { it.logKind == HistoryLogKind.CARDIO }.sumOf { it.cardioMinutes }
            val cKcal = logs.filter { it.logKind == HistoryLogKind.CARDIO }.sumOf { it.cardioKcal }
            val steps = logs.filter { it.logKind == HistoryLogKind.STEPS }.sumOf { it.stepsCount }
            return WorkoutDaySnapshot(
                year = y,
                dayOfYear = doy,
                timestampMillis = cal.timeInMillis,
                label = label,
                logs = logs,
                totalSets = sets,
                cardioMinutes = cMin,
                cardioKcal = cKcal,
                steps = steps,
                isTrained = sets > 0 || cMin > 0 || steps > 0
            )
        }

        val todayWorkoutSnap = remember(historyLogs) {
            val now = Calendar.getInstance()
            buildWorkoutDaySnapshot(now, "Hôm nay (${dayFmt.format(now.time)})")
        }

        val recordedWorkoutDaySnaps = remember(historyLogs) {
            val allMillis = historyLogs.map { it.timestampMillis } + listOf(System.currentTimeMillis())
            val map = linkedMapOf<String, Calendar>()
            allMillis.sortedDescending().forEach { ms ->
                val cal = Calendar.getInstance().apply {
                    timeInMillis = ms
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val k = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
                if (!map.containsKey(k)) map[k] = cal
            }
            map.values.map { cal ->
                buildWorkoutDaySnapshot(cal, "${wkDayFmt.format(cal.time)}/${cal.get(Calendar.YEAR)}")
            }
        }

        val workoutWeeksList = remember(historyLogs, extraWeekOffsets.toList(), targetDaysPerWeek) {
            val baseMonday = Calendar.getInstance().apply {
                firstDayOfWeek = Calendar.MONDAY
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            }
            val offsets = mutableSetOf(0)
            offsets.addAll(extraWeekOffsets)
            historyLogs.forEach { lg ->
                val diffDays = TimeUnit.MILLISECONDS.toDays(baseMonday.timeInMillis - lg.timestampMillis).toInt()
                val off = if (diffDays >= 0) (diffDays / 7) + 1 else 0
                offsets.add(off.coerceIn(0, 52))
            }
            offsets.sorted().map { wOff ->
                val wkStart = (baseMonday.clone() as Calendar).apply { add(Calendar.WEEK_OF_YEAR, -wOff) }
                val wkEnd = (wkStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
                val days = (0..6).map { dOff ->
                    val dc = (wkStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dOff) }
                    buildWorkoutDaySnapshot(dc, wkDayFmt.format(dc.time))
                }
                val trainedCnt = days.count { it.isTrained }
                val reqDays = targetDaysPerWeek.coerceAtLeast(1)
                WorkoutWeekBucket(
                    weekLabel = if (wOff == 0) "Tuần này" else "$wOff tuần trước",
                    dateRangeLabel = "${dayFmt.format(wkStart.time)} – ${dayFmt.format(wkEnd.time)}",
                    startMillis = wkStart.timeInMillis - TimeUnit.HOURS.toMillis(12),
                    days = days,
                    trainedDaysCount = trainedCnt,
                    totalSets = days.sumOf { it.totalSets },
                    totalCardioMin = days.sumOf { it.cardioMinutes },
                    totalCardioKcal = days.sumOf { it.cardioKcal },
                    totalSteps = days.sumOf { it.steps },
                    isMet = trainedCnt >= reqDays
                )
            }
        }

        val workoutMonthsList = remember(historyLogs, targetDaysPerWeek) {
            val now = Calendar.getInstance()
            val y = now.get(Calendar.YEAR)
            val reqMonthlyDays = (targetDaysPerWeek * 4).coerceAtLeast(4)
            (0..11).map { mIdx ->
                val mCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, y)
                    set(Calendar.MONTH, mIdx)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val maxD = mCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val weeksInM = mutableListOf<WorkoutWeekBucket>()
                var dCursor = 1
                var wNum = 1
                while (dCursor <= maxD) {
                    val sD = dCursor
                    val eD = (dCursor + 6).coerceAtMost(maxD)
                    val wDays = (sD..eD).map { d ->
                        val dc = Calendar.getInstance().apply {
                            set(Calendar.YEAR, y)
                            set(Calendar.MONTH, mIdx)
                            set(Calendar.DAY_OF_MONTH, d)
                            set(Calendar.HOUR_OF_DAY, 12)
                        }
                        buildWorkoutDaySnapshot(dc, String.format(locale, "%02d/%02d", d, mIdx + 1))
                    }
                    val tCnt = wDays.count { it.isTrained }
                    weeksInM.add(
                        WorkoutWeekBucket(
                            weekLabel = "Tuần $wNum",
                            dateRangeLabel = String.format(locale, "%02d/%02d – %02d/%02d", sD, mIdx + 1, eD, mIdx + 1),
                            startMillis = wDays.first().timestampMillis,
                            days = wDays,
                            trainedDaysCount = tCnt,
                            totalSets = wDays.sumOf { it.totalSets },
                            totalCardioMin = wDays.sumOf { it.cardioMinutes },
                            totalCardioKcal = wDays.sumOf { it.cardioKcal },
                            totalSteps = wDays.sumOf { it.steps },
                            isMet = tCnt >= (targetDaysPerWeek / 2).coerceAtLeast(1)
                        )
                    )
                    dCursor += 7
                    wNum++
                }
                val allDaysM = weeksInM.flatMap { it.days }
                val mTrained = allDaysM.count { it.isTrained }
                WorkoutMonthBucket(
                    monthLabel = String.format(locale, "Tháng %02d/%d", mIdx + 1, y),
                    weeks = weeksInM,
                    trainedDaysCount = mTrained,
                    totalDays = maxD,
                    totalSets = allDaysM.sumOf { it.totalSets },
                    totalCardioMin = allDaysM.sumOf { it.cardioMinutes },
                    totalSteps = allDaysM.sumOf { it.steps },
                    isMet = mTrained >= reqMonthlyDays
                )
            }
        }

        val workoutYearsList = remember(workoutMonthsList) {
            val nowYear = Calendar.getInstance().get(Calendar.YEAR)
            val okMonths = workoutMonthsList.count { it.isMet }
            listOf(
                WorkoutYearBucket(
                    year = nowYear,
                    yearLabel = "Năm $nowYear",
                    months = workoutMonthsList,
                    okMonthsCount = okMonths,
                    totalSets = workoutMonthsList.sumOf { it.totalSets },
                    totalCardioMin = workoutMonthsList.sumOf { it.totalCardioMin },
                    totalSteps = workoutMonthsList.sumOf { it.totalSteps },
                    isMet = okMonths >= 6
                )
            )
        }

        val greenBg = Color(0xFF14532D)
        val greenBorder = Color(0xFF22C55E)
        val greenText = Color(0xFF86EFAC)
        val redBg = Color(0xFF450A0A)
        val redBorder = Color(0xFFEF4444)
        val redText = Color(0xFFFCA5A5)

        LazyColumn(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(HistoryGranularity.entries) { g ->
                        FilterChip(
                            selected = granularity == g,
                            onClick = { granularity = g },
                            label = { Text("Theo ${g.label}", maxLines = 1) }
                        )
                    }
                }
            }

            when (granularity) {
                HistoryGranularity.DAY -> {
                    item {
                        Button(
                            onClick = { showAddPastDayDialog = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                "+ Nhập bổ sung ngày trước (Bài tập, Cardio, Số bước)",
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    item {
                        val tBg = if (todayWorkoutSnap.isTrained) greenBg else redBg
                        val tBd = if (todayWorkoutSnap.isTrained) greenBorder else redBorder
                        val tTc = if (todayWorkoutSnap.isTrained) greenText else redText
                        Card(
                            colors = CardDefaults.cardColors(containerColor = tBg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, tBd, RoundedCornerShape(12.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "TẬP LUYỆN — ${todayWorkoutSnap.label}",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    "• Đã ghi nhận: ${todayWorkoutSnap.totalSets} set tạ • Cardio ${todayWorkoutSnap.cardioMinutes} phút (~${todayWorkoutSnap.cardioKcal} kcal) • ${todayWorkoutSnap.steps} bước",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tTc,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    items(recordedWorkoutDaySnaps, key = { "${it.year}-${it.dayOfYear}" }) { snap ->
                        val sBg = if (snap.isTrained) greenBg else redBg
                        val sBd = if (snap.isTrained) greenBorder else redBorder
                        val sTc = if (snap.isTrained) greenText else redText
                        Card(
                            colors = CardDefaults.cardColors(containerColor = sBg),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, sBd, RoundedCornerShape(10.dp))
                                .clickable { editingDayMillis = snap.timestampMillis }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(snap.label, fontWeight = FontWeight.Bold, color = Color.White)
                                        Text(
                                            "${snap.totalSets} set • Cardio ${snap.cardioMinutes}p • ${snap.steps} bước (Nhấn để sửa)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = sTc
                                        )
                                    }
                                    TextButton(onClick = { onDeleteWorkoutDayLogs(snap.timestampMillis) }) {
                                        Text("Xóa ngày", color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold)
                                    }
                                }
                                snap.logs.forEach { lg ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            when (lg.logKind) {
                                                HistoryLogKind.RESISTANCE_SET -> "• ${lg.exerciseName} (${lg.completedSets} set • ${lg.repRange})"
                                                HistoryLogKind.CARDIO -> "• ${lg.exerciseName} (~${lg.cardioKcal} kcal)"
                                                HistoryLogKind.STEPS -> "• ${lg.exerciseName}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = { onDeleteSingleWorkoutLog(lg.id) }) {
                                            Text("Xóa", color = Color(0xFFFCA5A5), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HistoryGranularity.WEEK -> {
                    item {
                        Button(
                            onClick = { showAddPastWeekDialog = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("+ Nhập bổ sung tuần trước đó", fontWeight = FontWeight.Bold)
                        }
                    }
                    items(workoutWeeksList, key = { it.dateRangeLabel }) { wk ->
                        val isExp = expandedWeeks[wk.dateRangeLabel] == true
                        val wBg = if (wk.isMet) greenBg else redBg
                        val wBd = if (wk.isMet) greenBorder else redBorder
                        val wTc = if (wk.isMet) greenText else redText
                        Card(
                            colors = CardDefaults.cardColors(containerColor = wBg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().border(1.2.dp, wBd, RoundedCornerShape(12.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { expandedWeeks[wk.dateRangeLabel] = !isExp },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${if (isExp) "▼" else "▶"} ${wk.weekLabel} (${wk.dateRangeLabel})", fontWeight = FontWeight.Bold, color = Color.White)
                                        Text(
                                            "Tập ${wk.trainedDaysCount}/$targetDaysPerWeek buổi • ${wk.totalSets} set • Cardio ${wk.totalCardioMin}p • ${wk.totalSteps} bước",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = wTc
                                        )
                                    }
                                    TextButton(onClick = {
                                        onDeleteWorkoutWeekLogs(wk.startMillis, wk.startMillis + TimeUnit.DAYS.toMillis(7))
                                    }) {
                                        Text("Xóa tuần", color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (isExp) {
                                    HorizontalDivider()
                                    wk.days.forEach { dSnap ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                                .clickable { editingDayMillis = dSnap.timestampMillis }
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "${dSnap.label}: ${dSnap.totalSets} set • Cardio ${dSnap.cardioMinutes}p • ${dSnap.steps} bước",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(if (dSnap.isTrained) "Đạt" else "Nghỉ", color = if (dSnap.isTrained) greenText else redText, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HistoryGranularity.MONTH -> {
                    items(workoutMonthsList, key = { it.monthLabel }) { mBucket ->
                        val isExp = expandedMonths[mBucket.monthLabel] == true
                        val mBg = if (mBucket.isMet) greenBg else redBg
                        val mBd = if (mBucket.isMet) greenBorder else redBorder
                        val mTc = if (mBucket.isMet) greenText else redText
                        Card(
                            colors = CardDefaults.cardColors(containerColor = mBg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, mBd, RoundedCornerShape(12.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { expandedMonths[mBucket.monthLabel] = !isExp },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${if (isExp) "▼" else "▶"} ${mBucket.monthLabel}", fontWeight = FontWeight.Bold, color = Color.White)
                                        Text(
                                            "Tập ${mBucket.trainedDaysCount}/${mBucket.totalDays} ngày • ${mBucket.totalSets} set • Cardio ${mBucket.totalCardioMin}p • ${mBucket.totalSteps} bước",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFE2E8F0)
                                        )
                                    }
                                    Text(if (mBucket.isMet) "ĐẠT" else "CHƯA ĐẠT", fontWeight = FontWeight.Bold, color = mTc)
                                }
                                if (isExp) {
                                    HorizontalDivider()
                                    mBucket.weeks.forEach { wk ->
                                        Text(
                                            "${wk.weekLabel} (${wk.dateRangeLabel}): ${wk.trainedDaysCount} ngày • ${wk.totalSets} set • Cardio ${wk.totalCardioMin}p",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HistoryGranularity.YEAR -> {
                    items(workoutYearsList, key = { it.year }) { yBucket ->
                        val isExp = expandedYears[yBucket.year] ?: true
                        val yBg = if (yBucket.isMet) greenBg else redBg
                        val yBd = if (yBucket.isMet) greenBorder else redBorder
                        val yTc = if (yBucket.isMet) greenText else redText
                        Card(
                            colors = CardDefaults.cardColors(containerColor = yBg),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().border(1.2.dp, yBd, RoundedCornerShape(12.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { expandedYears[yBucket.year] = !isExp },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${if (isExp) "▼" else "▶"} ${yBucket.yearLabel} (${yBucket.okMonthsCount}/12 tháng đạt)", fontWeight = FontWeight.Bold, color = Color.White)
                                        Text(
                                            "Tổng ${yBucket.totalSets} set • Cardio ${yBucket.totalCardioMin} phút • ${yBucket.totalSteps} bước",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFE2E8F0)
                                        )
                                    }
                                    Text(if (yBucket.isMet) "ĐẠT" else "CHƯA ĐẠT", fontWeight = FontWeight.Bold, color = yTc)
                                }
                                if (isExp) {
                                    HorizontalDivider()
                                    yBucket.months.forEach { m ->
                                        Text(
                                            "${m.monthLabel}: ${m.trainedDaysCount} ngày tập • ${m.totalSets} set • Cardio ${m.totalCardioMin}p",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAddPastDayDialog) {
            AlertDialog(
                onDismissRequest = { showAddPastDayDialog = false },
                title = { Text("Bổ sung buổi tập ngày trước") },
                text = {
                    WheelFieldButton(
                        label = "Số ngày trước hôm nay",
                        valueText = "$pastDaysAgo ngày trước",
                        modifier = Modifier.fillMaxWidth(),
                        bordered = true,
                        onClick = {
                            onOpenWheel("Chọn số ngày trước", 1..30, pastDaysAgo, { v -> "$v ngày trước" }) { v -> pastDaysAgo = v }
                        }
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        val ms = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(pastDaysAgo.toLong())
                        showAddPastDayDialog = false
                        editingDayMillis = ms
                    }) { Text("Tiếp tục nhập") }
                },
                dismissButton = {
                    TextButton(onClick = { showAddPastDayDialog = false }) { Text("Hủy") }
                }
            )
        }

        if (showAddPastWeekDialog) {
            AlertDialog(
                onDismissRequest = { showAddPastWeekDialog = false },
                title = { Text("Bổ sung tuần tập trước đó") },
                text = {
                    WheelFieldButton(
                        label = "Số tuần trước",
                        valueText = "$pastWeeksAgo tuần trước",
                        modifier = Modifier.fillMaxWidth(),
                        bordered = true,
                        onClick = {
                            onOpenWheel("Chọn số tuần trước", 1..12, pastWeeksAgo, { v -> "$v tuần trước" }) { v -> pastWeeksAgo = v }
                        }
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        if (!extraWeekOffsets.contains(pastWeeksAgo)) extraWeekOffsets.add(pastWeeksAgo)
                        val ms = System.currentTimeMillis() - TimeUnit.DAYS.toMillis((pastWeeksAgo * 7).toLong())
                        showAddPastWeekDialog = false
                        editingDayMillis = ms
                    }) { Text("Mở tuần & Nhập") }
                },
                dismissButton = {
                    TextButton(onClick = { showAddPastWeekDialog = false }) { Text("Hủy") }
                }
            )
        }

        val editMs = editingDayMillis
        if (editMs != null) {
            val editCal = Calendar.getInstance().apply { timeInMillis = editMs }
            val c = Calendar.getInstance()
            val dayLogs = historyLogs.filter {
                c.timeInMillis = it.timestampMillis
                isSameDayCal(editCal, c)
            }
            WorkoutDayEditorDialog(
                titleText = "Chỉnh sửa buổi tập",
                targetMillis = editMs,
                profile = profile,
                metrics = metrics,
                existingLogs = dayLogs,
                onDismiss = { editingDayMillis = null },
                onConfirm = { replacement ->
                    onReplaceWorkoutDayLogs(editMs, replacement)
                    editingDayMillis = null
                },
                onOpenWheel = onOpenWheel
            )
        }
    }
}
@Composable
fun HydrationAndReminderContent(
    modifier: Modifier,
    profile: UserProfile,
    schedule: List<DayPlan>,
    selectedDayIndex: Int,
    periodPhase: TrainingPeriodPhase,
    workoutStartMinutes: Int,
    onWorkoutStartMinutesChange: (Int) -> Unit,
    workoutDurationMinutes: Int,
    onWorkoutDurationMinutesChange: (Int) -> Unit,
    hotHumidClimate: Boolean,
    onHotHumidClimateChange: (Boolean) -> Unit,
    preWorkoutWeightKg: Double?,
    onPreWorkoutWeightChange: (Double?) -> Unit,
    postWorkoutWeightKg: Double?,
    onPostWorkoutWeightChange: (Double?) -> Unit,
    wakeTargetMinutes: Int,
    targetSleepHours: Double,
    cupSizeMl: Int,
    onCupSizeChange: (Int) -> Unit,
    totalDrunkTodayMl: Int,
    waterDrinkLogs: List<Triple<String, String, Int>>,
    onDeleteWaterLog: (String) -> Unit,
    hydrationFeedback: HydrationFeedbackBanner?,
    waterReminderEnabled: Boolean,
    onWaterReminderEnabledChange: (Boolean) -> Unit,
    onDrinkOneCup: () -> Unit,
    onOpenWheel: (String, IntRange, Int, ((Int) -> String)?, (Int) -> Unit) -> Unit
) {
    val locale = Locale.getDefault()
    val activeDayPlan = schedule.getOrElse(selectedDayIndex) { schedule.first() }
    val isRestDay = activeDayPlan.isRestDay || activeDayPlan.exercises.isEmpty()
    val effWorkoutMin = if (isRestDay) 0 else workoutDurationMinutes

    val baseWater = profile.weightKg.toDouble() * 35.0
    val workoutWater = (effWorkoutMin.toDouble() / 30.0) * 350.0
    val climateWater = if (hotHumidClimate) 400.0 else 0.0
    val mult = when {
        periodPhase == TrainingPeriodPhase.CUTTING || (!isRestDay && effWorkoutMin >= 60) -> 1.18
        periodPhase == TrainingPeriodPhase.DELOAD || isRestDay -> 1.0
        else -> 1.05
    }
    val totalWaterMl = ((baseWater + workoutWater + climateWater) * mult).roundToInt()
    val directWaterMl = (totalWaterMl.toDouble() * 0.80).roundToInt()
    val foodMoistureMl = (totalWaterMl - directWaterMl).coerceAtLeast(0)

    val sweatRateMlPerHour: Double? = if (preWorkoutWeightKg != null && postWorkoutWeightKg != null) {
        val hours = (effWorkoutMin.coerceAtLeast(30).toDouble()) / 60.0
        val lostMl = max(0.0, (preWorkoutWeightKg - postWorkoutWeightKg) * 1000.0)
        lostMl / hours
    } else null

    val waterSlots = remember(
        wakeTargetMinutes,
        targetSleepHours,
        directWaterMl,
        workoutStartMinutes,
        effWorkoutMin,
        isRestDay
    ) {
        buildDailyWaterSchedule(
            wakeMinutes = wakeTargetMinutes,
            targetSleepHours = targetSleepHours,
            directWaterMl = directWaterMl,
            workoutStartMinutes = workoutStartMinutes,
            workoutDurationMinutes = effWorkoutMin,
            isRestDay = isRestDay
        )
    }

    val progressFraction = (totalDrunkTodayMl.toFloat() / directWaterMl.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val remainingWaterMl = (directWaterMl - totalDrunkTodayMl).coerceAtLeast(0)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("💧 Nước uống hôm nay", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = waterReminderEnabled,
                            onCheckedChange = onWaterReminderEnabledChange
                        )
                    }
                    Text(
                        if (waterReminderEnabled) {
                            "Đang bật nhắc giờ uống nước (chuông + rung toàn màn hình khi tới mốc)"
                        } else {
                            "Đã tắt nhắc giờ uống nước"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val waterBlue = Color(0xFF0284C7)
                    val waterTrack = Color(0xFFBAE6FD)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .border(1.5.dp, waterBlue, RoundedCornerShape(999.dp))
                    ) {
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier.fillMaxSize(),
                            color = waterBlue,
                            trackColor = waterTrack
                        )
                    }
                    Text(
                        "Đã uống: $totalDrunkTodayMl ml / $directWaterMl ml (Nước lọc & đồ uống • Còn thiếu $remainingWaterMl ml)",
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Tổng nhu cầu nước cơ thể ước tính: $totalWaterMl ml (gồm ~$foodMoistureMl ml từ thực phẩm, rau quả & canh).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        if (isRestDay) {
                            "Ngày ${activeDayPlan.dayLabel}: Nghỉ tập • Khí hậu ${if (hotHumidClimate) "Nóng ẩm" else "Mát/Điều hòa"}."
                        } else {
                            "Ngày ${activeDayPlan.dayLabel}: Tập ${formatMinutesOfDay(workoutStartMinutes)} (${workoutDurationMinutes} phút) • Khí hậu ${if (hotHumidClimate) "Nóng ẩm" else "Mát/Điều hòa"}."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (sweatRateMlPerHour != null) {
                        Text(
                            String.format(
                                locale,
                                "Tốc độ mất mồ hôi đo thực tế: ~%.0f ml/giờ (Khuyến nghị bù 125–150%% lượng mất).",
                                sweatRateMlPerHour
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (hydrationFeedback != null) {
            item {
                val (fbBg, fbBd, fbTc) = when (hydrationFeedback.level) {
                    HydrationAlertLevel.GREEN -> Triple(Color(0xFF14532D), Color(0xFF22C55E), Color(0xFF86EFAC))
                    HydrationAlertLevel.YELLOW -> Triple(Color(0xFF713F12), Color(0xFFFACC15), Color(0xFFFEF08A))
                    HydrationAlertLevel.RED -> Triple(Color(0xFF450A0A), Color(0xFFEF4444), Color(0xFFFCA5A5))
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = fbBg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, fbBd, RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(hydrationFeedback.title, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(hydrationFeedback.message, style = MaterialTheme.typography.bodySmall, color = fbTc)
                        Text(
                            "Mốc giờ tiếp theo: ${hydrationFeedback.nextTimeLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("🥤 Ghi nhận ly nước nhanh", fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(150, 200, 250, 300, 350, 500)) { ml ->
                            FilterChip(
                                selected = cupSizeMl == ml,
                                onClick = { onCupSizeChange(ml) },
                                label = { Text("$ml ml") }
                            )
                        }
                    }
                    Button(
                        onClick = onDrinkOneCup,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            "💧 Đã uống 1 ly ($cupSizeMl ml) — Kiểm tra mốc giờ",
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("⚙️ Tham số buổi tập & khí hậu cho lịch nước", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WheelFieldButton(
                            label = "Giờ bắt đầu tập",
                            valueText = formatMinutesOfDay(workoutStartMinutes),
                            modifier = Modifier.weight(1f),
                            bordered = true,
                            onClick = {
                                onOpenWheel(
                                    "Giờ bắt đầu tập (0..1439)",
                                    0..1439,
                                    workoutStartMinutes,
                                    { v -> formatMinutesOfDay(v) }
                                ) { v -> onWorkoutStartMinutesChange(v) }
                            }
                        )
                        WheelFieldButton(
                            label = "Thời lượng tập",
                            valueText = "$workoutDurationMinutes phút",
                            modifier = Modifier.weight(1f),
                            bordered = true,
                            onClick = {
                                onOpenWheel(
                                    "Thời lượng tập (phút)",
                                    15..180,
                                    workoutDurationMinutes,
                                    { v -> "$v phút" }
                                ) { v -> onWorkoutDurationMinutesChange(v) }
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Môi trường nóng ẩm / ngoài trời (+400 ml)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = hotHumidClimate, onCheckedChange = onHotHumidClimateChange)
                    }

                    Text("⚖️ Cân trước & sau tập (tùy chọn — tính tốc độ mất mồ hôi)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WheelFieldButton(
                            label = "Trước tập",
                            valueText = preWorkoutWeightKg?.let { String.format(locale, "%.1f kg", it) } ?: "Chưa đo",
                            modifier = Modifier.weight(1f),
                            bordered = true,
                            onClick = {
                                val initTenths = ((preWorkoutWeightKg ?: profile.weightKg.toDouble()) * 10.0).roundToInt().coerceIn(350, 1800)
                                onOpenWheel(
                                    "Cân trước tập (350 = 35.0kg .. 1800 = 180.0kg)",
                                    350..1800,
                                    initTenths,
                                    { v -> String.format(locale, "%.1f kg", v.toDouble() / 10.0) }
                                ) { v -> onPreWorkoutWeightChange(v.toDouble() / 10.0) }
                            }
                        )
                        WheelFieldButton(
                            label = "Sau tập",
                            valueText = postWorkoutWeightKg?.let { String.format(locale, "%.1f kg", it) } ?: "Chưa đo",
                            modifier = Modifier.weight(1f),
                            bordered = true,
                            onClick = {
                                val initTenths = ((postWorkoutWeightKg ?: (preWorkoutWeightKg ?: profile.weightKg.toDouble())) * 10.0).roundToInt().coerceIn(350, 1800)
                                onOpenWheel(
                                    "Cân sau tập (350 = 35.0kg .. 1800 = 180.0kg)",
                                    350..1800,
                                    initTenths,
                                    { v -> String.format(locale, "%.1f kg", v.toDouble() / 10.0) }
                                ) { v -> onPostWorkoutWeightChange(v.toDouble() / 10.0) }
                            }
                        )
                    }
                }
            }
        }

        item {
            Text("🕒 Lịch uống nước chi tiết trong ngày (tự dừng trước giờ ngủ 60 phút):", fontWeight = FontWeight.Bold)
        }

        itemsIndexed(waterSlots) { idx, slot ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${idx + 1}. ${formatMinutesOfDay(slot.minutesFromMidnight)} — ~${slot.recommendedMl} ml",
                            fontWeight = FontWeight.Bold
                        )
                        Text(slot.note, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (waterDrinkLogs.isNotEmpty()) {
            item {
                Text("📋 Nhật ký các ly nước đã uống:", fontWeight = FontWeight.Bold)
            }
            items(waterDrinkLogs, key = { it.first }) { (id, tStr, amt) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("$tStr • Đã uống $amt ml", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onDeleteWaterLog(id) }) {
                        Text("Xóa", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
fun SleepTrackingContent(
    modifier: Modifier,
    periodPhase: TrainingPeriodPhase,
    wakeTargetMinutes: Int,
    onWakeTargetMinutesChange: (Int) -> Unit,
    bedtimeReminderMinutes: Int,
    onBedtimeReminderMinutesChange: (Int) -> Unit,
    targetSleepHours: Double,
    onTargetSleepHoursChange: (Double) -> Unit,
    sleepLogs: List<SleepLogEntry>,
    onAddSleepLog: (SleepLogEntry) -> Unit,
    onDeleteSleepLog: (String) -> Unit,
    isLiveTracking: Boolean,
    liveSleepWakeEvents: Int,
    sleepReminderEnabled: Boolean,
    onSleepReminderEnabledChange: (Boolean) -> Unit,
    onToggleLiveSleepTracking: () -> Unit,
    onOpenWheel: (String, IntRange, Int, ((Int) -> String)?, (Int) -> Unit) -> Unit
) {
    val locale = Locale.getDefault()
    val recommendedHours = when (periodPhase) {
        TrainingPeriodPhase.STRENGTH_PEAKING, TrainingPeriodPhase.HYPERTROPHY -> 8.5
        TrainingPeriodPhase.CUTTING, TrainingPeriodPhase.RECOMP -> 8.0
        TrainingPeriodPhase.DELOAD -> 8.0
    }

    var inBedMinutes by remember { mutableIntStateOf(22 * 60 + 30) }
    var outOfBedMinutes by remember { mutableIntStateOf(wakeTargetMinutes) }
    var solMinutes by remember { mutableIntStateOf(15) }
    var wasoMinutes by remember { mutableIntStateOf(10) }

    val draftTibHours = remember(inBedMinutes, outOfBedMinutes) {
        val diff = if (outOfBedMinutes >= inBedMinutes) {
            outOfBedMinutes - inBedMinutes
        } else {
            (1440 - inBedMinutes) + outOfBedMinutes
        }
        (diff.toDouble() / 60.0).coerceAtLeast(0.0)
    }
    val draftTstHours = (draftTibHours - ((solMinutes + wasoMinutes).toDouble() / 60.0)).coerceAtLeast(0.0)
    val draftEfficiency = if (draftTibHours > 0.0) ((draftTstHours / draftTibHours) * 100.0).coerceIn(0.0, 100.0) else 0.0
    val draftDebtHours = targetSleepHours - draftTstHours

    val latestLog = sleepLogs.firstOrNull()
    val avg7DaysTst = if (sleepLogs.isNotEmpty()) sleepLogs.take(7).map { it.tstHours }.average() else null
    val cumulative7DaysDebt = if (sleepLogs.isNotEmpty()) sleepLogs.take(7).sumOf { it.sleepDebtHours } else 0.0

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🌙 Giấc ngủ & Phục hồi", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = sleepReminderEnabled,
                            onCheckedChange = onSleepReminderEnabledChange
                        )
                    }
                    Text(
                        if (sleepReminderEnabled) {
                            "Đang bật nhắc giờ đi ngủ lúc ${formatMinutesOfDay(bedtimeReminderMinutes)} (chuông + rung toàn màn hình)"
                        } else {
                            "Đã tắt nhắc giờ đi ngủ"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        String.format(
                            locale,
                            "Mục tiêu hiện tại: %.1f giờ/đêm (Gợi ý cho giai đoạn %s: %.1f giờ).",
                            targetSleepHours,
                            periodPhase.label,
                            recommendedHours
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (latestLog != null) {
                        Text(
                            String.format(
                                locale,
                                "Giấc ngủ gần nhất: Ngủ thực tế %.1fh / Trên giường %.1fh • Hiệu suất %.0f%% • Nợ ngủ %+.1fh.",
                                latestLog.tstHours,
                                latestLog.tibHours,
                                latestLog.sleepEfficiencyPercent,
                                latestLog.sleepDebtHours
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (avg7DaysTst != null) {
                        Text(
                            String.format(
                                locale,
                                "TB 7 ngày: %.1fh/đêm • Nợ giấc ngủ cộng dồn: %+.1fh (Khuyến nghị ngủ bù thêm tối đa +1–2h/đêm, tránh ngủ bù quá dài làm lệch nhịp sinh học).",
                                avg7DaysTst,
                                cumulative7DaysDebt
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Button(
                        onClick = onToggleLiveSleepTracking,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            if (isLiveTracking) {
                                "☀️ Tôi đã dậy — Ngừng theo dõi & Lưu giấc ngủ (Tỉnh ${liveSleepWakeEvents} lần)"
                            } else {
                                "🌙 Bắt đầu theo dõi giấc ngủ ngay (Always-On Display)"
                            },
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        if (sleepReminderEnabled) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("⏰ Thiết lập giờ thức dậy & giờ nhắc đi ngủ", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WheelFieldButton(
                                label = "Giờ dậy mục tiêu",
                                valueText = formatMinutesOfDay(wakeTargetMinutes),
                                modifier = Modifier.weight(1f),
                                bordered = true,
                                onClick = {
                                    onOpenWheel(
                                        "Giờ dậy mục tiêu (0..1439)",
                                        0..1439,
                                        wakeTargetMinutes,
                                        { v -> formatMinutesOfDay(v) }
                                    ) { v -> onWakeTargetMinutesChange(v) }
                                }
                            )
                            WheelFieldButton(
                                label = "Mục tiêu giấc ngủ",
                                valueText = String.format(locale, "%.1f giờ", targetSleepHours),
                                modifier = Modifier.weight(1f),
                                bordered = true,
                                onClick = {
                                    val initTenths = (targetSleepHours * 10.0).roundToInt().coerceIn(50, 110)
                                    onOpenWheel(
                                        "Mục tiêu ngủ (50 = 5.0h .. 110 = 11.0h)",
                                        50..110,
                                        initTenths,
                                        { v -> String.format(locale, "%.1f giờ", v.toDouble() / 10.0) }
                                    ) { v -> onTargetSleepHoursChange(v.toDouble() / 10.0) }
                                }
                            )
                        }
                        WheelFieldButton(
                            label = "Giờ nhắc đi ngủ (chuông & rung)",
                            valueText = formatMinutesOfDay(bedtimeReminderMinutes),
                            modifier = Modifier.fillMaxWidth(),
                            bordered = true,
                            onClick = {
                                onOpenWheel(
                                    "Giờ nhắc đi ngủ (0..1439)",
                                    0..1439,
                                    bedtimeReminderMinutes,
                                    { v -> formatMinutesOfDay(v) }
                                ) { v -> onBedtimeReminderMinutesChange(v) }
                            }
                        )
                    }
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("📝 Ghi nhận giấc ngủ thủ công", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WheelFieldButton(
                            label = "Lên giường",
                            valueText = formatMinutesOfDay(inBedMinutes),
                            modifier = Modifier.weight(1f),
                            bordered = true,
                            onClick = {
                                onOpenWheel("Giờ lên giường", 0..1439, inBedMinutes, { v -> formatMinutesOfDay(v) }) { v -> inBedMinutes = v }
                            }
                        )
                        WheelFieldButton(
                            label = "Rời giường",
                            valueText = formatMinutesOfDay(outOfBedMinutes),
                            modifier = Modifier.weight(1f),
                            bordered = true,
                            onClick = {
                                onOpenWheel("Giờ rời giường", 0..1439, outOfBedMinutes, { v -> formatMinutesOfDay(v) }) { v -> outOfBedMinutes = v }
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WheelFieldButton(
                            label = "Thời gian trằn trọc (SOL)",
                            valueText = "$solMinutes phút",
                            modifier = Modifier.weight(1f),
                            bordered = true,
                            onClick = {
                                onOpenWheel("SOL — Phút trằn trọc để ngủ", 0..120, solMinutes, { v -> "$v phút" }) { v -> solMinutes = v }
                            }
                        )
                        WheelFieldButton(
                            label = "Tỉnh giấc giữa đêm (WASO)",
                            valueText = "$wasoMinutes phút",
                            modifier = Modifier.weight(1f),
                            bordered = true,
                            onClick = {
                                onOpenWheel("WASO — Phút tỉnh giấc giữa đêm", 0..180, wasoMinutes, { v -> "$v phút" }) { v -> wasoMinutes = v }
                            }
                        )
                    }

                    Text(
                        String.format(
                            locale,
                            "Ngủ thực tế (TST): %.1fh / Trên giường (TIB): %.1fh • Hiệu suất ngủ: %.0f%% • Nợ ngủ hôm nay: %+.1fh",
                            draftTstHours,
                            draftTibHours,
                            draftEfficiency,
                            draftDebtHours
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Button(
                        onClick = {
                            onAddSleepLog(
                                SleepLogEntry(
                                    dateLabel = "Giấc ngủ #${sleepLogs.size + 1}",
                                    inBedMinutesFromMidnight = inBedMinutes,
                                    outOfBedMinutesFromMidnight = outOfBedMinutes,
                                    solMinutes = solMinutes,
                                    wasoMinutes = wasoMinutes,
                                    targetSleepHours = targetSleepHours
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("+ Lưu bản ghi giấc ngủ", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (sleepLogs.isNotEmpty()) {
            item {
                Text("📋 Lịch sử giấc ngủ:", fontWeight = FontWeight.Bold)
            }
            items(sleepLogs, key = { it.id }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                String.format(
                                    locale,
                                    "%s • Ngủ %.1fh (Hiệu suất %.0f%%)",
                                    item.dateLabel,
                                    item.tstHours,
                                    item.sleepEfficiencyPercent
                                ),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                String.format(
                                    locale,
                                    "Lên giường %s → Dậy %s • SOL %dp • WASO %dp • Nợ ngủ %+.1fh",
                                    formatMinutesOfDay(item.inBedMinutesFromMidnight),
                                    formatMinutesOfDay(item.outOfBedMinutesFromMidnight),
                                    item.solMinutes,
                                    item.wasoMinutes,
                                    item.sleepDebtHours
                                ),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        TextButton(onClick = { onDeleteSleepLog(item.id) }) {
                            Text("Xóa", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsOptimizeContent(

    modifier: Modifier,
    themeMode: ThemeModeOption,
    onThemeModeChange: (ThemeModeOption) -> Unit,
    profile: UserProfile,
    onProfileChange: (UserProfile) -> Unit,
    onOpenWheel: (String, IntRange, Int, (Int) -> Unit) -> Unit,
    onSaveAndOptimize: () -> Unit
) {


    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val resolvedOcc = FitnessEngine.resolveOccupation(profile)
    val currentMetrics = remember(profile) { FitnessEngine.calculateBodyMetrics(profile) }
    val bodyAssessment = remember(profile, currentMetrics) {
        evaluateCurrentBodyStatus(profile, currentMetrics)
    }
    val (recommendedDays, recommendationReason) = remember(
        profile.experience, profile.phase, profile.injury, profile.occupation, profile.dailyStepsInput
    ) {
        FitnessEngine.recommendOptimalDaysPerWeek(profile.normalized())
    }
    val currentDays = profile.daysPerWeek.coerceIn(2, 6)
    val (statusContainerColor, statusBorderColor, statusBadgeColor) = when {
        bodyAssessment.score >= 75 -> Triple(
            Color(0xFFDCFCE7), // Xanh nhạt (tốt / cân đối)
            Color(0xFF16A34A), // Viền xanh lá
            Color(0xFF15803D) // Huy hiệu xanh đậm
        )
        bodyAssessment.score >= 50 -> Triple(
            Color(0xFFFEF9C3), // Vàng nhạt (trung bình / cần lưu ý)
            Color(0xFFCA8A04), // Viền vàng đậm
            Color(0xFFA16207) // Huy hiệu vàng nâu
        )
        else -> Triple(
            Color(0xFFFEE2E2), // Đỏ nhạt (cảnh báo / cần cải thiện)
            Color(0xFFDC2626), // Viền đỏ
            Color(0xFFB91C1C) // Huy hiệu đỏ đậm
        )
    }
    val statusBadgeTextColor = Color.White
    val statusContentColor = Color(0xFF111827) // Chữ tối dễ đọc trên nền xanh/vàng/đỏ nhạt

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Khuyến nghị khoa học: $recommendedDays buổi/tuần (tối thiểu 2 – tối đa 6)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = recommendationReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (currentDays != recommendedDays) {
                        OutlinedButton(
                            onClick = {
                                val updated = profile.copy(
                                    daysPerWeek = recommendedDays,
                                    equipmentPrefExplicitlyChosen = true
                                ).normalized()
                                onProfileChange(updated)
                                onSaveAndOptimize()
                            }
                        ) {
                            Text("Áp dụng $recommendedDays buổi & tạo lịch ngay")
                        }
                    }
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = statusContainerColor),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, statusBorderColor, RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🩺 Đánh giá thể trạng hiện tại",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = statusContentColor,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = statusBadgeColor,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${bodyAssessment.score}/100",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = statusBadgeTextColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)

                            )
                        }
                    }
// Các Text bên dưới dùng color = statusContentColor
                    Text(
                        text = bodyAssessment.statusTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusContentColor
                    )
                    Text(
                        text = bodyAssessment.conclusionText,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusContentColor
                    )
                    HorizontalDivider(color = statusContentColor.copy(alpha = 0.2f))
                    bodyAssessment.factorsBreakdown.forEach { line ->
                        Text(
                            text = "• $line",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusContentColor
                        )
                    }
                    if (profile.phase != bodyAssessment.inferredPhase) {
                        OutlinedButton(
                            onClick = {
                                onProfileChange(profile.copy(phase = bodyAssessment.inferredPhase))
                            },
                            border = BorderStroke(1.dp, statusBorderColor),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = "Áp dụng giai đoạn gợi ý: ${bodyAssessment.inferredPhase.label}",
                                color = statusContentColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("🎨 Giao diện ứng dụng", fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ThemeModeOption.entries) { modeOpt ->
                            FilterChip(
                                selected = themeMode == modeOpt,
                                onClick = { onThemeModeChange(modeOpt) },
                                label = { Text(modeOpt.label) }
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = profile.userName,
                onValueChange = { onProfileChange(profile.copy(userName = it)) },
                label = { Text("Tên của bạn") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Text("Giới tính", fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Gender.entries.forEach { g ->
                    FilterChip(
                        selected = profile.gender == g,
                        onClick = {
                            onProfileChange(
                                applyProfileChangeWithAutoCircumferences(
                                    current = profile,
                                    updated = profile.copy(gender = g)
                                )
                            )
                        },
                        label = { Text(g.label) }
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WheelFieldButton(
                    label = "Tuổi",
                    valueText = "${profile.age} tuổi",
                    modifier = Modifier.weight(1f),
                    bordered = true,
                    onClick = { onOpenWheel("Chọn Tuổi", 12..85, profile.age) { v -> onProfileChange(profile.copy(age = v)) } }
                )
                WheelFieldButton(
                    label = "Chiều cao",
                    valueText = "${profile.heightCm} cm",
                    modifier = Modifier.weight(1f),
                    bordered = true,
                    onClick = { onOpenWheel("Chọn Chiều cao (cm)", 130..220, profile.heightCm) { v -> onProfileChange(profile.copy(heightCm = v)) } }
                )
            }
        }

        item {
            WheelFieldButton(
                label = "Cân nặng",
                valueText = "${profile.weightKg} kg",
                modifier = Modifier.fillMaxWidth(),
                bordered = true,
                onClick = { onOpenWheel("Chọn Cân nặng (kg)", 35..180, profile.weightKg) { v -> onProfileChange(profile.copy(weightKg = v)) } }
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WheelFieldButton(
                    label = "Vòng cổ",
                    valueText = "${profile.neckCm} cm",
                    modifier = Modifier.weight(1f),
                    bordered = true,
                    onClick = { onOpenWheel("Chọn Vòng cổ (cm)", 25..65, profile.neckCm) { v -> onProfileChange(
                        profile.copy(
                            neckCm = v,
                            customMeasurementsExplicitlySet = true
                        ).normalized()
                    ) } }
                )
                WheelFieldButton(
                    label = "Vòng eo",
                    valueText = "${profile.waistCm} cm",
                    modifier = Modifier.weight(1f),
                    bordered = true,
                    onClick = {
                        onOpenWheel("Chọn Vòng eo (cm)", 50..140, profile.waistCm) { v ->
                            onProfileChange(
                                profile.copy(
                                    waistCm = v,
                                    customMeasurementsExplicitlySet = true
                                ).normalized()
                            )
                        }
                    }
                )
            }
        }

        item {
            WheelFieldButton(
                label = "Vòng hông",
                valueText = "${profile.hipCm} cm",
                modifier = Modifier.fillMaxWidth(),
                bordered = true,
                onClick = { onOpenWheel("Chọn Vòng hông (cm)", 50..160, profile.hipCm) { v -> profile.copy(
                    hipCm = v,
                    customMeasurementsExplicitlySet = true
                ).normalized() } }
            )
        }
        item {
            TextButton(
                onClick = {
                    val est = FitnessEngine.estimateCircumferences(profile)
                    onProfileChange(
                        profile.copy(
                            neckCm = est.neckCm,
                            waistCm = est.waistCm,
                            hipCm = est.hipCm,
                            customMeasurementsExplicitlySet = false
                        ).normalized()
                    )
                }
            ) {
                Text("Tự ước lượng 3 vòng theo thể trạng")
            }
        }

        item {
            Text("Trình độ tập luyện", fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ExperienceLevel.entries) { exp ->
                    FilterChip(
                        selected = profile.experience == exp,
                        onClick = { onProfileChange(profile.copy(experience = exp)) },
                        label = { Text(exp.label) }
                    )
                }
            }
        }

        item {
            Text("Giai đoạn mục tiêu", fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FitnessPhase.entries) { ph ->
                    FilterChip(
                        selected = profile.phase == ph,
                        onClick = { onProfileChange(profile.copy(phase = ph)) },
                        label = { Text(ph.label) }
                    )
                }
            }
        }

        item {
            Text("Vùng chấn thương cần tránh", fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(InjuryArea.entries) { inj ->
                    FilterChip(
                        selected = profile.injury == inj,
                        onClick = { onProfileChange(profile.copy(injury = inj)) },
                        label = { Text(inj.label) }
                    )
                }
            }
        }

        item {
            WheelFieldButton(
                label = "Số buổi tập mỗi tuần",
                valueText = "${profile.daysPerWeek} buổi / tuần",
                modifier = Modifier.fillMaxWidth(),
                bordered = true,
                onClick = {
                    onOpenWheel(
                        "Số buổi tập / tuần (2 - 6 buổi)",
                        2..6,
                        profile.daysPerWeek.coerceIn(2, 6)
                    ) { v ->
                        onProfileChange(profile.copy(daysPerWeek = v))
                    }
                }
            )
        }

        item {
            Text("Nghề nghiệp", fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(OccupationType.entries) { occ ->
                    FilterChip(
                        selected = resolvedOcc == occ,
                        onClick = { onProfileChange(profile.copy(occupation = occ)) },
                        label = { Text(occ.label) }
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = profile.dailyStepsInput?.toString() ?: "",
                onValueChange = { raw ->
                    onProfileChange(profile.copy(dailyStepsInput = raw.filter { it.isDigit() }.toIntOrNull()))
                },
                label = { Text("Số bước/ngày (để trống = tự ước lượng)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = profile.medicalHistory,
                onValueChange = { onProfileChange(profile.copy(medicalHistory = it)) },
                label = { Text("Bệnh nền / lưu ý sức khỏe (nếu có)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Text("Ưu tiên thiết bị", fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                EquipmentPreference.entries.forEach { pref ->
                    FilterChip(
                        selected = profile.equipmentPreference == pref,
                        onClick = {
                            onProfileChange(
                                profile.copy(
                                    equipmentPreference = pref,
                                    equipmentPrefExplicitlyChosen = true
                                )
                            )
                        },
                        label = { Text(pref.label) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Button(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    onSaveAndOptimize()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Lưu & Tối ưu lại lịch tập", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun WheelFieldButton(
    label: String,
    valueText: String,
    modifier: Modifier = Modifier,
    bordered: Boolean = false,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 110),
        label = "wheelPressScale"
    )
    val baseMod = modifier
        .graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        }
        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
        .then(
            if (bordered) Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            else Modifier
        )
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 10.dp)

    Column(modifier = baseMod) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(valueText, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NumberWheelDialog(
    title: String,
    range: IntRange,
    initialValue: Int,
    labelFormatter: (Int) -> String,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val values = remember(range) { range.toList() }
    val safeInitialIndex = remember(values, initialValue) {
        values.indexOf(initialValue).coerceAtLeast(0)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = safeInitialIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val centeredValue by remember(values, listState) {
        derivedStateOf {
            if (values.isEmpty()) initialValue
            else {
                val layoutInfo = listState.layoutInfo
                val visibleItems = layoutInfo.visibleItemsInfo
                if (visibleItems.isEmpty()) {
                    values[listState.firstVisibleItemIndex.coerceIn(0, values.lastIndex)]
                } else {
                    val centerY = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                    val closest = visibleItems.minByOrNull { item ->
                        abs((item.offset + item.size / 2) - centerY)
                    }
                    val idx = (closest?.index ?: listState.firstVisibleItemIndex).coerceIn(0, values.lastIndex)
                    values[idx]
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = true),
        title = { Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(10.dp))
                )
                LazyColumn(
                    state = listState,
                    flingBehavior = flingBehavior,
                    contentPadding = PaddingValues(vertical = 68.dp),
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    items(values) { v ->
                        val isSelected = v == centeredValue
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = labelFormatter(v),
                                style = if (isSelected) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(centeredValue) }) {
                Text("Chọn")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}
