package com.simats.mentivex

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import android.content.BroadcastReceiver
import android.content.IntentFilter
import org.jitsi.meet.sdk.JitsiMeetActivityDelegate
import org.jitsi.meet.sdk.JitsiMeetConferenceOptions
import org.jitsi.meet.sdk.JitsiMeetView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.jitsi.meet.sdk.JitsiMeetActivityInterface
import com.facebook.react.modules.core.PermissionListener

class VideoCallActivity : AppCompatActivity(), JitsiMeetActivityInterface {

    private var jitsiView: JitsiMeetView? = null
    private lateinit var roomName: String
    private lateinit var tvReconnecting: TextView
    private var isNetworkLost = false
    private lateinit var connectivityManager: ConnectivityManager
    private lateinit var networkCallback: ConnectivityManager.NetworkCallback

    private var isCallJoined = false
    private var isCallEnded = false

    private val broadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action
            if (action == "org.jitsi.meet.CONFERENCE_JOINED") {
                isCallJoined = true
            }
            if (action == "org.jitsi.meet.CONFERENCE_TERMINATED" || action == "org.jitsi.meet.READY_TO_CLOSE") {
                if (isCallJoined && !isCallEnded) {
                    isCallEnded = true
                    setCallEnded()
                } else if (!isCallJoined && !isCallEnded) {
                    isCallEnded = true
                    finish() // Close without rating if never joined
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_video_call)

        roomName = intent.getStringExtra("ROOM_NAME") ?: CallManager.currentRoomName ?: ""
        if (roomName.isEmpty()) {
            Toast.makeText(this, "Room not specified", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Store the other person's email so we can rate them later
        val otherEmail = intent.getStringExtra("OTHER_EMAIL")
        if (!otherEmail.isNullOrEmpty()) {
            CallManager.otherEmail = otherEmail
        }

        tvReconnecting = findViewById(R.id.tvReconnecting)
        
        setupNetworkListener()
        
        if (allPermissionsGranted()) {
            initializeJitsi()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO),
                101
            )
        }
        
        val intentFilter = IntentFilter().apply {
            addAction("org.jitsi.meet.CONFERENCE_JOINED")
            addAction("org.jitsi.meet.CONFERENCE_TERMINATED")
            addAction("org.jitsi.meet.READY_TO_CLOSE")
        }
        LocalBroadcastManager.getInstance(this).registerReceiver(broadcastReceiver, intentFilter)
    }
    
    private fun allPermissionsGranted() = arrayOf(
        Manifest.permission.CAMERA, 
        Manifest.permission.RECORD_AUDIO
    ).all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun initializeJitsi() {
        val container = findViewById<FrameLayout>(R.id.jitsiViewContainer)
        jitsiView = JitsiMeetView(this)
        
        val options = JitsiMeetConferenceOptions.Builder()
            .setServerURL(java.net.URL("https://meet.ffmuc.net"))
            .setRoom(roomName)
            .setAudioMuted(false)
            .setVideoMuted(false)
            .setFeatureFlag("welcomepage.enabled", false)
            .setFeatureFlag("pip.enabled", true) // Use Jitsi's native PiP support
            .setConfigOverride("resolution", 720)
            .setConfigOverride("videoQuality.maxBitratesVideo.low", 200000)
            .setConfigOverride("videoQuality.maxBitratesVideo.standard", 500000)
            .setConfigOverride("videoQuality.maxBitratesVideo.high", 1500000)
            .build()
            
        jitsiView?.join(options)
        container.addView(jitsiView)
    }

    private fun setupNetworkListener() {
        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
            
        networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onLost(network: Network) {
                isNetworkLost = true
                runOnUiThread { tvReconnecting.visibility = View.VISIBLE }
            }

            override fun onAvailable(network: Network) {
                if (isNetworkLost) {
                    isNetworkLost = false
                    runOnUiThread { 
                        tvReconnecting.visibility = View.GONE 
                        // Re-join logic if Jitsi auto-reconnect fails
                        val container = findViewById<FrameLayout>(R.id.jitsiViewContainer)
                        container.removeAllViews()
                        initializeJitsi()
                    }
                }
            }
        }
        connectivityManager.registerNetworkCallback(request, networkCallback)
    }
    
    // Trigger Native Android Picture-in-Picture when Back is pressed
    override fun onBackPressed() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val params = android.app.PictureInPictureParams.Builder().build()
            enterPictureInPictureMode(params)
        } else {
            JitsiMeetActivityDelegate.onBackPressed()
        }
    }

    // Trigger Native Android Picture-in-Picture when Home is pressed
    override fun onUserLeaveHint() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val params = android.app.PictureInPictureParams.Builder().build()
            enterPictureInPictureMode(params)
        }
        super.onUserLeaveHint()
    }
    
    fun setCallEnded() {
        // Retrieve the email before clearing state
        val emailToRate = CallManager.otherEmail ?: ""
        
        // Only called when user actually presses red button inside Jitsi
        CallManager.endCall()
        val request = UpdateCallStatusRequest(roomName, "ended")
        RetrofitClient.instance.updateCallStatus(request).enqueue(object: Callback<GenericResponse> {
            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {}
            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {}
        })
        
        // Launch Feedback Activity
        val intent = Intent(this, FeedbackActivity::class.java)
        intent.putExtra("RATEE_EMAIL", emailToRate)
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        LocalBroadcastManager.getInstance(this).unregisterReceiver(broadcastReceiver)
        jitsiView = null
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (e: Exception) {}
        JitsiMeetActivityDelegate.onHostDestroy(this)
    }

    override fun onResume() {
        super.onResume()
        JitsiMeetActivityDelegate.onHostResume(this)
    }

    override fun onStop() {
        super.onStop()
        JitsiMeetActivityDelegate.onHostPause(this)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        JitsiMeetActivityDelegate.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        if (requestCode == 101) {
            if (allPermissionsGranted()) {
                initializeJitsi()
            } else {
                Toast.makeText(this, "Camera & Mic permissions are required for Video Calls", Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }
    
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        JitsiMeetActivityDelegate.onActivityResult(this, requestCode, resultCode, data)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        JitsiMeetActivityDelegate.onNewIntent(intent)
    }

    override fun requestPermissions(
        permissions: Array<out String>?,
        requestCode: Int,
        listener: PermissionListener?
    ) {
        JitsiMeetActivityDelegate.requestPermissions(this, permissions, requestCode, listener)
    }
}
