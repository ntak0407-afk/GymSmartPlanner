package com.example.gymsmartplanner

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
internal fun CombinedScheduleAndWorkoutContent(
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
internal fun MealPlanAndTimingContent(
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
        palBase,
        workoutDurationMinutes,
        todayWorkoutKcal
    ) {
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
                    val kcalBarColor = Color(0xFFEA580C)
                    val kcalTrackColor = Color(0xFFD8D0E8)
                    val kcalBorderColor = Color(0xFF7C3AED)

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
                            color = kcalBarColor,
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
internal fun HealthDayEditorDialog(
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
internal fun WorkoutDayEditorDialog(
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