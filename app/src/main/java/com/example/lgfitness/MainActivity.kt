package com.example.lgfitness

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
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
import com.example.lgfitness.ai.AiCoachScreen
 import com.example.lgfitness.ui.theme.AnupFitnessTheme
import com.example.lgfitness.ui.theme.NeonGreen
import com.example.lgfitness.ui.theme.SurfaceGray
import kotlinx.coroutines.delay
import android.content.Intent
import android.app.Activity
import android.widget.Toast
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Canvas
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import java.util.Locale

import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale

import androidx.activity.result.ActivityResult
import com.example.lgfitness.network.GoogleSignInRequest
import com.example.lgfitness.network.NetworkStatus
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController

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
    object Onboarding : Screen()
    object SelfGuidedDashboard : Screen()
    object DynamicWorkout : Screen()
    object NutritionDashboard : Screen()
    object ProgressTracking : Screen()
    object Settings : Screen()
    object WaterHistory : Screen()
    object AiCoach : Screen()
    object Recipes : Screen()
    object Supplements : Screen()
    data class DynamicExerciseDetail(val exercise: com.example.lgfitness.network.DynamicExercise) : Screen()
    data class ManageTrainee(val trainee: com.example.lgfitness.network.Trainee) : Screen()
    data class ExerciseList(val workoutPlan: com.example.lgfitness.network.WorkoutPlan) : Screen()
}

/** Route to the correct dashboard after any successful auth (email or Google). */
private fun screenAfterAuth(auth: com.example.lgfitness.network.AuthResponse): Screen {
    val role = SessionManager.normalizeRole(auth.role) ?: "trainee"
    return when (role) {
        "admin" -> Screen.AdminDashboard
        "trainer" -> {
            if (auth.status == "Approved" || auth.status == "Pending") {
                Screen.TrainerDashboard
            } else {
                Screen.TrainerVerification
            }
        }
        else -> {
            if (auth.onboardingCompleted) {
                if (auth.trainingMode == "SELF_GUIDED") Screen.SelfGuidedDashboard
                else Screen.TraineeDashboard
            } else {
                Screen.Onboarding
            }
        }
    }
}

