package org.lenny.project.jobs

import androidx.compose.runtime.Composable
import org.lenny.project.home.ActiveJob
import org.lenny.project.jobs.components.ActiveJobScaffold

@Composable
fun ProviderConfirmedJobScreen(
    job: ActiveJob,
    onBack: () -> Unit,
    onMarkInProgress: () -> Unit
) {
//    ActiveJobScaffold(
//        job = job,
//        onBack = onBack,
//        isCustomer = false,
//        onPrimaryAction = onMarkInProgress,
//        primaryLabel = "Mark as In Progress",
//            topAppBar = "Provider Job Details",
//    )

    ActiveJobScaffold(
        job = job,
        isCustomer = false,
        onBack = onBack,
        onPrimaryAction = {
            // Open chat with customer
        },
        onCancelJob = {
            // Open cancellation confirmation
        },
        jobTitle = "Kitchen Sink Leak Repair",
        category = "Plumbing",
        specialization = "Leak Repair",
        issueDescription = "Water is leaking underneath the kitchen sink whenever it is used. P-trap and drainage pipes need inspection and seal replacement.",
        conditions = "Labor covered. Replacement materials will be discussed with customer before purchase if needed.",
        landmark = "Near Eda Mall, behind Morning Star Mall",
        customerSubtitle = "Customer since 2024 · 3 previous jobs"
    )

}
