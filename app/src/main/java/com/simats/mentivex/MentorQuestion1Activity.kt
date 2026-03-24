package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class MentorQuestion1Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mentor_question1)

        val imgBack = findViewById<android.view.View>(R.id.imgBack)
        val btnContinue = findViewById<AppCompatButton>(R.id.btnContinue)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)
        val etJobRole = findViewById<EditText>(R.id.etJobRole)

        progressBar.progress = 20
        tvStepIndicator.text = "Step 1 of 5"

        imgBack.setOnClickListener { finish() }

        btnContinue.setOnClickListener {
            val jobRole = etJobRole.text.toString().trim()
            if (jobRole.isEmpty()) {
                Toast.makeText(this, "Please enter your job role", Toast.LENGTH_SHORT).show()
            } else {
                val intent = Intent(this, MentorQuestion2Activity::class.java)
                val answers = ArrayList<String>()
                answers.add(jobRole)
                intent.putStringArrayListExtra("ANSWERS", answers)
                startActivity(intent)
            }
        }
    }
}