/** Home dashboard for trainees (PT vs self-guided). */
private fun traineeHomeScreen(auth: com.example.lgfitness.network.AuthResponse?): Screen {
    return if (auth?.trainingMode == "SELF_GUIDED") Screen.SelfGuidedDashboard else Screen.TraineeDashboard
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        android.util.Log.d(
            "GROK_TEST",
            BuildConfig.GROK_API_KEY.take(10)
        )
        GoogleAuthManager.initialize(this)
        enableEdgeToEdge()
        setContent {
            AnupFitnessTheme {
                val viewModel: MainViewModel = viewModel()
                val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

                LaunchedEffect(Unit) {
                    viewModel.initializeHealthConnect(this@MainActivity)
                }

                LaunchedEffect(lifecycleOwner) {
                    val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                        if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                            viewModel.checkHealthPermissions()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                }

                var currentScreen by remember { mutableStateOf<Screen>(Screen.Splash) }
                var settingsBackScreen by remember { mutableStateOf<Screen>(Screen.RoleSelection) }
                var googleSignInRequestedRole by remember { mutableStateOf("trainee") }

                val openSettings: () -> Unit = {
                    settingsBackScreen = currentScreen
                    currentScreen = Screen.Settings
                }

                val context = androidx.compose.ui.platform.LocalContext.current
                val networkHint by NetworkStatus.loadingHint.collectAsState()

                val googleSignInLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    fun showToast(msg: String) {
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }

                    android.util.Log.d("RUKD_LOG", "GOOGLE_ACTIVITY_RESULT code=${result.resultCode}")

                    when (result.resultCode) {
                        Activity.RESULT_OK -> {
                            val account = GoogleAuthManager.getAccountFromActivityResult(result.data)
                            if (account == null) {
                                android.util.Log.e("RUKD_LOG", "GOOGLE_LOGIN_FAILED reason=account_null")
                                showToast("Google Sign-In was cancelled or failed.")
                                return@rememberLauncherForActivityResult
                            }

                            android.util.Log.d("RUKD_LOG", "GOOGLE_ACCOUNT_SELECTED")
                            android.util.Log.d(
                                "RUKD_LOG",
                                "GOOGLE_ACCOUNT_SELECTED email=${account.email} hasToken=${account.idToken != null}"
                            )

                            val email = account.email
                            if (email.isNullOrBlank()) {
                                val msg = "This Google account has no email address."
                                viewModel.errorMessage = msg
                                showToast(msg)
                                android.util.Log.e("RUKD_LOG", "GOOGLE_LOGIN_FAILED reason=missing_email")
                                return@rememberLauncherForActivityResult
                            }

                            viewModel.completeGoogleSignIn(
                                context = context,
                                email = email,
                                displayName = account.displayName,
                                googleUid = account.id ?: "",
                                idToken = account.idToken,
                                requestedRole = googleSignInRequestedRole
                            ) { signInResult ->
                                when (signInResult) {
                                    is MainViewModel.GoogleSignInResult.Success -> {
                                        showToast("Welcome, ${signInResult.auth.name}!")
                                        currentScreen = screenAfterAuth(signInResult.auth)
                                    }
                                    is MainViewModel.GoogleSignInResult.Error -> {
                                        showToast(signInResult.message)
                                    }
                                }
                            }
                        }
                        Activity.RESULT_CANCELED -> {
                            android.util.Log.d("RUKD_LOG", "GOOGLE_SIGN_IN_CANCELLED")
                            android.util.Log.e("RUKD_LOG", "GOOGLE_LOGIN_FAILED reason=cancelled")
                        }
                        else -> {
                            android.util.Log.e("RUKD_LOG", "GOOGLE_LOGIN_FAILED code=${result.resultCode}")
                            showToast("Google Sign-In was not completed")
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = currentScreen,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(500)) togetherWith fadeOut(animationSpec = tween(500))
                            },
                            label = "ScreenTransition"
                        ) { screen ->
                            when (screen) {
                                is Screen.Splash -> SplashScreen(
                                    viewModel = viewModel,
                                    onAutoLoginSuccess = { rawRole ->
                                        val role = SessionManager.normalizeRole(rawRole) ?: "trainee"
                                        when (role) {
                                            "admin" -> currentScreen = Screen.AdminDashboard
                                            "trainer" -> {
                                                if (viewModel.authResponse?.status == "Approved" || viewModel.authResponse?.status == "Pending") {
                                                    currentScreen = Screen.TrainerDashboard
                                                } else {
                                                    currentScreen = Screen.TrainerVerification
                                                }
                                            }
                                            "trainee" -> {
                                                if (viewModel.authResponse?.onboardingCompleted == true) {
                                                    if (viewModel.authResponse?.trainingMode == "SELF_GUIDED") {
                                                        currentScreen = Screen.SelfGuidedDashboard
                                                    } else {
                                                        currentScreen = Screen.TraineeDashboard
                                                    }
                                                } else {
                                                    currentScreen = Screen.Onboarding
                                                }
                                            }
                                        }
                                    },
                                    onNext = { currentScreen = Screen.RoleSelection }
                                )
                                is Screen.RoleSelection -> RoleSelectionScreen(
                                    onTrainerClick = { currentScreen = Screen.TrainerLogin },
                                    onTraineeClick = { currentScreen = Screen.TraineeLogin }
                                )
                                is Screen.TrainerLogin -> LoginScreen(
                                    viewModel = viewModel,
                                    appContext = context,
                                    title = "Coach Login",
                                    subtitle = "Manage your athletes",
                                    onLogin = {
                                        when (viewModel.authResponse?.role) {
                                            "admin" -> currentScreen = Screen.AdminDashboard
                                            else -> {
                                                if (viewModel.authResponse?.status == "Approved" || viewModel.authResponse?.status == "Pending") {
                                                    currentScreen = Screen.TrainerDashboard
                                                } else {
                                                    currentScreen = Screen.TrainerVerification
                                                }
                                            }
                                        }
                                    },
                                    onGoogleSignIn = {
                                        googleSignInRequestedRole = "trainer"
                                        android.util.Log.d("RUKD_LOG", "GOOGLE_SIGN_IN_START")
                                        android.util.Log.d("RUKD_LOG", "GOOGLE_SIGN_IN_START role=trainer")
                                        googleSignInLauncher.launch(GoogleAuthManager.getSignInIntent())
                                    },
                                    onBack = { currentScreen = Screen.RoleSelection }
                                )
                                is Screen.TraineeLogin -> TraineeAuthScreen(
                                    viewModel = viewModel,
                                    appContext = context,
                                    onLogin = {
                                        if (viewModel.authResponse?.onboardingCompleted == true) {
                                            if (viewModel.authResponse?.trainingMode == "SELF_GUIDED") {
                                                currentScreen = Screen.SelfGuidedDashboard
                                            } else {
                                                currentScreen = Screen.TraineeDashboard
                                            }
                                        } else {
                                            currentScreen = Screen.Onboarding
                                        }
                                    },
                                    onGoogleSignIn = {
                                        googleSignInRequestedRole = "trainee"
                                        android.util.Log.d("RUKD_LOG", "GOOGLE_SIGN_IN_START")
                                        android.util.Log.d("RUKD_LOG", "GOOGLE_SIGN_IN_START role=trainee")
                                        googleSignInLauncher.launch(GoogleAuthManager.getSignInIntent())
                                    },
                                    onBack = { currentScreen = Screen.RoleSelection }
                                )
                                is Screen.TrainerVerification -> TrainerVerificationScreen(
                                    viewModel = viewModel,
                                    onOpenSettings = openSettings,
                                    onApproved = { currentScreen = Screen.TrainerDashboard }
                                )
                                is Screen.TrainerDashboard -> TrainerDashboardScreen(
                                    viewModel = viewModel,
                                    onOpenSettings = openSettings,
                                    onTraineeClick = { trainee -> currentScreen = Screen.ManageTrainee(trainee) }
                                )
                                is Screen.TraineeDashboard -> TraineeDashboardScreen(
                                    viewModel = viewModel,
                                    onOpenSettings = openSettings,
                                    onViewExercises = { workoutPlan -> currentScreen = Screen.ExerciseList(workoutPlan) },
                                    onOpenDynamicWorkout = { currentScreen = Screen.DynamicWorkout },
                                    onOpenNutrition = { currentScreen = Screen.NutritionDashboard },
                                    onOpenProgress = { currentScreen = Screen.ProgressTracking },
                                    onOpenWaterHistory = { currentScreen = Screen.WaterHistory },
                                    onOpenAiCoach = { currentScreen = Screen.AiCoach },
                                    onOpenRecipes = { currentScreen = Screen.Recipes },
                                    onOpenSupplements = { currentScreen = Screen.Supplements }
                                )
                                is Screen.ProgressTracking -> ProgressTrackingScreen(
                                    viewModel = viewModel,
                                    onBack = { currentScreen = traineeHomeScreen(viewModel.authResponse) }
                                )
                                is Screen.NutritionDashboard -> DynamicNutritionDashboardScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        currentScreen = if (viewModel.authResponse?.trainingMode == "SELF_GUIDED") {
                                            Screen.SelfGuidedDashboard
                                        } else {
                                            Screen.TraineeDashboard
                                        }
                                    },
                                    onOpenRecipes = { currentScreen = Screen.Recipes }
                                )
                                is Screen.ManageTrainee -> ManageTraineeScreen(
                                    trainee = screen.trainee,
                                    viewModel = viewModel,
                                    onBack = { currentScreen = Screen.TrainerDashboard }
                                )
                                is Screen.AdminDashboard -> AdminDashboardScreen(
                                    viewModel = viewModel,
                                    onOpenSettings = openSettings
                                )
                                is Screen.Onboarding -> OnboardingScreen(
                                    viewModel = viewModel,
                                    onComplete = {
                                        if (viewModel.authResponse?.trainingMode == "SELF_GUIDED") {
                                            currentScreen = Screen.SelfGuidedDashboard
                                        } else {
                                            currentScreen = Screen.TraineeDashboard
                                        }
                                    }
                                )
                                is Screen.SelfGuidedDashboard -> TraineeDashboardScreen(
                                    viewModel = viewModel,
                                    onOpenSettings = openSettings,
                                    onViewExercises = { },
                                    onOpenDynamicWorkout = { currentScreen = Screen.DynamicWorkout },
                                    onOpenNutrition = { currentScreen = Screen.NutritionDashboard },
                                    onOpenProgress = { currentScreen = Screen.ProgressTracking },
                                    onOpenWaterHistory = { currentScreen = Screen.WaterHistory },
                                    onOpenAiCoach = { currentScreen = Screen.AiCoach },
                                    onOpenRecipes = { currentScreen = Screen.Recipes },
                                    onOpenSupplements = { currentScreen = Screen.Supplements }
                                )
                                is Screen.WaterHistory -> WaterHistoryScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        currentScreen = if (viewModel.authResponse?.trainingMode == "SELF_GUIDED") {
                                            Screen.SelfGuidedDashboard
                                        } else {
                                            Screen.TraineeDashboard
                                        }
                                    }
                                )
                                is Screen.AiCoach -> AiCoachScreen(
                                    mainViewModel = viewModel,
                                    onBack = {
                                        currentScreen = if (viewModel.authResponse?.trainingMode == "SELF_GUIDED") {
                                            Screen.SelfGuidedDashboard
                                        } else {
                                            Screen.TraineeDashboard
                                        }
                                    }
                                )
                                is Screen.Recipes -> RecipesScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        currentScreen = if (viewModel.authResponse?.trainingMode == "SELF_GUIDED") {
                                            Screen.SelfGuidedDashboard
                                        } else {
                                            Screen.TraineeDashboard
                                        }
                                    }
                                )
                                is Screen.Supplements -> SupplementsScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        currentScreen = if (viewModel.authResponse?.trainingMode == "SELF_GUIDED") {
                                            Screen.SelfGuidedDashboard
                                        } else {
                                            Screen.TraineeDashboard
                                        }
                                    }
                                )
                                is Screen.Settings -> SettingsScreen(
                                    viewModel = viewModel,
                                    onBack = { currentScreen = settingsBackScreen },
                                    onLogout = {
                                        viewModel.logout(context) { currentScreen = Screen.RoleSelection }
                                    }
                                )
                                is Screen.DynamicWorkout -> DynamicWorkoutScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        currentScreen = if (viewModel.authResponse?.trainingMode == "SELF_GUIDED") {
                                            Screen.SelfGuidedDashboard
                                        } else {
                                            Screen.TraineeDashboard
                                        }
                                    },
                                    onExerciseClick = { ex -> currentScreen = Screen.DynamicExerciseDetail(ex) }
                                )
                                is Screen.DynamicExerciseDetail -> DynamicExerciseDetailScreen(
                                    exercise = screen.exercise,
                                    onBack = { currentScreen = Screen.DynamicWorkout }
                                )
                                is Screen.ExerciseList -> ExerciseListScreen(
                                    workoutPlan = screen.workoutPlan,
                                    viewModel = viewModel,
                                    onBack = { currentScreen = traineeHomeScreen(viewModel.authResponse) }
                                )
                            }
                        }

                        if (viewModel.isLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 32.dp)
                                ) {
                                    CircularProgressIndicator(color = NeonGreen)
                                    Spacer(modifier = Modifier.height(16.dp))
                                    networkHint?.let { hint ->
                                        Text(
                                            hint,
                                            color = NeonGreen,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                    val statusMsg = viewModel.googleSignInStatusMessage
                                    Text(
                                        text = when {
                                            !statusMsg.isNullOrBlank() -> statusMsg
                                            networkHint != null -> "Connecting to Anup Fitness servers…"
                                            else -> "Please wait…"
                                        },
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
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
            text = "Welcome to Anup Fitness",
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
fun TraineeAuthScreen(viewModel: MainViewModel, appContext: android.content.Context, onLogin: () -> Unit, onGoogleSignIn: () -> Unit, onBack: () -> Unit) {
    var isRegistering by remember { mutableStateOf(false) }

    if (isRegistering) {
        TraineeRegisterScreen(viewModel, onBack = { isRegistering = false })
    } else {
        TraineeLoginScreen(viewModel, appContext, onLogin = onLogin, onRegister = { isRegistering = true }, onGoogleSignIn = onGoogleSignIn, onBack = onBack)
    }
}

@Composable
fun TraineeLoginScreen(viewModel: MainViewModel, appContext: android.content.Context, onLogin: () -> Unit, onRegister: () -> Unit, onGoogleSignIn: () -> Unit, onBack: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var loginByCode by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        IconButton(onClick = onBack, modifier = Modifier.padding(top = 16.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text("Trainee Login", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = Color.White)
        Text(if (loginByCode) "Enter your Anup code to log in." else "Enter your credentials to access your dashboard.", color = Color.Gray)
        Spacer(modifier = Modifier.height(32.dp))

        if (loginByCode) {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text("Anup Code (e.g. ANUP-XXXX-XXXX)") },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = NeonGreen,
                    unfocusedBorderColor = Color.Gray
                ),
                shape = RoundedCornerShape(16.dp)
            )
        } else {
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
                ),
                shape = RoundedCornerShape(16.dp)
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
                ),
                shape = RoundedCornerShape(16.dp)
            )
        }

        viewModel.errorMessage?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(it, color = Color.Red, fontSize = 14.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = {
                if (loginByCode) {
                    viewModel.loginTrainee(appContext, TraineeLoginRequest(code = code), onLogin)
                } else {
                    viewModel.loginTrainee(appContext, TraineeLoginRequest(email = email, password = password), onLogin)
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
            shape = RoundedCornerShape(16.dp),
            enabled = (if (loginByCode) code.isNotEmpty() else (email.isNotEmpty() && password.isNotEmpty())) && !viewModel.isLoading
        ) {
            if (viewModel.isLoading) {
                CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(24.dp))
            } else {
                Text("LOGIN", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }

        TextButton(
            onClick = { loginByCode = !loginByCode },
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp)
        ) {
            Text(if (loginByCode) "Login with Email & Password" else "Login with Anup Code", color = NeonGreen)
        }

        TextButton(
            onClick = onRegister,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp)
        ) {
            Text("Don't have an account? Request access", color = NeonGreen)
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = Color.DarkGray, modifier = Modifier.padding(horizontal = 32.dp))
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onGoogleSignIn,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp),
            enabled = !viewModel.isLoading
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Sign in with Google",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        viewModel.errorMessage?.let { msg ->
            Spacer(modifier = Modifier.height(12.dp))
            Text(msg, color = Color(0xFFFF6B6B), fontSize = 13.sp, textAlign = TextAlign.Center)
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
fun LoginScreen(viewModel: MainViewModel, appContext: android.content.Context, title: String, subtitle: String, onLogin: () -> Unit, onGoogleSignIn: () -> Unit, onBack: () -> Unit) {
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
                        appContext,
                        com.example.lgfitness.network.RegisterTrainerRequest(
                            name, email, password, phone, gymName, gymAddress, experience
                        ), onLogin
                    )
                } else {
                    viewModel.loginTrainer(appContext, com.example.lgfitness.network.TrainerLoginRequest(email, password), onLogin)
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

        if (!isRegistering) {
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = Color.DarkGray, modifier = Modifier.padding(horizontal = 32.dp))
            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onGoogleSignIn,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp),
                enabled = !viewModel.isLoading
            ) {
                Text(
                    text = "Sign in with Google",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold
                )
            }

            viewModel.errorMessage?.let { msg ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(msg, color = Color(0xFFFF6B6B), fontSize = 13.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun TrainerVerificationScreen(viewModel: MainViewModel, onOpenSettings: () -> Unit, onApproved: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            val file = uriToFile(context, it)
            file?.let { f ->
                viewModel.uploadTrainerId(f) {
                    onApproved()
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding(),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.background(SurfaceGray, CircleShape)
            ) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = NeonGreen)
            }
        }
        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(80.dp))
        Spacer(modifier = Modifier.height(24.dp))
        Text("Coach Verification", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "To start managing your athletes, please upload your GST certificate or any Government recognized coaching certificate.",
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
                Text("Upload GST / Certificate", fontWeight = FontWeight.Bold, color = Color.White)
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
    }
}

