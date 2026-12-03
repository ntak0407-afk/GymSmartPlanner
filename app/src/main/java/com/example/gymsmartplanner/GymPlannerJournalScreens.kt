package com.example.gymsmartplanner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun HealthJournalContent(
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
internal fun WorkoutHistoryContent(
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