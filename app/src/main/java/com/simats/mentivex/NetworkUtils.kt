package com.simats.mentivex



// Data Models
data class SignupRequest(
    val name: String,
    val email: String,
    val password: String
)

data class SignupResponse(
    val message: String,
    val error: String?
)

data class ForgotPasswordRequest(
    val email: String
)

data class VerifyOtpRequest(
    val email: String,
    val otp: String
)

data class UpdateRoleRequest(
    val email: String,
    val role: String
)

data class RoleUpdateResponse(
    val message: String,
    val status: String?,
    val error: String?
)

data class GenericResponse(
    val message: String,
    val status: String?,
    val error: String?
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginResponse(
    val message: String,
    val status: String?,
    val user: UserData?,
    val error: String?
)

data class UserData(
    val id: Int?,
    val name: String,
    val email: String,
    val role: String?,
    val mentor_job_role: String?,
    val mentor_experience: String?,
    val mentor_target_mentees: String?,
    val profile_photo: String?,
    val notifications_enabled: Boolean?,
    val answers: List<String>?,
    val roadmap_goal: String?,
    val roadmap_interest: String?
)

data class QuestionnaireRequest(
    val email: String,
    val answers: List<String>,
    val questions: List<String>? = null
)

data class UpdateProfileRequest(
    val email: String,
    val name: String,
    val new_email: String,
    val profile_photo: String?
)

data class UpdatePasswordRequest(
    val email: String,
    val new_password: String
)

data class ReminderRequest(
    val email: String,
    val time: String,
    val date: String,
    val message: String
)

data class ReminderData(
    val id: Int,
    val mentor_email: String,
    val reminder_time: String,
    val reminder_date: String,
    val message: String,
    val created_at: String?
)

data class GetRemindersResponse(
    val status: String?,
    val reminders: List<ReminderData>?
)

data class DeleteReminderRequest(
    val id: Int
)

// API Interface
// Retrofit Client and API Interface moved to RetrofitClient.kt
