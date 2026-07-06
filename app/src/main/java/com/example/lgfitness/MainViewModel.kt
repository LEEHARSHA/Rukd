package com.example.lgfitness

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lgfitness.network.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import java.time.ZonedDateTime
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.io.File

class MainViewModel : ViewModel(), SensorEventListener {
    var isLoading by mutableStateOf(false)
    private val traineeRepository = TraineeRepository()
    var errorMessage by mutableStateOf<String?>(null)
    var authResponse by mutableStateOf<AuthResponse?>(null)

    var trainees by mutableStateOf<List<Trainee>>(emptyList())
    var lastGeneratedCode by mutableStateOf<String?>(null)
    var traineeDashboard by mutableStateOf<TraineeDashboardResponse?>(null)
    var traineeProgressLogs by mutableStateOf<List<ProgressLog>>(emptyList())
    var pendingTrainers by mutableStateOf<List<Trainer>>(emptyList())
    var comparisonResult by mutableStateOf<ComparisonResponse?>(null)
    var aiRecommendation by mutableStateOf<AIRecommendation?>(null)
    var sleepAnalytics by mutableStateOf<SleepAnalytics?>(null)

    // Dynamic Workout Engine (Self-Guided)
    var workoutDashboard by mutableStateOf<WorkoutDashboardResponse?>(null)
    var workoutAnalytics by mutableStateOf<WorkoutAnalytics?>(null)

    // Health Connect State
    var healthConnectStatus by mutableStateOf(HealthConnectClient.SDK_UNAVAILABLE)
    var hasHealthPermissions by mutableStateOf(false)
    private var healthConnectClient: HealthConnectClient? = null

    // Sensor Fallback
    private var sensorManager: SensorManager? = null
    private var stepCounterSensor: Sensor? = null
    var sensorSteps by mutableStateOf(0)
    private var initialSensorSteps = -1

    // Google Sign-In Pending State
    data class PendingGoogleAccount(
        val email: String,
        val name: String?,
        val googleUid: String
    )

    var traineeSettings by mutableStateOf<TraineeSettingsResponse?>(null)
    var trainerSettings by mutableStateOf<TrainerProfileResponse?>(null)
    var waterTracker by mutableStateOf<WaterTrackerData?>(null)
    var waterHistory by mutableStateOf<WaterHistoryResponse?>(null)
    var nutritionDashboard by mutableStateOf<NutritionDashboardResponse?>(null)
    var currentTraineeDiet by mutableStateOf<DietPlan?>(null)
    var currentTraineeWorkout by mutableStateOf<List<WorkoutPlan>>(emptyList())
    var dailyRecipes by mutableStateOf<List<Recipe>>(emptyList())
    private var waterReminderShownThisSession = false

    var pendingGoogleAccount by mutableStateOf<PendingGoogleAccount?>(null)
    var showGoogleRegisterDialog by mutableStateOf(false)
    var pendingGoogleSignInRole by mutableStateOf("trainee")
    var googleSignInStatusMessage by mutableStateOf<String?>(null)

    private fun getErrorMessage(response: retrofit2.Response<*>): String =
        NetworkErrorMapper.mapHttpResponse(response)

    private fun networkError(throwable: Throwable): String =
        NetworkErrorMapper.mapThrowable(throwable)

    // ================= HEALTH CONNECT & SENSORS =================

    fun initializeHealthConnect(context: Context) {
        healthConnectStatus = HealthConnectClient.getSdkStatus(context)
        if (healthConnectStatus == HealthConnectClient.SDK_AVAILABLE) {
            healthConnectClient = HealthConnectClient.getOrCreate(context)
            checkHealthPermissions()
        } else {
            sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            stepCounterSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
            stepCounterSensor?.let {
                sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_STEP_COUNTER) {
            val totalStepsSinceBoot = event.values[0].toInt()
            if (initialSensorSteps == -1) {
                initialSensorSteps = totalStepsSinceBoot
            }
            sensorSteps = totalStepsSinceBoot - initialSensorSteps
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onCleared() {
        super.onCleared()
        sensorManager?.unregisterListener(this)
    }

    fun getHealthPermissionsList() = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class)
    )

    fun checkHealthPermissions() {
        viewModelScope.launch {
            val permissions = getHealthPermissionsList()
            val granted = healthConnectClient?.permissionController?.getGrantedPermissions()
            hasHealthPermissions = granted?.containsAll(permissions) == true
        }
    }

    fun syncHealthData(showLoading: Boolean = false) {
        val token = authResponse?.token ?: return
        val dailyStepsGoal = traineeDashboard?.trainee?.dailySteps ?: 10000

        if (healthConnectClient != null && hasHealthPermissions) {
            val client = healthConnectClient!!
            viewModelScope.launch {
                if (showLoading) isLoading = true
                try {
                    val end = Instant.now()
                    val start = end.truncatedTo(ChronoUnit.DAYS)
                    
                    val stepsRecords = client.readRecords(ReadRecordsRequest(StepsRecord::class, TimeRangeFilter.between(start, end))).records
                    val totalSteps = stepsRecords.sumOf { it.count }.toInt()

                    val calorieRecords = client.readRecords(ReadRecordsRequest(TotalCaloriesBurnedRecord::class, TimeRangeFilter.between(start, end))).records
                    val totalCalories = calorieRecords.sumOf { it.energy.inKilocalories }.toInt()

                    if (totalSteps > 0) {
                        RetrofitClient.instance.logSteps("Bearer $token", StepLogRequest(totalSteps, "HealthConnect", dailyStepsGoal))
                    }
                    if (totalCalories > 0) {
                        RetrofitClient.instance.logCalories("Bearer $token", CalorieLogRequest(totalCalories, mealName = "HealthConnect Auto-Sync"))
                    }
                    fetchTraineeDashboard()
                } catch (e: Exception) {
                    if (showLoading) errorMessage = networkError(e)
                } finally {
                    if (showLoading) isLoading = false
                }
            }
        } else if (sensorSteps > 0) {
            viewModelScope.launch {
                if (showLoading) isLoading = true
                try {
                    RetrofitClient.instance.logSteps("Bearer $token", StepLogRequest(sensorSteps, "Sensor", dailyStepsGoal))
                    fetchTraineeDashboard()
                } catch (e: Exception) {
                    if (showLoading) errorMessage = networkError(e)
                } finally {
                    if (showLoading) isLoading = false
                }
            }
        }
    }

    // ================= SESSION PERSISTENCE =================

    private suspend fun persistSession(context: Context, auth: AuthResponse, firebaseUid: String? = null) {
        SessionManager(context).saveSession(
            token = auth.token,
            userId = auth._id,
            role = auth.role,
            firebaseUid = firebaseUid
        )
    }

    // ================= AUTHENTICATION =================

    fun tryAutoLogin(context: Context, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val sessionManager = SessionManager(context)
            val isLoggedIn = sessionManager.isLoggedIn()
            val cachedToken = sessionManager.getToken()

            if (!isLoggedIn || cachedToken.isNullOrBlank()) {
                onResult(false, null)
                return@launch
            }

            isLoading = true
            errorMessage = null
            try {
                val response = RetrofitClient.instance.getMe("Bearer $cachedToken")
                if (response.isSuccessful) {
                    val me = response.body()!!
                    authResponse = AuthResponse(me._id, me.name, me.email, me.role, cachedToken, me.status, me.trainingMode, me.onboardingCompleted)
                    android.util.Log.d("RUKD_LOG", "AUTO_LOGIN_SUCCESS role=${me.role}")
                    onResult(true, me.role)
                } else {
                    android.util.Log.e("RUKD_LOG", "AUTO_LOGIN_TOKEN_INVALID")
                    sessionManager.clearSession()
                    onResult(false, null)
                }
            } catch (e: Exception) {
                android.util.Log.e("RUKD_LOG", "AUTO_LOGIN_ERROR: ${e.localizedMessage}")
                onResult(false, networkError(e))
            } finally {
                isLoading = false
            }
        }
    }

