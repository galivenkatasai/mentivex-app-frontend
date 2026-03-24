package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.constraintlayout.widget.ConstraintLayout
import com.simats.mentivex.R
import android.widget.Toast
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class UserRequirementsActivity : AppCompatActivity() {

    private lateinit var layoutOption12th: ConstraintLayout
    private lateinit var layoutOptionUG: ConstraintLayout
    private lateinit var layoutOptionBusiness: ConstraintLayout
    private lateinit var layoutOptionMentor: ConstraintLayout
    private lateinit var btnContinue: AppCompatButton
    private lateinit var imgBack: View

    private var selectedOption: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user_requirements)

        layoutOption12th = findViewById(R.id.layoutOption12th)
        layoutOptionUG = findViewById(R.id.layoutOptionUG)
        layoutOptionBusiness = findViewById(R.id.layoutOptionBusiness)
        layoutOptionMentor = findViewById(R.id.layoutOptionMentor)
        btnContinue = findViewById(R.id.btnContinue)
        imgBack = findViewById(R.id.imgBack)

        // Setup Selection Logic
        layoutOption12th.setOnClickListener { selectOption("12th") }
        layoutOptionUG.setOnClickListener { selectOption("UG") }
        layoutOptionBusiness.setOnClickListener { selectOption("Business") }
        layoutOptionMentor.setOnClickListener { selectOption("Mentor") }

        btnContinue.setOnClickListener {
            if (selectedOption != null) {
                val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
                val email = sharedPref.getString("user_email", null)

                if (email != null) {
                    val dbRole = when (selectedOption) {
                        "12th" -> "12th_graduate"
                        "UG" -> "ug_graduate"
                        "Business" -> "startup"
                        "Mentor" -> "mentor"
                        else -> "unknown"
                    }
                    updateUserRole(email, dbRole)
                } else {
                    Toast.makeText(this, "User not found. Please login again.", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, SignInActivity::class.java))
                    finish()
                }
            } else {
                Toast.makeText(this, "Please select an option", Toast.LENGTH_SHORT).show()
            }
        }
        
        imgBack.setOnClickListener {
            finish() // Go back to Overview 2
        }
    }

    private fun updateUserRole(email: String, role: String) {
        ProgressManager.showProgress(this, "Saving Selection...")

        val request = UpdateRoleRequest(email, role)
        RetrofitClient.instance.updateRole(request).enqueue(object : Callback<RoleUpdateResponse> {
            override fun onResponse(call: Call<RoleUpdateResponse>, response: Response<RoleUpdateResponse>) {
                ProgressManager.dismissProgress()
                if (response.isSuccessful && response.body()?.error == null) {
                    navigateToNextScreen(role)
                } else {
                    val errorBody = response.errorBody()?.string()
                    val code = response.code()
                    val errorMsg = try {
                        val json = org.json.JSONObject(errorBody ?: "")
                        json.optString("error", "Error $code")
                    } catch (e: Exception) {
                        "Error $code: Update failed"
                    }
                    Toast.makeText(this@UserRequirementsActivity, errorMsg, Toast.LENGTH_LONG).show()
                }
            }

            override fun onFailure(call: Call<RoleUpdateResponse>, t: Throwable) {
                ProgressManager.dismissProgress()
                // Navigate anyway if network fails? Or maybe block?
                // For now, let's block and show error
                Toast.makeText(this@UserRequirementsActivity, "Network Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun navigateToNextScreen(role: String) {
        val userType = when (role) {
            "12th_graduate" -> "12th"
            "ug_graduate" -> "ug"
            "startup" -> "business"
            "mentor" -> "mentor"
            else -> "ug" // Default
        }
        
        val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
        with(sharedPref.edit()) {
            putString("user_type", userType)
            putString("user_role", role) // Role is the 'dbRole' like startup, ug_graduate
            apply()
        }

        val intent = when (role) {
            "12th_graduate" -> Intent(this, TwelfthGradeOverviewActivity::class.java)
            "ug_graduate" -> Intent(this, UGOverviewActivity::class.java)
            "startup" -> Intent(this, StartupOverviewActivity::class.java)
            "mentor" -> Intent(this, MentorOverviewActivity::class.java)
            else -> Intent(this, SignInActivity::class.java)
        }
        startActivity(intent)
    }

    private fun selectOption(option: String) {
        selectedOption = option
        
        // Reset all to unselected
        layoutOption12th.isSelected = false
        layoutOptionUG.isSelected = false
        layoutOptionBusiness.isSelected = false
        layoutOptionMentor.isSelected = false

        // Set selected
        when (option) {
            "12th" -> layoutOption12th.isSelected = true
            "UG" -> layoutOptionUG.isSelected = true
            "Business" -> layoutOptionBusiness.isSelected = true
            "Mentor" -> layoutOptionMentor.isSelected = true
        }
    }
}
