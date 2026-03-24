package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class TwelfthQuestion4Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_twelfth_question4)

        val answers = intent.getStringArrayListExtra("ANSWERS") ?: ArrayList()

        val imgBack = findViewById<View>(R.id.imgBack)
        val btnContinue = findViewById<AppCompatButton>(R.id.btnContinue)
        val chipGroup = findViewById<ChipGroup>(R.id.chipGroup)
        val chipOther = findViewById<Chip>(R.id.chipOther)
        val etOther = findViewById<EditText>(R.id.etOther)
        val progressBar = findViewById<android.widget.ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)

        progressBar.progress = 40
        tvStepIndicator.text = "Step 4 of 10"

        imgBack.setOnClickListener { finish() }

        // Handle "Other" chip selection to toggle EditText visibility
        chipOther.setOnCheckedChangeListener { _, isChecked ->
            etOther.visibility = if (isChecked) View.VISIBLE else View.GONE
        }

        // Enforce max 3 selection
        for (i in 0 until chipGroup.childCount) {
            val child = chipGroup.getChildAt(i)
            if (child is Chip) {
                child.setOnCheckedChangeListener { buttonView, isChecked ->
                    if (isChecked) {
                        // Check count
                        var count = 0
                        for (j in 0 until chipGroup.childCount) {
                            val c = chipGroup.getChildAt(j)
                            if (c is Chip && c.isChecked) {
                                count++
                            }
                        }
                        if (count > 3) {
                           buttonView.isChecked = false
                           Toast.makeText(this, "Select up to 3 options", Toast.LENGTH_SHORT).show()
                        }
                    }
                    // Handle Other visibility again just in case, though direct listener covers it
                    if (buttonView.id == R.id.chipOther) {
                         etOther.visibility = if (isChecked) View.VISIBLE else View.GONE
                    }
                }
            }
        }

        btnContinue.setOnClickListener {
            val selectedChips = mutableListOf<String>()
            for (i in 0 until chipGroup.childCount) {
                val child = chipGroup.getChildAt(i)
                if (child is Chip && child.isChecked) {
                    // Skip "Other" here
                    if (child.id != R.id.chipOther) {
                        selectedChips.add(child.text.toString())
                    }
                }
            }

            // Handle "Other" explicit check
            if (chipOther.isChecked) {
                val otherText = etOther.text.toString().trim()
                if (otherText.isNotEmpty()) {
                    selectedChips.add("Other: $otherText")
                } else {
                    Toast.makeText(this, "Please specify your other interest", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
            }

            if (selectedChips.isNotEmpty()) {
                val answer = selectedChips.joinToString(", ")
                
                val newAnswers = ArrayList(answers)
                newAnswers.add(answer)
                
                val intent = Intent(this, TwelfthQuestion5Activity::class.java)
                intent.putStringArrayListExtra("ANSWERS", newAnswers)
                startActivity(intent)
            } else {
                Toast.makeText(this, "Please select at least one option", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
