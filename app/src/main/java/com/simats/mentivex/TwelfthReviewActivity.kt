package com.simats.mentivex

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class TwelfthReviewActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_twelfth_review)

        val imgBack = findViewById<View>(R.id.imgBack)
        val containerAnswers = findViewById<LinearLayout>(R.id.containerAnswers)
        val btnSubmit = findViewById<AppCompatButton>(R.id.btnSubmit)

        val questions = arrayListOf(
            "What stream did you complete in 12th?",
            "What was your percentage range?",
            "Tell us your career goal",
            "Which field interests you most?",
            "What matters most to you?",
            "What are your strongest skills?",
            "Have you learned any extra skills?",
            "Preferred location?",
            "How clear are you about your career goal?",
            "How many hours per day can you dedicate?"
        )
        
        val answers = intent.getStringArrayListExtra("ANSWERS") ?: arrayListOf()
        
        // Populate List
        for (i in questions.indices) {
            val qText = questions.getOrElse(i) { "Question ${i + 1}" }
            val aText = answers.getOrElse(i) { "No Answer Selected" }

            val itemLayout = LinearLayout(this)
            itemLayout.orientation = LinearLayout.VERTICAL
            itemLayout.setPadding(0, 0, 0, 32)

            val tvQ = TextView(this)
            tvQ.text = "${i + 1}. $qText"
            tvQ.textSize = 16f
            tvQ.setTypeface(null, android.graphics.Typeface.BOLD)
            tvQ.setTextColor(resources.getColor(android.R.color.black, theme))
            
            val tvA = TextView(this)
            tvA.text = aText
            tvA.textSize = 16f
            tvA.setTextColor(resources.getColor(com.google.android.material.R.color.material_grey_600, theme))
            tvA.setPadding(0, 8, 0, 0)

            itemLayout.addView(tvQ)
            itemLayout.addView(tvA)
            containerAnswers.addView(itemLayout)
            
            val separator = View(this)
            separator.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 
                2
            )
            separator.setBackgroundColor(resources.getColor(android.R.color.darker_gray, theme))
            separator.alpha = 0.2f
            
            if (i < questions.size - 1) {
                val params = separator.layoutParams as LinearLayout.LayoutParams
                params.setMargins(0, 0, 0, 32)
                itemLayout.addView(separator) 
            }
        }

        imgBack.setOnClickListener {
            finish()
        }

        btnSubmit.setOnClickListener {
            val sharedPreferences = getSharedPreferences("mentivex_user_prefs", MODE_PRIVATE)
            val email = sharedPreferences.getString("user_email", null)

            if (email != null) {
                // Show primitive progress (blocking UI for simplicity or use a ProgressBar)
                Toast.makeText(this, "Submitting...", Toast.LENGTH_SHORT).show()
                btnSubmit.isEnabled = false

                // answers is ArrayList<String>, questions is ArrayList<String>
                val request = QuestionnaireRequest(email, answers, questions)
                RetrofitClient.instance.submitTwelfth(request).enqueue(object : retrofit2.Callback<GenericResponse> {
                    override fun onResponse(call: retrofit2.Call<GenericResponse>, response: retrofit2.Response<GenericResponse>) {
                        if (response.isSuccessful) {
                           // Suppress Toast to prevent bleeding into loading screen
                           
                           // Save answers for persistence
                           val editor = sharedPreferences.edit()
                           editor.putString("user_answers_str", answers.joinToString("|"))
                           editor.putString("user_role", "12th")
                           editor.apply()

                           val intent = android.content.Intent(this@TwelfthReviewActivity, LoadingActivity::class.java)
                           
                           // Pass User Type
                           intent.putExtra("user_type", "12th")
                           intent.putStringArrayListExtra("QUESTIONS", questions)
                           intent.putStringArrayListExtra("ANSWERS", answers)
                           // No roadmap data to pass, but LoadingActivity will handle it (or RoadmapActivity will show fallback)

                           startActivity(intent)
                           finish()
                        } else {
                            btnSubmit.isEnabled = true
                            Toast.makeText(this@TwelfthReviewActivity, "Failed: ${response.code()}", Toast.LENGTH_SHORT).show()
                        }
                    }

                    override fun onFailure(call: retrofit2.Call<GenericResponse>, t: Throwable) {
                        btnSubmit.isEnabled = true
                        Toast.makeText(this@TwelfthReviewActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                    }
                })
            } else {
                Toast.makeText(this, "User email not found. Please login again.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
