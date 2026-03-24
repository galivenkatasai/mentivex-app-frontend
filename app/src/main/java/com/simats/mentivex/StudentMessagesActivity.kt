package com.simats.mentivex

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class StudentMessagesActivity : AppCompatActivity() {

    private lateinit var rvRequests: RecyclerView
    private lateinit var tvNoRequests: TextView
    private var studentEmail: String = ""

    private val msgListPollHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var msgListPollRunnable: Runnable? = null
    private var isMsgListPolling = false
    private var currentRequestsHash = 0


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_messages)

        rvRequests = findViewById(R.id.rvStudentRequests)
        tvNoRequests = findViewById(R.id.tvNoRequests)
        
        rvRequests.layoutManager = LinearLayoutManager(this)

        val sharedPref = getSharedPreferences("mentivex_user_prefs", MODE_PRIVATE)
        studentEmail = sharedPref.getString("user_email", "") ?: ""

        setupNavigation()
        fetchRequests()
        setupPolling()
    }
    
    private fun setupPolling() {
        msgListPollRunnable = object : Runnable {
            override fun run() {
                if (isMsgListPolling) {
                    fetchRequestsSilent()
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
        fetchRequests()
    }


    private fun fetchRequests() {
        if (studentEmail.isEmpty()) return

        RetrofitClient.instance.getRequests(studentEmail, "student").enqueue(object : Callback<GetRequestsResponse> {
            override fun onResponse(call: Call<GetRequestsResponse>, response: Response<GetRequestsResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val requests = response.body()?.requests ?: emptyList()
                    if (requests.isEmpty()) {
                        tvNoRequests.visibility = View.VISIBLE
                        rvRequests.visibility = View.GONE
                    } else {
                        tvNoRequests.visibility = View.GONE
                        rvRequests.visibility = View.VISIBLE
                        rvRequests.adapter = RequestAdapter(requests)
                    }
                } else {
                    Toast.makeText(this@StudentMessagesActivity, "Failed to load requests", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<GetRequestsResponse>, t: Throwable) {
                Toast.makeText(this@StudentMessagesActivity, "Network Error", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun fetchRequestsSilent() {
        if (studentEmail.isEmpty()) return

        RetrofitClient.instance.getRequests(studentEmail, "student").enqueue(object : Callback<GetRequestsResponse> {
            override fun onResponse(call: Call<GetRequestsResponse>, response: Response<GetRequestsResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val requests = response.body()?.requests ?: emptyList()
                    val newHash = requests.hashCode()
                    if (newHash != currentRequestsHash) {
                        currentRequestsHash = newHash
                        fetchRequests()
                    }
                }
            }
            override fun onFailure(call: Call<GetRequestsResponse>, t: Throwable) {}
        })
    }


    private fun setupNavigation() {
        val bottomNav = findViewById<View>(R.id.bottomNavigation)
        
        bottomNav.findViewById<View>(R.id.btnNavHome).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }
        bottomNav.findViewById<View>(R.id.btnNavRoadmap).setOnClickListener {
            startActivity(Intent(this, RoadmapActivity::class.java))
            finish()
        }
        bottomNav.findViewById<View>(R.id.btnNavMentors).setOnClickListener {
            startActivity(Intent(this, MentorsActivity::class.java))
            finish()
        }
        bottomNav.findViewById<View>(R.id.btnNavChat).setOnClickListener {
            // Already here
        }
        bottomNav.findViewById<View>(R.id.btnNavProfile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }
        
        // Highlight active tab
        bottomNav.findViewById<ImageView>(R.id.ivNavChat)?.imageTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1A237E"))
        bottomNav.findViewById<TextView>(R.id.tvNavChat)?.setTextColor(Color.parseColor("#1A237E"))
    }

    inner class RequestAdapter(private val requests: List<MentorshipRequest>) : RecyclerView.Adapter<RequestViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RequestViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_student_mentor_request, parent, false)
            return RequestViewHolder(v)
        }

        override fun onBindViewHolder(holder: RequestViewHolder, position: Int) {
            val req = requests[position]
            holder.tvName.text = req.mentor_name ?: req.mentor_email.split("@")[0]
            
            // Map status text to design
            holder.tvStatus.text = when(req.status) {
                "ACCEPTED" -> "Mentorship in Progress"
                "DECLINED" -> "Request Declined"
                "PENDING" -> "Request Pending"
                else -> req.status
            }

            // Map status color
            when(req.status) {
                "ACCEPTED" -> holder.tvStatus.setTextColor(Color.parseColor("#94A3B8")) // Grey like screenshot
                "DECLINED" -> holder.tvStatus.setTextColor(Color.parseColor("#EF4444"))
                else -> holder.tvStatus.setTextColor(Color.parseColor("#F59E0B"))
            }

            // Profile Photo
            if (!req.mentor_photo.isNullOrEmpty()) {
                try {
                    val decodedBytes = android.util.Base64.decode(req.mentor_photo, android.util.Base64.DEFAULT)
                    val bitmap = android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                    holder.ivProfile.setImageBitmap(bitmap)
                    holder.ivProfile.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                } catch (e: Exception) {
                    holder.ivProfile.setImageResource(R.drawable.ic_avatar_default)
                }
            } else {
                holder.ivProfile.setImageResource(R.drawable.ic_avatar_default)
            }

            // Unread Badge
            if (req.unread_count != null && req.unread_count > 0) {
                holder.tvUnreadBadge.visibility = View.VISIBLE
                holder.tvUnreadBadge.text = req.unread_count.toString()
            } else {
                holder.tvUnreadBadge.visibility = View.GONE
            }

            holder.itemView.setOnClickListener {
                val intent = Intent(this@StudentMessagesActivity, ChatActivity::class.java)
                intent.putExtra("mentor_email", req.mentor_email)
                startActivity(intent)
            }
        }

        override fun getItemCount() = requests.size
    }

    class RequestViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val tvName: TextView = v.findViewById(R.id.tvMentorName)
        val tvStatus: TextView = v.findViewById(R.id.tvRequestStatus)
        val tvUnreadBadge: TextView = v.findViewById(R.id.tvUnreadBadge)
        val ivProfile: android.widget.ImageView = v.findViewById(R.id.ivMentorProfile)
    }
}
