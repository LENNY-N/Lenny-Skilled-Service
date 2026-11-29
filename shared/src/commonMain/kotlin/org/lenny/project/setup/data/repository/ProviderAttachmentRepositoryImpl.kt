package org.lenny.project.setup.data.repository

import io.github.vinceglb.filekit.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path.Companion.toPath
import org.lenny.project.setup.domain.repository.ProviderAttachmentDraft
import org.lenny.project.setup.domain.repository.ProviderAttachmentRepository
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

internal expect fun providerAttachmentFileSystem(): FileSystem

/** Private application files, never picker URIs or a cache directory. */
internal class ProviderAttachmentRepositoryImpl(
    private val root: () -> PlatformFile = { PlatformFile(FileKit.filesDir, "provider-setup") }
) : ProviderAttachmentRepository {
    private val json = Json { ignoreUnknownKeys = true }
    private val files = providerAttachmentFileSystem()

    private fun directory(accountId: String): PlatformFile {
        require(accountId.matches(Regex("[A-Za-z0-9-]+")))
        return PlatformFile(root(), accountId)
    }

    override fun filePath(accountId: String, fileId: String): String {
        require(fileId.matches(Regex("[A-Za-z0-9.-]+")) && fileId != "." && fileId != "..")
        return PlatformFile(directory(accountId), fileId).path
    }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun stage(accountId: String, name: String, bytes: ByteArray): String = withContext(Dispatchers.IO) {
        val extension = name.substringAfterLast('.', "").lowercase()
        require(extension in setOf("pdf", "jpg", "jpeg", "png") && bytes.size in 1..5 * 1024 * 1024)
        directory(accountId).createDirectories()
        val id = "${Uuid.random()}.$extension"
        PlatformFile(filePath(accountId, id)).write(bytes)
        id
    }

    override suspend fun load(accountId: String): ProviderAttachmentDraft? = withContext(Dispatchers.IO) {
        val manifest = PlatformFile(directory(accountId), "draft.json")
        if (!manifest.exists()) null else json.decodeFromString<ProviderAttachmentDraft>(manifest.readString())
    }

    override suspend fun save(accountId: String, draft: ProviderAttachmentDraft) = withContext(Dispatchers.IO) {
        val directory = directory(accountId)
        directory.createDirectories()
        val temporary = PlatformFile(directory, "draft.tmp")
        temporary.writeString(json.encodeToString(ProviderAttachmentDraft.serializer(), draft))
        temporary.atomicMove(PlatformFile(directory, "draft.json"))
        // Delete only files no longer referenced by the successfully committed manifest.
        val retained = (draft.documents + draft.editorFiles).map { it.fileId }.toSet() + "draft.json"
        directory.list().filter { it.name !in retained }.forEach { files.delete(it.path.toPath()) }
    }

    override suspend fun clear(accountId: String) = withContext(Dispatchers.IO) {
        val directory = directory(accountId)
        if (directory.exists()) files.deleteRecursively(directory.path.toPath())
    }
}
