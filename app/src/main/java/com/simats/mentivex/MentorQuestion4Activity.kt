package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.widget.CheckBox
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class MentorQuestion4Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mentor_question4)

        val imgBack = findViewById<android.view.View>(R.id.imgBack)
        val btnContinue = findViewById<AppCompatButton>(R.id.btnContinue)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)
        
        val cb12th = findViewById<CheckBox>(R.id.cb12th)
        val cbUG = findViewById<CheckBox>(R.id.cbUG)
        val cbBusiness = findViewById<CheckBox>(R.id.cbBusiness)

        progressBar.progress = 80
        tvStepIndicator.text = "Step 4 of 5"

        imgBack.setOnClickListener { finish() }

        btnContinue.setOnClickListener {
            val selectedMentees = mutableListOf<String>()
            if (cb12th.isChecked) selectedMentees.add("12th Students")
            if (cbUG.isChecked) selectedMentees.add("UG Graduates")
            if (cbBusiness.isChecked) selectedMentees.add("Business Founders")

            if (selectedMentees.isNotEmpty()) {
                val originalAnswers = intent.getStringArrayListExtra("ANSWERS") ?: ArrayList()
                val answers = ArrayList(originalAnswers)
                answers.add(selectedMentees.joinToString(", "))

                val nextIntent = Intent(this, MentorQuestion5Activity::class.java)
                nextIntent.putStringArrayListExtra("ANSWERS", answers)
                startActivity(nextIntent)
            } else {
                Toast.makeText(this, "Please select at least one target mentee group", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
