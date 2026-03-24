package com.simats.mentivex

import android.content.Context
import android.content.SharedPreferences

object ProgressManager {
    private const val PREF_NAME = "mentivex_progress"
    private const val KEY_COMPLETED_TASKS = "completed_tasks"
    
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        if (!::prefs.isInitialized) {
            prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        }
    }

    private fun ensureInitialized(context: Context) {
        if (!::prefs.isInitialized) {
            init(context)
        }
    }

    // Save a set of completed task identifiers (e.g., "Phase1_Task2")
    fun saveTaskStatus(taskId: String, isCompleted: Boolean) {
        if (!::prefs.isInitialized) return
        val completedTasks = getCompletedTasks().toMutableSet()
        if (isCompleted) {
            completedTasks.add(taskId)
        } else {
            completedTasks.remove(taskId)
        }
        prefs.edit().putStringSet(KEY_COMPLETED_TASKS, completedTasks).apply()
    }

    fun isTaskCompleted(taskId: String): Boolean {
        if (!::prefs.isInitialized) return false
        return getCompletedTasks().contains(taskId)
    }

    fun getCompletedTasksCount(): Int {
        if (!::prefs.isInitialized) return 0
        return getCompletedTasks().size
    }

    private fun getCompletedTasks(): Set<String> {
        if (!::prefs.isInitialized) return emptySet()
        return prefs.getStringSet(KEY_COMPLETED_TASKS, emptySet()) ?: emptySet()
    }

    fun resetProgress() {
        if (!::prefs.isInitialized) return
        prefs.edit().remove(KEY_COMPLETED_TASKS).apply()
    }

    // --- UI Progress Dialog ---
    private var progressDialog: android.app.Dialog? = null

    fun showProgress(context: Context, message: String) {
        dismissProgress() // Dismiss any existing dialog

        progressDialog = android.app.Dialog(context).apply {
            val view = android.view.LayoutInflater.from(context).inflate(R.layout.dialog_progress, null)
            view.findViewById<android.widget.TextView>(R.id.tvProgressMessage).text = message
            setContentView(view)
            setCancelable(false)
            window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
            show()
        }
    }

    fun dismissProgress() {
        if (progressDialog?.isShowing == true) {
            progressDialog?.dismiss()
        }
        progressDialog = null
    }
}
