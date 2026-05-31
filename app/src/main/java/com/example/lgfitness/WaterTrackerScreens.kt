package com.example.lgfitness

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lgfitness.network.WaterTrackerData
import com.example.lgfitness.ui.theme.NeonGreen
import com.example.lgfitness.ui.theme.SurfaceGray

@Composable
fun WaterTrackerCard(
    viewModel: MainViewModel,
    water: WaterTrackerData?,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHost = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        if (viewModel.waterTracker == null) viewModel.fetchWaterTracker()
    }

    LaunchedEffect(water?.reminder) {
        val msg = water?.reminder
        if (!msg.isNullOrBlank() && viewModel.shouldShowWaterReminder()) {
            snackbarHost.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    val intakeMl = water?.currentWaterIntake ?: 0
    val goalMl = water?.dailyWaterGoal ?: 3000
    val currentL = water?.currentLiters ?: intakeMl / 1000f
    val goalL = water?.goalLiters ?: goalMl / 1000f
    val percent = water?.completionPercent ?: 0
    val remainingMl = water?.remainingMl ?: (goalMl - intakeMl).coerceAtLeast(0)
    val streak = water?.streak ?: 0

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("💧 Water Intake", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                if (streak > 0) {
                    Text("🔥 $streak Day Hydration Streak", color = NeonGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "${String.format("%.1f", currentL)} L / ${String.format("%.1f", goalL)} L",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 26.sp
            )
            Text("$percent% Complete · ${remainingMl} ml Remaining", color = Color.Gray, fontSize = 13.sp)

            Spacer(Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { (percent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(10.dp),
                color = Color(0xFF2196F3),
                trackColor = Color.Black.copy(alpha = 0.4f),
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
            )

            Spacer(Modifier.height(6.dp))
            Text("Daily Goal: ${goalMl} ml (weight × 40 ml)", color = Color.Gray, fontSize = 11.sp)

            Spacer(Modifier.height(16.dp))

            Text("Quick Add", color = NeonGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(250, 500, 750, 1000)) { ml ->
                    WaterQuickButton("+$ml ml") {
                        viewModel.addWater(ml) {
                            Toast.makeText(context, "+$ml ml added", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        viewModel.removeWater(250) {
                            Toast.makeText(context, "−250 ml", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Gray),
                    modifier = Modifier.weight(1f)
                ) { Text("−250 ml") }

                TextButton(onClick = onOpenHistory, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.History, null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("History", color = NeonGreen)
                }
            }

            water?.achievements?.filter { it.unlocked }?.take(3)?.let { badges ->
                Spacer(Modifier.height(12.dp))
                Text("Achievements", color = Color.Gray, fontSize = 11.sp)
                Spacer(Modifier.height(4.dp))
                badges.forEach { b ->
                    Text("✓ ${b.label}", color = NeonGreen, fontSize = 12.sp)
                }
            }
        }
    }

    Box(Modifier.fillMaxWidth()) {
        SnackbarHost(hostState = snackbarHost, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun WaterQuickButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterHistoryScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    var selectedRange by remember { mutableStateOf(7) }

    LaunchedEffect(selectedRange) {
        viewModel.fetchWaterHistory(selectedRange)
    }

    val history = viewModel.waterHistory

    Scaffold(
        containerColor = Color.Black,
        topBar = {
            TopAppBar(
                title = { Text("Water History", color = Color.White, fontWeight = FontWeight.Bold) },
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
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedRange == 7,
                        onClick = { selectedRange = 7 },
                        label = { Text("7 Days") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonGreen,
                            selectedLabelColor = Color.Black
                        )
                    )
                    FilterChip(
                        selected = selectedRange == 30,
                        onClick = { selectedRange = 30 },
                        label = { Text("30 Days") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonGreen,
                            selectedLabelColor = Color.Black
                        )
                    )
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatBox("Avg Intake", "${history?.averageLiters ?: 0} L", Modifier.weight(1f))
                    StatBox(
                        "Best Day",
                        history?.bestDay?.let { "${it.liters} L" } ?: "—",
                        Modifier.weight(1f)
                    )
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceGray)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Intake Chart", color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(16.dp))
                        if (history?.history.isNullOrEmpty()) {
                            Text("No history yet. Start tracking water today!", color = Color.Gray)
                        } else {
                            WaterBarChart(
                                data = history!!.history.map { it.liters },
                                labels = history.history.map { it.date.takeLast(5) },
                                goalLiters = (history.dailyWaterGoal / 1000f)
                            )
                        }
                    }
                }
            }

            items(history?.history?.reversed() ?: emptyList()) { day ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceGray)
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(day.date, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (day.goalMet) "Goal met ✓" else "Below goal",
                                color = if (day.goalMet) NeonGreen else Color.Gray,
                                fontSize = 12.sp
                            )
                        }
                        Text("${day.liters} L", color = Color(0xFF2196F3), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(label, color = Color.Gray, fontSize = 12.sp)
            Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
    }
}

@Composable
private fun WaterBarChart(data: List<Float>, labels: List<String>, goalLiters: Float) {
    val maxVal = (data.maxOrNull() ?: 1f).coerceAtLeast(goalLiters)

    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            val barWidth = size.width / (data.size * 2f)
            val gap = barWidth * 0.4f
            data.forEachIndexed { i, value ->
                val barHeight = (value / maxVal) * size.height * 0.85f
                val left = i * (barWidth + gap) + gap
                drawRoundRect(
                    color = androidx.compose.ui.graphics.Color(0xFF2196F3),
                    topLeft = Offset(left, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
            val goalY = size.height - (goalLiters / maxVal) * size.height * 0.85f
            drawLine(
                color = androidx.compose.ui.graphics.Color(0xFF39FF14),
                start = Offset(0f, goalY),
                end = Offset(size.width, goalY),
                strokeWidth = 2f
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            labels.forEach { label ->
                Text(label, color = Color.Gray, fontSize = 10.sp)
            }
        }
    }
}
