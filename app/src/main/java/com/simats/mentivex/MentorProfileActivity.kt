package com.simats.mentivex

import android.view.View
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.InputStream
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class MentorProfileActivity : AppCompatActivity() {

    private var selectedBase64Image: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mentor_profile)

        val tvName = findViewById<TextView>(R.id.tvProfileNameDisplay)
        val tvEmail = findViewById<TextView>(R.id.tvProfileEmail)
        val imgProfilePhoto = findViewById<ImageView>(R.id.imgProfilePhoto)
        val imgEditProfile = findViewById<ImageView>(R.id.imgEditProfile)

        val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
        val userEmail = sharedPref.getString("user_email", "mentor@mentivex.com") ?: "mentor@mentivex.com"
        
        tvName?.text = sharedPref.getString("user_name", "Mentor Name")
        tvEmail.text = userEmail

        // Image Picker logic is moved to EditMentorProfileActivity

        // Load existing image if available
        val existingPhoto = sharedPref.getString("profile_photo", null)
        if (existingPhoto != null) {
            try {
                val decodedBytes = Base64.decode(existingPhoto, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                imgProfilePhoto.setImageBitmap(bitmap)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }



        // Launch Edit Profile Activity
        imgEditProfile.setOnClickListener {
            startActivity(Intent(this, EditMentorProfileActivity::class.java))
        }

        // Setup Settings Menu Clicks
        val menuNotifications = findViewById<View>(R.id.menuNotifications)
        val menuSupport = findViewById<View>(R.id.menuSupportHelp)
        val menuPrivacy = findViewById<View>(R.id.menuPrivacyPolicy)
        val switchNotifications = findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchNotifications)
        
        // Load notification state
        val isEnabled = sharedPref.getBoolean("notifications_enabled", false)
        switchNotifications?.isChecked = isEnabled
        
        menuNotifications?.setOnClickListener {
            // Navigate to Reminders
            startActivity(Intent(this, ReminderActivity::class.java))
        }
        
        switchNotifications?.setOnCheckedChangeListener { _, isChecked ->
            // Save state
            sharedPref.edit().putBoolean("notifications_enabled", isChecked).apply()
            
            if (isChecked) {
                Toast.makeText(this, "Notifications enabled", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Notifications disabled", Toast.LENGTH_SHORT).show()
            }
        }
        
        menuSupport?.setOnClickListener {
            startActivity(Intent(this, SupportHelpActivity::class.java))
        }

        val cardUpdateData = findViewById<View>(R.id.cardUpdateData)
        cardUpdateData?.setOnClickListener {
            val intent = Intent(this, UserRequirementsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        menuPrivacy?.setOnClickListener {
            startActivity(Intent(this, PrivacyPolicyActivity::class.java))
        }

        findViewById<View>(R.id.btnLogout).setOnClickListener {
            // Clear prefs and go back to Sign In
            sharedPref.edit().clear().apply()
            val intent = Intent(this, SignInActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        setupNavigation()

        // Handle system back button to explicitly return Home
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                navigateToHome()
            }
        })
    }

    private fun navigateToHome() {
        val intent = Intent(this, MentorHomeActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        startActivity(intent)
        finish()
    }

    override fun onResume() {
        super.onResume()
        // Refresh data when returning from Edit Screen
        val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
        val userEmail = sharedPref.getString("user_email", "mentor@mentivex.com") ?: "mentor@mentivex.com"
        val userName = sharedPref.getString("user_name", "Mentor Name") ?: "Mentor Name"
        
        findViewById<TextView>(R.id.tvProfileNameDisplay)?.text = userName
        findViewById<android.widget.EditText>(R.id.etProfileName)?.setText(userName)
        findViewById<TextView>(R.id.tvProfileEmail).text = userEmail
        
        // Refresh static job/skills info
        findViewById<TextView>(R.id.tvInfoEmail)?.text = userEmail
        
        val jobRole = sharedPref.getString("mentor_job_role", "Mentor") ?: "Mentor"
        val experience = sharedPref.getString("mentor_experience", "Expert") ?: "Expert"
        val targets = sharedPref.getString("mentor_target_mentees", "Students") ?: "Students"
        
        findViewById<TextView>(R.id.tvInfoJob)?.text = jobRole
        findViewById<TextView>(R.id.tvInfoSkills)?.text = "$experience • Mentoring: $targets"
        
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
    }

    private fun setupNavigation() {
        val bottomNav = findViewById<android.view.View>(R.id.bottomNavigation)
        
        bottomNav.findViewById<ImageView>(R.id.ivNavProfile)?.imageTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1A237E"))
        bottomNav.findViewById<TextView>(R.id.tvNavProfile)?.setTextColor(Color.parseColor("#1A237E"))

        val navDashboard = bottomNav.findViewById<android.view.View>(R.id.btnNavDashboard)
        navDashboard?.setOnClickListener {
            val i = Intent(this, MentorHomeActivity::class.java)
            i.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            startActivity(i)
            overridePendingTransition(0, 0)
            finish()
        }
        
        val navRequests = bottomNav.findViewById<android.view.View>(R.id.btnNavRequests)
        navRequests?.setOnClickListener {
            val i = Intent(this, MentorRequestsActivity::class.java)
            startActivity(i)
            overridePendingTransition(0, 0)
            finish()
        }

        val navChat = bottomNav.findViewById<android.view.View>(R.id.btnNavMessages)
        navChat?.setOnClickListener {
             val i = Intent(this, MentorMessagesActivity::class.java)
             startActivity(i)
             overridePendingTransition(0, 0)
             finish()
        }
        
         val navProfile = bottomNav.findViewById<android.view.View>(R.id.btnNavProfile)
         navProfile?.setOnClickListener {
              Toast.makeText(this, "Already on Profile", Toast.LENGTH_SHORT).show()
         }
    }

    private fun encodeImageToBase64(imageUri: Uri): String? {
        return try {
            val imageStream: InputStream? = contentResolver.openInputStream(imageUri)
            val selectedImage: Bitmap = BitmapFactory.decodeStream(imageStream)
            
            val baos = ByteArrayOutputStream()
            selectedImage.compress(Bitmap.CompressFormat.JPEG, 70, baos)
            val b = baos.toByteArray()
            
            Base64.encodeToString(b, Base64.DEFAULT)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
