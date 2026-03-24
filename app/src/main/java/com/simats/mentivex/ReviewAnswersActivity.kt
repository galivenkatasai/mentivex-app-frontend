package com.simats.mentivex

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class ReviewAnswersActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_review_answers)

        val imgBack = findViewById<View>(R.id.imgBack)
        val containerAnswers = findViewById<LinearLayout>(R.id.containerAnswers)
        val btnSubmit = findViewById<AppCompatButton>(R.id.btnSubmit)

        // Receive Data
        val questions = intent.getStringArrayListExtra("QUESTIONS") ?: arrayListOf()
        val answers = intent.getStringArrayListExtra("ANSWERS") ?: arrayListOf()

        // Populate List
        for (i in questions.indices) {
            val qText = questions.getOrElse(i) { "Question ${i + 1}" }
            val aText = answers.getOrElse(i) { "No Answer Selected" }

            val itemLayout = LinearLayout(this)
            itemLayout.orientation = LinearLayout.VERTICAL
            itemLayout.setPadding(0, 0, 0, 32) // Margin Bottom

            val tvQ = TextView(this)
            tvQ.text = "${i + 1}. $qText"
            tvQ.textSize = 16f
            tvQ.setTypeface(null, android.graphics.Typeface.BOLD)
            tvQ.setTextColor(resources.getColor(android.R.color.black, theme))
            
            val tvA = TextView(this)
            tvA.text = aText
            tvA.textSize = 16f
            tvA.setTextColor(resources.getColor(com.google.android.material.R.color.material_grey_600, theme)) // Using grey for answer
            tvA.setPadding(0, 8, 0, 0) // Margin Top

            itemLayout.addView(tvQ)
            itemLayout.addView(tvA)
            containerAnswers.addView(itemLayout)
            
            // Add separator
            val separator = View(this)
            separator.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 
                2 // height in px
            )
            separator.setBackgroundColor(resources.getColor(android.R.color.darker_gray, theme))
            separator.alpha = 0.2f
            
            // We don't need separator after last item
            if (i < questions.size - 1) {
                // Add some margin to separator if needed
                val params = separator.layoutParams as LinearLayout.LayoutParams
                params.setMargins(0, 0, 0, 32)
                itemLayout.addView(separator) 
                // Alternatively add separator to container
            }
        }

        imgBack.setOnClickListener {
            finish() // Go back to modify answers if needed
        }

        val category = intent.getStringExtra("CATEGORY") ?: "12th"

        btnSubmit.setOnClickListener {
            // Final submission logic
            // Navigate to Loading Screen with data
            val intent = android.content.Intent(this, LoadingActivity::class.java)
            intent.putStringArrayListExtra("QUESTIONS", questions)
            intent.putStringArrayListExtra("ANSWERS", answers)
            intent.putExtra("CATEGORY", category)
            intent.putExtra("user_type", category) // Mapping category to user_type for Roadmap
            startActivity(intent)
        }
    }
}
