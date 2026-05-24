package com.example.lgfitness.network

data class AuthResponse(
    val _id: String,
    val name: String,
    val email: String?,
    val role: String,
    val token: String,
    val status: String?
)

data class TraineeLoginRequest(
    val email: String,
    val password: String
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

data class ApiError(
    val message: String
)

data class Trainee(
    val _id: String,
    val name: String,
    val email: String? = null,
    val dob: String?,
    val gender: String?,
    val height: Double?,
    val weight: Double?,
    val goal: String?,
    val authorizationCode: String?,
    val status: String? = "Pending",
    val isActive: Boolean
)

data class CreateTraineeRequest(
    val name: String,
    val dob: String,
    val gender: String,
    val height: Double,
    val weight: Double,
    val goal: String,
    val expiryDays: Int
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
    val bmr: Int,
    val tdee: Int,
    val targetCalories: Int,
    val macros: Macros,
    val supplements: List<Supplement>? = emptyList()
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

data class TraineeDashboardResponse(
    val workout: List<WorkoutPlan>?,
    val diet: DietPlan?,
    val progress: ProgressLog?,
    val trainee: Trainee
)

data class UpdateWorkoutRequest(
    val traineeId: String,
    val workoutPlan: List<WorkoutPlan>
)

data class UpdateDietRequest(
    val traineeId: String,
    val dietPlan: DietPlan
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
