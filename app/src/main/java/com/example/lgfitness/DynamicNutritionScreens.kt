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
fun DynamicNutritionDashboardScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val trainingMode = viewModel.authResponse?.trainingMode ?: "PERSONAL_TRAINING"
    val nutrition = viewModel.nutritionDashboard
    val plan = nutrition?.plan

    LaunchedEffect(Unit) {
        viewModel.fetchNutritionDashboard()
    }

    Scaffold(
        containerColor = Color.Black,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Nutrition Engine", color = Color.White, fontWeight = FontWeight.Bold)
                        Text(
                            if (trainingMode == "SELF_GUIDED") "AI Dynamic Plan" else "Coach Assigned",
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
        when {
            viewModel.isLoading && plan == null && nutrition == null -> {
                Box(
                    Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = NeonGreen)
                }
            }

            trainingMode == "PERSONAL_TRAINING" -> {
                CoachNutritionPlaceholder(Modifier.padding(padding))
            }

            nutrition?.isOnboarded == false -> {
                Box(
                    Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        nutrition.message ?: "Please complete your nutrition onboarding profile first.",
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }

            plan != null -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        NutritionTargetsCard(plan, nutrition?.nutritionScore ?: 0)
                    }

                    item {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NutritionStatChip(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Default.WaterDrop,
                                label = "Water",
                                value = "${plan.waterTarget ?: 0} L"
                            )
                            NutritionStatChip(
                                modifier = Modifier.weight(1f),
                                icon = Icons.Default.DirectionsWalk,
                                label = "Steps",
                                value = "${plan.stepGoal ?: 0}"
                            )
                        }
                    }

                    item {
                        OutlinedButton(
                            onClick = {
                                viewModel.triggerNutritionWeeklyAdjust { msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonGreen),
                            enabled = !viewModel.isLoading
                        ) {
                            Icon(Icons.Default.AutoFixHigh, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Weekly Calorie Calibration")
                        }
                    }

                    item {
                        Text(
                            "TODAY'S MEALS",
                            color = NeonGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.sp
                        )
                    }

                    val meals = plan.mealPlan.orEmpty()
                    items(MEAL_ORDER) { (key, label) ->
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

                    item {
                        PremiumCard(
                            title = "💊 Supplement Stack",
                            content = {
                                val supplements = plan.supplements.orEmpty()
                                if (supplements.isEmpty()) {
                                    Text("No supplements recommended.", color = Color.Gray, fontSize = 13.sp)
                                } else {
                                    supplements.forEach { supp ->
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp),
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
                }
            }

            else -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("Unable to load nutrition plan.", color = Color.Gray)
                }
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
private fun NutritionTargetsCard(plan: com.example.lgfitness.network.DynamicNutritionPlan, score: Int) {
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
