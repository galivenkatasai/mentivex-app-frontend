package com.simats.mentivex

import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Headers
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

// API Interface
interface MentivexApi {
    @POST("signup")
    fun signup(@Body request: SignupRequest): Call<SignupResponse>

    @POST("signin")
    fun login(@Body request: LoginRequest): Call<LoginResponse>

    @POST("forgot-password")
    fun forgotPassword(@Body request: ForgotPasswordRequest): Call<GenericResponse>

    @POST("verify-otp")
    fun verifyOtp(@Body request: VerifyOtpRequest): Call<GenericResponse>

    @POST("update-role")
    fun updateRole(@Body request: UpdateRoleRequest): Call<RoleUpdateResponse>

    @POST("update-profile")
    fun updateProfile(@Body request: UpdateProfileRequest): Call<GenericResponse>

    @POST("update-password")
    fun updatePassword(@Body request: UpdatePasswordRequest): Call<GenericResponse>

    @POST("submit-12th")
    fun submitTwelfth(@Body request: QuestionnaireRequest): Call<GenericResponse>

    @POST("submit-ug")
    fun submitUG(@Body request: QuestionnaireRequest): Call<GenericResponse>

    @POST("submit-startup")
    fun submitStartup(@Body request: QuestionnaireRequest): Call<GenericResponse>

    @POST("submit-mentor")
    fun submitMentor(@Body request: QuestionnaireRequest): Call<GenericResponse>

    @GET("get-roadmap")
    fun getRoadmap(@Query("email") email: String): Call<RoadmapApiResponse>

    @POST("generate-roadmap")
    fun generateRoadmap(@Body request: GenerateRoadmapRequest): Call<RoadmapApiResponse>

    @POST("update-roadmap-progress")
    fun updateRoadmapProgress(@Body request: UpdateRoadmapRequest): Call<GenericResponse>

    @GET("get-notifications")
    fun getNotifications(@Query("email") email: String): Call<NotificationResponse>

    @GET("get-mentors")
    fun getMentors(
        @Query("student_email") studentEmail: String?,
        @Query("q") query: String? = null
    ): Call<MentorsResponse>

    // --- Mentorship Requests & Chat APIs ---
    
    @POST("send-request")
    fun sendRequest(@Body request: SendMentorRequest): Call<GenericResponse>

    @GET("get-student-request")
    fun getStudentRequest(@Query("student_email") studentEmail: String, @Query("mentor_email") mentorEmail: String): Call<GetSingleRequestResponse>

    @GET("get-requests")
    fun getRequests(@Query("email") email: String, @Query("role") role: String): Call<GetRequestsResponse>

    @POST("update-request")
    fun updateRequest(@Body request: UpdateMentorRequest): Call<GenericResponse>

    @POST("send-message")
    fun sendMessage(@Body request: SendMessageRequest): Call<GenericResponse>

    @POST("upload-file")
    @retrofit2.http.Multipart
    fun uploadFile(@retrofit2.http.Part file: okhttp3.MultipartBody.Part): Call<UploadFileResponse>

    @GET("get-messages")
    fun getMessages(
        @Query("request_id") requestId: Int,
        @Query("user_email") userEmail: String
    ): Call<GetMessagesResponse>

    @POST("add-reminder")
    fun addReminder(@Body request: ReminderRequest): Call<GenericResponse>

    @GET("get-reminders")
    fun getReminders(@Query("email") email: String): Call<GetRemindersResponse>

    @POST("delete-reminder")
    fun deleteReminder(@Body request: DeleteReminderRequest): Call<GenericResponse>

    @POST("end-chat")
    fun endChat(@Body request: EndChatRequest): Call<GenericResponse>

    @POST("delete-message")
    fun deleteMessage(@Body request: DeleteMessageRequest): Call<GenericResponse>

    @POST("update-notifications")
    fun updateNotifications(@Body request: UpdateNotificationsRequest): Call<GenericResponse>

    // --- Video Calling APIs ---
    @POST("start-call")
    fun startCall(@Body request: StartCallRequest): Call<StartCallResponse>

