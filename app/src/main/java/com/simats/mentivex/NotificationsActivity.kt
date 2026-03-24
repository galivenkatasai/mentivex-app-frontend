package com.simats.mentivex

import android.content.Context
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

class NotificationsActivity : AppCompatActivity() {

    private lateinit var rvNotifications: RecyclerView
    private lateinit var tvEmptyState: TextView
    private lateinit var imgBack: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)

        rvNotifications = findViewById(R.id.rvNotifications)
        tvEmptyState = findViewById(R.id.tvEmptyState)
        imgBack = findViewById(R.id.imgBack)

        rvNotifications.layoutManager = LinearLayoutManager(this)

        imgBack.setOnClickListener {
            finish()
        }

        fetchNotifications()
    }

    private fun fetchNotifications() {
        val sharedPref = getSharedPreferences("mentivex_user_prefs", Context.MODE_PRIVATE)
        val email = sharedPref.getString("user_email", null)

        if (email == null) {
            Toast.makeText(this, "User email not found", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Show loading via ProgressManager or simplistic toast? 
        // Let's use ProgressManager if available, or just proceed. 
        // ProgressManager.showProgress(this, "Loading...") // Optional

        RetrofitClient.instance.getNotifications(email).enqueue(object : Callback<NotificationResponse> {
            override fun onResponse(call: Call<NotificationResponse>, response: Response<NotificationResponse>) {
                // ProgressManager.dismissProgress()
                if (response.isSuccessful && response.body()?.notifications != null) {
                    val list = response.body()?.notifications!!
                    if (list.isNotEmpty()) {
                        rvNotifications.visibility = View.VISIBLE
                        tvEmptyState.visibility = View.GONE
                        rvNotifications.adapter = NotificationAdapter(list)
                    } else {
                        rvNotifications.visibility = View.GONE
                        tvEmptyState.visibility = View.VISIBLE
                    }
                } else {
                    Toast.makeText(this@NotificationsActivity, "Failed to load notifications", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<NotificationResponse>, t: Throwable) {
                // ProgressManager.dismissProgress()
                Toast.makeText(this@NotificationsActivity, "Network Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}

class NotificationAdapter(private val notifications: List<NotificationItem>) : 
    RecyclerView.Adapter<NotificationAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(android.R.id.text1)
        val tvMessage: TextView = view.findViewById(android.R.id.text2)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        // utilizing simple_list_item_2 for standard look without new layout
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = notifications[position]
        holder.tvTitle.text = item.title
        holder.tvMessage.text = "${item.message}\n${item.date}"
        
        // Styling tweaks if needed
        holder.tvTitle.setTextColor(android.graphics.Color.parseColor("#1E3A8A"))
        holder.tvMessage.setTextColor(android.graphics.Color.parseColor("#64748B"))
    }

    override fun getItemCount() = notifications.size
}
