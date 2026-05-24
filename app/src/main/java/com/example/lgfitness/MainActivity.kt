package com.example.lgfitness

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lgfitness.network.TrainerLoginRequest
import com.example.lgfitness.network.TraineeLoginRequest
import com.example.lgfitness.network.RegisterTraineeRequest
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import android.provider.OpenableColumns
import java.io.FileOutputStream
import java.io.File
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lgfitness.ui.theme.LGFitnessTheme
import com.example.lgfitness.ui.theme.NeonGreen
import com.example.lgfitness.ui.theme.SurfaceGray
import kotlinx.coroutines.delay

import java.util.Locale

import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale

const val BASE_URL = "http://10.0.2.2:5000" // Use 10.0.2.2 for Android Emulator to hit localhost

sealed class Screen {
    object Splash : Screen()
    object RoleSelection : Screen()
    object TrainerLogin : Screen()
    object TraineeLogin : Screen()
    object TrainerDashboard : Screen()
    object TraineeDashboard : Screen()
    object TrainerVerification : Screen()
    object AdminDashboard : Screen()
    data class ManageTrainee(val trainee: com.example.lgfitness.network.Trainee) : Screen()
    data class ExerciseList(val workoutPlan: com.example.lgfitness.network.WorkoutPlan) : Screen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LGFitnessTheme {
                val viewModel: MainViewModel = viewModel()
                var currentScreen by remember { mutableStateOf<Screen>(Screen.Splash) }
                
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AnimatedContent(
                        targetState = currentScreen,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(500)) togetherWith fadeOut(animationSpec = tween(500))
                        },
                        label = "ScreenTransition"
                    ) { screen ->
                        when (screen) {
                            is Screen.Splash -> SplashScreen { currentScreen = Screen.RoleSelection }
                            is Screen.RoleSelection -> RoleSelectionScreen(
                                onTrainerClick = { currentScreen = Screen.TrainerLogin },
                                onTraineeClick = { currentScreen = Screen.TraineeLogin }
                            )
                            is Screen.TrainerLogin -> LoginScreen(
                                viewModel = viewModel,
                                title = "Coach Login",
                                subtitle = "Manage your athletes",
                                onLogin = {
                                    when (viewModel.authResponse?.role) {
                                        "admin" -> currentScreen = Screen.AdminDashboard
                                        else -> {
                                            if (viewModel.authResponse?.status == "Approved") {
                                                currentScreen = Screen.TrainerDashboard
                                            } else {
                                                currentScreen = Screen.TrainerVerification
                                            }
                                        }
                                    }
                                },
                                onBack = { currentScreen = Screen.RoleSelection }
                            )
                            is Screen.TraineeLogin -> TraineeAuthScreen(
                                viewModel = viewModel,
                                onLogin = { currentScreen = Screen.TraineeDashboard },
                                onBack = { currentScreen = Screen.RoleSelection }
                            )
                            is Screen.TrainerVerification -> TrainerVerificationScreen(
                                viewModel = viewModel,
                                onLogout = { currentScreen = Screen.RoleSelection },
                                onApproved = { currentScreen = Screen.TrainerDashboard }
                            )
                            is Screen.TrainerDashboard -> TrainerDashboardScreen(
                                viewModel = viewModel,
                                onLogout = { currentScreen = Screen.RoleSelection },
                                onTraineeClick = { trainee -> currentScreen = Screen.ManageTrainee(trainee) }
                            )
                            is Screen.TraineeDashboard -> TraineeDashboardScreen(
                                viewModel = viewModel,
                                onLogout = { currentScreen = Screen.RoleSelection },
                                onViewExercises = { workoutPlan -> currentScreen = Screen.ExerciseList(workoutPlan) }
                            )
                            is Screen.ManageTrainee -> ManageTraineeScreen(
                                trainee = screen.trainee,
                                viewModel = viewModel,
                                onBack = { currentScreen = Screen.TrainerDashboard }
                            )
                            is Screen.AdminDashboard -> AdminDashboardScreen(
                                viewModel = viewModel,
                                onLogout = { currentScreen = Screen.RoleSelection }
                            )
                            is Screen.ExerciseList -> ExerciseListScreen(
                                workoutPlan = screen.workoutPlan,
                                onBack = { currentScreen = Screen.TraineeDashboard }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SplashScreen(onNext: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(2000)
        onNext()
    }
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "RUKD",
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Black,
                color = Color.White,
                letterSpacing = 8.sp
            )
            Text(
                text = "FITNESS",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = NeonGreen,
                letterSpacing = 4.sp
            )
        }
    }
}

@Composable
fun RoleSelectionScreen(onTrainerClick: () -> Unit, onTraineeClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Welcome to RUKD",
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Select your role to continue",
            color = Color.Gray,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(48.dp))

        RoleButton(
            title = "I AM A TRAINEE",
            subtitle = "Access your personalized plan",
            icon = Icons.Default.Person,
            onClick = onTraineeClick,
            isPrimary = true
        )
        Spacer(modifier = Modifier.height(16.dp))
        RoleButton(
            title = "I AM A COACH",
            subtitle = "Manage and track trainees",
            icon = Icons.Default.Edit,
            onClick = onTrainerClick,
            isPrimary = false
        )
    }
}

