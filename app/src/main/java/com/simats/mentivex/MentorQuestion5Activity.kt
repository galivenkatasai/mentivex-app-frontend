package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class MentorQuestion5Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mentor_question5)

        val imgBack = findViewById<android.view.View>(R.id.imgBack)
        val btnSubmit = findViewById<AppCompatButton>(R.id.btnSubmit)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)
        val rgMentoring = findViewById<RadioGroup>(R.id.rgMentoring)

        progressBar.progress = 100
        tvStepIndicator.text = "Step 5 of 5"

        imgBack.setOnClickListener { finish() }

        btnSubmit.setOnClickListener {
            val selectedId = rgMentoring.checkedRadioButtonId
            if (selectedId != -1) {
                val selectedRadioButton = findViewById<RadioButton>(selectedId)
                val mentoringExperience = selectedRadioButton.text.toString()

                val originalAnswers = intent.getStringArrayListExtra("ANSWERS") ?: ArrayList()
                val answers = ArrayList(originalAnswers)
                answers.add(mentoringExperience)

                submitAnswersAndNavigate(answers)
            } else {
                Toast.makeText(this, "Please select an option", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun submitAnswersAndNavigate(answers: ArrayList<String>) {
        ProgressManager.showProgress(this, "Setting up Dashboard...")
        
        val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
        val email = sharedPref.getString("user_email", "") ?: ""

        val request = QuestionnaireRequest(
            email = email,
            answers = answers,
            questions = listOf(
                "Job Role",
                "Top Skills",
                "Years of Experience",
                "Target Mentees",
                "Mentoring Experience"
            )
        )
        
        if (answers.size >= 4) {
             sharedPref.edit().apply {
                 putString("mentor_job_role", answers[0])
                 putString("mentor_experience", answers[2])
                 putString("mentor_target_mentees", answers[3])
             }.apply()
        }

        RetrofitClient.instance.submitMentor(request).enqueue(object : retrofit2.Callback<GenericResponse> {
            override fun onResponse(call: retrofit2.Call<GenericResponse>, response: retrofit2.Response<GenericResponse>) {
                ProgressManager.dismissProgress()
                if (response.isSuccessful) {
                    sharedPref.edit().putBoolean("is_questionnaire_completed", true).apply()
                    Toast.makeText(this@MentorQuestion5Activity, "Profile completed successfully!", Toast.LENGTH_SHORT).show()
                    val intent = Intent(this@MentorQuestion5Activity, MentorHomeActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                } else {
                    val errorMsg = response.errorBody()?.string() ?: "Unknown Error"
                    Toast.makeText(this@MentorQuestion5Activity, "Failed to submit profile: $errorMsg", Toast.LENGTH_LONG).show()
                }
            }

            override fun onFailure(call: retrofit2.Call<GenericResponse>, t: Throwable) {
                ProgressManager.dismissProgress()
                Toast.makeText(this@MentorQuestion5Activity, "Network Error: ${t.message}", Toast.LENGTH_LONG).show()
            }
        })
    }
}
