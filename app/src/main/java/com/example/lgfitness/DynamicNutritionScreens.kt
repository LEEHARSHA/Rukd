package com.example.lgfitness

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lgfitness.network.DynamicNutritionMeal
import com.example.lgfitness.ui.theme.NeonGreen
import com.example.lgfitness.ui.theme.SurfaceGray

private val MEAL_ORDER = listOf(
    "Breakfast" to "Breakfast",
    "MorningSnack" to "Morning Snack",
    "Lunch" to "Lunch",
    "PreWorkout" to "Pre Workout",
    "PostWorkout" to "Post Workout",
    "Dinner" to "Dinner",
    "BeforeBed" to "Before Bed"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DynamicNutritionDashboardScreen(
    viewModel: MainViewModel, 
    onBack: () -> Unit,
    onOpenRecipes: () -> Unit
) {
    val context = LocalContext.current
    val trainingMode = viewModel.authResponse?.trainingMode ?: "PERSONAL_TRAINING"
    val dashboard = viewModel.traineeDashboard
    val coachDiet = dashboard?.diet
    val nutrition = viewModel.nutritionDashboard
    val selfPlan = nutrition?.plan
    
    val liveIntake = remember(selfPlan, nutrition?.dailyIntake, dashboard?.stats) {
        if (trainingMode == "SELF_GUIDED") {
            NutritionIntakeCalculator.resolveIntake(selfPlan, nutrition?.dailyIntake)
        } else {
            val stats = dashboard?.stats
            com.example.lgfitness.network.NutritionDailyIntake(
                consumedCalories = stats?.consumedCalories ?: 0,
                consumedProtein = stats?.consumedProtein ?: 0,
                consumedCarbs = stats?.consumedCarbs ?: 0,
                consumedFats = stats?.consumedFats ?: 0
            )
        }
    }

    LaunchedEffect(Unit) {
        if (trainingMode == "SELF_GUIDED") {
            viewModel.fetchNutritionDashboard()
        } else {
            viewModel.fetchTraineeDashboard()
        }
    }

    Scaffold(
        containerColor = Color.Black,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Nutrition Engine", color = Color.White, fontWeight = FontWeight.Bold)
                        Text(
                            if (trainingMode == "SELF_GUIDED") "AI Dynamic Plan" else "Coach Assigned Plan",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = NeonGreen)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // SHARED HEADER: TARGETS
            item {
                if (trainingMode == "PERSONAL_TRAINING") {
                    if (coachDiet != null) {
                        CoachDietTargetsCard(coachDiet, liveIntake)
                    } else {
                        CoachNutritionPlaceholder()
                    }
                } else {
                    if (selfPlan != null) {
                        NutritionTargetsCard(
                            plan = selfPlan,
                            score = nutrition?.nutritionScore ?: 0,
                            dailyIntake = liveIntake
                        )
                    }
                }
            }

            // RECIPES ACCESS
            item {
                PremiumCard(
                    title = "👨‍🍳 Daily Healthy Recipes",
                    content = {
                        Column {
                            Text("Get daily recipes matching your targets.", color = Color.Gray, fontSize = 13.sp)
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = onOpenRecipes,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.RestaurantMenu, null, modifier = Modifier.size(18.dp), tint = Color.Black)
                                Spacer(Modifier.width(8.dp))
                                Text("View Recipes", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                )
            }

            // MEALS SECTION
            item {
                Text(
                    "TODAY'S MEAL PLAN",
                    color = NeonGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp
                )
            }

            if (trainingMode == "PERSONAL_TRAINING" && coachDiet != null) {
                items(coachDiet.mealPlan.orEmpty()) { meal ->
                    CoachMealCard(meal)
                }
            } else if (selfPlan != null) {
                val meals = selfPlan.mealPlan.orEmpty()
                items(items = MEAL_ORDER) { (key, label) ->
                    meals[key]?.let { meal ->
                        DynamicMealCard(
                            label = label,
                            meal = meal,
                            onStatusChange = { status ->
                                viewModel.updateNutritionMealStatus(key, status)
                            }
                        )
                    }
                }
            }

            // COACH NOTES
            if (trainingMode == "PERSONAL_TRAINING" && coachDiet?.notes?.isNotBlank() == true) {
                item {
                    PremiumCard(
                        title = "📝 Coach Instructions",
                        content = {
                            Text(coachDiet.notes, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp)
                        }
                    )
                }
            }

            // SUPPLEMENTS SECTION
            item {
                PremiumCard(
                    title = "💊 Supplement Stack",
                    content = {
                        val supplements = if (trainingMode == "PERSONAL_TRAINING") {
                            coachDiet?.supplements?.map { "${it.name}: ${it.dosage} (${it.timing})" }.orEmpty()
                        } else {
                            selfPlan?.supplements.orEmpty()
                        }

                        if (supplements.isEmpty()) {
                            Text("No supplements assigned.", color = Color.Gray, fontSize = 13.sp)
                        } else {
                            supplements.forEach { supp ->
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CheckCircle, null, tint = NeonGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(supp, color = Color.White, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                )
            }
            
            item { Spacer(Modifier.height(40.dp)) }
        }
    }
}

@Composable
private fun CoachDietTargetsCard(
    diet: com.example.lgfitness.network.DietPlan,
    dailyIntake: com.example.lgfitness.network.NutritionDailyIntake
) {
    val targetCal = diet.targetCalories
    val consumedCal = dailyIntake.consumedCalories
    val progress = if (targetCal > 0) (consumedCal.toFloat() / targetCal).coerceIn(0f, 1f) else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(Modifier.padding(24.dp)) {
            Text("DAILY TARGET", color = NeonGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            Text("$targetCal kcal", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Black)
            
            Spacer(Modifier.height(16.dp))
            
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Consumed: $consumedCal kcal", color = Color.Gray, fontSize = 14.sp)
                Text("${(progress * 100).toInt()}%", color = NeonGreen, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                color = NeonGreen,
                trackColor = Color.DarkGray
            )

            Spacer(Modifier.height(24.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MacroMini("Protein", "${diet.macros.protein}g", Color(0xFF4CAF50), Modifier.weight(1f))
                MacroMini("Carbs", "${diet.macros.carbs}g", Color(0xFFFFC107), Modifier.weight(1f))
                MacroMini("Fats", "${diet.macros.fat}g", Color(0xFFE91E63), Modifier.weight(1f))
            }
            
            Spacer(Modifier.height(16.dp))
            Surface(
                color = Color.Black.copy(alpha = 0.3f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (diet.createdAt != null) "Last updated: ${diet.createdAt.take(10)}" else "Last updated by Coach",
                        color = Color.Gray, 
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CoachMealCard(meal: com.example.lgfitness.network.Meal) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray.copy(alpha = 0.6f)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).background(NeonGreen.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Restaurant, null, tint = NeonGreen, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(meal.type.uppercase(), color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(meal.foodName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(meal.quantity, color = Color.Gray, fontSize = 12.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${meal.calories}", color = Color.White, fontWeight = FontWeight.Bold)
                Text("kcal", color = Color.Gray, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun CoachNutritionPlaceholder(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Restaurant, null, tint = NeonGreen, modifier = Modifier.size(64.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            "Your nutrition plan will be provided by your coach.",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            fontSize = 18.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Personal training clients receive custom meal plans directly from their RUKD coach.",
            color = Color.Gray,
            textAlign = TextAlign.Center,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun NutritionTargetsCard(
    plan: com.example.lgfitness.network.DynamicNutritionPlan,
    score: Int,
    dailyIntake: com.example.lgfitness.network.NutritionDailyIntake
) {
    val targetCal = plan.dailyCalories ?: 0
    val consumedCal = dailyIntake.consumedCalories
    val calProgress = if (targetCal > 0) (consumedCal.toFloat() / targetCal).coerceIn(0f, 1f) else 0f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray)
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                "${plan.dietType ?: "—"} • ${plan.budgetType ?: "—"}",
                color = NeonGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "${plan.dailyCalories ?: 0} kcal / day",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                formatGoal(plan.fitnessGoal),
                color = Color.Gray,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(12.dp))
            Text("Calorie Tracker", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("$consumedCal / $targetCal kcal", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("${(calProgress * 100).toInt()}%", color = Color.Gray, fontSize = 12.sp)
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { calProgress },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = NeonGreen,
                trackColor = Color.DarkGray
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Logged today: P ${dailyIntake.consumedProtein}g • C ${dailyIntake.consumedCarbs}g • F ${dailyIntake.consumedFats}g",
                color = Color.Gray,
                fontSize = 11.sp
            )
            val remaining = (targetCal - consumedCal).coerceAtLeast(0)
            Text(
                if (consumedCal > 0) "$remaining kcal remaining today" else "Tap a meal badge → Completed to log calories",
                color = Color.DarkGray,
                fontSize = 10.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(Modifier.height(16.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MacroMini("Protein", "${plan.proteinTarget ?: 0}g", Color(0xFF4CAF50), Modifier.weight(1f))
                MacroMini("Carbs", "${plan.carbTarget ?: 0}g", Color(0xFFFFC107), Modifier.weight(1f))
                MacroMini("Fats", "${plan.fatTarget ?: 0}g", Color(0xFFE91E63), Modifier.weight(1f))
            }

            Spacer(Modifier.height(16.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Daily Nutrition Score", color = Color.White, fontSize = 14.sp)
                Text("$score%", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (score / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color = NeonGreen,
                trackColor = Color.Black
            )
        }
    }
}

@Composable
private fun MacroMini(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.Black.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun NutritionStatChip(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray)
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = NeonGreen, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(label, color = Color.Gray, fontSize = 11.sp)
                Text(value, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DynamicMealCard(
    label: String,
    meal: DynamicNutritionMeal,
    onStatusChange: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray.copy(alpha = 0.85f)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(Modifier.weight(1f)) {
                    Text(label.uppercase(), color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(meal.foodName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(meal.quantity, color = Color.Gray, fontSize = 12.sp)
                }
                MealStatusBadge(meal.status, onStatusChange)
            }

            Spacer(Modifier.height(12.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MealMacroChip("Cal", "${meal.calories}")
                MealMacroChip("P", "${meal.protein}g")
                MealMacroChip("C", "${meal.carbs}g")
                MealMacroChip("F", "${meal.fats}g")
            }
        }
    }
}

@Composable
private fun MealStatusBadge(current: String, onStatusChange: (String) -> Unit) {
    val color = when (current) {
        "Completed" -> Color(0xFF4CAF50)
        "Skipped" -> Color(0xFFF44336)
        else -> Color.Gray
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = color.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
        modifier = Modifier.clickable {
            val next = when (current) {
                "Pending" -> "Completed"
                "Completed" -> "Skipped"
                else -> "Pending"
            }
            onStatusChange(next)
        }
    ) {
        Text(
            current,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun MealMacroChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color.Gray, fontSize = 10.sp)
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

private fun formatGoal(goal: String?): String =
    goal?.replace("_", " ")?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Goal not set"
