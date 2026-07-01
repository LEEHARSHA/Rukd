package com.example.lgfitness.network

import retrofit2.Response

class TraineeRepository {

    suspend fun resetTraineePassword(token: String, traineeId: String, newPassword: String): Response<SimpleResponse> {
        android.util.Log.d("RUKD_LOG", "Repository: resetTraineePassword called for traineeId=$traineeId")
        android.util.Log.d("RUKD_LOG", "Retrofit: Sending API request to api/coach/trainee/reset-password")
        val response = RetrofitClient.instance.resetTraineePassword(
            "Bearer $token",
            ResetPasswordRequest(traineeId, newPassword)
        )
        android.util.Log.d("RUKD_LOG", "Retrofit: Received response with code=${response.code()}")
        return response
    }

    suspend fun deleteTrainee(token: String, traineeId: String): Response<SimpleResponse> {
        android.util.Log.d("RUKD_LOG", "Repository: deleteTrainee called for traineeId=$traineeId")
        android.util.Log.d("RUKD_LOG", "Retrofit: Sending API request to api/coach/trainee/$traineeId")
        val response = RetrofitClient.instance.deleteTrainee("Bearer $token", traineeId)
        android.util.Log.d("RUKD_LOG", "Retrofit: Received response with code=${response.code()}")
        return response
    }
}
