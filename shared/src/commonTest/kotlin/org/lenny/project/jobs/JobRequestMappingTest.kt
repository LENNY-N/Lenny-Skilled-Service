package org.lenny.project.jobs

import org.lenny.project.home.JobDraft
import org.lenny.project.jobs.domain.model.JobsTab
import kotlin.test.*

class JobRequestMappingTest {
    @Test fun capturesTheEditedInvitationAndBudgetBeforeTheDraftIsReset() {
        var draft = JobDraft(
            title = "Repair sink", description = "Leaking pipe", category = "Plumbing",
            tags = listOf("Leak repair"), area = "Yeka", preferredDate = "Tomorrow",
            timeWindow = "10:00–12:00", budgetMin = "500", budgetMax = "900", instructions = "Call first"
        )
        val request = draft.toJobRequest(
            JobsTab.INVITED, "customer", "Sara", "provider", "Abebe", "Please bring a replacement pipe."
        )
        draft = JobDraft()
        assertEquals("Repair sink", request.title)
        assertEquals("Please bring a replacement pipe.", request.message)
        assertEquals("provider", request.providerId)
        assertEquals("Yeka", request.location)
        assertEquals("500", request.budgetMin)
        assertEquals("900", request.budgetMax)
        assertEquals("Call first", request.instructions)
        assertNotEquals(draft.title, request.title)
    }
}
