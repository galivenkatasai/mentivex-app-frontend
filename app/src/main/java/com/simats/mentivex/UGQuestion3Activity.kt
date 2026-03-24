package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class UGQuestion3Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ug_question3)

        val answers = intent.getStringArrayListExtra("ANSWERS") ?: ArrayList()

        val imgBack = findViewById<View>(R.id.imgBack)
        val btnContinue = findViewById<AppCompatButton>(R.id.btnContinue)
        val radioGroup = findViewById<android.widget.RadioGroup>(R.id.radioGroup)
        val progressBar = findViewById<android.widget.ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)

        progressBar.progress = 30
        tvStepIndicator.text = "Step 3 of 10"

        imgBack.setOnClickListener { finish() }

        btnContinue.setOnClickListener {
            val selectedId = radioGroup.checkedRadioButtonId
            if (selectedId != -1) {
                val radioButton = findViewById<android.widget.RadioButton>(selectedId)
                val answer = radioButton.text.toString()
                
                // Create a copy to prevent mutation of the original list in case of back navigation
                val newAnswers = ArrayList(answers)
                newAnswers.add(answer)
                
                val intent = Intent(this, UGQuestion4Activity::class.java)
                intent.putStringArrayListExtra("ANSWERS", newAnswers)
                startActivity(intent)
            } else {
                Toast.makeText(this, "Please select your goal", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
