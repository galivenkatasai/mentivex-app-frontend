package com.simats.mentivex

import com.google.gson.annotations.SerializedName

data class RoadmapApiResponse(
    val message: String,
    val roadmap: RoadmapData?,
    val error: String?
)

data class RoadmapData(
    val phases: List<RoadmapPhase>,
    @SerializedName("roadmap_meta") val roadmapMeta: RoadmapMeta
)

data class RoadmapPhase(
    val number: Int,
    val title: String,
    val duration: String,
    val description: String,
    val objectives: List<String>,
    val skills: List<String>,
    val tasks: MutableList<RoadmapTask>,
    val deliverable: String,
    var isExpanded: Boolean = false
) {
    fun getProgress(): Int {
        if (tasks.isEmpty()) return 0
        val completed = tasks.count { it.isCompleted }
        return (completed * 100) / tasks.size
    }
}

data class RoadmapTask(
    val title: String,
    val deadline: String,
    val priority: String, // String from JSON ("HIGH", etc.)
    var isCompleted: Boolean = false
)

data class RoadmapMeta(
    @SerializedName("education_info") val educationInfo: String,
    @SerializedName("timeline_info") val timelineInfo: String,
    @SerializedName("skill_level_info") val skillLevelInfo: String,
    @SerializedName("commitment_info") val commitmentInfo: String,
    @SerializedName("ai_insight") val aiInsight: String,
    @SerializedName("goal_text") val goalText: String?,
    @SerializedName("interest_text") val interestText: String?
)


data class UpdateRoadmapRequest(
    val email: String,
    val roadmap: RoadmapData
)

data class NotificationItem(
    val id: Int,
    val title: String,
    val message: String,
    val date: String,
    val isRead: Boolean
)

data class NotificationResponse(
    val notifications: List<NotificationItem>?,
    val status: String?,
    val error: String?
)
