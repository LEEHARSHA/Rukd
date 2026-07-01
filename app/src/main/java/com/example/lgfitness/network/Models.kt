package com.example.lgfitness.network

data class AuthResponse(
    val _id: String,
    val name: String,
    val email: String?,
    val role: String,
    val token: String,
    val status: String? = null,
    val trainingMode: String? = null,
    val onboardingCompleted: Boolean = false,
    val fitnessGoal: String? = null
)

/** Current user profile from GET /api/auth/me (no token in body). */
data class MeResponse(
    val _id: String,
    val name: String,
    val email: String?,
    val role: String,
    val status: String? = null,
    val trainingMode: String? = null,
    val onboardingCompleted: Boolean = false,
    val fitnessGoal: String? = null
)

data class TraineeLoginRequest(
    val email: String? = null,
    val password: String? = null,
    val code: String? = null
)

data class RegisterTraineeRequest(
    val name: String,
    val email: String,
    val dob: String,
    val gender: String,
    val height: Double,
    val weight: Double,
    val goal: String,
    val trainerId: String,
    val authorizationCode: String
)

data class ActivateTraineeRequest(
    val password: String
)

data class ResetPasswordRequest(
    val traineeId: String,
    val newPassword: String
)

data class SimpleResponse(
    val success: Boolean = true,
    val message: String = ""
)

data class TrainerLoginRequest(
    val email: String,
    val password: String
)

data class RegisterTrainerRequest(
    val name: String,
    val email: String,
    val password: String,
    val phone: String = "",
    val gymName: String = "",
    val gymAddress: String = "",
    val experience: String = ""
)

/** User profile returned inside google-login / google-register (no JWT in body). */
data class GoogleUserPayload(
    val _id: String,
    val name: String,
    val email: String?,
    val role: String? = null,
    val status: String? = null,
    val onboardingCompleted: Boolean = false,
    val trainingMode: String? = null
)

data class GoogleLoginRequest(
    val email: String,
    val googleUid: String? = null,
    val name: String? = null
)

data class GoogleLoginResponse(
    val success: Boolean,
    val role: String? = null,
    val token: String? = null,
    val user: GoogleUserPayload? = null,
    val message: String? = null
)

data class GoogleRegisterRequest(
    val email: String,
    val name: String,
    val googleUid: String,
    val role: String
)

data class GoogleSignInRequest(
    val idToken: String,
    val role: String? = null
)

data class ApiError(
    val message: String
)

data class Trainee(
    val _id: String,
    val name: String,
    val email: String? = null,
    val dob: String?,
    val age: Int? = null,
    val gender: String?,
    val height: Double?,
    val weight: Double?,
    val trainingMode: String? = "PERSONAL_TRAINING",
    val fitnessGoal: String? = null,
    val activityLevel: String? = null,
    val dietType: String? = "Non Vegetarian",
    val budgetType: String? = "Medium",
    val dailyCalories: Int? = 2000,
    val dailyProtein: Int? = 150,
    val dailyCarbs: Int? = 200,
    val dailyFats: Int? = 70,
    val dailyWater: Int? = 3000,
    val dailySteps: Int? = 10000,
    val authorizationCode: String?,
    val status: String? = "Pending",
    val hasSeenProgressiveOverloadPopup: Boolean = false,
    val isActive: Boolean,
    val isOnboarded: Boolean = false,
    val experienceLevel: String? = null,
    val trainingDays: Int? = null,
    val equipmentType: String? = null,
    val injuries: String? = null,
    val phone: String? = null
)

data class NotificationSettings(
    val workoutReminders: Boolean = true,
    val mealReminders: Boolean = true,
    val waterReminders: Boolean = true,
    val progressCheckReminders: Boolean = true,
    val coachMessages: Boolean = true
)

data class UserSettingsData(
    val notifications: NotificationSettings? = null,
    val subscriptionTier: String? = "Free",
    val connectedGoogle: Boolean? = false
)

data class TraineeSettingsResponse(
    val profile: Trainee,
    val settings: UserSettingsData,
    val appVersion: String? = "1.0.0",
    val connectedGoogle: Boolean? = false
)

