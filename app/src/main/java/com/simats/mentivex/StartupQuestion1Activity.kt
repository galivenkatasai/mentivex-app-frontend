package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class StartupQuestion1Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_startup_question1)

        val imgBack = findViewById<android.view.View>(R.id.imgBack)
        val btnContinue = findViewById<AppCompatButton>(R.id.btnContinue)
        val radioGroup = findViewById<RadioGroup>(R.id.radioGroup)
        val progressBar = findViewById<android.widget.ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)

        progressBar.progress = 10
        tvStepIndicator.text = "Step 1 of 10"

        imgBack.setOnClickListener { finish() }

        val etIdea = findViewById<android.widget.EditText>(R.id.etIdea)

        btnContinue.setOnClickListener {
            val idea = etIdea.text.toString().trim()
            if (idea.isEmpty()) {
                Toast.makeText(this, "Please enter your idea", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val answer = "Idea: $idea"

            val intent = Intent(this, StartupQuestion2Activity::class.java)
            val answers = ArrayList<String>()
            answers.add(answer)
            intent.putStringArrayListExtra("ANSWERS", answers)
            startActivity(intent)
        }
    }
}
