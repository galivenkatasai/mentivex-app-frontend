package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class TwelfthQuestion1Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_twelfth_question1)

        val imgBack = findViewById<android.view.View>(R.id.imgBack)
        val btnContinue = findViewById<AppCompatButton>(R.id.btnContinue)
        val radioGroup = findViewById<RadioGroup>(R.id.radioGroup)
        val progressBar = findViewById<android.widget.ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)

        progressBar.progress = 10
        tvStepIndicator.text = "Step 1 of 10"

        imgBack.setOnClickListener { finish() }

        btnContinue.setOnClickListener {
            val selectedId = radioGroup.checkedRadioButtonId
            if (selectedId != -1) {
                val radioButton = findViewById<RadioButton>(selectedId)
                val answer = radioButton.text.toString()

                val intent = Intent(this, TwelfthQuestion2Activity::class.java)
                val answers = ArrayList<String>()
                answers.add(answer)
                intent.putStringArrayListExtra("ANSWERS", answers)
                startActivity(intent)
            } else {
                Toast.makeText(this, "Please select an option", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
