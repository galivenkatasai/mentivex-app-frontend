package com.simats.mentivex

import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

import android.util.Log
import android.content.Context
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class LoadingActivity : AppCompatActivity() {

    private val subTexts = listOf(
        "Analyzing your skills...",
        "Matching with industry trends...",
        "Creating personalized milestones...",
        "Finalizing your roadmap..."
    )
    private var currentIndex = 0
    private lateinit var tvSubLoading: TextView
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_loading)

        tvSubLoading = findViewById(R.id.tvSubLoading)

        startTextCycling()

        val sharedPreferences = getSharedPreferences("mentivex_user_prefs", Context.MODE_PRIVATE)
        val email = sharedPreferences.getString("user_email", null)

        val startTime = System.currentTimeMillis()
        if (email != null) {
            val request = GenerateRoadmapRequest(email)
            RetrofitClient.instance.generateRoadmap(request).enqueue(object : Callback<RoadmapApiResponse> {
                override fun onResponse(call: Call<RoadmapApiResponse>, response: Response<RoadmapApiResponse>) {
                    if (!response.isSuccessful) {
                        Log.e("LoadingActivity", "API Error: ${response.code()}")
                    }
                    val elapsed = System.currentTimeMillis() - startTime
                    val delay = if (elapsed < 2000) 2000 - elapsed else 0L
                    handler.postDelayed({ launchTargetActivity() }, delay)
                }

                override fun onFailure(call: Call<RoadmapApiResponse>, t: Throwable) {
                    Log.e("LoadingActivity", "Network Request Failed: ${t.message}")
                    val elapsed = System.currentTimeMillis() - startTime
                    val delay = if (elapsed < 2000) 2000 - elapsed else 0L
                    handler.postDelayed({ launchTargetActivity() }, delay)
                }
            })
        } else {
            // Fallback if email is missing
            handler.postDelayed({ launchTargetActivity() }, 2000)
        }
    }

    private fun launchTargetActivity() {
        try {
            // Redirect to RoadmapActivity
            val intent = Intent(this, RoadmapActivity::class.java)
            
            // Pass user type just in case Home needs it, though it likely uses SharedPrefs
            if (getIntent().hasExtra("user_type")) intent.putExtra("user_type", getIntent().getStringExtra("user_type"))
            if (getIntent().hasExtra("QUESTIONS")) intent.putStringArrayListExtra("QUESTIONS", getIntent().getStringArrayListExtra("QUESTIONS"))
            if (getIntent().hasExtra("ANSWERS")) intent.putStringArrayListExtra("ANSWERS", getIntent().getStringArrayListExtra("ANSWERS"))
            
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish()
        } catch (e: Exception) {
            e.printStackTrace()
            android.widget.Toast.makeText(this, "Error loading: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
            // Fallback to Main if crash
             val intent = Intent(this, MainActivity::class.java)
             startActivity(intent)
        }
    }

    private fun startTextCycling() {
        val runnable = object : Runnable {
            override fun run() {
                if (currentIndex < subTexts.size) {
                    // Fade out
                    val fadeOut = ObjectAnimator.ofFloat(tvSubLoading, "alpha", 1f, 0f)
                    fadeOut.duration = 300
                    fadeOut.start()

                    handler.postDelayed({
                        tvSubLoading.text = subTexts[currentIndex]
                        currentIndex = (currentIndex + 1) % subTexts.size
                        
                        // Fade in
                        val fadeIn = ObjectAnimator.ofFloat(tvSubLoading, "alpha", 0f, 1f)
                        fadeIn.duration = 300
                        fadeIn.start()
                    }, 300)

                    handler.postDelayed(this, 1200) // Change text every 1.2 seconds
                }
            }
        }
        handler.post(runnable)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }
}
