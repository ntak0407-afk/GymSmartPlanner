package com.example.gymsmartplanner

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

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

internal data class AppHighlightFeature(
    val icon: String,
    val title: String,
    val description: String
)

internal data class HealthDaySnapshot(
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

internal data class HealthWeekBucket(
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

internal data class HealthMonthBucket(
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

internal data class HealthYearBucket(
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

internal data class WorkoutDaySnapshot(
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

internal data class WorkoutWeekBucket(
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

internal data class WorkoutMonthBucket(
    val monthLabel: String,
    val weeks: List<WorkoutWeekBucket>,
    val trainedDaysCount: Int,
    val totalDays: Int,
    val totalSets: Int,
    val totalCardioMin: Int,
    val totalSteps: Int,
    val isMet: Boolean
)

internal data class WorkoutYearBucket(
    val year: Int,
    val yearLabel: String,
    val months: List<WorkoutMonthBucket>,
    val okMonthsCount: Int,
    val totalSets: Int,
    val totalCardioMin: Int,
    val totalSteps: Int,
    val isMet: Boolean
)

internal data class QuadStyle(
    val bg: Color,
    val border: Color,
    val text: Color,
    val label: String
)

internal const val ACTION_STOP_SLEEP_TRACKING = "com.example.gymsmartplanner.ACTION_STOP_SLEEP_TRACKING"
private const val SLEEP_TRACKING_CHANNEL_ID = "sleep_tracking_live_channel"
private const val SLEEP_TRACKING_NOTIF_ID = 2026
private const val PREF_THEME_MODE = "theme_mode_option"
private const val PREF_FIRST_LAUNCH_CELEBRATION_SHOWN = "first_launch_celebration_shown"

internal object SleepTrackingBridge {
    var onStopFromNotification: (() -> Unit)? = null
}

internal fun formatMinutesOfDay(mins: Int): String {
    val normalized = ((mins % 1440) + 1440) % 1440
    val h = normalized / 60
    val m = normalized % 60
    return String.format(Locale.getDefault(), "%02d:%02d", h, m)
}

internal fun currentMinutesOfDay(): Int {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

internal fun circularMinutesDiff(a: Int, b: Int): Int {
    val diff = abs(((a % 1440) + 1440) % 1440 - (((b % 1440) + 1440) % 1440))
    return minOf(diff, 1440 - diff)
}

internal fun mapFitnessPhaseToPeriodPhase(phase: FitnessPhase): TrainingPeriodPhase {
    return when (phase) {
        FitnessPhase.CUTTING -> TrainingPeriodPhase.CUTTING
        FitnessPhase.RECOMP -> TrainingPeriodPhase.RECOMP
        FitnessPhase.BULKING -> TrainingPeriodPhase.HYPERTROPHY
        FitnessPhase.STRENGTH -> TrainingPeriodPhase.STRENGTH_PEAKING
        FitnessPhase.DELOAD -> TrainingPeriodPhase.DELOAD
    }
}

internal fun isSameDayCal(a: Calendar, b: Calendar): Boolean {
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

internal fun dayCodeFromCal(cal: Calendar): String {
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

internal fun removeWorkoutLogsInDay(logs: List<WorkoutHistoryLog>, targetMillis: Long): List<WorkoutHistoryLog> {
    val targetCal = Calendar.getInstance().apply { timeInMillis = targetMillis }
    val itemCal = Calendar.getInstance()
    return logs.filterNot {
        itemCal.timeInMillis = it.timestampMillis
        isSameDayCal(targetCal, itemCal)
    }
}

internal fun deleteHealthForDay(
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

internal fun replaceHealthForDay(
    targetMillis: Long,
    mealList: MutableList<MealIntakeEntry>,
    waterList: MutableList<WaterIntakeEntry>,
    sleepList: MutableList<SleepLogEntry>,
    newMeals: List<MealIntakeEntry>,
    newWaters: List<WaterIntakeEntry>,
    newSleeps: List<SleepLogEntry>
) {
    deleteHealthForDay(targetMillis, mealList, waterList, sleepList)

    val mergedMeals = (mealList + newMeals).sortedByDescending { it.timestampMillis }
    mealList.clear()
    mealList.addAll(mergedMeals)

    val mergedWaters = (waterList + newWaters).sortedByDescending { it.timestampMillis }
    waterList.clear()
    waterList.addAll(mergedWaters)

    val mergedSleeps = (sleepList + newSleeps).sortedByDescending { it.timestampMillis }
    sleepList.clear()
    sleepList.addAll(mergedSleeps)
}

internal fun deleteHealthForRange(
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

internal fun saveAllHealthRecords(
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

internal fun loadAllHealthRecords(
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

internal fun calculateLbmKg(
    profile: UserProfile,
    manualBfp: Double?,
    defaultBfp: Double
): Double {
    val weightKg = profile.weightKg.toDouble().coerceAtLeast(35.0)
    val effBfp = (manualBfp ?: defaultBfp).coerceIn(4.0, 60.0)
    return (weightKg * (1.0 - (effBfp / 100.0))).coerceIn(25.0, weightKg)
}

internal fun calculateBmrKcal(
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

internal fun calculateTargetCaloriesForDay(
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
    val safeProfile = profile.normalized()
    val isRest = dayPlan.isRestDay || dayPlan.exercises.isEmpty()
    val bmr = calculateBmrKcal(safeProfile, bmrFormula, manualBfp, defaultBfp)

    // Đồng bộ cách tính TDEE theo nền tảng calculateBodyMetrics, có xét thêm buổi tập thực tế của ngày
    val resolvedOcc = FitnessEngine.resolveOccupation(safeProfile)
    val effectiveSteps = FitnessEngine.resolveEffectiveDailySteps(safeProfile)
    val stepsBonusFactor = ((effectiveSteps - 5000).coerceIn(-2000, 6000) / 10000.0) * 0.05

    val baseDayFactor = when (safeProfile.daysPerWeek) {
        2 -> 1.32
        3 -> 1.40
        4 -> 1.48
        5 -> 1.56
        else -> 1.62
    }
    val palDelta = (palBase - 1.25).coerceIn(-0.20, 0.35)
    val occFactorAdjusted = 1.0 + ((resolvedOcc.energyFactor - 1.0) * 0.65)
    val workoutBonusKcal = if (isRest && loggedWorkoutKcal <= 0) {
        0.0
    } else {
        val totalSets = dayPlan.exercises.sumOf { it.sets }
        val hours = workoutDurationMinutes.toDouble() / 60.0
        val plannedKcal = if (isRest) 0.0 else (3.5 * safeProfile.weightKg * hours) + (totalSets * 4.0)
        max(plannedKcal, loggedWorkoutKcal.toDouble()).coerceAtMost(600.0) * 0.35
    }

    val tdee = (bmr * (baseDayFactor + stepsBonusFactor + palDelta) * occFactorAdjusted) + workoutBonusKcal
    val rawTarget = when (periodPhase) {
        TrainingPeriodPhase.HYPERTROPHY -> tdee + 300.0
        TrainingPeriodPhase.STRENGTH_PEAKING -> tdee + 100.0
        TrainingPeriodPhase.RECOMP -> tdee - 100.0
        TrainingPeriodPhase.CUTTING -> max(bmr * 1.10, tdee - 400.0)
        TrainingPeriodPhase.DELOAD -> tdee
    }
    return rawTarget.roundToInt().coerceAtLeast(1100)
}

internal fun calculateDirectWaterTargetMl(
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

internal fun calculateRecommendedMacros(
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
        val minSafeFat = max(25, (weightKg * 0.55).roundToInt())
        fatGrams = minOf(fatGrams, minSafeFat)
        remainingForCarbCal = max(80.0, targetCalories - (proteinGrams * 4.0) - (fatGrams * 9.0))
    }

    val carbGrams = max(20, (remainingForCarbCal / 4.0).roundToInt())
    return Triple(proteinGrams, carbGrams, fatGrams)
}

internal fun scoreCalorieAdherence(eaten: Int, target: Int): Double {
    if (eaten <= 0 || target <= 0) return 0.0
    val ratio = eaten.toDouble() / target.toDouble()
    return when {
        ratio in 0.88..1.12 -> 100.0
        ratio in 0.75..1.25 -> 75.0
        ratio in 0.50..1.40 -> 50.0
        else -> 25.0
    }
}

internal fun scoreHydrationAdherence(drunkMl: Int, targetDirectMl: Int): Double {
    if (drunkMl <= 0 || targetDirectMl <= 0) return 0.0
    val ratio = drunkMl.toDouble() / targetDirectMl.toDouble()
    return when {
        ratio >= 0.90 -> 100.0
        ratio >= 0.70 -> 75.0
        ratio >= 0.45 -> 45.0
        else -> 20.0
    }
}

internal fun scoreSleepAdherence(avgSleepHours: Double?, avgEfficiency: Double?, targetHours: Double): Double {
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

internal fun calculateWorkoutHealthSynergyScore(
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

internal fun calculateAcsmIntraWorkoutWaterMl(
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

internal fun buildDailyWaterSchedule(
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

internal fun applyProfileChangeWithAutoCircumferences(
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

internal fun evaluateCurrentBodyStatus(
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
    val highBmiThreshold = 23.0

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
        bmi < 20.0 && bfp > moderateHighFatThreshold -> Triple(
            "Thể trạng nhẹ cân nhưng tích mỡ (Skinny Fat — Nên tái cấu trúc)",
            FitnessPhase.RECOMP,
            "BMI ($bmiStr) ở mức gầy/nhẹ cân nhưng mỡ cơ thể ($bfpStr%) cao hơn mức săn chắc do khối cơ còn mỏng. Hệ thống ưu tiên giai đoạn Siết / Tái cấu trúc (Recomp) kết hợp tập kháng lực để tăng cơ, giảm mỡ mà không làm sụt cân quá mức."
        )
        bmi >= highBmiThreshold || wthr >= 0.58 || (bfp >= highFatThreshold && bmi >= 20.0) -> {
            val issueText = if (highIssues.isNotEmpty()) highIssues.joinToString(", ") else "chỉ số mỡ cơ thể"
            Triple(
                "Thể trạng tích mỡ cao (Cần ưu tiên giảm mỡ)",
                FitnessPhase.CUTTING,
                "Các chỉ số $issueText đang ở mức cao. Hệ thống kết luận thể trạng hiện tại phù hợp nhất với giai đoạn Giảm mỡ (Cutting) để cải thiện chuyển hóa và độ nét cơ thể."
            )
        }
        bmi < 18.5 || (bfp < leanThreshold && bmi < 20.5) -> Triple(
            "Thể trạng gầy / Khối lượng cơ còn mỏng",
            FitnessPhase.BULKING,
            "BMI ($bmiStr) hoặc khối cơ hiện tại đang thấp. Hệ thống kết luận thể trạng hiện tại cần giai đoạn Tăng cơ (Bulking) có kiểm soát năng lượng để tăng cân nạc và sức mạnh."
        )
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

internal fun ensureSleepTrackingChannel(context: Context) {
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
internal fun showSleepTrackingLockScreenNotification(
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

internal fun cancelSleepTrackingLockScreenNotification(context: Context) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.cancel(SLEEP_TRACKING_NOTIF_ID)
}

internal object AppThemeController {
    val mode = mutableStateOf(ThemeModeOption.DARK)
}

internal fun loadSavedThemeMode(context: Context): ThemeModeOption {
    val prefs = context.getSharedPreferences("gym_smart_planner_prefs_v7", Context.MODE_PRIVATE)
    val raw = prefs.getString(PREF_THEME_MODE, ThemeModeOption.DARK.name)
    return runCatching { ThemeModeOption.valueOf(raw ?: ThemeModeOption.DARK.name) }
        .getOrDefault(ThemeModeOption.DARK)
}

internal fun saveThemeMode(context: Context, mode: ThemeModeOption) {
    val prefs = context.getSharedPreferences("gym_smart_planner_prefs_v7", Context.MODE_PRIVATE)
    prefs.edit().putString(PREF_THEME_MODE, mode.name).apply()
}

internal fun hasShownFirstLaunchCelebration(context: Context): Boolean {
    val prefs = context.getSharedPreferences("gym_smart_planner_prefs_v7", Context.MODE_PRIVATE)
    return prefs.getBoolean(PREF_FIRST_LAUNCH_CELEBRATION_SHOWN, false)
}

internal fun markFirstLaunchCelebrationShown(context: Context) {
    val prefs = context.getSharedPreferences("gym_smart_planner_prefs_v7", Context.MODE_PRIVATE)
    prefs.edit().putBoolean(PREF_FIRST_LAUNCH_CELEBRATION_SHOWN, true).apply()
}