package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ForgotPasswordActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        val btnSendLink = findViewById<AppCompatButton>(R.id.btnSendLink)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val tvBackToLogin = findViewById<TextView>(R.id.tvBackToLogin)

        btnSendLink.setOnClickListener {
            val email = etEmail.text.toString().trim()

            if (email.isNotEmpty()) {
                ProgressManager.showProgress(this, "Sending Request...")

                val request = ForgotPasswordRequest(email)
                RetrofitClient.instance.forgotPassword(request).enqueue(object : Callback<GenericResponse> {
                    override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                        ProgressManager.dismissProgress()
                        if (response.isSuccessful) {
                            Toast.makeText(this@ForgotPasswordActivity, response.body()?.message ?: "OTP sent to your email!", Toast.LENGTH_SHORT).show()
                            
                            val intent = Intent(this@ForgotPasswordActivity, OtpVerificationActivity::class.java)
                            intent.putExtra("EXTRA_EMAIL", email)
                            startActivity(intent)
                            finish()
                        } else {
                            val errorMsg = try {
                                val json = org.json.JSONObject(response.errorBody()?.string() ?: "")
                                json.optString("error", "Request failed")
                            } catch (e: Exception) {
                                "Request failed"
                            }
                            Toast.makeText(this@ForgotPasswordActivity, errorMsg, Toast.LENGTH_SHORT).show()
                        }
                    }

                    override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                        ProgressManager.dismissProgress()
                        Toast.makeText(this@ForgotPasswordActivity, "Network Error: ${t.message}", Toast.LENGTH_SHORT).show()
                    }
                })
            } else {
                Toast.makeText(this, "Please enter your email", Toast.LENGTH_SHORT).show()
            }
        }

        tvBackToLogin.setOnClickListener {
            finish()
        }
    }
}
