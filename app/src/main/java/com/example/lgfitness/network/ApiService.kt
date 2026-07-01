package com.example.lgfitness.network

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    // ================= AUTH =================

    @POST("api/auth/trainer/register")
    suspend fun registerTrainer(
        @Body request: RegisterTrainerRequest
    ): Response<AuthResponse>

    @POST("api/auth/trainer/login")
    suspend fun loginTrainer(
        @Body request: TrainerLoginRequest
    ): Response<AuthResponse>

    @POST("api/auth/trainee/register")
    suspend fun registerTrainee(
        @Body request: RegisterTraineeRequest
    ): Response<AuthResponse>

    @POST("api/auth/trainee/login")
    suspend fun loginTrainee(
        @Body request: TraineeLoginRequest
    ): Response<AuthResponse>

    @GET("api/auth/me")
    suspend fun getMe(
        @Header("Authorization") token: String
    ): Response<MeResponse>

    @POST("api/auth/google")
    suspend fun googleSignIn(
        @Body request: GoogleSignInRequest
    ): Response<AuthResponse>

    @POST("api/auth/google-login")
    suspend fun googleLogin(
        @Body request: GoogleLoginRequest
    ): Response<GoogleLoginResponse>

    @POST("api/auth/google-register")
    suspend fun googleRegister(
        @Body request: GoogleRegisterRequest
    ): Response<GoogleLoginResponse>


    // ================= TRAINER =================

    @POST("api/trainer/activate-trainee/{id}")
    suspend fun activateTrainee(
        @Header("Authorization") token: String,
        @Path("id") id: String,
        @Body request: ActivateTraineeRequest
    ): Response<Unit>

    @GET("api/trainer/profile")
    suspend fun getTrainerProfile(
        @Header("Authorization") token: String
    ): Response<TrainerProfileResponse>

    @PUT("api/trainer/profile")
    suspend fun updateTrainerProfile(
        @Header("Authorization") token: String,
        @Body request: UpdateTrainerProfileRequest
    ): Response<TrainerProfileResponse>

    @GET("api/trainer/trainees")
    suspend fun getTrainees(
        @Header("Authorization") token: String
    ): Response<List<Trainee>>

    @POST("api/trainer/trainees")
    suspend fun createTrainee(
        @Header("Authorization") token: String,
        @Body request: CreateTraineeRequest
    ): Response<CreateTraineeResponse>

    @PUT("api/coach/trainee/reset-password")
    suspend fun resetTraineePassword(
        @Header("Authorization") token: String,
        @Body request: ResetPasswordRequest
    ): Response<SimpleResponse>

    @DELETE("api/coach/trainee/{traineeId}")
    suspend fun deleteTrainee(
        @Header("Authorization") token: String,
        @Path("traineeId") traineeId: String
    ): Response<SimpleResponse>

    @POST("api/trainer/workout")
    suspend fun updateWorkout(
        @Header("Authorization") token: String,
        @Body request: UpdateWorkoutRequest
    ): Response<Unit>

    @GET("api/trainer/trainee-workout/{traineeId}")
    suspend fun getTraineeWorkout(
        @Header("Authorization") token: String,
        @Path("traineeId") traineeId: String
    ): Response<List<WorkoutPlan>>

    @POST("api/trainer/diet")
    suspend fun updateDiet(
        @Header("Authorization") token: String,
        @Body request: UpdateDietRequest
    ): Response<Unit>

    @GET("api/trainer/trainee-diet/{traineeId}/{day}")
    suspend fun getTraineeDietByDay(
        @Header("Authorization") token: String,
        @Path("traineeId") traineeId: String,
        @Path("day") day: String
    ): Response<DietPlan>

    @GET("api/trainer/trainee-progress/{traineeId}")
    suspend fun getTraineeProgress(
        @Header("Authorization") token: String,
        @Path("traineeId") traineeId: String
    ): Response<List<ProgressLog>>

    @GET("api/trainer/trainee-comparison/{traineeId}")
    suspend fun getTraineeComparison(
        @Header("Authorization") token: String,
        @Path("traineeId") traineeId: String,
        @Query("month1") month1: Int,
        @Query("year1") year1: Int,
        @Query("month2") month2: Int,
        @Query("year2") year2: Int,
        @Query("type") type: String
    ): Response<ComparisonResponse>


    // ================= TRAINEE =================

    @GET("api/trainee/dashboard")
    suspend fun getTraineeDashboard(
        @Header("Authorization") token: String
    ): Response<TraineeDashboardResponse>

    @GET("api/trainee/settings")
    suspend fun getTraineeSettings(
        @Header("Authorization") token: String
    ): Response<TraineeSettingsResponse>

    @PUT("api/trainee/settings")
    suspend fun updateTraineeSettings(
        @Header("Authorization") token: String,
        @Body request: UpdateTraineeSettingsRequest
    ): Response<TraineeSettingsResponse>

    @PUT("api/trainee/profile")
    suspend fun updateProfile(
        @Header("Authorization") token: String,
        @Body request: UpdateProfileRequest
    ): Response<Trainee>

    @POST("api/trainee/progress")
    suspend fun logProgress(
        @Header("Authorization") token: String,
        @Body request: ProgressLog
    ): Response<Unit>

    @POST("api/trainee/log-calories")
    suspend fun logCalories(
        @Header("Authorization") token: String,
        @Body request: CalorieLogRequest
    ): Response<Unit>

    @POST("api/trainee/log-water")
    suspend fun logWater(
        @Header("Authorization") token: String,
        @Body request: WaterLogRequest
    ): Response<WaterTrackerData>

    @GET("api/trainee/water")
    suspend fun getWaterTracker(
        @Header("Authorization") token: String
    ): Response<WaterTrackerData>

    @POST("api/trainee/water/add")
    suspend fun addWater(
        @Header("Authorization") token: String,
        @Body request: WaterAmountRequest
    ): Response<WaterTrackerData>

    @POST("api/trainee/water/remove")
    suspend fun removeWater(
        @Header("Authorization") token: String,
        @Body request: WaterAmountRequest
    ): Response<WaterTrackerData>

    @GET("api/trainee/water/history")
    suspend fun getWaterHistory(
        @Header("Authorization") token: String,
        @Query("days") days: Int = 7
    ): Response<WaterHistoryResponse>

    @POST("api/trainee/log-steps")
    suspend fun logSteps(
        @Header("Authorization") token: String,
        @Body request: StepLogRequest
    ): Response<Unit>

    @GET("api/trainee/ai-recommendation")
    suspend fun getAIRecommendation(
        @Header("Authorization") token: String
    ): Response<AIRecommendation>

    @PUT("api/trainee/diet")
    suspend fun updateSelfDiet(
        @Header("Authorization") token: String,
        @Body request: UpdateSelfDietRequest
    ): Response<Unit>

    @GET("api/trainee/diet/{day}")
    suspend fun getDietByDay(
        @Header("Authorization") token: String,
        @Path("day") day: String
    ): Response<DietPlan>

    @GET("api/trainee/recipes")
    suspend fun getDailyRecipes(
        @Header("Authorization") token: String
    ): Response<List<Recipe>>

    // ================= SLEEP TRACKING =================

    @POST("api/trainee/sleep")
    suspend fun logSleep(
        @Header("Authorization") token: String,
        @Body request: SleepLogRequest
    ): Response<SleepLog>

    @GET("api/trainee/sleep/analytics")
    suspend fun getSleepAnalytics(
        @Header("Authorization") token: String
    ): Response<SleepAnalytics>

    // ================= DYNAMIC NUTRITION (SELF-GUIDED) =================

    @GET("api/trainee/nutrition/dashboard")
    suspend fun getNutritionDashboard(
        @Header("Authorization") token: String
    ): Response<NutritionDashboardResponse>

    @PUT("api/trainee/nutrition/meal-status")
    suspend fun updateNutritionMealStatus(
        @Header("Authorization") token: String,
        @Body request: UpdateMealStatusRequest
    ): Response<NutritionMealStatusResponse>

    @POST("api/trainee/nutrition/weekly-adjust")
    suspend fun triggerNutritionWeeklyAdjust(
        @Header("Authorization") token: String
    ): Response<NutritionWeeklyAdjustResponse>


    // ================= DYNAMIC WORKOUT (SELF-GUIDED) =================

    @GET("api/trainee/workout/dashboard")
    suspend fun getWorkoutDashboard(
        @Header("Authorization") token: String
    ): Response<WorkoutDashboardResponse>

    @GET("api/trainee/workout/analytics")
    suspend fun getWorkoutAnalytics(
        @Header("Authorization") token: String
    ): Response<WorkoutAnalytics>

    @POST("api/trainee/workout/log-session")
    suspend fun logWorkoutSession(
        @Header("Authorization") token: String,
        @Body request: LogWorkoutSessionRequest
    ): Response<LogWorkoutSessionResponse>


    // ================= ADMIN =================

    @GET("api/admin/trainers/pending")
    suspend fun getPendingTrainers(
        @Header("Authorization") token: String
    ): Response<List<Trainer>>

    @PATCH("api/admin/trainers/{id}/verify")
    suspend fun verifyTrainer(
        @Header("Authorization") token: String,
        @Path("id") id: String,
        @Body status: VerifyTrainerRequest
    ): Response<Unit>


    // ================= UPLOADS =================

    @Multipart
    @POST("api/trainee/upload-photo")
    suspend fun uploadProgressPhoto(
        @Header("Authorization") token: String,
        @Part photo: MultipartBody.Part,
        @Part("type") type: RequestBody
    ): Response<Unit>

    @Multipart
    @POST("api/auth/trainer/upload-id")
    suspend fun uploadTrainerId(
        @Header("Authorization") token: String,
        @Part govtId: MultipartBody.Part
    ): Response<Unit>
}