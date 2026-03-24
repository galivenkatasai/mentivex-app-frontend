package com.simats.mentivex

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ProfileActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        setupUI()
        setupNavigation()

        // Handle system back button to explicitly return Home
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                navigateToHome()
            }
        })
        loadUserData()
    }

    private fun navigateToHome() {
        val intent = Intent(this, HomeActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        startActivity(intent)
        finish()
    }

    override fun onResume() {
        super.onResume()
        loadUserData()
    }

    private fun setupUI() {
        // Edit Profile
        findViewById<ImageView>(R.id.imgEditProfile).setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }

        // Settings Menu
        val switchNotifications = findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchNotifications)
        val sharedPref = getSharedPreferences("mentivex_user_prefs", MODE_PRIVATE)
        val userEmail = sharedPref.getString("user_email", "") ?: ""
        
        // Load notification state from both possible prefs to stay sync'd
        val globalPref = getSharedPreferences("mentivex_prefs", MODE_PRIVATE)
        val isEnabled = sharedPref.getBoolean("notifications_enabled", true) && globalPref.getBoolean("notifications_enabled", true)
        switchNotifications?.isChecked = isEnabled
        
        findViewById<View>(R.id.btnNotifications).setOnClickListener {
            // Navigate to Reminders
            startActivity(Intent(this, ReminderActivity::class.java))
        }
        
        switchNotifications?.setOnCheckedChangeListener { _, isChecked ->
            // Update Local
            sharedPref.edit().putBoolean("notifications_enabled", isChecked).apply()
            
            // Sync with Global Prefs (used by HomeActivity daily reminders)
            val globalPref = getSharedPreferences("mentivex_prefs", MODE_PRIVATE)
            globalPref.edit().putBoolean("notifications_enabled", isChecked).apply()
            
            // Sync with Backend
            val req = UpdateNotificationsRequest(userEmail, isChecked)
            RetrofitClient.instance.updateNotifications(req).enqueue(object : Callback<GenericResponse> {
                override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                    if (response.isSuccessful) {
                        val msg = if (isChecked) "Notifications enabled" else "Notifications disabled"
                        Toast.makeText(this@ProfileActivity, msg, Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                    Toast.makeText(this@ProfileActivity, "Failed to sync notification settings", Toast.LENGTH_SHORT).show()
                }
            })
        }

        findViewById<View>(R.id.menuSupportHelp).setOnClickListener {
            startActivity(Intent(this, SupportHelpActivity::class.java))
        }

        findViewById<View>(R.id.menuPrivacyPolicy).setOnClickListener {
            startActivity(Intent(this, PrivacyPolicyActivity::class.java))
        }

        findViewById<View>(R.id.btnLogout).setOnClickListener {
            sharedPref.edit().clear().apply()
            val intent = Intent(this, SignInActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    private fun loadUserData() {
        val sharedPref = getSharedPreferences("mentivex_user_prefs", MODE_PRIVATE)
        // Basic Info
        val userName = sharedPref.getString("user_name", "User Name")
        val userEmail = sharedPref.getString("user_email", "user@example.com")
        val userRole = sharedPref.getString("user_role", "Student")

        findViewById<TextView>(R.id.tvProfileNameDisplay).text = userName
        findViewById<TextView>(R.id.tvProfileEmail).text = userEmail
        findViewById<TextView>(R.id.tvInfoName).text = userName
        
        // Map Role to Display Name
        val displayRole = when (userRole) {
            "12th_graduate", "12th" -> "12th Graduate"
            "ug_graduate", "ug" -> "UG Graduate"
            "startup", "business" -> "Startup Founder"
            else -> userRole
        }
        findViewById<TextView>(R.id.tvInfoStatus).text = displayRole

        // Profile Photo
        val existingPhoto = sharedPref.getString("profile_photo", null)
        if (existingPhoto != null) {
            try {
                val decodedBytes = Base64.decode(existingPhoto, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                findViewById<ImageView>(R.id.imgProfilePhoto).setImageBitmap(bitmap)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Map Goal Details
        val roadmapGoal = sharedPref.getString("roadmap_goal", null)
        val answersStr = sharedPref.getString("user_answers_str", "")
        val tvGoal = findViewById<TextView>(R.id.tvInfoGoal)
        
        if (!roadmapGoal.isNullOrEmpty()) {
            tvGoal.text = roadmapGoal.replace("Goal: ", "").replace("Idea: ", "").replace("Primary Goal: ", "").replace("Primary Goal  :", "")
        } else if (!answersStr.isNullOrEmpty()) {
            val answers = answersStr.split("|")
            val goalText = when {
                userRole?.contains("12th", ignoreCase = true) == true -> answers.getOrNull(2)
                userRole?.contains("UG", ignoreCase = true) == true -> answers.getOrNull(2)
                userRole?.contains("Startup", ignoreCase = true) == true || 
                userRole?.contains("Business", ignoreCase = true) == true -> answers.getOrNull(0)
                else -> null
            }
            
            if (goalText != null) {
                tvGoal.text = goalText.replace("Goal: ", "").replace("Idea: ", "").replace("Primary Goal: ", "")
            } else {
                tvGoal.text = "Career Excellence"
            }
        } else {
            // Fallback for when answers are not yet loaded or not found
            tvGoal.text = when {
                userRole?.contains("12th", ignoreCase = true) == true -> "Higher Education"
                userRole?.contains("UG", ignoreCase = true) == true -> "Professional Career"
                userRole?.contains("Startup", ignoreCase = true) == true -> "Entrepreneurship"
                else -> "Career Growth"
            }
        }
    }

    private fun setupNavigation() {
        // Highlight active tab
        findViewById<ImageView>(R.id.ivNavProfile)?.imageTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1A237E"))
        findViewById<TextView>(R.id.tvNavProfile)?.setTextColor(Color.parseColor("#1A237E"))
        
        // Footer Navigation
        findViewById<View>(R.id.btnNavHome).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            overridePendingTransition(0, 0)
            finish()
        }
        
        findViewById<View>(R.id.btnNavRoadmap).setOnClickListener {
            val sharedPref = getSharedPreferences("mentivex_user_prefs", MODE_PRIVATE)
            val userRole = sharedPref.getString("user_role", null)
            val userType = sharedPref.getString("user_type", null)

            if (userRole != null || userType != null) {
                val intent = Intent(this, RoadmapActivity::class.java)
                intent.putExtra("user_type", userRole ?: userType)
                startActivity(intent)
                overridePendingTransition(0, 0)
                finish()
            } else {
                Toast.makeText(this, "Please select your goal first.", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, UserRequirementsActivity::class.java))
            }
        }
        
        findViewById<View>(R.id.btnNavMentors).setOnClickListener {
             startActivity(Intent(this, MentorsActivity::class.java))
             overridePendingTransition(0, 0)
             finish()
        }
        
        findViewById<View>(R.id.btnNavChat).setOnClickListener {
             startActivity(Intent(this, StudentMessagesActivity::class.java))
             overridePendingTransition(0, 0)
             finish()
        }
    }
}
