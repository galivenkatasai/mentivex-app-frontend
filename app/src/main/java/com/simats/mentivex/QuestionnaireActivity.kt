package com.simats.mentivex

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

// Data Models
enum class QuestionType {
    SINGLE_CHOICE, MULTI_SELECT, TEXT_INPUT, SLIDER
}

data class Question(
    val id: Int,
    val text: String,
    val type: QuestionType,
    val options: List<String>? = null,
    val helperText: String? = null
)

class QuestionnaireActivity : AppCompatActivity() {

    private lateinit var tvStepIndicator: TextView
    private lateinit var progressBar: android.widget.ProgressBar
    private lateinit var tvQuestionTitle: TextView
    private lateinit var tvHelperText: TextView
    private lateinit var containerInput: FrameLayout
    private lateinit var btnContinue: AppCompatButton

    private var currentStep = 0
    private var totalSteps = 10
    private var questions: List<Question> = emptyList()
    private val answers = mutableMapOf<Int, Any>()
    private var category: String = "12th"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_questionnaire)

        // Initialize Views
        val imgBack = findViewById<View>(R.id.imgBack)
        tvStepIndicator = findViewById(R.id.tvStepIndicator)
        progressBar = findViewById(R.id.progressBar)
        tvQuestionTitle = findViewById(R.id.tvQuestionTitle)
        tvHelperText = findViewById(R.id.tvHelperText)
        containerInput = findViewById(R.id.containerInput)
        btnContinue = findViewById(R.id.btnContinue)

        // Get Category
        category = intent.getStringExtra("CATEGORY") ?: "12th"
        questions = loadQuestions(category)
        totalSteps = questions.size

        // Setup UI
        imgBack.setOnClickListener { onBack() }
        btnContinue.setOnClickListener { onContinue() }

        // Start
        renderQuestion()
    }

    private fun loadQuestions(category: String): List<Question> {
        val list = mutableListOf<Question>()
        
        when (category) {
            "12th" -> {
                list.add(Question(1, "What stream did you complete?", QuestionType.SINGLE_CHOICE, listOf("MPC", "BiPC", "Commerce", "Arts", "Other")))
                list.add(Question(2, "What was your percentage range?", QuestionType.SINGLE_CHOICE, listOf("<60%", "60–75%", "75–90%", "90%+")))
                list.add(Question(3, "Do you already have a career goal?", QuestionType.TEXT_INPUT, null, "Type 'No' if you need suggestions"))
                list.add(Question(4, "Which field interests you most?", QuestionType.SINGLE_CHOICE, listOf("Tech", "Medicine", "Govt", "Business", "Creative", "Finance", "Law", "Undecided")))
                list.add(Question(5, "What matters most to you?", QuestionType.SINGLE_CHOICE, listOf("High salary", "Job security", "Passion", "Work-life balance")))
                list.add(Question(6, "What are your strongest skills?", QuestionType.MULTI_SELECT, listOf("Communication", "Mathematics", "Creativity", "Problem Solving", "Leadership"))) // Added typical skills for multi-select
                list.add(Question(7, "Have you learned extra skills?", QuestionType.TEXT_INPUT, null, "Type 'No' if none"))
                list.add(Question(8, "Preferred location?", QuestionType.TEXT_INPUT))
                list.add(Question(9, "Are you willing to relocate?", QuestionType.SINGLE_CHOICE, listOf("Yes", "No", "Maybe")))
                list.add(Question(10, "Hours per day for preparation?", QuestionType.SINGLE_CHOICE, listOf("<2 hours", "2–4 hours", "4+ hours")))
            }
            "UG" -> {
                list.add(Question(1, "Degree & specialization?", QuestionType.TEXT_INPUT))
                list.add(Question(2, "CGPA / Percentage range?", QuestionType.SINGLE_CHOICE, listOf("<6.0 / <60%", "6.0–7.5 / 60–75%", "7.5–9.0 / 75–90%", "9.0+ / 90%+")))
                list.add(Question(3, "Main goal?", QuestionType.SINGLE_CHOICE, listOf("Job", "Higher studies", "Govt", "Switch domain", "Business")))
                list.add(Question(4, "Preferred domain?", QuestionType.TEXT_INPUT))
                list.add(Question(5, "Need immediate income?", QuestionType.SINGLE_CHOICE, listOf("Yes", "No")))
                list.add(Question(6, "Rate your skill level", QuestionType.SLIDER, null, "1 = Beginner, 5 = Expert"))
                list.add(Question(7, "Internship or project experience?", QuestionType.SINGLE_CHOICE, listOf("Yes", "No")))
                list.add(Question(8, "Portfolio ready?", QuestionType.SINGLE_CHOICE, listOf("Yes", "No")))
                list.add(Question(9, "How long can you dedicate for the preparation?", QuestionType.SINGLE_CHOICE, listOf("1 - 3 months", "3 - 6 months", "6 - 12 months")))
                list.add(Question(10, "Hours per week for upskilling?", QuestionType.TEXT_INPUT))
            }
            "Business" -> {
                list.add(Question(1, "Do you have a business idea?", QuestionType.TEXT_INPUT, null, "Type 'No' if you need suggestions"))
                list.add(Question(2, "Business type?", QuestionType.SINGLE_CHOICE, listOf("Online", "Offline", "Hybrid")))
                list.add(Question(3, "Industry?", QuestionType.TEXT_INPUT))
                list.add(Question(4, "Startup budget range?", QuestionType.SINGLE_CHOICE, listOf("Low (< 1L)", "Medium (1L - 10L)", "High (10L+)")))
                list.add(Question(5, "Funding plan?", QuestionType.SINGLE_CHOICE, listOf("Self", "Investors", "Loan", "Not decided")))
                list.add(Question(6, "Prior experience?", QuestionType.SINGLE_CHOICE, listOf("Yes", "No")))
                list.add(Question(7, "Risk tolerance?", QuestionType.SINGLE_CHOICE, listOf("Low", "Medium", "High")))
                list.add(Question(8, "Marketing knowledge?", QuestionType.SINGLE_CHOICE, listOf("Yes", "No")))
                list.add(Question(9, "1-year goal?", QuestionType.SINGLE_CHOICE, listOf("Revenue", "Launch", "Team size", "Validation")))
                list.add(Question(10, "Launch timeline?", QuestionType.SINGLE_CHOICE, listOf("1–3 months", "3–6 months", "6+ months")))
            }
        }
        return list
    }

    private fun renderQuestion() {
        if (currentStep >= questions.size) return

        val q = questions[currentStep]

        // Update Header
        tvStepIndicator.text = "Step ${currentStep + 1} of $totalSteps"
        progressBar.progress = ((currentStep + 1) * 100) / totalSteps
        tvQuestionTitle.text = q.text

        if (q.helperText != null) {
            tvHelperText.text = q.helperText
            tvHelperText.visibility = View.VISIBLE
        } else {
            tvHelperText.visibility = View.GONE
        }

        // Render Input
        containerInput.removeAllViews()
        when (q.type) {
            QuestionType.SINGLE_CHOICE -> renderSingleChoice(q)
            QuestionType.MULTI_SELECT -> renderSingleChoice(q) // Using single choice UI for now as placeholder for chips
            QuestionType.TEXT_INPUT -> renderTextInput(q)
            QuestionType.SLIDER -> renderSlider(q)
        }
    }

    private fun renderSingleChoice(q: Question) {
        val radioGroup = RadioGroup(this)
        radioGroup.orientation = RadioGroup.VERTICAL
        
        q.options?.forEach { option ->
            val rb = RadioButton(this)
            rb.text = option
            rb.textSize = 16f
            rb.setPadding(16, 16, 16, 16)
            radioGroup.addView(rb)
        }
        
        containerInput.addView(radioGroup)
    }

    private fun renderTextInput(q: Question) {
        val editText = EditText(this)
        editText.hint = "Type your answer here..."
        editText.background = getDrawable(android.R.drawable.edit_text) // Basic style for now
        editText.setPadding(32, 32, 32, 32)
        containerInput.addView(editText)
    }

    private fun renderSlider(q: Question) {
        val seekBar = SeekBar(this)
        seekBar.max = 5
        seekBar.progress = 3
        containerInput.addView(seekBar)
    }

    private fun onContinue() {
        // Collect answer
        // Note: Real validation should happen here. For now assuming placeholder values if empty.
        
        // Save current answer based on type retrieval logic (simplified for this step)
        // In a real app, we'd query the specific view ID or state
        answers[currentStep] = "Answer for Step ${currentStep + 1}" // Placeholder collection logic
        
        if (currentStep < totalSteps - 1) {
            currentStep++
            renderQuestion()
        } else {
            // Prepare lists for review
            val questionList = ArrayList<String>()
            val answerList = ArrayList<String>()
            
            questions.forEachIndexed { index, question ->
                questionList.add(question.text)
                answerList.add(answers[index]?.toString() ?: "Skipped")
            }
            
            val intent = android.content.Intent(this, ReviewAnswersActivity::class.java)
            intent.putStringArrayListExtra("QUESTIONS", questionList)
            intent.putStringArrayListExtra("ANSWERS", answerList)
            intent.putExtra("CATEGORY", category)
            startActivity(intent)
        }
    }

    private fun onBack() {
        if (currentStep > 0) {
            currentStep--
            renderQuestion()
        } else {
            finish()
        }
    }
}
