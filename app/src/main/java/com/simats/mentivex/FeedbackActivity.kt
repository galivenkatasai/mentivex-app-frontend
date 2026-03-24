package com.simats.mentivex

import android.content.Context
import android.os.Bundle
import android.widget.RatingBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class FeedbackActivity : AppCompatActivity() {

    private lateinit var rateeEmail: String
    private lateinit var raterEmail: String
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_feedback)
        
        // Retrieve emails passed from VideoCallActivity
        rateeEmail = intent.getStringExtra("RATEE_EMAIL") ?: ""
        val prefs = getSharedPreferences("mentivex_user_prefs", Context.MODE_PRIVATE)
        raterEmail = prefs.getString("user_email", "") ?: ""

        val ratingBar = findViewById<RatingBar>(R.id.ratingBar)
        val etFeedback = findViewById<TextInputEditText>(R.id.etFeedback)
        val btnSubmit = findViewById<MaterialButton>(R.id.btnSubmitFeedback)
        val btnSkip = findViewById<TextView>(R.id.btnSkipFeedback)

        btnSkip.setOnClickListener {
            // If they skip, just finish the activity (which returns them to where they were before the call)
            finish()
        }

        btnSubmit.setOnClickListener {
            val rating = ratingBar.rating
            val feedback = etFeedback.text.toString().trim()
            
            if (rateeEmail.isEmpty() || raterEmail.isEmpty()) {
                Toast.makeText(this, "Session info unavailable, skipping feedback.", Toast.LENGTH_SHORT).show()
                finish()
                return@setOnClickListener
            }

            submitFeedback(raterEmail, rateeEmail, rating, feedback)
        }
    }

    private fun submitFeedback(rater: String, ratee: String, rating: Float, feedback: String) {
        ProgressManager.showProgress(this, "Submitting Feedback...")
        val request = SubmitFeedbackRequest(rater, ratee, rating, feedback)
        // Wait, the API endpoint needs to be added to RetrofitClient first! I'll add it.
        RetrofitClient.instance.submitFeedback(request).enqueue(object : Callback<GenericResponse> {
            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                ProgressManager.dismissProgress()
                if (response.isSuccessful) {
                    Toast.makeText(this@FeedbackActivity, "Thank you for your feedback!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@FeedbackActivity, "Failed to submit feedback", Toast.LENGTH_SHORT).show()
                }
                finish()
            }
            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                ProgressManager.dismissProgress()
                Toast.makeText(this@FeedbackActivity, "Network Error", Toast.LENGTH_SHORT).show()
                finish()
            }
        })
    }
}
