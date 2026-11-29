package org.lenny.project.setup.domain.repository

import kotlinx.serialization.Serializable
import org.lenny.project.setup.domain.model.ProviderExperienceDraft

@Serializable
data class SavedProviderAttachment(
    val fileId: String,
    val kind: String,
    val name: String,
    val sizeBytes: Long,
    val entryIndex: Int? = null
)

/** Text and attachments are saved together so entry indexes remain meaningful after a restart. */
@Serializable
data class ProviderAttachmentDraft(
    val step: String? = null,
    val experience: ProviderExperienceDraft = ProviderExperienceDraft(),
    val documents: List<SavedProviderAttachment> = emptyList(),
    val documentType: String = "Government ID",
    val editorKind: String? = null,
    val editorIndex: Int? = null,
    val editorFiles: List<SavedProviderAttachment> = emptyList(),
    val qualificationTitle: String = "",
    val qualificationIssuer: String = "",
    val qualificationYear: String = "",
    val workTitle: String = "",
    val workDescription: String = "",
    val workImageUrl: String = ""
)

interface ProviderAttachmentRepository {
    suspend fun stage(accountId: String, name: String, bytes: ByteArray): String
    fun filePath(accountId: String, fileId: String): String
    suspend fun load(accountId: String): ProviderAttachmentDraft?
    suspend fun save(accountId: String, draft: ProviderAttachmentDraft)
    suspend fun clear(accountId: String)
}
