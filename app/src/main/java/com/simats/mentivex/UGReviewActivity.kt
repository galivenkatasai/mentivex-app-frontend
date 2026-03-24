package com.simats.mentivex

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class UGReviewActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ug_review)

        val imgBack = findViewById<View>(R.id.imgBack)
        val containerAnswers = findViewById<LinearLayout>(R.id.containerAnswers)
        val btnSubmit = findViewById<AppCompatButton>(R.id.btnSubmit)

        val questions = arrayListOf(
            "Degree & specialization?",
            "CGPA / Percentage?",
            "What is your main goal?",
            "Preferred domain?",
            "Do you need immediate income?",
            "Rate your current skill level",
            "Do you have internship or project experience?",
            "Do you have a portfolio or resume ready?",
            "How long can you dedicate for the preparation?",
            "Hours per week for upskilling?"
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
                RetrofitClient.instance.submitUG(request).enqueue(object : retrofit2.Callback<GenericResponse> {
                    override fun onResponse(call: retrofit2.Call<GenericResponse>, response: retrofit2.Response<GenericResponse>) {
                        if (response.isSuccessful) {
                           // Suppress Toast to prevent bleeding into loading screen
                           val editor = sharedPreferences.edit()
                           editor.putString("user_answers_str", answers.joinToString("|"))
                           editor.putString("user_role", "ug")
                           editor.apply()

                           val intent = android.content.Intent(this@UGReviewActivity, LoadingActivity::class.java)
                           
                           intent.putExtra("user_type", "ug")
                           intent.putStringArrayListExtra("QUESTIONS", questions)
                           intent.putStringArrayListExtra("ANSWERS", answers)
                           
                           startActivity(intent)
                           finish()
                        } else {
                            btnSubmit.isEnabled = true
                            Toast.makeText(this@UGReviewActivity, "Failed: ${response.code()}", Toast.LENGTH_SHORT).show()
                        }
                    }

                    override fun onFailure(call: retrofit2.Call<GenericResponse>, t: Throwable) {
                        btnSubmit.isEnabled = true
                        Toast.makeText(this@UGReviewActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                    }
                })
            } else {
                Toast.makeText(this, "User email not found. Please login again.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
