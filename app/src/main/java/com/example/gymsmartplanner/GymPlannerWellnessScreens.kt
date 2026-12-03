package com.example.gymsmartplanner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt
import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip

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
    val dayPlan = schedule.getOrElse(selectedDayIndex) { schedule.first() }
    val isRestDay = dayPlan.isRestDay || dayPlan.exercises.isEmpty()
    val effectiveDuration = if (isRestDay) 0 else workoutDurationMinutes

    val baseWater = profile.weightKg.toDouble() * 35.0
    val workoutWater = (effectiveDuration.toDouble() / 30.0) * 350.0
    val climateWater = if (hotHumidClimate) 400.0 else 0.0
    val multiplier = when {
        periodPhase == TrainingPeriodPhase.CUTTING || (!isRestDay && effectiveDuration >= 60) -> 1.18
        periodPhase == TrainingPeriodPhase.DELOAD || isRestDay -> 1.0
        else -> 1.05
    }
    val totalWaterMl = ((baseWater + workoutWater + climateWater) * multiplier).roundToInt()
    val directWaterMl = (totalWaterMl.toDouble() * 0.80).roundToInt()
    val foodWaterMl = (totalWaterMl - directWaterMl).coerceAtLeast(0)

    val scheduleSlots = remember(
        wakeTargetMinutes,
        targetSleepHours,
        directWaterMl,
        workoutStartMinutes,
        effectiveDuration,
        isRestDay
    ) {
        buildDailyWaterSchedule(
            wakeMinutes = wakeTargetMinutes,
            targetSleepHours = targetSleepHours,
            directWaterMl = directWaterMl,
            workoutStartMinutes = workoutStartMinutes,
            workoutDurationMinutes = effectiveDuration,
            isRestDay = isRestDay
        )
    }

    val measuredSweatRateMlPerHr = remember(preWorkoutWeightKg, postWorkoutWeightKg, effectiveDuration) {
        if (preWorkoutWeightKg != null && postWorkoutWeightKg != null && effectiveDuration > 0) {
            val weightLossKg = max(0.0, preWorkoutWeightKg - postWorkoutWeightKg)
            val sweatMl = weightLossKg * 1000.0
            sweatMl / (effectiveDuration.toDouble() / 60.0)
        } else null
    }

    val remainingWaterMl = (directWaterMl - totalDrunkTodayMl).coerceAtLeast(0)
    val waterProgress = (totalDrunkTodayMl.toFloat() / max(directWaterMl, 1).toFloat()).coerceIn(0f, 1f)
    val climateLabel = if (hotHumidClimate) "Nóng ẩm" else "Bình thường"
    val sessionSummaryLine = if (isRestDay) {
        "Ngày ${dayPlan.dayLabel}: Ngày nghỉ • Khí hậu $climateLabel."
    } else {
        "Ngày ${dayPlan.dayLabel}: Tập ${formatMinutesOfDay(workoutStartMinutes)} (${effectiveDuration} phút) • Khí hậu $climateLabel."
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Khối Nước uống hôm nay
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "💧 Nước uống hôm nay",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = waterReminderEnabled,
                            onCheckedChange = onWaterReminderEnabledChange
                        )
                    }

                    Text(
                        if (waterReminderEnabled) {
                            "Đang bật nhắc giờ uống nước (chuông + rung toàn màn hình khi tới mốc)"
                        } else {
                            "Đang tắt nhắc giờ uống nước tự động (bạn vẫn có thể ghi nhận ly nước)"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LinearProgressIndicator(
                        progress = { waterProgress },
                        color = Color(0xFF0284C7),
                        trackColor = Color(0xFFE0F2FE),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .border(1.5.dp, Color(0xFF38BDF8), RoundedCornerShape(999.dp))
                    )

                    Text(
                        "Đã uống: $totalDrunkTodayMl ml / $directWaterMl ml (Nước lọc & đồ uống • Còn thiếu $remainingWaterMl ml)",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        "Tổng nhu cầu nước cơ thể ước tính: $totalWaterMl ml (gồm ~$foodWaterMl ml từ thực phẩm, rau quả & canh).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        sessionSummaryLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Phản hồi trạng thái khi bấm uống nước
        if (hydrationFeedback != null) {
            val (fbBg, fbBd, fbText) = when (hydrationFeedback.level) {
                HydrationAlertLevel.GREEN -> Triple(Color(0xFF14532D), Color(0xFF22C55E), Color(0xFF86EFAC))
                HydrationAlertLevel.YELLOW -> Triple(Color(0xFF713F12), Color(0xFFFACC15), Color(0xFFFEF08A))
                HydrationAlertLevel.RED -> Triple(Color(0xFF450A0A), Color(0xFFEF4444), Color(0xFFFCA5A5))
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = fbBg),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, fbBd, RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            hydrationFeedback.title,
                            fontWeight = FontWeight.Bold,
                            color = fbText
                        )
                        Text(
                            hydrationFeedback.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                        Text(
                            "Mốc uống nước tiếp theo: ${hydrationFeedback.nextTimeLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = fbText
                        )
                    }
                }
            }
        }

        // 2. Khối Ghi nhận ly nước nhanh
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "🥤 Ghi nhận ly nước nhanh",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(150, 200, 250, 300, 500)) { ml ->
                            val selected = cupSizeMl == ml
                            FilterChip(
                                selected = selected,
                                onClick = { onCupSizeChange(ml) },
                                label = {
                                    Text(
                                        "$ml ml",
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            )
                        }
                    }

                    Button(
                        onClick = onDrinkOneCup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(12.dp)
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

        // 3. Khối Tham số buổi tập & khí hậu cho lịch nước
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "⚙️ Tham số buổi tập & khí hậu cho lịch nước",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WheelFieldButton(
                            label = "Giờ bắt đầu tập",
                            valueText = formatMinutesOfDay(workoutStartMinutes),
                            modifier = Modifier.weight(1f),
                            bordered = true,
                            onClick = {
                                onOpenWheel(
                                    "Giờ bắt đầu tập (0..1439 phút)",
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
                                    "Thời lượng buổi tập (15..180 phút)",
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
                        Text(
                            "Khí hậu nóng ẩm / phòng tập ít điều hòa (+400 ml)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = hotHumidClimate,
                            onCheckedChange = onHotHumidClimateChange
                        )
                    }
                }
            }
        }

        // Lịch các mốc uống nước tự động trong ngày (khi cuộn xuống)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("⏰ Lịch các mốc uống nước tự động trong ngày", fontWeight = FontWeight.Bold)
                    Text(
                        "Tự động phân bổ từ lúc dậy (${formatMinutesOfDay(wakeTargetMinutes)}) và dừng nhắc trước giờ ngủ 60 phút.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    scheduleSlots.forEach { slot ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${formatMinutesOfDay(slot.minutesFromMidnight)} • ~${slot.recommendedMl} ml",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    slot.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Cân trước & sau tập
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("⚖️ Cân trước & sau tập (Tính tốc độ mất mồ hôi)", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WheelFieldButton(
                            label = "Trước tập",
                            valueText = preWorkoutWeightKg?.let { String.format(locale, "%.1f kg", it) } ?: "Chưa nhập",
                            modifier = Modifier.weight(1f),
                            bordered = true,
                            onClick = {
                                val initVal = ((preWorkoutWeightKg ?: profile.weightKg.toDouble()) * 10.0)
                                    .roundToInt()
                                    .coerceIn(300, 2000)
                                onOpenWheel(
                                    "Cân trước tập (30.0 - 200.0 kg)",
                                    300..2000,
                                    initVal,
                                    { v -> String.format(locale, "%.1f kg", v.toDouble() / 10.0) }
                                ) { v -> onPreWorkoutWeightChange(v.toDouble() / 10.0) }
                            }
                        )
                        WheelFieldButton(
                            label = "Sau tập",
                            valueText = postWorkoutWeightKg?.let { String.format(locale, "%.1f kg", it) } ?: "Chưa nhập",
                            modifier = Modifier.weight(1f),
                            bordered = true,
                            onClick = {
                                val initVal = ((postWorkoutWeightKg ?: profile.weightKg.toDouble()) * 10.0)
                                    .roundToInt()
                                    .coerceIn(300, 2000)
                                onOpenWheel(
                                    "Cân sau tập (30.0 - 200.0 kg)",
                                    300..2000,
                                    initVal,
                                    { v -> String.format(locale, "%.1f kg", v.toDouble() / 10.0) }
                                ) { v -> onPostWorkoutWeightChange(v.toDouble() / 10.0) }
                            }
                        )
                    }
                    if (measuredSweatRateMlPerHr != null) {
                        Text(
                            String.format(locale, "Tốc độ mất mồ hôi đo được: ~%.0f ml/giờ", measuredSweatRateMlPerHr),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (waterDrinkLogs.isNotEmpty()) {
            item {
                Text("📋 Lịch sử uống nước đã ghi nhận:", fontWeight = FontWeight.Bold)
            }
            items(waterDrinkLogs, key = { it.first }) { (id, timeStr, ml) ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("💧 $timeStr • +$ml ml", fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = { onDeleteWaterLog(id) }) {
                            Text("Xóa", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SleepTrackingContent(
    bedtimeReminderMinutes: Int,
    onBedtimeReminderMinutesChange: (Int) -> Unit,
    modifier: Modifier,
    periodPhase: TrainingPeriodPhase,
    wakeTargetMinutes: Int,
    onWakeTargetMinutesChange: (Int) -> Unit,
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
        TrainingPeriodPhase.HYPERTROPHY, TrainingPeriodPhase.STRENGTH_PEAKING -> 8.5
        TrainingPeriodPhase.CUTTING -> 8.0
        TrainingPeriodPhase.RECOMP -> 8.0
        TrainingPeriodPhase.DELOAD -> 8.5
    }

    var inBedMinutes by remember { mutableIntStateOf(22 * 60 + 30) }
    var outOfBedMinutes by remember { mutableIntStateOf(wakeTargetMinutes) }
    var solMinutes by remember { mutableIntStateOf(15) }
    var wasoMinutes by remember { mutableIntStateOf(10) }

    LaunchedEffect(wakeTargetMinutes) {
        outOfBedMinutes = wakeTargetMinutes
    }

    val previewEntry = remember(inBedMinutes, outOfBedMinutes, solMinutes, wasoMinutes, targetSleepHours) {
        SleepLogEntry(
            dateLabel = "Xem trước",
            inBedMinutesFromMidnight = inBedMinutes,
            outOfBedMinutesFromMidnight = outOfBedMinutes,
            solMinutes = solMinutes,
            wasoMinutes = wasoMinutes,
            targetSleepHours = targetSleepHours
        )
    }

    val latestSleep = remember(sleepLogs) { sleepLogs.firstOrNull() }
    val sevenDayLogs = remember(sleepLogs) {
        val cutoff = System.currentTimeMillis() - (7L * 24L * 60L * 60L * 1000L)
        val recent = sleepLogs.filter { it.timestampMillis >= cutoff }
        if (recent.isNotEmpty()) recent else sleepLogs.take(7)
    }
    val avg7DaySleepHours = remember(sevenDayLogs) {
        if (sevenDayLogs.isEmpty()) 0.0 else sevenDayLogs.map { it.tstHours }.average()
    }
    val avgEfficiency = remember(sleepLogs) {
        if (sleepLogs.isEmpty()) null else sleepLogs.map { it.sleepEfficiencyPercent }.average()
    }
    val totalSleepDebt = remember(sleepLogs) {
        sleepLogs.sumOf { it.sleepDebtHours }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Card chính: Giấc ngủ & Phục hồi + bật/tắt nhắc giờ đi ngủ + theo dõi trực tiếp
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "🌙 Giấc ngủ & Phục hồi",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = sleepReminderEnabled,
                            onCheckedChange = onSleepReminderEnabledChange
                        )
                    }

                    Text(
                        if (sleepReminderEnabled) {
                            "Đang bật nhắc giờ đi ngủ (${formatMinutesOfDay(bedtimeReminderMinutes)})"
                        } else {
                            "Đã tắt nhắc giờ đi ngủ"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        String.format(
                            locale,
                            "Mục tiêu hiện tại: %.1f giờ/đêm (Gợi ý cho giai đoạn %s: %.1f giờ).",
                            targetSleepHours,
                            periodPhase.label,
                            recommendedHours
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (latestSleep != null) {
                        Text(
                            String.format(
                                locale,
                                "Giấc ngủ gần nhất: Ngủ thực tế %.1fh / Trên giường %.1fh • Hiệu suất %.0f%% • Nợ ngủ %+.1fh.",
                                latestSleep.tstHours,
                                latestSleep.tibHours,
                                latestSleep.sleepEfficiencyPercent,
                                latestSleep.sleepDebtHours
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        String.format(
                            locale,
                            "TB 7 ngày: %.1fh/đêm • Nợ giấc ngủ cộng dồn: %+.1fh (Khuyến nghị ngủ bù thêm tối đa +1–2h/đêm, tránh ngủ bù quá dài làm lệch nhịp sinh học).",
                            avg7DaySleepHours,
                            totalSleepDebt
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (isLiveTracking) {
                        Text(
                            "Đang theo dõi giấc ngủ đêm nay • Đã ghi nhận $liveSleepWakeEvents lần tỉnh giấc/thao tác.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Button(
                        onClick = onToggleLiveSleepTracking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (isLiveTracking) {
                                "☀️ Tôi đã dậy — Lưu giấc ngủ"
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

        // 2. Phần đặt lịch nhắc: chỉ mở khi bật cần gạt nhắc nhở, tắt cần gạt sẽ thu gọn
        item {
            androidx.compose.animation.AnimatedVisibility(
                visible = sleepReminderEnabled,
                enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "🎯 Đặt lịch nhắc giờ ngủ & giờ thức dậy",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WheelFieldButton(
                                label = "Giờ đi ngủ nhắc",
                                valueText = formatMinutesOfDay(bedtimeReminderMinutes),
                                modifier = Modifier.weight(1f),
                                bordered = true,
                                onClick = {
                                    onOpenWheel(
                                        "Giờ đi ngủ nhắc (0..1439 phút)",
                                        0..1439,
                                        bedtimeReminderMinutes,
                                        { v -> formatMinutesOfDay(v) }
                                    ) { v -> onBedtimeReminderMinutesChange(v) }
                                }
                            )
                            WheelFieldButton(
                                label = "Giờ dậy mục tiêu",
                                valueText = formatMinutesOfDay(wakeTargetMinutes),
                                modifier = Modifier.weight(1f),
                                bordered = true,
                                onClick = {
                                    onOpenWheel(
                                        "Giờ dậy mục tiêu (0..1439 phút)",
                                        0..1439,
                                        wakeTargetMinutes,
                                        { v -> formatMinutesOfDay(v) }
                                    ) { v -> onWakeTargetMinutesChange(v) }
                                }
                            )
                        }
                        WheelFieldButton(
                            label = "Mục tiêu ngủ / đêm",
                            valueText = String.format(locale, "%.1f giờ", targetSleepHours),
                            modifier = Modifier.fillMaxWidth(),
                            bordered = true,
                            onClick = {
                                val initTenths = (targetSleepHours * 10.0).roundToInt().coerceIn(50, 110)
                                onOpenWheel(
                                    "Mục tiêu giờ ngủ (50 = 5.0h .. 110 = 11.0h)",
                                    50..110,
                                    initTenths,
                                    { v -> String.format(locale, "%.1f giờ", v.toDouble() / 10.0) }
                                ) { v -> onTargetSleepHoursChange(v.toDouble() / 10.0) }
                            }
                        )
                    }
                }
            }
        }

        // 3. Card Ghi nhận giấc ngủ thủ công (lưới 2x2 + dòng tóm tắt TST/TIB/Hiệu suất/Nợ ngủ)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "📝 Ghi nhận giấc ngủ thủ công",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WheelFieldButton(
                            label = "Lên giường",
                            valueText = formatMinutesOfDay(inBedMinutes),
                            modifier = Modifier.weight(1f),
                            bordered = true,
                            onClick = {
                                onOpenWheel("Giờ lên giường", 0..1439, inBedMinutes, { formatMinutesOfDay(it) }) {
                                    inBedMinutes = it
                                }
                            }
                        )
                        WheelFieldButton(
                            label = "Rời giường",
                            valueText = formatMinutesOfDay(outOfBedMinutes),
                            modifier = Modifier.weight(1f),
                            bordered = true,
                            onClick = {
                                onOpenWheel("Giờ rời giường", 0..1439, outOfBedMinutes, { formatMinutesOfDay(it) }) {
                                    outOfBedMinutes = it
                                }
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WheelFieldButton(
                            label = "Thời gian trằn trọc (SOL)",
                            valueText = "$solMinutes phút",
                            modifier = Modifier.weight(1f),
                            bordered = true,
                            onClick = {
                                onOpenWheel("Trằn trọc trước ngủ (phút)", 0..120, solMinutes, { "$it phút" }) {
                                    solMinutes = it
                                }
                            }
                        )
                        WheelFieldButton(
                            label = "Tỉnh giấc giữa đêm (WASO)",
                            valueText = "$wasoMinutes phút",
                            modifier = Modifier.weight(1f),
                            bordered = true,
                            onClick = {
                                onOpenWheel("Tỉnh giấc giữa đêm (phút)", 0..180, wasoMinutes, { "$it phút" }) {
                                    wasoMinutes = it
                                }
                            }
                        )
                    }
                    Text(
                        String.format(
                            locale,
                            "Ngủ thực tế (TST): %.1fh / Trên giường (TIB): %.1fh • Hiệu suất ngủ: %.0f%% • Nợ ngủ hôm nay: %+.1fh",
                            previewEntry.tstHours,
                            previewEntry.tibHours,
                            previewEntry.sleepEfficiencyPercent,
                            previewEntry.sleepDebtHours
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            onAddSleepLog(
                                previewEntry.copy(
                                    id = UUID.randomUUID().toString(),
                                    dateLabel = "Giấc ngủ #${sleepLogs.size + 1}",
                                    timestampMillis = System.currentTimeMillis()
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("+ Lưu bản ghi giấc ngủ", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (sleepLogs.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("📈 Tổng hợp phục hồi giấc ngủ", fontWeight = FontWeight.Bold)
                        Text(
                            String.format(
                                locale,
                                "• Hiệu suất giấc ngủ trung bình: %.0f%% • Nợ giấc ngủ cộng dồn: %+.1fh",
                                avgEfficiency ?: 0.0,
                                totalSleepDebt
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            items(sleepLogs, key = { it.id }) { sl ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sl.dateLabel, fontWeight = FontWeight.Bold)
                            Text(
                                String.format(
                                    locale,
                                    "TST %.1fh (${formatMinutesOfDay(sl.inBedMinutesFromMidnight)} → ${formatMinutesOfDay(sl.outOfBedMinutesFromMidnight)}) • Hiệu suất %.0f%% • Nợ %+.1fh",
                                    sl.tstHours,
                                    sl.sleepEfficiencyPercent,
                                    sl.sleepDebtHours
                                ),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        TextButton(onClick = { onDeleteSleepLog(sl.id) }) {
                            Text("Xóa", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
private data class AssessmentColors(
    val cardBg: Color,
    val borderColor: Color,
    val badgeBg: Color,
    val titleColor: Color,
    val bodyColor: Color,
    val subColor: Color
)

@Composable
fun SettingsOptimizeContent(
    modifier: Modifier,
    themeMode: ThemeModeOption,
    onThemeModeChange: (ThemeModeOption) -> Unit,
    profile: UserProfile,
    onProfileChange: (UserProfile) -> Unit,
    onApplyRecommendedDaysAndSchedule: (Int) -> Unit,
    onApplyRecommendedPhase: (FitnessPhase) -> Unit,
    onNavigateToTargetTab: (AppPrimaryTab) -> Unit = {},
    onOpenWheel: (String, IntRange, Int, (Int) -> Unit) -> Unit,
    onSaveAndOptimize: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("gym_smart_planner_applied_recs", Context.MODE_PRIVATE)
    }

    val resolvedOcc = FitnessEngine.resolveOccupation(profile)
    val metrics = remember(profile) { FitnessEngine.calculateBodyMetrics(profile) }
    val bodyAssessment = remember(profile, metrics) { evaluateCurrentBodyStatus(profile, metrics) }
    val (recommendedDays, recommendedDaysReason) = remember(profile) {
        FitnessEngine.recommendOptimalDaysPerWeek(profile)
    }

    var lastAppliedDaysSignature by rememberSaveable {
        mutableStateOf(prefs.getString("last_applied_days_sig", null))
    }
    var lastAppliedPhaseSignature by rememberSaveable {
        mutableStateOf(prefs.getString("last_applied_phase_sig", null))
    }

    val normalizedProfile = remember(profile) { profile.normalized() }
    val activeRecommendedPhase = bodyAssessment.inferredPhase

    // 1. Chữ ký độc lập cho LỊCH TẬP (chỉ phụ thuộc các yếu tố tạo lịch)
    val currentScheduleInputSignature = remember(
        normalizedProfile.gender,
        normalizedProfile.age,
        normalizedProfile.heightCm,
        normalizedProfile.weightKg,
        normalizedProfile.experience,
        normalizedProfile.injury,
        resolvedOcc,
        normalizedProfile.dailyStepsInput,
        normalizedProfile.equipmentPreference,
        recommendedDays
    ) {
        "${normalizedProfile.gender.name}|${normalizedProfile.age}|${normalizedProfile.heightCm}|" +
                "${normalizedProfile.weightKg}|${normalizedProfile.experience.name}|${normalizedProfile.injury.name}|" +
                "${resolvedOcc.name}|${normalizedProfile.dailyStepsInput}|${normalizedProfile.equipmentPreference.name}|$recommendedDays"
    }

    var isScheduleAppliedForCurrentInput by remember(currentScheduleInputSignature) {
        mutableStateOf(
            prefs.getString("last_applied_days_sig", null) == currentScheduleInputSignature
        )
    }

    // 2. Chữ ký độc lập cho GIAI ĐOẠN ĂN (chỉ phụ thuộc các yếu tố đánh giá thể trạng)
    val currentPhaseInputSignature = remember(
        normalizedProfile.gender,
        normalizedProfile.age,
        normalizedProfile.heightCm,
        normalizedProfile.weightKg,
        normalizedProfile.neckCm,
        normalizedProfile.waistCm,
        normalizedProfile.hipCm,
        normalizedProfile.experience,
        normalizedProfile.injury,
        activeRecommendedPhase
    ) {
        "${normalizedProfile.gender.name}|${normalizedProfile.age}|${normalizedProfile.heightCm}|" +
                "${normalizedProfile.weightKg}|${normalizedProfile.neckCm}|${normalizedProfile.waistCm}|" +
                "${normalizedProfile.hipCm}|${normalizedProfile.experience.name}|${normalizedProfile.injury.name}|" +
                "${activeRecommendedPhase.name}"
    }

    var isPhaseAppliedForCurrentInput by remember(currentPhaseInputSignature) {
        mutableStateOf(
            prefs.getString("last_applied_phase_sig", null) == currentPhaseInputSignature
        )
    }

    val showApplyDaysButton = !isScheduleAppliedForCurrentInput
    val showApplyPhaseButton = !isPhaseAppliedForCurrentInput
    val isDarkUi = when (themeMode) {
        ThemeModeOption.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
        ThemeModeOption.DARK -> true
        ThemeModeOption.LIGHT -> false
    }
    val assessmentColors = when {
        bodyAssessment.score >= 75 -> if (isDarkUi) {
            AssessmentColors(
                cardBg = Color(0xFF143622),
                borderColor = Color(0xFF34A85A),
                badgeBg = Color(0xFF1F7A3E),
                titleColor = Color(0xFFF3F4F6),
                bodyColor = Color(0xFFE5E7EB),
                subColor = Color(0xFFD1D5DB)
            )
        } else {
            AssessmentColors(
                cardBg = Color(0xFFD8F3DC),
                borderColor = Color(0xFF2B8A3E),
                badgeBg = Color(0xFF2B8A3E),
                titleColor = Color(0xFF0F291E),
                bodyColor = Color(0xFF1B4332),
                subColor = Color(0xFF2D6A4F)
            )
        }

        bodyAssessment.score >= 50 -> if (isDarkUi) {
            AssessmentColors(
                cardBg = Color(0xFF362811),
                borderColor = Color(0xFFD97706),
                badgeBg = Color(0xFFB45309),
                titleColor = Color(0xFFFEF3C7),
                bodyColor = Color(0xFFFDE68A),
                subColor = Color(0xFFFCD34D)
            )
        } else {
            AssessmentColors(
                cardBg = Color(0xFFFFF3CD),
                borderColor = Color(0xFFD97706),
                badgeBg = Color(0xFFB45309),
                titleColor = Color(0xFF3B2306),
                bodyColor = Color(0xFF5C3709),
                subColor = Color(0xFF78470C)
            )
        }

        else -> if (isDarkUi) {
            AssessmentColors(
                cardBg = Color(0xFF3A161A),
                borderColor = Color(0xFFEF4444),
                badgeBg = Color(0xFFB91C1C),
                titleColor = Color(0xFFFEE2E2),
                bodyColor = Color(0xFFFECACA),
                subColor = Color(0xFFFCA5A5)
            )
        } else {
            AssessmentColors(
                cardBg = Color(0xFFFDE2E4),
                borderColor = Color(0xFFDC2626),
                badgeBg = Color(0xFFB91C1C),
                titleColor = Color(0xFF4A0E14),
                bodyColor = Color(0xFF6E141D),
                subColor = Color(0xFF8C1D28)
            )
        }
    }

    val assessmentCardBg = assessmentColors.cardBg
    val assessmentBorderColor = assessmentColors.borderColor
    val badgeBgColor = assessmentColors.badgeBg
    val assessmentTitleColor = assessmentColors.titleColor
    val assessmentBodyColor = assessmentColors.bodyColor
    val assessmentSubColor = assessmentColors.subColor

    val recommendedPeriodLabel = mapFitnessPhaseToPeriodPhase(bodyAssessment.inferredPhase).label

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Khuyến nghị khoa học: $recommendedDays buổi/tuần (tối thiểu 2 – tối đa 6)",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        recommendedDaysReason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    if (showApplyDaysButton) {
                        OutlinedButton(
                            onClick = {
                                isScheduleAppliedForCurrentInput = true
                                prefs.edit().putString("last_applied_days_sig", currentScheduleInputSignature).apply()
                                onApplyRecommendedDaysAndSchedule(recommendedDays)
                                onNavigateToTargetTab(AppPrimaryTab.WORKOUT_HUB)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Text(
                                "Áp dụng $recommendedDays buổi & tạo lịch ngay",
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = assessmentCardBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, assessmentBorderColor, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "🩺 Đánh giá thể trạng hiện tại",
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleMedium,
                            color = assessmentTitleColor,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .background(badgeBgColor, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "${bodyAssessment.score}/100",
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }

                    Text(
                        bodyAssessment.statusTitle,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = assessmentTitleColor
                    )

                    Text(
                        bodyAssessment.conclusionText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = assessmentBodyColor
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        bodyAssessment.factorsBreakdown.forEach { bulletLine ->
                            Text(
                                "• $bulletLine",
                                style = MaterialTheme.typography.bodySmall,
                                color = assessmentSubColor
                            )
                        }
                    }

                    if (showApplyPhaseButton) {
                        OutlinedButton(
                            onClick = {
                                val targetPhase = bodyAssessment.inferredPhase
                                isPhaseAppliedForCurrentInput = true
                                prefs.edit().putString("last_applied_phase_sig", currentPhaseInputSignature).apply()
                                onApplyRecommendedPhase(targetPhase)
                                onNavigateToTargetTab(AppPrimaryTab.NUTRITION)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp),
                            shape = RoundedCornerShape(24.dp),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, assessmentBorderColor)
                        ) {
                            Text(
                                "Áp dụng giai đoạn gợi ý: $recommendedPeriodLabel",
                                fontWeight = FontWeight.Bold,
                                color = assessmentTitleColor,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("🎨 Giao diện ứng dụng", fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ThemeModeOption.entries) { opt ->
                            FilterChip(
                                selected = themeMode == opt,
                                onClick = { onThemeModeChange(opt) },
                                label = { Text(opt.label) }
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
                WheelFieldButton(
                    label = "Cân nặng",
                    valueText = "${profile.weightKg} kg",
                    modifier = Modifier.weight(1f),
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

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WheelFieldButton(
                    label = "Vòng cổ",
                    valueText = "${profile.neckCm} cm",
                    modifier = Modifier.weight(1f),
                    bordered = true,
                    onClick = {
                        onOpenWheel("Vòng cổ (cm)", 25..65, profile.neckCm) { v ->
                            onProfileChange(profile.copy(neckCm = v, customMeasurementsExplicitlySet = true).normalized())
                        }
                    }
                )
                WheelFieldButton(
                    label = "Vòng eo",
                    valueText = "${profile.waistCm} cm",
                    modifier = Modifier.weight(1f),
                    bordered = true,
                    onClick = {
                        onOpenWheel("Vòng eo (cm)", 45..160, profile.waistCm) { v ->
                            onProfileChange(profile.copy(waistCm = v, customMeasurementsExplicitlySet = true).normalized())
                        }
                    }
                )
                WheelFieldButton(
                    label = "Vòng hông",
                    valueText = "${profile.hipCm} cm",
                    modifier = Modifier.weight(1f),
                    bordered = true,
                    onClick = {
                        onOpenWheel("Vòng hông (cm)", 50..160, profile.hipCm) { v ->
                            onProfileChange(profile.copy(hipCm = v, customMeasurementsExplicitlySet = true).normalized())
                        }
                    }
                )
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
                        onClick = {
                            onProfileChange(profile.copy(phase = ph))
                            onApplyRecommendedPhase(ph)
                        },
                        label = { Text(ph.label) }
                    )
                }
            }
        }

        item {
            Text("Vùng chấn thương", fontWeight = FontWeight.SemiBold)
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
                label = "Số buổi tập mỗi tuần (2 - 6 buổi)",
                valueText = "${profile.daysPerWeek.coerceIn(2, 6)} buổi / tuần",
                modifier = Modifier.fillMaxWidth(),
                bordered = true,
                onClick = {
                    onOpenWheel(
                        "Số buổi tập / tuần (2 - 6 buổi)",
                        2..6,
                        profile.daysPerWeek.coerceIn(2, 6)
                    ) { v -> onProfileChange(profile.copy(daysPerWeek = v)) }
                }
            )
        }

        item {
            Text("Nghề nghiệp / Mức vận động nền", fontWeight = FontWeight.SemiBold)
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
                label = { Text("Bệnh nền / lưu ý sức khỏe") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Text("Ưu tiên thiết bị tập luyện", fontWeight = FontWeight.SemiBold)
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Lưu hồ sơ & Tối ưu lại lịch tập", fontWeight = FontWeight.Bold)
            }
        }
    }
}