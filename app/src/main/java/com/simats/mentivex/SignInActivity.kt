package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class SignInActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_in)

        ProgressManager.init(this)

        val btnLogin = findViewById<AppCompatButton>(R.id.btnLogin)
        val tvSignUp = findViewById<TextView>(R.id.tvSignUp)
        val tvForgotPassword = findViewById<TextView>(R.id.tvForgotPassword)

        btnLogin.setOnClickListener {
            val email = findViewById<android.widget.EditText>(R.id.etEmail).text.toString().trim().lowercase()
            val password = findViewById<android.widget.EditText>(R.id.etPassword).text.toString().trim()

            if (email.isNotEmpty() && password.isNotEmpty()) {
                ProgressManager.showProgress(this, "Signing In...")
                
                val request = LoginRequest(email, password)
                RetrofitClient.instance.login(request).enqueue(object : retrofit2.Callback<LoginResponse> {
                    override fun onResponse(call: retrofit2.Call<LoginResponse>, response: retrofit2.Response<LoginResponse>) {
                        ProgressManager.dismissProgress()
                        if (response.isSuccessful && response.body()?.error == null) {
                            val name = response.body()?.user?.name ?: "User"
                            val userEmail = response.body()?.user?.email ?: email
                            val role = response.body()?.user?.role
                            val mentorJobRole = response.body()?.user?.mentor_job_role
                            val mentorExperience = response.body()?.user?.mentor_experience
                            val mentorTargetMentees = response.body()?.user?.mentor_target_mentees
                                val profilePhoto = response.body()?.user?.profile_photo
                                val notificationsEnabled = response.body()?.user?.notifications_enabled ?: true
                                val answers = response.body()?.user?.answers
                                val roadmapGoal = response.body()?.user?.roadmap_goal
                                val roadmapInterest = response.body()?.user?.roadmap_interest
                                
                                val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
                                with(sharedPref.edit()) {
                                    putString("user_name", name)
                                    putString("user_email", userEmail)
                                    if (role != null) {
                                        putString("user_role", role)
                                        // Restore user_type for recommendation indexing
                                        val userType = when (role.lowercase().trim()) {
                                            "12th_graduate" -> "12th"
                                            "ug_graduate" -> "ug"
                                            "startup", "business" -> "business"
                                            else -> role.lowercase().trim()
                                        }
                                        putString("user_type", userType)
                                    }
                                    putString("mentor_job_role", mentorJobRole ?: "")
                                    putString("mentor_experience", mentorExperience ?: "")
                                    putString("mentor_target_mentees", mentorTargetMentees ?: "")
                                    
                                    // Make sure we clear any old photo explicitly if this user doesn't have one
                                    if (profilePhoto != null) {
                                        putString("profile_photo", profilePhoto)
                                    } else {
                                        remove("profile_photo")
                                    }

                                    putBoolean("notifications_enabled", notificationsEnabled)
                                    
                                    if (answers != null) {
                                        // Clean answers to remove literal "null" values from the database
                                        val cleanAnswers = answers.filter { it != null && it != "null" }
                                        putString("user_answers_str", cleanAnswers.joinToString("|"))
                                    }
                                    
                                    if (roadmapGoal != null) putString("roadmap_goal", roadmapGoal)
                                    if (roadmapInterest != null) putString("roadmap_interest", roadmapInterest)
                                    apply()
                                }
                            
                            val intent = Intent(this@SignInActivity, SubscriptionActivity::class.java)
                            intent.putExtra("from_screen", "signin")
                            intent.putExtra("role", role)
                            startActivity(intent)
                            finish()
                        } else {
                            // Handle API Error (including 400/401/500)
                            val errorBody = response.errorBody()?.string()
                            val code = response.code()
                            val errorMsg = try {
                                // Try to extract "error" field from JSON if possible
                                val json = org.json.JSONObject(errorBody ?: "")
                                json.optString("error", "Error $code")
                            } catch (e: Exception) {
                                "Error $code: Login failed"
                            }
                            
                            android.widget.Toast.makeText(this@SignInActivity, errorMsg, android.widget.Toast.LENGTH_LONG).show()
                        }
                    }

                    override fun onFailure(call: retrofit2.Call<LoginResponse>, t: Throwable) {
                        ProgressManager.dismissProgress()
                        android.widget.Toast.makeText(this@SignInActivity, "Network Error: ${t.message}", android.widget.Toast.LENGTH_SHORT).show()
                    }
                })
            } else {
                 android.widget.Toast.makeText(this, "Please enter email and password", android.widget.Toast.LENGTH_SHORT).show()
            }
        }

        tvSignUp.setOnClickListener {
            val intent = Intent(this, SignUpActivity::class.java)
            startActivity(intent)
            finish()
        }

        tvForgotPassword.setOnClickListener {
            val intent = Intent(this, ForgotPasswordActivity::class.java)
            startActivity(intent)
        }
    }



}
