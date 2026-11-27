package com.example.gymsmartplanner

enum class Gender(val label: String) {
    MALE("Nam"),
    FEMALE("Nữ")
}

enum class ExperienceLevel(val label: String, val volumeMultiplier: Double) {
    NEVER_TRAINED("Chưa từng tập", 0.75),
    BEGINNER("Mới tập (< 6 tháng)", 0.90),
    INTERMEDIATE("Trung cấp (6 tháng - 2 năm)", 1.00),
    ADVANCED("Nâng cao (> 2 năm)", 1.15)
}

enum class FitnessPhase(val label: String, val recoveryFactor: Double) {
    CUTTING("Giảm mỡ (Cutting)", 0.85),
    RECOMP("Siết / Tái cấu trúc (Recomp)", 0.95),
    BULKING("Tăng cơ (Bulking)", 1.10),
    STRENGTH("Tăng sức mạnh (Strength)", 1.00),
    DELOAD("Xả tải / Phục hồi (Deload)", 0.60)
}

enum class InjuryArea(val label: String, val keyword: String) {
    NONE("Không chấn thương", ""),
    SHOULDER("Vai", "shoulder"),
    LOWER_BACK("Lưng dưới", "lower_back"),
    KNEE("Đầu gối", "knee"),
    ELBOW("Khuỷu tay", "elbow")
}

enum class OccupationType(
    val label: String,
    val defaultSteps: Int,
    val laborFatigueFactor: Double,
    val energyFactor: Double
) {
    OFFICE_WORKER("Nhân viên văn phòng", 4000, 1.00, 1.00),
    MANUAL_LABOR("Lao động tay chân", 9500, 0.85, 1.18),
    FREELANCER("Người làm tự do (Freelancer)", 5000, 0.96, 1.02),
    STUDENT("Học sinh/Sinh viên", 6000, 1.00, 1.03),
    BUSINESS_MANAGER("Người kinh doanh/Quản lý", 5500, 0.92, 1.04),
    SHIFT_WORKER("Người làm ca kíp", 6500, 0.88, 1.06)
}

enum class EquipmentCategory(val label: String) {
    MACHINE("Máy tập (Machine)"),
    CABLE("Cáp (Cable)"),
    DUMBBELL("Tạ đơn (Dumbbell)"),
    BARBELL("Tạ đòn (Barbell)")
}

enum class EquipmentPreference(val label: String) {
    HYBRID("Hỗn hợp (Máy + Cáp + Tạ đơn + Tạ đòn)"),
    MACHINE_HEAVY("Ưu tiên máy & cáp (An toàn, dễ kiểm soát)"),
    FREE_WEIGHT_HEAVY("Ưu tiên tạ đơn & tạ đòn (Compound & sức mạnh)")
}


enum class MuscleGroup(val label: String, val mevSets: Int, val mavSets: Int, val mrvSets: Int) {
    CHEST("Ngực", 8, 14, 20),
    BACK("Lưng - Xô", 8, 14, 20),
    LEGS("Chân - Mông", 8, 14, 22),
    SHOULDERS("Vai", 6, 12, 18),
    ARMS("Tay trước - Tay sau", 6, 12, 16),
    CORE("Bụng - Core", 4, 10, 14)
}

enum class MovementType {
    COMPOUND,
    ISOLATION
}

enum class TrafficLight(val label: String) {
    GREEN("XANH - Tối ưu & Cân bằng"),
    YELLOW("VÀNG - Cần điều chỉnh nhẹ"),
    RED("ĐỎ - Nguy cơ quá tải / Lệch mục tiêu")
}

enum class CardioType(val label: String) {
    TREADMILL("Máy chạy bộ"),
    STATIONARY_BIKE("Xe đạp tập thể dục")
}

enum class HistoryLogKind {
    RESISTANCE_SET,
    CARDIO,
    STEPS
}

enum class HistoryGranularity(val label: String) {
    DAY("Ngày"),
    WEEK("Tuần"),
    MONTH("Tháng"),
    YEAR("Năm")
}

enum class ConsistencyAlertLevel {
    ON_TRACK,
    GENTLE_WARNING,
    STRONG_WARNING
}

