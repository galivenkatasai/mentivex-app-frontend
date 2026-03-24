package com.simats.mentivex

import android.app.AlarmManager
import android.app.AlertDialog
import android.graphics.Color
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import java.util.Calendar
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class HomeActivity : BaseActivity() {

    private var userEmail: String? = null
    private lateinit var rvNotifications: RecyclerView
    private lateinit var rvActiveMentors: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        ProgressManager.init(this) // Keep for legacy or quick storage if needed, but primary is API
        
        val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
        userEmail = sharedPref.getString("user_email", null)

        setupNavigation()
        scheduleMessagePolling()
        setupQuickActions()
        setupReminders()
        setupPhaseTracker()
        
        // Set welcome message and profile photo
        val userName = sharedPref.getString("user_name", "User")
        findViewById<TextView>(R.id.tvWelcomeUser).text = "Welcome, $userName"
        
        loadProfilePhoto()

        findViewById<androidx.cardview.widget.CardView>(R.id.btnQuickSessionReminders).setOnClickListener {
             startActivity(Intent(this, ReminderActivity::class.java))
        }
    }

    private fun checkAndRequestNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this, arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            } else {
                findViewById<LinearLayout>(R.id.layoutEditReminder).performClick()
            }
        } else {
            findViewById<LinearLayout>(R.id.layoutEditReminder).performClick()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101) {
            if (grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                findViewById<LinearLayout>(R.id.layoutEditReminder).performClick()
            } else {
                Toast.makeText(this, "Notification permission is required for reminders.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshProgress()
        loadProfilePhoto()
    }

    private fun refreshProgress() {
        if (userEmail == null) return

        RetrofitClient.instance.getRoadmap(userEmail!!).enqueue(object : Callback<RoadmapApiResponse> {
            override fun onResponse(call: Call<RoadmapApiResponse>, response: Response<RoadmapApiResponse>) {
                if (response.isSuccessful && response.body()?.roadmap != null) {
                    val roadmap = response.body()?.roadmap!!
                    val goal = roadmap.roadmapMeta.goalText
                    val interest = roadmap.roadmapMeta.interestText
                    
                    getSharedPreferences("mentivex_user_prefs", MODE_PRIVATE).edit()
                        .putString("roadmap_goal", goal)
                        .putString("roadmap_interest", interest)
                        .apply()
                        
                    updateUIWithRoadmap(roadmap)
                } else if (response.code() == 404) {
                    val role = getSharedPreferences("mentivex_user_prefs", MODE_PRIVATE).getString("user_role", "")
                    if (role != "mentor" && !role.isNullOrEmpty()) {
                        // Trigger roadmap generation for users missing a roadmap
                        startActivity(Intent(this@HomeActivity, LoadingActivity::class.java))
                        finish()
                    }
                } else {
                    // Fallback or just log
                    // Toast.makeText(this@HomeActivity, "Failed to sync progress", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<RoadmapApiResponse>, t: Throwable) {
                // Toast.makeText(this@HomeActivity, "Network Error", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun updateUIWithRoadmap(roadmap: RoadmapData) {
        // Calculate Progress
        var totalTasks = 0
        var completedTasks = 0
        var phasesCompleted = 0
        var currentPhaseIndex = 0 // 0-indexed (Phase 1 is 0)

        // Find current phase (first incomplete phase)
        var foundCurrent = false
        
        roadmap.phases.forEachIndexed { index, phase ->
            totalTasks += phase.tasks.size
            completedTasks += phase.tasks.count { it.isCompleted }
            
            val isPhaseComplete = phase.tasks.isNotEmpty() && phase.tasks.all { it.isCompleted }
            if (isPhaseComplete) {
                phasesCompleted++
            } else if (!foundCurrent) {
                currentPhaseIndex = index
                foundCurrent = true
            }
        }
        
        // If all completed, current is last + 1 (or just handle as completed)
        if (phasesCompleted == roadmap.phases.size) {
            currentPhaseIndex = roadmap.phases.size
        }

        updateSummitState(phasesCompleted)
        updateStats(completedTasks, totalTasks)
        updatePhaseTracker(phasesCompleted)
        
        // Dynamic Current Phase Mapping
        val tvTitle = findViewById<TextView>(R.id.tvNextPhaseTitle)
        val tvDesc = findViewById<TextView>(R.id.tvNextPhaseDesc)

        if (phasesCompleted >= roadmap.phases.size) {
             tvTitle.text = "All Phases Completed!"
             tvDesc.text = "You have mastered the roadmap."
        } else {
            val phase = roadmap.phases[currentPhaseIndex]
            val sharedPref = getSharedPreferences("mentivex_user_prefs", MODE_PRIVATE)
            val userRole = sharedPref.getString("user_role", "") ?: ""
            
            val displayTitle = getPhaseTitle(userRole, currentPhaseIndex, phase.title)
            
            // Match the RoadmapActivity format "Phase X - Title"
            if (displayTitle.lowercase().startsWith("phase")) {
                tvTitle.text = displayTitle
            } else {
                tvTitle.text = "Phase ${phase.number} - $displayTitle"
            }
            
            tvDesc.text = phase.description
        }
    }

    private fun getPhaseTitle(role: String, index: Int, defaultTitle: String): String {
        return defaultTitle
    }

    private fun loadProfilePhoto() {
        val sharedPref = getSharedPreferences("mentivex_user_prefs", MODE_PRIVATE)
        val existingPhoto = sharedPref.getString("profile_photo", null)
        val ivProfile = findViewById<ImageView>(R.id.ivProfileHeader)
        
        if (existingPhoto != null) {
            try {
                val decodedBytes = android.util.Base64.decode(existingPhoto, android.util.Base64.DEFAULT)
                val bitmap = android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                ivProfile.setImageBitmap(bitmap)
                ivProfile.setPadding(0, 0, 0, 0)
                ivProfile.scaleType = ImageView.ScaleType.CENTER_CROP
                ivProfile.imageTintList = null
                ivProfile.background = null
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }


    private fun updateStats(completed: Int, total: Int) {
        val progress = if (total > 0) (completed * 100) / total else 0
        
        // Update Altitude Badge
        val campName = when {
            progress < 25 -> "Base Camp"
            progress < 50 -> "Camp 1"
            progress < 75 -> "Camp 2"
            progress < 100 -> "High Camp"
            else -> "Summit"
        }
        findViewById<TextView>(R.id.tvLevelBadge).text = "Altitude: $campName"
        
        // Update stats
        findViewById<TextView>(R.id.tvOverallProgressHome).text = "$progress%"
        findViewById<android.widget.ProgressBar>(R.id.progressBarOverallHome).progress = progress
        
        findViewById<TextView>(R.id.tvTaskCountHome).text = "$completed of $total tasks completed"
        findViewById<android.widget.ProgressBar>(R.id.progressBarLinearHome).progress = progress
    }

    private fun updateSummitState(completedPhases: Int) {
        val ivSummit = findViewById<ImageView>(R.id.ivSummit)
        val drawableRes = when (completedPhases) {
            0 -> R.drawable.ic_summit_stage_0
            1 -> R.drawable.ic_summit_stage_1
            2 -> R.drawable.ic_summit_stage_2
            3 -> R.drawable.ic_summit_stage_3
            4 -> R.drawable.ic_summit_stage_4 // Summit
            else -> R.drawable.ic_summit_stage_0
        }

        ivSummit.setImageResource(drawableRes)
        
        // Update Caption
        val tvCaption = findViewById<TextView>(R.id.tvSummitCaption)
        tvCaption.text = "$completedPhases of 4 Camps Reached"
    }
    
    // Dynamic Next Phase Mapping replaced by updateUIWithRoadmap logic

    private fun setupPhaseTracker() {
        // Popups removed for Phase 3 and 4 as requested.
    }

    private fun updatePhaseTracker(phasesDone: Int) {
         // Update Phase 1
         setPhaseStatus(findViewById(R.id.tvPhase1), 1, phasesDone)
         setPhaseStatus(findViewById(R.id.tvPhase2), 2, phasesDone)
         setPhaseStatus(findViewById(R.id.tvPhase3), 3, phasesDone)
         setPhaseStatus(findViewById(R.id.tvPhase4), 4, phasesDone)
    }

    private fun setPhaseStatus(tv: TextView, phaseNum: Int, phasesDone: Int) {
        tv.setTypeface(null, android.graphics.Typeface.BOLD) // Ensure bold for all states
        if (phasesDone >= phaseNum) {
            // Completed
            tv.text = "Phase $phaseNum ✓"
            tv.setTextColor(android.graphics.Color.WHITE) 
            tv.setBackgroundResource(R.drawable.bg_chip_cyan)
            tv.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#06B6D4"))
        } else {
            // Incomplete (Greyed out like Phase 3/4)
            tv.text = "Phase $phaseNum"
            tv.setTextColor(android.graphics.Color.parseColor("#94A3B8")) // Muted Grey
            tv.setBackgroundResource(R.drawable.bg_premium_card)
            tv.backgroundTintList = null
        }
    }

    private fun setupNavigation() {
        // Highlight active tab
        findViewById<ImageView>(R.id.ivNavHome)?.imageTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1A237E"))
        findViewById<TextView>(R.id.tvNavHome)?.setTextColor(Color.parseColor("#1A237E"))

        // Footer Navigation
        findViewById<LinearLayout>(R.id.btnNavRoadmap).setOnClickListener {
            val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
            val userRole = sharedPref.getString("user_role", null)
            val userType = sharedPref.getString("user_type", null)

            // Check either key
            if (userRole != null || userType != null) {
                val intent = Intent(this, RoadmapActivity::class.java)
                if (userRole != null) intent.putExtra("user_type", userRole) 
                else if (userType != null) intent.putExtra("user_type", userType)
                
                startActivity(intent)
                overridePendingTransition(0, 0)
                finish() 
            } else {
                Toast.makeText(this, "Please select your goal first.", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, UserRequirementsActivity::class.java))
            }
        }
        
        findViewById<LinearLayout>(R.id.btnNavMentors).setOnClickListener {
             startActivity(Intent(this, MentorsActivity::class.java))
             overridePendingTransition(0, 0)
        }

        findViewById<LinearLayout>(R.id.btnNavChat).setOnClickListener {
             startActivity(Intent(this, StudentMessagesActivity::class.java))
             overridePendingTransition(0, 0)
        }

        findViewById<LinearLayout>(R.id.btnNavProfile).setOnClickListener {
             startActivity(Intent(this, ProfileActivity::class.java))
             overridePendingTransition(0, 0)
        }
    }

    private fun setupQuickActions() {
        // Only Update Goal remains
        findViewById<androidx.cardview.widget.CardView>(R.id.btnQuickUpdateGoal).setOnClickListener {
            showUpdateGoalDialog()
        }
    }

    private fun setupReminders() {
        val layoutEditReminder = findViewById<LinearLayout>(R.id.layoutEditReminder)
        val tvReminderTime = findViewById<TextView>(R.id.tvReminderTime)
        val switchReminder = findViewById<Switch>(R.id.switchReminder)

        val sharedPref = getSharedPreferences("mentivex_prefs", Context.MODE_PRIVATE)
        val savedHour = sharedPref.getInt("reminder_hour", 9)
        val savedMinute = sharedPref.getInt("reminder_minute", 0)
        val isEnabled = sharedPref.getBoolean("reminder_enabled", false)

        switchReminder.isChecked = isEnabled
        updateTimeText(tvReminderTime, savedHour, savedMinute)

        switchReminder.setOnCheckedChangeListener { _, isChecked ->
            sharedPref.edit().putBoolean("reminder_enabled", isChecked).apply()
            
            // REMOVED: Sync with master toggle in Global Prefs
            // We want daily reminder to be independent as requested.

            if (isChecked) {
                setAlarm(savedHour, savedMinute)
                Toast.makeText(this, "Reminder Enabled", Toast.LENGTH_SHORT).show()
            } else {
                cancelAlarm()
                Toast.makeText(this, "Reminder Disabled", Toast.LENGTH_SHORT).show()
            }
        }

        layoutEditReminder.setOnClickListener {
            val calendar = Calendar.getInstance()
            TimePickerDialog(this, { _, selectedHour, selectedMinute ->
                sharedPref.edit().putInt("reminder_hour", selectedHour).putInt("reminder_minute", selectedMinute).apply()
                updateTimeText(tvReminderTime, selectedHour, selectedMinute)
                
                switchReminder.isChecked = true
                setAlarm(selectedHour, selectedMinute)
            }, savedHour, savedMinute, false).show()
        }
    }
    
    private fun updateTimeText(tv: TextView, hour: Int, minute: Int) {
        val amPm = if (hour >= 12) "PM" else "AM"
        val hour12 = if (hour > 12) hour - 12 else if (hour == 0) 12 else hour
        tv.text = String.format("%d:%02d %s Daily", hour12, minute, amPm)
    }

    private fun setAlarm(hour: Int, minute: Int) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, AlertReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(this, 1, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        calendar.set(Calendar.SECOND, 0)
        
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        // Use setExactAndAllowWhileIdle for reliability when app is closed
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
                }
            } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
            }
        } catch (e: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
        }
    }
    
    private fun cancelAlarm() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, AlertReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(this, 1, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarmManager.cancel(pendingIntent)
    }

    private fun scheduleMessagePolling() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, MessageCheckReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            this, 1001, intent, 
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Schedule first run in 1 minute reliably for faster testing
        val triggerTime = System.currentTimeMillis() + (1 * 60 * 1000L)
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            }
        } catch (e: Exception) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
        }
    }

    private fun showUpdateGoalDialog() {
        AlertDialog.Builder(this)
             .setTitle("Update Goal")
             .setMessage("Updating your goal will regenerate your roadmap and adjust your mountain expedition. Continue?")
             .setPositiveButton("Proceed") { _, _ ->
                 // ProgressManager.resetProgress() // No longer exclusively used for logic, but good cleanup
                 
                 val intent = Intent(this, UserRequirementsActivity::class.java)
                 intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                 startActivity(intent)
                 finish()
             }
             .setNegativeButton("Cancel", null)
             .show()
    }
}
