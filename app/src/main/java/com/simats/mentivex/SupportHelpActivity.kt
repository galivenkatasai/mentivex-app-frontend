package com.simats.mentivex

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar

class SupportHelpActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_support_help)

        val toolbar = findViewById<Toolbar>(R.id.toolbarSupport)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        val tvSupportEmail = findViewById<TextView>(R.id.tvSupportEmailLink)
        tvSupportEmail.setOnClickListener {
            val intent = Intent(Intent.ACTION_SENDTO)
            intent.data = Uri.parse("mailto:support@mentivex.com")
            intent.putExtra(Intent.EXTRA_SUBJECT, "Mentivex Mentor Support Request")
            startActivity(Intent.createChooser(intent, "Send Email"))
        }

    }
}