@Composable
fun TrainerDashboardScreen(viewModel: MainViewModel, onOpenSettings: () -> Unit, onTraineeClick: (com.example.lgfitness.network.Trainee) -> Unit) {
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
                IconButton(onClick = onOpenSettings, modifier = Modifier.background(SurfaceGray, CircleShape)) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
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
                var showDeleteDialog by remember { mutableStateOf(false) }
                var traineeToManage by remember { mutableStateOf<com.example.lgfitness.network.Trainee?>(null) }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(viewModel.trainees) { trainee ->
                        TraineeRow(
                            trainee = trainee,
                            onActivate = {
                                traineeToManage = trainee
                                showActivateDialog = true
                            },
                            onDelete = {
                                traineeToManage = trainee
                                showDeleteDialog = true
                            },
                            onClick = { onTraineeClick(trainee) }
                        )
                    }
                }

                if (showActivateDialog && traineeToManage != null) {
                    ActivateTraineeDialog(
                        trainee = traineeToManage!!,
                        viewModel = viewModel,
                        onDismiss = { showActivateDialog = false }
                    )
                }
                if (showDeleteDialog && traineeToManage != null) {
                    DeleteTraineeDialog(
                        trainee = traineeToManage!!,
                        viewModel = viewModel,
                        onDismiss = { showDeleteDialog = false }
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
                    Text("Share this Anup code with your trainee:", color = Color.Gray)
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
    var email by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("2000-01-01") }
    var gender by remember { mutableStateOf("Male") }
    var height by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var goal by remember { mutableStateOf("Fat Loss") }
    var expiryDays by remember { mutableStateOf("30") }
    var authCode by remember { mutableStateOf("") }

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
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                }
                item {
                    OutlinedTextField(
                        value = authCode,
                        onValueChange = { authCode = it },
                        label = { Text("Anup Code (e.g., ANUP-1234)") },
                        placeholder = { Text("Create unique code") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = height,
                        onValueChange = { height = it },
                        label = { Text("Height (cm)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                item {
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text("Weight (kg)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                item {
                    var expanded by remember { mutableStateOf(false) }
                    val goals = listOf("Fat Loss", "Bulk", "Cut", "Recomposition")
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        OutlinedTextField(
                            value = goal,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Fitness Goal") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            goals.forEach { selectionOption ->
                                DropdownMenuItem(
                                    text = { Text(selectionOption) },
                                    onClick = {
                                        goal = selectionOption
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = expiryDays,
                        onValueChange = { expiryDays = it },
                        label = { Text("Plan Validity (Days)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                viewModel.errorMessage?.let {
                    item {
                        Text(
                            text = it,
                            color = Color.Red,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val request = com.example.lgfitness.network.CreateTraineeRequest(
                        name = name,
                        email = email,
                        dob = dob,
                        gender = gender,
                        height = height.toDoubleOrNull() ?: 0.0,
                        weight = weight.toDoubleOrNull() ?: 0.0,
                        goal = goal,
                        expiryDays = expiryDays.toIntOrNull() ?: 30,
                        authorizationCode = authCode
                    )
                    viewModel.addTrainee(request, onSuccess)
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                enabled = name.isNotBlank() && !viewModel.isLoading
            ) {
                if (viewModel.isLoading) {
                    CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(20.dp))
                } else {
                    Text("CREATE TRAINEE", color = Color.Black)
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
fun TraineeDashboardScreen(
    viewModel: MainViewModel,
    onOpenSettings: () -> Unit,
    onViewExercises: (com.example.lgfitness.network.WorkoutPlan) -> Unit,
    onOpenDynamicWorkout: () -> Unit = {},
    onOpenNutrition: () -> Unit = {},
    onOpenProgress: () -> Unit = {},
    onOpenWaterHistory: () -> Unit = {},
    onOpenAiCoach: () -> Unit = {},
    onOpenRecipes: () -> Unit = {},
    onOpenSupplements: () -> Unit = {}
) {
    var showSleepDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        androidx.health.connect.client.PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        viewModel.checkHealthPermissions()
    }

    LaunchedEffect(Unit) {
        viewModel.fetchTraineeDashboard()
        viewModel.fetchAIRecommendation()
        if (viewModel.authResponse?.trainingMode == "SELF_GUIDED") {
            viewModel.fetchWorkoutDashboard()
            viewModel.fetchNutritionDashboard()
            viewModel.fetchSleepAnalytics()
        }
        viewModel.authResponse?._id?.let { 
            viewModel.fetchTraineeProgress(it)
            viewModel.performWeeklyAdjustment()
        }
    }

    // Auto sync when permissions are available
    LaunchedEffect(viewModel.hasHealthPermissions) {
        if (viewModel.hasHealthPermissions) {
            viewModel.syncHealthData()
        }
    }

    val dashboard = viewModel.traineeDashboard
    val trainee = dashboard?.trainee ?: viewModel.authResponse?.let {
        com.example.lgfitness.network.Trainee(
            _id = it._id,
            name = it.name,
            email = it.email,
            dob = null,
            gender = null,
            height = null,
            weight = null,
            trainingMode = it.trainingMode,
            fitnessGoal = it.fitnessGoal,
            authorizationCode = null,
            isActive = true
        )
    }

    val userName = trainee?.name ?: "Athlete"
    val fitnessGoal = trainee?.fitnessGoal ?: "NOT SET"
    val trainingMode = trainee?.trainingMode ?: "PERSONAL_TRAINING"
    val aiRec = viewModel.aiRecommendation
    val progressLogs = viewModel.traineeProgressLogs
    val latestWeightLog = progressLogs.filter { it.weight > 0 }.maxByOrNull { it.date ?: "" }
    val weightDelta = if (latestWeightLog != null && trainee?.weight != null) {
        val delta = latestWeightLog.weight - (trainee.weight ?: latestWeightLog.weight)
        when {
            delta > 0.1 -> "↑ ${String.format("%.1f", delta)} kg since last log"
            delta < -0.1 -> "↓ ${String.format("%.1f", -delta)} kg since last log"
            else -> "Stable since last log"
        }
    } else {
        "${progressLogs.size} entries logged"
    }
    val calendarDays = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    val todayWorkoutDay = calendarDays[java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) - 1]
    val coachTodayPlan = dashboard?.workout?.find { it.day.equals(todayWorkoutDay, ignoreCase = true) }
    
    // FALLBACK: If today is empty, show the first available plan from the coach
    val displayPlan = coachTodayPlan ?: dashboard?.workout?.firstOrNull { it.exercises.isNotEmpty() }
    val isFallback = coachTodayPlan == null && displayPlan != null

    if (showSleepDialog) {
        LogSleepDialog(viewModel = viewModel, onDismiss = { showSleepDialog = false })
    }

    Scaffold(containerColor = Color.Black) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // HEADER SECTION
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Welcome Back,", color = Color.Gray, fontSize = 16.sp)
                        Text(
                            userName,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SurfaceGray)
                    ) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = NeonGreen
                        )
                    }
                }
            }

            // FITNESS GOAL CARD
            item {
                PremiumCard(
                    title = "Current Goal",
                    content = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "🔥 ${fitnessGoal.uppercase().replace("_", " ")}",
                                color = NeonGreen,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                )
            }

            // TRAINING MODE CARD
            item {
                PremiumCard(
                    title = "Training Type",
                    content = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                val modeText = if (trainingMode == "PERSONAL_TRAINING") "🏋️ Personal Training" else "🤖 Self Guided Training"
                                Text(
                                    modeText,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                color = NeonGreen.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.5f))
                            ) {
                                val statusText = if (trainingMode == "PERSONAL_TRAINING") "CONNECTED TO COACH" else "ACTIVE"
                                Text(
                                    statusText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = NeonGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                )
            }

            // FITNESS SUMMARY CARD
            item {
                PremiumCard(
                    title = "Fitness Summary",
                    content = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SummaryRow("Goal", fitnessGoal.lowercase().replaceFirstChar { it.uppercase() })
                            SummaryRow("Training", if (trainingMode == "PERSONAL_TRAINING") "Personal" else "Self Guided")
                            SummaryRow("Current Weight", "${trainee?.weight ?: "--"} kg")
                            SummaryRow("Last Logged", latestWeightLog?.let { "${it.weight} kg" } ?: "—")
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(weightDelta, color = NeonGreen, fontSize = 12.sp)
                        }
                    }
                )
            }

            // WORKOUT SECTION
            item {
                if (trainingMode == "PERSONAL_TRAINING") {
                    SectionCard(
                        title = "🏋️ Workout Plan",
                        description = when {
                            coachTodayPlan != null -> "Today ($todayWorkoutDay): ${coachTodayPlan.exercises.size} exercises assigned by your coach."
                            displayPlan != null -> "Weekly Plan: ${displayPlan.exercises.size} exercises assigned for ${displayPlan.day}."
                            else -> "Your coach will assign your weekly plan soon. Check back after your next session."
                        },
                        buttonText = "View Exercises",
                        onButtonClick = { displayPlan?.let { onViewExercises(it) } },
                        isEnabled = displayPlan != null,
                        emptyState = displayPlan == null
                    )
                } else {
                    val workoutDash = viewModel.workoutDashboard
                    val todayStats = workoutDash?.todayStats
                    val coachMessage = workoutDash?.message

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = workoutDash?.isOnboarded == true) { onOpenDynamicWorkout() },
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceGray),
                        border = BorderStroke(1.dp, Color.DarkGray)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AutoAwesome, null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("AI WORKOUT CO-PILOT", color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color.White)
                            }
                            Spacer(modifier = Modifier.height(12.dp))

                            if (workoutDash?.isOnboarded != true) {
                                Text(coachMessage ?: "Complete onboarding to generate your plan.", color = Color.Gray, fontSize = 13.sp)
                            } else if (todayStats != null) {
                                Text(todayStats.workoutType ?: "Rest Day", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                                if ((todayStats.exercisesCount ?: 0) > 0) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(todayStats.muscleGroup ?: "", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("${todayStats.exercisesCount} Exercises", color = Color.Gray, fontSize = 12.sp)
                                    }
                                    if ((todayStats.estimatedDuration ?: 0) > 0) {
                                        Text("~${todayStats.estimatedDuration} min", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { (todayStats.completionPercentage / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                        color = NeonGreen,
                                        trackColor = Color.DarkGray
                                    )
                                    Text("Completed: ${todayStats.completionPercentage}%", color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                                } else {
                                    Text("Recovery day — tap to view full week.", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                                }
                            }

                            viewModel.workoutAnalytics?.let { analytics ->
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "Adherence ${analytics.workoutAdherence}% • ${analytics.totalWorkouts} workouts • ${analytics.totalVolume} kg volume",
                                    color = Color.Gray, fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }

            // DIET & NUTRITION SECTION
            item {
                SectionCard(
                    title = "🥗 Nutrition Engine",
                    description = if (trainingMode == "PERSONAL_TRAINING") {
                        if (dashboard?.diet != null) "View your custom diet plan assigned by your coach."
                        else "Your coach will assign your diet plan soon."
                    } else {
                        "Access your personalized AI meal plan and supplements."
                    },
                    buttonText = "Open Diet & Recipes",
                    onButtonClick = { onOpenNutrition() },
                    isEnabled = true,
                    emptyState = false
                )
            }

            // PROGRESS TRACKING SECTION
            item {
                SectionCard(
                    title = "📈 Progress Tracking",
                    description = "Last Update: ${dashboard?.progress?.date ?: "Never"}",
                    content = {
                        Column {
                            Text("Current Weight: ${trainee?.weight ?: "--"} kg", color = Color.Gray)
                            Text("Current Goal: $fitnessGoal", color = Color.Gray)
                        }
                    },
                    buttonText = "Track Progress",
                    onButtonClick = { onOpenProgress() }
                )
            }

            // STEPS & ACTIVITY SECTION
            item {
                val stepGoal = trainee?.dailySteps ?: 10000
                
                // Dynamic Calculation: ~0.04 calories per step
                val currentSteps = dashboard?.progress?.steps ?: 0
                val caloriesFromSteps = currentSteps * 0.04
                val caloriesFromProgress = dashboard?.progress?.caloriesBurned ?: 0
                val totalBurnt = (caloriesFromSteps + caloriesFromProgress).toInt()
                
                // Goal-based burnt target (Steps goal * 0.04 + active workout estimate)
                val burntGoal = (stepGoal * 0.04 + 400).toInt()

                PremiumCard(
                    title = "🔥 Daily Activity",
                    content = {
                        Column {
                            // Steps Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        "$currentSteps",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text("Steps", color = Color.Gray, fontSize = 12.sp)
                                }
                                LinearProgressIndicator(
                                    progress = { (currentSteps.toFloat() / stepGoal).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .width(150.dp)
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = NeonGreen,
                                    trackColor = Color.DarkGray,
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = Color.DarkGray, thickness = 0.5.dp)
                            Spacer(modifier = Modifier.height(16.dp))

                            // Calories Burnt Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        "$totalBurnt",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFF5722) // Orange-Red for calories
                                    )
                                    Text("kcal burnt", color = Color.Gray, fontSize = 12.sp)
                                }
                                LinearProgressIndicator(
                                    progress = { (totalBurnt.toFloat() / burntGoal).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .width(150.dp)
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = Color(0xFFFF5722),
                                    trackColor = Color.DarkGray,
                                )
                            }

                            if (!viewModel.hasHealthPermissions) {
                                Spacer(modifier = Modifier.height(12.dp))
                                TextButton(
                                    onClick = { permissionLauncher.launch(viewModel.getHealthPermissionsList()) },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text("Connect Health App for Accuracy", color = NeonGreen, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                )
            }

            // WATER TRACKER
            item {
                WaterTrackerCard(
                    viewModel = viewModel,
                    water = viewModel.waterTracker ?: dashboard?.waterTracker,
                    onOpenHistory = onOpenWaterHistory
                )
            }

            // SLEEP TRACKER (Self-Guided)
            if (trainingMode == "SELF_GUIDED") {
                item {
                    SleepTrackerCard(
                        modifier = Modifier.fillMaxWidth(),
                        analytics = viewModel.sleepAnalytics,
                        onClick = { showSleepDialog = true }
                    )
                }
            }

            // ANUP FITNESS AI COACH
            item {
                PremiumCard(
                    title = "🤖 Anup Fitness AI Coach",
                    containerColor = NeonGreen.copy(alpha = 0.05f),
                    content = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "Get personalized fitness, nutrition, hydration, and recovery guidance powered by Grok.",
                                color = Color.Gray,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )
                            if (trainingMode == "SELF_GUIDED" && aiRec != null) {
                                Text(aiRec.summary, color = Color.White, fontSize = 13.sp)
                                aiRec.suggestions.take(1).forEach { suggestion ->
                                    Text("• $suggestion", color = Color.Gray, fontSize = 13.sp)
                                }
                            }
                            Button(
                                onClick = onOpenAiCoach,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonGreen,
                                    contentColor = Color.Black
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Open AI Coach", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                )
            }

            // COACH INFO (Conditional)
            if (trainingMode == "PERSONAL_TRAINING") {
                item {
                    PremiumCard(
                        title = "Coach Information",
                        content = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(NeonGreen.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = NeonGreen)
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text("Coach Assigned", color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("Status: Active", color = NeonGreen, fontSize = 12.sp)
                                }
                            }
                        }
                    )
                }
            }

            // SETTINGS SHORTCUT
            item {
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.DarkGray)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = Color.Gray)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Account Settings", color = Color.Gray)
                }
            }

            item {
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

@Composable
fun PremiumCard(
    title: String,
    containerColor: Color = SurfaceGray,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = Color.Gray,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun SectionCard(
    title: String,
    description: String,
    buttonText: String,
    onButtonClick: () -> Unit,
    isEnabled: Boolean = true,
    emptyState: Boolean = false,
    content: @Composable (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            if (emptyState) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        description,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    if (isEnabled) {
                        Button(
                            onClick = onButtonClick,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(buttonText, color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text(
                            "Awaiting coach assignment",
                            color = Color.Gray,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Text(description, color = Color.Gray, fontSize = 14.sp)
                content?.invoke()
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onButtonClick,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(buttonText, color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun MacroMiniItem(modifier: Modifier, label: String, value: String, color: Color) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun MealCard(meal: com.example.lgfitness.network.Meal, onStatusChange: (String) -> Unit) {
    Surface(
        color = SurfaceGray.copy(alpha = 0.5f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(meal.type, color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(meal.foodName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(meal.quantity, color = Color.Gray, fontSize = 12.sp)
                }
                
                // Status Selector
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val statusColor = when(meal.status) {
                        "Completed" -> Color(0xFF4CAF50)
                        "Skipped" -> Color(0xFFF44336)
                        else -> Color.Gray
                    }
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        meal.status,
                        color = statusColor,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable {
                            val nextStatus = when(meal.status) {
                                "Pending" -> "Completed"
                                "Completed" -> "Skipped"
                                else -> "Pending"
                            }
                            onStatusChange(nextStatus)
                        }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MealMacroMini(label = "Cal", value = "${meal.calories}")
                MealMacroMini(label = "Prot", value = "${meal.protein}g")
                MealMacroMini(label = "Carb", value = "${meal.carbs}g")
                MealMacroMini(label = "Fat", value = "${meal.fats}g")
            }
        }
    }
}

@Composable
fun MealMacroMini(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color.Gray, fontSize = 10.sp)
        Text(value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.Gray)
        Text(value, color = Color.White, fontWeight = FontWeight.Bold)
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
    var showResetPasswordDialog by remember { mutableStateOf(false) }
    val tabs = listOf("Workout", "Diet", "Supps", "Analytics")

    Scaffold(
        containerColor = Color.Black,
        topBar = {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) }
                    Text(trainee.name, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    
                    Button(
                        onClick = { showResetPasswordDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceGray),
                        border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("RESET PASS", color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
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

    if (showResetPasswordDialog) {
        ResetPasswordDialog(
            trainee = trainee,
            viewModel = viewModel,
            onDismiss = { showResetPasswordDialog = false }
        )
    }
}

@Composable
fun AdminDashboardScreen(viewModel: MainViewModel, onOpenSettings: () -> Unit) {
    LaunchedEffect(Unit) {
        viewModel.fetchPendingTrainers()
    }

    Scaffold(
        containerColor = Color.Black,
        topBar = {
            Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Admin Panel", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = NeonGreen)
                }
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
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(trainee._id) {
        viewModel.fetchTraineeWorkout(trainee._id)
    }

    LaunchedEffect(viewModel.currentTraineeWorkout) {
        val fullWeek = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
        val newPlan = fullWeek.map { day ->
            viewModel.currentTraineeWorkout.find { it.day.equals(day, ignoreCase = true) }
                ?: com.example.lgfitness.network.WorkoutPlan(day, mutableListOf(), "")
        }
        workoutPlan = newPlan
        android.util.Log.d("COACH_DASHBOARD_LOADED_WORKOUT", "Loaded ${viewModel.currentTraineeWorkout.size} workout plans for ${trainee._id}")
        android.util.Log.d("COACH_DASHBOARD_LOADED_WORKOUT", "Non-empty days: ${newPlan.count { it.exercises.isNotEmpty() }}")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceGray.copy(alpha = 0.5f))
        ) {
            SecondaryScrollableTabRow(
                selectedTabIndex = selectedDayIndex,
                containerColor = Color.Transparent,
                contentColor = NeonGreen,
                edgePadding = 16.dp,
                divider = {}
            ) {
                workoutPlan.forEachIndexed { index, plan ->
                    Tab(
                        selected = selectedDayIndex == index,
                        onClick = { selectedDayIndex = index },
                        text = { 
                            Text(
                                plan.day.take(3).uppercase(), 
                                fontSize = 12.sp,
                                fontWeight = if (selectedDayIndex == index) FontWeight.Bold else FontWeight.Normal
                            ) 
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val currentDayPlan = workoutPlan[selectedDayIndex]

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (currentDayPlan.exercises.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                        Text("No exercises assigned for ${currentDayPlan.day}", color = Color.Gray)
                    }
                }
            }
            items(currentDayPlan.exercises) { exercise ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceGray),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(), 
                        horizontalArrangement = Arrangement.SpaceBetween, 
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exercise.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(
                                "${exercise.sets} sets x ${exercise.reps} | ${exercise.rest} rest", 
                                color = NeonGreen, 
                                fontSize = 13.sp
                            )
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
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, NeonGreen.copy(0.5f))
                ) {
                    Icon(Icons.Default.Add, null, tint = NeonGreen)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ADD EXERCISE", color = NeonGreen, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                val plansToSave = workoutPlan.filter { it.exercises.isNotEmpty() }
                viewModel.updateWorkout(trainee._id, plansToSave) {
                    Toast.makeText(context, "Workout saved and assigned!", Toast.LENGTH_SHORT).show()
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
                Text("ASSIGN WEEKLY WORKOUT", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showAddExerciseDialog) {
        AddExerciseDialog(
            onDismiss = { showAddExerciseDialog = false },
            onAdd = { exercise ->
                val newList = workoutPlan.toMutableList()
                val targetDay = newList[selectedDayIndex]
                val updatedExercises = targetDay.exercises.toMutableList()
                updatedExercises.add(exercise)
                newList[selectedDayIndex] = targetDay.copy(exercises = updatedExercises)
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
    var notes by remember { mutableStateOf("") }
    var selectedDayIndex by remember { mutableIntStateOf(0) }
    val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(selectedDayIndex, trainee._id) {
        viewModel.fetchTraineeDietByDay(trainee._id, days[selectedDayIndex])
    }

    LaunchedEffect(viewModel.currentTraineeDiet) {
        viewModel.currentTraineeDiet?.let {
            targetCals = if (it.targetCalories > 0) it.targetCalories.toString() else ""
            protein = if (it.macros.protein > 0) it.macros.protein.toString() else ""
            carbs = if (it.macros.carbs > 0) it.macros.carbs.toString() else ""
            fat = if (it.macros.fat > 0) it.macros.fat.toString() else ""
            notes = it.notes ?: ""
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceGray.copy(alpha = 0.5f))
        ) {
            SecondaryScrollableTabRow(
                selectedTabIndex = selectedDayIndex,
                containerColor = Color.Transparent,
                contentColor = NeonGreen,
                edgePadding = 16.dp,
                divider = {}
            ) {
                days.forEachIndexed { index, day ->
                    Tab(
                        selected = selectedDayIndex == index,
                        onClick = { selectedDayIndex = index },
                        text = { 
                            Text(
                                day.take(3).uppercase(), 
                                fontSize = 12.sp,
                                fontWeight = if (selectedDayIndex == index) FontWeight.Bold else FontWeight.Normal
                            ) 
                        }
                    )
                }
            }
        }

        PremiumCard(
            title = "Macro Targets",
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = targetCals, 
                        onValueChange = { targetCals = it }, 
                        label = { Text("Daily Calories") }, 
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonGreen)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = protein, onValueChange = { protein = it }, label = { Text("Protein (g)") }, modifier = Modifier.weight(1f), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonGreen))
                        OutlinedTextField(value = carbs, onValueChange = { carbs = it }, label = { Text("Carbs (g)") }, modifier = Modifier.weight(1f), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonGreen))
                        OutlinedTextField(value = fat, onValueChange = { fat = it }, label = { Text("Fat (g)") }, modifier = Modifier.weight(1f), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonGreen))
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Coach Notes / Instructions") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonGreen)
                    )
                }
            }
        )

        Button(
            onClick = {
                val diet = com.example.lgfitness.network.DietPlan(
                    day = days[selectedDayIndex],
                    bmr = 1800, tdee = 2500,
                    targetCalories = targetCals.toIntOrNull() ?: 0,
                    macros = com.example.lgfitness.network.Macros(protein.toIntOrNull() ?: 0, carbs.toIntOrNull() ?: 0, fat.toIntOrNull() ?: 0),
                    notes = notes
                )
                viewModel.updateDiet(trainee._id, diet) {
                    Toast.makeText(context, "Diet plan assigned for ${days[selectedDayIndex]}", Toast.LENGTH_SHORT).show()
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
                Text("SAVE ${days[selectedDayIndex].uppercase()} PLAN", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun SupplementEditor(trainee: com.example.lgfitness.network.Trainee, viewModel: MainViewModel) {
    var supps by remember { mutableStateOf(mutableListOf<com.example.lgfitness.network.Supplement>()) }
    val context = androidx.compose.ui.platform.LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(trainee._id) {
        // Fetch current diet plan to get existing supplements
        viewModel.fetchTraineeDietByDay(trainee._id, "Monday") // Assume consistent supps across days or just use Monday as base
    }

    LaunchedEffect(viewModel.currentTraineeDiet) {
        viewModel.currentTraineeDiet?.supplements?.let {
            supps = it.toMutableList()
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(supps) { supp ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceGray),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                ) {
                    Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(supp.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("${supp.dosage} | ${supp.timing}", color = NeonGreen, fontSize = 13.sp)
                        }
                        IconButton(onClick = {
                            val newList = supps.toMutableList()
                            newList.remove(supp)
                            supps = newList
                        }) {
                            Icon(Icons.Default.Delete, null, tint = Color.Red.copy(0.7f))
                        }
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = { showAddDialog = true }, 
                    modifier = Modifier.fillMaxWidth().height(56.dp), 
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, NeonGreen.copy(0.5f))
                ) {
                    Icon(Icons.Default.Add, null, tint = NeonGreen)
                    Spacer(Modifier.width(8.dp))
                    Text("ADD SUPPLEMENT", color = NeonGreen, fontWeight = FontWeight.Bold)
                }
            }
        }

        Button(
            onClick = {
                val currentDiet = viewModel.currentTraineeDiet ?: com.example.lgfitness.network.DietPlan(
                    day = "Monday",
                    bmr = 1800, tdee = 2500, targetCalories = 2000, 
                    macros = com.example.lgfitness.network.Macros(150, 200, 70)
                )
                val updatedDiet = currentDiet.copy(supplements = supps)
                viewModel.updateDiet(trainee._id, updatedDiet) {
                    Toast.makeText(context, "Supplements assigned!", Toast.LENGTH_SHORT).show()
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
                Text("SAVE ALL SUPPLEMENTS", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showAddDialog) {
        AddSupplementDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { supp ->
                val newList = supps.toMutableList()
                newList.add(supp)
                supps = newList
                showAddDialog = false
            }
        )
    }
}

@Composable
fun AddSupplementDialog(onDismiss: () -> Unit, onAdd: (com.example.lgfitness.network.Supplement) -> Unit) {
    var name by remember { mutableStateOf("") }
    var dosage by remember { mutableStateOf("") }
    var timing by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text("Add Supplement", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name (e.g. Whey Protein)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dosage, onValueChange = { dosage = it }, label = { Text("Dosage (e.g. 1 Scoop)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = timing, onValueChange = { timing = it }, label = { Text("Timing (e.g. Post-Workout)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(com.example.lgfitness.network.Supplement(name, dosage, timing)) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                enabled = name.isNotBlank() && dosage.isNotBlank()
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
fun ProgressTrackingScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val dashboard = viewModel.traineeDashboard
    var weight by remember { mutableStateOf(dashboard?.progress?.weight?.toString() ?: dashboard?.trainee?.weight?.toString() ?: "") }
    var steps by remember(dashboard) {
        mutableStateOf((dashboard?.progress?.steps ?: 0).toString())
    }

    LaunchedEffect(Unit) {
        viewModel.authResponse?._id?.let { viewModel.fetchTraineeProgress(it) }
    }

    val recentLogs = viewModel.traineeProgressLogs.take(5)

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
                Text("Track Progress", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            PremiumCard(
                title = "Current Weight",
                content = {
                    Column {
                        OutlinedTextField(
                            value = weight,
                            onValueChange = { weight = it },
                            label = { Text("Update Weight (kg)") },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = NeonGreen
                            )
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                viewModel.logProgress(
                                    com.example.lgfitness.network.ProgressLog(
                                        steps = dashboard?.progress?.steps ?: 0,
                                        waterIntake = dashboard?.progress?.waterIntake ?: 0.0,
                                        caloriesBurned = dashboard?.progress?.caloriesBurned ?: 0,
                                        weight = weight.toDoubleOrNull() ?: 0.0
                                    )
                                ) {
                                    // Refresh weight after log
                                    viewModel.fetchTraineeDashboard()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("UPDATE WEIGHT", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            )

            PremiumCard(
                title = "Body Condition Photos",
                content = {
                    Column {
                        Text("Upload photos to track your physical transformation.", color = Color.Gray, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PhotoUploadCard(Modifier.weight(1f), "Front", dashboard?.progress?.photos?.find { it.type == "front" }, viewModel)
                            PhotoUploadCard(Modifier.weight(1f), "Side", dashboard?.progress?.photos?.find { it.type == "side" }, viewModel)
                            PhotoUploadCard(Modifier.weight(1f), "Back", dashboard?.progress?.photos?.find { it.type == "back" }, viewModel)
                        }
                    }
                }
            )

            PremiumCard(
                title = "Daily Activity",
                content = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = steps,
                            onValueChange = { steps = it },
                            label = { Text("Log Steps") },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = NeonGreen
                            )
                        )
                        Button(
                            onClick = {
                                val stepCount = steps.toIntOrNull() ?: return@Button
                                viewModel.logSteps(stepCount) { }
                            },
                            enabled = steps.toIntOrNull() != null,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("SYNC STEPS", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            )

            if (recentLogs.isNotEmpty()) {
                PremiumCard(
                    title = "Recent Logs",
                    content = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            recentLogs.forEach { log ->
                                Text(
                                    "${log.date?.take(10) ?: "—"} • ${log.weight} kg • ${log.steps} steps",
                                    color = Color.Gray,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                )
            }

            Button(
                onClick = {
                    viewModel.logProgress(
                        com.example.lgfitness.network.ProgressLog(
                            steps = steps.toIntOrNull() ?: dashboard?.progress?.steps ?: 0,
                            waterIntake = dashboard?.progress?.waterIntake ?: 0.0,
                            caloriesBurned = dashboard?.progress?.caloriesBurned ?: 0,
                            weight = weight.toDoubleOrNull() ?: dashboard?.progress?.weight ?: 0.0
                        )
                    ) {
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("SAVE ALL PROGRESS", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun NutritionDashboardScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val dashboard = viewModel.traineeDashboard
    val trainee = dashboard?.trainee ?: viewModel.authResponse?.let {
        com.example.lgfitness.network.Trainee(
            _id = it._id,
            name = it.name,
            email = it.email,
            dob = null,
            gender = null,
            height = null,
            weight = null,
            trainingMode = it.trainingMode,
            fitnessGoal = it.fitnessGoal,
            authorizationCode = null,
            isActive = true
        )
    }

    val trainingMode = trainee?.trainingMode ?: "PERSONAL_TRAINING"
    val diet = dashboard?.diet
    val consumedCalories = dashboard?.stats?.consumedCalories ?: 0
    val targetCalories = trainee?.dailyCalories ?: 2000

    val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    val calendar = java.util.Calendar.getInstance()
    val todayIndex = when(calendar.get(java.util.Calendar.DAY_OF_WEEK)) {
        java.util.Calendar.MONDAY -> 0; java.util.Calendar.TUESDAY -> 1; java.util.Calendar.WEDNESDAY -> 2
        java.util.Calendar.THURSDAY -> 3; java.util.Calendar.FRIDAY -> 4; java.util.Calendar.SATURDAY -> 5
        java.util.Calendar.SUNDAY -> 6; else -> 0
    }
    var selectedDayIndex by remember { mutableIntStateOf(todayIndex) }

    LaunchedEffect(selectedDayIndex) {
        viewModel.fetchDietByDay(days[selectedDayIndex])
    }

    Scaffold(
        containerColor = Color.Black,
        topBar = {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Nutrition Engine", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(if (trainingMode == "PERSONAL_TRAINING") "Coach Assigned Plan" else "AI Generated Plan", color = Color.Gray, fontSize = 14.sp)
                    }
                }
                
                SecondaryScrollableTabRow(
                    selectedTabIndex = selectedDayIndex,
                    containerColor = Color.Transparent,
                    contentColor = NeonGreen,
                    edgePadding = 16.dp,
                    divider = {}
                ) {
                    days.forEachIndexed { index, day ->
                        Tab(
                            selected = selectedDayIndex == index,
                            onClick = { selectedDayIndex = index },
                            text = { 
                                Text(
                                    text = day.take(3).uppercase(),
                                    fontSize = 12.sp,
                                    fontWeight = if (selectedDayIndex == index) FontWeight.Bold else FontWeight.Normal
                                ) 
                            }
                        )
                    }
                }
            }
        }
    ) { padding ->
        if (trainingMode == "PERSONAL_TRAINING" && diet == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Your nutrition plan will be provided by your coach.", color = Color.Gray, textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                item {
                    PremiumCard(
                        title = "Daily Summary",
                        content = {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("${trainee?.dietType ?: "Non-Veg"} • ${trainee?.budgetType ?: "Medium"}", color = NeonGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("Target: $targetCalories kcal", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Box(contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(
                                            progress = { (consumedCalories.toFloat() / targetCalories).coerceIn(0f, 1f) },
                                            modifier = Modifier.size(60.dp),
                                            color = NeonGreen,
                                            strokeWidth = 6.dp,
                                            trackColor = Color.DarkGray
                                        )
                                        Text("${((consumedCalories.toFloat() / targetCalories) * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val stats = dashboard?.stats
                                    MacroMiniItem(Modifier.weight(1f), "Prot", "${stats?.consumedProtein ?: 0}/${trainee?.dailyProtein ?: 0}g", Color(0xFF4CAF50))
                                    MacroMiniItem(Modifier.weight(1f), "Carb", "${stats?.consumedCarbs ?: 0}/${trainee?.dailyCarbs ?: 0}g", Color(0xFFFFC107))
                                    MacroMiniItem(Modifier.weight(1f), "Fat", "${stats?.consumedFats ?: 0}/${trainee?.dailyFats ?: 0}g", Color(0xFFE91E63))
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                val nutritionScore = if (targetCalories > 0) {
                                    ((1 - Math.abs(consumedCalories - targetCalories).toFloat() / targetCalories) * 100).coerceIn(0f, 100f).toInt()
                                } else 0

                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Daily Nutrition Score", color = Color.White, fontSize = 14.sp)
                                    Text("$nutritionScore%", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                }
                                LinearProgressIndicator(
                                    progress = { nutritionScore / 100f },
                                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                                    color = NeonGreen,
                                    trackColor = Color.DarkGray
                                )
                            }
                        }
                    )
                }

                if (trainingMode == "SELF_GUIDED") {
                    item {
                        if (diet?.mealPlan.isNullOrEmpty()) {
                            Button(
                                onClick = { viewModel.generateAIMealPlan() },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Generate My AI Meal Plan", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text("PERSONALIZED MEAL PLAN", style = MaterialTheme.typography.labelMedium, color = Color.Gray, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                diet?.mealPlan?.let { meals ->
                    items(meals) { meal ->
                        MealCard(meal) { status ->
                            viewModel.logMealStatus(meal.type, status)
                        }
                    }
                }

                item {
                    PremiumCard(
                        title = "💊 Supplement Stack",
                        containerColor = SurfaceGray,
                        content = {
                            val supplements = diet?.supplements
                            if (supplements.isNullOrEmpty()) {
                                Text("No supplements recommended yet.", color = Color.Gray, fontSize = 13.sp)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    supplements.forEach { supp ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(supp.name, color = Color.White, fontWeight = FontWeight.Bold)
                                                Text(supp.timing, color = Color.Gray, fontSize = 12.sp)
                                            }
                                            Surface(
                                                color = NeonGreen.copy(alpha = 0.1f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    supp.dosage,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    color = NeonGreen,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun ExerciseListScreen(workoutPlan: com.example.lgfitness.network.WorkoutPlan, viewModel: MainViewModel, onBack: () -> Unit) {
    var showProgressiveOverloadPopup by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (viewModel.traineeDashboard?.trainee?.hasSeenProgressiveOverloadPopup == false) {
            showProgressiveOverloadPopup = true
        }
    }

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
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = NeonGreen)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(workoutPlan.day.uppercase(), style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Black)
                    Text("${workoutPlan.exercises.size} Exercises Assigned", color = Color.Gray, fontSize = 14.sp)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                ProgressiveOverloadTipCard()
            }
            
            items(workoutPlan.exercises) { exercise ->
                ExerciseCard(exercise)
            }
            
            item {
                if (workoutPlan.notes?.isNotBlank() == true) {
                    PremiumCard(
                        title = "Coach Notes",
                        content = {
                            Text(workoutPlan.notes, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp)
                        }
                    )
                }
            }
            
            item {
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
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
        colors = CardDefaults.cardColors(containerColor = SurfaceGray),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(exercise.name, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Black)
                Surface(
                    color = NeonGreen.copy(alpha = 0.15f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.3f))
                ) {
                    Text(
                        "${exercise.sets} SETS", 
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = NeonGreen, 
                        fontWeight = FontWeight.ExtraBold, 
                        fontSize = 11.sp
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ExerciseMetric(Modifier.weight(1f), "REPS", exercise.reps, Icons.Default.Repeat)
                ExerciseMetric(Modifier.weight(1f), "REST", exercise.rest, Icons.Default.Timer)
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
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
                    modifier = Modifier.weight(1f).height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTimerRunning) Color.DarkGray else NeonGreen
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        if (isTimerRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (isTimerRunning) Color.White else Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        if (isTimerRunning) "STOP REST" else "START REST",
                        color = if (isTimerRunning) Color.White else Color.Black,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                }
                
                if (timerSeconds > 0) {
                    Spacer(modifier = Modifier.width(20.dp))
                    Text(
                        text = String.format(Locale.getDefault(), "%02d:%02d", timerSeconds / 60, timerSeconds % 60),
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (timerSeconds < 10) Color.Red else NeonGreen,
                        fontWeight = FontWeight.Black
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
fun OnboardingScreen(viewModel: MainViewModel, onComplete: () -> Unit) {
    var step by remember { mutableIntStateOf(1) }
    var trainingMode by remember { mutableStateOf("SELF_GUIDED") }
    var fitnessGoal by remember { mutableStateOf("Fat Loss") }
    var gender by remember { mutableStateOf("Male") }
    var age by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var activityLevel by remember { mutableStateOf("Sedentary") }
    var dietType by remember { mutableStateOf("Non Vegetarian") }
    var budgetType by remember { mutableStateOf("Medium Budget") }
    var experienceLevel by remember { mutableStateOf("Beginner") }
    var trainingDays by remember { mutableIntStateOf(3) }
    var equipmentType by remember { mutableStateOf("Gym Access") }
    var injuries by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val totalSteps = if (trainingMode == "PERSONAL_TRAINING") 3 else 6
        
        Spacer(modifier = Modifier.height(48.dp))
        LinearProgressIndicator(
            progress = { step.toFloat() / totalSteps },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
            color = NeonGreen,
            trackColor = SurfaceGray
        )
        Spacer(modifier = Modifier.height(32.dp))

        when (step) {
            1 -> {
                OnboardingHeader("CHOOSE YOUR PATH", "Do you currently have Personal Training?")
                Spacer(modifier = Modifier.height(32.dp))
                SelectableCard("YES", "I have a Personal Trainer (Anup Fitness Coach)", trainingMode == "PERSONAL_TRAINING") { trainingMode = "PERSONAL_TRAINING" }
                Spacer(modifier = Modifier.height(16.dp))
                SelectableCard("NO", "I want to train Self-Guided (AI)", trainingMode == "SELF_GUIDED") { trainingMode = "SELF_GUIDED" }
            }
            2 -> {
                OnboardingHeader("FITNESS GOAL", "What is your fitness goal?")
                Spacer(modifier = Modifier.height(24.dp))
                val goals = listOf("Bulking", "Cutting", "Fat Loss", "Body Recomposition", "Athlete Training")
                goals.forEach { goal ->
                    SelectableCard(goal, "", fitnessGoal == goal) { fitnessGoal = goal }
                    Spacer(modifier = Modifier.height(12.dp))
                }
                if (trainingMode == "SELF_GUIDED") {
                    Spacer(modifier = Modifier.height(16.dp))
                    OnboardingHeader("EXPERIENCE", "How long have you been training?")
                    Spacer(modifier = Modifier.height(12.dp))
                    listOf("Beginner", "Intermediate", "Advanced").forEach { level ->
                        SelectableCard(level, "", experienceLevel == level) { experienceLevel = level }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OnboardingHeader("TRAINING DAYS", "Days per week")
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 4, 5, 6).forEach { days ->
                            SelectableCard("$days Days", "", trainingDays == days, Modifier.weight(1f)) { trainingDays = days }
                        }
                    }
                }
            }
            3 -> {
                OnboardingHeader("BIO DATA", "Let's calculate your requirements")
                Spacer(modifier = Modifier.height(32.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectableCard("Male", "", gender == "Male", Modifier.weight(1f)) { gender = "Male" }
                    SelectableCard("Female", "", gender == "Female", Modifier.weight(1f)) { gender = "Female" }
                }
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(value = age, onValueChange = { age = it }, label = { Text("Age") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(value = height, onValueChange = { height = it }, label = { Text("Height (cm)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("Weight (kg)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
            4 -> {
                OnboardingHeader("ACTIVITY LEVEL", "Select Activity Level")
                Spacer(modifier = Modifier.height(32.dp))
                val levels = mapOf(
                    "Sedentary" to "Little or no exercise",
                    "Lightly Active" to "1-3 days/week",
                    "Moderately Active" to "3-5 days/week",
                    "Very Active" to "6-7 days/week",
                    "Athlete" to "Physical job/Athletic training"
                )
                levels.forEach { (level, desc) ->
                    SelectableCard(level, desc, activityLevel == level) { activityLevel = level }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
            5 -> {
                OnboardingHeader("DIET PREFERENCE", "What do you prefer eating?")
                Spacer(modifier = Modifier.height(32.dp))
                val diets = listOf("Vegetarian", "Non Vegetarian", "Eggitarian", "Vegan")
                diets.forEach { type ->
                    SelectableCard(type, "", dietType == type) { dietType = type }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
            6 -> {
                OnboardingHeader("BUDGET & EQUIPMENT", "Final setup for your AI coach")
                Spacer(modifier = Modifier.height(24.dp))
                Text("Monthly Diet Budget", color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                listOf("Low Budget", "Medium Budget", "Premium").forEach { budget ->
                    SelectableCard(budget, "", budgetType == budget) { budgetType = budget }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text("Equipment Available", color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                listOf("Gym Access", "Home Dumbbells", "Resistance Bands", "Bodyweight Only").forEach { equip ->
                    SelectableCard(equip, "", equipmentType == equip) { equipmentType = equip }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = injuries,
                    onValueChange = { injuries = it },
                    label = { Text("Injuries / Limitations (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            if (step > 1) {
                TextButton(onClick = { step-- }) {
                    Text("BACK", color = Color.Gray)
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            Button(
                onClick = {
                    val isLastStep = (step == 3 && trainingMode == "PERSONAL_TRAINING") || step == 6
                    if (isLastStep) {
                        val mappedGoal = when (fitnessGoal) {
                            "Bulking" -> "BULKING"
                            "Cutting" -> "CUTTING"
                            "Fat Loss" -> "FAT_LOSS"
                            "Body Recomposition" -> "BODY_RECOMPOSITION"
                            "Athlete Training" -> "ATHLETE_TRAINING"
                            else -> "FAT_LOSS"
                        }.uppercase().replace(" ", "_")

                        viewModel.updateProfile(
                            com.example.lgfitness.network.UpdateProfileRequest(
                                trainingMode = trainingMode,
                                fitnessGoal = mappedGoal,
                                gender = gender,
                                age = age.toIntOrNull() ?: 25,
                                height = height.toDoubleOrNull() ?: 170.0,
                                weight = weight.toDoubleOrNull() ?: 70.0,
                                activityLevel = activityLevel,
                                dietType = dietType,
                                budgetType = budgetType,
                                experienceLevel = experienceLevel,
                                trainingDays = trainingDays,
                                equipmentType = equipmentType,
                                injuries = injuries
                            )
                        ) {
                            onComplete()
                        }
                    } else {
                        step++
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                enabled = !viewModel.isLoading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.width(140.dp).height(50.dp)
            ) {
                if (viewModel.isLoading) {
                    CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(20.dp))
                } else {
                    val isLastStep = (step == 1 && trainingMode == "PERSONAL_TRAINING") || step == 6
                    Text(if (isLastStep) "FINISH" else "NEXT", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun OnboardingHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = Color.White)
        Text(subtitle, color = Color.Gray, fontSize = 14.sp)
    }
}

@Composable
fun SelectableCard(title: String, subtitle: String, isSelected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) NeonGreen else Color.DarkGray,
                shape = RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = if (isSelected) NeonGreen.copy(0.1f) else SurfaceGray),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, color = if (isSelected) NeonGreen else Color.White, fontWeight = FontWeight.Bold)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, color = Color.Gray, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun SelfGuidedDashboardScreen(viewModel: MainViewModel, onLogout: () -> Unit) {
    var showLogDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        viewModel.checkHealthPermissions()
    }

    LaunchedEffect(Unit) {
        viewModel.fetchTraineeDashboard()
        viewModel.fetchAIRecommendation()
        viewModel.authResponse?._id?.let { viewModel.fetchTraineeProgress(it) }
    }

    // Auto sync when permissions are available
    LaunchedEffect(viewModel.hasHealthPermissions) {
        if (viewModel.hasHealthPermissions) {
            viewModel.syncHealthData()
        }
    }

    val dashboard = viewModel.traineeDashboard
    val aiRec = viewModel.aiRecommendation
    val progressLogs = viewModel.traineeProgressLogs
    val userName = viewModel.authResponse?.name ?: "Athlete"
    val context = androidx.compose.ui.platform.LocalContext.current

    Scaffold(containerColor = Color.Black) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Welcome back,", color = Color.Gray)
                    Text(userName, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Row {
                    if (viewModel.healthConnectStatus == HealthConnectClient.SDK_UNAVAILABLE) {
                        IconButton(onClick = {
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                data = Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata")
                                setPackage("com.android.vending")
                            }
                            context.startActivity(intent)
                        }) {
                            Icon(Icons.Default.Download, contentDescription = "Install Health Connect", tint = Color.Gray)
                        }
                    } else if (!viewModel.hasHealthPermissions && viewModel.healthConnectStatus == HealthConnectClient.SDK_AVAILABLE) {
                        IconButton(onClick = { permissionLauncher.launch(viewModel.getHealthPermissionsList()) }) {
                            Icon(Icons.Default.HealthAndSafety, contentDescription = "Connect Health", tint = Color.Red)
                        }
                    } else if (viewModel.hasHealthPermissions) {
                        IconButton(onClick = { viewModel.syncHealthData(showLoading = true) }) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = "Sync Health",
                                tint = NeonGreen,
                                modifier = Modifier.padding(4.dp)
                            )
                        }
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = NeonGreen)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Today's Step Card (Circular Progress)
            val currentSteps = dashboard?.progress?.steps ?: 0
            val stepGoal = dashboard?.trainee?.dailySteps ?: 10000
            
            StepProgressCard(currentSteps, stepGoal)

            Spacer(modifier = Modifier.height(24.dp))

            // AI Recommendation Card
            if (aiRec != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NeonGreen.copy(0.5f), RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceGray.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI INSIGHT", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(aiRec.summary, color = Color.White, fontWeight = FontWeight.Medium)
                        
                        if (aiRec.suggestions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            aiRec.suggestions.forEach { suggestion ->
                                Row(modifier = Modifier.padding(vertical = 4.dp)) {
                                    Text("•", color = NeonGreen, modifier = Modifier.padding(end = 8.dp))
                                    Text(suggestion, color = Color.Gray, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            // Weekly Progress Chart
            if (progressLogs.isNotEmpty()) {
                Text("Weekly Activity", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))
                WeeklyActivityChart(progressLogs.takeLast(7))
                Spacer(modifier = Modifier.height(32.dp))
            }

            // Progress Summary
            Text("Today's Progress", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))

            val progress = dashboard?.progress
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    DailyStatCard("Steps", progress?.steps?.toString() ?: "0", "Goal: 10k", Icons.AutoMirrored.Filled.DirectionsRun)
                    Spacer(modifier = Modifier.height(16.dp))
                    DailyStatCard("Water", "${progress?.waterIntake ?: 0.0}L", "Goal: 3L", Icons.Default.WaterDrop)
                }
                Column(modifier = Modifier.weight(1f)) {
                    DailyStatCard("Calories", progress?.caloriesBurned?.toString() ?: "0", "Kcal", Icons.Default.Whatshot)
                    Spacer(modifier = Modifier.height(16.dp))
                    DailyStatCard("Weight", "${progress?.weight ?: 0.0}kg", "Target: -2kg", Icons.Default.MonitorWeight)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { showLogDialog = true },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("LOG DAILY STATS", color = Color.Black, fontWeight = FontWeight.Bold)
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
fun StepProgressCard(currentSteps: Int, stepGoal: Int) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val progress = (currentSteps.toFloat() / stepGoal).coerceIn(0f, 1f)
            val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
                targetValue = progress,
                animationSpec = tween(1000),
                label = "StepProgress"
            )

            Canvas(modifier = Modifier.size(200.dp)) {
                drawArc(
                    color = Color.DarkGray,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 20.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(NeonGreen.copy(0.4f), NeonGreen)),
                    startAngle = -90f,
                    sweepAngle = animatedProgress * 360f,
                    useCenter = false,
                    style = Stroke(width = 20.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.DirectionsWalk, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(32.dp))
                Text(
                    text = String.format("%,d", currentSteps),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Text(
                    text = "Goal: ${String.format("%,d", stepGoal)}",
                    color = Color.Gray,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun WeeklyActivityChart(logs: List<com.example.lgfitness.network.ProgressLog>) {
    val maxSteps = logs.maxOfOrNull { it.steps }?.coerceAtLeast(1) ?: 1
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                logs.forEach { log ->
                    val barHeightFraction = (log.steps.toFloat() / maxSteps).coerceIn(0.05f, 1f)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.6f)
                                .fillMaxHeight(barHeightFraction * 0.8f)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(NeonGreen, NeonGreen.copy(alpha = 0.3f))
                                    )
                                )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = log.date?.split("-")?.lastOrNull()?.take(2) ?: "Day",
                            color = Color.Gray,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DailyStatCard(title: String, value: String, subtitle: String, icon: ImageVector) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(title, color = Color.Gray, fontSize = 12.sp)
            Text(subtitle, color = NeonGreen.copy(0.7f), fontSize = 10.sp)
        }
    }
}

@Composable
fun TraineeRow(trainee: com.example.lgfitness.network.Trainee, onActivate: (String) -> Unit, onDelete: () -> Unit, onClick: () -> Unit) {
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
                Text("${trainee.fitnessGoal ?: "General"} • ${trainee.weight ?: 0}kg", color = Color.Gray, fontSize = 12.sp)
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
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Trainee", tint = Color.Red.copy(alpha = 0.7f))
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.Gray)
            }
        }
    }
}

@Composable
fun ResetPasswordDialog(trainee: com.example.lgfitness.network.Trainee, viewModel: MainViewModel, onDismiss: () -> Unit) {
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text("Reset Password", color = NeonGreen, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; error = null },
                    label = { Text("New Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = Color.Gray,
                        focusedLabelColor = NeonGreen,
                        unfocusedLabelColor = Color.Gray
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; error = null },
                    label = { Text("Confirm Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = Color.Gray,
                        focusedLabelColor = NeonGreen,
                        unfocusedLabelColor = Color.Gray
                    )
                )
                if (error != null) {
                    Text(error!!, color = Color.Red, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        },
        confirmButton = {
            val context = androidx.compose.ui.platform.LocalContext.current
            Button(
                onClick = {
                    android.util.Log.d("RUKD_LOG", "UI: Reset password button clicked for traineeId=${trainee._id}")
                    if (newPassword.isBlank() || confirmPassword.isBlank()) {
                        error = "Empty fields not allowed"
                    } else if (newPassword.length < 6) {
                        error = "Password length >= 6"
                    } else if (newPassword != confirmPassword) {
                        error = "Passwords do not match"
                    } else {
                        android.util.Log.d("RUKD_LOG", "UI: Validation passed, calling ViewModel resetTraineePassword")
                        viewModel.resetTraineePassword(trainee._id, newPassword, onSuccess = {
                            android.util.Log.d("RUKD_LOG", "UI: Success callback - Password updated successfully")
                            Toast.makeText(context, "Password updated successfully", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        }, onError = { msg ->
                            android.util.Log.e("RUKD_LOG", "UI: Reset password failed: $msg")
                            error = msg
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        })
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen)
            ) {
                Text("Update Password", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.Gray)
            }
        }
    )
}

@Composable
fun DeleteTraineeDialog(trainee: com.example.lgfitness.network.Trainee, viewModel: MainViewModel, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text("Delete Trainee", color = Color.Red, fontWeight = FontWeight.Bold) },
        text = {
            Text(
                "Are you sure you want to remove this trainee?\nThis action cannot be undone.",
                color = Color.White
            )
        },
        confirmButton = {
            val context = androidx.compose.ui.platform.LocalContext.current
            Button(
                onClick = {
                    android.util.Log.d("RUKD_LOG", "UI: Delete trainee button clicked for traineeId=${trainee._id}")
                    viewModel.deleteTrainee(trainee._id, onSuccess = {
                        android.util.Log.d("RUKD_LOG", "UI: Success callback - Trainee removed successfully")
                        Toast.makeText(context, "Trainee removed successfully", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }, onError = { msg ->
                        android.util.Log.e("RUKD_LOG", "UI: Delete trainee failed: $msg")
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    })
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
            ) {
                Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = NeonGreen)
            }
        }
    )
}

@Composable
fun ProgressiveOverloadPopup(onDismiss: () -> Unit) {
    var showLearnMore by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceGray,
        title = { Text("Progressive Overload", color = NeonGreen, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    "Progressive Overload changes the game.\n\n" +
                    "Start with 5 kg and add an extra 2.5 kg every two weeks as your strength improves.\n\n" +
                    "Focus on proper form, controlled movement, and consistency.",
                    color = Color.White
                )
                if (showLearnMore) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Progressive overload means gradually increasing the stress placed on muscles.\n\n" +
                        "Benefits:\n" +
                        "• Builds strength\n" +
                        "• Increases muscle growth\n" +
                        "• Improves performance\n" +
                        "• Prevents training plateaus",
                        color = Color.LightGray,
                        fontSize = 13.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen)
            ) {
                Text("Got It", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            if (!showLearnMore) {
                TextButton(onClick = { showLearnMore = true }) {
                    Text("Learn More", color = NeonGreen)
                }
            }
        }
    )
}

@Composable
fun RecipesScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val recipes = viewModel.dailyRecipes
    
    LaunchedEffect(Unit) {
        viewModel.fetchDailyRecipes()
    }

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
                Text("Today's Recipes", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    ) { padding ->
        if (recipes.isEmpty() && viewModel.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NeonGreen)
            }
        } else if (recipes.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No recipes found for today.", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                items(recipes) { recipe ->
                    RecipeCard(recipe)
                }
            }
        }
    }
}

@Composable
fun RecipeCard(recipe: com.example.lgfitness.network.Recipe) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .animateContentSize(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(recipe.type.uppercase(), color = NeonGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(recipe.name, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Black)
                }
                Surface(
                    color = NeonGreen.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.3f))
                ) {
                    Text(
                        recipe.prepTime,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        color = NeonGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                RecipeMacro("Calories", "${recipe.calories}", NeonGreen)
                RecipeMacro("Protein", "${recipe.protein}g", Color(0xFF4CAF50))
                RecipeMacro("Carbs", "${recipe.carbs}g", Color(0xFFFFC107))
                RecipeMacro("Fats", "${recipe.fats}g", Color(0xFFE91E63))
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(24.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(20.dp))
                
                Text("INGREDIENTS", color = NeonGreen, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(12.dp))
                recipe.ingredients.forEach { 
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                        Text("•", color = NeonGreen, modifier = Modifier.padding(end = 8.dp))
                        Text(it, color = Color.LightGray, fontSize = 14.sp, lineHeight = 20.sp)
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                Text("COOKING INSTRUCTIONS", color = NeonGreen, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(12.dp))
                recipe.steps.forEachIndexed { index, step ->
                    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                        Surface(
                            modifier = Modifier.size(20.dp),
                            shape = CircleShape,
                            color = NeonGreen.copy(alpha = 0.1f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("${index + 1}", color = NeonGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(step, color = Color.Gray, fontSize = 14.sp, lineHeight = 22.sp)
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.2f), RoundedCornerShape(8.dp)).padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("TAP TO VIEW PREPARATION", color = Color.DarkGray, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                }
            }
        }
    }
}

@Composable
fun RecipeMacro(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
        Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SupplementsScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val trainingMode = viewModel.authResponse?.trainingMode ?: "PERSONAL_TRAINING"
    val coachSupps = viewModel.traineeDashboard?.diet?.supplements ?: emptyList()
    val selfSupps = viewModel.nutritionDashboard?.plan?.supplements ?: emptyList()
    
    val supps = if (trainingMode == "PERSONAL_TRAINING") coachSupps else {
        // AI supplements are just strings in DynamicNutritionPlan
        selfSupps.map { com.example.lgfitness.network.Supplement(it, "As per label", "Daily") }
    }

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
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = NeonGreen)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text("Supplement Stack", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Black)
            }
        }
    ) { padding ->
        if (supps.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No supplements assigned yet.", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(supps) { supp ->
                    SupplementCard(supp)
                }
            }
        }
    }
}

@Composable
fun SupplementCard(supp: com.example.lgfitness.network.Supplement) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceGray),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = NeonGreen.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.3f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Medication, null, tint = NeonGreen, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(supp.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(supp.timing, color = NeonGreen, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Surface(
                color = Color.Black.copy(alpha = 0.3f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    supp.dosage,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun ProgressiveOverloadTipCard() {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = NeonGreen.copy(alpha = 0.1f)),
        border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.3f))
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("💪", fontSize = 20.sp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("Progressive Overload Tip", color = NeonGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Increase weight gradually every 2 weeks while maintaining proper form.", color = Color.White, fontSize = 12.sp)
            }
        }
    }
}
