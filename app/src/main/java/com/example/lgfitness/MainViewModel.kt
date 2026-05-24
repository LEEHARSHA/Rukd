package com.example.lgfitness

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lgfitness.network.AuthResponse
import com.example.lgfitness.network.CreateTraineeRequest
import com.example.lgfitness.network.RetrofitClient
import com.example.lgfitness.network.Trainee
import com.example.lgfitness.network.TraineeDashboardResponse
import com.example.lgfitness.network.TraineeLoginRequest
import com.example.lgfitness.network.TrainerLoginRequest
import com.example.lgfitness.network.UpdateDietRequest
import com.example.lgfitness.network.UpdateWorkoutRequest
import com.example.lgfitness.network.WorkoutPlan
import com.example.lgfitness.network.DietPlan
import com.example.lgfitness.network.ProgressLog
import com.example.lgfitness.network.RegisterTrainerRequest
import com.example.lgfitness.network.RegisterTraineeRequest
import com.example.lgfitness.network.ActivateTraineeRequest
import com.example.lgfitness.network.ComparisonResponse
import com.example.lgfitness.network.Trainer
import com.example.lgfitness.network.VerifyTrainerRequest
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

class MainViewModel : ViewModel() {
    var isLoading by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)
    var authResponse by mutableStateOf<AuthResponse?>(null)

    var trainees by mutableStateOf<List<Trainee>>(emptyList())
    var lastGeneratedCode by mutableStateOf<String?>(null)
    var traineeDashboard by mutableStateOf<TraineeDashboardResponse?>(null)
    var traineeProgressLogs by mutableStateOf<List<ProgressLog>>(emptyList())
    var pendingTrainers by mutableStateOf<List<Trainer>>(emptyList())
    var comparisonResult by mutableStateOf<ComparisonResponse?>(null)

    fun loginTrainer(request: TrainerLoginRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val response = RetrofitClient.instance.loginTrainer(request)
                if (response.isSuccessful) {
                    authResponse = response.body()
                    onSuccess()
                } else {
                    errorMessage = "Login failed: ${response.code()}"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Network error"
            } finally {
                isLoading = false
            }
        }
    }

    fun registerTrainer(request: RegisterTrainerRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val response = RetrofitClient.instance.registerTrainer(request)
                if (response.isSuccessful) {
                    authResponse = response.body()
                    onSuccess()
                } else {
                    errorMessage = "Registration failed: ${response.code()}"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Network error"
            } finally {
                isLoading = false
            }
        }
    }

    fun loginTrainee(request: TraineeLoginRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val response = RetrofitClient.instance.loginTrainee(request)
                if (response.isSuccessful) {
                    authResponse = response.body()
                    onSuccess()
                } else {
                    val errorBody = response.errorBody()?.string()
                    errorMessage = if (errorBody?.contains("Pending") == true) "Account pending activation by coach" else "Invalid credentials"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Network error"
            } finally {
                isLoading = false
            }
        }
    }

    fun registerTrainee(request: RegisterTraineeRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val response = RetrofitClient.instance.registerTrainee(request)
                if (response.isSuccessful) {
                    onSuccess()
                } else {
                    errorMessage = "Registration failed: ${response.code()}"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage ?: "Network error"
            } finally {
                isLoading = false
            }
        }
    }

    fun activateTrainee(traineeId: String, password: String, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.activateTrainee("Bearer $token", traineeId, ActivateTraineeRequest(password))
                if (response.isSuccessful) {
                    fetchTrainees()
                    onSuccess()
                } else {
                    errorMessage = "Failed to activate trainee"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage
            } finally {
                isLoading = false
            }
        }
    }

    fun fetchTraineeDashboard() {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.getTraineeDashboard("Bearer $token")
                if (response.isSuccessful) {
                    traineeDashboard = response.body()
                } else {
                    errorMessage = "Failed to load dashboard"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage
            } finally {
                isLoading = false
            }
        }
    }

    fun fetchTrainees() {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.getTrainees("Bearer $token")
                if (response.isSuccessful) {
                    trainees = response.body() ?: emptyList()
                } else {
                    errorMessage = "Failed to fetch trainees"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage
            } finally {
                isLoading = false
            }
        }
    }

    fun addTrainee(request: CreateTraineeRequest, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.createTrainee("Bearer $token", request)
                if (response.isSuccessful) {
                    lastGeneratedCode = response.body()?.code
                    fetchTrainees() // Refresh list
                    onSuccess()
                } else {
                    errorMessage = "Failed to create trainee"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage
            } finally {
                isLoading = false
            }
        }
    }

    fun updateWorkout(traineeId: String, workoutPlan: List<WorkoutPlan>, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.updateWorkout("Bearer $token", UpdateWorkoutRequest(traineeId, workoutPlan))
                if (response.isSuccessful) {
                    onSuccess()
                } else {
                    errorMessage = "Failed to update workout plan"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage
            } finally {
                isLoading = false
            }
        }
    }

    fun updateDiet(traineeId: String, dietPlan: DietPlan, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.updateDiet("Bearer $token", UpdateDietRequest(traineeId, dietPlan))
                if (response.isSuccessful) {
                    onSuccess()
                } else {
                    errorMessage = "Failed to update diet plan"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage
            } finally {
                isLoading = false
            }
        }
    }

    fun logProgress(progress: ProgressLog, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.logProgress("Bearer $token", progress)
                if (response.isSuccessful) {
                    fetchTraineeDashboard() // Refresh
                    onSuccess()
                } else {
                    errorMessage = "Failed to log progress"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage
            } finally {
                isLoading = false
            }
        }
    }

    fun fetchTraineeProgress(traineeId: String) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.getTraineeProgress("Bearer $token", traineeId)
                if (response.isSuccessful) {
                    traineeProgressLogs = response.body() ?: emptyList()
                } else {
                    errorMessage = "Failed to fetch progress logs"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage
            } finally {
                isLoading = false
            }
        }
    }

    fun uploadProgressPhoto(file: File, type: String, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
                val body = MultipartBody.Part.createFormData("photo", file.name, requestFile)
                val typeBody = type.toRequestBody("text/plain".toMediaTypeOrNull())

                val response = RetrofitClient.instance.uploadProgressPhoto("Bearer $token", body, typeBody)
                if (response.isSuccessful) {
                    fetchTraineeDashboard()
                    onSuccess()
                } else {
                    errorMessage = "Failed to upload photo"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage
            } finally {
                isLoading = false
            }
        }
    }

    fun uploadTrainerId(file: File, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
                val body = MultipartBody.Part.createFormData("govtId", file.name, requestFile)

                val response = RetrofitClient.instance.uploadTrainerId("Bearer $token", body)
                if (response.isSuccessful) {
                    authResponse = authResponse?.copy(status = "Pending") // Ensure local state reflects "uploaded"
                    onSuccess()
                } else {
                    errorMessage = "Failed to upload ID"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage
            } finally {
                isLoading = false
            }
        }
    }

    fun fetchPendingTrainers() {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.getPendingTrainers("Bearer $token")
                if (response.isSuccessful) {
                    pendingTrainers = response.body() ?: emptyList()
                } else {
                    errorMessage = "Failed to fetch pending trainers"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage
            } finally {
                isLoading = false
            }
        }
    }

    fun verifyTrainer(trainerId: String, status: String, onSuccess: () -> Unit) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.verifyTrainer("Bearer $token", trainerId, VerifyTrainerRequest(status))
                if (response.isSuccessful) {
                    fetchPendingTrainers()
                    onSuccess()
                } else {
                    errorMessage = "Failed to verify trainer"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage
            } finally {
                isLoading = false
            }
        }
    }

    fun fetchComparison(traineeId: String, month1: Int, year1: Int, month2: Int, year2: Int, type: String) {
        val token = authResponse?.token ?: return
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.instance.getTraineeComparison("Bearer $token", traineeId, month1, year1, month2, year2, type)
                if (response.isSuccessful) {
                    comparisonResult = response.body()
                } else {
                    errorMessage = "Failed to fetch comparison"
                }
            } catch (e: Exception) {
                errorMessage = e.localizedMessage
            } finally {
                isLoading = false
            }
        }
    }
}
