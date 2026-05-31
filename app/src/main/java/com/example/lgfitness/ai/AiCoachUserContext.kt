package com.example.lgfitness.ai

import com.example.lgfitness.MainViewModel

data class AiCoachUserContext(
    val name: String,
    val age: Int?,
    val weight: Double?,
    val height: Double?,
    val goal: String,
    val trainingMode: String,
    val activityLevel: String,
    val dailyCalories: Int,
    val proteinTarget: Int,
    val waterGoal: Int,
    val stepGoal: Int,
    val avgSleep: Double?,
    val lastSleep: Double?
) {
    fun toContextBlock(): String = buildString {
        appendLine("Current user profile (use for personalized advice):")
        appendLine("- Name: $name")
        appendLine("- Age: ${age ?: "Not set"}")
        appendLine("- Weight: ${weight?.let { "$it kg" } ?: "Not set"}")
        appendLine("- Height: ${height?.let { "$it cm" } ?: "Not set"}")
        appendLine("- Goal: ${goal.replace("_", " ")}")
        appendLine("- Training Mode: ${trainingMode.replace("_", " ")}")
        appendLine("- Activity Level: $activityLevel")
        appendLine("- Daily Calories: $dailyCalories kcal")
        appendLine("- Protein Target: $proteinTarget g")
        appendLine("- Water Goal: $waterGoal ml")
        appendLine("- Step Goal: $stepGoal steps")
        appendLine("- Avg Sleep (30d): ${avgSleep?.let { "$it hours" } ?: "No data"}")
        appendLine("- Last Sleep: ${lastSleep?.let { "$it hours" } ?: "No data"}")
        
        if ((lastSleep ?: 8.0) < 6.0) {
            appendLine("ADVICE: User had poor sleep (<6h). Recommend lower intensity, better recovery, and earlier bedtime.")
        }
    }

    companion object {
        fun fromMainViewModel(viewModel: MainViewModel): AiCoachUserContext {
            val trainee = viewModel.traineeDashboard?.trainee
            val auth = viewModel.authResponse
            val water = viewModel.waterTracker

            return AiCoachUserContext(
                name = trainee?.name ?: auth?.name ?: "Athlete",
                age = trainee?.age,
                weight = trainee?.weight,
                height = trainee?.height,
                goal = trainee?.fitnessGoal ?: "NOT SET",
                trainingMode = trainee?.trainingMode ?: auth?.trainingMode ?: "PERSONAL_TRAINING",
                activityLevel = trainee?.activityLevel ?: "Not set",
                dailyCalories = trainee?.dailyCalories ?: 2000,
                proteinTarget = trainee?.dailyProtein ?: 150,
                waterGoal = water?.dailyWaterGoal ?: trainee?.dailyWater ?: 3000,
                stepGoal = trainee?.dailySteps ?: 10000,
                avgSleep = viewModel.sleepAnalytics?.average,
                lastSleep = viewModel.sleepAnalytics?.recent?.hours
            )
        }
    }
}
