package com.simats.mentivex

import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.simats.mentivex.RoadmapApiResponse
import com.simats.mentivex.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

import android.graphics.Color
import androidx.activity.OnBackPressedCallback
import android.content.Intent
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context

class RoadmapActivity : AppCompatActivity() {

    private lateinit var tvGoalValue: TextView
    private lateinit var tvInterestValue: TextView
    private lateinit var containerPhases: LinearLayout
    private lateinit var progressGoal: ProgressBar
    private lateinit var tvProgressPercent: TextView
    
    // Milestones Views
    private lateinit var bgMilestones: List<View>
    private lateinit var iconMilestones: List<ImageView>
    private lateinit var textMilestones: List<TextView>
    private lateinit var lines: List<View>
    // Labels are now static in XML ("Phase 1", "Phase 2" etc), so no dynamic update needed for them.

    private var userEmail: String? = null
    private var userRole: String? = "12th" // Default
    private var userAnswers: ArrayList<String>? = null
    private var roadmapData: RoadmapData? = null
    
    private var currentCompletedPhaseIndex = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_roadmap)

        // Handle Back Press
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                startActivity(Intent(this@RoadmapActivity, HomeActivity::class.java))
                finish()
            }
        })

        // Init Views
        tvGoalValue = findViewById(R.id.tvGoalValue)
        tvInterestValue = findViewById(R.id.tvInterestValue)
        containerPhases = findViewById(R.id.containerPhases)
        progressGoal = findViewById(R.id.progressGoal)
        tvProgressPercent = findViewById(R.id.tvProgressPercent)
        
        initMilestoneViews()

        // GetData
        val sharedPreferences = getSharedPreferences("mentivex_user_prefs", MODE_PRIVATE)
        userEmail = sharedPreferences.getString("user_email", null)
        
        // Priority: Intent Extras -> SharedPreferences -> Default
        if (intent.hasExtra("user_type")) {
            userRole = intent.getStringExtra("user_type")
        } else {
             userRole = sharedPreferences.getString("user_role", "12th")
        }

        if (intent.hasExtra("ANSWERS")) {
            userAnswers = intent.getStringArrayListExtra("ANSWERS")
        } else {
            val answersStr = sharedPreferences.getString("user_answers_str", "")
            if (!answersStr.isNullOrEmpty()) {
                userAnswers = ArrayList(answersStr.split("|"))
            } else {
                userAnswers = arrayListOf()
            }
        }

        setupHeaderCards()
        setupNavigation()
        fetchRoadmap()
        scheduleMessagePolling()
        
        // Initial State (Start at 0%)
        updateMilestones(-1) 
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

    private fun initMilestoneViews() {
        bgMilestones = listOf(
            findViewById(R.id.bgMilestone1),
            findViewById(R.id.bgMilestone2),
            findViewById(R.id.bgMilestone3),
            findViewById(R.id.bgMilestone4)
        )
        iconMilestones = listOf(
            findViewById(R.id.iconMilestone1),
            findViewById(R.id.iconMilestone2),
            findViewById(R.id.iconMilestone3),
            findViewById(R.id.iconMilestone4)
        )
        textMilestones = listOf(
            findViewById(R.id.textMilestone1),
            findViewById(R.id.textMilestone2),
            findViewById(R.id.textMilestone3),
            findViewById(R.id.textMilestone4)
        )
        lines = listOf(
            findViewById(R.id.line1),
            findViewById(R.id.line2),
            findViewById(R.id.line3)
        )
    }

    private fun setupNavigation() {
        // Highlight active tab
        findViewById<ImageView>(R.id.ivNavRoadmap)?.imageTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1A237E"))
        findViewById<TextView>(R.id.tvNavRoadmap)?.setTextColor(Color.parseColor("#1A237E"))

        // Footer Navigation
        findViewById<LinearLayout>(R.id.btnNavHome).setOnClickListener {
            startActivity(android.content.Intent(this, HomeActivity::class.java))
            overridePendingTransition(0, 0)
            finish()
        }

        findViewById<LinearLayout>(R.id.btnNavRoadmap).setOnClickListener {
            // Refresh Roadmap
            fetchRoadmap()
            Toast.makeText(this, "Refreshing Roadmap...", Toast.LENGTH_SHORT).show()
        }

        findViewById<LinearLayout>(R.id.btnNavMentors).setOnClickListener {
            startActivity(android.content.Intent(this, MentorsActivity::class.java))
            overridePendingTransition(0, 0)
            finish()
        }

        findViewById<LinearLayout>(R.id.btnNavChat).setOnClickListener {
            startActivity(Intent(this, StudentMessagesActivity::class.java))
            overridePendingTransition(0, 0)
            finish()
        }

        findViewById<LinearLayout>(R.id.btnNavProfile).setOnClickListener {
            startActivity(android.content.Intent(this, ProfileActivity::class.java))
            overridePendingTransition(0, 0)
            finish()
        }
    }

    private fun setupHeaderCards() {
        val interestLabel = findViewById<TextView>(R.id.tvInterestLabel)
        
        var goalText = "Not Set"
        var interestText = "Not Set"
        var interestLabelText = "Field of Interest"

        if (roadmapData?.roadmapMeta != null) {
             goalText = roadmapData!!.roadmapMeta.goalText ?: "Not Set"
             interestText = roadmapData!!.roadmapMeta.interestText ?: "Not Set"
             
             // Save for Profile alignment
             val sharedPreferences = getSharedPreferences("mentivex_user_prefs", MODE_PRIVATE)
             sharedPreferences.edit()
                .putString("roadmap_goal", goalText)
                .putString("roadmap_interest", interestText)
                .apply()
        } else if (userAnswers != null && userAnswers!!.isNotEmpty()) {
             // Fallback to local storage on first run if api hasn't fully synced yet
             when (userRole?.lowercase()?.trim()) {
                "12th_graduate", "12th" -> {
                    goalText = userAnswers!!.getOrElse(2) { "Explore Options" }
                    interestText = userAnswers!!.getOrElse(3) { "General Science" }
                }
                "ug_graduate", "ug" -> {
                    goalText = userAnswers!!.getOrElse(2) { "Get a Job" }
                    interestText = userAnswers!!.getOrElse(3) { "Software" }
                    interestLabelText = "Preferred Domain"
                }
                "business", "startup" -> {
                    goalText = userAnswers!!.getOrElse(0) { "Start a Business" }
                    interestText = userAnswers!!.getOrElse(2) { "Technology" }
                    interestLabelText = "Industry"
                }
            }
        }
        
        // Update Label
        when (userRole?.lowercase()?.trim()) {
            "ug_graduate", "ug" -> interestLabelText = "Preferred Domain"
            "business", "startup" -> interestLabelText = "Industry"
        }

        tvGoalValue.text = goalText
        tvInterestValue.text = interestText
        interestLabel.text = interestLabelText
    }

    private fun fetchRoadmap() {
        if (userEmail == null) return

        RetrofitClient.instance.getRoadmap(userEmail!!).enqueue(object : Callback<RoadmapApiResponse> {
            override fun onResponse(call: Call<RoadmapApiResponse>, response: Response<RoadmapApiResponse>) {
                if (response.isSuccessful && response.body()?.roadmap != null) {
                    roadmapData = response.body()?.roadmap
                    setupHeaderCards() // Re-run to use fresh Api data
                    populatePhases(roadmapData!!)
                } else {
                    Toast.makeText(this@RoadmapActivity, "Failed to load roadmap", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<RoadmapApiResponse>, t: Throwable) {
                Toast.makeText(this@RoadmapActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun populatePhases(data: RoadmapData) {
        containerPhases.removeAllViews()

        // Calculate current completed phase index from data
        // A phase is complete if ALL its tasks are complete.
        currentCompletedPhaseIndex = -1
        for (i in data.phases.indices) {
            val phase = data.phases[i]
            val allTasksCompleted = phase.tasks.isNotEmpty() && phase.tasks.all { it.isCompleted }
            if (allTasksCompleted) {
                currentCompletedPhaseIndex = i
            } else {
                break // Stop at the first incomplete phase
            }
        }
        
        // Init progress UI based on fetched data
        val progress = if (currentCompletedPhaseIndex >= 0) (currentCompletedPhaseIndex + 1) * 25 else 0
        progressGoal.progress = progress
        tvProgressPercent.text = "$progress%"
        updateMilestones(currentCompletedPhaseIndex)

        // Role-based Phase Titles (Override API titles if needed)
        val roleClean = userRole?.lowercase()?.trim() ?: ""
        val phaseTitles = when {
            roleClean.contains("12th") -> listOf(
                "Career Exploration",
                "Skill & Academic Preparation",
                "Competitive Readiness",
                "Career Entry"
            )
            roleClean.contains("ug") || roleClean.contains("graduate") -> listOf(
                "Goal Clarification",
                "Skill Development",
                "Practical Experience",
                "Career Launch"
            )
            roleClean.contains("business") || roleClean.contains("startup") -> listOf(
                "Idea & Market Research",
                "Planning & Validation",
                "Launch & Operations",
                "Growth & Expansion"
            )
            else -> emptyList<String>()
        }

        data.phases.forEachIndexed { index, phase ->
            val view = LayoutInflater.from(this).inflate(R.layout.item_phase_card, containerPhases, false)
            
            // Header
            val tvPhaseTitle = view.findViewById<TextView>(R.id.tvPhaseTitle)
            val tvPhaseDuration = view.findViewById<TextView>(R.id.tvPhaseDuration)
            val imgExpand = view.findViewById<ImageView>(R.id.imgExpand)
            val layoutExpanded = view.findViewById<LinearLayout>(R.id.layoutExpanded)
            val layoutHeader = view.findViewById<LinearLayout>(R.id.layoutHeader)
            
            // Content
            val tvDescription = view.findViewById<TextView>(R.id.tvDescription)
            val tvObjectives = view.findViewById<TextView>(R.id.tvObjectives)
            val tvTasks = view.findViewById<TextView>(R.id.tvTasks)
            val btnMarkComplete = view.findViewById<Button>(R.id.btnMarkComplete)

            // Use the mapped title if available, otherwise use API title.
            // Avoid "Phase X - Phase X" by checking if api title starts with "Phase"
            val displayTitle = phaseTitles.getOrNull(index) ?: phase.title
            if (displayTitle.lowercase().startsWith("phase")) {
                tvPhaseTitle.text = displayTitle
            } else {
                tvPhaseTitle.text = "Phase ${phase.number} - $displayTitle"
            }
            
            tvPhaseDuration.text = "Duration: ${phase.duration}"
            tvDescription.text = phase.description
            
            // Objectives List
            tvObjectives.text = phase.objectives.joinToString("\n• ", prefix = "• ")
            
            // Tasks List
            tvTasks.text = phase.tasks.joinToString("\n• ", prefix = "• ") { task ->
                "${task.title} (By ${task.deadline})" 
            }

            // Expansion Logic
            layoutHeader.setOnClickListener {
                if (layoutExpanded.visibility == View.VISIBLE) {
                    layoutExpanded.visibility = View.GONE
                    imgExpand.rotation = 0f
                } else {
                    layoutExpanded.visibility = View.VISIBLE
                    imgExpand.rotation = 180f
                }
            }
            
            // Initial Button State
            updateButtonState(btnMarkComplete, index)

            // Completion Logic
            btnMarkComplete.setOnClickListener {
                markPhaseComplete(index)
            }

            containerPhases.addView(view)
        }
    }
    
    private fun updateButtonState(button: Button, index: Int) {
        if (index <= currentCompletedPhaseIndex) {
            // Already Completed
            button.isEnabled = false
            button.text = "Completed"
            button.setBackgroundColor(ContextCompat.getColor(this, android.R.color.darker_gray))
            button.alpha = 1.0f
        } else if (index == currentCompletedPhaseIndex + 1) {
            // Next Unlockable Phase
            button.isEnabled = true
            button.text = "Mark as Completed"
            button.setBackgroundColor(0xFF1E3A8A.toInt()) // Primary Blue
            button.alpha = 1.0f
        } else {
            // Future Locked Phase
            button.isEnabled = false
            button.text = "Locked"
            button.setBackgroundColor(0xFF94A3B8.toInt()) // Slate 400
            button.alpha = 0.5f // Dimmed
        }
    }

    private fun markPhaseComplete(index: Int) {
        if (roadmapData == null || userEmail == null) return

        // 1. Update Local API Model
        // Mark all tasks in this phase as completed
        roadmapData!!.phases[index].tasks.forEach { it.isCompleted = true }
        
        // 2. Update UI Local State
        currentCompletedPhaseIndex = index
        
        // Refresh All Buttons
        for (i in 0 until containerPhases.childCount) {
             val phaseView = containerPhases.getChildAt(i)
             val btn = phaseView.findViewById<Button>(R.id.btnMarkComplete)
             updateButtonState(btn, i)
        }

        // Update Progress UI
        val progress = (index + 1) * 25
        val animator = ObjectAnimator.ofInt(progressGoal, "progress", progressGoal.progress, progress)
        animator.duration = 500
        animator.start()
        tvProgressPercent.text = "$progress%"
        
        // Update Milestones
        updateMilestones(index)

        // 3. Persist to Backend
        val request = UpdateRoadmapRequest(userEmail!!, roadmapData!!)
        RetrofitClient.instance.updateRoadmapProgress(request).enqueue(object : Callback<GenericResponse> {
            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                if (response.isSuccessful) {
                    Toast.makeText(this@RoadmapActivity, "Progress Saved!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@RoadmapActivity, "Failed to save progress", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                Toast.makeText(this@RoadmapActivity, "Network Error: Progress not saved", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun updateMilestones(completedIndex: Int) {
        val colorActive = 0xFF06B6D4.toInt() // Cyan
        val colorInactive = 0xFF94A3B8.toInt() // Slate 400
        val colorLineActive = 0xFFE2E8F0.toInt() // Slate 200

        for (i in 0..3) {
            val bg = bgMilestones[i]
            val icon = iconMilestones[i]
            val text = textMilestones[i]
            // Labels are static "Phase X" now, color logic remains if we want active phase label to be dark

            if (i <= completedIndex) {
                // Completed State
                bg.background = ContextCompat.getDrawable(this, R.drawable.bg_milestone_completed)
                icon.visibility = View.VISIBLE
                text.visibility = View.GONE
                
                if (i < 3) {
                     lines[i].setBackgroundColor(0xFF22C55E.toInt()) 
                }
            } else if (i == completedIndex + 1) {
                // Active State (Current Step)
                 bg.background = ContextCompat.getDrawable(this, R.drawable.bg_milestone_active)
                 icon.visibility = View.GONE
                 text.visibility = View.VISIBLE
                 
                 if (i < 3) lines[i].setBackgroundColor(colorLineActive)
            } else {
                // Inactive State
                 bg.background = ContextCompat.getDrawable(this, R.drawable.bg_milestone_inactive)
                 icon.visibility = View.GONE
                 text.visibility = View.VISIBLE
                 if (i < 3) lines[i].setBackgroundColor(colorLineActive)
            }
        }
    }
}
