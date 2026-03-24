package com.simats.mentivex

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.ShapeAppearanceModel
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat

// Data Model included in Activity file
data class Mentor(
    val email: String = "",
    val name: String = "",
    val job_role: String = "",
    val expertise: String = "",
    val target_mentees: String = "",
    val matchPercentage: Int = 0,
    val profile_photo: String? = null,
    val rating: Float = 0.0f,
    val isOnline: Boolean = true,
    var requestStatus: RequestStatus = RequestStatus.NONE
)

data class MentorsResponse(
    val mentors: List<Mentor>? = null,
    val status: String? = null,
    val error: String? = null
)

enum class RequestStatus {
    NONE, SENT, ACCEPTED
}

class MentorsActivity : AppCompatActivity() {

    private var allMentors = listOf<Mentor>()
    private var searchHandler = Handler(Looper.getMainLooper())
    private var searchRunnable: Runnable? = null
    private lateinit var llMentorsList: LinearLayout

    private var recommendedMentors: List<Mentor> = listOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mentors)

        llMentorsList = findViewById(R.id.llMentorsList)

        setupHeader()
        fetchMentors()
        setupSearch()
        setupNavigation()

        // Handle system back button to explicitly return Home
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                navigateToHome()
            }
        })
    }

    override fun onResume() {
        super.onResume()
        fetchMentors()
    }

    private fun navigateToHome() {
        val intent = Intent(this, HomeActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        startActivity(intent)
        finish()
    }

    private fun setupHeader() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            navigateToHome()
        }
    }

    private fun fetchMentors(query: String? = null) {
        val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
        val studentEmail = sharedPref.getString("user_email", null)

        val loadingMsg = if (query.isNullOrEmpty()) "Finding best matches..." else "Searching..."
        ProgressManager.showProgress(this, loadingMsg)
        
        RetrofitClient.instance.getMentors(studentEmail, query).enqueue(object : retrofit2.Callback<MentorsResponse> {
            override fun onResponse(call: retrofit2.Call<MentorsResponse>, response: retrofit2.Response<MentorsResponse>) {
                ProgressManager.dismissProgress()
                if (response.isSuccessful && response.body()?.status == "success") {
                    val mentors = response.body()?.mentors ?: emptyList()
                    populateMentors(mentors)
                } else {
                    populateMentors(emptyList())
                }
            }

            override fun onFailure(call: retrofit2.Call<MentorsResponse>, t: Throwable) {
                ProgressManager.dismissProgress()
                Toast.makeText(this@MentorsActivity, "Network error: ${t.message}", Toast.LENGTH_SHORT).show()
                populateMentors(emptyList())
            }
        })
    }

    // Programmatically populate the list instead of using Adapter/RecyclerView
    private fun populateMentors(mentors: List<Mentor>) {
        llMentorsList.removeAllViews()
        val layoutEmpty = findViewById<LinearLayout>(R.id.layoutEmptyState)
        
        // Sort mentors by rating descending to ensure higher rated ones appear first
        val sortedMentors = mentors.sortedByDescending { it.rating }
        
        if (sortedMentors.isEmpty()) {
            layoutEmpty.visibility = View.VISIBLE
            llMentorsList.visibility = View.GONE
        } else {
            layoutEmpty.visibility = View.GONE
            llMentorsList.visibility = View.VISIBLE
            for (mentor in sortedMentors) {
                val cardView = createMentorCard(mentor)
                llMentorsList.addView(cardView)
            }
        }
    }

    private fun createMentorCard(mentor: Mentor): View {
        val card = CardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, dpToPx(16))
            }
            radius = dpToPx(16).toFloat()
            cardElevation = dpToPx(4).toFloat()
            setCardBackgroundColor(Color.WHITE)
            setContentPadding(dpToPx(12), dpToPx(12), dpToPx(12), dpToPx(12))
        }

        val mainRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        // 1. Profile Photo (LHS)
        val profileContainer = android.widget.FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(dpToPx(80), dpToPx(80))
        }

        val imgProfile = ShapeableImageView(this).apply {
            layoutParams = android.widget.FrameLayout.LayoutParams(dpToPx(80), dpToPx(80))
            shapeAppearanceModel = ShapeAppearanceModel.builder()
                .setAllCorners(CornerFamily.ROUNDED, dpToPx(40).toFloat()) // Fully round for 80dp
                .build()
            scaleType = ImageView.ScaleType.CENTER_CROP
            
            if (!mentor.profile_photo.isNullOrEmpty()) {
                try {
                    val decodedBytes = android.util.Base64.decode(mentor.profile_photo, android.util.Base64.DEFAULT)
                    val bitmap = android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                    setImageBitmap(bitmap)
                } catch (e: Exception) {
                    setImageResource(R.drawable.ic_avatar_default)
                }
            } else {
                setImageResource(R.drawable.ic_avatar_default)
            }
        }
        profileContainer.addView(imgProfile)

        // 2. Info Container (Center)
        val infoContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f).apply {
                marginStart = dpToPx(16)
                marginEnd = dpToPx(8)
            }
            gravity = Gravity.CENTER_VERTICAL
        }

        val tvName = TextView(this).apply {
            text = mentor.name
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.BLACK)
        }

        val tvJob = TextView(this).apply {
            text = mentor.job_role
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1A237E"))
            setPadding(0, dpToPx(2), 0, 0)
        }

        val tvSkills = TextView(this).apply {
            val cleanExpertise = mentor.expertise.removePrefix("Skills:").trim()
            text = "Skills: $cleanExpertise"
            textSize = 12f
            setTextColor(Color.parseColor("#64748B"))
            setPadding(0, dpToPx(2), 0, 0)
        }

        val tvTarget = TextView(this).apply {
            val cleanTarget = mentor.target_mentees.removePrefix("Target Mentees:").removePrefix("Target:").trim()
            text = "Target Mentees: $cleanTarget"
            textSize = 12f
            setTextColor(Color.parseColor("#0F172A"))
            setTypeface(null, Typeface.ITALIC)
            setPadding(0, dpToPx(2), 0, 0)
        }

        infoContainer.addView(tvName)
        infoContainer.addView(tvJob)
        infoContainer.addView(tvSkills)
        infoContainer.addView(tvTarget)

        // 3. Action Container (Bottom Row logic but integrated or separate?)
        // Let's put Rating and Button in a column or right side.
        // The user said "profile photo at left centered text as job role skills... and below that send request"
        // I'll put the button below the info in the center column or as a separate row.
        
        val actionContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        val ratingBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dpToPx(8))
        }
        val star = ImageView(this).apply {
            setImageResource(android.R.drawable.btn_star_big_on)
            layoutParams = LinearLayout.LayoutParams(dpToPx(16), dpToPx(16))
            setColorFilter(Color.parseColor("#F59E0B"))
        }
        val tvRating = TextView(this).apply {
            text = if (mentor.rating > 0) String.format("%.1f", mentor.rating) else "New"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setPadding(dpToPx(4), 0, 0, 0)
        }
        ratingBox.addView(star)
        ratingBox.addView(tvRating)

        ratingBox.setOnClickListener {
            showReviewsDialog(mentor)
        }

        val btnRequest = androidx.appcompat.widget.AppCompatButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(dpToPx(100), dpToPx(36))
            text = "Request"
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.bg_button_rounded)
        }

        // Fetch Status for Button
        val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
        val studentEmail = sharedPref.getString("user_email", "") ?: ""
        if (studentEmail.isNotEmpty()) {
            RetrofitClient.instance.getStudentRequest(studentEmail, mentor.email)
                .enqueue(object : retrofit2.Callback<GetSingleRequestResponse> {
                    override fun onResponse(call: retrofit2.Call<GetSingleRequestResponse>, response: retrofit2.Response<GetSingleRequestResponse>) {
                        if (response.isSuccessful) {
                            val req = response.body()?.request
                            if (req == null) {
                                btnRequest.text = "Send Request"
                                btnRequest.isEnabled = true
                                btnRequest.setOnClickListener { showRequestDialog(mentor) }
                            } else {
                                when (req.status) {
                                    "PENDING" -> {
                                        btnRequest.text = "Sent"
                                        btnRequest.alpha = 0.6f
                                        btnRequest.isEnabled = false
                                    }
                                    "ACCEPTED" -> {
                                        btnRequest.text = "Chat"
                                        btnRequest.setBackgroundColor(Color.parseColor("#22C55E"))
                                        btnRequest.setOnClickListener {
                                            val i = Intent(this@MentorsActivity, ChatActivity::class.java)
                                            i.putExtra("mentor_email", mentor.email)
                                            startActivity(i)
                                        }
                                    }
                                    "DECLINED" -> {
                                        btnRequest.text = "Declined"
                                        btnRequest.isEnabled = false
                                    }
                                }
                            }
                        }
                    }
                    override fun onFailure(call: retrofit2.Call<GetSingleRequestResponse>, t: Throwable) {}
                })
        }

        actionContainer.addView(ratingBox)
        actionContainer.addView(btnRequest)

        mainRow.addView(profileContainer)
        mainRow.addView(infoContainer)
        mainRow.addView(actionContainer)

        card.addView(mainRow)
        return card
    }

    private fun showReviewsDialog(mentor: Mentor) {
        ProgressManager.showProgress(this, "Loading reviews...")
        RetrofitClient.instance.getMentorReviews(mentor.email).enqueue(object : retrofit2.Callback<GetMentorReviewsResponse> {
            override fun onResponse(call: retrofit2.Call<GetMentorReviewsResponse>, response: retrofit2.Response<GetMentorReviewsResponse>) {
                ProgressManager.dismissProgress()
                if (response.isSuccessful && response.body()?.status == "success") {
                    val reviews = response.body()?.reviews ?: emptyList()
                    displayReviewsDialog(mentor.name, reviews)
                } else {
                    Toast.makeText(this@MentorsActivity, "Failed to load reviews", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: retrofit2.Call<GetMentorReviewsResponse>, t: Throwable) {
                ProgressManager.dismissProgress()
                Toast.makeText(this@MentorsActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun displayReviewsDialog(mentorName: String, reviews: List<MentorReview>) {
        if (reviews.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("$mentorName's Reviews")
                .setMessage("No reviews yet for this mentor.")
                .setPositiveButton("Close", null)
                .show()
            return
        }

        val scrollView = android.widget.ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPx(16), dpToPx(8), dpToPx(16), dpToPx(8))
        }

        for ((index, r) in reviews.withIndex()) {
            val reviewView = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dpToPx(8), 0, dpToPx(8))
            }
            
            val headerRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            
            val tvName = TextView(this).apply {
                text = r.rater_name
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.BLACK)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f)
            }
            
            val tvRating = TextView(this).apply {
                text = "★ ${String.format("%.1f", r.rating)}"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#D97706")) // Amber 600
                setPadding(dpToPx(4), 0, dpToPx(4), 0)
            }
            
            headerRow.addView(tvName)
            headerRow.addView(tvRating)
            
            reviewView.addView(headerRow)
            
            if (r.feedback.isNotEmpty()) {
                val tvFeedback = TextView(this).apply {
                    text = r.feedback
                    textSize = 14f
                    setTextColor(Color.parseColor("#475569")) // Slate 600
                    setPadding(0, dpToPx(4), 0, 0)
                }
                reviewView.addView(tvFeedback)
            }
            
            if (index < reviews.size - 1) {
                val divider = View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(1)).apply {
                        setMargins(0, dpToPx(8), 0, 0)
                    }
                    setBackgroundColor(Color.parseColor("#F1F5F9"))
                }
                reviewView.addView(divider)
            }
            
            container.addView(reviewView)
        }
        
        scrollView.addView(container)

        AlertDialog.Builder(this)
            .setTitle("$mentorName's Reviews")
            .setView(scrollView)
            .setPositiveButton("Close", null)
            .show()
    }

    private fun dpToPx(dp: Int): Int {
        val density = resources.displayMetrics.density
        return (dp * density).toInt()
    }

    private fun setupSearch() {
        val etSearch = findViewById<EditText>(R.id.etSearch)
        val btnClear = findViewById<ImageView>(R.id.btnClearSearch)

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s.toString().trim()
                btnClear.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                
                // Debounce Search
                searchRunnable?.let { searchHandler.removeCallbacks(it) }
                searchRunnable = Runnable {
                    fetchMentors(if (query.isEmpty()) null else query)
                }
                searchHandler.postDelayed(searchRunnable!!, 600)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnClear.setOnClickListener {
            etSearch.text.clear()
        }
    }

    private fun showRequestDialog(mentor: Mentor) {
        AlertDialog.Builder(this)
            .setTitle("Send Mentorship Request")
            .setMessage("Request guidance from ${mentor.name}?")
            .setPositiveButton("Confirm") { _, _ ->
                val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
                val studentEmail = sharedPref.getString("user_email", "") ?: ""
                
                if (studentEmail.isEmpty()) {
                    Toast.makeText(this, "Please sign in again.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                ProgressManager.showProgress(this, "Sending Request...")
                
                val req = SendMentorRequest(studentEmail, mentor.email)
                RetrofitClient.instance.sendRequest(req).enqueue(object : retrofit2.Callback<GenericResponse> {
                    override fun onResponse(call: retrofit2.Call<GenericResponse>, response: retrofit2.Response<GenericResponse>) {
                        ProgressManager.dismissProgress()
                        if (response.isSuccessful && response.body()?.status == "success") {
                            Toast.makeText(this@MentorsActivity, "Request sent to ${mentor.name}!", Toast.LENGTH_SHORT).show()
                            mentor.requestStatus = RequestStatus.SENT
                            
                            // Navigate to Chat screen for this mentor
                            val i = Intent(this@MentorsActivity, ChatActivity::class.java)
                            i.putExtra("mentor_email", mentor.email)
                            startActivity(i)
                            
                            // Refresh layout based on search text to update button states if user comes back
                            val etSearch = findViewById<EditText>(R.id.etSearch)
                            etSearch.setText(etSearch.text)
                        } else {
                            val errorBody = response.errorBody()?.string() ?: response.body()?.error ?: "Unknown error"
                            Toast.makeText(this@MentorsActivity, "Failed: $errorBody", Toast.LENGTH_LONG).show()
                        }
                    }

                    override fun onFailure(call: retrofit2.Call<GenericResponse>, t: Throwable) {
                        ProgressManager.dismissProgress()
                        Toast.makeText(this@MentorsActivity, "Network Error: ${t.message}", Toast.LENGTH_SHORT).show()
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun setupNavigation() {
        // Highlight active tab
        findViewById<ImageView>(R.id.ivNavMentors)?.imageTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#1A237E"))
        findViewById<TextView>(R.id.tvNavMentors)?.setTextColor(Color.parseColor("#1A237E"))

        // Footer Navigation
        findViewById<LinearLayout>(R.id.btnNavHome).setOnClickListener {
            val intent = Intent(this, HomeActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            startActivity(intent)
            overridePendingTransition(0, 0)
        }
        
        findViewById<LinearLayout>(R.id.btnNavRoadmap).setOnClickListener {
            val sharedPref = getSharedPreferences("mentivex_user_prefs", android.content.Context.MODE_PRIVATE)
            val userRole = sharedPref.getString("user_role", null)
            val userType = sharedPref.getString("user_type", null)

            // Check either key
            if (userRole != null || userType != null) {
                // Direct navigation to RoadmapActivity
                val intent = Intent(this, RoadmapActivity::class.java)
                if (userRole != null) intent.putExtra("user_type", userRole) 
                else if (userType != null) intent.putExtra("user_type", userType)
                
                startActivity(intent)
                overridePendingTransition(0, 0)
                finish() // Finish current activity to switch context
            } else {
                Toast.makeText(this, "Please select your goal first.", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, UserRequirementsActivity::class.java))
            }
        }
        
        findViewById<LinearLayout>(R.id.btnNavChat).setOnClickListener {
             startActivity(Intent(this, StudentMessagesActivity::class.java))
             overridePendingTransition(0, 0)
        }

        findViewById<LinearLayout>(R.id.btnNavProfile).setOnClickListener {
             startActivity(Intent(this, ProfileActivity::class.java))
             overridePendingTransition(0, 0)
        }
    }
}
