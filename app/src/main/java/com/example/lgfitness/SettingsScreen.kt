package com.example.lgfitness

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import coil.compose.AsyncImage
import com.example.lgfitness.network.NotificationSettings
import com.example.lgfitness.network.UpdateTraineeSettingsRequest
import com.example.lgfitness.network.UpdateTrainerProfileRequest
import com.example.lgfitness.ui.theme.NeonGreen
import com.example.lgfitness.ui.theme.SurfaceGray

private const val APP_VERSION = "1.0.0"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val role = SessionManager.normalizeRole(viewModel.authResponse?.role) ?: "trainee"
    val isTrainer = role == "trainer"
    val isSelfGuided = viewModel.authResponse?.trainingMode == "SELF_GUIDED"

    var showLogoutDialog by remember { mutableStateOf(false) }
    var showEditProfile by remember { mutableStateOf(false) }
    var showFitnessEdit by remember { mutableStateOf(false) }
    var showTrainerGymEdit by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { viewModel.checkHealthPermissions() }

    LaunchedEffect(Unit) {
        viewModel.fetchSettings()
        viewModel.initializeHealthConnect(context)
    }

    val notifications = remember(
        viewModel.traineeSettings,
        viewModel.trainerSettings
    ) {
        viewModel.traineeSettings?.settings?.notifications
            ?: viewModel.trainerSettings?.settings?.notifications
            ?: NotificationSettings()
    }
    var localNotifications by remember(notifications) { mutableStateOf(notifications) }

    val subscriptionTier = viewModel.traineeSettings?.settings?.subscriptionTier
        ?: viewModel.trainerSettings?.settings?.subscriptionTier
        ?: "Free"

    val profileName = if (isTrainer) {
        viewModel.trainerSettings?.profile?.name ?: viewModel.authResponse?.name ?: "User"
    } else {
        viewModel.traineeSettings?.profile?.name ?: viewModel.authResponse?.name ?: "User"
    }
    val profileEmail = if (isTrainer) {
        viewModel.trainerSettings?.profile?.email ?: viewModel.authResponse?.email ?: ""
    } else {
        viewModel.traineeSettings?.profile?.email ?: viewModel.authResponse?.email ?: ""
    }
    val profilePhoto = if (isTrainer) viewModel.trainerSettings?.profile?.profilePhoto else null
    val roleLabel = when {
        isTrainer -> "Trainer"
        isSelfGuided -> "Self Guided Trainee"
        else -> "Trainee"
    }

  Scaffold(
        containerColor = Color.Black,
        topBar = {
            TopAppBar(
                title = { Text("Settings", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = NeonGreen)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
            )
        }
    ) { padding ->
        if (viewModel.isLoading && viewModel.traineeSettings == null && viewModel.trainerSettings == null) {
            Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = NeonGreen)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SettingsProfileHeader(
                        name = profileName,
                        email = profileEmail,
                        role = roleLabel,
                        membership = subscriptionTier,
                        photoUrl = profilePhoto,
                        onEditProfile = { showEditProfile = true }
                    )
                }

                item { SettingsSectionTitle("Account") }
                item {
                    SettingsCard {
                        SettingsNavRow("Personal Information", Icons.Default.Person) {
                            showEditProfile = true
                        }
                        SettingsDivider()
                        SettingsNavRow("Change Password", Icons.Default.Lock) {
                            toast(context, "Password change — coming soon")
                        }
                        SettingsDivider()
                        SettingsNavRow("Connected Accounts", Icons.Default.Link) {
                            toast(context, "Manage connected accounts — coming soon")
                        }
                        SettingsDivider()
                        val googleConnected = viewModel.traineeSettings?.connectedGoogle
                            ?: viewModel.trainerSettings?.connectedGoogle
                            ?: (profileEmail.isNotBlank())
                        SettingsInfoRow(
                            "Google Account",
                            if (googleConnected) "Connected" else "Not connected",
                            Icons.Default.AccountCircle
                        )
                    }
                }

                if (!isTrainer) {
                    item { SettingsSectionTitle("Training Profile") }
                    item {
                        val p = viewModel.traineeSettings?.profile
                        SettingsCard {
                            SettingsInfoRow(
                                "Training Mode",
                                formatLabel(p?.trainingMode ?: "PERSONAL_TRAINING"),
                                Icons.Default.FitnessCenter
                            )
                            SettingsDivider()
                            SettingsInfoRow(
                                "Fitness Goal",
                                formatLabel(p?.fitnessGoal ?: "NOT SET"),
                                Icons.Default.TrackChanges
                            )
                            SettingsDivider()
                            SettingsInfoRow("Weight", "${p?.weight?.toInt() ?: "—"} kg", Icons.Default.MonitorWeight)
                            SettingsDivider()
                            SettingsInfoRow("Height", "${p?.height?.toInt() ?: "—"} cm", Icons.Default.Height)
                            SettingsDivider()
                            SettingsInfoRow("Age", "${p?.age ?: "—"}", Icons.Default.Cake)
                            SettingsDivider()
                            SettingsInfoRow("Daily Calories", "${p?.dailyCalories ?: 2000} kcal", Icons.Default.LocalFireDepartment)
                            SettingsDivider()
                            SettingsInfoRow("Protein Target", "${p?.dailyProtein ?: 150} g", Icons.Default.Egg)
                            SettingsDivider()
                            SettingsInfoRow("Water Target", "${p?.dailyWater ?: 3000} ml", Icons.Default.WaterDrop)
                            SettingsDivider()
                            SettingsInfoRow("Step Goal", "${p?.dailySteps ?: 10000}", Icons.Default.DirectionsWalk)
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { showFitnessEdit = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Update Metrics", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    item { SettingsSectionTitle("Coach Profile") }
                    item {
                        val p = viewModel.trainerSettings?.profile
                        val clients = viewModel.trainerSettings?.activeClients ?: 0
                        SettingsCard {
                            SettingsInfoRow("Gym Name", p?.gymName ?: "—", Icons.Default.Business)
                            SettingsDivider()
                            SettingsInfoRow("Gym Address", p?.gymAddress ?: "—", Icons.Default.LocationOn)
                            SettingsDivider()
                            SettingsInfoRow("Experience", "${p?.experience ?: 0} years", Icons.Default.WorkspacePremium)
                            SettingsDivider()
                            SettingsInfoRow("Specialization", p?.specialization?.ifBlank { "—" } ?: "—", Icons.Default.Star)
                            SettingsDivider()
                            SettingsInfoRow("Active Clients", "$clients", Icons.Default.Groups)
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { showTrainerGymEdit = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Edit Gym & Profile", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item { SettingsSectionTitle("Notifications") }
                item {
                    SettingsCard {
                        NotificationToggle("Workout Reminders", localNotifications.workoutReminders) {
                            localNotifications = localNotifications.copy(workoutReminders = it)
                            viewModel.saveNotificationSettings(localNotifications)
                        }
                        SettingsDivider()
                        NotificationToggle("Meal Reminders", localNotifications.mealReminders) {
                            localNotifications = localNotifications.copy(mealReminders = it)
                            viewModel.saveNotificationSettings(localNotifications)
                        }
                        SettingsDivider()
                        NotificationToggle("Water Reminders", localNotifications.waterReminders) {
                            localNotifications = localNotifications.copy(waterReminders = it)
                            viewModel.saveNotificationSettings(localNotifications)
                        }
                        SettingsDivider()
                        NotificationToggle("Progress Check Reminders", localNotifications.progressCheckReminders) {
                            localNotifications = localNotifications.copy(progressCheckReminders = it)
                            viewModel.saveNotificationSettings(localNotifications)
                        }
                        SettingsDivider()
                        NotificationToggle("Coach Messages", localNotifications.coachMessages) {
                            localNotifications = localNotifications.copy(coachMessages = it)
                            viewModel.saveNotificationSettings(localNotifications)
                        }
                    }
                }

                if (!isTrainer && isSelfGuided) {
                    item { SettingsSectionTitle("Fitness Preferences") }
                    item {
                        val p = viewModel.traineeSettings?.profile
                        SettingsCard {
                            SettingsInfoRow("Goal", formatLabel(p?.fitnessGoal ?: ""), Icons.Default.Flag)
                            SettingsDivider()
                            SettingsInfoRow("Activity Level", p?.activityLevel ?: "—", Icons.Default.DirectionsRun)
                            SettingsDivider()
                            SettingsInfoRow("Diet Type", p?.dietType ?: "—", Icons.Default.Restaurant)
                            SettingsDivider()
                            SettingsInfoRow("Budget", p?.budgetType ?: "—", Icons.Default.Savings)
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { showFitnessEdit = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Change Preferences", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (!isTrainer) {
                    item { SettingsSectionTitle("Health Connect") }
                    item {
                        val connected = viewModel.hasHealthPermissions
                        val statusText = when {
                            viewModel.healthConnectStatus == HealthConnectClient.SDK_UNAVAILABLE -> "Not Available"
                            connected -> "Connected"
                            else -> "Not Connected"
                        }
                        SettingsCard {
                            SettingsInfoRow("Status", statusText, Icons.Default.HealthAndSafety)
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        if (viewModel.healthConnectStatus == HealthConnectClient.SDK_UNAVAILABLE) {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(
                                                    "https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata"
                                                ))
                                            )
                                        } else {
                                            permissionLauncher.launch(viewModel.getHealthPermissionsList())
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonGreen),
                                    border = ButtonDefaults.outlinedButtonBorder.copy(brush = Brush.linearGradient(listOf(NeonGreen, NeonGreen)))
                                ) { Text("Connect", fontSize = 12.sp) }
                                OutlinedButton(
                                    onClick = { viewModel.checkHealthPermissions() },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Gray)
                                ) { Text("Disconnect", fontSize = 12.sp) }
                                Button(
                                    onClick = { viewModel.syncHealthData(showLoading = true) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = Color.Black)
                                ) { Text("Sync", fontSize = 12.sp) }
                            }
                        }
                    }
                }

                item { SettingsSectionTitle("Privacy & Security") }
                item {
                    SettingsCard {
                        SettingsNavRow("Change Password", Icons.Default.Lock) {
                            toast(context, "Password change — coming soon")
                        }
                        SettingsDivider()
                        SettingsNavRow("Delete Account", Icons.Default.DeleteForever) {
                            toast(context, "Contact support to delete your account")
                        }
                        SettingsDivider()
                        SettingsNavRow("Privacy Policy", Icons.Default.Policy) {
                            openUrl(context, "https://anup.fitness/privacy")
                        }
                        SettingsDivider()
                        SettingsNavRow("Terms & Conditions", Icons.Default.Gavel) {
                            openUrl(context, "https://anup.fitness/terms")
                        }
                    }
                }

                item { SettingsSectionTitle("Support") }
                item {
                    SettingsCard {
                        listOf(
                            "Help Center" to Icons.Default.Help,
                            "Contact Support" to Icons.Default.SupportAgent,
                            "Report Bug" to Icons.Default.BugReport,
                            "Send Feedback" to Icons.Default.Feedback,
                            "Rate App" to Icons.Default.StarRate
                        ).forEachIndexed { i, (label, icon) ->
                            if (i > 0) SettingsDivider()
                            SettingsNavRow(label, icon) { toast(context, "$label — coming soon") }
                        }
                    }
                }

                item { SettingsSectionTitle("About") }
                item {
                    SettingsCard {
                        SettingsInfoRow("App", "Anup Fitness Coach", Icons.Default.Apps)
                        SettingsDivider()
                        SettingsInfoRow("Version", APP_VERSION, Icons.Default.Info)
                        SettingsDivider()
                        SettingsInfoRow("Developer", "Anup Fitness Team", Icons.Default.Code)
                        SettingsDivider()
                        SettingsNavRow("Website", Icons.Default.Language) {
                            openUrl(context, "https://anup.fitness")
                        }
                        SettingsDivider()
                        SettingsNavRow("Instagram", Icons.Default.CameraAlt) {
                            openUrl(context, "https://instagram.com/anup.fitness")
                        }
                    }
                }

                item { SettingsSectionTitle("Premium") }
                item {
                    SettingsCard {
                        SettingsInfoRow("Subscription", subscriptionTier, Icons.Default.WorkspacePremium)
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { toast(context, "Upgrade plans — coming soon") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonGreen),
                            border = ButtonDefaults.outlinedButtonBorder.copy(
                                brush = Brush.linearGradient(listOf(NeonGreen, NeonGreen))
                            )
                        ) {
                            Text("Upgrade Plan", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                item { SettingsSectionTitle("Session") }
                item {
                    SettingsCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showLogoutDialog = true }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Color(0xFFFF5252))
                            Spacer(Modifier.width(16.dp))
                            Text("Logout", color = Color(0xFFFF5252), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                item { Spacer(Modifier.height(32.dp)) }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = SurfaceGray,
            title = { Text("Logout", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to logout?", color = Color.Gray) },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    onLogout()
                }) { Text("Logout", color = Color(0xFFFF5252), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel", color = NeonGreen)
                }
            }
        )
    }

    if (showEditProfile) {
        if (isTrainer) {
            val p = viewModel.trainerSettings?.profile
            EditProfileDialog(
                title = "Edit Profile",
                name = p?.name ?: "",
                phone = p?.phone ?: "",
                onDismiss = { showEditProfile = false },
                onSave = { name, phone ->
                    viewModel.saveTrainerSettings(
                        UpdateTrainerProfileRequest(name = name, phone = phone)
                    ) { showEditProfile = false }
                }
            )
        } else {
            val p = viewModel.traineeSettings?.profile
            EditProfileDialog(
                title = "Edit Profile",
                name = p?.name ?: "",
                phone = p?.phone ?: "",
                onDismiss = { showEditProfile = false },
                onSave = { name, phone ->
                    viewModel.saveTraineeSettings(
                        UpdateTraineeSettingsRequest(name = name, phone = phone)
                    ) { showEditProfile = false }
                }
            )
        }
    }

    if (showFitnessEdit && !isTrainer) {
        TraineeFitnessEditDialog(
            viewModel = viewModel,
            onDismiss = { showFitnessEdit = false }
        )
    }

    if (showTrainerGymEdit && isTrainer) {
        TrainerGymEditDialog(
            viewModel = viewModel,
            onDismiss = { showTrainerGymEdit = false }
        )
    }
}

@Composable
private fun SettingsProfileHeader(
    name: String,
    email: String,
    role: String,
    membership: String,
    photoUrl: String?,
    onEditProfile: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1A1A1A), SurfaceGray)
                    )
                )
                .padding(20.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .border(2.dp, NeonGreen, CircleShape)
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = "$BASE_URL$photoUrl",
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Text(
                            name.take(1).uppercase(),
                            color = NeonGreen,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                Text(email, color = Color.Gray, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(role)
                    Chip(membership)
                }
                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onEditProfile,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonGreen),
                    border = ButtonDefaults.outlinedButtonBorder.copy(
                        brush = Brush.linearGradient(listOf(NeonGreen, NeonGreen))
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Edit Profile")
                }
            }
        }
    }
}

