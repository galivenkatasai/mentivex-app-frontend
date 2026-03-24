package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import android.os.CountDownTimer
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class OtpVerificationActivity : AppCompatActivity() {

    private lateinit var etOtp1: EditText
    private lateinit var etOtp2: EditText
    private lateinit var etOtp3: EditText
    private lateinit var etOtp4: EditText
    private lateinit var etOtp5: EditText
    private lateinit var etOtp6: EditText
    
    private lateinit var btnVerifyOtp: AppCompatButton
    private lateinit var tvResendTimer: TextView
    private lateinit var tvResendAction: TextView
    private lateinit var tvOtpMessage: TextView
    
    private var targetEmail: String = ""
    private var resendTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_otp_verification)
        
        ProgressManager.init(this)

        targetEmail = intent.getStringExtra("EXTRA_EMAIL") ?: ""
        
        etOtp1 = findViewById(R.id.etOtp1)
        etOtp2 = findViewById(R.id.etOtp2)
        etOtp3 = findViewById(R.id.etOtp3)
        etOtp4 = findViewById(R.id.etOtp4)
        etOtp5 = findViewById(R.id.etOtp5)
        etOtp6 = findViewById(R.id.etOtp6)
        
        btnVerifyOtp = findViewById(R.id.btnVerifyOtp)
        tvResendTimer = findViewById(R.id.tvResendTimer)
        tvResendAction = findViewById(R.id.tvResendAction)
        tvOtpMessage = findViewById(R.id.tvOtpMessage)
        
        tvOtpMessage.text = "Please enter the 6-digit OTP sent to\n$targetEmail"

        setupOtpInputs()
        startResendTimer()

        btnVerifyOtp.setOnClickListener {
            val otp = getOtpString()
            if (otp.length == 6) {
                verifyOtpWithApi(otp)
            } else {
                Toast.makeText(this, "Please enter all 6 digits", Toast.LENGTH_SHORT).show()
            }
        }

        tvResendAction.setOnClickListener {
            resendOtpApi()
        }
    }

    private fun getOtpString(): String {
        return etOtp1.text.toString() + etOtp2.text.toString() + 
               etOtp3.text.toString() + etOtp4.text.toString() + 
               etOtp5.text.toString() + etOtp6.text.toString()
    }

    private fun verifyOtpWithApi(otp: String) {
        ProgressManager.showProgress(this, "Verifying code...")
        
        val request = VerifyOtpRequest(targetEmail, otp)

        RetrofitClient.instance.verifyOtp(request).enqueue(object : Callback<GenericResponse> {
            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                ProgressManager.dismissProgress()
                if (response.isSuccessful && response.body()?.error == null) {
                    Toast.makeText(this@OtpVerificationActivity, "OTP Verified!", Toast.LENGTH_SHORT).show()
                    val intent = Intent(this@OtpVerificationActivity, ResetPasswordActivity::class.java)
                    intent.putExtra("EXTRA_EMAIL", targetEmail)
                    startActivity(intent)
                    finish()
                } else {
                    val errorBody = response.errorBody()?.string()
                    val errorMsg = try {
                        val json = org.json.JSONObject(errorBody ?: "")
                        json.optString("error", "Invalid or Expired OTP")
                    } catch (e: Exception) {
                        "Invalid or Expired OTP"
                    }
                    Toast.makeText(this@OtpVerificationActivity, errorMsg, Toast.LENGTH_SHORT).show()
                    clearOtpInputs()
                }
            }

            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                ProgressManager.dismissProgress()
                Toast.makeText(this@OtpVerificationActivity, "Network Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun resendOtpApi() {
        ProgressManager.showProgress(this, "Resending OTP...")
        
        val request = ForgotPasswordRequest(targetEmail)
        RetrofitClient.instance.forgotPassword(request).enqueue(object : Callback<GenericResponse> {
            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                ProgressManager.dismissProgress()
                if (response.isSuccessful && response.body()?.error == null) {
                    Toast.makeText(this@OtpVerificationActivity, "New OTP sent!", Toast.LENGTH_SHORT).show()
                    startResendTimer()
                } else {
                    Toast.makeText(this@OtpVerificationActivity, "Failed to resend OTP", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                ProgressManager.dismissProgress()
                Toast.makeText(this@OtpVerificationActivity, "Network Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun startResendTimer() {
        tvResendAction.visibility = View.GONE
        tvResendTimer.visibility = View.VISIBLE
        
        resendTimer?.cancel()
        resendTimer = object : CountDownTimer(30000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = millisUntilFinished / 1000
                tvResendTimer.text = "Resend OTP in 00:${String.format("%02d", seconds)}"
            }

            override fun onFinish() {
                tvResendTimer.visibility = View.GONE
                tvResendAction.visibility = View.VISIBLE
            }
        }.start()
    }

    private fun clearOtpInputs() {
        etOtp1.text.clear()
        etOtp2.text.clear()
        etOtp3.text.clear()
        etOtp4.text.clear()
        etOtp5.text.clear()
        etOtp6.text.clear()
        etOtp1.requestFocus()
    }

    private fun setupOtpInputs() {
        val editTexts = arrayOf(etOtp1, etOtp2, etOtp3, etOtp4, etOtp5, etOtp6)

        for (i in editTexts.indices) {
            editTexts[i].addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

                override fun afterTextChanged(s: Editable?) {
                    if (s?.length == 1 && i < editTexts.size - 1) {
                        editTexts[i + 1].requestFocus()
                    } else if (s?.length == 6 && i == 0) {
                        // Handle paste of 6 digits into first box
                        val pasted = s.toString()
                        for (j in editTexts.indices) {
                            editTexts[j].setText(pasted[j].toString())
                        }
                        editTexts[5].requestFocus()
                        editTexts[5].setSelection(1)
                    }
                }
            })

            editTexts[i].setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DEL) {
                    if (editTexts[i].text.isEmpty() && i > 0) {
                        editTexts[i - 1].requestFocus()
                        editTexts[i - 1].text.clear()
                    }
                }
                false
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        resendTimer?.cancel()
    }
}
