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

class MentorRequestsActivity : AppCompatActivity() {

    private lateinit var llPendingRequests: LinearLayout
    private lateinit var tvNoRequests: TextView
    private lateinit var mentorEmail: String
    
    private val reqPollHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var reqPollRunnable: Runnable? = null
    private var isReqPolling = false
    private var currentRequestIds = setOf<Int>()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mentor_requests)

        llPendingRequests = findViewById(R.id.llPendingRequests)
        tvNoRequests = findViewById(R.id.tvNoRequests)

        val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
        mentorEmail = sharedPref.getString("user_email", "") ?: ""
        
        setupNavigation()

        if (mentorEmail.isNotEmpty()) {
            fetchPendingRequests()
        } else {
            Toast.makeText(this, "Error: Mentor email not found.", Toast.LENGTH_SHORT).show()
        }
        setupReqPolling()
    }

    private fun setupReqPolling() {
        reqPollRunnable = object : Runnable {
            override fun run() {
                if (isReqPolling) {
                    fetchPendingRequestsSilent()
                    reqPollHandler.postDelayed(this, 3000) // Poll every 3 seconds
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        isReqPolling = true
        reqPollRunnable?.let { reqPollHandler.post(it) }
    }

    override fun onStop() {
        super.onStop()
        isReqPolling = false
        reqPollRunnable?.let { reqPollHandler.removeCallbacks(it) }
    }


    private fun fetchPendingRequests() {
        
        RetrofitClient.instance.getRequests(mentorEmail, "mentor").enqueue(object : retrofit2.Callback<GetRequestsResponse> {
            override fun onResponse(call: retrofit2.Call<GetRequestsResponse>, response: retrofit2.Response<GetRequestsResponse>) {
                llPendingRequests.removeAllViews()

                if (response.isSuccessful && response.body()?.status == "success") {
                    val requests = response.body()?.requests ?: emptyList()
                    val pendingRequests = requests.filter { it.status == "PENDING" }.distinctBy { it.student_email }
                    if (pendingRequests.isEmpty()) {
                        tvNoRequests.visibility = View.VISIBLE
                        llPendingRequests.visibility = View.GONE
                    } else {
                        tvNoRequests.visibility = View.GONE
                        llPendingRequests.visibility = View.VISIBLE
                        for (req in pendingRequests) {
                            val cardView = layoutInflater.inflate(R.layout.item_mentor_request, llPendingRequests, false)
                            val tvStudentName = cardView.findViewById<TextView>(R.id.tvStudentName)
                            val tvStudentGoal = cardView.findViewById<TextView>(R.id.tvStudentGoal)
                            val tvStudentDomain = cardView.findViewById<TextView>(R.id.tvStudentDomain)
                            val ivProfile = cardView.findViewById<android.widget.ImageView>(R.id.imgReqAvatar)
                            val btnAccept = cardView.findViewById<android.widget.Button>(R.id.btnAccept)
                            val btnReject = cardView.findViewById<android.widget.Button>(R.id.btnReject)
                            
                            val rawGoal = req.student_goal ?: "Learning"
                            val cleanGoal = rawGoal.replace("Goal: ", "").replace("Idea: ", "")
                            
                            tvStudentName.text = req.student_name ?: req.student_email.split("@")[0]
                            tvStudentGoal.text = "Goal: $cleanGoal"
                            tvStudentDomain.text = "Current Status: ${req.student_role ?: "Student"}"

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
                            
                            btnAccept.setOnClickListener { updateRequestStatus(req.id, "ACCEPTED") }
                            btnReject.setOnClickListener { updateRequestStatus(req.id, "DECLINED") }
                            
                            llPendingRequests.addView(cardView)
                        }
                    }
                } else {
                    tvNoRequests.visibility = View.VISIBLE
                    tvNoRequests.text = "Failed to load requests."
                }
            }

            override fun onFailure(call: retrofit2.Call<GetRequestsResponse>, t: Throwable) {
                tvNoRequests.visibility = View.VISIBLE
                tvNoRequests.text = "Network error: ${t.message}"
            }
        })
    }

    private fun fetchPendingRequestsSilent() {
        RetrofitClient.instance.getRequests(mentorEmail, "mentor").enqueue(object : retrofit2.Callback<GetRequestsResponse> {
            override fun onResponse(call: retrofit2.Call<GetRequestsResponse>, response: retrofit2.Response<GetRequestsResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val requests = response.body()?.requests ?: emptyList()
                    val pendingRequests = requests.filter { it.status == "PENDING" }.distinctBy { it.student_email }
                    val newRequestIds = pendingRequests.map { it.id }.toSet()
                    if (newRequestIds != currentRequestIds) {
                        currentRequestIds = newRequestIds
                        fetchPendingRequests() // Only rebuild UI if there is a change
                    }
                }
            }
            override fun onFailure(call: retrofit2.Call<GetRequestsResponse>, t: Throwable) {}
        })
    }


    private fun updateRequestStatus(requestId: Int, status: String) {
        ProgressManager.showProgress(this, "Updating...")
        val updateReq = UpdateMentorRequest(requestId, status)
        
        RetrofitClient.instance.updateRequest(updateReq).enqueue(object : retrofit2.Callback<GenericResponse> {
            override fun onResponse(call: retrofit2.Call<GenericResponse>, response: retrofit2.Response<GenericResponse>) {
                ProgressManager.dismissProgress()
                if (response.isSuccessful && response.body()?.status == "success") {
                    Toast.makeText(this@MentorRequestsActivity, "Request $status", Toast.LENGTH_SHORT).show()
                    fetchPendingRequests()
                } else {
                    Toast.makeText(this@MentorRequestsActivity, "Failed to update.", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: retrofit2.Call<GenericResponse>, t: Throwable) {
                ProgressManager.dismissProgress()
                Toast.makeText(this@MentorRequestsActivity, "Network error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun setupNavigation() {
        val bottomNav = findViewById<android.view.View>(R.id.bottomNavigation)
        
        bottomNav.findViewById<ImageView>(R.id.ivNavRequests)?.imageTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1A237E"))
        bottomNav.findViewById<TextView>(R.id.tvNavRequests)?.setTextColor(Color.parseColor("#1A237E"))

        val navDashboard = bottomNav.findViewById<android.view.View>(R.id.btnNavDashboard)
        navDashboard?.setOnClickListener {
            val i = Intent(this, MentorHomeActivity::class.java)
            startActivity(i)
            overridePendingTransition(0, 0)
            finish()
        }
        
        val navRequests = bottomNav.findViewById<android.view.View>(R.id.btnNavRequests)
        navRequests?.setOnClickListener {
            Toast.makeText(this, "Already on Requests", Toast.LENGTH_SHORT).show()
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
            val i = Intent(this, MentorProfileActivity::class.java)
            startActivity(i)
            overridePendingTransition(0, 0)
            finish()
        }
    }
}
