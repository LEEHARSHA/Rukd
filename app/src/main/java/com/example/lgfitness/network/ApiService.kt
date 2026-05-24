package com.example.lgfitness.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

interface ApiService {
    @POST("api/auth/trainer/register")
    suspend fun registerTrainer(@Body request: RegisterTrainerRequest): Response<AuthResponse>

    @POST("api/auth/trainer/login")
    suspend fun loginTrainer(@Body request: TrainerLoginRequest): Response<AuthResponse>

    @POST("api/auth/trainee/login")
    suspend fun loginTrainee(@Body request: TraineeLoginRequest): Response<AuthResponse>

    @POST("api/auth/trainee/register")
    suspend fun registerTrainee(@Body request: RegisterTraineeRequest): Response<AuthResponse>

    @POST("api/trainer/activate-trainee/{id}")
    suspend fun activateTrainee(
        @Header("Authorization") token: String,
        @Path("id") id: String,
        @Body request: ActivateTraineeRequest
    ): Response<Unit>

    @GET("api/trainer/trainees")
    suspend fun getTrainees(@Header("Authorization") token: String): Response<List<Trainee>>

    @POST("api/trainer/trainees")
    suspend fun createTrainee(
        @Header("Authorization") token: String,
        @Body request: CreateTraineeRequest
    ): Response<CreateTraineeResponse>

    @GET("api/trainee/dashboard")
    suspend fun getTraineeDashboard(@Header("Authorization") token: String): Response<TraineeDashboardResponse>

    @POST("api/trainer/workout")
    suspend fun updateWorkout(
        @Header("Authorization") token: String,
        @Body request: UpdateWorkoutRequest
    ): Response<Unit>

    @POST("api/trainer/diet")
    suspend fun updateDiet(
        @Header("Authorization") token: String,
        @Body request: UpdateDietRequest
    ): Response<Unit>

    @POST("api/trainee/progress")
    suspend fun logProgress(
        @Header("Authorization") token: String,
        @Body request: ProgressLog
    ): Response<Unit>

    @GET("api/trainer/trainee-progress/{traineeId}")
    suspend fun getTraineeProgress(
        @Header("Authorization") token: String,
        @Path("traineeId") traineeId: String
    ): Response<List<ProgressLog>>

    @GET("api/trainer/trainee-comparison/{traineeId}")
    suspend fun getTraineeComparison(
        @Header("Authorization") token: String,
        @Path("traineeId") traineeId: String,
        @retrofit2.http.Query("month1") month1: Int,
        @retrofit2.http.Query("year1") year1: Int,
        @retrofit2.http.Query("month2") month2: Int,
        @retrofit2.http.Query("year2") year2: Int,
        @retrofit2.http.Query("type") type: String
    ): Response<ComparisonResponse>

    @GET("api/admin/trainers/pending")
    suspend fun getPendingTrainers(@Header("Authorization") token: String): Response<List<Trainer>>

    @retrofit2.http.PATCH("api/admin/trainers/{id}/verify")
    suspend fun verifyTrainer(
        @Header("Authorization") token: String,
        @Path("id") id: String,
        @Body status: VerifyTrainerRequest
    ): Response<Unit>

    @retrofit2.http.Multipart
    @POST("api/trainee/upload-photo")
    suspend fun uploadProgressPhoto(
        @Header("Authorization") token: String,
        @retrofit2.http.Part photo: okhttp3.MultipartBody.Part,
        @retrofit2.http.Part("type") type: okhttp3.RequestBody
    ): Response<Unit>

    @retrofit2.http.Multipart
    @POST("api/auth/trainer/upload-id")
    suspend fun uploadTrainerId(
        @Header("Authorization") token: String,
        @retrofit2.http.Part govtId: okhttp3.MultipartBody.Part
    ): Response<Unit>
}
