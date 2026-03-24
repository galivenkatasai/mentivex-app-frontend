package com.simats.mentivex

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody

class ChatActivity : BaseActivity() {

    private enum class RequestStatus {
        PENDING, APPROVED, DECLINED, NONE
    }

    private var currentStatus = RequestStatus.NONE
    private var isMentorRole = false
    private var requestId: Int = -1
    private var currentRequest: MentorshipRequest? = null
    
    private lateinit var myEmail: String
    private var targetMentorEmail: String? = null
    private var targetStudentEmail: String? = null

    private val messages = mutableListOf<ChatMessageData>()
    private lateinit var adapter: ChatAdapter
    
    private val chatPollHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var chatPollRunnable: Runnable? = null
    private var isChatPolling = false
    
    // File upload support
    private val downloadingFiles = mutableSetOf<String>()
    
    private val getContent = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            uploadFile(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
        myEmail = sharedPref.getString("user_email", "") ?: ""
        val myRole = sharedPref.getString("user_role", "") ?: ""
        isMentorRole = (myRole == "mentor")

        if (isMentorRole) {
            targetStudentEmail = intent.getStringExtra("student_email")
            if (targetStudentEmail == null) {
                Toast.makeText(this, "Please select a student first.", Toast.LENGTH_SHORT).show()
                finish()
                return
            }
        } else {
            targetMentorEmail = intent.getStringExtra("mentor_email")
            if (targetMentorEmail == null) {
                Toast.makeText(this, "Please select a mentor first.", Toast.LENGTH_SHORT).show()
                finish()
                return
            }
        }

        setupUI()
        setupRecyclerView()
        setupChatPolling()
        
        loadConnectionStatus(true)

        // Handle system back button to explicitly return Home
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val intent = if (isMentorRole) {
                    Intent(this@ChatActivity, MentorHomeActivity::class.java)
                } else {
                    Intent(this@ChatActivity, HomeActivity::class.java)
                }
                intent.flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                startActivity(intent)
                finish()
            }
        })
    }

    private fun setupChatPolling() {
        chatPollRunnable = object : Runnable {
            override fun run() {
                if (isChatPolling) {
                    if (currentStatus == RequestStatus.APPROVED && requestId != -1) {
                        loadMessagesSilent(requestId)
                    } else if (currentStatus == RequestStatus.PENDING) {
                        loadConnectionStatus(false)
                    }
                    chatPollHandler.postDelayed(this, 2000) // Poll every 2 seconds
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        isChatPolling = true
        chatPollRunnable?.let { chatPollHandler.post(it) }
    }

    override fun onStop() {
        super.onStop()
        isChatPolling = false
        chatPollRunnable?.let { chatPollHandler.removeCallbacks(it) }
    }
    
    override fun onDestroy() {
        super.onDestroy()
    }

    private fun loadConnectionStatus(showProgress: Boolean) {
        if (showProgress) {
            ProgressManager.showProgress(this, "Loading Chat...")
        }
        
        // Source email from storage
        val myEmail = this.myEmail.lowercase().trim()
        val studentEmail = if (isMentorRole) targetStudentEmail!!.lowercase().trim() else myEmail
        val mentorEmail = if (isMentorRole) myEmail else targetMentorEmail!!.lowercase().trim()

        RetrofitClient.instance.getStudentRequest(studentEmail, mentorEmail)
            .enqueue(object : retrofit2.Callback<GetSingleRequestResponse> {
                override fun onResponse(call: retrofit2.Call<GetSingleRequestResponse>, response: retrofit2.Response<GetSingleRequestResponse>) {
                    if (response.isSuccessful && response.body()?.request != null) {
                        val req = response.body()!!.request!!
                        currentRequest = req
                        requestId = req.id
                        
                        currentStatus = when(req.status) {
                            "ACCEPTED" -> RequestStatus.APPROVED
                            "DECLINED" -> RequestStatus.DECLINED
                            "PENDING" -> RequestStatus.PENDING
                            else -> RequestStatus.NONE
                        }

                        val partnerPhoto = if (isMentorRole) req.student_photo else req.mentor_photo
                        if (!partnerPhoto.isNullOrEmpty()) {
                            try {
                                val decodedBytes = android.util.Base64.decode(partnerPhoto, android.util.Base64.DEFAULT)
                                val bitmap = android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                                findViewById<ImageView>(R.id.ivPartnerProfile).setImageBitmap(bitmap)
                            } catch (e: Exception) {
                                findViewById<ImageView>(R.id.ivPartnerProfile).setImageResource(R.drawable.ic_avatar_default)
                            }
                        } else {
                            findViewById<ImageView>(R.id.ivPartnerProfile).setImageResource(R.drawable.ic_avatar_default)
                        }

                        updateStatusUI()

                        if (currentStatus == RequestStatus.APPROVED) {
                            loadMessages(requestId)
                        } else {
                            if (showProgress) ProgressManager.dismissProgress()
                        }
                    } else {
                        if (showProgress) ProgressManager.dismissProgress()
                        if (showProgress) {
                            val msg = response.body()?.error ?: "Connection request not found between $studentEmail and $mentorEmail"
                            Toast.makeText(this@ChatActivity, msg, Toast.LENGTH_LONG).show()
                            finish()
                        }
                    }
                }

                override fun onFailure(call: retrofit2.Call<GetSingleRequestResponse>, t: Throwable) {
                    if (showProgress) ProgressManager.dismissProgress()
                    if (showProgress) Toast.makeText(this@ChatActivity, "Network Error", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun loadMessagesSilent(reqId: Int) {
        RetrofitClient.instance.getMessages(reqId, myEmail).enqueue(object: retrofit2.Callback<GetMessagesResponse> {
            override fun onResponse(call: retrofit2.Call<GetMessagesResponse>, response: retrofit2.Response<GetMessagesResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val newMessages = response.body()?.messages ?: emptyList()
                    if (newMessages.size != messages.size) {
                        messages.clear()
                        messages.addAll(newMessages)
                        adapter.notifyDataSetChanged()
                        if (messages.isNotEmpty()) {
                            findViewById<RecyclerView>(R.id.recyclerChat).scrollToPosition(messages.size - 1)
                        }
                    }
                }
            }
            override fun onFailure(call: retrofit2.Call<GetMessagesResponse>, t: Throwable) {}
        })
    }

    private fun loadMessages(reqId: Int) {
        RetrofitClient.instance.getMessages(reqId, myEmail).enqueue(object: retrofit2.Callback<GetMessagesResponse> {
            override fun onResponse(call: retrofit2.Call<GetMessagesResponse>, response: retrofit2.Response<GetMessagesResponse>) {
                ProgressManager.dismissProgress()
                if (response.isSuccessful && response.body()?.status == "success") {
                    messages.clear()
                    messages.addAll(response.body()?.messages ?: emptyList())
                    adapter.notifyDataSetChanged()
                    if (messages.isNotEmpty()) {
                        findViewById<RecyclerView>(R.id.recyclerChat).scrollToPosition(messages.size - 1)
                    }
                }
            }
            override fun onFailure(call: retrofit2.Call<GetMessagesResponse>, t: Throwable) {
                ProgressManager.dismissProgress()
            }
        })
    }

    private fun setupUI() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<ImageView>(R.id.btnVideoCall).setOnClickListener { startVideoCall() }
        findViewById<ImageView>(R.id.btnMoreOptions).setOnClickListener { showMoreOptions() }
        findViewById<ImageView>(R.id.btnAttach)?.setOnClickListener {
            getContent.launch("*/*")
        }

        val etMessage = findViewById<EditText>(R.id.etMessage)
        val btnSend = findViewById<ImageView>(R.id.btnSend)
        
        btnSend.setOnClickListener {
            val text = etMessage.text.toString().trim()
            if (text.isNotEmpty() && requestId != -1) {
                sendMessage(text)
                etMessage.text.clear()
            }
        }

        findViewById<Button>(R.id.btnFindAnother).setOnClickListener {
             finish()
        }

        // Hide the expert manual accept/reject buttons since they're done in Dashboard now
        findViewById<View>(R.id.layoutExpertActions).visibility = View.GONE
        findViewById<View>(R.id.btnSimulateApprove).visibility = View.GONE
        findViewById<View>(R.id.btnSimulateExpert).visibility = View.GONE
    }

    private fun updateStatusUI() {
        val cardStatus = findViewById<View>(R.id.cardStatus)
        val txtTitle = findViewById<TextView>(R.id.txtStatusTitle)
        val txtSubtitle = findViewById<TextView>(R.id.txtStatusSubtitle)
        val badge = findViewById<TextView>(R.id.badgeStatus)
        val btnFindAnother = findViewById<Button>(R.id.btnFindAnother)
        
        val etMessage = findViewById<EditText>(R.id.etMessage)
        val btnSend = findViewById<ImageView>(R.id.btnSend)
        val btnVideo = findViewById<ImageView>(R.id.btnVideoCall)
        val recyclerChat = findViewById<View>(R.id.recyclerChat)
        val inputLayout = findViewById<View>(R.id.inputLayout)

        val partnerName = if (isMentorRole) targetStudentEmail?.split("@")?.get(0) else targetMentorEmail?.split("@")?.get(0)
        findViewById<TextView>(R.id.txtMentorName).text = partnerName ?: "Chat"

        when (currentStatus) {
            RequestStatus.PENDING -> {
                cardStatus.visibility = View.VISIBLE
                txtTitle.text = "Mentorship Request Sent"
                txtSubtitle.text = "Waiting for mentor approval to start chatting."
                badge.text = "Pending Approval"
                badge.setTextColor(Color.parseColor("#F59E0B"))
                badge.background.setTint(Color.parseColor("#FEF3C7"))

                btnFindAnother.visibility = View.GONE
                recyclerChat.visibility = View.GONE
                inputLayout.visibility = View.GONE
                
                findViewById<TextView>(R.id.txtHeaderStatus).text = "Request Pending"
            }
            RequestStatus.APPROVED -> {
                cardStatus.visibility = View.GONE
                recyclerChat.visibility = View.VISIBLE
                inputLayout.visibility = View.VISIBLE
                
                etMessage.isEnabled = true
                btnSend.isEnabled = true
                btnSend.background.setTint(Color.parseColor("#1E3A8A"))
                btnSend.setColorFilter(Color.WHITE)
                btnVideo.visibility = View.VISIBLE
                
                findViewById<TextView>(R.id.txtHeaderStatus).text = "Mentorship in Progress"
                findViewById<View>(R.id.viewOnlineIndicator).background.setTint(Color.parseColor("#22C55E"))
            }
            RequestStatus.DECLINED -> {
                cardStatus.visibility = View.VISIBLE
                if (isMentorRole) {
                     txtTitle.text = "Request Rejected"
                     txtSubtitle.text = "You declined this mentorship request."
                     btnFindAnother.visibility = View.GONE
                } else {
                     txtTitle.text = "Request Declined"
                     txtSubtitle.text = "The mentor declined your request. Please find another mentor."
                     btnFindAnother.visibility = View.VISIBLE
                     btnFindAnother.text = "Find Another Mentor"
                     btnFindAnother.setOnClickListener {
                         startActivity(Intent(this, MentorsActivity::class.java))
                         finish()
                     }
                }
                
                badge.text = "Declined"
                badge.setTextColor(Color.parseColor("#EF4444"))
                badge.background.setTint(Color.parseColor("#FEE2E2"))

                recyclerChat.visibility = View.GONE
                inputLayout.visibility = View.GONE
                
                findViewById<TextView>(R.id.txtHeaderStatus).text = "Request Declined"
                findViewById<View>(R.id.viewOnlineIndicator).background.setTint(Color.parseColor("#EF4444"))
            }
            else -> {
                cardStatus.visibility = View.GONE
                recyclerChat.visibility = View.GONE
                inputLayout.visibility = View.GONE
            }
        }
    }

    private fun setupRecyclerView() {
        val recycler = findViewById<RecyclerView>(R.id.recyclerChat)
        adapter = ChatAdapter(messages)
        recycler.layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = true
        }
        recycler.adapter = adapter
    }

    private fun sendMessage(text: String, msgType: String = "text", fileName: String? = null, filePath: String? = null) {
        val receiverEmail = if (isMentorRole) targetStudentEmail!! else targetMentorEmail!!
        val sendReq = SendMessageRequest(requestId, myEmail, receiverEmail, text, msgType, fileName, filePath)
        
        RetrofitClient.instance.sendMessage(sendReq).enqueue(object: retrofit2.Callback<GenericResponse> {
            override fun onResponse(call: retrofit2.Call<GenericResponse>, response: retrofit2.Response<GenericResponse>) {
                if (response.isSuccessful) {
                    // Local echo with true mock timestamp
                    val dateFormat = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.ENGLISH)
                    val mockCreatedAt = dateFormat.format(Date())

                    messages.add(ChatMessageData(-1, requestId, myEmail, receiverEmail, text, mockCreatedAt, msgType, fileName, filePath))
                    adapter.notifyItemInserted(messages.size - 1)
                    findViewById<RecyclerView>(R.id.recyclerChat).smoothScrollToPosition(messages.size - 1)
                } else {
                    Toast.makeText(this@ChatActivity, "Failed to send", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: retrofit2.Call<GenericResponse>, t: Throwable) {
                Toast.makeText(this@ChatActivity, "Network Error", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun uploadFile(uri: Uri) {
        val contentResolver = contentResolver
        val mimeType = contentResolver.getType(uri) ?: "application/octet-stream"
        
        // Extract original file name
        var filename = "attachment_file"
        val cursor = contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1) filename = it.getString(nameIndex)
            }
        }
        
        try {
            val inputStream = contentResolver.openInputStream(uri) ?: return
            val bytes = inputStream.readBytes()
            inputStream.close()
            
            val mediaType = mimeType.toMediaTypeOrNull()
            val requestBody = bytes.toRequestBody(mediaType)
            val multipartBody = okhttp3.MultipartBody.Part.createFormData("file", filename, requestBody)
            
            ProgressManager.showProgress(this, "Uploading File...")
            RetrofitClient.instance.uploadFile(multipartBody).enqueue(object : retrofit2.Callback<UploadFileResponse> {
                override fun onResponse(call: retrofit2.Call<UploadFileResponse>, response: retrofit2.Response<UploadFileResponse>) {
                    ProgressManager.dismissProgress()
                    if (response.isSuccessful && response.body()?.status == "success") {
                        val serverFilename = response.body()?.filename
                        if (!serverFilename.isNullOrEmpty()) {
                            // Send file as message with metadata
                            sendMessage("[FILE]$filename", "file", filename, serverFilename)
                        }
                    } else {
                        Toast.makeText(this@ChatActivity, "Upload failed: ${response.message()}", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: retrofit2.Call<UploadFileResponse>, t: Throwable) {
                    ProgressManager.dismissProgress()
                    Toast.makeText(this@ChatActivity, "Network Error", Toast.LENGTH_SHORT).show()
                }
            })
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to read file", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
        }
    }
    
    fun openOrDownloadFile(url: String, cleanName: String) {
        val downloadsDir = getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)
        val localFile = java.io.File(downloadsDir, cleanName)
        
        if (localFile.exists()) {
            try {
                val fileUri = androidx.core.content.FileProvider.getUriForFile(
                    this,
                    "$packageName.fileprovider",
                    localFile
                )
                val openIntent = Intent(Intent.ACTION_VIEW)
                
                // Determine MIME type
                val extension = localFile.extension
                val mimeType = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.lowercase(Locale.getDefault())) ?: "*/*"
                
                openIntent.setDataAndType(fileUri, mimeType)
                openIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(openIntent)
                return
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        
        if (downloadingFiles.contains(cleanName)) {
            Toast.makeText(this, "Downloading...", Toast.LENGTH_SHORT).show()
            return
        }
        
        // File doesn't exist locally, start new download
        downloadingFiles.add(cleanName)
        Toast.makeText(this, "Download Started...", Toast.LENGTH_SHORT).show()
        
        Thread {
            try {
                val connection = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                connection.requestMethod = "GET"
                connection.connect()
                
                if (connection.responseCode == java.net.HttpURLConnection.HTTP_OK) {
                    val input = connection.inputStream
                    val output = java.io.FileOutputStream(localFile)
                    
                    val buffer = ByteArray(4096)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                    }
                    
                    output.close()
                    input.close()
                    
                    runOnUiThread {
                        downloadingFiles.remove(cleanName)
                        Toast.makeText(this@ChatActivity, "Download complete! Click to open.", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    runOnUiThread {
                        downloadingFiles.remove(cleanName)
                        Toast.makeText(this@ChatActivity, "Download failed on server", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                if (localFile.exists()) localFile.delete()
                runOnUiThread {
                    downloadingFiles.remove(cleanName)
                    Toast.makeText(this@ChatActivity, "Download failed", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun startVideoCall() {
        if (!android.provider.Settings.canDrawOverlays(this)) {
            val intent = Intent(
                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            Toast.makeText(this, "Please grant overlay permissions for Picture-in-Picture mode.", Toast.LENGTH_LONG).show()
            return
        }

        val receiverEmail = if (isMentorRole) targetStudentEmail!! else targetMentorEmail!!
        val req = StartCallRequest(myEmail, receiverEmail)
        
        ProgressManager.showProgress(this, "Starting Call...")
        RetrofitClient.instance.startCall(req).enqueue(object : retrofit2.Callback<StartCallResponse> {
            override fun onResponse(call: retrofit2.Call<StartCallResponse>, response: retrofit2.Response<StartCallResponse>) {
                ProgressManager.dismissProgress()
                if (response.isSuccessful && response.body()?.room_name != null) {
                    val roomName = response.body()!!.room_name!!
                    CallManager.startCall(roomName, myEmail, receiverEmail)
                    
                    val intent = Intent(this@ChatActivity, VideoCallActivity::class.java).apply {
                        putExtra("ROOM_NAME", roomName)
                        putExtra("OTHER_EMAIL", receiverEmail)
                    }
                    startActivity(intent)
                } else {
                    Toast.makeText(this@ChatActivity, "Couldn't start call", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: retrofit2.Call<StartCallResponse>, t: Throwable) {
                ProgressManager.dismissProgress()
                Toast.makeText(this@ChatActivity, "Network Error", Toast.LENGTH_SHORT).show()
            }
        })
    }


    
    private fun dpToPx(dp: Int): Int = (dp * resources.displayMetrics.density).toInt()
    
    private fun showMoreOptions() {
        val options = arrayOf("View Profile", "End Chat")
        AlertDialog.Builder(this).setItems(options) { _, which ->
            when (which) {
                0 -> currentRequest?.let { showProfileDialog(it) }
                1 -> confirmEndChat()
            }
        }.show()
    }

    private fun showProfileDialog(req: MentorshipRequest) {
        val context = this
        val dialogView = android.view.LayoutInflater.from(context).inflate(R.layout.dialog_profile_card, null)
        
        val ivProfile = dialogView.findViewById<com.google.android.material.imageview.ShapeableImageView>(R.id.ivProfileCard)
        val tvName = dialogView.findViewById<TextView>(R.id.tvNameCard)
        val tvSub1 = dialogView.findViewById<TextView>(R.id.tvSub1Card)
        val tvSub2 = dialogView.findViewById<TextView>(R.id.tvSub2Card)
        val tvSub3 = dialogView.findViewById<TextView>(R.id.tvSub3Card)

        if (isMentorRole) {
            // Mentor viewing Student
            tvName.text = req.student_name ?: "Student"
            tvSub1.text = "Current Status: ${req.student_role ?: "Student"}"
            tvSub1.visibility = View.VISIBLE
            
            val cleanedGoal = req.student_goal?.replace(Regex("^(Goal:\\s*|Primary Goal:\\s*)", RegexOption.IGNORE_CASE), "")?.trim() ?: "Learning"
            tvSub2.text = "Primary Goal: $cleanedGoal"
            tvSub2.visibility = View.VISIBLE
            tvSub3.visibility = View.GONE
            
            if (!req.student_photo.isNullOrEmpty()) {
                try {
                    val decodedBytes = android.util.Base64.decode(req.student_photo, android.util.Base64.DEFAULT)
                    val bitmap = android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                    ivProfile.setImageBitmap(bitmap)
                    ivProfile.scaleType = ImageView.ScaleType.CENTER_CROP
                } catch (e: Exception) { ivProfile.setImageResource(R.drawable.ic_avatar_default) }
            }
        } else {
            // Student viewing Mentor
            tvName.text = req.mentor_name ?: "Mentor"
            tvSub1.text = req.mentor_job_role ?: "Mentor"
            val cleanedExp = req.mentor_experience?.replace(Regex("^Experience:\\s*", RegexOption.IGNORE_CASE), "")?.trim() ?: "Not specified"
            tvSub2.text = "Experience: $cleanedExp"
            tvSub3.text = "Expertise: ${req.mentor_expertise ?: "Not specified"}"
            tvSub1.visibility = View.VISIBLE
            tvSub2.visibility = View.VISIBLE
            tvSub3.visibility = View.VISIBLE

            if (!req.mentor_photo.isNullOrEmpty()) {
                try {
                    val decodedBytes = android.util.Base64.decode(req.mentor_photo, android.util.Base64.DEFAULT)
                    val bitmap = android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                    ivProfile.setImageBitmap(bitmap)
                    ivProfile.scaleType = ImageView.ScaleType.CENTER_CROP
                } catch (e: Exception) { ivProfile.setImageResource(R.drawable.ic_avatar_default) }
            }
        }

        AlertDialog.Builder(context)
            .setView(dialogView)
            .setPositiveButton("Close", null)
            .show()
    }

    private fun confirmEndChat() {
        AlertDialog.Builder(this)
            .setTitle("End Chat?")
            .setMessage("This will remove your connection and delete all messages. This action cannot be undone.")
            .setPositiveButton("End Chat") { _, _ ->
                if (requestId != -1) {
                    ProgressManager.showProgress(this, "Ending Chat...")
                    RetrofitClient.instance.endChat(EndChatRequest(requestId)).enqueue(object : retrofit2.Callback<GenericResponse> {
                        override fun onResponse(call: retrofit2.Call<GenericResponse>, response: retrofit2.Response<GenericResponse>) {
                            ProgressManager.dismissProgress()
                            if (response.isSuccessful) {
                                Toast.makeText(this@ChatActivity, "Chat ended successfully.", Toast.LENGTH_SHORT).show()
                                val intent = if (isMentorRole) Intent(this@ChatActivity, MentorHomeActivity::class.java) else Intent(this@ChatActivity, HomeActivity::class.java)
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                startActivity(intent)
                                finish()
                            } else {
                                Toast.makeText(this@ChatActivity, "Failed to end chat.", Toast.LENGTH_SHORT).show()
                            }
                        }
                        override fun onFailure(call: retrofit2.Call<GenericResponse>, t: Throwable) {
                            ProgressManager.dismissProgress()
                            Toast.makeText(this@ChatActivity, "Network Error", Toast.LENGTH_SHORT).show()
                        }
                    })
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    fun showDeleteMessageDialog(msg: ChatMessageData, position: Int) {
        if (msg.id <= 0) {
            Toast.makeText(this, "Message is still syncing. Please wait a moment.", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Delete Message?")
            .setMessage("This will remove the message for everyone. This action cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                ProgressManager.showProgress(this, "Deleting...")
                RetrofitClient.instance.deleteMessage(DeleteMessageRequest(msg.id, myEmail)).enqueue(object : retrofit2.Callback<GenericResponse> {
                    override fun onResponse(call: retrofit2.Call<GenericResponse>, response: retrofit2.Response<GenericResponse>) {
                        ProgressManager.dismissProgress()
                        if (response.isSuccessful && response.body()?.status == "success") {
                            Toast.makeText(this@ChatActivity, "Message deleted.", Toast.LENGTH_SHORT).show()
                            // Update UI
                            messages.removeAt(position)
                            adapter.notifyItemRemoved(position)
                            adapter.notifyItemRangeChanged(position, messages.size)
                        } else {
                            Toast.makeText(this@ChatActivity, "Failed to delete.", Toast.LENGTH_SHORT).show()
                        }
                    }
                    override fun onFailure(call: retrofit2.Call<GenericResponse>, t: Throwable) {
                        ProgressManager.dismissProgress()
                        Toast.makeText(this@ChatActivity, "Network Error", Toast.LENGTH_SHORT).show()
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // Adapter Class
    inner class ChatAdapter(private val msgs: List<ChatMessageData>) : RecyclerView.Adapter<ChatAdapter.ChatViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
            val layout = android.widget.LinearLayout(parent.context).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                layoutParams = RecyclerView.LayoutParams(
                    RecyclerView.LayoutParams.MATCH_PARENT, 
                    RecyclerView.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(16, 8, 16, 8) }
            }
            
            val bubbleText = TextView(parent.context).apply {
                id = View.generateViewId()
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                )
                maxWidth = (parent.resources.displayMetrics.widthPixels * 0.75).toInt()
                textSize = 16f
                setPadding(32, 24, 32, 24)
            }
            
            val timeText = TextView(parent.context).apply {
                id = View.generateViewId()
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                )
                textSize = 10f
                setTextColor(Color.GRAY)
                setPadding(0, 0, 0, 4) // Padding bottom instead of top
            }

            layout.addView(timeText)
            layout.addView(bubbleText)
            
            return ChatViewHolder(layout, bubbleText, timeText)
        }

        private fun formatDateString(createdAt: String?): String {
            val dateFormatLocal = SimpleDateFormat("h:mm a", Locale.getDefault())
            if (createdAt.isNullOrEmpty()) {
                return dateFormatLocal.format(Date(System.currentTimeMillis()))
            }
            return try {
                // Ignore the 'GMT' timezone text provided by the naive Flask backend 
                val parser = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss", Locale.ENGLISH)
                val date = parser.parse(createdAt)
                dateFormatLocal.format(date ?: Date())
            } catch(e: Exception) {
                dateFormatLocal.format(Date(System.currentTimeMillis()))
            }
        }

        override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
            val msg = msgs[position]
            holder.text.text = msg.message
            
            val msgDateStr = formatDateString(msg.created_at)
            holder.time.text = msgDateStr

            // Hide timestamp if the previous message was sent in the identical minute
            if (position > 0) {
                 val prevMsg = msgs[position - 1]
                 val prevDateStr = formatDateString(prevMsg.created_at)
                 
                 if (msgDateStr == prevDateStr) {
                     holder.time.visibility = View.GONE
                 } else {
                     holder.time.visibility = View.VISIBLE
                 }
            } else {
                 holder.time.visibility = View.VISIBLE
            }

            val isMe = (msg.sender_email == myEmail)

            if (!isMe) {
                // Left Aligned (Receiver)
                (holder.itemView as android.widget.LinearLayout).gravity = android.view.Gravity.START
                holder.text.setBackgroundResource(R.drawable.ic_chat_bubble_mentor)
                holder.text.setTextColor(Color.parseColor("#1E293B"))
            } else {
                // Right Aligned (Sender)
                (holder.itemView as android.widget.LinearLayout).gravity = android.view.Gravity.END
                holder.text.setBackgroundResource(R.drawable.ic_chat_bubble_student)
                holder.text.setTextColor(Color.WHITE)
            }
            
            if (msg.msg_type == "file" || msg.message.startsWith("[FILE]")) {
                val fileNameForDisplay = msg.file_name ?: msg.message.removePrefix("[FILE]").substringAfter('_')
                val serverFileName = msg.file_path ?: msg.message.removePrefix("[FILE]")
                
                holder.text.text = "\uD83D\uDCCE $fileNameForDisplay" 
                holder.text.setTypeface(null, android.graphics.Typeface.ITALIC)
                
                if (isMe) {
                    var longClickActive = false
                    holder.text.setOnTouchListener { v, event ->
                        when (event.action) {
                            android.view.MotionEvent.ACTION_DOWN -> {
                                longClickActive = true
                                v.handler.postDelayed({
                                    if (longClickActive) {
                                        longClickActive = false
                                        (v.context as? ChatActivity)?.showDeleteMessageDialog(msg, holder.adapterPosition)
                                    }
                                }, 2000)
                                true
                            }
                            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                                val wasLongClick = !longClickActive
                                longClickActive = false
                                if (!wasLongClick) {
                                    val url = "${RetrofitClient.BASE_URL}download-file/$serverFileName"
                                    (holder.itemView.context as? ChatActivity)?.openOrDownloadFile(url, fileNameForDisplay)
                                }
                                true
                            }
                            else -> false
                        }
                    }
                } else {
                    holder.text.setOnTouchListener(null)
                    holder.text.setOnClickListener {
                        val url = "${RetrofitClient.BASE_URL}download-file/$serverFileName"
                        (holder.itemView.context as? ChatActivity)?.openOrDownloadFile(url, fileNameForDisplay)
                    }
                }
            } else {
                holder.text.text = msg.message
                holder.text.setTypeface(null, android.graphics.Typeface.NORMAL)
                
                if (isMe) {
                    var longClickActiveText = false
                    holder.text.setOnTouchListener { v, event ->
                        when (event.action) {
                            android.view.MotionEvent.ACTION_DOWN -> {
                                longClickActiveText = true
                                v.handler.postDelayed({
                                    if (longClickActiveText) {
                                        longClickActiveText = false
                                        (v.context as? ChatActivity)?.showDeleteMessageDialog(msg, holder.adapterPosition)
                                    }
                                }, 2000)
                                true
                            }
                            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                                longClickActiveText = false
                                true
                            }
                            else -> false
                        }
                    }
                } else {
                    holder.text.setOnTouchListener(null)
                    holder.text.setOnClickListener(null)
                }
            }
        }

        override fun getItemCount() = msgs.size

        inner class ChatViewHolder(view: View, val text: TextView, val time: TextView) : RecyclerView.ViewHolder(view)
    }
}
