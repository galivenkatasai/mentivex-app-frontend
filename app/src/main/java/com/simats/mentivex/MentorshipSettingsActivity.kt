package com.simats.mentivex

import android.content.Context
import android.os.Bundle
import android.widget.EditText
import android.widget.Switch
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.android.material.button.MaterialButton

class MentorshipSettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mentorship_settings)

        val toolbar = findViewById<Toolbar>(R.id.toolbarSettings)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        val switchAccepting = findViewById<Switch>(R.id.switchAccepting)
        val etMaxMentees = findViewById<EditText>(R.id.etMaxMentees)
        val btnSave = findViewById<MaterialButton>(R.id.btnSaveSettings)

        // Load current prefs
        val sharedPref = getSharedPreferences("mentivex_user_prefs", Context.MODE_PRIVATE)
        val isAccepting = sharedPref.getBoolean("accepting_mentees", true)
        val maxAmount = sharedPref.getString("max_mentees", "5")
        
        switchAccepting.isChecked = isAccepting
        etMaxMentees.setText(maxAmount)

        btnSave.setOnClickListener {
            with(sharedPref.edit()) {
                putBoolean("accepting_mentees", switchAccepting.isChecked)
                putString("max_mentees", etMaxMentees.text.toString().trim())
                apply()
            }
            Toast.makeText(this, "Preferences Saved!", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
