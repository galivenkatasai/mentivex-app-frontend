package com.simats.mentivex

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class StartupReviewActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_startup_review)

        val imgBack = findViewById<View>(R.id.imgBack)
        val containerAnswers = findViewById<LinearLayout>(R.id.containerAnswers)
        val btnSubmit = findViewById<AppCompatButton>(R.id.btnSubmit)

        // Hardcoded Questions List for Startup to match
        val questions = arrayListOf(
            "What's your business idea?",
            "Business type?",
            "Industry?",
            "Startup budget range?",
            "Funding plan?",
            "Prior experience in this field?",
            "Risk tolerance?",
            "Do you have basic marketing knowledge?",
            "What is your 1-year goal?",
            "How soon do you want to launch?"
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
                Toast.makeText(this, "Submitting...", Toast.LENGTH_SHORT).show()
                btnSubmit.isEnabled = false

                val request = QuestionnaireRequest(email, answers, questions)
                RetrofitClient.instance.submitStartup(request).enqueue(object : retrofit2.Callback<GenericResponse> {
                     override fun onResponse(call: retrofit2.Call<GenericResponse>, response: retrofit2.Response<GenericResponse>) {
                        if (response.isSuccessful) {
                           // Save answers for persistence
                           val editor = sharedPreferences.edit()
                           editor.putString("user_answers_str", answers.joinToString("|"))
                           editor.putString("user_role", "business") // Using 'business' to match RoadmapModels (or correct to 'startup' if that's what backend uses, let's stick to 'business' or what Activity used)
                           // Wait, LoadingActivity passes "business" for Startup.
                           editor.apply()

                           val intent = android.content.Intent(this@StartupReviewActivity, LoadingActivity::class.java)
                           
                           intent.putExtra("user_type", "business")
                           intent.putStringArrayListExtra("QUESTIONS", questions)
                           intent.putStringArrayListExtra("ANSWERS", answers)
                           
                           startActivity(intent)
                           finish()
                        } else {
                            btnSubmit.isEnabled = true
                            Toast.makeText(this@StartupReviewActivity, "Failed: ${response.code()}", Toast.LENGTH_SHORT).show()
                        }
                    }

                    override fun onFailure(call: retrofit2.Call<GenericResponse>, t: Throwable) {
                        btnSubmit.isEnabled = true
                        Toast.makeText(this@StartupReviewActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                    }
                })
            } else {
                Toast.makeText(this, "User email not found. Please login again.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