    @Headers("Cache-Control: no-cache")
    @GET("check-incoming-call")
    fun checkIncomingCall(@Query("email") email: String): Call<CheckIncomingCallResponse>

    @POST("update-call-status")
    fun updateCallStatus(@Body request: UpdateCallStatusRequest): Call<GenericResponse>

    @POST("submit-feedback")
    fun submitFeedback(@Body request: SubmitFeedbackRequest): Call<GenericResponse>

    @GET("get-mentor-reviews")
    fun getMentorReviews(@Query("email") email: String): Call<GetMentorReviewsResponse>
}

// ------ CHAT & REQUEST MODELS ------

// Models for Sending Request
data class SendMentorRequest(val student_email: String, val mentor_email: String)

// Model for Roadmap Generation
data class GenerateRoadmapRequest(val email: String)

// Models for Terminating Chat
data class EndChatRequest(val request_id: Int)

data class DeleteMessageRequest(val message_id: Int, val user_email: String)

// Models for Updating Request (Accept/Decline)
data class UpdateMentorRequest(val request_id: Int, val status: String)

// Model for a Single Mentorship Request Record
data class MentorshipRequest(
    val id: Int,
    val student_email: String,
    val mentor_email: String,
    val status: String,
    val created_at: String?,
    // Extra fields fetched by JOIN
    val student_name: String?,
    val mentor_name: String?,
    val student_goal: String?,
    val student_domain: String?,
    val student_role: String?,
    val unread_count: Int?,
    val student_photo: String?,
    val mentor_photo: String?,
    val mentor_job_role: String?,
    val mentor_experience: String?,
    val mentor_expertise: String?,
    val mentor_bio: String?
)

data class GetSingleRequestResponse(
    val status: String?,
    val error: String?,
    val request: MentorshipRequest?
)

data class GetRequestsResponse(
    val status: String?,
    val error: String?,
    val requests: List<MentorshipRequest>?
)

// Models for Chat Messages
data class SendMessageRequest(
    val request_id: Int,
    val sender_email: String,
    val receiver_email: String,
    val message: String,
    val msg_type: String = "text",
    val file_name: String? = null,
    val file_path: String? = null
)

data class UploadFileResponse(
    val status: String?,
    val error: String?,
    val filename: String?
)

data class UpdateNotificationsRequest(val email: String, val enabled: Boolean)

data class ChatMessageData(
    val id: Int = 0,
    val request_id: Int = 0,
    val sender_email: String = "",
    val receiver_email: String = "",
    val message: String = "",
    val created_at: String? = null,
    val msg_type: String? = "text",
    val file_name: String? = null,
    val file_path: String? = null
)

data class GetMessagesResponse(
    val status: String?,
    val error: String?,
    val messages: List<ChatMessageData>?
)

// Models for Video Calling
data class StartCallRequest(val caller_email: String, val receiver_email: String)

data class StartCallResponse(
    val status: String?,
    val error: String?,
    val room_name: String?
)

data class CheckIncomingCallResponse(
    val incoming: Boolean,
    val error: String?,
    val room_name: String?,
    val caller_email: String?,
    val caller_name: String?,
    val caller_photo: String?,
    val call_id: Int?
)

data class UpdateCallStatusRequest(val room_name: String, val status: String)

data class SubmitFeedbackRequest(
    val rater_email: String,
    val ratee_email: String,
    val rating: Float,
    val feedback: String
)

data class MentorReview(
    val rating: Float,
    val feedback: String,
    val rater_name: String
)

data class GetMentorReviewsResponse(
    val status: String?,
    val error: String?,
    val reviews: List<MentorReview>?
)

// Retrofit Client
object RetrofitClient {
    // Current server IP for Wi-Fi testing. 
    // Ensure phone and PC are on the same network.
    const val BASE_URL = "http://10.136.10.173:5000/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val instance: MentivexApi by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        retrofit.create(MentivexApi::class.java)
    }
}
