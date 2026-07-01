package com.example.lgfitness

import com.example.lgfitness.network.DynamicNutritionPlan
import com.example.lgfitness.network.NutritionDailyIntake
import kotlin.math.max

/** Derives live calorie/macro totals from completed meals in the plan. */
object NutritionIntakeCalculator {

    private val MEAL_KEYS = listOf(
        "Breakfast", "MorningSnack", "Lunch", "PreWorkout",
        "PostWorkout", "Dinner", "BeforeBed"
    )

    fun fromPlan(plan: DynamicNutritionPlan?): NutritionDailyIntake {
        val completed = plan?.mealPlan?.values?.filter { it.status == "Completed" }.orEmpty()
        return NutritionDailyIntake(
            consumedCalories = completed.sumOf { it.calories },
            consumedProtein = completed.sumOf { it.protein },
            consumedCarbs = completed.sumOf { it.carbs },
            consumedFats = completed.sumOf { it.fats }
        )
    }

    fun nutritionScore(plan: DynamicNutritionPlan?): Int {
        val meals = plan?.mealPlan ?: return 0
        val completed = MEAL_KEYS.count { meals[it]?.status == "Completed" }
        return if (MEAL_KEYS.isEmpty()) 0 else (completed * 100 / MEAL_KEYS.size)
    }

    /** Prefer plan-based totals for meals; include server logs if higher (e.g. Health Connect). */
    fun resolveIntake(plan: DynamicNutritionPlan?, server: NutritionDailyIntake?): NutritionDailyIntake {
        val local = fromPlan(plan)
        if (server == null) return local
        return NutritionDailyIntake(
            consumedCalories = max(local.consumedCalories, server.consumedCalories),
            consumedProtein = max(local.consumedProtein, server.consumedProtein),
            consumedCarbs = max(local.consumedCarbs, server.consumedCarbs),
            consumedFats = max(local.consumedFats, server.consumedFats)
        )
    }
}