data class TrainerProfileDetail(
    val _id: String,
    val name: String,
    val email: String,
    val phone: String? = null,
    val gymName: String? = null,
    val gymAddress: String? = null,
    val experience: Int? = 0,
    val specialization: String? = null,
    val status: String? = null,
    val profilePhoto: String? = null
)

data class TrainerProfileResponse(
    val profile: TrainerProfileDetail,
    val activeClients: Int,
    val settings: UserSettingsData,
    val appVersion: String? = "1.0.0",
    val connectedGoogle: Boolean? = false
)

data class UpdateTraineeSettingsRequest(
    val name: String? = null,
    val phone: String? = null,
    val notifications: NotificationSettings? = null,
    val fitnessGoal: String? = null,
    val activityLevel: String? = null,
    val dietType: String? = null,
    val budgetType: String? = null,
    val weight: Double? = null,
    val height: Double? = null,
    val age: Int? = null,
    val trainingMode: String? = null,
    val dailyCalories: Int? = null,
    val dailyProtein: Int? = null,
    val dailyWater: Int? = null,
    val dailySteps: Int? = null,
    val hasSeenProgressiveOverloadPopup: Boolean? = null
)

data class UpdateTrainerProfileRequest(
    val name: String? = null,
    val phone: String? = null,
    val gymName: String? = null,
    val gymAddress: String? = null,
    val experience: Int? = null,
    val specialization: String? = null,
    val notifications: NotificationSettings? = null
)

data class UpdateProfileRequest(
    val name: String? = null,
    val phone: String? = null,
    val trainingMode: String? = null,
    val fitnessGoal: String? = null,
    val gender: String? = null,
    val age: Int? = null,
    val height: Double? = null,
    val weight: Double? = null,
    val activityLevel: String? = null,
    val dietType: String? = null,
    val budgetType: String? = null,
    val experienceLevel: String? = null,
    val trainingDays: Int? = null,
    val equipmentType: String? = null,
    val injuries: String? = null,
    val dailyCalories: Int? = null,
    val dailyProtein: Int? = null,
    val dailyCarbs: Int? = null,
    val dailyFats: Int? = null,
    val dailyWater: Int? = null,
    val dailySteps: Int? = null,
    val hasSeenProgressiveOverloadPopup: Boolean? = null
)

data class CalorieLogRequest(
    val calories: Int,
    val protein: Int = 0,
    val carbs: Int = 0,
    val fats: Int = 0,
    val mealName: String? = null
)

data class WaterLogRequest(
    val amount: Int
)

data class WaterAmountRequest(
    val amount: Int = 250
)

data class WaterAchievement(
    val id: String,
    val label: String,
    val unlocked: Boolean = false
)

data class WaterTrackerData(
    val userId: String? = null,
    val currentWaterIntake: Int = 0,
    val dailyWaterGoal: Int = 3000,
    val date: String? = null,
    val goalMet: Boolean = false,
    val remainingMl: Int = 0,
    val completionPercent: Int = 0,
    val currentLiters: Float = 0f,
    val goalLiters: Float = 3f,
    val streak: Int = 0,
    val longestStreak: Int = 0,
    val achievements: List<WaterAchievement>? = emptyList(),
    val reminder: String? = null,
    val weight: Double? = null
)

data class WaterHistoryDay(
    val date: String,
    val intakeMl: Int,
    val goalMl: Int,
    val goalMet: Boolean,
    val liters: Float
)

data class WaterBestDay(
    val date: String,
    val intakeMl: Int,
    val liters: Float
)

data class WaterHistoryResponse(
    val days: Int,
    val history: List<WaterHistoryDay>,
    val averageIntakeMl: Int,
    val averageLiters: Float,
    val bestDay: WaterBestDay?,
    val dailyWaterGoal: Int
)

data class StepLogRequest(
    val steps: Int,
    val source: String? = "Manual",
    val stepGoal: Int? = null
)

data class DashboardStats(
    val consumedCalories: Int,
    val consumedProtein: Int,
    val consumedCarbs: Int,
    val consumedFats: Int,
    val consumedWater: Int,
    val steps: Int
)

data class AIRecommendation(
    val weekEnding: String,
    val summary: String,
    val suggestions: List<String>,
    val adjustments: AIAdjustments?
)

