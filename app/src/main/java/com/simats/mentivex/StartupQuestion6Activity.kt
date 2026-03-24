package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class StartupQuestion6Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_startup_question6)

        val answers = intent.getStringArrayListExtra("ANSWERS") ?: ArrayList()

        val imgBack = findViewById<android.view.View>(R.id.imgBack)
        val btnContinue = findViewById<AppCompatButton>(R.id.btnContinue)
        val chipGroup = findViewById<com.google.android.material.chip.ChipGroup>(R.id.chipGroup)
        val progressBar = findViewById<android.widget.ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)

        progressBar.progress = 60
        tvStepIndicator.text = "Step 6 of 10"

        imgBack.setOnClickListener { finish() }

        val radioGroup = findViewById<android.widget.RadioGroup>(R.id.radioGroup)

        btnContinue.setOnClickListener {
            val selectedId = radioGroup.checkedRadioButtonId
            if (selectedId != -1) {
                val radioButton = findViewById<android.widget.RadioButton>(selectedId)
                val answer = radioButton.text.toString()

                val newAnswers = ArrayList(answers)
                newAnswers.add(answer)
                val intent = Intent(this, StartupQuestion7Activity::class.java)
                intent.putStringArrayListExtra("ANSWERS", newAnswers)
                startActivity(intent)
            } else {
                Toast.makeText(this, "Please select an option", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
