package org.lenny.project.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import lenny.shared.generated.resources.Res
import lenny.shared.generated.resources.plumbing_icon
import lenny.shared.generated.resources.sink_work_image
import org.jetbrains.compose.resources.DrawableResource


data class CustomerJob(
    val id: String?=null,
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
    val service: String = "",
    val tags: List<String> = emptyList(),

    val preferredDate: String = "Tomorrow",
    val timeWindow: String = "2:00 PM – 5:00 PM",
    val urgency: String = "Normal",

    val budgetMin: String = "800",
    val budgetMax: String = "1200",

    val area: String = "Bole, Addis Ababa",
    val instructions: String = "",
    val icon: DrawableResource= Res.drawable.plumbing_icon,

    val photos: List<JobPhoto> = emptyList(),
    val aiPrefilled: Boolean = false,
    val categoryId: String = "",
    val exactLocation: String = "",
    val locationUrl: String? = null
)

data class JobPhoto(
    val id: Int,
    val label: String,
    val drawableResource: DrawableResource? = null,
    val bytes: ByteArray? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is JobPhoto) return false
        if (id != other.id) return false
        if (label != other.label) return false
        if (drawableResource != other.drawableResource) return false
        if (bytes != null) {
            if (other.bytes == null) return false
            if (!bytes.contentEquals(other.bytes)) return false
        } else if (other.bytes != null) return false
        return true
    }

    override fun hashCode(): Int {
        var result = id
        result = 31 * result + label.hashCode()
        result = 31 * result + (drawableResource?.hashCode() ?: 0)
        result = 31 * result + (bytes?.contentHashCode() ?: 0)
        return result
    }
}


enum class JobFlowPage {
    HOME,
    DESCRIBE,
    DETAILS,
    MATCHING_PROVIDERS
}

// ─── Provider Discovery Models ───────────────────────────────────────────────

data class Provider(
    val id: String,
    val name: String,
    val trade: String,
    val rating: Float,
    val reviewCount: Int,
    val distanceKm: Float,
    val area: String,
    val serviceAreas: List<String> = emptyList(),
    val hourlyRate: Int,
    val isVerified: Boolean = true,
    val isAvailable: Boolean = true,
    val tags: List<String> = emptyList(),
    val bio: String = "",
    val completedJobs: Int = 0,
    val responseTime: String = "< 1 hour",
    val reviews: List<ProviderReview> = emptyList(),
    // Add inside your existing Provider data class:
    val experienceYears: Int = 0,
    val availableTomorrow: Boolean = false,
    val availableThisWeekend: Boolean = false,
    val flexibleAvailability: Boolean = false,
    val bookingHours: List<org.lenny.project.jobs.domain.model.ProviderBookingHours> = emptyList(),
    val profilePhotoUrl: String? = null,
    val profilePhotoPath: String? = null,
    val hasPublicName: Boolean = true,
    val publicDistrict: String? = null,
    val portfolioSummary: String? = null,
    val qualifications: List<org.lenny.project.setup.domain.model.ProviderQualification> = emptyList(),
    val previousWork: List<org.lenny.project.setup.domain.model.ProviderPreviousWork> = emptyList(),
    val mainCategories: List<org.lenny.project.providers.domain.model.ProviderMainCategory> = emptyList(),
    val subcategories: List<org.lenny.project.providers.domain.model.ProviderSubcategory> = emptyList(),
    val gender: org.lenny.project.setup.components.Gender? = null
)

data class ProviderReview(
    val id: String,
    val reviewerName: String,
    val rating: Float,
    val comment: String,
    val date: String,
    val reviewerPhotoUrl: String? = null,
    val reviewerPhotoPath: String? = null,
    val reviewerAccountId: String? = null
)



data class FilterState(
    val maxDistanceKm: Float = 30f,
    val minRating: Float = 0f,
    val maxHourlyRate: Int = 3000,
    val availableOnly: Boolean = false,

    // New filters
    val selectedAreas: Set<String> = emptySet(),
    val availability: String? = null,
    val experienceLevel: String? = null,
    val startingRate: String? = null,
    val gender: org.lenny.project.setup.components.Gender? = null

)


// ─── Invitation / Proposal Models ────────────────────────────────────────────

data class ServiceInvitation(
    val id: String = "",
    val provider: Provider,
    val jobDraft: JobDraft,
    val message: String = "",
    val sentAt: String = ""
)

data class Proposal(
    val id: String,
    val provider: Provider,
    val jobTitle: String,
    val proposedPrice: Int = 1000,
    val proposedRate: Int = proposedPrice,
    val estimatedHours: Int = 2,
    val expectedTimeline: String = "2–3 hours",
    val message: String = "",
    val providerMessage: String = message,
    val additionalConditions: String = "",
    val scopeDescription: String = "",
    val jobCategory: String = "Plumbing - Leak Repair",
    val jobLocation: String = "Bole, Addis Ababa",
    val budget: String = "ETB 800–1,200",
    val receivedAt: String = "2h ago",
    val submittedTimeAgo: String = receivedAt,
    val postedTimeAgo: String = "Posted 2 hours ago",
    val isOpenForProposals: Boolean = true,
    val isExpanded: Boolean = false,
    val priceText: String = proposedPrice.toString(),
    val canAccept: Boolean = true,
    val requestId: String = "",
    val weeklyOccurrences: Int = 1
)

// ─── Active Job / Status Models ───────────────────────────────────────────────

enum class JobStatus {
    CONFIRMED,
    SCHEDULED,
    IN_PROGRESS,
    COMPLETED
}

data class ActiveJob(
    val id: String = "",
    val title: String,
    val category: String,
    val tag: String = "",
    val provider: Provider,
    val customerName: String = "Dawit Tesfaye",
    val customerPhone: String = "+251 91 123 4567",
    val status: JobStatus,
    val scheduledDate: String,
    val scheduledTime: String,
    val address: String,
    val agreedRate: Int,
    val estimatedHours: Int,
    val notes: String = ""
)

// ─── Find Provider Flow Pages ─────────────────────────────────────────────────

enum class FindProviderFlowPage {
    MATCHING_PROVIDERS,
    PROVIDER_PROFILE,
    REVIEW_INVITATION,
    JOB_CONFIRMATION,
    ACTIVE_JOB_CUSTOMER,
    ACTIVE_JOB_PROVIDER
}
