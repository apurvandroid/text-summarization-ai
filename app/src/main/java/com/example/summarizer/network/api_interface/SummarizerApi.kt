package com.example.summarizer.network.api_interface

import retrofit2.http.Body
import retrofit2.http.POST

// Summarize endpoint
data class SummarizerRequest(
    val text: String,
    val max_length: Int = 100
)

data class SummarizerResponse(
    val summary: String
)

// Feedback endpoint
data class FeedbackRequest(
    val text: String,
    val model_summary: String,
    val user_summary: String? = null,
    val rating: Int? = null
)

data class FeedbackResponse(
    val status: String,
    val message: String?
)

interface SummarizerApi {

    @POST("/summarize")
    suspend fun summarizeText(@Body request: SummarizerRequest): SummarizerResponse

    @POST("/feedback")
    suspend fun sendFeedback(@Body feedback: FeedbackRequest): FeedbackResponse
}
