package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class StartupQuestion9Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_startup_question9)

        val answers = intent.getStringArrayListExtra("ANSWERS") ?: ArrayList()

        val imgBack = findViewById<android.view.View>(R.id.imgBack)
        val btnContinue = findViewById<AppCompatButton>(R.id.btnContinue)
        val chipGroup = findViewById<com.google.android.material.chip.ChipGroup>(R.id.chipGroup)
        val etOther = findViewById<android.widget.EditText>(R.id.etOther)
        val progressBar = findViewById<android.widget.ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)

        progressBar.progress = 90
        tvStepIndicator.text = "Step 9 of 10"

        // Handle Chip selection limit (Max 2)
        for (i in 0 until chipGroup.childCount) {
            val chip = chipGroup.getChildAt(i) as? com.google.android.material.chip.Chip
            chip?.setOnCheckedChangeListener { buttonView, isChecked ->
                val checkedCount = chipGroup.checkedChipIds.size
                if (isChecked && checkedCount > 2) {
                    buttonView.isChecked = false
                    Toast.makeText(this, "Select up to 2 goals", Toast.LENGTH_SHORT).show()
                }
                
                if (buttonView.id == R.id.chipOther) {
                    etOther.visibility = if (isChecked) android.view.View.VISIBLE else android.view.View.GONE
                }
            }
        }

        btnContinue.setOnClickListener {
            val selectedChips = mutableListOf<String>()
            for (i in 0 until chipGroup.childCount) {
                val child = chipGroup.getChildAt(i)
                if (child is com.google.android.material.chip.Chip && child.isChecked) {
                    if (child.id != R.id.chipOther) {
                        selectedChips.add(child.text.toString())
                    }
                }
            }
            
            val chipOther = findViewById<com.google.android.material.chip.Chip>(R.id.chipOther)
            if (chipOther.isChecked) {
                val otherText = etOther.text.toString().trim()
                if (otherText.isNotEmpty()) {
                    selectedChips.add("Other: $otherText")
                } else {
                    Toast.makeText(this, "Please specify the other goal", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
            }

            if (selectedChips.isNotEmpty()) {
                val answer = selectedChips.joinToString(", ")
                
                val newAnswers = ArrayList(answers)
                newAnswers.add(answer)
                val intent = Intent(this, StartupQuestion10Activity::class.java)
                intent.putStringArrayListExtra("ANSWERS", newAnswers)
                startActivity(intent)
            } else {
                Toast.makeText(this, "Please select at least one goal", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
