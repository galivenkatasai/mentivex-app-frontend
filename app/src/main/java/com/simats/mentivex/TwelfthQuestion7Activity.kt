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

class TwelfthQuestion7Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_twelfth_question7)

        val answers = intent.getStringArrayListExtra("ANSWERS") ?: ArrayList()

        val imgBack = findViewById<View>(R.id.imgBack)
        val btnContinue = findViewById<AppCompatButton>(R.id.btnContinue)
        val radioGroup = findViewById<RadioGroup>(R.id.radioGroup)
        val etSkills = findViewById<EditText>(R.id.etSkills)
        val progressBar = findViewById<android.widget.ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)

        progressBar.progress = 70
        tvStepIndicator.text = "Step 7 of 10"

        imgBack.setOnClickListener { finish() }

        radioGroup.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.rbYes) {
                etSkills.visibility = View.VISIBLE
            } else {
                etSkills.visibility = View.GONE
            }
        }

        btnContinue.setOnClickListener {
            val selectedId = radioGroup.checkedRadioButtonId
            if (selectedId != -1) {
                var answer = ""
                if (selectedId == R.id.rbYes) {
                    val text = etSkills.text.toString().trim()
                    if (text.isEmpty()) {
                        Toast.makeText(this, "Please specify your extra skills", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    answer = "Extra Skills: $text"
                } else {
                    answer = "No Extra Skills"
                }

                val newAnswers = ArrayList(answers)
                newAnswers.add(answer)
                val intent = Intent(this, TwelfthQuestion8Activity::class.java)
                intent.putStringArrayListExtra("ANSWERS", newAnswers)
                startActivity(intent)
            } else {
                Toast.makeText(this, "Please select an option", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