enum class OnboardingStep(
    val stepIndex: Int,
    val title: String,
    val subtitle: String,
    val isOptionalStep: Boolean,
    val visualBadge: String
) {
    MANDATORY_NAME(
        stepIndex = 0,
        title = "Bắt buộc 1/4: Tên của bạn",
        subtitle = "Nhập tên hiển thị để cá nhân hóa trải nghiệm trong ứng dụng.",
        isOptionalStep = false,
        visualBadge = "Hồ sơ cá nhân"
    ),
    MANDATORY_BODY_1(
        stepIndex = 1,
        title = "Bắt buộc 2/4: Thể trạng cơ bản",
        subtitle = "Giới tính, tuổi, chiều cao và cân nặng giúp tính BMR, TDEE và nhu cầu năng lượng.",
        isOptionalStep = false,
        visualBadge = "Chỉ số cơ thể"
    ),
    MANDATORY_MEASUREMENTS(
        stepIndex = 2,
        title = "Bắt buộc 3/4: Số đo 3 vòng (U.S. Navy)",
        subtitle = "Vòng cổ, vòng eo ngang rốn và vòng hông dùng để ước lượng tỷ lệ mỡ cơ thể (%BF).",
        isOptionalStep = false,
        visualBadge = "Đo tỷ lệ mỡ"
    ),
    MANDATORY_TRAINING_BASE(
        stepIndex = 3,
        title = "Bắt buộc 4/4: Nền tảng & Mục tiêu tập luyện",
        subtitle = "Kinh nghiệm, giai đoạn mục tiêu, vùng chấn thương và số buổi tập/tuần để xếp lịch chuẩn.",
        isOptionalStep = false,
        visualBadge = "Kế hoạch tập"
    ),
    OPTIONAL_HABITS_HEALTH(
        stepIndex = 4,
        title = "Tùy chọn 5/7: Sinh hoạt & Sức khỏe",
        subtitle = "Có thể bỏ qua: nếu bỏ qua, hệ thống tự ước lượng nghề nghiệp, bước chân và bỏ trống bệnh sử.",
        isOptionalStep = true,
        visualBadge = "Thói quen & Bệnh lý"
    ),
    OPTIONAL_EQUIPMENT_PREF(
        stepIndex = 5,
        title = "Tùy chọn 6/7: Cách tập ưa thích",
        subtitle = "Có thể bỏ qua: nếu bỏ qua, hệ thống dùng chế độ Hỗn hợp cân bằng các nhóm thiết bị.",
        isOptionalStep = true,
        visualBadge = "Thiết bị phòng tập"
    ),
    SUMMARY_AND_ASSESSMENT(
        stepIndex = 6,
        title = "Tổng kết 7/7: Rà soát thông tin & Đánh giá",
        subtitle = "Kiểm tra các mục đã nhập hoặc còn thiếu (nhấn vào từng mục để sửa) trước khi tạo lịch.",
        isOptionalStep = false,
        visualBadge = "Đánh giá tổng quan"
    )
}

data class UserProfile(
    val userName: String = "",
    val gender: Gender = Gender.MALE,
    val age: Int = 20,
    val heightCm: Int = 172,
    val weightKg: Int = 72,
    val neckCm: Int = 38,
    val waistCm: Int = 78,
    val hipCm: Int = 92,
    val experience: ExperienceLevel = ExperienceLevel.NEVER_TRAINED,
    val phase: FitnessPhase = FitnessPhase.RECOMP,
    val injury: InjuryArea = InjuryArea.NONE,
    val daysPerWeek: Int = 4,
    val occupation: OccupationType? = null,
    val dailyStepsInput: Int? = null,
    val medicalHistory: String = "",
    val equipmentPreference: EquipmentPreference = EquipmentPreference.HYBRID,
    val equipmentPrefExplicitlyChosen: Boolean = false,
    val customMeasurementsExplicitlySet: Boolean = false
) {
    fun normalized(): UserProfile = copy(
        daysPerWeek = daysPerWeek.coerceIn(2, 6)
    )
}

data class ExerciseItem(
    val id: String,
    val nameVi: String,
    val primaryMuscle: MuscleGroup,
    val equipment: EquipmentCategory,
    val movementType: MovementType,
    val sets: Int,
    val repRange: String,
    val restSeconds: Int,
    val riskAreas: List<String> = emptyList(),
    val beginnerFriendly: Boolean = true
)

data class DayPlan(
    val dayLabel: String,
    val title: String,
    val isRestDay: Boolean = false,
    val exercises: List<ExerciseItem> = emptyList()
)

data class BodyMetricsResult(
    val bmi: Double,
    val bodyFatPercent: Double,
    val bmr: Double,
    val tdee: Double,
    val targetCalories: Double,
    val effectiveDailySteps: Int,
    val recommendedCardioMinutes: Int,
    val recommendedTreadmillSpeedTenths: Int,
    val recommendedTreadmillIncline: Int,
    val recommendedBikeLevel: Int,
    val recommendedRepRangeText: String
)

data class ScheduleEvaluation(
    val score: Int,
    val trafficLight: TrafficLight,
    val warnings: List<String>,
    val suggestions: List<String>
)

data class WorkoutHistoryLog(
    val id: String,
    val timestampMillis: Long,
    val dayLabel: String,
    val exerciseName: String,
    val muscleGroup: MuscleGroup,
    val completedSets: Int,
    val repRange: String,
    val logKind: HistoryLogKind = HistoryLogKind.RESISTANCE_SET,
    val cardioMinutes: Int = 0,
    val cardioKcal: Int = 0,
    val stepsCount: Int = 0
)

data class TrainingConsistencyReport(
    val trainedDaysLast7: Int,
    val targetDaysPerWeek: Int,
    val alertLevel: ConsistencyAlertLevel,
    val headline: String,
    val recommendation: String,
    val selfComparisonSummary: String
)