@Composable
fun RoleButton(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit, isPrimary: Boolean) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPrimary) NeonGreen else SurfaceGray
        )
    ) {
        Row(
            modifier = Modifier.padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isPrimary) Color.Black else NeonGreen,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isPrimary) Color.Black else Color.White,
                    fontSize = 18.sp
                )
                Text(
                    text = subtitle,
                    color = if (isPrimary) Color.Black.copy(alpha = 0.7f) else Color.Gray,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
fun TraineeAuthScreen(viewModel: MainViewModel, onLogin: () -> Unit, onBack: () -> Unit) {
    var isRegistering by remember { mutableStateOf(false) }

    if (isRegistering) {
        TraineeRegisterScreen(viewModel, onBack = { isRegistering = false })
    } else {
        TraineeLoginScreen(viewModel, onLogin = onLogin, onRegister = { isRegistering = true }, onBack = onBack)
    }
}

@Composable
fun TraineeLoginScreen(viewModel: MainViewModel, onLogin: () -> Unit, onRegister: () -> Unit, onBack: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        IconButton(onClick = onBack, modifier = Modifier.padding(top = 16.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text("Trainee Login", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = Color.White)
        Text("Enter your credentials to access your dashboard.", color = Color.Gray)
        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = NeonGreen,
                unfocusedBorderColor = Color.Gray
            )
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = NeonGreen,
                unfocusedBorderColor = Color.Gray
            )
        )

        viewModel.errorMessage?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(it, color = Color.Red, fontSize = 14.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = { viewModel.loginTrainee(TraineeLoginRequest(email, password), onLogin) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
            shape = RoundedCornerShape(16.dp),
            enabled = email.isNotEmpty() && password.isNotEmpty() && !viewModel.isLoading
        ) {
            if (viewModel.isLoading) {
                CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(24.dp))
            } else {
                Text("LOGIN", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }

        TextButton(
            onClick = onRegister,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp)
        ) {
            Text("Don't have an account? Request access", color = NeonGreen)
        }
    }
}

