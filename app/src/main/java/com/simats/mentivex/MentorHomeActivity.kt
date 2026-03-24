package com.simats.mentivex

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context

class MentorHomeActivity : BaseActivity() {

    private lateinit var llPendingRequests: LinearLayout
    private lateinit var tvNoRequests: TextView
    private lateinit var llActiveMentees: LinearLayout
    private lateinit var tvNoActiveMentees: TextView
    private lateinit var mentorEmail: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mentor_home)

        llPendingRequests = findViewById(R.id.llPendingRequests)
        tvNoRequests = findViewById(R.id.tvNoRequests)
        llActiveMentees = findViewById(R.id.llActiveMentees)
        tvNoActiveMentees = findViewById(R.id.tvNoActiveMentees)

        val tvMentorName = findViewById<TextView>(R.id.tvMentorName)
        val tvMentorDetails = findViewById<TextView>(R.id.tvMentorDetails)
        val tvMentorTargets = findViewById<TextView>(R.id.tvMentorTargets)
        
        loadProfilePhoto()
        
        // Fetch user info
        val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
        val tvGreeting = findViewById<TextView>(R.id.tvGreeting)
        val userName = sharedPref.getString("user_name", "Mentor")
        mentorEmail = sharedPref.getString("user_email", "") ?: ""
        
        // Dynamic Greeting
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val greetingText = when (hour) {
            in 5..11 -> "Good Morning,"
            in 12..16 -> "Good Afternoon,"
            in 17..20 -> "Good Evening,"
            else -> "Good Night,"
        }
        tvGreeting.text = greetingText
        tvMentorName.text = "Welcome, $userName"

        val jobRole = sharedPref.getString("mentor_job_role", "Mentor") ?: "Mentor"
        val exp = sharedPref.getString("mentor_experience", "Various exp") ?: "Various exp"
        val targets = sharedPref.getString("mentor_target_mentees", "Students") ?: "Students"
        
        tvMentorDetails.text = "$jobRole • $exp"
        tvMentorTargets.text = "Mentoring: $targets"

        setupNavigation()
        scheduleMessagePolling()

        findViewById<View>(R.id.btnQuickSessionReminders)?.setOnClickListener {
            val intent = Intent(this, ReminderActivity::class.java)
            startActivity(intent)
        }

        if (mentorEmail.isNotEmpty()) {
            fetchPendingRequests()
        } else {
            Toast.makeText(this, "Error: Mentor email not found.", Toast.LENGTH_SHORT).show()
        }
    }
    
    override fun onResume() {
        super.onResume()
        loadProfilePhoto()
        if (mentorEmail.isNotEmpty()) {
            fetchPendingRequests()
        }
    }

    private fun loadProfilePhoto() {
        val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
        val photoBase64 = sharedPref.getString("profile_photo", null)
        val imgMentorProfile = findViewById<android.widget.ImageView>(R.id.imgMentorProfile)
        
        if (imgMentorProfile != null) {
            if (photoBase64 != null) {
                try {
                    val decodedBytes = android.util.Base64.decode(photoBase64, android.util.Base64.DEFAULT)
                    val bitmap = android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                    imgMentorProfile.setImageBitmap(bitmap)
                    imgMentorProfile.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                } catch (e: Exception) {
                    imgMentorProfile.setImageResource(R.drawable.ic_avatar_default)
                }
            } else {
                imgMentorProfile.setImageResource(R.drawable.ic_avatar_default)
            }
        }
    }

    private fun fetchPendingRequests() {
        
        RetrofitClient.instance.getRequests(mentorEmail, "mentor").enqueue(object : retrofit2.Callback<GetRequestsResponse> {
            override fun onResponse(call: retrofit2.Call<GetRequestsResponse>, response: retrofit2.Response<GetRequestsResponse>) {
                llPendingRequests.removeAllViews()
                llActiveMentees.removeAllViews()

                if (response.isSuccessful && response.body()?.status == "success") {
                    val requests = response.body()?.requests ?: emptyList()
                    
                    // Filter down to only PENDING ones
                    val pendingRequests = requests.filter { it.status == "PENDING" }.distinctBy { it.student_email }
                    if (pendingRequests.isEmpty()) {
                        tvNoRequests.visibility = View.VISIBLE
                        llPendingRequests.visibility = View.GONE
                    } else {
                        tvNoRequests.visibility = View.GONE
                        llPendingRequests.visibility = View.VISIBLE
                        // Only show top 2 on the dashboard
                        for (req in pendingRequests.take(2)) {
                            val cardView = createRequestCard(req)
                            llPendingRequests.addView(cardView)
                        }
                    }

                    // Filter down to only ACCEPTED ones
                    val activeMentees = requests.filter { it.status == "ACCEPTED" }.distinctBy { it.student_email }
                    val tvActiveMenteesCount = findViewById<TextView>(R.id.tvActiveMenteesCount)
                    tvActiveMenteesCount?.text = activeMentees.size.toString()
                    
                    if (activeMentees.isEmpty()) {
                        tvNoActiveMentees.visibility = View.VISIBLE
                        llActiveMentees.visibility = View.GONE
                    } else {
                        tvNoActiveMentees.visibility = View.GONE
                        llActiveMentees.visibility = View.VISIBLE
                        // Show ALL mentees on the dashboard
                        for (req in activeMentees) {
                            val cardView = createActiveMenteeCard(req)
                            llActiveMentees.addView(cardView)
                        }
                    }

                } else {
                    tvNoRequests.visibility = View.VISIBLE
                    tvNoRequests.text = "Failed to load requests."
                    tvNoActiveMentees.visibility = View.VISIBLE
                }
            }

            override fun onFailure(call: retrofit2.Call<GetRequestsResponse>, t: Throwable) {
                tvNoRequests.visibility = View.VISIBLE
                tvNoRequests.text = "Network error: ${t.message}"
                tvNoActiveMentees.visibility = View.VISIBLE
            }
        })
    }

    private fun createRequestCard(request: MentorshipRequest): View {
        val view = LayoutInflater.from(this).inflate(R.layout.item_mentor_request, llPendingRequests, false)

        val tvStudentName = view.findViewById<TextView>(R.id.tvStudentName)
        val tvStudentGoal = view.findViewById<TextView>(R.id.tvStudentGoal)
        val tvStudentDomain = view.findViewById<TextView>(R.id.tvStudentDomain)
        val ivProfile = view.findViewById<android.widget.ImageView>(R.id.imgReqAvatar)
        val btnAccept = view.findViewById<android.widget.Button>(R.id.btnAccept)
        val btnReject = view.findViewById<android.widget.Button>(R.id.btnReject)
        
        val rawGoal = request.student_goal ?: "Learning"
        val cleanGoal = rawGoal.replace("Goal: ", "").replace("Idea: ", "")
        
        tvStudentName.text = request.student_name ?: request.student_email.split("@")[0]
        tvStudentGoal.text = "Goal:$cleanGoal"
        tvStudentDomain.text = "Domain of Interest:${request.student_domain ?: "General"}"

        // Profile Photo
        if (!request.student_photo.isNullOrEmpty()) {
            try {
                val decodedBytes = android.util.Base64.decode(request.student_photo, android.util.Base64.DEFAULT)
                val bitmap = android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                ivProfile.setImageBitmap(bitmap)
                ivProfile.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                ivProfile.imageTintList = null
            } catch (e: Exception) {
                ivProfile.setImageResource(R.drawable.ic_avatar_default)
                ivProfile.imageTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#1E3A8A"))
            }
        } else {
            ivProfile.setImageResource(R.drawable.ic_avatar_default)
            ivProfile.imageTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#1E3A8A"))
        }

        btnAccept.setOnClickListener {
            updateRequestStatus(request.id, "ACCEPTED")
        }

        btnReject.setOnClickListener {
            updateRequestStatus(request.id, "DECLINED")
        }

        return view
    }

    private fun createActiveMenteeCard(request: MentorshipRequest): View {
        val view = LayoutInflater.from(this).inflate(R.layout.item_active_mentee, llActiveMentees, false)
        val tvActiveName = view.findViewById<TextView>(R.id.tvActiveName)
        val ivProfile = view.findViewById<android.widget.ImageView>(R.id.imgActiveAvatar)
        
        tvActiveName.text = request.student_name ?: request.student_email.split("@")[0]

        // Profile Photo
        if (!request.student_photo.isNullOrEmpty()) {
            try {
                val decodedBytes = android.util.Base64.decode(request.student_photo, android.util.Base64.DEFAULT)
                val bitmap = android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                ivProfile.setImageBitmap(bitmap)
                ivProfile.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                ivProfile.imageTintList = null
            } catch (e: Exception) {
                ivProfile.setImageResource(R.drawable.ic_avatar_default)
                ivProfile.imageTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#1E3A8A"))
            }
        } else {
            ivProfile.setImageResource(R.drawable.ic_avatar_default)
            ivProfile.imageTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#1E3A8A"))
        }

        view.setOnClickListener {
            val i = Intent(this, ChatActivity::class.java)
            i.putExtra("student_email", request.student_email)
            startActivity(i)
        }

        return view
    }

    private fun updateRequestStatus(requestId: Int, status: String) {
        ProgressManager.showProgress(this, "Updating...")
        val updateReq = UpdateMentorRequest(requestId, status)
        
        RetrofitClient.instance.updateRequest(updateReq).enqueue(object : retrofit2.Callback<GenericResponse> {
            override fun onResponse(call: retrofit2.Call<GenericResponse>, response: retrofit2.Response<GenericResponse>) {
                ProgressManager.dismissProgress()
                if (response.isSuccessful && response.body()?.status == "success") {
                    Toast.makeText(this@MentorHomeActivity, "Request $status", Toast.LENGTH_SHORT).show()
                    fetchPendingRequests() // reload layout
                } else {
                    Toast.makeText(this@MentorHomeActivity, "Failed to update.", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: retrofit2.Call<GenericResponse>, t: Throwable) {
                ProgressManager.dismissProgress()
                Toast.makeText(this@MentorHomeActivity, "Network error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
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

    // Wire up footer nav bar
    private fun setupNavigation() {
        // Need to locate the included bottom navigation view by its outer ID first to prevent crashes
        val bottomNav = findViewById<android.view.View>(R.id.bottomNavigation)
        
        // Highlight active tab
        bottomNav.findViewById<ImageView>(R.id.ivNavDashboard)?.imageTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1A237E"))
        bottomNav.findViewById<TextView>(R.id.tvNavDashboard)?.setTextColor(Color.parseColor("#1A237E"))

        val navDashboard = bottomNav.findViewById<android.view.View>(R.id.btnNavDashboard)
        navDashboard?.setOnClickListener {
            android.widget.Toast.makeText(this, "Already on Dashboard", android.widget.Toast.LENGTH_SHORT).show()
        }
        
        // Requests
        val navRequests = bottomNav.findViewById<android.view.View>(R.id.btnNavRequests)
        navRequests?.setOnClickListener {
            val i = android.content.Intent(this, MentorRequestsActivity::class.java)
            startActivity(i)
            overridePendingTransition(0, 0)
        }
        
        // Chat / Messages
        val navChat = bottomNav.findViewById<android.view.View>(R.id.btnNavMessages)
        navChat?.setOnClickListener {
            val i = android.content.Intent(this, MentorMessagesActivity::class.java)
            startActivity(i)
            overridePendingTransition(0, 0)
        }
        
        // Profile
        val navProfile = bottomNav.findViewById<android.view.View>(R.id.btnNavProfile)
        navProfile?.setOnClickListener {
            startActivity(android.content.Intent(this, MentorProfileActivity::class.java))
            overridePendingTransition(0, 0)
        }
    }
}
