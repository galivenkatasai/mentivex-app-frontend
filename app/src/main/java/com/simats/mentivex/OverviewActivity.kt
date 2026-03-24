package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.view.animation.AnimationUtils
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class OverviewActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_overview)

        val imgHero = findViewById<ImageView>(R.id.imgHero)
        val btnNext = findViewById<AppCompatButton>(R.id.btnNext)

        // Load and start animation
        val pulseAnimation = AnimationUtils.loadAnimation(this, R.anim.pulse)
        imgHero.startAnimation(pulseAnimation)

        // Setup ring animation
        val viewMovingRing = findViewById<ImageView>(R.id.viewMovingRing)
        
        imgHero.post {
            val w = imgHero.width.toFloat()
            val h = imgHero.height.toFloat()
            
            // Viewport is 100x100
            val scaleX = w / 100f
            val scaleY = h / 100f
            
            val ringW = viewMovingRing.width.toFloat()
            val ringH = viewMovingRing.height.toFloat()
            
            val offsetX = ringW / 2
            val offsetY = ringH / 2
            
            // Path: M20,80 Q40,40 60,60
            val startX = 20f * scaleX - offsetX
            val startY = 80f * scaleY - offsetY
            val controlX = 40f * scaleX - offsetX
            val controlY = 40f * scaleY - offsetY
            val endX = 60f * scaleX - offsetX
            val endY = 60f * scaleY - offsetY
            
            val path = android.graphics.Path()
            path.moveTo(startX, startY)
            path.quadTo(controlX, controlY, endX, endY)
            
            val animator = android.animation.ObjectAnimator.ofFloat(
                viewMovingRing,
                android.view.View.TRANSLATION_X,
                android.view.View.TRANSLATION_Y,
                path
            )
            
            
            animator.duration = 2000 // 2 seconds
            animator.repeatCount = 0
            
            viewMovingRing.visibility = android.view.View.VISIBLE
            animator.start()
            
            animator.addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    viewMovingRing.visibility = android.view.View.GONE
                }
            })
        }

        btnNext.setOnClickListener {
            val intent = Intent(this, OverviewActivity2::class.java)
            startActivity(intent)
            // finish() removed to allow back navigation
        }
    }
}
