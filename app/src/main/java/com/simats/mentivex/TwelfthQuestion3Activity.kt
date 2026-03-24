package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class TwelfthQuestion3Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_twelfth_question3)

        val answers = intent.getStringArrayListExtra("ANSWERS") ?: ArrayList()

        val imgBack = findViewById<View>(R.id.imgBack)
        val btnContinue = findViewById<AppCompatButton>(R.id.btnContinue)
        val chipGroupGoals = findViewById<com.google.android.material.chip.ChipGroup>(R.id.chipGroupGoals)
        val etGoal = findViewById<EditText>(R.id.etGoal)
        val progressBar = findViewById<android.widget.ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)

        progressBar.progress = 30
        tvStepIndicator.text = "Step 3 of 10"

        imgBack.setOnClickListener { finish() }

        // Set click listener for chips to populate the EditText
        for (i in 0 until chipGroupGoals.childCount) {
            val chip = chipGroupGoals.getChildAt(i) as? com.google.android.material.chip.Chip
            chip?.setOnClickListener {
                etGoal.setText(chip.text.toString())
            }
        }

        btnContinue.setOnClickListener {
            val goalText = etGoal.text.toString().trim()
            if (goalText.isEmpty()) {
                Toast.makeText(this, "Please enter or select your career goal", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val answer = "Goal: $goalText"

            val newAnswers = ArrayList(answers)
            newAnswers.add(answer)
            val intent = Intent(this, TwelfthQuestion4Activity::class.java)
            intent.putStringArrayListExtra("ANSWERS", newAnswers)
            startActivity(intent)
        }
    }
}
