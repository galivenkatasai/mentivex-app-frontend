package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class UGQuestion4Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ug_question4)

        val answers = intent.getStringArrayListExtra("ANSWERS") ?: ArrayList()

        val imgBack = findViewById<android.view.View>(R.id.imgBack)
        val btnContinue = findViewById<AppCompatButton>(R.id.btnContinue)
        val chipGroup = findViewById<com.google.android.material.chip.ChipGroup>(R.id.chipGroup)
        val chipOther = findViewById<com.google.android.material.chip.Chip>(R.id.chipOther)
        val etOther = findViewById<android.widget.EditText>(R.id.etOther)
        val progressBar = findViewById<android.widget.ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)

        progressBar.progress = 40
        tvStepIndicator.text = "Step 4 of 10"

        imgBack.setOnClickListener { finish() }

        // Handle "Other" chip selection to toggle EditText visibility
        chipOther.setOnCheckedChangeListener { _, isChecked ->
            etOther.visibility = if (isChecked) android.view.View.VISIBLE else android.view.View.GONE
        }

        // Enforce max 2 selection
        for (i in 0 until chipGroup.childCount) {
            val child = chipGroup.getChildAt(i)
            if (child is com.google.android.material.chip.Chip) {
                child.setOnCheckedChangeListener { buttonView, isChecked ->
                    if (isChecked) {
                        var count = 0
                        for (j in 0 until chipGroup.childCount) {
                            val c = chipGroup.getChildAt(j)
                            if (c is com.google.android.material.chip.Chip && c.isChecked) {
                                count++
                            }
                        }
                        if (count > 2) {
                            buttonView.isChecked = false
                            Toast.makeText(this, "Select up to 2 options", Toast.LENGTH_SHORT).show()
                        }
                    }
                    if (buttonView.id == R.id.chipOther) {
                         etOther.visibility = if (isChecked) android.view.View.VISIBLE else android.view.View.GONE
                    }
                }
            }
        }

        btnContinue.setOnClickListener {
            val selectedChips = mutableListOf<String>()
            for (i in 0 until chipGroup.childCount) {
                val child = chipGroup.getChildAt(i)
                if (child is com.google.android.material.chip.Chip && child.isChecked) {
                    // Skip the "Other" chip in this loop, we handle it explicitly below
                    if (child.id != R.id.chipOther) {
                        selectedChips.add(child.text.toString())
                    }
                }
            }

            // Handle "Other" chip explicitly
            if (chipOther.isChecked) {
                val otherText = etOther.text.toString().trim()
                if (otherText.isNotEmpty()) {
                    selectedChips.add("Other: $otherText")
                } else {
                    Toast.makeText(this, "Please specify your domain", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
            }

            if (selectedChips.isNotEmpty()) {
                val answer = selectedChips.joinToString(", ")
                
                val newAnswers = ArrayList(answers)
                newAnswers.add(answer)
                
                val intent = Intent(this, UGQuestion5Activity::class.java)
                intent.putStringArrayListExtra("ANSWERS", newAnswers)
                startActivity(intent)
            } else {
                Toast.makeText(this, "Please select at least one option", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