data class AIAdjustments(
    val calories: Int?,
    val protein: Int?,
    val intensity: String?
)

data class CreateTraineeRequest(
    val name: String,
    val email: String,
    val dob: String,
    val gender: String,
    val height: Double,
    val weight: Double,
    val goal: String,
    val expiryDays: Int,
    val authorizationCode: String
)

data class CreateTraineeResponse(
    val message: String,
    val trainee: Trainee,
    val code: String
)

data class Exercise(
    val name: String,
    val sets: Int,
    val reps: String,
    val rest: String
)

data class WorkoutPlan(
    val day: String,
    val exercises: List<Exercise>,
    val notes: String?
)

data class Macros(
    val protein: Int,
    val carbs: Int,
    val fat: Int
)

data class DietPlan(
    val day: String = "Monday",
    val bmr: Int,
    val tdee: Int,
    val targetCalories: Int,
    val macros: Macros,
    val supplements: List<Supplement>? = emptyList(),
    val mealPlan: List<Meal>? = emptyList(),
    val waterTarget: Int? = 3000,
    val notes: String? = null,
    val createdAt: String? = null
)

data class Meal(
    val type: String, // Breakfast, Morning Snack, etc.
    val foodName: String,
    val quantity: String,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fats: Int,
    var status: String = "Pending" // Completed, Skipped, Pending
)

data class Supplement(
    val name: String,
    val dosage: String,
    val timing: String
)

data class ProgressPhoto(
    val url: String,
    val type: String,
    val uploadedAt: String? = null
)

data class ProgressLog(
    val steps: Int,
    val waterIntake: Double,
    val caloriesBurned: Int,
    val weight: Double,
    val date: String? = null,
    val photos: List<ProgressPhoto>? = emptyList()
)

data class Recipe(
    val _id: String,
    val name: String,
    val type: String,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fats: Int,
    val ingredients: List<String>,
    val steps: List<String>,
    val prepTime: String,
    val imageUrl: String? = null
)

data class TraineeDashboardResponse(
    val workout: List<WorkoutPlan>?,
    val diet: DietPlan?,
    val progress: ProgressLog?,
    val trainee: Trainee,
    val stats: DashboardStats? = null,
    val waterTracker: WaterTrackerData? = null,
    val aiRecommendation: AIRecommendation? = null
)

data class UpdateWorkoutRequest(
    val traineeId: String,
    val workoutPlan: List<WorkoutPlan>
)

data class UpdateDietRequest(
    val traineeId: String,
    val dietPlan: DietPlan
)

data class UpdateSelfDietRequest(
    val day: String,
    val dietPlan: DietPlan
)

// ================= SLEEP TRACKING =================

data class SleepLogRequest(
    val hours: Double,
    val date: String? = null
)

data class SleepLog(
    val _id: String? = null,
    val date: String,
    val hours: Double,
    val message: String,
    val status: String,
    val color: String,
    val icon: String
)

data class SleepAnalytics(
    val average: Double,
    val streak: Int,
    val bestDay: String? = null,
    val worstDay: String? = null,
    val recent: SleepLog? = null
)

// ================= DYNAMIC NUTRITION ENGINE =================

data class DynamicNutritionMeal(
    val foodName: String,
    val quantity: String,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fats: Int,
    val status: String = "Pending"
)

data class DynamicNutritionPlan(
    val _id: String? = null,
    val userId: String? = null,
    val age: Int? = null,
    val gender: String? = null,
    val height: Double? = null,
    val weight: Double? = null,
    val activityLevel: String? = null,
    val fitnessGoal: String? = null,
    val dietType: String? = null,
    val budgetType: String? = null,
    val dailyCalories: Int? = null,
    val proteinTarget: Int? = null,
    val carbTarget: Int? = null,
    val fatTarget: Int? = null,
    val waterTarget: Double? = null,
    val stepGoal: Int? = null,
    val mealPlan: Map<String, DynamicNutritionMeal>? = null,
    val supplements: List<String>? = emptyList(),
    val lastUpdated: String? = null
)