@Composable
private fun Chip(text: String) {
    Surface(
        color = Color.Black,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.5f))
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            color = NeonGreen,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        title.uppercase(),
        color = NeonGreen,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray)
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(color = Color.Black.copy(alpha = 0.4f), modifier = Modifier.padding(vertical = 8.dp))
}

@Composable
private fun SettingsInfoRow(label: String, value: String, icon: ImageVector) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = NeonGreen, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = Color.Gray, fontSize = 12.sp)
            Text(value, color = Color.White, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun SettingsNavRow(label: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = NeonGreen, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = Color.White, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color.Gray)
    }
}

@Composable
private fun NotificationToggle(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.White)
        Switch(
            checked = checked,
            onCheckedChange = onChecked,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = NeonGreen,
                uncheckedThumbColor = Color.Gray,
                uncheckedTrackColor = Color.DarkGray
            )
        )
    }
}

@Composable
private fun EditProfileDialog(
    title: String,
    name: String,
    phone: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var editName by remember { mutableStateOf(name) }
    var editPhone by remember { mutableStateOf(phone) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text(title, color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    label = { Text("Name") },
                    singleLine = true,
                    colors = settingsFieldColors()
                )
                OutlinedTextField(
                    value = editPhone,
                    onValueChange = { editPhone = it },
                    label = { Text("Phone") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = settingsFieldColors()
                )
                Text(
                    "Profile photo upload — coming soon",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(editName.trim(), editPhone.trim()) }) {
                Text("Save", color = NeonGreen, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color.Gray) }
        }
    )
}

