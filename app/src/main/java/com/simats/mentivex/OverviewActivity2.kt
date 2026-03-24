package com.simats.mentivex

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle


class OverviewActivity2 : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_overview_2)

        val btnGetStarted = findViewById<androidx.appcompat.widget.AppCompatButton>(R.id.btnGetStarted)

        btnGetStarted.setOnClickListener {
            val intent = android.content.Intent(this, UserRequirementsActivity::class.java)
            startActivity(intent)
            // finish() // Removed finish() to allow back navigation if desired
        }
    }
}
