package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        ProgressManager.init(this)

        val btnGetStarted = findViewById<Button>(R.id.btnGetStarted)
        val imgLogo = findViewById<android.widget.ImageView>(R.id.imgLogo)
        val txtAppName = findViewById<TextView>(R.id.txtAppName)
        val txtTagline = findViewById<TextView>(R.id.txtTagline)

        val slideAnimation = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.slide_in_up)
        imgLogo.startAnimation(slideAnimation)
        txtAppName.startAnimation(slideAnimation)
        txtTagline.startAnimation(slideAnimation)

        btnGetStarted.setOnClickListener {
            val intent = Intent(this, SignInActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}
