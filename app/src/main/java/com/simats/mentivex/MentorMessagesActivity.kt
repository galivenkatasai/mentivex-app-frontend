package com.simats.mentivex

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MentorMessagesActivity : AppCompatActivity() {

    private lateinit var llActiveMentees: LinearLayout
    private lateinit var tvNoActiveMentees: TextView
    private lateinit var mentorEmail: String
    
    private val msgListPollHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var msgListPollRunnable: Runnable? = null
    private var isMsgListPolling = false
    private var currentRequestsHash = 0


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mentor_messages)

        llActiveMentees = findViewById(R.id.llActiveMentees)
        tvNoActiveMentees = findViewById(R.id.tvNoActiveMentees)

        val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
        mentorEmail = sharedPref.getString("user_email", "") ?: ""
        
        setupNavigation()

        if (mentorEmail.isNotEmpty()) {
            fetchActiveMentees()
        } else {
            Toast.makeText(this, "Error: Mentor email not found.", Toast.LENGTH_SHORT).show()
        }
        setupPolling()
    }
    
    private fun setupPolling() {
        msgListPollRunnable = object : Runnable {
            override fun run() {
                if (isMsgListPolling) {
                    fetchActiveMenteesSilent()
                    msgListPollHandler.postDelayed(this, 3000)
                }
            }
        }
    }
    
    override fun onStart() {
        super.onStart()
        isMsgListPolling = true
        msgListPollRunnable?.let { msgListPollHandler.post(it) }
    }

    override fun onStop() {
        super.onStop()
        isMsgListPolling = false
        msgListPollRunnable?.let { msgListPollHandler.removeCallbacks(it) }
    }


    override fun onResume() {
        super.onResume()
        if (mentorEmail.isNotEmpty()) {
            fetchActiveMentees()
        }
    }

    private fun fetchActiveMentees() {
        
        RetrofitClient.instance.getRequests(mentorEmail, "mentor").enqueue(object : retrofit2.Callback<GetRequestsResponse> {
            override fun onResponse(call: retrofit2.Call<GetRequestsResponse>, response: retrofit2.Response<GetRequestsResponse>) {
                llActiveMentees.removeAllViews()

                if (response.isSuccessful && response.body()?.status == "success") {
                    val requests = response.body()?.requests ?: emptyList()
                    val activeMentees = requests.filter { it.status == "ACCEPTED" }.distinctBy { it.student_email }
                    
                    if (activeMentees.isEmpty()) {
                        tvNoActiveMentees.visibility = View.VISIBLE
                        llActiveMentees.visibility = View.GONE
                    } else {
                        tvNoActiveMentees.visibility = View.GONE
                        llActiveMentees.visibility = View.VISIBLE
                        
                        for (req in activeMentees) {
                            val cardView = layoutInflater.inflate(R.layout.item_active_mentee, llActiveMentees, false)
                            val tvActiveName = cardView.findViewById<TextView>(R.id.tvActiveName)
                            val tvUnreadBadge = cardView.findViewById<TextView>(R.id.tvUnreadBadge)
                            val ivProfile = cardView.findViewById<android.widget.ImageView>(R.id.imgActiveAvatar)
                            
                            tvActiveName.text = req.student_name ?: req.student_email.split("@")[0]
                            
                            // Profile Photo
                            if (!req.student_photo.isNullOrEmpty()) {
                                try {
                                    val decodedBytes = android.util.Base64.decode(req.student_photo, android.util.Base64.DEFAULT)
                                    val bitmap = android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                                    ivProfile.setImageBitmap(bitmap)
                                    ivProfile.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                                    ivProfile.imageTintList = null
                                } catch (e: Exception) {
                                    ivProfile.setImageResource(R.drawable.ic_avatar_default)
                                    ivProfile.imageTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1A237E"))
                                }
                            } else {
                                ivProfile.setImageResource(R.drawable.ic_avatar_default)
                                ivProfile.imageTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1A237E"))
                            }
                            
                            if (req.unread_count != null && req.unread_count > 0) {
                                tvUnreadBadge.visibility = View.VISIBLE
                                tvUnreadBadge.text = req.unread_count.toString()
                            } else {
                                tvUnreadBadge.visibility = View.GONE
                            }
                            
                            cardView.setOnClickListener {
                                val i = Intent(this@MentorMessagesActivity, ChatActivity::class.java)
                                i.putExtra("student_email", req.student_email)
                                startActivity(i)
                            }
                            
                            llActiveMentees.addView(cardView)
                        }
                    }
                } else {
                    tvNoActiveMentees.visibility = View.VISIBLE
                    tvNoActiveMentees.text = "Failed to load active mentees."
                }
            }

            override fun onFailure(call: retrofit2.Call<GetRequestsResponse>, t: Throwable) {
                tvNoActiveMentees.visibility = View.VISIBLE
                tvNoActiveMentees.text = "Network error: ${t.message}"
            }
        })
    }
    
    private fun fetchActiveMenteesSilent() {
        RetrofitClient.instance.getRequests(mentorEmail, "mentor").enqueue(object : retrofit2.Callback<GetRequestsResponse> {
            override fun onResponse(call: retrofit2.Call<GetRequestsResponse>, response: retrofit2.Response<GetRequestsResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val requests = response.body()?.requests ?: emptyList()
                    val activeMentees = requests.filter { it.status == "ACCEPTED" }.distinctBy { it.student_email }
                    val newHash = activeMentees.hashCode()
                    
                    if (newHash != currentRequestsHash) {
                        currentRequestsHash = newHash
                        fetchActiveMentees()
                    }
                }
            }
            override fun onFailure(call: retrofit2.Call<GetRequestsResponse>, t: Throwable) {}
        })
    }


    private fun setupNavigation() {
        val bottomNav = findViewById<android.view.View>(R.id.bottomNavigation)
        
        // Highlight active tab
        bottomNav.findViewById<ImageView>(R.id.ivNavMessages)?.imageTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1A237E"))
        bottomNav.findViewById<TextView>(R.id.tvNavMessages)?.setTextColor(Color.parseColor("#1A237E"))

        val navDashboard = bottomNav.findViewById<android.view.View>(R.id.btnNavDashboard)
        navDashboard?.setOnClickListener {
            val i = Intent(this, MentorHomeActivity::class.java)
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
             Toast.makeText(this, "Already on Messages", Toast.LENGTH_SHORT).show()
        }
        
        val navProfile = bottomNav.findViewById<android.view.View>(R.id.btnNavProfile)
        navProfile?.setOnClickListener {
            val i = Intent(this, MentorProfileActivity::class.java)
            startActivity(i)
            overridePendingTransition(0, 0)
            finish()
        }
    }
}