@Composable
private fun TraineeFitnessEditDialog(viewModel: MainViewModel, onDismiss: () -> Unit) {
    val p = viewModel.traineeSettings?.profile
    var goal by remember { mutableStateOf(p?.fitnessGoal ?: "BULKING") }
    var activity by remember { mutableStateOf(p?.activityLevel ?: "Moderate") }
    var diet by remember { mutableStateOf(p?.dietType ?: "Non Vegetarian") }
    var budget by remember { mutableStateOf(p?.budgetType ?: "Medium") }
    var weight by remember { mutableStateOf(p?.weight?.toString() ?: "") }
    var height by remember { mutableStateOf(p?.height?.toString() ?: "") }
    var age by remember { mutableStateOf(p?.age?.toString() ?: "") }
    var calories by remember { mutableStateOf(p?.dailyCalories?.toString() ?: "2000") }
    var protein by remember { mutableStateOf(p?.dailyProtein?.toString() ?: "150") }
    var water by remember { mutableStateOf(p?.dailyWater?.toString() ?: "3000") }
    var steps by remember { mutableStateOf(p?.dailySteps?.toString() ?: "10000") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text("Update Fitness Profile", color = Color.White) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 400.dp)) {
                item {
                    OutlinedTextField(value = goal, onValueChange = { goal = it }, label = { Text("Goal (BULKING, FAT_LOSS...)") }, modifier = Modifier.fillMaxWidth(), colors = settingsFieldColors())
                }
                item {
                    OutlinedTextField(value = activity, onValueChange = { activity = it }, label = { Text("Activity Level") }, modifier = Modifier.fillMaxWidth(), colors = settingsFieldColors())
                }
                item {
                    OutlinedTextField(value = diet, onValueChange = { diet = it }, label = { Text("Diet Type") }, modifier = Modifier.fillMaxWidth(), colors = settingsFieldColors())
                }
                item {
                    OutlinedTextField(value = budget, onValueChange = { budget = it }, label = { Text("Budget") }, modifier = Modifier.fillMaxWidth(), colors = settingsFieldColors())
                }
                item {
                    OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("Weight (kg)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = settingsFieldColors())
                }
                item {
                    OutlinedTextField(value = height, onValueChange = { height = it }, label = { Text("Height (cm)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = settingsFieldColors())
                }
                item {
                    OutlinedTextField(value = age, onValueChange = { age = it }, label = { Text("Age") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = settingsFieldColors())
                }
                item {
                    OutlinedTextField(value = calories, onValueChange = { calories = it }, label = { Text("Daily Calories") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = settingsFieldColors())
                }
                item {
                    OutlinedTextField(value = protein, onValueChange = { protein = it }, label = { Text("Protein (g)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = settingsFieldColors())
                }
                item {
                    OutlinedTextField(value = water, onValueChange = { water = it }, label = { Text("Water (ml)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = settingsFieldColors())
                }
                item {
                    OutlinedTextField(value = steps, onValueChange = { steps = it }, label = { Text("Step Goal") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = settingsFieldColors())
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                viewModel.saveTraineeSettings(
                    UpdateTraineeSettingsRequest(
                        fitnessGoal = goal,
                        activityLevel = activity,
                        dietType = diet,
                        budgetType = budget,
                        weight = weight.toDoubleOrNull(),
                        height = height.toDoubleOrNull(),
                        age = age.toIntOrNull(),
                        dailyCalories = calories.toIntOrNull(),
                        dailyProtein = protein.toIntOrNull(),
                        dailyWater = water.toIntOrNull(),
                        dailySteps = steps.toIntOrNull()
                    )
                ) { onDismiss() }
            }) { Text("Save", color = NeonGreen, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color.Gray) }
        }
    )
}

@Composable
private fun TrainerGymEditDialog(viewModel: MainViewModel, onDismiss: () -> Unit) {
    val p = viewModel.trainerSettings?.profile
    var gymName by remember { mutableStateOf(p?.gymName ?: "") }
    var gymAddress by remember { mutableStateOf(p?.gymAddress ?: "") }
    var experience by remember { mutableStateOf(p?.experience?.toString() ?: "0") }
    var specialization by remember { mutableStateOf(p?.specialization ?: "") }
    var phone by remember { mutableStateOf(p?.phone ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text("Gym & Contact", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = gymName, onValueChange = { gymName = it }, label = { Text("Gym Name") }, modifier = Modifier.fillMaxWidth(), colors = settingsFieldColors())
                OutlinedTextField(value = gymAddress, onValueChange = { gymAddress = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth(), colors = settingsFieldColors())
                OutlinedTextField(value = experience, onValueChange = { experience = it }, label = { Text("Years Experience") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = settingsFieldColors())
                OutlinedTextField(value = specialization, onValueChange = { specialization = it }, label = { Text("Specialization") }, modifier = Modifier.fillMaxWidth(), colors = settingsFieldColors())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), colors = settingsFieldColors())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                viewModel.saveTrainerSettings(
                    UpdateTrainerProfileRequest(
                        gymName = gymName,
                        gymAddress = gymAddress,
                        experience = experience.toIntOrNull(),
                        specialization = specialization,
                        phone = phone
                    )
                ) { onDismiss() }
            }) { Text("Save", color = NeonGreen, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color.Gray) }
        }
    )
}

@Composable
private fun settingsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = NeonGreen,
    unfocusedBorderColor = Color.Gray,
    focusedLabelColor = NeonGreen,
    unfocusedLabelColor = Color.Gray,
    cursorColor = NeonGreen
)

private fun formatLabel(raw: String): String =
    raw.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }

private fun toast(context: Context, msg: String) =
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        toast(context, "Could not open link")
    }
}
