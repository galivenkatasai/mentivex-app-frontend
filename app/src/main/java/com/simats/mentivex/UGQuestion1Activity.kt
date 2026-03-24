package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class UGQuestion1Activity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ug_question1)

        val imgBack = findViewById<android.view.View>(R.id.imgBack)
        val btnContinue = findViewById<AppCompatButton>(R.id.btnContinue)
        val etDegree = findViewById<android.widget.EditText>(R.id.etDegree)
        val progressBar = findViewById<android.widget.ProgressBar>(R.id.progressBar)
        val tvStepIndicator = findViewById<TextView>(R.id.tvStepIndicator)

        progressBar.progress = 10
        tvStepIndicator.text = "Step 1 of 10"

        imgBack.setOnClickListener { finish() }

        btnContinue.setOnClickListener {
            val text = etDegree.text.toString().trim()
            if (text.isNotEmpty()) {
                val intent = Intent(this, UGQuestion2Activity::class.java)
                val answers = ArrayList<String>()
                answers.add("Degree: $text")
                intent.putStringArrayListExtra("ANSWERS", answers)
                startActivity(intent)
            } else {
                Toast.makeText(this, "Please enter your degree details", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
