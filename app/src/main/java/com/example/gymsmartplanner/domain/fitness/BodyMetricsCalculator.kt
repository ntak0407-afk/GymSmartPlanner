package com.example.gymsmartplanner

import kotlin.math.log10
import kotlin.math.max

/**
 * Pure domain calculator for body metrics and activity targets.
 * This is independent of Android and Compose for unit-testability.
 */
class BodyMetricsCalculator {

    fun calculate(profile: UserProfile): BodyMetricsResult {
        val safeProfile = profile.normalized()
        val bmi = calculateBmi(safeProfile)
        val bodyFatPercent = calculateBodyFatPercent(safeProfile)
        val bmr = calculateBmr(safeProfile)
        val effectiveDailySteps = resolveEffectiveDailySteps(safeProfile)
        val tdee = calculateTdee(safeProfile, bmr, effectiveDailySteps)

        return BodyMetricsResult(
            bmi = bmi,
            bodyFatPercent = bodyFatPercent,
            bmr = bmr,
            tdee = tdee,
            targetCalories = calculateTargetCalories(safeProfile, bmr, tdee),
            effectiveDailySteps = effectiveDailySteps,
            recommendedCardioMinutes = calculateRecommendedCardioMinutes(safeProfile, effectiveDailySteps),
            recommendedTreadmillSpeedTenths = calculateRecommendedTreadmillSpeed(safeProfile),
            recommendedTreadmillIncline = calculateRecommendedTreadmillIncline(safeProfile),
            recommendedBikeLevel = calculateRecommendedBikeLevel(safeProfile),
            recommendedRepRangeText = calculateRecommendedRepRange(safeProfile)
        )
    }

    fun calculateBmi(profile: UserProfile): Double {
        val safeProfile = profile.normalized()
        val heightM = safeProfile.heightCm / 100.0
        return safeProfile.weightKg / (heightM * heightM)
    }

    fun calculateBodyFatPercent(profile: UserProfile): Double {
        val safeProfile = profile.normalized()
        val waist = safeProfile.waistCm.toDouble()
        val neck = max(10.0, safeProfile.neckCm.toDouble())
        val hip = safeProfile.hipCm.toDouble()
        val height = safeProfile.heightCm.toDouble()

        val rawBfp = if (safeProfile.gender == Gender.MALE) {
            86.010 * log10(max(1.0, waist - neck)) -
                70.041 * log10(max(1.0, height)) + 36.76
        } else {
            val circumferenceSum = max(1.0, waist + hip - neck)
            val safeHeight = max(1.0, height)
            (495.0 / (
                1.29579 -
                    0.35004 * log10(circumferenceSum) +
                    0.22100 * log10(safeHeight)
                )) - 450.0
        }

        return rawBfp.coerceIn(5.0, 50.0)
    }

    fun calculateBmr(profile: UserProfile): Double {
        val safeProfile = profile.normalized()
        return if (safeProfile.gender == Gender.MALE) {
            10.0 * safeProfile.weightKg +
                6.25 * safeProfile.heightCm -
                5.0 * safeProfile.age + 5.0
        } else {
            10.0 * safeProfile.weightKg +
                6.25 * safeProfile.heightCm -
                5.0 * safeProfile.age - 161.0
        }
    }

    fun resolveOccupation(profile: UserProfile): OccupationType {
        profile.occupation?.let { return it }

        profile.dailyStepsInput?.let { steps ->
            return when {
                steps >= 8500 -> OccupationType.MANUAL_LABOR
                steps <= 4500 -> OccupationType.OFFICE_WORKER
                else -> OccupationType.STUDENT
            }
        }

        return if (profile.age in 18..24) {
            OccupationType.STUDENT
        } else {
            OccupationType.OFFICE_WORKER
        }
    }

    fun resolveEffectiveDailySteps(profile: UserProfile): Int {
        profile.normalized().dailyStepsInput?.let { steps ->
            if (steps > 0) return steps
        }

        val safeProfile = profile.normalized()
        val phaseBonus = when (safeProfile.phase) {
            FitnessPhase.CUTTING -> 1500
            FitnessPhase.RECOMP -> 500
            else -> 0
        }

        return resolveOccupation(safeProfile).defaultSteps + phaseBonus
    }

    fun calculateTdee(
        profile: UserProfile,
        bmr: Double,
        effectiveDailySteps: Int
    ): Double {
        val safeProfile = profile.normalized()
        val stepsBonusFactor =
            ((effectiveDailySteps - 5000).coerceIn(-2000, 6000) / 10000.0) * 0.05

        val baseDayFactor = when (safeProfile.daysPerWeek) {
            2 -> 1.32
            3 -> 1.40
            4 -> 1.48
            5 -> 1.56
            else -> 1.62
        }

        val occupation = resolveOccupation(safeProfile)
        val occupationFactor =
            1.0 + ((occupation.energyFactor - 1.0) * 0.65)

        return bmr * (baseDayFactor + stepsBonusFactor) * occupationFactor
    }

    fun calculateTargetCalories(
        profile: UserProfile,
        bmr: Double,
        tdee: Double
    ): Double = when (profile.normalized().phase) {
        FitnessPhase.CUTTING -> max(bmr * 1.15, tdee - 350.0)
        FitnessPhase.BULKING -> tdee + 250.0
        FitnessPhase.RECOMP -> tdee - 100.0
        FitnessPhase.STRENGTH -> tdee + 120.0
        FitnessPhase.DELOAD -> tdee
    }

    private fun calculateRecommendedCardioMinutes(
        profile: UserProfile,
        effectiveDailySteps: Int
    ): Int = when {
        profile.phase == FitnessPhase.CUTTING ->
            if (effectiveDailySteps < 7000) 30 else 20
        profile.phase == FitnessPhase.BULKING -> 15
        profile.phase == FitnessPhase.DELOAD -> 15
        else -> 20
    }

    private fun calculateRecommendedTreadmillSpeed(profile: UserProfile): Int =
        when (profile.experience) {
            ExperienceLevel.NEVER_TRAINED -> 45
            ExperienceLevel.BEGINNER -> 50
            ExperienceLevel.INTERMEDIATE -> 60
            ExperienceLevel.ADVANCED -> 70
        }

    private fun calculateRecommendedTreadmillIncline(profile: UserProfile): Int =
        when (profile.phase) {
            FitnessPhase.CUTTING ->
                if (profile.injury == InjuryArea.KNEE) 2 else 6
            else ->
                if (profile.injury == InjuryArea.KNEE) 1 else 3
        }

    private fun calculateRecommendedBikeLevel(profile: UserProfile): Int =
        when (profile.experience) {
            ExperienceLevel.NEVER_TRAINED -> 5
            ExperienceLevel.BEGINNER -> 7
            ExperienceLevel.INTERMEDIATE -> 10
            ExperienceLevel.ADVANCED -> 13
        }

    private fun calculateRecommendedRepRange(profile: UserProfile): String =
        when (profile.phase) {
            FitnessPhase.STRENGTH ->
                "Compound 4-6 reps (nghỉ ~2-2.5p) • Isolation 8-10 reps"
            FitnessPhase.CUTTING ->
                "Compound 8-12 reps • Isolation 12-15 reps (giữ cường độ)"
            FitnessPhase.BULKING ->
                "Compound 6-10 reps • Isolation 10-15 reps"
            FitnessPhase.DELOAD ->
                "10-15 reps nhẹ nhàng, RPE 5-6, giảm 40% volume"
            FitnessPhase.RECOMP ->
                "Compound 8-12 reps • Isolation 12-15 reps"
        }
}
