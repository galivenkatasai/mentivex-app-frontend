package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class StartupQuestion5Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_startup_question5)

        val answers = intent.getStringArrayListExtra("ANSWERS") ?: ArrayList()

        val imgBack = findViewById<android.view.View>(R.id.imgBack)
        val btnContinue = findViewById<AppCompatButton>(R.id.btnContinue)
        val radioGroup = findViewById<RadioGroup>(R.id.radioGroup)
        val progressBar = findViewById<android.widget.ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)

        progressBar.progress = 50
        tvStepIndicator.text = "Step 5 of 10"

        imgBack.setOnClickListener { finish() }

        val chipGroup = findViewById<com.google.android.material.chip.ChipGroup>(R.id.chipGroup)

        btnContinue.setOnClickListener {
            val selectedChips = mutableListOf<String>()
            for (i in 0 until chipGroup.childCount) {
                val child = chipGroup.getChildAt(i)
                if (child is com.google.android.material.chip.Chip && child.isChecked) {
                    selectedChips.add(child.text.toString())
                }
            }

            if (selectedChips.isNotEmpty()) {
                val answer = selectedChips.joinToString(", ")
                val newAnswers = ArrayList(answers)
                newAnswers.add(answer)
                val intent = Intent(this, StartupQuestion6Activity::class.java)
                intent.putStringArrayListExtra("ANSWERS", newAnswers)
                startActivity(intent)
            } else {
                Toast.makeText(this, "Please select at least one funding option", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
