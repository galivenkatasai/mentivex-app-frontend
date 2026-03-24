package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import java.util.regex.Pattern

class SignUpActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_up)

        ProgressManager.init(this)

        val btnSignUp = findViewById<AppCompatButton>(R.id.btnSignUp)
        val tvSignIn = findViewById<TextView>(R.id.tvSignIn)

        val etName = findViewById<android.widget.EditText>(R.id.etName)

        btnSignUp.setOnClickListener {
            val name = etName.text.toString().trim()
            val email = findViewById<android.widget.EditText>(R.id.etEmail).text.toString().trim().lowercase()
            val password = findViewById<android.widget.EditText>(R.id.etPassword).text.toString().trim()

            if (name.isNotEmpty() && email.isNotEmpty() && password.isNotEmpty()) {
                if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    android.widget.Toast.makeText(this, "Please enter a valid email address.", android.widget.Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                val passwordRegex = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@#\$%&*!])[A-Za-z\\d@#\$%&*!]{8,16}\$"
                if (!Pattern.matches(passwordRegex, password)) {
                    android.widget.Toast.makeText(this, "Password must be 8-16 chars with 1 uppercase, 1 lowercase, 1 number, and 1 special char.", android.widget.Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                
                // Show Loading
                ProgressManager.showProgress(this, "Creating Account...")

                val request = SignupRequest(name, email, password)
                RetrofitClient.instance.signup(request).enqueue(object : retrofit2.Callback<SignupResponse> {
                    override fun onResponse(call: retrofit2.Call<SignupResponse>, response: retrofit2.Response<SignupResponse>) {
                        ProgressManager.dismissProgress()
                        if (response.isSuccessful && response.body()?.error == null) {
                            // Success
                            saveUserLocally(name, email)
                            navigateToOverview()
                        } else {
                            // API Error
                            val errorBody = response.errorBody()?.string()
                            val code = response.code()
                            val errorMsg = try {
                                val json = org.json.JSONObject(errorBody ?: "")
                                json.optString("error", "Error $code")
                            } catch (e: Exception) {
                                "Error $code: Signup failed"
                            }
                            android.widget.Toast.makeText(this@SignUpActivity, errorMsg, android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }

                    override fun onFailure(call: retrofit2.Call<SignupResponse>, t: Throwable) {
                        ProgressManager.dismissProgress()
                        android.widget.Toast.makeText(this@SignUpActivity, "Network Error: ${t.message}", android.widget.Toast.LENGTH_SHORT).show()
                    }
                })
            } else {
                android.widget.Toast.makeText(this, "Please fill all fields", android.widget.Toast.LENGTH_SHORT).show()
            }
        }

        tvSignIn.setOnClickListener {
            val intent = Intent(this, SignInActivity::class.java)
            startActivity(intent)
            finish()
        }
    }

    private fun saveUserLocally(name: String, email: String) {
        val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
        with(sharedPref.edit()) {
            clear() // Clear any old user's data completely before saving new user
            putString("user_name", name)
            putString("user_email", email)
            apply()
        }
    }

    private fun navigateToOverview() {
        ProgressManager.resetProgress()
        val intent = Intent(this, SubscriptionActivity::class.java)
        intent.putExtra("from_screen", "signup")
        startActivity(intent)
        finish()
    }
}