data class NutritionDailyIntake(
    val consumedCalories: Int = 0,
    val consumedProtein: Int = 0,
    val consumedCarbs: Int = 0,
    val consumedFats: Int = 0
)

data class NutritionDashboardResponse(
    val trainingMode: String? = null,
    val isOnboarded: Boolean? = true,
    val message: String? = null,
    val plan: DynamicNutritionPlan? = null,
    val nutritionScore: Int? = 0,
    val adjustmentLogged: Boolean? = false,
    val dailyIntake: NutritionDailyIntake? = null
)

data class UpdateMealStatusRequest(
    val mealName: String,
    val status: String
)

data class NutritionMealStatusResponse(
    val message: String? = null,
    val plan: DynamicNutritionPlan? = null,
    val nutritionScore: Int? = 0,
    val dailyIntake: NutritionDailyIntake? = null
)

data class NutritionWeeklyAdjustResponse(
    val message: String? = null,
    val plan: DynamicNutritionPlan? = null,
    val adjusted: Boolean? = false
)

data class ComparisonResponse(
    val photo1: ComparisonPhoto?,
    val photo2: ComparisonPhoto?
)

data class ComparisonPhoto(
    val url: String,
    val date: String
)

data class Trainer(
    val _id: String,
    val name: String,
    val email: String,
    val phone: String,
    val gymName: String,
    val gymAddress: String,
    val experience: Int,
    val status: String,
    val govtIdUrl: String?
)

data class VerifyTrainerRequest(
    val status: String
)

// ================= DYNAMIC WORKOUT ENGINE =================

data class WorkoutDashboardResponse(
    val trainingMode: String? = null,
    val message: String? = null,
    val isOnboarded: Boolean = false,
    val plan: DynamicWorkoutPlan? = null,
    val todayStats: TodayWorkoutStats? = null,
    val analytics: WorkoutAnalytics? = null,
    val cardio: CardioRecommendations? = null
)

data class DynamicWorkoutPlan(
    val _id: String? = null,
    val goal: String? = null,
    val experienceLevel: String? = null,
    val trainingDays: Int? = null,
    val equipmentType: String? = null,
    val weeklyWorkoutPlan: Map<String, WorkoutDayPlan>? = null,
    val workoutAnalytics: WorkoutAnalytics? = null,
    val cardioRecommendations: CardioRecommendations? = null
)

data class WorkoutDayPlan(
    val dayName: String = "",
    val workoutType: String = "",
    val muscleGroup: String? = null,
    val exercises: List<DynamicExercise>? = emptyList(),
    val completed: Boolean = false,
    val estimatedDuration: Int = 0,
    val durationMinutes: Int = 0,
    val caloriesBurned: Int = 0
)

data class DynamicExercise(
    val exerciseName: String,
    val sets: Int,
    val reps: String,
    val restTime: String,
    val muscleGroup: String,
    val exerciseType: String,
    val instructions: String? = "",
    val weight: Double = 0.0,
    val completed: Boolean = false
)

data class TodayWorkoutStats(
    val dayName: String? = null,
    val workoutType: String? = null,
    val muscleGroup: String? = null,
    val exercisesCount: Int = 0,
    val completedExercises: Int = 0,
    val completionPercentage: Int = 0,
    val estimatedDuration: Int = 0
)

data class WorkoutAnalytics(
    val totalWorkouts: Int = 0,
    val completedWorkouts: Int = 0,
    val workoutAdherence: Int = 0,
    val missedWorkouts: Int = 0,
    val totalVolume: Int = 0,
    val bestWorkoutDay: String? = null
)

data class CardioRecommendations(
    val stepGoal: Int = 10000,
    val cardioType: String = "",
    val description: String = ""
)

data class LogWorkoutSessionRequest(
    val dayName: String,
    val duration: Int,
    val caloriesBurned: Int? = null,
    val exercisesLogged: List<ExerciseLogEntry>
)

data class ExerciseLogEntry(
    val exerciseName: String,
    val sets: List<SetLogEntry>
)

data class SetLogEntry(
    val repsCompleted: Int,
    val weightUsed: Double
)

data class LogWorkoutSessionResponse(
    val message: String? = null,
    val plan: DynamicWorkoutPlan? = null,
    val volumeLogged: Int = 0
)
