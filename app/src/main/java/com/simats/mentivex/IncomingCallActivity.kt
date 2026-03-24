package com.simats.mentivex

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class IncomingCallActivity : AppCompatActivity() {

    private lateinit var roomName: String
    private lateinit var callerEmail: String
    private var isHandlingAction = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_incoming_call)

        roomName = intent.getStringExtra("ROOM_NAME") ?: ""
        callerEmail = intent.getStringExtra("CALLER_EMAIL") ?: ""
        val callerName = intent.getStringExtra("CALLER_NAME") ?: "Someone"
        val callerPhoto = intent.getStringExtra("CALLER_PHOTO") ?: ""

        if (roomName.isEmpty() || callerEmail.isEmpty()) {
            Toast.makeText(this, "Invalid call data", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        findViewById<TextView>(R.id.tvCallerName).text = callerName

        val ivPhoto = findViewById<ImageView>(R.id.ivCallerPhoto)
        if (callerPhoto.isNotEmpty()) {
            try {
                val decodedBytes = Base64.decode(callerPhoto, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                ivPhoto.setImageBitmap(bitmap)
            } catch (e: Exception) {
                ivPhoto.setImageResource(R.drawable.ic_avatar_default)
            }
        }

        findViewById<LinearLayout>(R.id.btnAccept).setOnClickListener {
            handleCallAction("ongoing")
        }

        findViewById<LinearLayout>(R.id.btnDecline).setOnClickListener {
            handleCallAction("declined")
        }
    }

    private fun handleCallAction(status: String) {
        if (isHandlingAction) return
        isHandlingAction = true

        val request = UpdateCallStatusRequest(roomName, status)
        RetrofitClient.instance.updateCallStatus(request).enqueue(object : Callback<GenericResponse> {
            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                if (status == "ongoing") {
                    val receiverEmail = getSharedPreferences("mentivex_user_prefs", MODE_PRIVATE)
                                            .getString("user_email", "") ?: ""
                    
                    CallManager.startCall(roomName, callerEmail, receiverEmail)
                    
                    val intent = Intent(this@IncomingCallActivity, VideoCallActivity::class.java).apply {
                        putExtra("ROOM_NAME", roomName)
                        putExtra("OTHER_EMAIL", callerEmail)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    startActivity(intent)
                    finish()
                } else {
                    finish()
                }
            }

            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                Toast.makeText(this@IncomingCallActivity, "Network Error", Toast.LENGTH_SHORT).show()
                isHandlingAction = false
            }
        })
    }
    
    override fun onBackPressed() {
        // Prevent back button from ignoring the call
        handleCallAction("declined")
        super.onBackPressed()
    }
}
