package org.lenny.project.home

import androidx.compose.ui.graphics.Color


data class CustomerJob(
    val title: String,
    val provider: String,
    val trade: String,
    val status: String,
    val schedule: String,
    val inProgress: Boolean = false,
    val color:Color=Color.Transparent
)


data class JobDraft(
    val description: String = "",
    val title: String = "",
    val category: String = "",
    val tags: List<String> = emptyList(),

    val preferredDate: String = "Tomorrow",
    val timeWindow: String = "2:00 PM – 5:00 PM",
    val urgency: String = "Normal",

    val budgetMin: String = "800",
    val budgetMax: String = "1200",

    val area: String = "Bole, Addis Ababa",
    val instructions: String = "",

    val photos: List<JobPhoto> = emptyList(),
    val aiPrefilled: Boolean = false
)

data class JobPhoto(
    val id: Int,
    val label: String
)


enum class JobFlowPage {
    HOME,
    DESCRIBE,
    DETAILS
}
