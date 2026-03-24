package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class MentorQuestion2Activity : AppCompatActivity() {

    private val selectedSkills = mutableSetOf<String>()
    private val maxSkills = 5
    private lateinit var chipGroupSkills: ChipGroup

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mentor_question2)

        val imgBack = findViewById<android.view.View>(R.id.imgBack)
        val btnContinue = findViewById<AppCompatButton>(R.id.btnContinue)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)
        
        chipGroupSkills = findViewById(R.id.chipGroupSkills)
        val etCustomSkill = findViewById<EditText>(R.id.etCustomSkill)
        val btnAddSkill = findViewById<AppCompatButton>(R.id.btnAddSkill)

        progressBar.progress = 40
        tvStepIndicator.text = "Step 2 of 5"

        imgBack.setOnClickListener { finish() }

        val predefinedSkills = listOf(
            "Machine Learning", "Software Development", "Career Guidance",
            "Interview Preparation", "Business Strategy", "Fundraising",
            "Leadership", "Marketing", "Product Development", "Operations Management"
        )

        for (skill in predefinedSkills) {
            addChip(skill)
        }

        btnAddSkill.setOnClickListener {
            addCustomSkill(etCustomSkill)
        }

        etCustomSkill.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                addCustomSkill(etCustomSkill)
                true
            } else {
                false
            }
        }

        btnContinue.setOnClickListener {
            if (selectedSkills.isEmpty()) {
                Toast.makeText(this, "Please select at least one skill", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val originalAnswers = intent.getStringArrayListExtra("ANSWERS") ?: ArrayList()
            val answers = ArrayList(originalAnswers)
            val skillsString = "Skills: " + selectedSkills.joinToString(", ")
            answers.add(skillsString)

            val nextIntent = Intent(this, MentorQuestion3Activity::class.java)
            nextIntent.putStringArrayListExtra("ANSWERS", answers)
            startActivity(nextIntent)
        }
    }

    private fun addCustomSkill(editText: EditText) {
        val skillName = editText.text.toString().trim()
        if (skillName.isNotEmpty()) {
            // Check if already exists in selected
            if (selectedSkills.contains(skillName)) {
                Toast.makeText(this, "Skill already added", Toast.LENGTH_SHORT).show()
                editText.text.clear()
                return
            }
            if (selectedSkills.size >= maxSkills) {
                Toast.makeText(this, "You can select up to 5 skills only", Toast.LENGTH_SHORT).show()
                return
            }
            
            val chip = Chip(this)
            chip.text = skillName
            chip.isCheckable = true
            chip.isChecked = true
            selectedSkills.add(skillName)
            
            chip.setOnCheckedChangeListener { _, isChecked ->
                handleChipSelection(chip, skillName, isChecked)
            }
            
            chipGroupSkills.addView(chip, 0) // Add at beginning
            editText.text.clear()
        }
    }

    private fun addChip(skillName: String) {
        val chip = Chip(this)
        chip.text = skillName
        chip.isCheckable = true
        
        chip.setOnCheckedChangeListener { _, isChecked ->
            handleChipSelection(chip, skillName, isChecked)
        }
        chipGroupSkills.addView(chip)
    }
    
    private fun handleChipSelection(chip: Chip, skillName: String, isChecked: Boolean) {
        if (isChecked) {
            if (selectedSkills.size >= maxSkills) {
                chip.isChecked = false
                Toast.makeText(this, "You can select up to 5 skills only", Toast.LENGTH_SHORT).show()
            } else {
                selectedSkills.add(skillName)
            }
        } else {
            selectedSkills.remove(skillName)
        }
    }
}
