package com.example.lgfitness

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lgfitness.network.*
import com.example.lgfitness.ui.theme.NeonGreen
import com.example.lgfitness.ui.theme.SurfaceGray
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

private val DAYS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

@Composable
fun DynamicWorkoutScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onExerciseClick: (DynamicExercise) -> Unit
) {
    val plan = viewModel.workoutDashboard?.plan
    val analytics = viewModel.workoutAnalytics ?: viewModel.workoutDashboard?.analytics
    val cardio = viewModel.workoutDashboard?.cardio ?: plan?.cardioRecommendations

    val todayName = Calendar.getInstance().getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.ENGLISH) ?: "Monday"
    var selectedDay by remember { mutableStateOf(if (todayName in DAYS) todayName else "Monday") }

    var isTraining by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var durationSec by remember { mutableIntStateOf(0) }

    var restSeconds by remember { mutableIntStateOf(0) }
    var activeRest by remember { mutableIntStateOf(0) }

    var showSleepDialog by remember { mutableStateOf(false) }
    var showProgressiveOverloadPopup by remember { mutableStateOf(false) }

    val loggedSets = remember { mutableStateMapOf<String, List<Pair<Double, Int>>>() }

    LaunchedEffect(plan) {
        plan?.weeklyWorkoutPlan?.forEach { (_, day) ->
            day.exercises?.forEach { ex ->
                if (!loggedSets.containsKey(ex.exerciseName)) {
                    val defaultReps = ex.reps.substringBefore("-").toIntOrNull() ?: 8
                    loggedSets[ex.exerciseName] = List(ex.sets) { ex.weight to defaultReps }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.fetchSleepAnalytics()
        if (viewModel.traineeDashboard?.trainee?.hasSeenProgressiveOverloadPopup == false) {
            showProgressiveOverloadPopup = true
        }
    }

    LaunchedEffect(isTraining, isPaused) {
        if (isTraining && !isPaused) {
            while (true) {
                delay(1000)
                durationSec++
            }
        }
    }

    LaunchedEffect(restSeconds) {
        if (restSeconds > 0) {
            activeRest = restSeconds
            while (activeRest > 0) {
                delay(1000)
                activeRest--
            }
            restSeconds = 0
        }
    }

    val dayPlan = plan?.weeklyWorkoutPlan?.get(selectedDay)

    Scaffold(
        containerColor = Color.Black,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White)
                }
                Text("AI Training Plan", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ProgressiveOverloadTipCard()
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DAYS) { day ->
                        val selected = day == selectedDay
                        val completed = plan?.weeklyWorkoutPlan?.get(day)?.completed == true
                        FilterChip(
                            selected = selected,
                            onClick = { selectedDay = day },
                            label = { Text(day.take(3), fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonGreen,
                                selectedLabelColor = Color.Black,
                                containerColor = SurfaceGray,
                                labelColor = Color.White
                            ),
                            leadingIcon = if (completed) {
                                { Icon(Icons.Default.CheckCircle, null, tint = if (selected) Color.Black else NeonGreen, modifier = Modifier.size(14.dp)) }
                            } else null
                        )
                    }
                }
            }

            // SLEEP TRACKER & WORKOUT CARD ROW
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SleepTrackerCard(
                        modifier = Modifier.weight(0.45f),
                        analytics = viewModel.sleepAnalytics,
                        onClick = { showSleepDialog = true }
                    )

                    Card(
                        modifier = Modifier.weight(0.55f),
                        colors = CardDefaults.cardColors(containerColor = SurfaceGray),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("$selectedDay Focus", color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(dayPlan?.workoutType ?: "Rest Day", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
                            Text("${dayPlan?.muscleGroup ?: "Rest"}", color = Color.Gray, fontSize = 11.sp)
                            
                            val hasExercises = !dayPlan?.exercises.isNullOrEmpty()
                            if (hasExercises) {
                                Spacer(Modifier.height(12.dp))
                                if (!isTraining) {
                                    Button(
                                        onClick = { isTraining = true; isPaused = false },
                                        enabled = dayPlan?.completed != true,
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text(if (dayPlan?.completed == true) "Done" else "Start", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Timer, null, tint = NeonGreen, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${durationSec / 60}:${String.format("%02d", durationSec % 60)}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (viewModel.sleepAnalytics?.streak != null && viewModel.sleepAnalytics!!.streak > 0) {
                item {
                    Surface(
                        color = NeonGreen.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonGreen.copy(alpha = 0.3f))
                    ) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("🔥", fontSize = 14.sp)
                            Spacer(Modifier.width(8.dp))
                            Text("${viewModel.sleepAnalytics!!.streak} Day Recovery Streak", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (activeRest > 0) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = NeonGreen.copy(0.08f)), shape = RoundedCornerShape(16.dp)) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Rest: ${activeRest / 60}:${String.format("%02d", activeRest % 60)}", color = Color.White, fontWeight = FontWeight.Bold)
                            TextButton(onClick = { restSeconds = 0; activeRest = 0 }) {
                                Text("Skip", color = Color.Red)
                            }
                        }
                    }
                }
            }

            if (!dayPlan?.exercises.isNullOrEmpty()) {
                items(dayPlan!!.exercises!!) { ex ->
                    DynamicExerciseCard(
                        exercise = ex,
                        sets = loggedSets[ex.exerciseName] ?: emptyList(),
                        isTraining = isTraining,
                        onSetChange = { idx, weight, reps ->
                            val current = loggedSets[ex.exerciseName]?.toMutableList() ?: mutableListOf()
                            while (current.size <= idx) current.add(ex.weight to 8)
                            current[idx] = weight to reps
                            loggedSets[ex.exerciseName] = current
                        },
                        onRest = { sec -> restSeconds = sec },
                        onDetail = { onExerciseClick(ex) }
                    )
                }
            } else if (dayPlan?.workoutType != null) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = SurfaceGray), shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.FitnessCenter, null, tint = NeonGreen.copy(0.6f), modifier = Modifier.size(40.dp))
                            Text(dayPlan.workoutType, color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp, modifier = Modifier.padding(top = 12.dp))
                            Text(
                                if (dayPlan.workoutType.contains("Cardio")) "Complete cardio and hit your step target."
                                else "Recovery day — light movement recommended.",
                                color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }

            if (analytics != null) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = SurfaceGray), shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.padding(20.dp)) {
                            Text("Weekly Analytics", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                AnalyticsChip("Workouts", "${analytics.totalWorkouts}")
                                AnalyticsChip("Adherence", "${analytics.workoutAdherence}%")
                                AnalyticsChip("Best Day", analytics.bestWorkoutDay ?: "—")
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                AnalyticsChip("Missed", "${analytics.missedWorkouts}")
                                AnalyticsChip("Volume", "${analytics.totalVolume} kg")
                            }
                        }
                    }
                }
            }

            if (cardio != null) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = SurfaceGray), shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.padding(20.dp)) {
                            Text("AI Cardio Schedule", color = Color.White, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Steps", color = Color.Gray, fontSize = 12.sp)
                                Text("${cardio.stepGoal} Steps", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Cardio", color = Color.Gray, fontSize = 12.sp)
                                Text(cardio.cardioType, color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showSleepDialog) {
        LogSleepDialog(
            viewModel = viewModel,
            onDismiss = { showSleepDialog = false }
        )
    }

    if (showProgressiveOverloadPopup) {
        ProgressiveOverloadPopup(
            onDismiss = {
                showProgressiveOverloadPopup = false
                viewModel.markProgressiveOverloadPopupSeen()
            }
        )
    }
}

@Composable
fun SleepTrackerCard(
    modifier: Modifier = Modifier,
    analytics: SleepAnalytics?,
    onClick: () -> Unit
) {
    val recent = analytics?.recent
    val colorStr = recent?.color ?: "Gray"
    val statusColor = when (colorStr) {
        "Red" -> Color.Red
        "Green" -> Color(0xFF4CAF50)
        "NeonGreen" -> NeonGreen
        "Orange" -> Color(0xFFFF9800)
        else -> Color.Gray
    }

    Card(
        modifier = modifier.clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = SurfaceGray),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(recent?.icon ?: "🌙", fontSize = 16.sp)
                Spacer(Modifier.width(8.dp))
                Text("Sleep Tracker", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
            
            Spacer(Modifier.height(10.dp))
            
            Text(
                text = if (recent != null) "${recent.hours}h" else "Log",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black
            )
            
            if (recent != null) {
                Text(
                    text = recent.status,
                    color = statusColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            } else {
                Text("Recovery Info", color = Color.Gray, fontSize = 9.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
fun LogSleepDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    var hours by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text("Log Sleep", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("How many hours did you sleep last night?", color = Color.Gray, fontSize = 14.sp)
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = hours,
                    onValueChange = { hours = it },
                    label = { Text("Hours") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = Color.DarkGray
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = hours.toDoubleOrNull() ?: 0.0
                    viewModel.logSleep(h) { onDismiss() }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                enabled = hours.isNotEmpty()
            ) {
                Text("SAVE", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = Color.Gray)
            }
        }
    )
}

@Composable
private fun AnalyticsChip(label: String, value: String) {
    Column(
        modifier = Modifier.background(Color.Black.copy(0.3f), RoundedCornerShape(12.dp)).padding(12.dp).widthIn(min = 90.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(value, color = NeonGreen, fontWeight = FontWeight.Black, fontSize = 13.sp)
    }
}

@Composable
private fun DynamicExerciseCard(
    exercise: DynamicExercise,
    sets: List<Pair<Double, Int>>,
    isTraining: Boolean,
    onSetChange: (Int, Double, Int) -> Unit,
    onRest: (Int) -> Unit,
    onDetail: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onDetail() },
        colors = CardDefaults.cardColors(containerColor = SurfaceGray),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("${exercise.muscleGroup} • ${exercise.exerciseType}", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(exercise.exerciseName, color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
                }
                Surface(color = NeonGreen.copy(0.15f), shape = RoundedCornerShape(12.dp)) {
                    Text("${exercise.sets}x${exercise.reps}", color = NeonGreen, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), fontSize = 12.sp)
                }
            }

            Text(exercise.instructions ?: "", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp), maxLines = 2)

            sets.forEachIndexed { idx, (weight, reps) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Set ${idx + 1}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(48.dp))
                    OutlinedTextField(
                        value = if (weight > 0) weight.toString() else "",
                        onValueChange = { onSetChange(idx, it.toDoubleOrNull() ?: 0.0, reps) },
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                        label = { Text("kg", fontSize = 10.sp) },
                        enabled = isTraining,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = if (reps > 0) reps.toString() else "",
                        onValueChange = { onSetChange(idx, weight, it.toIntOrNull() ?: 0) },
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                        label = { Text("reps", fontSize = 10.sp) },
                        enabled = isTraining,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    IconButton(onClick = {
                        val sec = exercise.restTime.filter { it.isDigit() }.toIntOrNull() ?: 90
                        onRest(sec)
                    }) {
                        Icon(Icons.Default.Timer, null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Row(Modifier.padding(top = 8.dp)) {
                listOf(30, 60, 90, 120).forEach { sec ->
                    TextButton(onClick = { onRest(sec) }) {
                        Text("${sec}s", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun DynamicExerciseDetailScreen(exercise: DynamicExercise, onBack: () -> Unit) {
    Scaffold(
        containerColor = Color.Black,
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White)
                }
                Text("Exercise Details", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(24.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth().height(180.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceGray),
                shape = RoundedCornerShape(24.dp)
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.FitnessCenter, null, tint = NeonGreen, modifier = Modifier.size(56.dp))
                        Text("Video Coming Soon", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }

            Text("${exercise.muscleGroup} • ${exercise.exerciseType}", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(exercise.exerciseName, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailStat("Sets", "${exercise.sets}", Modifier.weight(1f))
                DetailStat("Reps", exercise.reps, Modifier.weight(1f))
                DetailStat("Rest", exercise.restTime, Modifier.weight(1f))
            }

            Card(colors = CardDefaults.cardColors(containerColor = SurfaceGray), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(20.dp)) {
                    Text("Instructions", color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(exercise.instructions ?: "No instructions available.", color = Color.Gray, lineHeight = 22.sp)
                }
            }
        }
    }
}

@Composable
fun DetailStat(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = SurfaceGray), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(label, color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(value, color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
        }
    }
}