@Composable
fun TraineeRegisterScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Male") }
    var height by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var goal by remember { mutableStateOf("Fat Loss") }
    var trainerId by remember { mutableStateOf("") }
    var authCode by remember { mutableStateOf("") }
    var successMessage by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState())) {
        IconButton(onClick = onBack, modifier = Modifier.padding(top = 16.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text("Request Access", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
        Text("Fill in your details to request access from your coach.", color = Color.Gray)
        Spacer(modifier = Modifier.height(24.dp))

        if (successMessage != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = NeonGreen.copy(alpha = 0.1f)),
                border = BorderStroke(1.dp, NeonGreen)
            ) {
                Text(
                    successMessage!!,
                    color = NeonGreen,
                    modifier = Modifier.padding(16.dp),
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text("BACK TO LOGIN")
            }
        } else {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("DOB (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = height, onValueChange = { height = it }, label = { Text("Height (cm)") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("Weight (kg)") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = trainerId, onValueChange = { trainerId = it }, label = { Text("Trainer ID") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = authCode, onValueChange = { authCode = it }, label = { Text("Auth Code (from Coach)") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    viewModel.registerTrainee(
                        RegisterTraineeRequest(
                            name = name,
                            email = email,
                            dob = dob,
                            gender = gender,
                            height = height.toDoubleOrNull() ?: 0.0,
                            weight = weight.toDoubleOrNull() ?: 0.0,
                            goal = goal,
                            trainerId = trainerId,
                            authorizationCode = authCode
                        )
                    ) {
                        successMessage = "Request sent! Your coach will review it and set your password."
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                enabled = name.isNotEmpty() && email.isNotEmpty() && trainerId.isNotEmpty() && authCode.isNotEmpty() && !viewModel.isLoading
            ) {
                if (viewModel.isLoading) {
                    CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(24.dp))
                } else {
                    Text("SUBMIT REQUEST", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun LoginScreen(viewModel: MainViewModel, title: String, subtitle: String, onLogin: () -> Unit, onBack: () -> Unit) {
    var isRegistering by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var gymName by remember { mutableStateOf("") }
    var gymAddress by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState())) {
        IconButton(onClick = onBack, modifier = Modifier.padding(top = 16.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(if (isRegistering) "Coach Signup" else title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = Color.White)
        Text(if (isRegistering) "Create your account to start" else subtitle, color = Color.Gray)
        Spacer(modifier = Modifier.height(32.dp))

        if (isRegistering) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Full Name") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone Number") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = gymName,
                onValueChange = { gymName = it },
                label = { Text("Gym Name") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = gymAddress,
                onValueChange = { gymAddress = it },
                label = { Text("Gym Address") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = experience,
                onValueChange = { experience = it },
                label = { Text("Years of Experience") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        )
        
        viewModel.errorMessage?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(it, color = Color.Red, fontSize = 14.sp)
        }

        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = {
                if (isRegistering) {
                    viewModel.registerTrainer(
                        com.example.lgfitness.network.RegisterTrainerRequest(
                            name, email, password, phone, gymName, gymAddress, experience
                        ), onLogin
                    )
                } else {
                    viewModel.loginTrainer(com.example.lgfitness.network.TrainerLoginRequest(email, password), onLogin)
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
            shape = RoundedCornerShape(16.dp),
            enabled = !viewModel.isLoading
        ) {
            if (viewModel.isLoading) {
                CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(24.dp))
            } else {
                Text(if (isRegistering) "CREATE ACCOUNT" else "LOGIN", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        TextButton(
            onClick = { isRegistering = !isRegistering },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(
                if (isRegistering) "Already have an account? Login" else "Don't have an account? Register",
                color = NeonGreen
            )
        }
    }
}

@Composable
fun TrainerVerificationScreen(viewModel: MainViewModel, onLogout: () -> Unit, onApproved: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            val file = uriToFile(context, it)
            file?.let { f ->
                viewModel.uploadTrainerId(f) {}
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(80.dp))
        Spacer(modifier = Modifier.height(24.dp))
        Text("Account Verification", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "To maintain a high-end environment, we verify all coaches manually. Please upload a clear photo of your Government ID.",
            color = Color.Gray,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(48.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth().clickable { launcher.launch("image/*") },
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceGray)
        ) {
            Column(modifier = Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.CloudUpload, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("Upload Government ID", fontWeight = FontWeight.Bold, color = Color.White)
                Text(".jpg, .png accepted", color = Color.Gray, fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(12.dp).background(if (viewModel.authResponse?.status == "Pending") Color.Yellow else NeonGreen, CircleShape))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Status: ${viewModel.authResponse?.status ?: "Pending"}", color = Color.White, fontWeight = FontWeight.Medium)
        }

        Spacer(modifier = Modifier.height(64.dp))
        
        TextButton(onClick = onLogout) {
            Text("Logout", color = Color.Gray)
        }
    }
}

@Composable
fun TrainerDashboardScreen(viewModel: MainViewModel, onLogout: () -> Unit, onTraineeClick: (com.example.lgfitness.network.Trainee) -> Unit) {
    var showAddTraineeDialog by remember { mutableStateOf(false) }
    var showCodeDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.fetchTrainees()
    }

    Scaffold(
        containerColor = Color.Black,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddTraineeDialog = true },
                containerColor = NeonGreen
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black)
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(24.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Hello,", color = Color.Gray)
                    Text(viewModel.authResponse?.name ?: "Coach", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }
                IconButton(onClick = onLogout, modifier = Modifier.background(SurfaceGray, CircleShape)) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = Color.White)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                StatItem(Modifier.weight(1f), "Trainees", viewModel.trainees.size.toString(), Icons.Default.AccountBox)
                StatItem(Modifier.weight(1f), "Active", viewModel.trainees.count { it.isActive }.toString(), Icons.Default.CheckCircle)
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text("Your Athletes", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            
            if (viewModel.isLoading && viewModel.trainees.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NeonGreen)
                }
            } else {
                var showActivateDialog by remember { mutableStateOf(false) }
                var traineeToActivate by remember { mutableStateOf<com.example.lgfitness.network.Trainee?>(null) }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(viewModel.trainees) { trainee ->
                        TraineeRow(
                            trainee = trainee,
                            onActivate = {
                                traineeToActivate = trainee
                                showActivateDialog = true
                            },
                            onClick = { onTraineeClick(trainee) }
                        )
                    }
                }

                if (showActivateDialog && traineeToActivate != null) {
                    ActivateTraineeDialog(
                        trainee = traineeToActivate!!,
                        viewModel = viewModel,
                        onDismiss = { showActivateDialog = false }
                    )
                }
            }
        }
    }

    if (showAddTraineeDialog) {
        AddTraineeDialog(
            viewModel = viewModel,
            onDismiss = { showAddTraineeDialog = false },
            onSuccess = {
                showAddTraineeDialog = false
                showCodeDialog = true
            }
        )
    }

    if (showCodeDialog) {
        AlertDialog(
            onDismissRequest = { showCodeDialog = false },
            containerColor = SurfaceGray,
            title = { Text("Registration Successful", color = Color.White) },
            text = {
                Column {
                    Text("Share this RUKD code with your trainee:", color = Color.Gray)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = viewModel.lastGeneratedCode ?: "N/A",
                        style = MaterialTheme.typography.headlineMedium,
                        color = NeonGreen,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showCodeDialog = false }) {
                    Text("DONE", color = NeonGreen)
                }
            }
        )
    }
}

@Composable
fun ActivateTraineeDialog(trainee: com.example.lgfitness.network.Trainee, viewModel: MainViewModel, onDismiss: () -> Unit) {
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text("Activate Athlete", color = Color.White) },
        text = {
            Column {
                Text("Set a temporary password for ${trainee.name}. They will use this to log in.", color = Color.Gray)
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.activateTrainee(trainee._id, password) {
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                enabled = password.length >= 6 && !viewModel.isLoading
            ) {
                if (viewModel.isLoading) {
                    CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(20.dp))
                } else {
                    Text("ACTIVATE", color = Color.Black)
                }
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
fun AddTraineeDialog(viewModel: MainViewModel, onDismiss: () -> Unit, onSuccess: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("2000-01-01") }
    var gender by remember { mutableStateOf("Male") }
    var height by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var goal by remember { mutableStateOf("Weight Loss") }
    var expiryDays by remember { mutableStateOf("30") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text("Add New Trainee", color = Color.White) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = height,
                        onValueChange = { height = it },
                        label = { Text("Height (cm)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text("Weight (kg)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = goal,
                        onValueChange = { goal = it },
                        label = { Text("Fitness Goal") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = expiryDays,
                        onValueChange = { expiryDays = it },
                        label = { Text("Plan Validity (Days)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val request = com.example.lgfitness.network.CreateTraineeRequest(
                        name = name,
                        dob = dob,
                        gender = gender,
                        height = height.toDoubleOrNull() ?: 0.0,
                        weight = weight.toDoubleOrNull() ?: 0.0,
                        goal = goal,
                        expiryDays = expiryDays.toIntOrNull() ?: 30
                    )
                    viewModel.addTrainee(request, onSuccess)
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                enabled = name.isNotBlank() && !viewModel.isLoading
            ) {
                if (viewModel.isLoading) {
                    CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(20.dp))
                } else {
                    Text("GENERATE CODE", color = Color.Black)
                }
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
fun TraineeDashboardScreen(viewModel: MainViewModel, onLogout: () -> Unit, onViewExercises: (com.example.lgfitness.network.WorkoutPlan) -> Unit) {
    var showLogDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.fetchTraineeDashboard()
    }

    val dashboard = viewModel.traineeDashboard
    val userName = viewModel.authResponse?.name ?: "Athlete"

    Scaffold(containerColor = Color.Black) { padding ->
        Column(modifier = Modifier.padding(padding).padding(24.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Good Morning,", color = Color.Gray)
                    Text(userName, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }
                IconButton(onClick = onLogout) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = NeonGreen)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            
            val workoutList = dashboard?.workout
            val calendar = java.util.Calendar.getInstance()
            val dayOfWeek = calendar.getDisplayName(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.LONG, java.util.Locale.ENGLISH)
            val workout = workoutList?.find { it.day.equals(dayOfWeek, ignoreCase = true) } 
                ?: workoutList?.firstOrNull()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.verticalGradient(listOf(NeonGreen.copy(0.2f), SurfaceGray)))
                    .border(1.dp, NeonGreen.copy(0.3f), RoundedCornerShape(24.dp))
                    .padding(24.dp)
            ) {
                Column {
                    Text("TODAY'S PLAN", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(workout?.day ?: "Rest Day", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("${workout?.exercises?.size ?: 0} Exercises | ${workout?.notes ?: "Keep going!"}", color = Color.Gray)
                    Spacer(modifier = Modifier.weight(1f))
                    Button(
                        onClick = { workout?.let { onViewExercises(it) } }, 
                        colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                        enabled = workout != null
                    ) {
                        Text("VIEW EXERCISES", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            val progress = dashboard?.progress
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Daily Progress", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                TextButton(onClick = { showLogDialog = true }) {
                    Text("+ LOG", color = NeonGreen, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            
            LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                item { DailyStat("Steps", progress?.steps?.toString() ?: "0", Icons.AutoMirrored.Filled.DirectionsRun) }
                item { DailyStat("Water", "${progress?.waterIntake ?: 0.0}L", Icons.Default.WaterDrop) }
                item { DailyStat("Calories", progress?.caloriesBurned?.toString() ?: "0", Icons.Default.Whatshot) }
                item { DailyStat("Weight", "${progress?.weight ?: 0.0}kg", Icons.Default.MonitorWeight) }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("Progress Photos", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PhotoUploadCard(Modifier.weight(1f), "Front", progress?.photos?.find { it.type == "front" }, viewModel)
                PhotoUploadCard(Modifier.weight(1f), "Side", progress?.photos?.find { it.type == "side" }, viewModel)
                PhotoUploadCard(Modifier.weight(1f), "Back", progress?.photos?.find { it.type == "back" }, viewModel)
            }

            dashboard?.diet?.let { diet ->
                Spacer(modifier = Modifier.height(24.dp))
                Text("Nutrition Targets", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MacroItem(Modifier.weight(1f), "Protein", "${diet.macros.protein}g", Color(0xFF4CAF50))
                    MacroItem(Modifier.weight(1f), "Carbs", "${diet.macros.carbs}g", Color(0xFFFFC107))
                    MacroItem(Modifier.weight(1f), "Fat", "${diet.macros.fat}g", Color(0xFFF44336))
                }
            }
        }
    }

    if (showLogDialog) {
        LogProgressDialog(
            viewModel = viewModel,
            currentProgress = dashboard?.progress,
            onDismiss = { showLogDialog = false }
        )
    }
}

@Composable
fun LogProgressDialog(viewModel: MainViewModel, currentProgress: com.example.lgfitness.network.ProgressLog?, onDismiss: () -> Unit) {
    var steps by remember { mutableStateOf(currentProgress?.steps?.toString() ?: "") }
    var water by remember { mutableStateOf(currentProgress?.waterIntake?.toString() ?: "") }
    var calories by remember { mutableStateOf(currentProgress?.caloriesBurned?.toString() ?: "") }
    var weight by remember { mutableStateOf(currentProgress?.weight?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text("Log Daily Progress", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = steps, onValueChange = { steps = it }, label = { Text("Steps") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = water, onValueChange = { water = it }, label = { Text("Water (Liters)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = calories, onValueChange = { calories = it }, label = { Text("Calories Burned") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = weight, onValueChange = { weight = it }, label = { Text("Body Weight (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val log = com.example.lgfitness.network.ProgressLog(
                        steps = steps.toIntOrNull() ?: 0,
                        waterIntake = water.toDoubleOrNull() ?: 0.0,
                        caloriesBurned = calories.toIntOrNull() ?: 0,
                        weight = weight.toDoubleOrNull() ?: 0.0
                    )
                    viewModel.logProgress(log) { onDismiss() }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen)
            ) {
                Text("SAVE LOG", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = Color.Gray) }
        }
    )
}


@Composable
fun ManageTraineeScreen(trainee: com.example.lgfitness.network.Trainee, viewModel: MainViewModel, onBack: () -> Unit) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Workout", "Diet", "Supps", "Analytics")

    Scaffold(
        containerColor = Color.Black,
        topBar = {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) }
                    Text(trainee.name, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                }
                SecondaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Black,
                    contentColor = NeonGreen,
                    indicator = {
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(selectedTabIndex = selectedTab),
                            color = NeonGreen
                        )
                    }
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, color = if (selectedTab == index) NeonGreen else Color.Gray, fontSize = 12.sp) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
            when (selectedTab) {
                0 -> WorkoutEditor(trainee, viewModel)
                1 -> DietEditor(trainee, viewModel)
                2 -> SupplementEditor(trainee, viewModel)
                3 -> TraineeAnalytics(trainee, viewModel)
            }
        }
    }
}

@Composable
fun AdminDashboardScreen(viewModel: MainViewModel, onLogout: () -> Unit) {
    LaunchedEffect(Unit) {
        viewModel.fetchPendingTrainers()
    }

    Scaffold(
        containerColor = Color.Black,
        topBar = {
            Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Admin Panel", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                IconButton(onClick = onLogout) { Icon(Icons.AutoMirrored.Filled.ExitToApp, null, tint = NeonGreen) }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(horizontal = 24.dp)) {
            Text("Pending Verifications", color = Color.Gray)
            Spacer(modifier = Modifier.height(16.dp))

            if (viewModel.isLoading && viewModel.pendingTrainers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NeonGreen)
                }
            } else if (viewModel.pendingTrainers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No pending trainers", color = Color.DarkGray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(viewModel.pendingTrainers) { trainer ->
                        TrainerVerificationCard(trainer, viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun TrainerVerificationCard(trainer: com.example.lgfitness.network.Trainer, viewModel: MainViewModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(trainer.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(trainer.email, color = Color.Gray, fontSize = 14.sp)
                }
                Box(modifier = Modifier.background(Color.Yellow.copy(0.1f), CircleShape).padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Text("PENDING", color = Color.Yellow, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("Gym: ${trainer.gymName}", color = Color.White, fontSize = 14.sp)
            Text("Exp: ${trainer.experience} years", color = Color.White, fontSize = 14.sp)
            
            if (trainer.govtIdUrl != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("ID Document Uploaded", color = NeonGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { viewModel.verifyTrainer(trainer._id, "Approved") {} },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("APPROVE", color = Color.Black, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { viewModel.verifyTrainer(trainer._id, "Rejected") {} },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("REJECT", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun TraineeAnalytics(trainee: com.example.lgfitness.network.Trainee, viewModel: MainViewModel) {
    var showComparison by remember { mutableStateOf(false) }
    
    LaunchedEffect(trainee._id) {
        viewModel.fetchTraineeProgress(trainee._id)
    }

    val logs = viewModel.traineeProgressLogs

    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Analytics", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            TextButton(onClick = { showComparison = true }) {
                Text("COMPARE PHOTOS", color = NeonGreen, fontWeight = FontWeight.Bold)
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))

        if (logs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No progress data available yet", color = Color.Gray)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                items(logs) { log ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SurfaceGray),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(log.date?.take(10) ?: "Today", color = NeonGreen, fontWeight = FontWeight.Bold)
                                Text("${log.weight} kg", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color.Black.copy(0.2f))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                AnalyticsItem(Icons.AutoMirrored.Filled.DirectionsWalk, "${log.steps}", "Steps")
                                AnalyticsItem(Icons.Default.WaterDrop, "${log.waterIntake}L", "Water")
                                AnalyticsItem(Icons.Default.LocalFireDepartment, "${log.caloriesBurned}", "Kcal")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComparison) {
        PhotoComparisonDialog(trainee, viewModel, onDismiss = { showComparison = false })
    }
}

@Composable
fun PhotoComparisonDialog(trainee: com.example.lgfitness.network.Trainee, viewModel: MainViewModel, onDismiss: () -> Unit) {
    var type by remember { mutableStateOf("front") }
    var month1 by remember { mutableStateOf("1") }
    var year1 by remember { mutableStateOf("2024") }
    var month2 by remember { mutableStateOf("2") }
    var year2 by remember { mutableStateOf("2024") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text("Compare Progress", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Photo Type", color = Color.Gray, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("front", "side", "back").forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.uppercase()) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonGreen,
                                selectedLabelColor = Color.Black,
                                labelColor = Color.Gray
                            )
                        )
                    }
                }
                
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = month1, onValueChange = { month1 = it }, label = { Text("M1") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = year1, onValueChange = { year1 = it }, label = { Text("Y1") }, modifier = Modifier.weight(1.5f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = month2, onValueChange = { month2 = it }, label = { Text("M2") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = year2, onValueChange = { year2 = it }, label = { Text("Y2") }, modifier = Modifier.weight(1.5f))
                }

                if (viewModel.comparisonResult != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ComparisonPhotoBox("Photo 1", viewModel.comparisonResult?.photo1?.url)
                        ComparisonPhotoBox("Photo 2", viewModel.comparisonResult?.photo2?.url)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.fetchComparison(
                        trainee._id,
                        month1.toIntOrNull() ?: 1,
                        year1.toIntOrNull() ?: 2024,
                        month2.toIntOrNull() ?: 2,
                        year2.toIntOrNull() ?: 2024,
                        type
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen)
            ) {
                Text("COMPARE", color = Color.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = { 
                viewModel.comparisonResult = null
                onDismiss() 
            }) { Text("CLOSE", color = Color.Gray) }
        }
    )
}

@Composable
fun ComparisonPhotoBox(label: String, url: String?) {
    Column(modifier = Modifier.width(100.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color.Gray, fontSize = 10.sp)
        Box(
            modifier = Modifier
                .size(100.dp)
                .background(Color.Black, RoundedCornerShape(8.dp))
                .border(1.dp, Color.DarkGray, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (url != null) {
                AsyncImage(
                    model = "$BASE_URL$url",
                    contentDescription = label,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text("N/A", color = Color.DarkGray)
            }
        }
    }
}

@Composable
fun AnalyticsItem(icon: ImageVector, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = NeonGreen, modifier = Modifier.size(18.dp))
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(label, color = Color.Gray, fontSize = 10.sp)
    }
}

@Composable
fun WorkoutEditor(trainee: com.example.lgfitness.network.Trainee, viewModel: MainViewModel) {
    var workoutPlan by remember { mutableStateOf(listOf(
        com.example.lgfitness.network.WorkoutPlan("Monday", mutableListOf(), ""),
        com.example.lgfitness.network.WorkoutPlan("Tuesday", mutableListOf(), ""),
        com.example.lgfitness.network.WorkoutPlan("Wednesday", mutableListOf(), ""),
        com.example.lgfitness.network.WorkoutPlan("Thursday", mutableListOf(), ""),
        com.example.lgfitness.network.WorkoutPlan("Friday", mutableListOf(), ""),
        com.example.lgfitness.network.WorkoutPlan("Saturday", mutableListOf(), ""),
        com.example.lgfitness.network.WorkoutPlan("Sunday", mutableListOf(), "")
    )) }

    var selectedDayIndex by remember { mutableIntStateOf(0) }
    var showAddExerciseDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryScrollableTabRow(
            selectedTabIndex = selectedDayIndex,
            containerColor = Color.Transparent,
            contentColor = NeonGreen,
            edgePadding = 0.dp,
            divider = {}
        ) {
            workoutPlan.forEachIndexed { index, plan ->
                Tab(
                    selected = selectedDayIndex == index,
                    onClick = { selectedDayIndex = index },
                    text = { Text(plan.day.take(3), fontSize = 12.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val currentDayPlan = workoutPlan[selectedDayIndex]

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(currentDayPlan.exercises) { exercise ->
                Card(colors = CardDefaults.cardColors(containerColor = SurfaceGray)) {
                    Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(exercise.name, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("${exercise.sets} sets x ${exercise.reps} | ${exercise.rest} rest", color = Color.Gray, fontSize = 12.sp)
                        }
                        IconButton(onClick = {
                            val newList = workoutPlan.toMutableList()
                            val updatedExercises = currentDayPlan.exercises.toMutableList()
                            updatedExercises.remove(exercise)
                            newList[selectedDayIndex] = currentDayPlan.copy(exercises = updatedExercises)
                            workoutPlan = newList
                        }) {
                            Icon(Icons.Default.Delete, null, tint = Color.Red.copy(0.7f))
                        }
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = { showAddExerciseDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, NeonGreen.copy(0.5f))
                ) {
                    Icon(Icons.Default.Add, null, tint = NeonGreen)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ADD EXERCISE", color = NeonGreen)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                // Only send days that have exercises
                val plansToSave = workoutPlan.filter { it.exercises.isNotEmpty() }
                viewModel.updateWorkout(trainee._id, plansToSave) {
                    // Success snackbar or toast could be added
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
            shape = RoundedCornerShape(12.dp),
            enabled = !viewModel.isLoading
        ) {
            if (viewModel.isLoading) {
                CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(20.dp))
            } else {
                Text("SAVE ALL PLANS", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showAddExerciseDialog) {
        val currentDayPlan = workoutPlan[selectedDayIndex]
        AddExerciseDialog(
            onDismiss = { showAddExerciseDialog = false },
            onAdd = { exercise ->
                val newList = workoutPlan.toMutableList()
                val updatedExercises = currentDayPlan.exercises.toMutableList()
                updatedExercises.add(exercise)
                newList[selectedDayIndex] = currentDayPlan.copy(exercises = updatedExercises)
                workoutPlan = newList
                showAddExerciseDialog = false
            }
        )
    }
}

@Composable
fun AddExerciseDialog(onDismiss: () -> Unit, onAdd: (com.example.lgfitness.network.Exercise) -> Unit) {
    var name by remember { mutableStateOf("") }
    var sets by remember { mutableStateOf("3") }
    var reps by remember { mutableStateOf("12") }
    var rest by remember { mutableStateOf("60s") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text("Add Exercise", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name (e.g. Bench Press)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sets, onValueChange = { sets = it }, label = { Text("Sets") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(value = reps, onValueChange = { reps = it }, label = { Text("Reps") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = rest, onValueChange = { rest = it }, label = { Text("Rest (e.g. 60s)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(com.example.lgfitness.network.Exercise(name, sets.toIntOrNull() ?: 0, reps, rest))
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                enabled = name.isNotBlank()
            ) {
                Text("ADD", color = Color.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = Color.Gray) }
        }
    )
}

@Composable
fun DietEditor(trainee: com.example.lgfitness.network.Trainee, viewModel: MainViewModel) {
    var targetCals by remember { mutableStateOf("2500") }
    var protein by remember { mutableStateOf("180") }
    var carbs by remember { mutableStateOf("250") }
    var fat by remember { mutableStateOf( "70") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OutlinedTextField(value = targetCals, onValueChange = { targetCals = it }, label = { Text("Target Calories") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = protein, onValueChange = { protein = it }, label = { Text("Protein (g)") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = carbs, onValueChange = { carbs = it }, label = { Text("Carbs (g)") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = fat, onValueChange = { fat = it }, label = { Text("Fat (g)") }, modifier = Modifier.weight(1f))
        }
        Button(
            onClick = {
                val diet = com.example.lgfitness.network.DietPlan(
                    bmr = 1800, tdee = 2500,
                    targetCalories = targetCals.toIntOrNull() ?: 0,
                    macros = com.example.lgfitness.network.Macros(protein.toIntOrNull() ?: 0, carbs.toIntOrNull() ?: 0, fat.toIntOrNull() ?: 0)
                )
                viewModel.updateDiet(trainee._id, diet) {}
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen)
        ) {
            Text("SAVE DIET PLAN", color = Color.Black, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SupplementEditor(trainee: com.example.lgfitness.network.Trainee, viewModel: MainViewModel) {
    var supps by remember { mutableStateOf(listOf(com.example.lgfitness.network.Supplement("Whey Protein", "1 Scoop", "Post-Workout"))) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(supps) { supp ->
            Card(colors = CardDefaults.cardColors(containerColor = SurfaceGray)) {
                Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(supp.name, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("${supp.dosage} | ${supp.timing}", color = Color.Gray, fontSize = 12.sp)
                    }
                    Icon(Icons.Default.Edit, null, tint = NeonGreen)
                }
            }
        }
        item {
            Button(onClick = { /* Add Supp */ }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = SurfaceGray)) {
                Text("+ ADD SUPPLEMENT", color = NeonGreen)
            }
        }
    }
}

@Composable
fun PhotoUploadCard(modifier: Modifier, type: String, photo: com.example.lgfitness.network.ProgressPhoto?, viewModel: MainViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            val file = uriToFile(context, it)
            file?.let { f ->
                viewModel.uploadProgressPhoto(f, type.lowercase()) {}
            }
        }
    }

    Card(
        modifier = modifier
            .height(120.dp)
            .clickable { launcher.launch("image/*") },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (photo != null) {
                AsyncImage(
                    model = "$BASE_URL${photo.url}",
                    contentDescription = type,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )
                // Overlay label
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(type.uppercase(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.AddAPhoto, null, tint = Color.Gray)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(type, color = Color.Gray, fontSize = 12.sp)
                }
            }
        }
    }
}

fun uriToFile(context: android.content.Context, uri: Uri): File? {
    val contentResolver = context.contentResolver
    val fileName = getFileName(context, uri) ?: "upload_image"
    val file = File(context.cacheDir, fileName)
    try {
        val inputStream = contentResolver.openInputStream(uri) ?: return null
        val outputStream = FileOutputStream(file)
        inputStream.copyTo(outputStream)
        inputStream.close()
        outputStream.close()
        return file
    } catch (e: Exception) {
        return null
    }
}

fun getFileName(context: android.content.Context, uri: Uri): String? {
    var name: String? = null
    val cursor = context.contentResolver.query(uri, null, null, null, null)
    cursor?.use {
        if (it.moveToFirst()) {
            val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex != -1) {
                name = it.getString(nameIndex)
            }
        }
    }
    return name
}

@Composable
fun MacroItem(modifier: Modifier, title: String, value: String, color: Color) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray)
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
            Spacer(modifier = Modifier.height(4.dp))
            Text(title, color = Color.Gray, fontSize = 10.sp)
            Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
fun StatItem(modifier: Modifier, title: String, value: String, icon: ImageVector) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Icon(icon, contentDescription = null, tint = NeonGreen)
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, color = Color.Gray, fontSize = 12.sp)
            Text(value, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun DailyStat(title: String, value: String, icon: ImageVector) {
    Card(
        modifier = Modifier.width(120.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray)
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = NeonGreen)
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, color = Color.White, fontWeight = FontWeight.Bold)
            Text(title, color = Color.Gray, fontSize = 10.sp)
        }
    }
}

@Composable
fun ExerciseListScreen(workoutPlan: com.example.lgfitness.network.WorkoutPlan, onBack: () -> Unit) {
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
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(workoutPlan.day, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("${workoutPlan.exercises.size} Exercises", color = Color.Gray, fontSize = 14.sp)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(workoutPlan.exercises) { exercise ->
                ExerciseCard(exercise)
            }
            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun ExerciseCard(exercise: com.example.lgfitness.network.Exercise) {
    var timerSeconds by remember { mutableIntStateOf(0) }
    var isTimerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isTimerRunning) {
        if (isTimerRunning) {
            while (timerSeconds > 0) {
                delay(1000)
                timerSeconds--
            }
            isTimerRunning = false
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(exercise.name, style = MaterialTheme.typography.titleLarge, color = NeonGreen, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .background(NeonGreen.copy(0.1f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("${exercise.sets} SETS", color = NeonGreen, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ExerciseMetric(Modifier.weight(1f), "REPS", exercise.reps, Icons.Default.Repeat)
                ExerciseMetric(Modifier.weight(1f), "REST", exercise.rest, Icons.Default.Timer)
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        if (!isTimerRunning) {
                            val restParts = exercise.rest.filter { it.isDigit() }.toIntOrNull() ?: 60
                            timerSeconds = restParts
                            isTimerRunning = true
                        } else {
                            isTimerRunning = false
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTimerRunning) Color.DarkGray else NeonGreen
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        if (isTimerRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (isTimerRunning) Color.White else Color.Black,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (isTimerRunning) "STOP REST" else "START REST",
                        color = if (isTimerRunning) Color.White else Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                if (timerSeconds > 0) {
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = String.format(Locale.getDefault(), "%02d:%02d", timerSeconds / 60, timerSeconds % 60),
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (timerSeconds < 10) Color.Red else NeonGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun ExerciseMetric(modifier: Modifier, label: String, value: String, icon: ImageVector) {
    Row(
        modifier = modifier
            .background(Color.Black.copy(0.3f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(label, color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(value, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TraineeRow(trainee: com.example.lgfitness.network.Trainee, onActivate: (String) -> Unit, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(40.dp).background(NeonGreen.copy(0.2f), CircleShape), contentAlignment = Alignment.Center) {
                Text(trainee.name.first().toString(), color = NeonGreen, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(trainee.name, color = Color.White, fontWeight = FontWeight.Bold)
                Text("${trainee.goal ?: "General"} • ${trainee.weight ?: 0}kg", color = Color.Gray, fontSize = 12.sp)
                if (trainee.status == "Pending") {
                    Text("PENDING APPROVAL", color = Color.Yellow, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (trainee.status == "Pending") {
                Button(
                    onClick = { onActivate(trainee._id) },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("ACTIVATE", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.Gray)
            }
        }
    }
}
