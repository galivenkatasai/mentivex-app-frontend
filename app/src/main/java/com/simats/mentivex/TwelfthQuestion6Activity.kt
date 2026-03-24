package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class TwelfthQuestion6Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_twelfth_question6)

        val answers = intent.getStringArrayListExtra("ANSWERS") ?: ArrayList()

        val imgBack = findViewById<android.view.View>(R.id.imgBack)
        val btnContinue = findViewById<AppCompatButton>(R.id.btnContinue)
        val chipGroup = findViewById<ChipGroup>(R.id.chipGroup)
        val progressBar = findViewById<android.widget.ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)

        progressBar.progress = 60
        tvStepIndicator.text = "Step 6 of 10"

        val chipOther = findViewById<Chip>(R.id.chipOther)
        val etOther = findViewById<EditText>(R.id.etOther)

        imgBack.setOnClickListener { finish() }

        // Handle "Other" chip selection to toggle EditText visibility
        chipOther.setOnCheckedChangeListener { _, isChecked ->
            etOther.visibility = if (isChecked) android.view.View.VISIBLE else android.view.View.GONE
        }

        btnContinue.setOnClickListener {
            val selectedChips = mutableListOf<String>()
            for (i in 0 until chipGroup.childCount) {
                val child = chipGroup.getChildAt(i)
                if (child is Chip && child.isChecked) {
                    if (child.id != R.id.chipOther) {
                        selectedChips.add(child.text.toString())
                    }
                }
            }
            
            if (chipOther.isChecked) {
                val otherText = etOther.text.toString().trim()
                if (otherText.isNotEmpty()) {
                    selectedChips.add("Other: $otherText")
                } else {
                    Toast.makeText(this, "Please specify your skill", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
            }

            if (selectedChips.isNotEmpty()) {
                val answer = selectedChips.joinToString(", ")
                
                val newAnswers = ArrayList(answers)
                newAnswers.add(answer)
                
                val intent = Intent(this, TwelfthQuestion7Activity::class.java)
                intent.putStringArrayListExtra("ANSWERS", newAnswers)
                startActivity(intent)
            } else {
                Toast.makeText(this, "Please select at least one skill", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
