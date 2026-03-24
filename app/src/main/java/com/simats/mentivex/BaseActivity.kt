package com.simats.mentivex

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

abstract class BaseActivity : AppCompatActivity() {

    private val pollHandler = Handler(Looper.getMainLooper())
    private var pollRunnable: Runnable? = null
    private var isPolling = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupCallPolling()
    }

    private fun setupCallPolling() {
        pollRunnable = object : Runnable {
            override fun run() {
                if (isPolling) {
                    checkIncomingCall()
                    pollHandler.postDelayed(this, 1500) // Poll every 1.5 seconds
                }
            }
        }
    }

    private fun checkIncomingCall() {
        if (CallManager.isCallActive) return

        val myEmail = getSharedPreferences("mentivex_user_prefs", MODE_PRIVATE)
            .getString("user_email", "")?.lowercase()?.trim() ?: return

        if (myEmail.isEmpty()) return

        RetrofitClient.instance.checkIncomingCall(myEmail)
            .enqueue(object : Callback<CheckIncomingCallResponse> {
                override fun onResponse(call: Call<CheckIncomingCallResponse>, response: Response<CheckIncomingCallResponse>) {
                    if (response.isSuccessful && response.body()?.incoming == true) {
                        val callData = response.body()!!

                        if (!isFinishing && !isDestroyed) {
                            val intent = Intent(this@BaseActivity, IncomingCallActivity::class.java).apply {
                                putExtra("ROOM_NAME", callData.room_name)
                                putExtra("CALLER_EMAIL", callData.caller_email)
                                putExtra("CALLER_NAME", callData.caller_name)
                                putExtra("CALLER_PHOTO", callData.caller_photo)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            }
                            startActivity(intent)
                        }
                    }
                }
                override fun onFailure(call: Call<CheckIncomingCallResponse>, t: Throwable) {}
            })
    }

    override fun onStart() {
        super.onStart()
        isPolling = true
        pollRunnable?.let { pollHandler.post(it) }
    }

    override fun onStop() {
        super.onStop()
        isPolling = false
        pollRunnable?.let { pollHandler.removeCallbacks(it) }
    }
}
