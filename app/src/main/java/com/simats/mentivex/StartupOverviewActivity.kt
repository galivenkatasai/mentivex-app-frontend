package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class StartupOverviewActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_startup_overview)

        val imgBack = findViewById<View>(R.id.imgBack)
        val btnStart = findViewById<AppCompatButton>(R.id.btnStart)

        imgBack.setOnClickListener {
            finish() // Returns to User Requirements selection
        }

        btnStart.setOnClickListener {
            val intent = android.content.Intent(this, StartupQuestion1Activity::class.java)
            startActivity(intent)
        }
    }
}
