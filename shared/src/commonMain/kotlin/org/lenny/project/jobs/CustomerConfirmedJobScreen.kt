package org.lenny.project.jobs

import androidx.compose.runtime.Composable
import org.lenny.project.home.ActiveJob
import org.lenny.project.home.JobStatus
import org.lenny.project.jobs.components.ActiveJobScaffold

@Composable
fun CustomerConfirmedJobScreen(
    job: ActiveJob,
    onBack: () -> Unit,
    onMarkInProgress: (() -> Unit)? = null,
    onMarkComplete: (() -> Unit)? = null
) {
//    ActiveJobScaffold(
//        job = job,
//        onBack = onBack,
//        isCustomer = true,
//        onPrimaryAction = onMarkComplete ?: onMarkInProgress ?: {},
//        topAppBar = "Customer Job Details",
//        primaryLabel = when (job.status) {
//            JobStatus.CONFIRMED -> "Confirm Appointment"
//            JobStatus.SCHEDULED -> "Job Has Started"
//            JobStatus.IN_PROGRESS -> "Mark as Complete"
//            JobStatus.COMPLETED -> "Leave a Review"
//        }
//    )

    ActiveJobScaffold(
        job = job,
        isCustomer = true,
        onBack = onBack,
        onPrimaryAction = {
            // Open chat with provider
        },
        onCancelJob = {
            // Open cancellation confirmation
        },
        jobTitle = "Kitchen Sink Leak Repair",
        category = "Plumbing",
        specialization = "Leak Repair",
        issueDescription = "Water is leaking underneath the kitchen sink whenever it is used. P-trap and drainage pipes need inspection and seal replacement.",
        conditions = "Labor covered. Replacement materials, if required, will be discussed and agreed upon before purchase.",
        landmark = "Near Eda Mall, behind Morning Star Mall"
    )

}
