package com.example.gymsmartplanner

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import android.R.mipmap
import com.example.gymsmartplanner.R
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.compose.foundation.Canvas


class StopSleepTrackingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == ACTION_STOP_SLEEP_TRACKING) {
            SleepTrackingBridge.onStopFromNotification?.invoke()
        }
    }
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
    - Màn hình chờ chào mừng luôn hiển thị khi mở / load app.
     */

    private enum class DayTimeSlot(
        val slotLabel: String,
        val greetingTitle: String,
        val blessingMessage: String,
        val bgTopColor: Color,
        val bgBottomColor: Color,
        val accentColor: Color,
        val trackColor: Color,
        val cardBgColor: Color,
        val textPrimary: Color,
        val textSecondary: Color
    ) {
        MORNING(
            slotLabel = "Buổi sáng",
            greetingTitle = "Chào buổi sáng",
            blessingMessage = "Chúc bạn một buổi sáng tràn đầy năng lượng, khởi động cơ thể nhẹ nhàng và chinh phục mục tiêu hôm nay!",
            bgTopColor = Color(0xFFE0F7FA),
            bgBottomColor = Color(0xFFF8FAFC),
            accentColor = Color(0xFF0284C7),
            trackColor = Color(0xFFBAE6FD),
            cardBgColor = Color(0xFFFFFFFF).copy(alpha = 0.92f),
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF334155)
        ),
        AFTERNOON(
            slotLabel = "Buổi trưa",
            greetingTitle = "Chào buổi trưa",
            blessingMessage = "Chúc bạn bữa trưa đủ chất, nạp lại năng lượng cân bằng và giữ vững nhịp độ tập luyện suốt cả ngày!",
            bgTopColor = Color(0xFFFEF9C3),
            bgBottomColor = Color(0xFFFFFBEB),
            accentColor = Color(0xFFD97706),
            trackColor = Color(0xFFFDE68A),
            cardBgColor = Color(0xFFFFFFFF).copy(alpha = 0.92f),
            textPrimary = Color(0xFF1E293B),
            textSecondary = Color(0xFF475569)
        ),
        EVENING(
            slotLabel = "Buổi chiều",
            greetingTitle = "Chào buổi chiều",
            blessingMessage = "Chúc bạn buổi chiều bứt phá trong từng hiệp tập, giữ form chuẩn và tích lũy thêm sức mạnh bền bỉ!",
            bgTopColor = Color(0xFFFFEDD5),
            bgBottomColor = Color(0xFFFFF7ED),
            accentColor = Color(0xFFEA580C),
            trackColor = Color(0xFFFED7AA),
            cardBgColor = Color(0xFFFFFFFF).copy(alpha = 0.94f),
            textPrimary = Color(0xFF1C1917),
            textSecondary = Color(0xFF44403C)
        ),
        NIGHT(
            slotLabel = "Buổi tối",
            greetingTitle = "Chào buổi tối",
            blessingMessage = "Chúc bạn buổi tối thư giãn trọn vẹn, bổ sung đủ nước và ngủ sâu để cơ bắp phục hồi tối ưu!",
            bgTopColor = Color(0xFF0F172A),
            bgBottomColor = Color(0xFF1E293B),
            accentColor = Color(0xFF38BDF8),
            trackColor = Color(0xFF334155),
            cardBgColor = Color(0xFF1E293B).copy(alpha = 0.92f),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFFCBD5E1)
        );

        companion object {
            fun fromHour(hour: Int): DayTimeSlot = when (hour) {
                in 5..10 -> MORNING
                in 11..13 -> AFTERNOON
                in 14..17 -> EVENING
                else -> NIGHT
            }
        }
    }
    @Composable
    fun GymSmartPlannerSplashScreen(
        userName: String = "",
        onFinishedLoading: () -> Unit
    ) {
        val currentHour = remember { java.time.LocalTime.now().hour }
        val timeSlot = remember(currentHour) { DayTimeSlot.fromHour(currentHour) }

        val progressAnim = remember { Animatable(0f) }
        val latestOnFinished by rememberUpdatedState(onFinishedLoading)

        LaunchedEffect(Unit) {
            progressAnim.snapTo(0f)
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing)
            )
            delay(180)
            latestOnFinished()
        }

        val progressPercent = (progressAnim.value * 100).toInt().coerceIn(0, 100)
        val displayGreeting = if (userName.isNotBlank()) {
            "${timeSlot.greetingTitle}, ${userName.trim()}"
        } else {
            timeSlot.greetingTitle
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(timeSlot.bgTopColor, timeSlot.bgBottomColor)
                    )
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = timeSlot.cardBgColor,
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(92.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        val starTint = timeSlot.accentColor
                        Canvas(modifier = Modifier.size(56.dp)) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val outerR = size.minDimension * 0.46f
                            val innerR = outerR * 0.42f
                            val starPath = androidx.compose.ui.graphics.Path().apply {
                                for (i in 0 until 10) {
                                    val r = if (i % 2 == 0) outerR else innerR
                                    val angle = Math.toRadians((-90.0 + i * 36.0))
                                    val x = cx + (r * kotlin.math.cos(angle)).toFloat()
                                    val y = cy + (r * kotlin.math.sin(angle)).toFloat()
                                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                                }
                                close()
                            }
                            drawPath(path = starPath, color = starTint)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = timeSlot.accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = timeSlot.slotLabel,
                        color = timeSlot.accentColor,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Text(
                    text = displayGreeting,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = timeSlot.textPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "GymSmartPlanner",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = timeSlot.accentColor,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = timeSlot.cardBgColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = timeSlot.blessingMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = timeSlot.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (progressPercent < 100) {
                                "Đang nạp năng lượng & đồng bộ dữ liệu..."
                            } else {
                                "Đã sẵn sàng!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = timeSlot.textSecondary
                        )
                        Text(
                            text = "$progressPercent%",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = timeSlot.accentColor
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(timeSlot.trackColor)
                            .border(1.5.dp, timeSlot.accentColor, RoundedCornerShape(999.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressAnim.value.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(timeSlot.accentColor)
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun AppSplashWelcomeScreen(
        onContinue: () -> Unit
    ) {

        GymSmartPlannerSplashScreen(
            userName = "",
            onFinishedLoading = onContinue
        )
    }

    /**
    - Màn hình chúc mừng chỉ xuất hiện lần đầu tải app & đã nhập xong toàn bộ dữ liệu cá nhân.
    - Liệt kê lần lượt từng tính năng nổi bật theo kiểu floating từ trên xuống dưới.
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
                                        onProfileChange(
                                            profile.copy(
                                                hipCm = v,
                                                customMeasurementsExplicitlySet = true
                                            ).normalized()
                                        )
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
        var selectedDayIndex by remember { mutableIntStateOf(0) }

        val currentDayPlan = schedule.getOrElse(selectedDayIndex) { schedule.first() }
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
            GymSmartPlannerSplashScreen(
                userName = profile.userName,
                onFinishedLoading = { showSplashWelcome = false }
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
                                    modifier = Modifier.fillMaxSize(),
                                    themeMode = AppThemeController.mode.value,
                                    onThemeModeChange = { chosen ->
                                        AppThemeController.mode.value = chosen
                                        saveThemeMode(context, mode = chosen)
                                    },
                                    profile = profile,
                                    onProfileChange = { updated ->
                                        profile = applyProfileChangeWithAutoCircumferences(
                                            current = profile,
                                            updated = updated
                                        )
                                    },
                                    onApplyRecommendedDaysAndSchedule = { days ->
                                        profile = profile.copy(daysPerWeek = days)
                                        workoutSubMode = 0
                                        applyProfileAndOptimize(true, false)
                                    },
                                    onApplyRecommendedPhase = { inferredPhase ->
                                        profile = profile.copy(phase = inferredPhase)
                                        applyProfileAndOptimize(false, false)
                                    },
                                    onNavigateToTargetTab = { targetTab ->
                                        currentTab = targetTab
                                    },
                                    onOpenWheel = { title, range, current, pick ->
                                        openNumberWheel(title, range, current, null, pick)
                                    },
                                    onSaveAndOptimize = {
                                        applyProfileAndOptimize(true, false)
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
                        val parsedSteps = stepsDraftInput.toIntOrNull()
                        if (parsedSteps != null && parsedSteps > 0) {
                            FitnessStorage.saveAll(context, profile, schedule, onboardingDone = isOnboardingCompleted)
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
            var exerciseSearchQuery by remember { mutableStateOf("") }

            val filteredExercises = remember(selectedEquipmentFilter, exerciseSearchQuery) {
                val q = exerciseSearchQuery.trim().lowercase()
                FitnessEngine.exerciseCatalog.filter { exercise ->
                    val matchesEquipment = selectedEquipmentFilter == null ||
                            exercise.equipment.toString().equals(selectedEquipmentFilter.toString(), ignoreCase = true)
                    val matchesQuery = q.isEmpty() || exercise.toString().lowercase().contains(q)
                    matchesEquipment && matchesQuery
                }
            }

            AlertDialog(
                onDismissRequest = { showAddExerciseDialog = false },
                title = { Text("Thêm bài vào ${safeDay.dayLabel}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = exerciseSearchQuery,
                            onValueChange = { exerciseSearchQuery = it },
                            singleLine = true,
                            placeholder = { Text("Tìm tên bài, nhóm cơ, thiết bị...") },
                            leadingIcon = {
                                Text("🔍")
                            },
                            trailingIcon = {
                                if (exerciseSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { exerciseSearchQuery = "" }) {
                                        Text("✕")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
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
}

@Composable
internal fun WheelFieldButton(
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