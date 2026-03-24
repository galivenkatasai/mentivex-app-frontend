package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.google.android.material.textfield.TextInputEditText
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.regex.Pattern

class ResetPasswordActivity : AppCompatActivity() {

    private lateinit var etNewPassword: TextInputEditText
    private lateinit var etConfirmNewPassword: TextInputEditText
    private lateinit var btnResetPassword: AppCompatButton
    
    private var targetEmail: String = ""

    // Strict Password Regex Rule
    private val passwordRegex = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@#\$%&*!])[A-Za-z\\d@#\$%&*!]{8,16}\$"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reset_password)
        
        ProgressManager.init(this)

        targetEmail = intent.getStringExtra("EXTRA_EMAIL") ?: ""

        etNewPassword = findViewById(R.id.etNewPassword)
        etConfirmNewPassword = findViewById(R.id.etConfirmNewPassword)
        btnResetPassword = findViewById(R.id.btnResetPassword)

        btnResetPassword.setOnClickListener {
            val p1 = etNewPassword.text.toString().trim()
            val p2 = etConfirmNewPassword.text.toString().trim()

            if (p1.isEmpty() || p2.isEmpty()) {
                Toast.makeText(this, "Please fill out all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (p1 != p2) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!Pattern.matches(passwordRegex, p1)) {
                Toast.makeText(this, "Password does not meet security requirements.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            updatePasswordApi(targetEmail, p1)
        }
    }

    private fun updatePasswordApi(email: String, newPass: String) {
        ProgressManager.showProgress(this, "Updating Password...")
        
        val request = UpdatePasswordRequest(email, newPass)

        RetrofitClient.instance.updatePassword(request).enqueue(object : Callback<GenericResponse> {
            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                ProgressManager.dismissProgress()
                if (response.isSuccessful && response.body()?.error == null) {
                    Toast.makeText(this@ResetPasswordActivity, "Password successfully updated!", Toast.LENGTH_SHORT).show()
                    
                    // Route user back to Sign In
                    val intent = Intent(this@ResetPasswordActivity, SignInActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                } else {
                    val errorBody = response.errorBody()?.string()
                    val errorMsg = try {
                        val json = org.json.JSONObject(errorBody ?: "")
                        json.optString("error", "Failed to update password")
                    } catch (e: Exception) {
                        "Failed to update password"
                    }
                    Toast.makeText(this@ResetPasswordActivity, errorMsg, Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                ProgressManager.dismissProgress()
                Toast.makeText(this@ResetPasswordActivity, "Network Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
