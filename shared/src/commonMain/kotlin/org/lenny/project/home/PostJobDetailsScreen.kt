package org.lenny.project.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun PostJobDetailsScreen(
    draft: JobDraft,
    onDraftChange: (JobDraft) -> Unit,
    onBack: () -> Unit,
    onPostJob: () -> Unit,
    onPickPhoto: () -> Unit,
    onChangeArea: () -> Unit = {},
    postingFee: Int = 100,
    modifier: Modifier = Modifier
) {
    ServiceDetailsScreen(
        draft = draft,
        onDraftChange = onDraftChange,
        onBack = onBack,
        onFindProviders = onPostJob,
        onPickPhoto = onPickPhoto,
        onChangeArea = onChangeArea,
        isPostJob = true,
        onPostJob = onPostJob,
        postingFee = postingFee,
        modifier = modifier
    )
}
