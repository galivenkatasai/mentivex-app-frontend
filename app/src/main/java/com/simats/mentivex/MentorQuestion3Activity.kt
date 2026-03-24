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

class MentorQuestion3Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mentor_question3)

        val imgBack = findViewById<android.view.View>(R.id.imgBack)
        val btnContinue = findViewById<AppCompatButton>(R.id.btnContinue)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)
        val rgExperience = findViewById<RadioGroup>(R.id.rgExperience)

        progressBar.progress = 60
        tvStepIndicator.text = "Step 3 of 5"

        imgBack.setOnClickListener { finish() }

        btnContinue.setOnClickListener {
            val selectedId = rgExperience.checkedRadioButtonId
            if (selectedId != -1) {
                val selectedRadioButton = findViewById<RadioButton>(selectedId)
                val experience = selectedRadioButton.text.toString()

                val originalAnswers = intent.getStringArrayListExtra("ANSWERS") ?: ArrayList()
                val answers = ArrayList(originalAnswers)
                answers.add(experience)

                val nextIntent = Intent(this, MentorQuestion4Activity::class.java)
                nextIntent.putStringArrayListExtra("ANSWERS", answers)
                startActivity(nextIntent)
            } else {
                Toast.makeText(this, "Please select your experience", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
