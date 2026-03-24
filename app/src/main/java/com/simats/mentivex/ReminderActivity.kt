package com.simats.mentivex

import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.*

class ReminderActivity : AppCompatActivity() {

    private lateinit var rvReminders: RecyclerView
    private lateinit var tvNoReminders: TextView
    private lateinit var fabAddReminder: FloatingActionButton
    private val remindersList = mutableListOf<ReminderData>()
    private lateinit var userEmail: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reminder)

        val toolbar = findViewById<Toolbar>(R.id.toolbarReminder)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        rvReminders = findViewById(R.id.rvReminders)
        tvNoReminders = findViewById(R.id.tvNoReminders)
        fabAddReminder = findViewById(R.id.fabAddReminder)

        rvReminders.layoutManager = LinearLayoutManager(this)
        
        val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
        userEmail = sharedPref.getString("user_email", "") ?: ""

        checkPermissions()
        fetchReminders()

        fabAddReminder.setOnClickListener {
            showTimePicker()
        }

        // Handle system back button to explicitly return Home
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val role = sharedPref.getString("user_role", "")
                val intent = if (role == "mentor") {
                    Intent(this@ReminderActivity, MentorHomeActivity::class.java)
                } else {
                    Intent(this@ReminderActivity, HomeActivity::class.java)
                }
                intent.flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                startActivity(intent)
                finish()
            }
        })
    }

    private fun fetchReminders() {
        if (userEmail.isEmpty()) return
        
        RetrofitClient.instance.getReminders(userEmail).enqueue(object : Callback<GetRemindersResponse> {
            override fun onResponse(call: Call<GetRemindersResponse>, response: Response<GetRemindersResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    remindersList.clear()
                    response.body()?.reminders?.let { remindersList.addAll(it) }
                    updateUI()
                }
            }
            override fun onFailure(call: retrofit2.Call<GetRemindersResponse>, t: Throwable) {
                Toast.makeText(this@ReminderActivity, "Failed to load reminders", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun showTimePicker() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        // First pick Date
        android.app.DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
            val date = String.format("%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay)
            
            // Then pick Time
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            val minute = calendar.get(Calendar.MINUTE)
            
            android.app.TimePickerDialog(this, { _, selectedHour, selectedMinute ->
                val time = String.format("%02d:%02d", selectedHour, selectedMinute)
                saveReminder(time, date)
            }, hour, minute, false).show()
            
        }, year, month, day).show()
    }

    private fun saveReminder(time: String, date: String) {
        if (userEmail.isEmpty()) {
            Toast.makeText(this, "Error: User email not found. Please log in again.", Toast.LENGTH_LONG).show()
            return
        }
        
        Toast.makeText(this, "Saving for: $userEmail", Toast.LENGTH_SHORT).show()
        
        val req = ReminderRequest(userEmail, time, date, "Session Reminder at $time")
        RetrofitClient.instance.addReminder(req).enqueue(object : Callback<GenericResponse> {
            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val formattedTime = formatTime12h(time)
                    Toast.makeText(this@ReminderActivity, "Reminder set for $date $formattedTime", Toast.LENGTH_SHORT).show()
                    fetchReminders()
                } else {
                    val errorMsg = try {
                        val errorBody = response.errorBody()?.string()
                        if (errorBody != null) {
                            @Suppress("DEPRECATION")
                            val json = com.google.gson.JsonParser().parse(errorBody).asJsonObject
                            json.get("error")?.asString ?: errorBody
                        } else {
                            response.body()?.error ?: "Unknown error"
                        }
                    } catch (e: Exception) {
                        "Error parsing response: ${e.message}"
                    }
                    Toast.makeText(this@ReminderActivity, "Failed: $errorMsg", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                Toast.makeText(this@ReminderActivity, "Network Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun formatTime12h(time24h: String): String {
        try {
            val parts = time24h.split(":")
            val hour = parts[0].toInt()
            val min = parts[1].toInt()
            val amPm = if (hour >= 12) "PM" else "AM"
            val hour12 = if (hour > 12) hour - 12 else if (hour == 0) 12 else hour
            return String.format("%d:%02d %s", hour12, min, amPm)
        } catch (e: Exception) {
            return time24h
        }
    }

    private fun scheduleLocalAlarm(reminderId: Int, time: String, date: String) {
        val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
        if (!sharedPref.getBoolean("notifications_enabled", true)) return

        try {
            val dateParts = date.split("-")
            val timeParts = time.split(":")
            
            val calendar = Calendar.getInstance().apply {
                set(Calendar.YEAR, dateParts[0].toInt())
                set(Calendar.MONTH, dateParts[1].toInt() - 1)
                set(Calendar.DAY_OF_MONTH, dateParts[2].toInt())
                set(Calendar.HOUR_OF_DAY, timeParts[0].toInt())
                set(Calendar.MINUTE, timeParts[1].toInt())
                set(Calendar.SECOND, 0)
            }

            if (calendar.timeInMillis <= System.currentTimeMillis()) return

            val alarmManager = getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager
            val intent = android.content.Intent(this, ReminderReceiver::class.java).apply {
                putExtra("message", "Upcoming session reminder!")
                putExtra("reminder_id", reminderId)
            }
            val pendingIntent = android.app.PendingIntent.getBroadcast(
                this, reminderId, intent, 
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )

            alarmManager.setExactAndAllowWhileIdle(
                android.app.AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun cancelLocalAlarm(reminderId: Int) {
        val alarmManager = getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager
        val intent = android.content.Intent(this, ReminderReceiver::class.java)
        val pendingIntent = android.app.PendingIntent.getBroadcast(
            this, reminderId, intent, 
            android.app.PendingIntent.FLAG_NO_CREATE or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }

    private fun updateUI() {
        if (remindersList.isEmpty()) {
            tvNoReminders.visibility = View.VISIBLE
            rvReminders.visibility = View.GONE
        } else {
            tvNoReminders.visibility = View.GONE
            rvReminders.visibility = View.VISIBLE
            
            if (rvReminders.adapter == null) {
                rvReminders.adapter = ReminderAdapter()
            } else {
                rvReminders.adapter?.notifyDataSetChanged()
            }
        }
    }

    private inner class ReminderAdapter : RecyclerView.Adapter<ReminderViewHolder>() {
        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ReminderViewHolder {
            val v = android.view.LayoutInflater.from(parent.context).inflate(R.layout.item_reminder, parent, false)
            return ReminderViewHolder(v)
        }

        override fun onBindViewHolder(holder: ReminderViewHolder, position: Int) {
            val rem = remindersList[position]
            holder.tvTime.text = formatTime12h(rem.reminder_time)
            holder.tvDate.text = rem.reminder_date
            holder.tvMsg.text = rem.message
            
            // Schedule
            scheduleLocalAlarm(rem.id, rem.reminder_time, rem.reminder_date)
            
            holder.btnDelete.setOnClickListener {
                deleteReminder(rem.id)
            }
        }

        override fun getItemCount() = remindersList.size
    }

    private class ReminderViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val tvTime: TextView = v.findViewById(R.id.tvReminderTime)
        val tvDate: TextView = v.findViewById(R.id.tvReminderDate)
        val tvMsg: TextView = v.findViewById(R.id.tvReminderMessage)
        val btnDelete: View = v.findViewById(R.id.btnDeleteReminder)
    }

    private fun deleteReminder(id: Int) {
        RetrofitClient.instance.deleteReminder(DeleteReminderRequest(id)).enqueue(object : Callback<GenericResponse> {
            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                if (response.isSuccessful) {
                    cancelLocalAlarm(id)
                    fetchReminders()
                }
            }
            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                Toast.makeText(this@ReminderActivity, "Failed to delete reminder", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun checkPermissions() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this, arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
        
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                try {
                    val intent = android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                    intent.data = android.net.Uri.parse("package:$packageName")
                    startActivity(intent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}
