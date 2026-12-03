package com.example.gymsmartplanner

import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.roundToInt

object FitnessEngine {

    val exerciseCatalog: List<ExerciseItem> = listOf(
        // ==================== NGỰC (CHEST) ====================
        ExerciseItem("ch_m1", "Chest Press Machine", MuscleGroup.CHEST, EquipmentCategory.MACHINE, MovementType.COMPOUND, 3, "8-12", 90, beginnerFriendly = true),
        ExerciseItem("ch_m2", "Incline Chest Press Machine", MuscleGroup.CHEST, EquipmentCategory.MACHINE, MovementType.COMPOUND, 3, "8-12", 90, listOf("shoulder"), beginnerFriendly = true),
        ExerciseItem("ch_m3", "Decline Chest Press Machine", MuscleGroup.CHEST, EquipmentCategory.MACHINE, MovementType.COMPOUND, 3, "8-12", 90, listOf("shoulder"), beginnerFriendly = true),
        ExerciseItem("ch_m4", "Pec Deck / Chest Fly Machine", MuscleGroup.CHEST, EquipmentCategory.MACHINE, MovementType.ISOLATION, 3, "12-15", 75, listOf("shoulder"), beginnerFriendly = true),
        ExerciseItem("ch_m6", "Converging Chest Press Machine", MuscleGroup.CHEST, EquipmentCategory.MACHINE, MovementType.COMPOUND, 3, "8-12", 90, beginnerFriendly = true),

        ExerciseItem("ch_c1", "Cable Chest Fly (Mid Pulley)", MuscleGroup.CHEST, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-15", 75, listOf("shoulder"), beginnerFriendly = true),
        ExerciseItem("ch_c2", "Low-to-High Cable Fly", MuscleGroup.CHEST, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-15", 75, listOf("shoulder"), beginnerFriendly = true),
        ExerciseItem("ch_c3", "High-to-Low Cable Fly", MuscleGroup.CHEST, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-15", 75, listOf("shoulder"), beginnerFriendly = true),
        ExerciseItem("ch_c4", "Single-Arm Cable Chest Press", MuscleGroup.CHEST, EquipmentCategory.CABLE, MovementType.COMPOUND, 3, "10-12", 80, listOf("shoulder"), beginnerFriendly = true),
        ExerciseItem("ch_c5", "Cable Decline Press", MuscleGroup.CHEST, EquipmentCategory.CABLE, MovementType.COMPOUND, 3, "10-12", 80, listOf("shoulder"), beginnerFriendly = true),

        ExerciseItem("ch_d1", "Dumbbell Flat Bench Press", MuscleGroup.CHEST, EquipmentCategory.DUMBBELL, MovementType.COMPOUND, 3, "8-12", 90, listOf("shoulder"), beginnerFriendly = true),
        ExerciseItem("ch_d2", "Dumbbell Incline Bench Press", MuscleGroup.CHEST, EquipmentCategory.DUMBBELL, MovementType.COMPOUND, 3, "8-12", 90, listOf("shoulder"), beginnerFriendly = true),
        ExerciseItem("ch_d3", "Dumbbell Decline Bench Press", MuscleGroup.CHEST, EquipmentCategory.DUMBBELL, MovementType.COMPOUND, 3, "8-12", 90, listOf("shoulder"), beginnerFriendly = true),
        ExerciseItem("ch_d4", "Dumbbell Fly", MuscleGroup.CHEST, EquipmentCategory.DUMBBELL, MovementType.ISOLATION, 3, "12-15", 75, listOf("shoulder"), beginnerFriendly = false),
        ExerciseItem("ch_d5", "Incline Dumbbell Fly", MuscleGroup.CHEST, EquipmentCategory.DUMBBELL, MovementType.ISOLATION, 3, "12-15", 75, listOf("shoulder"), beginnerFriendly = false),

        ExerciseItem("ch_b1", "Barbell Flat Bench Press", MuscleGroup.CHEST, EquipmentCategory.BARBELL, MovementType.COMPOUND, 4, "6-10", 120, listOf("shoulder"), beginnerFriendly = false),
        ExerciseItem("ch_b2", "Barbell Incline Bench Press", MuscleGroup.CHEST, EquipmentCategory.BARBELL, MovementType.COMPOUND, 3, "6-10", 110, listOf("shoulder"), beginnerFriendly = false),
        ExerciseItem("ch_b3", "Barbell Decline Bench Press", MuscleGroup.CHEST, EquipmentCategory.BARBELL, MovementType.COMPOUND, 3, "8-12", 105, listOf("shoulder"), beginnerFriendly = false),
        ExerciseItem("ch_b5", "Floor Barbell Press", MuscleGroup.CHEST, EquipmentCategory.BARBELL, MovementType.COMPOUND, 3, "8-10", 100, listOf("shoulder", "elbow"), beginnerFriendly = true),
        ExerciseItem("ch_c7", "Cable Chest Press / Push-Up Cable", MuscleGroup.CHEST, EquipmentCategory.CABLE, MovementType.COMPOUND, 3, "10-15", 75, listOf("shoulder"), beginnerFriendly = true),
        ExerciseItem("ch_d7", "Dumbbell Push-Up / Floor Press", MuscleGroup.CHEST, EquipmentCategory.DUMBBELL, MovementType.COMPOUND, 3, "10-15", 80, listOf("shoulder", "elbow"), beginnerFriendly = true),
        ExerciseItem("ch_b7", "Weighted / Chest Dip (Triceps & Lower Chest)", MuscleGroup.CHEST, EquipmentCategory.BARBELL, MovementType.COMPOUND, 3, "8-12", 105, listOf("shoulder", "elbow"), beginnerFriendly = false),

        // ==================== LƯNG - XÔ (BACK) ====================
        ExerciseItem("bk_m1", "Lat Pulldown Machine", MuscleGroup.BACK, EquipmentCategory.MACHINE, MovementType.COMPOUND, 3, "8-12", 90, beginnerFriendly = true),
        ExerciseItem("bk_m2", "Seated Row Machine / Iso-Lateral Row", MuscleGroup.BACK, EquipmentCategory.MACHINE, MovementType.COMPOUND, 3, "8-12", 90, beginnerFriendly = true),
        ExerciseItem("bk_m3", "T-Bar Row Machine (Chest-Supported)", MuscleGroup.BACK, EquipmentCategory.MACHINE, MovementType.COMPOUND, 3, "8-12", 90, beginnerFriendly = true),
        ExerciseItem("bk_m4", "Assisted Pull-Up Machine", MuscleGroup.BACK, EquipmentCategory.MACHINE, MovementType.COMPOUND, 3, "8-12", 90, beginnerFriendly = true),
        ExerciseItem("bk_m6", "High Row Machine", MuscleGroup.BACK, EquipmentCategory.MACHINE, MovementType.COMPOUND, 3, "10-12", 85, beginnerFriendly = true),

        ExerciseItem("bk_c1", "Seated Cable Row (V-Bar / Wide Bar)", MuscleGroup.BACK, EquipmentCategory.CABLE, MovementType.COMPOUND, 3, "10-12", 85, beginnerFriendly = true),
        ExerciseItem("bk_c3", "Straight-Arm Cable Lat Pushdown", MuscleGroup.BACK, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-15", 70, beginnerFriendly = true),
        ExerciseItem("bk_c4", "Single-Arm Cable Row", MuscleGroup.BACK, EquipmentCategory.CABLE, MovementType.COMPOUND, 3, "10-12", 80, beginnerFriendly = true),
        ExerciseItem("bk_c5", "Cable Pullover (Rope / Bar)", MuscleGroup.BACK, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-15", 75, listOf("shoulder"), beginnerFriendly = true),
        ExerciseItem("bk_c6", "High Cable Row", MuscleGroup.BACK, EquipmentCategory.CABLE, MovementType.COMPOUND, 3, "10-12", 80, beginnerFriendly = true),

        ExerciseItem("bk_d1", "One-Arm Dumbbell Row", MuscleGroup.BACK, EquipmentCategory.DUMBBELL, MovementType.COMPOUND, 3, "8-12", 90, listOf("lower_back"), beginnerFriendly = true),
        ExerciseItem("bk_d2", "Chest-Supported Dumbbell Row (Incline Bench)", MuscleGroup.BACK, EquipmentCategory.DUMBBELL, MovementType.COMPOUND, 3, "10-12", 85, beginnerFriendly = true),
        ExerciseItem("bk_d3", "Dumbbell Pullover", MuscleGroup.BACK, EquipmentCategory.DUMBBELL, MovementType.ISOLATION, 3, "12-15", 75, listOf("shoulder", "elbow"), beginnerFriendly = false),
        ExerciseItem("bk_d6", "Dumbbell Shrug", MuscleGroup.BACK, EquipmentCategory.DUMBBELL, MovementType.ISOLATION, 3, "12-15", 70, beginnerFriendly = true),

        ExerciseItem("bk_b1", "Barbell Bent-Over Row", MuscleGroup.BACK, EquipmentCategory.BARBELL, MovementType.COMPOUND, 3, "6-10", 110, listOf("lower_back"), beginnerFriendly = false),
        ExerciseItem("bk_b5", "Rack Pull", MuscleGroup.BACK, EquipmentCategory.BARBELL, MovementType.COMPOUND, 3, "5-8", 130, listOf("lower_back"), beginnerFriendly = false),
        ExerciseItem("bk_b6", "Barbell Shrug", MuscleGroup.BACK, EquipmentCategory.BARBELL, MovementType.ISOLATION, 3, "10-15", 80, beginnerFriendly = true),
        ExerciseItem("bk_b7", "Pull-Up / Chin-Up (Standard Bar)", MuscleGroup.BACK, EquipmentCategory.BARBELL, MovementType.COMPOUND, 3, "6-10", 110, listOf("shoulder", "elbow"), beginnerFriendly = false),

        // ==================== CHÂN - MÔNG & CHUỖI SAU (LEGS) ====================
        ExerciseItem("lg_m1", "Leg Press Machine (45 Degree)", MuscleGroup.LEGS, EquipmentCategory.MACHINE, MovementType.COMPOUND, 3, "10-12", 95, listOf("knee"), beginnerFriendly = true),
        ExerciseItem("lg_m2", "Leg Extension Machine", MuscleGroup.LEGS, EquipmentCategory.MACHINE, MovementType.ISOLATION, 3, "12-15", 75, listOf("knee"), beginnerFriendly = true),
        ExerciseItem("lg_m3", "Lying / Seated Leg Curl Machine", MuscleGroup.LEGS, EquipmentCategory.MACHINE, MovementType.ISOLATION, 3, "10-15", 75, listOf("knee"), beginnerFriendly = true),
        ExerciseItem("lg_m4", "Hack Squat Machine", MuscleGroup.LEGS, EquipmentCategory.MACHINE, MovementType.COMPOUND, 3, "8-12", 105, listOf("knee", "lower_back"), beginnerFriendly = true),
        ExerciseItem("lg_m5", "Seated / Standing Calf Raise Machine", MuscleGroup.LEGS, EquipmentCategory.MACHINE, MovementType.ISOLATION, 3, "12-20", 70, beginnerFriendly = true),
        ExerciseItem("lg_m6", "Hip Abductor / Adductor Machine", MuscleGroup.LEGS, EquipmentCategory.MACHINE, MovementType.ISOLATION, 3, "12-15", 70, beginnerFriendly = true),
        ExerciseItem("lg_m7", "V-Squat / Pendulum Squat Machine", MuscleGroup.LEGS, EquipmentCategory.MACHINE, MovementType.COMPOUND, 3, "10-12", 100, listOf("knee", "lower_back"), beginnerFriendly = true),
        ExerciseItem("lg_m9", "Back Extension / Hyperextension Roman Chair", MuscleGroup.LEGS, EquipmentCategory.MACHINE, MovementType.ISOLATION, 3, "12-15", 75, listOf("lower_back"), beginnerFriendly = true),

        ExerciseItem("lg_c1", "Cable Pull-Through", MuscleGroup.LEGS, EquipmentCategory.CABLE, MovementType.COMPOUND, 3, "12-15", 80, listOf("lower_back"), beginnerFriendly = true),
        ExerciseItem("lg_c2", "Cable Kickback (Glute)", MuscleGroup.LEGS, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-15", 70, beginnerFriendly = true),
        ExerciseItem("lg_c3", "Cable Standing Leg Curl", MuscleGroup.LEGS, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-15", 75, listOf("knee"), beginnerFriendly = true),
        ExerciseItem("lg_c4", "Cable Hip Abduction", MuscleGroup.LEGS, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "15-20", 65, beginnerFriendly = true),
        ExerciseItem("lg_c5", "Cable Split Squat", MuscleGroup.LEGS, EquipmentCategory.CABLE, MovementType.COMPOUND, 3, "10-12", 85, listOf("knee"), beginnerFriendly = true),
        ExerciseItem("lg_c6", "Cable Romanian Deadlift", MuscleGroup.LEGS, EquipmentCategory.CABLE, MovementType.COMPOUND, 3, "10-12", 90, listOf("lower_back"), beginnerFriendly = true),

        ExerciseItem("lg_d1", "Dumbbell Goblet Squat", MuscleGroup.LEGS, EquipmentCategory.DUMBBELL, MovementType.COMPOUND, 3, "10-12", 90, listOf("knee"), beginnerFriendly = true),
        ExerciseItem("lg_d2", "Dumbbell Romanian Deadlift", MuscleGroup.LEGS, EquipmentCategory.DUMBBELL, MovementType.COMPOUND, 3, "8-12", 95, listOf("lower_back"), beginnerFriendly = true),
        ExerciseItem("lg_d3", "Dumbbell Bulgarian Split Squat", MuscleGroup.LEGS, EquipmentCategory.DUMBBELL, MovementType.COMPOUND, 3, "8-12", 95, listOf("knee"), beginnerFriendly = false),
        ExerciseItem("lg_d4", "Dumbbell Walking Lunge", MuscleGroup.LEGS, EquipmentCategory.DUMBBELL, MovementType.COMPOUND, 3, "10-14", 85, listOf("knee"), beginnerFriendly = true),
        ExerciseItem("lg_d5", "Dumbbell Hip Thrust", MuscleGroup.LEGS, EquipmentCategory.DUMBBELL, MovementType.COMPOUND, 3, "10-15", 85, listOf("lower_back"), beginnerFriendly = true),
        ExerciseItem("lg_d6", "Dumbbell Standing Calf Raise", MuscleGroup.LEGS, EquipmentCategory.DUMBBELL, MovementType.ISOLATION, 3, "12-20", 70, beginnerFriendly = true),

        ExerciseItem("lg_b1", "Barbell Back Squat", MuscleGroup.LEGS, EquipmentCategory.BARBELL, MovementType.COMPOUND, 4, "6-10", 130, listOf("knee", "lower_back"), beginnerFriendly = false),
        ExerciseItem("lg_b2", "Barbell Front Squat", MuscleGroup.LEGS, EquipmentCategory.BARBELL, MovementType.COMPOUND, 3, "6-10", 120, listOf("knee", "lower_back"), beginnerFriendly = false),
        ExerciseItem("lg_b3", "Barbell Romanian Deadlift (RDL)", MuscleGroup.LEGS, EquipmentCategory.BARBELL, MovementType.COMPOUND, 3, "6-10", 120, listOf("lower_back"), beginnerFriendly = false),
        ExerciseItem("lg_b4", "Barbell Hip Thrust", MuscleGroup.LEGS, EquipmentCategory.BARBELL, MovementType.COMPOUND, 3, "8-12", 105, listOf("lower_back"), beginnerFriendly = true),
        ExerciseItem("lg_b5", "Barbell Walking / Reverse Lunge", MuscleGroup.LEGS, EquipmentCategory.BARBELL, MovementType.COMPOUND, 3, "8-12", 95, listOf("knee"), beginnerFriendly = false),
        ExerciseItem("lg_b6", "Barbell Standing Calf Raise", MuscleGroup.LEGS, EquipmentCategory.BARBELL, MovementType.ISOLATION, 3, "12-18", 75, beginnerFriendly = true),
        ExerciseItem("lg_b7", "Conventional Deadlift", MuscleGroup.LEGS, EquipmentCategory.BARBELL, MovementType.COMPOUND, 3, "5-6", 150, listOf("lower_back", "knee"), beginnerFriendly = false),
        ExerciseItem("lg_m10", "Hip Thrust / Glute Bridge Machine", MuscleGroup.LEGS, EquipmentCategory.MACHINE, MovementType.COMPOUND, 3, "10-15", 85, beginnerFriendly = true),
        ExerciseItem("lg_c7", "Cable Glute Bridge / Pull-Through Low", MuscleGroup.LEGS, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-15", 75, listOf("lower_back"), beginnerFriendly = true),

        // ==================== VAI (SHOULDERS) ====================
        ExerciseItem("sh_m1", "Shoulder Press Machine", MuscleGroup.SHOULDERS, EquipmentCategory.MACHINE, MovementType.COMPOUND, 3, "8-12", 90, listOf("shoulder"), beginnerFriendly = true),
        ExerciseItem("sh_m2", "Lateral Raise Machine", MuscleGroup.SHOULDERS, EquipmentCategory.MACHINE, MovementType.ISOLATION, 3, "12-15", 70, listOf("shoulder"), beginnerFriendly = true),
        ExerciseItem("sh_m3", "Reverse Pec Deck (Rear Delt)", MuscleGroup.SHOULDERS, EquipmentCategory.MACHINE, MovementType.ISOLATION, 3, "12-15", 70, listOf("shoulder"), beginnerFriendly = true),

        ExerciseItem("sh_c1", "Single-Arm Cable Lateral Raise", MuscleGroup.SHOULDERS, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-15", 70, beginnerFriendly = true),
        ExerciseItem("sh_c2", "Cable Face Pull (Rear Delt & Rotator)", MuscleGroup.SHOULDERS, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-15", 70, beginnerFriendly = true),
        ExerciseItem("sh_c3", "Cable Front Raise", MuscleGroup.SHOULDERS, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-15", 70, beginnerFriendly = true),
        ExerciseItem("sh_c4", "Cable Rear Delt Fly", MuscleGroup.SHOULDERS, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-15", 70, beginnerFriendly = true),

        ExerciseItem("sh_d1", "Dumbbell Lateral Raise", MuscleGroup.SHOULDERS, EquipmentCategory.DUMBBELL, MovementType.ISOLATION, 3, "12-15", 75, beginnerFriendly = true),
        ExerciseItem("sh_d2", "Seated Dumbbell Shoulder Press", MuscleGroup.SHOULDERS, EquipmentCategory.DUMBBELL, MovementType.COMPOUND, 3, "8-12", 95, listOf("shoulder"), beginnerFriendly = true),
        ExerciseItem("sh_d3", "Bent-Over Dumbbell Rear Delt Fly", MuscleGroup.SHOULDERS, EquipmentCategory.DUMBBELL, MovementType.ISOLATION, 3, "12-15", 75, beginnerFriendly = true),
        ExerciseItem("sh_d4", "Dumbbell Front Raise", MuscleGroup.SHOULDERS, EquipmentCategory.DUMBBELL, MovementType.ISOLATION, 3, "12-15", 70, beginnerFriendly = true),
        ExerciseItem("sh_d5", "Arnold Press", MuscleGroup.SHOULDERS, EquipmentCategory.DUMBBELL, MovementType.COMPOUND, 3, "8-12", 90, listOf("shoulder"), beginnerFriendly = false),

        ExerciseItem("sh_b1", "Barbell Overhead Press (Military Press)", MuscleGroup.SHOULDERS, EquipmentCategory.BARBELL, MovementType.COMPOUND, 3, "6-10", 110, listOf("shoulder", "lower_back"), beginnerFriendly = false),
        ExerciseItem("sh_b2", "Barbell Push Press", MuscleGroup.SHOULDERS, EquipmentCategory.BARBELL, MovementType.COMPOUND, 3, "6-8", 115, listOf("shoulder", "knee"), beginnerFriendly = false),
        ExerciseItem("sh_b3", "Barbell Upright Row", MuscleGroup.SHOULDERS, EquipmentCategory.BARBELL, MovementType.ISOLATION, 3, "10-12", 80, listOf("shoulder", "lower_back"), beginnerFriendly = false),

        // ==================== TAY TRƯỚC - TAY SAU (ARMS) ====================
        ExerciseItem("ar_m1", "Preacher Curl Machine", MuscleGroup.ARMS, EquipmentCategory.MACHINE, MovementType.ISOLATION, 3, "10-12", 75, listOf("elbow"), beginnerFriendly = true),
        ExerciseItem("ar_m2", "Triceps Extension / Dip Machine", MuscleGroup.ARMS, EquipmentCategory.MACHINE, MovementType.ISOLATION, 3, "10-15", 75, listOf("elbow", "shoulder"), beginnerFriendly = true),
        ExerciseItem("ar_m3", "Bicep Curl Machine", MuscleGroup.ARMS, EquipmentCategory.MACHINE, MovementType.ISOLATION, 3, "10-15", 70, listOf("elbow"), beginnerFriendly = true),

        ExerciseItem("ar_c1", "Cable Triceps Pushdown (Straight / V-Bar)", MuscleGroup.ARMS, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-15", 75, listOf("elbow"), beginnerFriendly = true),
        ExerciseItem("ar_c2", "Cable Rope Hammer Curl", MuscleGroup.ARMS, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-15", 75, listOf("elbow"), beginnerFriendly = true),
        ExerciseItem("ar_c3", "Cable Overhead Triceps Extension", MuscleGroup.ARMS, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-15", 75, listOf("elbow", "shoulder"), beginnerFriendly = true),
        ExerciseItem("ar_c4", "Cable Straight-Bar Bicep Curl", MuscleGroup.ARMS, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "10-15", 75, listOf("elbow"), beginnerFriendly = true),

        ExerciseItem("ar_d1", "Dumbbell Alternate / Standing Curl", MuscleGroup.ARMS, EquipmentCategory.DUMBBELL, MovementType.ISOLATION, 3, "10-12", 75, beginnerFriendly = true),
        ExerciseItem("ar_d2", "Dumbbell Hammer Curl", MuscleGroup.ARMS, EquipmentCategory.DUMBBELL, MovementType.ISOLATION, 3, "10-12", 75, beginnerFriendly = true),
        ExerciseItem("ar_d3", "One-Arm Dumbbell Overhead Triceps Extension", MuscleGroup.ARMS, EquipmentCategory.DUMBBELL, MovementType.ISOLATION, 3, "10-12", 75, listOf("elbow", "shoulder"), beginnerFriendly = true),
        ExerciseItem("ar_d4", "Dumbbell Concentration Curl", MuscleGroup.ARMS, EquipmentCategory.DUMBBELL, MovementType.ISOLATION, 3, "12-15", 70, beginnerFriendly = true),

        ExerciseItem("ar_b1", "Barbell / EZ-Bar Bicep Curl", MuscleGroup.ARMS, EquipmentCategory.BARBELL, MovementType.ISOLATION, 3, "8-12", 80, listOf("elbow"), beginnerFriendly = true),
        ExerciseItem("ar_b2", "Barbell Skullcrusher (Lying Triceps Extension)", MuscleGroup.ARMS, EquipmentCategory.BARBELL, MovementType.ISOLATION, 3, "8-12", 85, listOf("elbow", "shoulder"), beginnerFriendly = false),
        ExerciseItem("ar_b3", "EZ-Bar Preacher Curl", MuscleGroup.ARMS, EquipmentCategory.BARBELL, MovementType.ISOLATION, 3, "8-12", 80, listOf("elbow"), beginnerFriendly = true),

        // ==================== BỤNG - CORE (CORE) ====================
        ExerciseItem("cr_m1", "Ab Crunch Machine", MuscleGroup.CORE, EquipmentCategory.MACHINE, MovementType.ISOLATION, 3, "12-20", 60, beginnerFriendly = true),
        ExerciseItem("cr_m2", "Rotary Torso Machine", MuscleGroup.CORE, EquipmentCategory.MACHINE, MovementType.ISOLATION, 3, "12-15", 60, listOf("lower_back"), beginnerFriendly = true),

        ExerciseItem("cr_c1", "Cable Kneeling Crunch", MuscleGroup.CORE, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-20", 60, beginnerFriendly = true),
        ExerciseItem("cr_c2", "Cable Woodchopper", MuscleGroup.CORE, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "12-15", 60, beginnerFriendly = true),

        ExerciseItem("cr_d1", "Weighted Dumbbell Crunch", MuscleGroup.CORE, EquipmentCategory.DUMBBELL, MovementType.ISOLATION, 3, "12-20", 60, beginnerFriendly = true),
        ExerciseItem("cr_d2", "Dumbbell Side Bend", MuscleGroup.CORE, EquipmentCategory.DUMBBELL, MovementType.ISOLATION, 3, "12-15", 60, beginnerFriendly = true),

        ExerciseItem("cr_b1", "Barbell Ab Rollout", MuscleGroup.CORE, EquipmentCategory.BARBELL, MovementType.ISOLATION, 3, "10-15", 65, listOf("lower_back"), beginnerFriendly = false),
        ExerciseItem("cr_c3", "Cable Pallof Press (Anti-Rotation)", MuscleGroup.CORE, EquipmentCategory.CABLE, MovementType.ISOLATION, 3, "10-12/side", 60, beginnerFriendly = true),
        ExerciseItem("cr_d3", "Weighted Plank / Front Plank Hold", MuscleGroup.CORE, EquipmentCategory.DUMBBELL, MovementType.ISOLATION, 3, "30-60s", 60, listOf("lower_back"), beginnerFriendly = true),
        ExerciseItem("cr_m3", "Hanging Leg Raise / Captain Chair", MuscleGroup.CORE, EquipmentCategory.MACHINE, MovementType.ISOLATION, 3, "10-15", 75, listOf("lower_back"), beginnerFriendly = false),

    )
    fun resolveOccupation(profile: UserProfile): OccupationType {
        profile.occupation?.let { return it }
        val steps = profile.dailyStepsInput
        if (steps != null) {
            return when {
                steps >= 8500 -> OccupationType.MANUAL_LABOR
                steps <= 4500 -> OccupationType.OFFICE_WORKER
                else -> OccupationType.STUDENT
            }
        }
        return if (profile.age in 18..24) OccupationType.STUDENT else OccupationType.OFFICE_WORKER
    }

    fun resolveEffectiveDailySteps(profile: UserProfile): Int {
        profile.dailyStepsInput?.let { if (it > 0) return it }
        val baseSteps = resolveOccupation(profile).defaultSteps
        val phaseBonus = when (profile.phase) {
            FitnessPhase.CUTTING -> 1500
            FitnessPhase.RECOMP -> 500
            else -> 0
        }
        return baseSteps + phaseBonus
    }

    fun resolveRepRangeForProfile(ex: ExerciseItem, profile: UserProfile): String {
        return when (profile.phase) {
            FitnessPhase.STRENGTH -> if (ex.movementType == MovementType.COMPOUND) "4-6" else "8-10"
            FitnessPhase.CUTTING -> if (ex.movementType == MovementType.COMPOUND) "8-12" else "12-15"
            FitnessPhase.BULKING -> if (ex.movementType == MovementType.COMPOUND) "6-10" else "10-15"
            FitnessPhase.DELOAD -> "10-15"
            FitnessPhase.RECOMP -> ex.repRange
        }
    }

    fun calculateRestSeconds(ex: ExerciseItem, profile: UserProfile): Int {
        val base = when (profile.phase) {
            FitnessPhase.STRENGTH -> if (ex.movementType == MovementType.COMPOUND) 150 else 95
            FitnessPhase.DELOAD -> (ex.restSeconds * 0.80).roundToInt()
            else -> ex.restSeconds
        }
        val expAdjust = when (profile.experience) {
            ExperienceLevel.NEVER_TRAINED, ExperienceLevel.BEGINNER -> 15
            ExperienceLevel.INTERMEDIATE -> 0
            ExperienceLevel.ADVANCED -> -5
        }
        return (base + expAdjust).coerceIn(45, 210)
    }

    fun calculateBodyMetrics(profile: UserProfile): BodyMetricsResult {
        val safeProfile = profile.normalized()
        val heightM = safeProfile.heightCm / 100.0
        val bmi = safeProfile.weightKg / (heightM * heightM)

        val waist = safeProfile.waistCm.toDouble()
        val neck = max(10.0, safeProfile.neckCm.toDouble())
        val hip = safeProfile.hipCm.toDouble()
        val height = safeProfile.heightCm.toDouble()

        val rawBfp = if (safeProfile.gender == Gender.MALE) {
            86.010 * log10(max(1.0, waist - neck)) - 70.041 * log10(max(1.0, height)) + 36.76
        } else {
            val circumSum = max(1.0, waist + hip - neck)
            val safeHeight = max(1.0, height)
            (495.0 / (1.29579 - 0.35004 * log10(circumSum) + 0.22100 * log10(safeHeight))) - 450.0
        }
        val bodyFatPercent = rawBfp.coerceIn(5.0, 50.0)

        val bmr = if (safeProfile.gender == Gender.MALE) {
            10.0 * safeProfile.weightKg + 6.25 * safeProfile.heightCm - 5.0 * safeProfile.age + 5.0
        } else {
            10.0 * safeProfile.weightKg + 6.25 * safeProfile.heightCm - 5.0 * safeProfile.age - 161.0
        }

        // Thay đoạn tính activityMultiplier & targetCalories trong calculateBodyMetrics:
        val resolvedOcc = resolveOccupation(safeProfile)
        val effectiveSteps = resolveEffectiveDailySteps(safeProfile)
        val stepsBonusFactor = ((effectiveSteps - 5000).coerceIn(-2000, 6000) / 10000.0) * 0.05

        val baseDayFactor = when (safeProfile.daysPerWeek) {
            2 -> 1.32
            3 -> 1.40
            4 -> 1.48
            5 -> 1.56
            else -> 1.62
        }
        val occFactorAdjusted = 1.0 + ((resolvedOcc.energyFactor - 1.0) * 0.65)
        val tdee = bmr * (baseDayFactor + stepsBonusFactor) * occFactorAdjusted
        val targetCalories = when (safeProfile.phase) {
            FitnessPhase.CUTTING -> max(bmr * 1.15, tdee - 350.0)
            FitnessPhase.BULKING -> tdee + 250.0
            FitnessPhase.RECOMP -> tdee - 100.0
            FitnessPhase.STRENGTH -> tdee + 120.0
            FitnessPhase.DELOAD -> tdee
        }

        val recCardioMinutes = when {
            safeProfile.phase == FitnessPhase.CUTTING -> if (effectiveSteps < 7000) 30 else 20
            safeProfile.phase == FitnessPhase.BULKING -> 15
            safeProfile.phase == FitnessPhase.DELOAD -> 15
            else -> 20
        }

        val recSpeedTenths = when (safeProfile.experience) {
            ExperienceLevel.NEVER_TRAINED -> 45
            ExperienceLevel.BEGINNER -> 50
            ExperienceLevel.INTERMEDIATE -> 60
            ExperienceLevel.ADVANCED -> 70
        }

        val recIncline = when (safeProfile.phase) {
            FitnessPhase.CUTTING -> if (safeProfile.injury == InjuryArea.KNEE) 2 else 6
            else -> if (safeProfile.injury == InjuryArea.KNEE) 1 else 3
        }

        val recBikeLevel = when (safeProfile.experience) {
            ExperienceLevel.NEVER_TRAINED -> 5
            ExperienceLevel.BEGINNER -> 7
            ExperienceLevel.INTERMEDIATE -> 10
            ExperienceLevel.ADVANCED -> 13
        }

        val repRangeText = when (safeProfile.phase) {
            FitnessPhase.STRENGTH -> "Compound 4-6 reps (nghỉ ~2-2.5p) • Isolation 8-10 reps"
            FitnessPhase.CUTTING -> "Compound 8-12 reps • Isolation 12-15 reps (giữ cường độ)"
            FitnessPhase.BULKING -> "Compound 6-10 reps • Isolation 10-15 reps"
            FitnessPhase.DELOAD -> "10-15 reps nhẹ nhàng, RPE 5-6, giảm 40% volume"
            FitnessPhase.RECOMP -> "Compound 8-12 reps • Isolation 12-15 reps"
        }

        return BodyMetricsResult(
            bmi = bmi,
            bodyFatPercent = bodyFatPercent,
            bmr = bmr,
            tdee = tdee,
            targetCalories = targetCalories,
            effectiveDailySteps = effectiveSteps,
            recommendedCardioMinutes = recCardioMinutes,
            recommendedTreadmillSpeedTenths = recSpeedTenths,
            recommendedTreadmillIncline = recIncline,
            recommendedBikeLevel = recBikeLevel,
            recommendedRepRangeText = repRangeText
        )
    }
    data class EstimatedCircumferences(
        val neckCm: Int,
        val waistCm: Int,
        val hipCm: Int
    )

    fun estimateCircumferences(profile: UserProfile): EstimatedCircumferences {
        val safeAge = profile.age.coerceIn(14, 85)
        val safeHeight = profile.heightCm.coerceIn(130, 220).toDouble()
        val safeWeight = profile.weightKg.coerceIn(30, 220).toDouble()
        val heightM = safeHeight / 100.0
        val bmi = safeWeight / (heightM * heightM)
        val ageOffset = ((safeAge - 25).coerceIn(-10, 40)) * 0.06

        return if (profile.gender == Gender.MALE) {
            val neck = (26.5 + 0.04 * safeHeight + 0.08 * (safeWeight - 65.0) + ageOffset * 0.4)
                .roundToInt()
                .coerceIn(32, 48)
            val waist = (0.43 * safeHeight + (bmi - 22.0) * 1.35 + ageOffset)
                .roundToInt()
                .coerceIn(60, 130)
            val hip = (waist * 1.16 + 4.0)
                .roundToInt()
                .coerceIn(75, 135)
            EstimatedCircumferences(neckCm = neck, waistCm = waist, hipCm = hip)
        } else {
            val neck = (22.0 + 0.035 * safeHeight + 0.06 * (safeWeight - 52.0) + ageOffset * 0.3)
                .roundToInt()
                .coerceIn(28, 42)
            val waist = (0.39 * safeHeight + (bmi - 21.0) * 1.25 + ageOffset)
                .roundToInt()
                .coerceIn(52, 120)
            val hip = (0.55 * safeHeight + (bmi - 21.0) * 1.15 + 2.0)
                .roundToInt()
                .coerceIn(72, 135)
            EstimatedCircumferences(neckCm = neck, waistCm = waist, hipCm = hip)
        }
    }

    fun estimateCardioCalories(
        weightKg: Int,
        cardioType: CardioType,
        minutes: Int,
        speedKmh: Double,
        inclinePercent: Int,
        bikeLevel: Int
    ): Int {
        if (minutes <= 0) return 0
        val met = when (cardioType) {
            CardioType.TREADMILL -> {
                val baseMet = when {
                    speedKmh < 4.5 -> 3.0
                    speedKmh < 6.0 -> 3.8
                    speedKmh < 7.5 -> 5.5
                    speedKmh < 9.0 -> 8.0
                    else -> 9.8
                }
                baseMet + (inclinePercent * 0.25)
            }
            CardioType.STATIONARY_BIKE -> {
                (3.5 + bikeLevel * 0.35).coerceIn(3.5, 11.5)
            }
        }
        val kcal = met * weightKg.toDouble() * (minutes.toDouble() / 60.0)
        return kcal.roundToInt().coerceAtLeast(1)
    }

    fun buildExcessActivityWarnings(
        profile: UserProfile,
        metrics: BodyMetricsResult,
        todayCardioMinutes: Int,
        todaySteps: Int
    ): List<String> {
        val warnings = mutableListOf<String>()
        val cardioCap = metrics.recommendedCardioMinutes + 15
        if (todayCardioMinutes > cardioCap) {
            warnings.add(
                "Cảnh báo quá sức Cardio: Hôm nay đã tập ${todayCardioMinutes} phút (khuyến nghị ~${metrics.recommendedCardioMinutes} phút). Dư cardio có thể làm giảm phục hồi cơ bắp."
            )
        }
        val stepsCap = max(10000, metrics.effectiveDailySteps + 3500)
        if (todaySteps > stepsCap) {
            warnings.add(
                "Cảnh báo dư vận động bước chân: ${todaySteps} bước/ngày (mức phù hợp ~${metrics.effectiveDailySteps} bước). Chú ý bù đủ nước, điện giải và năng lượng."
            )
        }
        if (profile.injury == InjuryArea.KNEE && (todayCardioMinutes > 25 || todaySteps > 9000)) {
            warnings.add(
                "Lưu ý khớp gối: Đang có tiền sử chấn thương đầu gối — ưu tiên xe đạp kháng lực nhẹ hoặc đi bộ mặt phẳng, tránh chạy dốc cao."
            )
        }
        return warnings
    }

    fun generateOptimizedSchedule(profile: UserProfile): List<DayPlan> {
        val injuryKeyword = profile.injury.keyword
        val resolvedOcc = resolveOccupation(profile)
        val heavyFatigueJob = resolvedOcc == OccupationType.MANUAL_LABOR || resolvedOcc == OccupationType.SHIFT_WORKER

        val safeCatalog = exerciseCatalog.filter { ex ->
            val noInjuryConflict = injuryKeyword.isEmpty() || !ex.riskAreas.contains(injuryKeyword)
            val isAdvancedPullUp = ex.id == "bk_b7"
            val isDip = ex.id == "ch_b7"
            val isHangingCore = ex.id == "cr_m3"
            val expOk = when (profile.experience) {
                ExperienceLevel.NEVER_TRAINED ->
                    ex.beginnerFriendly && ex.id != "lg_b7" && !isAdvancedPullUp && !isDip && !isHangingCore
                ExperienceLevel.BEGINNER ->
                    (ex.beginnerFriendly || ex.equipment != EquipmentCategory.BARBELL) &&
                            ex.id != "lg_b7" && !isAdvancedPullUp && !isDip && !isHangingCore
                ExperienceLevel.INTERMEDIATE ->
                    ex.id != "lg_b7" || !heavyFatigueJob
                ExperienceLevel.ADVANCED ->
                    true
            }
            val notExcessiveDeadlift = !(heavyFatigueJob && (ex.id == "lg_b7" || ex.id == "lg_b3"))
            noInjuryConflict && expOk && notExcessiveDeadlift
        }.ifEmpty {
            val injurySafeOnly = exerciseCatalog.filter { ex ->
                injuryKeyword.isEmpty() || !ex.riskAreas.contains(injuryKeyword)
            }
            injurySafeOnly.ifEmpty { exerciseCatalog }
        }

        val volumeFactor = (profile.experience.volumeMultiplier * profile.phase.recoveryFactor)
            .coerceIn(0.55, 1.25)

        fun isTricepsExercise(ex: ExerciseItem): Boolean {
            val n = ex.nameVi.lowercase()
            return ex.id in setOf("ar_m2", "ar_c1", "ar_c3", "ar_d3", "ar_b2") ||
                    n.contains("triceps") ||
                    n.contains("skullcrusher") ||
                    n.contains("tay sau")
        }

        fun pickArmSpecific(preferredEquip: EquipmentCategory?, isTriceps: Boolean, count: Int): List<ExerciseItem> {
            val pool = safeCatalog.filter { it.primaryMuscle == MuscleGroup.ARMS && isTricepsExercise(it) == isTriceps }
                .ifEmpty { safeCatalog.filter { it.primaryMuscle == MuscleGroup.ARMS } }
            return pool.sortedBy { if (preferredEquip != null && it.equipment == preferredEquip) 0 else 1 }
                .distinctBy { it.id }
                .take(count)
                .map { base ->
                    val rawSets = (base.sets * volumeFactor).roundToInt()
                    val adjustedSets = when {
                        profile.phase == FitnessPhase.DELOAD -> max(2, (base.sets * 0.65).roundToInt())
                        profile.experience == ExperienceLevel.NEVER_TRAINED -> rawSets.coerceIn(2, 3)
                        else -> rawSets.coerceIn(2, 5)
                    }
                    base.copy(
                        sets = adjustedSets,
                        repRange = resolveRepRangeForProfile(base, profile),
                        restSeconds = calculateRestSeconds(base, profile)
                    )
                }
        }

        fun pickByMuscleAndEquipment(
            muscle: MuscleGroup,
            preferredEquip: EquipmentCategory?,
            count: Int,
            preferCompoundFirst: Boolean = true
        ): List<ExerciseItem> {
            val pool = safeCatalog.filter { it.primaryMuscle == muscle }
            val sortedPool = if (muscle == MuscleGroup.CORE) {
                val stabilityPool = pool.filter { ex ->
                    val t = ex.nameVi.lowercase()
                    t.contains("plank") || t.contains("pallof") || t.contains("hanging")
                }
                val crunchPool = pool.filterNot { stabilityPool.contains(it) }
                val interleaved = mutableListOf<ExerciseItem>()
                val sSorted = stabilityPool.sortedBy { if (preferredEquip != null && it.equipment == preferredEquip) 0 else 1 }
                val cSorted = crunchPool.sortedBy { if (preferredEquip != null && it.equipment == preferredEquip) 0 else 1 }
                val maxLen = maxOf(sSorted.size, cSorted.size)
                for (i in 0 until maxLen) {
                    if (i < cSorted.size) interleaved.add(cSorted[i])
                    if (i < sSorted.size) interleaved.add(sSorted[i])
                }
                interleaved
            } else {
                pool.sortedWith(
                    compareBy<ExerciseItem> { ex ->
                        if (preferredEquip != null && ex.equipment == preferredEquip) 0 else 1
                    }.thenBy { ex ->
                        val isPullUpBonus = muscle == MuscleGroup.BACK &&
                                ex.id == "bk_b7" &&
                                (profile.experience == ExperienceLevel.INTERMEDIATE || profile.experience == ExperienceLevel.ADVANCED) &&
                                profile.phase != FitnessPhase.DELOAD
                        if (isPullUpBonus) -1
                        else if (preferCompoundFirst) {
                            if (ex.movementType == MovementType.COMPOUND) 0 else 1
                        } else {
                            if (ex.movementType == MovementType.ISOLATION) 0 else 1
                        }
                    }
                )
            }
            return sortedPool.distinctBy { it.id }.take(count).map { base ->
                val rawSets = (base.sets * volumeFactor).roundToInt()
                val adjustedSets = when {
                    profile.phase == FitnessPhase.DELOAD -> max(2, (base.sets * 0.65).roundToInt())
                    profile.experience == ExperienceLevel.NEVER_TRAINED -> rawSets.coerceIn(2, 3)
                    else -> rawSets.coerceIn(2, 5)
                }
                base.copy(
                    sets = adjustedSets,
                    repRange = resolveRepRangeForProfile(base, profile),
                    restSeconds = calculateRestSeconds(base, profile)
                )
            }
        }

        fun pickLegBalanced(
            preferredEquip: EquipmentCategory?,
            totalCount: Int,
            prioritizePosterior: Boolean = false
        ): List<ExerciseItem> {
            val legPool = safeCatalog.filter { it.primaryMuscle == MuscleGroup.LEGS }
            val posteriorPool = legPool.filter { ex ->
                val t = ex.nameVi.lowercase()
                t.contains("curl") || t.contains("rdl") || t.contains("romanian") ||
                        t.contains("pull-through") || t.contains("hip thrust") || t.contains("glute") ||
                        t.contains("back extension") || t.contains("deadlift")
            }
            val quadOrGeneralPool = legPool.filterNot { posteriorPool.contains(it) }

            val orderedCandidates = if (prioritizePosterior) {
                posteriorPool.sortedBy { if (preferredEquip != null && it.equipment == preferredEquip) 0 else 1 } +
                        quadOrGeneralPool.sortedBy { if (preferredEquip != null && it.equipment == preferredEquip) 0 else 1 }
            } else {
                quadOrGeneralPool.sortedBy { if (preferredEquip != null && it.equipment == preferredEquip) 0 else 1 } +
                        posteriorPool.sortedBy { if (preferredEquip != null && it.equipment == preferredEquip) 0 else 1 }
            }

            return orderedCandidates.distinctBy { it.id }
                .take(totalCount)
                .map { base ->
                    val rawSets = (base.sets * volumeFactor).roundToInt()
                    val adjustedSets = when {
                        profile.phase == FitnessPhase.DELOAD -> max(2, (base.sets * 0.65).roundToInt())
                        profile.experience == ExperienceLevel.NEVER_TRAINED -> rawSets.coerceIn(2, 3)
                        else -> rawSets.coerceIn(2, 5)
                    }
                    base.copy(
                        sets = adjustedSets,
                        repRange = resolveRepRangeForProfile(base, profile),
                        restSeconds = calculateRestSeconds(base, profile)
                    )
                }
        }

        fun pushExercises(eq: EquipmentCategory?, chestCount: Int = 2, shoulderCount: Int = 1): List<ExerciseItem> {
            val canUseDip = profile.phase != FitnessPhase.DELOAD &&
                    (profile.experience == ExperienceLevel.INTERMEDIATE || profile.experience == ExperienceLevel.ADVANCED) &&
                    injuryKeyword != "shoulder" && injuryKeyword != "elbow"

            val chestList = pickByMuscleAndEquipment(MuscleGroup.CHEST, eq, chestCount).toMutableList()
            if (canUseDip && chestCount >= 2) {
                val dipEx = safeCatalog.firstOrNull { it.id == "ch_b7" }
                if (dipEx != null && chestList.none { it.id == dipEx.id }) {
                    val rawSets = (dipEx.sets * volumeFactor).roundToInt().coerceIn(2, 5)
                    chestList[chestList.lastIndex] = dipEx.copy(
                        sets = rawSets,
                        repRange = resolveRepRangeForProfile(dipEx, profile),
                        restSeconds = calculateRestSeconds(dipEx, profile)
                    )
                }
            }

            return (chestList +
                    pickByMuscleAndEquipment(MuscleGroup.SHOULDERS, eq, shoulderCount) +
                    pickArmSpecific(eq, isTriceps = true, count = 1))
                .distinctBy { it.id }
        }

        fun pullExercises(eq: EquipmentCategory?, backCount: Int = 2, rearDeltCount: Int = 1): List<ExerciseItem> {
            val safeBackCount = if (heavyFatigueJob) backCount.coerceAtMost(2) else backCount
            return (pickByMuscleAndEquipment(MuscleGroup.BACK, eq, safeBackCount) +
                    pickByMuscleAndEquipment(MuscleGroup.SHOULDERS, eq, rearDeltCount, preferCompoundFirst = false) +
                    pickArmSpecific(eq, isTriceps = false, count = 1))
                .distinctBy { it.id }
        }

        val equipOrder = when (profile.equipmentPreference) {
            EquipmentPreference.MACHINE_HEAVY -> listOf(
                EquipmentCategory.MACHINE,
                EquipmentCategory.CABLE,
                EquipmentCategory.DUMBBELL,
                EquipmentCategory.BARBELL
            )
            EquipmentPreference.FREE_WEIGHT_HEAVY -> listOf(
                EquipmentCategory.DUMBBELL,
                EquipmentCategory.BARBELL,
                EquipmentCategory.CABLE,
                EquipmentCategory.MACHINE
            )
            EquipmentPreference.HYBRID -> listOf(
                EquipmentCategory.DUMBBELL,
                EquipmentCategory.MACHINE,
                EquipmentCategory.CABLE,
                EquipmentCategory.BARBELL
            )
        }

        val allDays = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
        val trainingCount = profile.daysPerWeek.coerceIn(2, 6)
        val trainingDayIndices = when (trainingCount) {
            2 -> listOf(0, 3)
            3 -> listOf(0, 2, 4)
            4 -> listOf(0, 1, 3, 4)
            5 -> listOf(0, 1, 2, 4, 5)
            else -> listOf(0, 1, 2, 3, 4, 5)
        }

        var slotCursor = 0
        return allDays.mapIndexed { idx, label ->
            if (idx !in trainingDayIndices) {
                DayPlan(dayLabel = label, title = "Nghỉ ngơi & Phục hồi", isRestDay = true, exercises = emptyList())
            } else {
                val eq = equipOrder[slotCursor % equipOrder.size]
                val stepNum = slotCursor + 1
                slotCursor++

                when (trainingCount) {
                    2 -> {
                        if (stepNum % 2 == 1) {
                            val exs = (pickByMuscleAndEquipment(MuscleGroup.CHEST, eq, 1) +
                                    pickByMuscleAndEquipment(MuscleGroup.BACK, eq, 1) +
                                    pickLegBalanced(eq, totalCount = 2, prioritizePosterior = false) +
                                    pickByMuscleAndEquipment(MuscleGroup.SHOULDERS, eq, 1))
                                .distinctBy { it.id }
                            DayPlan(dayLabel = label, title = "Toàn thân A (Full Body A)", isRestDay = false, exercises = exs)
                        } else {
                            val exs = (pickByMuscleAndEquipment(MuscleGroup.BACK, eq, 1) +
                                    pickByMuscleAndEquipment(MuscleGroup.CHEST, eq, 1) +
                                    pickLegBalanced(eq, totalCount = 2, prioritizePosterior = true) +
                                    pickArmSpecific(eq, isTriceps = false, count = 1) +
                                    pickByMuscleAndEquipment(MuscleGroup.CORE, eq, 1))
                                .distinctBy { it.id }
                            DayPlan(dayLabel = label, title = "Toàn thân B (Full Body B)", isRestDay = false, exercises = exs)
                        }
                    }
                    3 -> {
                        when (stepNum) {
                            1 -> DayPlan(
                                dayLabel = label,
                                title = "Đẩy (Push - Ngực, Vai, Tay sau)",
                                isRestDay = false,
                                exercises = pushExercises(eq, chestCount = 2, shoulderCount = 1)
                            )
                            2 -> DayPlan(
                                dayLabel = label,
                                title = "Kéo (Pull - Lưng xô, Tay trước)",
                                isRestDay = false,
                                exercises = pullExercises(eq, backCount = 2, rearDeltCount = 1)
                            )
                            else -> DayPlan(
                                dayLabel = label,
                                title = "Chân & Core (Legs)",
                                isRestDay = false,
                                exercises = (pickLegBalanced(eq, totalCount = 3, prioritizePosterior = true) +
                                        pickByMuscleAndEquipment(MuscleGroup.CORE, eq, 1))
                                    .distinctBy { it.id }
                            )
                        }
                    }
                    4 -> {
                        when (stepNum % 4) {
                            1 -> {
                                val exs = (pickByMuscleAndEquipment(MuscleGroup.CHEST, eq, 2) +
                                        pickByMuscleAndEquipment(MuscleGroup.BACK, eq, 2) +
                                        pickByMuscleAndEquipment(MuscleGroup.SHOULDERS, eq, 1) +
                                        pickArmSpecific(eq, isTriceps = true, count = 1))
                                    .distinctBy { it.id }
                                DayPlan(dayLabel = label, title = "Thân trên A (Upper A)", isRestDay = false, exercises = exs)
                            }
                            2 -> {
                                val exs = (pickLegBalanced(eq, totalCount = 3, prioritizePosterior = false) +
                                        pickByMuscleAndEquipment(MuscleGroup.CORE, eq, 1))
                                    .distinctBy { it.id }
                                DayPlan(dayLabel = label, title = "Thân dưới A (Lower A)", isRestDay = false, exercises = exs)
                            }
                            3 -> {
                                val exs = (pickByMuscleAndEquipment(MuscleGroup.BACK, eq, 2) +
                                        pickByMuscleAndEquipment(MuscleGroup.CHEST, eq, 2) +
                                        pickByMuscleAndEquipment(MuscleGroup.SHOULDERS, eq, 1) +
                                        pickArmSpecific(eq, isTriceps = false, count = 1))
                                    .distinctBy { it.id }
                                DayPlan(dayLabel = label, title = "Thân trên B (Upper B)", isRestDay = false, exercises = exs)
                            }
                            else -> {
                                val exs = (pickLegBalanced(eq, totalCount = 3, prioritizePosterior = true) +
                                        pickByMuscleAndEquipment(MuscleGroup.CORE, eq, 1))
                                    .distinctBy { it.id }
                                DayPlan(dayLabel = label, title = "Thân dưới B (Lower B)", isRestDay = false, exercises = exs)
                            }
                        }
                    }
                    5 -> {
                        when (stepNum) {
                            1 -> DayPlan(
                                dayLabel = label,
                                title = "Đẩy (Push - Ngực, Vai, Tay sau)",
                                isRestDay = false,
                                exercises = pushExercises(eq, chestCount = 2, shoulderCount = 1)
                            )
                            2 -> DayPlan(
                                dayLabel = label,
                                title = "Kéo (Pull - Lưng xô, Tay trước)",
                                isRestDay = false,
                                exercises = pullExercises(eq, backCount = 2, rearDeltCount = 1)
                            )
                            3 -> DayPlan(
                                dayLabel = label,
                                title = "Chân & Core (Legs)",
                                isRestDay = false,
                                exercises = (pickLegBalanced(eq, totalCount = 3, prioritizePosterior = true) +
                                        pickByMuscleAndEquipment(MuscleGroup.CORE, eq, 1))
                                    .distinctBy { it.id }
                            )
                            4 -> DayPlan(
                                dayLabel = label,
                                title = "Thân trên (Upper)",
                                isRestDay = false,
                                exercises = (pickByMuscleAndEquipment(MuscleGroup.CHEST, eq, 2) +
                                        pickByMuscleAndEquipment(MuscleGroup.BACK, eq, 2) +
                                        pickByMuscleAndEquipment(MuscleGroup.SHOULDERS, eq, 1) +
                                        pickArmSpecific(eq, isTriceps = true, count = 1))
                                    .distinctBy { it.id }
                            )
                            else -> DayPlan(
                                dayLabel = label,
                                title = "Thân dưới & Core (Lower)",
                                isRestDay = false,
                                exercises = (pickLegBalanced(eq, totalCount = 3, prioritizePosterior = false) +
                                        pickByMuscleAndEquipment(MuscleGroup.CORE, eq, 1))
                                    .distinctBy { it.id }
                            )
                        }
                    }
                    else -> {
                        when (stepNum % 3) {
                            1 -> {
                                val isSecondPush = stepNum > 3
                                DayPlan(
                                    dayLabel = label,
                                    title = "Đẩy (Push - Ngực, Vai, Tay sau)",
                                    isRestDay = false,
                                    exercises = pushExercises(
                                        eq = eq,
                                        chestCount = 2,
                                        shoulderCount = if (isSecondPush) 2 else 1
                                    )
                                )
                            }
                            2 -> {
                                val isSecondPull = stepNum > 3
                                DayPlan(
                                    dayLabel = label,
                                    title = "Kéo (Pull - Lưng xô, Tay trước)",
                                    isRestDay = false,
                                    exercises = pullExercises(
                                        eq = eq,
                                        backCount = if (heavyFatigueJob) 2 else if (isSecondPull) 2 else 3,
                                        rearDeltCount = 1
                                    )
                                )
                            }
                            else -> {
                                val isSecondLeg = stepNum > 3
                                DayPlan(
                                    dayLabel = label,
                                    title = "Chân & Core (Legs)",
                                    isRestDay = false,
                                    exercises = (pickLegBalanced(
                                        preferredEquip = eq,
                                        totalCount = 3,
                                        prioritizePosterior = isSecondLeg
                                    ) + pickByMuscleAndEquipment(MuscleGroup.CORE, eq, 1))
                                        .distinctBy { it.id }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    fun recommendOptimalDaysPerWeek(profile: UserProfile): Pair<Int, String> {
        val resolvedOcc = resolveOccupation(profile)
        val heavyJob = resolvedOcc == OccupationType.MANUAL_LABOR || resolvedOcc == OccupationType.SHIFT_WORKER

        val recDays = when (profile.experience) {
            ExperienceLevel.NEVER_TRAINED -> 3
            ExperienceLevel.BEGINNER -> if (heavyJob || profile.injury != InjuryArea.NONE) 3 else 4
            ExperienceLevel.INTERMEDIATE -> when {
                heavyJob -> 4
                profile.phase == FitnessPhase.DELOAD -> 3
                profile.phase == FitnessPhase.BULKING || profile.phase == FitnessPhase.CUTTING -> 5
                else -> 4
            }
            ExperienceLevel.ADVANCED -> when {
                heavyJob -> 4
                profile.phase == FitnessPhase.DELOAD -> 3
                profile.phase == FitnessPhase.STRENGTH -> 4
                else -> 5
            }
        }.coerceIn(2, 6)

        val reason = when (recDays) {
            2 -> "2 buổi/tuần (Full Body A/B): mức tối thiểu khoa học để duy trì và kích thích toàn thân khi quỹ thời gian hạn chế."
            3 -> "3 buổi/tuần (Push / Pull / Legs): tối ưu cho người mới hoặc công việc cần nhiều thời gian hồi phục (48h nghỉ giữa các nhóm cơ)."
            4 -> "4 buổi/tuần (Upper / Lower x2): tần suất vàng giúp mỗi nhóm cơ được kích thích 2 lần/tuần mà vẫn có 3 ngày nghỉ."
            5 -> "5 buổi/tuần (PPL + Upper / Lower): phân bổ volume cao cho tăng cơ hoặc đốt calo giảm mỡ."
            else -> "6 buổi/tuần (Push / Pull / Legs x2): dành cho người tập lâu năm có khả năng phục hồi và dinh dưỡng tốt."
        }
        return recDays to reason
    }

    fun evaluateSchedule(profile: UserProfile, schedule: List<DayPlan>): ScheduleEvaluation {
        var score = 100
        val warnings = mutableListOf<String>()
        val suggestions = mutableListOf<String>()

        val activeDays = schedule.count { !it.isRestDay && it.exercises.isNotEmpty() }
        if (activeDays < profile.daysPerWeek) {
            score -= 10
            warnings.add("Số buổi tập thực tế ($activeDays) đang ít hơn mục tiêu (${profile.daysPerWeek} buổi/tuần).")
        }

        val resolvedOcc = resolveOccupation(profile)
        if (resolvedOcc == OccupationType.MANUAL_LABOR || resolvedOcc == OccupationType.SHIFT_WORKER) {
            suggestions.add("Đặc thù '${resolvedOcc.label}': ưu tiên ngủ đủ giấc, bù nước/điện giải và tránh dồn volume quá cao liên tiếp.")
        }

        if (profile.medicalHistory.isNotBlank()) {
            suggestions.add("Lưu ý bệnh sử '${profile.medicalHistory.trim()}': kiểm soát cường độ, khởi động kỹ và theo dõi nhịp tim/huyết áp khi tập.")
        }

        val weeklySetsByMuscle = mutableMapOf<MuscleGroup, Int>()
        schedule.forEach { day ->
            if (!day.isRestDay) {
                day.exercises.forEach { ex ->
                    weeklySetsByMuscle[ex.primaryMuscle] = (weeklySetsByMuscle[ex.primaryMuscle] ?: 0) + ex.sets
                    if (profile.injury != InjuryArea.NONE && ex.riskAreas.contains(profile.injury.keyword)) {
                        score -= 15
                        warnings.add("Bài '${ex.nameVi}' có thể tác động đến vùng chấn thương '${profile.injury.label}'.")
                    }
                }
            }
        }

        MuscleGroup.entries.forEach { m ->
            val sets = weeklySetsByMuscle[m] ?: 0
            val effectiveMrv = max(m.mevSets + 2, (m.mrvSets * profile.phase.recoveryFactor).roundToInt())
            if (sets > effectiveMrv) {
                score -= 12
                warnings.add("${m.label}: $sets set/tuần vượt ngưỡng phục hồi (${effectiveMrv} set) — nguy cơ quá tải.")
                // Trong evaluateSchedule: thay nhánh `else if (sets in 1 until m.mevSets && activeDays >= 3)` thành:
            } else if (sets in 1 until m.mevSets && activeDays >= 3 && profile.experience != ExperienceLevel.NEVER_TRAINED) {
                score -= 5
                suggestions.add("${m.label}: hiện có $sets set/tuần (MEV khuyến nghị ${m.mevSets} set).")
            }
        }

        if (profile.phase == FitnessPhase.CUTTING) {
            suggestions.add("Giai đoạn Giảm mỡ: giữ cường độ tạ ổn định, ưu tiên đạm và duy trì vận động nhẹ.")
        } else if (profile.phase == FitnessPhase.BULKING) {
            suggestions.add("Giai đoạn Tăng cơ: tăng dần mức tạ/rep (progressive overload) và đảm bảo thặng dư calo lành mạnh.")
        }

        val finalScore = score.coerceIn(0, 100)
        val trafficLight = when {
            finalScore >= 75 -> TrafficLight.GREEN
            finalScore >= 50 -> TrafficLight.YELLOW
            else -> TrafficLight.RED
        }

        return ScheduleEvaluation(
            score = finalScore,
            trafficLight = trafficLight,
            warnings = warnings,
            suggestions = suggestions
        )
    }

    fun createLoudAlarmRingtone(context: Context): Ringtone? {
        return runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            RingtoneManager.getRingtone(context.applicationContext, uri)
        }.getOrNull()
    }

    fun triggerContinuousVibration(context: Context) {
        runCatching {
            val pattern = longArrayOf(0, 600, 300, 600, 300)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                val vib = vm?.defaultVibrator
                vib?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vib?.vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vib?.vibrate(pattern, 0)
                }
            }
        }
    }

    fun stopVibration(context: Context) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.cancel()
            } else {
                @Suppress("DEPRECATION")
                val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                vib?.cancel()
            }
        }
    }
}

object FitnessStorage {
    private const val PREFS_NAME = "gym_smart_planner_prefs_v7"
    private const val KEY_ONBOARDING_DONE = "onboarding_done"
    private const val KEY_FIRST_USED_MS = "first_used_ms"
    private const val KEY_PROFILE_JSON = "profile_json"
    private const val KEY_SCHEDULE_JSON = "schedule_json"
    private const val KEY_HISTORY_JSON = "history_json"
    private const val KEY_HEALTH_JSON = "health_records_json"

    fun isOnboardingCompleted(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ONBOARDING_DONE, false)
    }

    fun getOrInitFirstUsedMillis(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getLong(KEY_FIRST_USED_MS, 0L)
        if (existing > 0L) return existing
        val now = System.currentTimeMillis()
        prefs.edit().putLong(KEY_FIRST_USED_MS, now).apply()
        return now
    }

    fun saveAll(context: Context, profile: UserProfile, schedule: List<DayPlan>, onboardingDone: Boolean = true) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        getOrInitFirstUsedMillis(context)

        val profileObj = JSONObject().apply {
            put("userName", profile.userName)
            put("gender", profile.gender.name)
            put("age", profile.age)
            put("heightCm", profile.heightCm)
            put("weightKg", profile.weightKg)
            put("neckCm", profile.neckCm)
            put("waistCm", profile.waistCm)
            put("hipCm", profile.hipCm)
            put("experience", profile.experience.name)
            put("phase", profile.phase.name)
            put("injury", profile.injury.name)
            put("daysPerWeek", profile.daysPerWeek)
            put("occupation", profile.occupation?.name ?: "")
            put("dailyStepsInput", profile.dailyStepsInput ?: -1)
            put("medicalHistory", profile.medicalHistory)
            put("equipmentPreference", profile.equipmentPreference.name)
            put("equipmentPrefExplicitlyChosen", profile.equipmentPrefExplicitlyChosen)
        }

        val daysArray = JSONArray()
        schedule.forEach { day ->
            val exArray = JSONArray()
            day.exercises.forEach { ex ->
                exArray.put(JSONObject().apply {
                    put("id", ex.id)
                    put("nameVi", ex.nameVi)
                    put("primaryMuscle", ex.primaryMuscle.name)
                    put("equipment", ex.equipment.name)
                    put("movementType", ex.movementType.name)
                    put("sets", ex.sets)
                    put("repRange", ex.repRange)
                    put("restSeconds", ex.restSeconds)
                    put("beginnerFriendly", ex.beginnerFriendly)
                    put("riskAreas", JSONArray(ex.riskAreas))
                })
            }
            daysArray.put(JSONObject().apply {
                put("dayLabel", day.dayLabel)
                put("title", day.title)
                put("isRestDay", day.isRestDay)
                put("exercises", exArray)
            })
        }

        prefs.edit()
            .putBoolean(KEY_ONBOARDING_DONE, onboardingDone)
            .putString(KEY_PROFILE_JSON, profileObj.toString())
            .putString(KEY_SCHEDULE_JSON, daysArray.toString())
            .apply()
    }

    fun loadProfile(context: Context): UserProfile {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PROFILE_JSON, null) ?: return UserProfile()

        return runCatching {
            val obj = JSONObject(raw)
            val occStr = obj.optString("occupation", "")
            val parsedOcc = if (occStr.isBlank()) null else runCatching { OccupationType.valueOf(occStr) }.getOrNull()
            val stepsInt = obj.optInt("dailyStepsInput", -1)
            UserProfile(
                userName = obj.optString("userName", ""),
                gender = Gender.valueOf(obj.optString("gender", Gender.MALE.name)),
                age = obj.optInt("age", 20),
                heightCm = obj.optInt("heightCm", 172),
                weightKg = obj.optInt("weightKg", 72),
                neckCm = obj.optInt("neckCm", 38),
                waistCm = obj.optInt("waistCm", 78),
                hipCm = obj.optInt("hipCm", 92),
                experience = ExperienceLevel.valueOf(obj.optString("experience", ExperienceLevel.NEVER_TRAINED.name)),
                phase = FitnessPhase.valueOf(obj.optString("phase", FitnessPhase.RECOMP.name)),
                injury = InjuryArea.valueOf(obj.optString("injury", InjuryArea.NONE.name)),
                daysPerWeek = obj.optInt("daysPerWeek", 4),
                occupation = parsedOcc,
                dailyStepsInput = if (stepsInt <= 0) null else stepsInt,
                medicalHistory = obj.optString("medicalHistory", ""),
                equipmentPreference = EquipmentPreference.valueOf(
                    obj.optString("equipmentPreference", EquipmentPreference.HYBRID.name)
                ),
                equipmentPrefExplicitlyChosen = obj.optBoolean("equipmentPrefExplicitlyChosen", false)
            )
        }.getOrDefault(UserProfile())
    }

    fun loadSchedule(context: Context, fallbackProfile: UserProfile): List<DayPlan> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SCHEDULE_JSON, null)
            ?: return FitnessEngine.generateOptimizedSchedule(fallbackProfile)

        return runCatching {
            val daysArray = JSONArray(raw)
            val result = mutableListOf<DayPlan>()
            for (i in 0 until daysArray.length()) {
                val dObj = daysArray.getJSONObject(i)
                val exArray = dObj.optJSONArray("exercises") ?: JSONArray()
                val exList = mutableListOf<ExerciseItem>()
                for (j in 0 until exArray.length()) {
                    val eObj = exArray.getJSONObject(j)
                    val risksJson = eObj.optJSONArray("riskAreas") ?: JSONArray()
                    val risks = mutableListOf<String>()
                    for (k in 0 until risksJson.length()) {
                        risks.add(risksJson.getString(k))
                    }
                    exList.add(
                        ExerciseItem(
                            id = eObj.optString("id", "ex_$j"),
                            nameVi = eObj.optString("nameVi", ""),
                            primaryMuscle = MuscleGroup.valueOf(eObj.optString("primaryMuscle", MuscleGroup.CORE.name)),
                            equipment = EquipmentCategory.valueOf(eObj.optString("equipment", EquipmentCategory.MACHINE.name)),
                            movementType = MovementType.valueOf(eObj.optString("movementType", MovementType.ISOLATION.name)),
                            sets = eObj.optInt("sets", 3),
                            repRange = eObj.optString("repRange", "8-12"),
                            restSeconds = eObj.optInt("restSeconds", 90),
                            riskAreas = risks,
                            beginnerFriendly = eObj.optBoolean("beginnerFriendly", true)
                        )
                    )
                }
                result.add(
                    DayPlan(
                        dayLabel = dObj.optString("dayLabel", "T2"),
                        title = dObj.optString("title", ""),
                        isRestDay = dObj.optBoolean("isRestDay", false),
                        exercises = exList
                    )
                )
            }
            if (result.isEmpty()) FitnessEngine.generateOptimizedSchedule(fallbackProfile) else result
        }.getOrDefault(FitnessEngine.generateOptimizedSchedule(fallbackProfile))
    }

    fun loadHistory(context: Context): List<WorkoutHistoryLog> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_HISTORY_JSON, null) ?: return emptyList()

        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<WorkoutHistoryLog>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    WorkoutHistoryLog(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                        dayLabel = obj.optString("dayLabel", "T2"),
                        exerciseName = obj.optString("exerciseName", ""),
                        muscleGroup = MuscleGroup.valueOf(obj.optString("muscleGroup", MuscleGroup.CORE.name)),
                        completedSets = obj.optInt("completedSets", 1),
                        repRange = obj.optString("repRange", "8-12"),
                        logKind = HistoryLogKind.valueOf(obj.optString("logKind", HistoryLogKind.RESISTANCE_SET.name)),
                        cardioMinutes = obj.optInt("cardioMinutes", 0),
                        cardioKcal = obj.optInt("cardioKcal", 0),
                        stepsCount = obj.optInt("stepsCount", 0)
                    )
                )
            }
            list.sortedByDescending { it.timestampMillis }
        }.getOrDefault(emptyList())
    }

    fun saveHistoryList(context: Context, list: List<WorkoutHistoryLog>): List<WorkoutHistoryLog> {
        val sorted = list.sortedByDescending { it.timestampMillis }
        val arr = JSONArray()
        sorted.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("timestampMillis", item.timestampMillis)
                put("dayLabel", item.dayLabel)
                put("exerciseName", item.exerciseName)
                put("muscleGroup", item.muscleGroup.name)
                put("completedSets", item.completedSets)
                put("repRange", item.repRange)
                put("logKind", item.logKind.name)
                put("cardioMinutes", item.cardioMinutes)
                put("cardioKcal", item.cardioKcal)
                put("stepsCount", item.stepsCount)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HISTORY_JSON, arr.toString())
            .apply()
        return sorted
    }

    fun appendHistoryLog(
        context: Context,
        currentList: List<WorkoutHistoryLog>,
        newLog: WorkoutHistoryLog
    ): List<WorkoutHistoryLog> {
        return saveHistoryList(context, listOf(newLog) + currentList)
    }

    fun appendHistorySet(
        context: Context,
        currentList: List<WorkoutHistoryLog>,
        dayLabel: String,
        ex: ExerciseItem,
        setsCount: Int = 1,
        timestampMillis: Long = System.currentTimeMillis()
    ): List<WorkoutHistoryLog> {
        return appendHistoryLog(
            context = context,
            currentList = currentList,
            newLog = WorkoutHistoryLog(
                id = UUID.randomUUID().toString(),
                timestampMillis = timestampMillis,
                dayLabel = dayLabel,
                exerciseName = ex.nameVi,
                muscleGroup = ex.primaryMuscle,
                completedSets = setsCount,
                repRange = ex.repRange,
                logKind = HistoryLogKind.RESISTANCE_SET
            )
        )
    }

    fun appendCardioLog(
        context: Context,
        currentList: List<WorkoutHistoryLog>,
        dayLabel: String,
        summaryName: String,
        minutes: Int,
        kcal: Int,
        timestampMillis: Long = System.currentTimeMillis()
    ): List<WorkoutHistoryLog> {
        return appendHistoryLog(
            context = context,
            currentList = currentList,
            newLog = WorkoutHistoryLog(
                id = UUID.randomUUID().toString(),
                timestampMillis = timestampMillis,
                dayLabel = dayLabel,
                exerciseName = summaryName,
                muscleGroup = MuscleGroup.LEGS,
                completedSets = 0,
                repRange = "$minutes phút",
                logKind = HistoryLogKind.CARDIO,
                cardioMinutes = minutes,
                cardioKcal = kcal
            )
        )
    }

    fun appendStepsLog(
        context: Context,
        currentList: List<WorkoutHistoryLog>,
        dayLabel: String,
        steps: Int,
        timestampMillis: Long = System.currentTimeMillis()
    ): List<WorkoutHistoryLog> {
        return appendHistoryLog(
            context = context,
            currentList = currentList,
            newLog = WorkoutHistoryLog(
                id = UUID.randomUUID().toString(),
                timestampMillis = timestampMillis,
                dayLabel = dayLabel,
                exerciseName = "Bước chạy / đi bộ ($steps bước)",
                muscleGroup = MuscleGroup.LEGS,
                completedSets = 0,
                repRange = "$steps bước",
                logKind = HistoryLogKind.STEPS,
                stepsCount = steps
            )
        )
    }

    fun saveHealthJsonRaw(context: Context, rawJson: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HEALTH_JSON, rawJson)
            .apply()
    }

    fun loadHealthJsonRaw(context: Context): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_HEALTH_JSON, null)
    }
}