    fun logout(context: Context, onComplete: () -> Unit) {
        viewModelScope.launch {
            SessionManager(context).clearSession()
            GoogleAuthManager.signOut()
            clearUserData()
            onComplete()
        }
    }

    private fun clearUserData() {
        authResponse = null
        trainees = emptyList()
        lastGeneratedCode = null
        traineeDashboard = null
        traineeProgressLogs = emptyList()
        pendingTrainers = emptyList()
        comparisonResult = null
        aiRecommendation = null
        sleepAnalytics = null
        workoutDashboard = null
        workoutAnalytics = null
        traineeSettings = null
        trainerSettings = null
        waterTracker = null
        waterHistory = null
        nutritionDashboard = null
        pendingGoogleAccount = null
        showGoogleRegisterDialog = false
        errorMessage = null
        waterReminderShownThisSession = false
    }

    fun loginTrainer(context: Context, request: TrainerLoginRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val response = RetrofitClient.instance.loginTrainer(request)
                if (response.isSuccessful) {
                    val body = response.body()!!
                    authResponse = body
                    persistSession(context, body)
                    onSuccess()
                } else {
                    errorMessage = "Login failed: ${getErrorMessage(response)}"
                }
            } catch (e: Exception) {
                errorMessage = networkError(e)
            } finally {
                isLoading = false
            }
        }
    }

    fun registerTrainer(context: Context, request: RegisterTrainerRequest, onSuccess: () -> Unit) {
        isLoading = true
        errorMessage = null
        viewModelScope.launch {
            try {
                val response = RetrofitClient.instance.registerTrainer(request)
                if (response.isSuccessful) {
                    val body = response.body()!!
                    authResponse = body
                    persistSession(context, body)
                    onSuccess()
                } else {
                    errorMessage = getErrorMessage(response)
                }
            } catch (e: Exception) {
                errorMessage = networkError(e)
            } finally {
                isLoading = false
            }
        }
    }

    fun registerTrainee(request: RegisterTraineeRequest, onSuccess: () -> Unit) {
        isLoading = true
        errorMessage = null
        viewModelScope.launch {
            try {
                val response = RetrofitClient.instance.registerTrainee(request)
                if (response.isSuccessful) {
                    onSuccess()
                } else {
                    errorMessage = getErrorMessage(response)
                }
            } catch (e: Exception) {
                errorMessage = networkError(e)
            } finally {
                isLoading = false
            }
        }
    }

    fun loginTrainee(context: Context, request: TraineeLoginRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val response = RetrofitClient.instance.loginTrainee(request)
                if (response.isSuccessful) {
                    val body = response.body()!!
                    authResponse = body
                    persistSession(context, body)
                    onSuccess()
                } else {
                    errorMessage = "Login failed: ${getErrorMessage(response)}"
                }
            } catch (e: Exception) {
                errorMessage = networkError(e)
            } finally {
                isLoading = false
            }
        }
    }

    // ================= GOOGLE SIGN IN FLOW =================

    sealed class GoogleSignInResult {
        data class Success(val auth: AuthResponse) : GoogleSignInResult()
        data class Error(val message: String) : GoogleSignInResult()
    }

    fun completeGoogleSignIn(
        context: Context,
        email: String,
        displayName: String?,
        googleUid: String,
        idToken: String?,
        requestedRole: String,
        onResult: (GoogleSignInResult) -> Unit
    ) {
        val normalizedEmail = email.trim().lowercase()
        val role = SessionManager.normalizeRole(requestedRole) ?: "trainee"
        pendingGoogleSignInRole = role

        viewModelScope.launch {
            isLoading = true
            googleSignInStatusMessage = "Signing in with Google…"
            errorMessage = null
            showGoogleRegisterDialog = false
            pendingGoogleAccount = null

            try {
                val auth = if (!idToken.isNullOrBlank()) {
                    android.util.Log.d("RUKD_LOG", "GOOGLE_ID_TOKEN_RECEIVED")
                    android.util.Log.d("RUKD_LOG", "GOOGLE_AUTH_API_CALLED")
                    android.util.Log.d("RUKD_LOG", "GOOGLE_AUTH_API_CALLED endpoint=/api/auth/google")
                    signInWithGoogleIdToken(idToken, role)
                } else {
                    android.util.Log.w("RUKD_LOG", "GOOGLE_ID_TOKEN_MISSING — fallback email sign-in")
                    android.util.Log.d("RUKD_LOG", "GOOGLE_AUTH_API_CALLED")
                    android.util.Log.d("RUKD_LOG", "GOOGLE_AUTH_API_CALLED endpoint=/api/auth/google-login")
                    signInWithGoogleEmailFallback(normalizedEmail, displayName, googleUid)
                }

                if (auth == null) {
                    android.util.Log.e("RUKD_LOG", "GOOGLE_LOGIN_FAILED")
                    android.util.Log.e("RUKD_LOG", "GOOGLE_LOGIN_FAILED empty auth response")
                    onResult(GoogleSignInResult.Error("Sign-in failed. Please try again."))
                    return@launch
                }

                authResponse = auth
                persistSession(context, auth, googleUid)
                if (!idToken.isNullOrBlank()) {
                    GoogleAuthManager.firebaseAuthWithGoogle(idToken)
                }
                android.util.Log.d("RUKD_LOG", "GOOGLE_LOGIN_SUCCESS")
                android.util.Log.d(
                    "RUKD_LOG",
                    "GOOGLE_LOGIN_SUCCESS role=${auth.role} onboarded=${auth.onboardingCompleted}"
                )
                onResult(GoogleSignInResult.Success(auth))
            } catch (e: Exception) {
                android.util.Log.e("RUKD_LOG", "GOOGLE_LOGIN_FAILED")
                android.util.Log.e("RUKD_LOG", "GOOGLE_LOGIN_FAILED", e)
                val msg = networkError(e)
                errorMessage = msg
                onResult(GoogleSignInResult.Error(msg))
            } finally {
                isLoading = false
                googleSignInStatusMessage = null
            }
        }
    }

    private suspend fun signInWithGoogleIdToken(idToken: String, requestedRole: String): AuthResponse? {
        val response = RetrofitClient.instance.googleSignIn(
            GoogleSignInRequest(idToken = idToken, role = requestedRole)
        )
        if (!response.isSuccessful) {
            throw IllegalStateException(getErrorMessage(response))
        }
        val body = response.body() ?: throw IllegalStateException("Empty server response")
        if (body.token.isBlank()) {
            throw IllegalStateException("Server did not return a session token")
        }
        android.util.Log.d("RUKD_LOG", "GOOGLE_USER_FOUND")
        android.util.Log.d("RUKD_LOG", "GOOGLE_USER_FOUND role=${body.role}")
        return body
    }

    private suspend fun signInWithGoogleEmailFallback(
        email: String,
        displayName: String?,
        googleUid: String
    ): AuthResponse? {
        val response = RetrofitClient.instance.googleLogin(
            GoogleLoginRequest(email = email, googleUid = googleUid, name = displayName)
        )
        if (!response.isSuccessful) {
            throw IllegalStateException(getErrorMessage(response))
        }
        val body = response.body() ?: throw IllegalStateException("Empty server response")
        if (!body.success || body.user == null || body.token.isNullOrBlank()) {
            throw IllegalStateException(body.message ?: "Google sign-in failed")
        }
        android.util.Log.d("RUKD_LOG", "GOOGLE_USER_FOUND")
        android.util.Log.d("RUKD_LOG", "GOOGLE_USER_FOUND (fallback)")
        return AuthResponse(
            _id = body.user._id,
            name = body.user.name,
            email = body.user.email,
            role = body.role ?: body.user.role ?: "trainee",
            token = body.token,
            status = body.user.status,
            trainingMode = body.user.trainingMode,
            onboardingCompleted = body.user.onboardingCompleted
        )
    }

    fun registerGoogleUser(context: Context, role: String, onResult: (GoogleSignInResult) -> Unit) {
        val account = pendingGoogleAccount ?: return
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val response = RetrofitClient.instance.googleRegister(
                    GoogleRegisterRequest(
                        email = account.email,
                        name = account.name ?: "Google User",
                        googleUid = account.googleUid,
                        role = role
                    )
                )

                if (response.isSuccessful) {
                    val body = response.body()!!
                    if (body.success && body.user != null && !body.token.isNullOrBlank()) {
                        val auth = AuthResponse(
                            _id = body.user._id,
                            name = body.user.name,
                            email = body.user.email,
                            role = body.role ?: body.user.role ?: role,
                            token = body.token,
                            status = body.user.status,
                            trainingMode = body.user.trainingMode,
                            onboardingCompleted = body.user.onboardingCompleted
                        )
                        authResponse = auth
                        persistSession(context, auth, account.googleUid)
                        showGoogleRegisterDialog = false
                        pendingGoogleAccount = null
                        android.util.Log.d("RUKD_LOG", "DASHBOARD_NAVIGATION")
                        onResult(GoogleSignInResult.Success(auth))
                    } else {
                        onResult(GoogleSignInResult.Error(body.message ?: "Registration failed"))
                    }
                } else {
                    onResult(GoogleSignInResult.Error(getErrorMessage(response)))
                }
            } catch (e: Exception) {
                onResult(GoogleSignInResult.Error(networkError(e)))
            } finally {
                isLoading = false
            }
        }
    }

    // ================= BUSINESS LOGIC =================

    fun fetchTraineeDashboard() {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val response = RetrofitClient.instance.getTraineeDashboard("Bearer $token")
                if (response.isSuccessful) {
                    traineeDashboard = response.body()
                    waterTracker = response.body()?.waterTracker
                } else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { isLoading = false }
        }
    }

    fun fetchWorkoutDashboard(onComplete: (() -> Unit)? = null) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            try {
                val response = RetrofitClient.instance.getWorkoutDashboard("Bearer $token")
                if (response.isSuccessful) {
                    workoutDashboard = response.body()
                    workoutAnalytics = response.body()?.analytics
                }
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { onComplete?.invoke() }
        }
    }

    fun logWorkoutSession(dayName: String, durationMinutes: Int, exercisesLogged: List<ExerciseLogEntry>, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.logWorkoutSession("Bearer $token", LogWorkoutSessionRequest(dayName, durationMinutes, durationMinutes * 7, exercisesLogged))
                if (response.isSuccessful) {
                    fetchWorkoutDashboard()
                    onSuccess()
                } else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { isLoading = false }
        }
    }

    fun fetchTrainees() {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val response = RetrofitClient.instance.getTrainees("Bearer $token")
                if (response.isSuccessful) trainees = response.body() ?: emptyList()
                else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { isLoading = false }
        }
    }

    fun addTrainee(request: CreateTraineeRequest, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val response = RetrofitClient.instance.createTrainee("Bearer $token", request)
                if (response.isSuccessful) {
                    lastGeneratedCode = response.body()?.code
                    fetchTrainees()
                    onSuccess()
                } else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { isLoading = false }
        }
    }

    fun activateTrainee(traineeId: String, password: String, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.activateTrainee("Bearer $token", traineeId, ActivateTraineeRequest(password))
                if (response.isSuccessful) { fetchTrainees(); onSuccess() }
                else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { isLoading = false }
        }
    }

    fun resetTraineePassword(traineeId: String, newPassword: String, onSuccess: () -> Unit, onError: (String) -> Unit = {}) {
        val token = authResponse?.token
        if (token.isNullOrBlank()) {
            val msg = "Not logged in"
            errorMessage = msg
            onError(msg)
            return
        }
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            android.util.Log.d("RUKD_LOG", "ViewModel: resetTraineePassword called for traineeId=$traineeId")
            android.util.Log.d("RUKD_LOG", "API request sent: PUT /api/coach/trainee/reset-password")
            try {
                val response = traineeRepository.resetTraineePassword(token, traineeId, newPassword)
                if (response.isSuccessful) {
                    android.util.Log.d("RUKD_LOG", "ViewModel: resetTraineePassword success, refreshing trainees")
                    fetchTrainees()
                    onSuccess()
                } else {
                    val msg = getErrorMessage(response)
                    errorMessage = msg
                    android.util.Log.e("RUKD_LOG", "ViewModel: resetTraineePassword failed: $msg")
                    onError(msg)
                }
            } catch (e: Exception) {
                val msg = networkError(e)
                errorMessage = msg
                android.util.Log.e("RUKD_LOG", "ViewModel: resetTraineePassword exception", e)
                onError(msg)
            } finally {
                isLoading = false
            }
        }
    }

    fun fetchTraineeDietByDay(traineeId: String, day: String) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            android.util.Log.d("DIET_LOAD", "Requesting diet for trainee $traineeId day $day")
            try {
                val response = RetrofitClient.instance.getTraineeDietByDay("Bearer $token", traineeId, day)
                if (response.isSuccessful) {
                    currentTraineeDiet = response.body()
                    android.util.Log.d("DIET_LOAD", "Success: ${response.body()?.targetCalories} kcal")
                } else {
                    errorMessage = getErrorMessage(response)
                    android.util.Log.e("DIET_LOAD", "Error: ${getErrorMessage(response)}")
                }
            } catch (e: Exception) { 
                errorMessage = networkError(e)
                android.util.Log.e("DIET_LOAD", "Exception: ${e.message}")
            }
            finally { isLoading = false }
        }
    }

    fun fetchTraineeWorkout(traineeId: String) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            android.util.Log.d("WORKOUT_GET_REQUEST", "Fetching workout for trainee $traineeId")
            try {
                val response = RetrofitClient.instance.getTraineeWorkout("Bearer $token", traineeId)
                if (response.isSuccessful) {
                    val body = response.body() ?: emptyList()
                    currentTraineeWorkout = body
                    android.util.Log.d("WORKOUT_FOUND", "Loaded ${body.size} workout plans for trainee $traineeId")
                    android.util.Log.d("WORKOUT_RETURNED", "Workout payload: ${body.joinToString { "${it.day}:${it.exercises.size}" }}")
                    android.util.Log.d("VIEWMODEL_UPDATED", "currentTraineeWorkout size=${currentTraineeWorkout.size}")
                } else {
                    errorMessage = getErrorMessage(response)
                    android.util.Log.e("WORKOUT_GET_ERROR", "Error: ${getErrorMessage(response)}")
                }
            } catch (e: Exception) { 
                errorMessage = networkError(e)
                android.util.Log.e("WORKOUT_GET_EXCEPTION", "Exception: ${e.message}")
            }
            finally { isLoading = false }
        }
    }

    fun deleteTrainee(traineeId: String, onSuccess: () -> Unit, onError: (String) -> Unit = {}) {
        val token = authResponse?.token
        if (token.isNullOrBlank()) {
            val msg = "Not logged in"
            errorMessage = msg
            onError(msg)
            return
        }
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            android.util.Log.d("RUKD_LOG", "ViewModel: deleteTrainee called for traineeId=$traineeId")
            android.util.Log.d("RUKD_LOG", "API request sent: DELETE /api/coach/trainee/$traineeId")
            try {
                val response = traineeRepository.deleteTrainee(token, traineeId)
                if (response.isSuccessful) {
                    android.util.Log.d("RUKD_LOG", "ViewModel: deleteTrainee success, removing from list")
                    trainees = trainees.filter { it._id != traineeId }
                    fetchTrainees()
                    onSuccess()
                } else {
                    val msg = getErrorMessage(response)
                    errorMessage = msg
                    android.util.Log.e("RUKD_LOG", "ViewModel: deleteTrainee failed: $msg")
                    onError(msg)
                }
            } catch (e: Exception) {
                val msg = networkError(e)
                errorMessage = msg
                android.util.Log.e("RUKD_LOG", "ViewModel: deleteTrainee exception", e)
                onError(msg)
            } finally {
                isLoading = false
            }
        }
    }

    fun updateWorkout(traineeId: String, workoutPlan: List<WorkoutPlan>, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            android.util.Log.d("WORKOUT_SAVE_REQUEST", "Sending workout for trainee $traineeId with ${workoutPlan.size} days")
            try {
                val response = RetrofitClient.instance.updateWorkout("Bearer $token", UpdateWorkoutRequest(traineeId, workoutPlan))
                if (response.isSuccessful) {
                    android.util.Log.d("WORKOUT_SAVED", "Workout saved for trainee $traineeId")
                    fetchTraineeWorkout(traineeId) // Refresh local state after save
                    onSuccess()
                } else {
                    errorMessage = getErrorMessage(response)
                    android.util.Log.e("WORKOUT_SAVE_ERROR", "Error: ${getErrorMessage(response)}")
                }
            } catch (e: Exception) { 
                errorMessage = networkError(e)
                android.util.Log.e("WORKOUT_SAVE_EXCEPTION", "Exception: ${e.message}")
            }
            finally { isLoading = false }
        }
    }

    fun updateDiet(traineeId: String, dietPlan: DietPlan, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        val role = authResponse?.role ?: "trainee"
        viewModelScope.launch {
            isLoading = true
            android.util.Log.d("DIET_SAVE", "Sending diet for trainee $traineeId role $role")
            try {
                val response = if (role == "trainer" || role == "admin") {
                    RetrofitClient.instance.updateDiet("Bearer $token", UpdateDietRequest(traineeId, dietPlan))
                } else {
                    val days = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
                    val today = days[java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) - 1]
                    RetrofitClient.instance.updateSelfDiet("Bearer $token", UpdateSelfDietRequest(today, dietPlan))
                }
                if (response.isSuccessful) {
                    android.util.Log.d("DIET_SAVE", "Success")
                    if (role == "trainer" || role == "admin") {
                        fetchTraineeDietByDay(traineeId, dietPlan.day)
                    } else {
                        fetchTraineeDashboard()
                    }
                    onSuccess()
                } else {
                    errorMessage = getErrorMessage(response)
                    android.util.Log.e("DIET_SAVE", "Error: ${getErrorMessage(response)}")
                }
            } catch (e: Exception) { 
                errorMessage = networkError(e)
                android.util.Log.e("DIET_SAVE", "Exception: ${e.message}")
            }
            finally { isLoading = false }
        }
    }

    fun logProgress(log: ProgressLog, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.logProgress("Bearer $token", log)
                if (response.isSuccessful) { fetchTraineeDashboard(); onSuccess() }
                else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { isLoading = false }
        }
    }

    fun fetchTraineeProgress(traineeId: String) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.getTraineeProgress("Bearer $token", traineeId)
                if (response.isSuccessful) traineeProgressLogs = response.body() ?: emptyList()
                else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { isLoading = false }
        }
    }

    fun uploadProgressPhoto(file: File, type: String, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
        val body = MultipartBody.Part.createFormData("photo", file.name, requestFile)
        val typePart = type.toRequestBody("text/plain".toMediaTypeOrNull())
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.uploadProgressPhoto("Bearer $token", body, typePart)
                if (response.isSuccessful) { fetchTraineeDashboard(); onSuccess() }
                else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { isLoading = false }
        }
    }

    fun uploadTrainerId(file: File, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
        val body = MultipartBody.Part.createFormData("govtId", file.name, requestFile)
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.uploadTrainerId("Bearer $token", body)
                if (response.isSuccessful) onSuccess()
                else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { isLoading = false }
        }
    }

    fun fetchPendingTrainers() {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.getPendingTrainers("Bearer $token")
                if (response.isSuccessful) pendingTrainers = response.body() ?: emptyList()
                else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { isLoading = false }
        }
    }

    fun verifyTrainer(trainerId: String, status: String, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.verifyTrainer("Bearer $token", trainerId, VerifyTrainerRequest(status))
                if (response.isSuccessful) { fetchPendingTrainers(); onSuccess() }
                else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { isLoading = false }
        }
    }

    fun logCalories(request: CalorieLogRequest, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.logCalories("Bearer $token", request)
                if (response.isSuccessful) { fetchTraineeDashboard(); onSuccess() }
                else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { isLoading = false }
        }
    }

    fun shouldShowWaterReminder(): Boolean {
        if (waterReminderShownThisSession) return false
        waterReminderShownThisSession = true
        return true
    }

    fun fetchWaterTracker(onSuccess: () -> Unit = {}) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            try {
                val response = RetrofitClient.instance.getWaterTracker("Bearer $token")
                if (response.isSuccessful) {
                    waterTracker = response.body()
                    onSuccess()
                }
            } catch (_: Exception) { }
        }
    }

    fun fetchWaterHistory(days: Int = 7) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            try {
                val response = RetrofitClient.instance.getWaterHistory("Bearer $token", days)
                if (response.isSuccessful) waterHistory = response.body()
            } catch (_: Exception) { }
        }
    }

    fun addWater(amountMl: Int, onSuccess: () -> Unit = {}) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            try {
                val response = RetrofitClient.instance.addWater("Bearer $token", WaterAmountRequest(amountMl))
                if (response.isSuccessful) {
                    waterTracker = response.body()
                    fetchTraineeDashboard()
                    onSuccess()
                } else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
        }
    }

    fun removeWater(amountMl: Int = 250, onSuccess: () -> Unit = {}) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            try {
                val response = RetrofitClient.instance.removeWater("Bearer $token", WaterAmountRequest(amountMl))
                if (response.isSuccessful) {
                    waterTracker = response.body()
                    fetchTraineeDashboard()
                    onSuccess()
                } else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
        }
    }

    @Deprecated("Use addWater/removeWater", ReplaceWith("addWater(amount, onSuccess)"))
    fun logWater(amount: Int, onSuccess: () -> Unit) {
        addWater(250, onSuccess)
    }

    fun logSteps(steps: Int, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.logSteps("Bearer $token", StepLogRequest(steps))
                if (response.isSuccessful) { fetchTraineeDashboard(); onSuccess() }
                else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { isLoading = false }
        }
    }

    fun fetchNutritionDashboard(onComplete: (() -> Unit)? = null) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val response = RetrofitClient.instance.getNutritionDashboard("Bearer $token")
                if (response.isSuccessful) {
                    val body = response.body()
                    nutritionDashboard = body?.let { dash ->
                        dash.copy(
                            dailyIntake = NutritionIntakeCalculator.resolveIntake(dash.plan, dash.dailyIntake),
                            nutritionScore = dash.nutritionScore
                                ?: NutritionIntakeCalculator.nutritionScore(dash.plan)
                        )
                    }
                } else {
                    errorMessage = getErrorMessage(response)
                }
            } catch (e: Exception) {
                errorMessage = networkError(e)
            } finally {
                isLoading = false
                onComplete?.invoke()
            }
        }
    }

    fun updateNutritionMealStatus(mealName: String, status: String) {
        val token = authResponse?.token ?: return
        if (authResponse?.trainingMode != "SELF_GUIDED") return

        // Instant UI: update meal status + calorie bar before network returns
        nutritionDashboard = nutritionDashboard?.let { dash ->
            val plan = dash.plan ?: return@let dash
            val meals = plan.mealPlan?.toMutableMap() ?: return@let dash
            val meal = meals[mealName] ?: return@let dash
            meals[mealName] = meal.copy(status = status)
            val updatedPlan = plan.copy(mealPlan = meals)
            dash.copy(
                plan = updatedPlan,
                dailyIntake = NutritionIntakeCalculator.fromPlan(updatedPlan),
                nutritionScore = NutritionIntakeCalculator.nutritionScore(updatedPlan)
            )
        }

        viewModelScope.launch {
            try {
                val response = RetrofitClient.instance.updateNutritionMealStatus(
                    "Bearer $token",
                    UpdateMealStatusRequest(mealName, status)
                )
                if (response.isSuccessful) {
                    val body = response.body()
                    val mergedPlan = body?.plan ?: nutritionDashboard?.plan
                    nutritionDashboard = nutritionDashboard?.copy(
                        plan = mergedPlan,
                        nutritionScore = body?.nutritionScore
                            ?: NutritionIntakeCalculator.nutritionScore(mergedPlan),
                        dailyIntake = NutritionIntakeCalculator.resolveIntake(
                            mergedPlan,
                            body?.dailyIntake
                        )
                    )
                    fetchTraineeDashboard()
                } else {
                    errorMessage = getErrorMessage(response)
                    fetchNutritionDashboard()
                }
            } catch (e: Exception) {
                errorMessage = networkError(e)
                fetchNutritionDashboard()
            }
        }
    }

    fun triggerNutritionWeeklyAdjust(onComplete: (String) -> Unit = {}) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.triggerNutritionWeeklyAdjust("Bearer $token")
                if (response.isSuccessful) {
                    val body = response.body()!!
                    nutritionDashboard = nutritionDashboard?.copy(
                        plan = body.plan,
                        adjustmentLogged = body.adjusted
                    )
                    onComplete(body.message ?: "Calibration complete")
                } else {
                    errorMessage = getErrorMessage(response)
                }
            } catch (e: Exception) {
                errorMessage = networkError(e)
            } finally {
                isLoading = false
            }
        }
    }

    fun fetchAIRecommendation() {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.getAIRecommendation("Bearer $token")
                if (response.isSuccessful) aiRecommendation = response.body()
                else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { isLoading = false }
        }
    }

    fun fetchComparison(traineeId: String, month1: Int, year1: Int, month2: Int, year2: Int, type: String) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.getTraineeComparison("Bearer $token", traineeId, month1, year1, month2, year2, type)
                if (response.isSuccessful) comparisonResult = response.body()
                else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { isLoading = false }
        }
    }

    fun updateProfile(request: UpdateProfileRequest, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val finalRequest = if (request.trainingMode == "SELF_GUIDED") calculateAIPriorities(request) else request
                val response = RetrofitClient.instance.updateProfile("Bearer $token", finalRequest)
                if (response.isSuccessful) {
                    response.body()?.let { trainee ->
                        authResponse = authResponse?.copy(
                            name = trainee.name,
                            trainingMode = trainee.trainingMode,
                            onboardingCompleted = trainee.isOnboarded
                        )
                    }
                    fetchTraineeDashboard()
                    if (finalRequest.trainingMode == "SELF_GUIDED" || request.trainingMode == "SELF_GUIDED") {
                        fetchWorkoutDashboard()
                        fetchNutritionDashboard()
                    }
                    onSuccess()
                } else errorMessage = getErrorMessage(response)
            } catch (e: Exception) { errorMessage = networkError(e) }
            finally { isLoading = false }
        }
    }

    fun markProgressiveOverloadPopupSeen() {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            try {
                RetrofitClient.instance.updateProfile("Bearer $token", UpdateProfileRequest(hasSeenProgressiveOverloadPopup = true))
                fetchTraineeDashboard()
            } catch (e: Exception) {}
        }
    }

    private fun calculateAIPriorities(req: UpdateProfileRequest): UpdateProfileRequest {
        val weight = req.weight ?: 70.0
        val height = req.height ?: 170.0
        val age = req.age ?: 25
        val gender = req.gender ?: "Male"
        val activityLevel = req.activityLevel ?: "Sedentary"
        val goal = req.fitnessGoal ?: "FAT_LOSS"

        val bmr = if (gender == "Male") (10 * weight) + (6.25 * height) - (5 * age) + 5 else (10 * weight) + (6.25 * height) - (5 * age) - 161
        val multiplier = when (activityLevel) { "Sedentary" -> 1.2; "Lightly Active" -> 1.375; "Moderately Active" -> 1.55; "Very Active" -> 1.725; "Athlete" -> 1.9; else -> 1.2 }
        val tdee = bmr * multiplier
        val targetCalories = when (goal) { "BULKING" -> tdee + 400; "FAT_LOSS" -> tdee - 500; "CUTTING" -> tdee - 600; "BODY_RECOMPOSITION" -> tdee - 150; else -> tdee }.toInt()

        val protein = (weight * 2.0).toInt()
        val fats = (weight * 0.8).toInt()
        val carbs = ((targetCalories - (protein * 4) - (fats * 9)) / 4).coerceAtLeast(0)

        val water = (weight * 40).toInt()
        val steps = when (goal) { "BULKING" -> 7000; "BODY_RECOMPOSITION" -> 9000; "CUTTING" -> 11000; "FAT_LOSS" -> 13000; else -> 10000 }

        return req.copy(dailyCalories = targetCalories, dailyProtein = protein, dailyCarbs = carbs, dailyFats = fats, dailyWater = water, dailySteps = steps)
    }

    fun generateAIMealPlan() {
        val current = traineeDashboard ?: return
        val trainee = current.trainee
        if (trainee.trainingMode != "SELF_GUIDED") return
        val calories = trainee.dailyCalories ?: 2000
        val dietType = trainee.dietType ?: "Non Vegetarian"
        val budget = trainee.budgetType ?: "Medium Budget"
        val goal = trainee.fitnessGoal ?: "FAT_LOSS"
        val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

        viewModelScope.launch {
            isLoading = true
            days.forEach { day ->
                val mealPlan = listOf("Breakfast", "Morning Snack", "Lunch", "Pre Workout", "Post Workout", "Dinner", "Before Bed").map { type ->
                    val factor = when(type) { "Breakfast", "Lunch", "Dinner" -> 0.25; else -> 0.08 }
                    generateMealForItem(type, (calories * factor).toInt(), dietType, budget, day)
                }
                val supplements = listOf(Supplement("Whey Protein", "1 Scoop", "Post-Workout"), Supplement("Creatine Monohydrate", "5g", "Anytime"), Supplement("Omega 3", "1 Capsule", "With Meals"), Supplement("Multivitamin", "1 Tablet", "With Breakfast"))
                val updatedDiet = (current.diet ?: DietPlan(day = day, bmr = 0, tdee = 0, targetCalories = calories, macros = Macros(trainee.dailyProtein ?: 150, trainee.dailyCarbs ?: 200, trainee.dailyFats ?: 70))).copy(mealPlan = mealPlan, waterTarget = trainee.dailyWater, supplements = supplements)
                RetrofitClient.instance.updateSelfDiet("Bearer ${authResponse?.token}", UpdateSelfDietRequest(day, updatedDiet))
            }
            fetchTraineeDashboard(); isLoading = false
        }
    }

    private fun generateMealForItem(type: String, targetCals: Int, diet: String, budget: String, day: String): Meal {
        val dayOffset = when(day) { "Monday" -> 0; "Tuesday" -> 1; "Wednesday" -> 2; "Thursday" -> 3; "Friday" -> 4; "Saturday" -> 5; "Sunday" -> 6; else -> 0 }
        val foods = mapOf("Low Budget" to mapOf("Vegetarian" to listOf(mapOf("Breakfast" to "Oats with Milk & Banana", "Morning Snack" to "Sprouted Moong Salad", "Lunch" to "Dal Tadka, Rice & Curd", "Pre Workout" to "Black Coffee & 1 Banana", "Post Workout" to "Soy Chunks & Roasted Chana", "Dinner" to "Paneer Bhurji & 2 Roti", "Before Bed" to "Warm Turmeric Milk"), mapOf("Breakfast" to "Paneer Sandwich", "Morning Snack" to "Roasted Peanuts", "Lunch" to "Mixed Veg, Roti & Curd", "Pre Workout" to "Banana", "Post Workout" to "Peanut Butter Toast", "Dinner" to "Lentil Soup & Rice", "Before Bed" to "Milk")), "Non Vegetarian" to listOf(mapOf("Breakfast" to "3 Boiled Eggs & Toast", "Morning Snack" to "Peanuts & Fruit", "Lunch" to "Chicken Curry & Steamed Rice", "Pre Workout" to "Strong Coffee & Apple", "Post Workout" to "2 Scrambled Eggs & Bread", "Dinner" to "Egg Curry & Roti", "Before Bed" to "Milk with Handful of Nuts"), mapOf("Breakfast" to "Egg Bhurji & Roti", "Morning Snack" to "Banana", "Lunch" to "Fish Curry & Rice", "Pre Workout" to "Apple", "Post Workout" to "Boiled Eggs", "Dinner" to "Chicken Stew & Toast", "Before Bed" to "Turmeric Milk"))))
        val budgetList = foods[budget] ?: foods["Low Budget"]!!
        val dietList = budgetList[diet] ?: budgetList["Vegetarian"]!!
        val foodOptions = dietList[dayOffset % dietList.size]
        return Meal(type, foodOptions[type] ?: "Balanced Whole Foods", "1 Serving", targetCals, (targetCals * 0.3 / 4).toInt(), (targetCals * 0.4 / 4).toInt(), (targetCals * 0.3 / 9).toInt())
    }

    fun fetchDietByDay(day: String) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            try {
                val response = RetrofitClient.instance.getDietByDay("Bearer $token", day)
                if (response.isSuccessful) traineeDashboard = traineeDashboard?.copy(diet = response.body())
            } catch (e: Exception) { errorMessage = networkError(e) }
        }
    }

    fun logMealStatus(mealType: String, status: String) {
        val current = traineeDashboard ?: return
        val traineeId = current.trainee._id
        val targetMeal = current.diet?.mealPlan?.find { it.type == mealType } ?: return
        val updatedMealPlan = current.diet.mealPlan.map { if (it.type == mealType) it.copy(status = status) else it }
        val updatedDiet = current.diet.copy(mealPlan = updatedMealPlan)
        traineeDashboard = current.copy(diet = updatedDiet)
        val days = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
        val today = days[java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) - 1]
        viewModelScope.launch {
            RetrofitClient.instance.updateSelfDiet("Bearer ${authResponse?.token}", UpdateSelfDietRequest(today, updatedDiet))
            if (status == "Completed") logCalories(CalorieLogRequest(targetMeal.calories, targetMeal.protein, targetMeal.carbs, targetMeal.fats, targetMeal.type)) {}
        }
    }

    fun performWeeklyAdjustment() {
        val currentTrainee = traineeDashboard?.trainee ?: return
        if (currentTrainee.trainingMode != "SELF_GUIDED" || traineeProgressLogs.size < 7) return
        val sortedLogs = traineeProgressLogs.filter { it.weight > 0 }.sortedByDescending { it.date }
        if (sortedLogs.size < 7) return
        val weightChange = sortedLogs.first().weight - sortedLogs[6].weight
        val currentCalories = currentTrainee.dailyCalories ?: 2000
        var adjustedCalories = currentCalories
        when (currentTrainee.fitnessGoal) {
            "BULKING" -> if (weightChange < 0.25) adjustedCalories += 150
            "FAT_LOSS", "CUTTING" -> if (weightChange > -0.25) adjustedCalories -= 150
            "BODY_RECOMPOSITION" -> if (Math.abs(weightChange) < 0.1) adjustedCalories += 100
        }
        adjustedCalories = adjustedCalories.coerceIn(1200, 5000)
        if (adjustedCalories != currentCalories) updateProfile(UpdateProfileRequest(weight = sortedLogs.first().weight, dailyCalories = adjustedCalories)) { generateAIMealPlan() }
    }

    // ================= SETTINGS =================

    fun fetchSettings() {
        val token = authResponse?.token ?: return
        val role = SessionManager.normalizeRole(authResponse?.role) ?: "trainee"
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                if (role == "trainer") {
                    val response = RetrofitClient.instance.getTrainerProfile("Bearer $token")
                    if (response.isSuccessful) {
                        trainerSettings = response.body()
                        response.body()?.profile?.name?.let { n ->
                            authResponse = authResponse?.copy(name = n)
                        }
                    } else {
                        errorMessage = getErrorMessage(response)
                    }
                } else {
                    val response = RetrofitClient.instance.getTraineeSettings("Bearer $token")
                    if (response.isSuccessful) {
                        traineeSettings = response.body()
                        val name = response.body()?.profile?.name
                        if (name != null) authResponse = authResponse?.copy(name = name)
                    } else {
                        errorMessage = getErrorMessage(response)
                    }
                }
            } catch (e: Exception) {
                errorMessage = networkError(e)
            } finally {
                isLoading = false
            }
        }
    }

    fun saveNotificationSettings(notifications: NotificationSettings, onSuccess: () -> Unit = {}) {
        val token = authResponse?.token ?: return
        val role = SessionManager.normalizeRole(authResponse?.role) ?: "trainee"
        viewModelScope.launch {
            try {
                if (role == "trainer") {
                    val response = RetrofitClient.instance.updateTrainerProfile(
                        "Bearer $token",
                        UpdateTrainerProfileRequest(notifications = notifications)
                    )
                    if (response.isSuccessful) {
                        trainerSettings = response.body()
                        onSuccess()
                    }
                } else {
                    val response = RetrofitClient.instance.updateTraineeSettings(
                        "Bearer $token",
                        UpdateTraineeSettingsRequest(notifications = notifications)
                    )
                    if (response.isSuccessful) {
                        traineeSettings = response.body()
                        onSuccess()
                    }
                }
            } catch (e: Exception) {
                errorMessage = networkError(e)
            }
        }
    }

    fun saveTraineeSettings(request: UpdateTraineeSettingsRequest, onSuccess: () -> Unit = {}) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.updateTraineeSettings("Bearer $token", request)
                if (response.isSuccessful) {
                    traineeSettings = response.body()
                    val body = response.body()
                    val current = authResponse
                    if (body != null && current != null) {
                        authResponse = current.copy(
                            name = body.profile.name,
                            trainingMode = body.profile.trainingMode ?: current.trainingMode
                        )
                    }
                    fetchTraineeDashboard()
                    onSuccess()
                } else {
                    errorMessage = getErrorMessage(response)
                }
            } catch (e: Exception) {
                errorMessage = networkError(e)
            } finally {
                isLoading = false
            }
        }
    }

    fun saveTrainerSettings(request: UpdateTrainerProfileRequest, onSuccess: () -> Unit = {}) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.updateTrainerProfile("Bearer $token", request)
                if (response.isSuccessful) {
                    trainerSettings = response.body()
                    response.body()?.profile?.name?.let { n ->
                        authResponse = authResponse?.copy(name = n)
                    }
                    onSuccess()
                } else {
                    errorMessage = getErrorMessage(response)
                }
            } catch (e: Exception) {
                errorMessage = networkError(e)
            } finally {
                isLoading = false
            }
        }
    }

    // ================= SLEEP TRACKING =================

    fun logSleep(hours: Double, date: String? = null, onSuccess: () -> Unit = {}) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            try {
                val response = RetrofitClient.instance.logSleep("Bearer $token", SleepLogRequest(hours, date))
                if (response.isSuccessful) {
                    fetchSleepAnalytics()
                    onSuccess()
                }
            } catch (e: Exception) {
                errorMessage = networkError(e)
            }
        }
    }

    fun fetchDailyRecipes() {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            try {
                val response = RetrofitClient.instance.getDailyRecipes("Bearer $token")
                if (response.isSuccessful) dailyRecipes = response.body() ?: emptyList()
            } catch (_: Exception) {}
        }
    }

    fun fetchSleepAnalytics() {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            try {
                val response = RetrofitClient.instance.getSleepAnalytics("Bearer $token")
                if (response.isSuccessful) {
                    sleepAnalytics = response.body()
                }
            } catch (e: Exception) {
                errorMessage = networkError(e)
            }
        }
    }
}
