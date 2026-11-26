package org.lenny.project.jobs.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.lenny.project.jobs.domain.model.JobProposal

/** Local persistence for proposals submitted by the authenticated provider, keyed by account and request ID. */
internal interface SubmittedProposalsStore {
    suspend fun getProposals(accountId: String): Map<String, JobProposal>
    suspend fun getProposal(accountId: String, requestId: String): JobProposal?
    suspend fun saveProposal(accountId: String, requestId: String, proposal: JobProposal)
    suspend fun replaceProposals(accountId: String, proposals: Map<String, JobProposal>)
    suspend fun removeProposal(accountId: String, requestId: String)
    suspend fun getConflictRequestIds(accountId: String): Set<String>
    suspend fun markConflict(accountId: String, requestId: String)
    suspend fun clearConflict(accountId: String, requestId: String)
}

@Serializable
private data class StoredProposal(
    val id: String,
    val requestId: String = "",
    val providerId: String,
    val proposedPrice: Double,
    val expectedTimeline: String,
    val providerMessage: String,
    val status: String,
    val createdAt: String,
    val conditions: String? = null
)

private fun JobProposal.toStored(fallbackRequestId: String) = StoredProposal(
    id = id,
    requestId = requestId.ifBlank { fallbackRequestId },
    providerId = providerId,
    proposedPrice = proposedPrice,
    expectedTimeline = expectedTimeline,
    providerMessage = providerMessage,
    status = status,
    createdAt = createdAt,
    conditions = conditions
)

private fun StoredProposal.toDomain() = JobProposal(
    id = id,
    providerId = providerId,
    proposedPrice = proposedPrice,
    expectedTimeline = expectedTimeline,
    providerMessage = providerMessage,
    status = status,
    createdAt = createdAt,
    requestId = requestId,
    conditions = conditions
)

internal class DataStoreSubmittedProposalsStore(
    private val dataStore: DataStore<Preferences>
) : SubmittedProposalsStore {
    private val json = Json { ignoreUnknownKeys = true }

    private fun proposalsKey(accountId: String) =
        stringPreferencesKey("provider_${accountId.ifBlank { "default" }}_submitted_proposals")

    private fun conflictsKey(accountId: String) =
        stringSetPreferencesKey("provider_${accountId.ifBlank { "default" }}_submitted_proposal_conflicts")

    override suspend fun getProposals(accountId: String): Map<String, JobProposal> {
        val raw = dataStore.data.first()[proposalsKey(accountId)] ?: return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, StoredProposal>>(raw)
                .mapValues { (_, value) -> value.toDomain() }
        }.getOrDefault(emptyMap())
    }

    override suspend fun getProposal(accountId: String, requestId: String): JobProposal? =
        getProposals(accountId)[requestId]

    override suspend fun saveProposal(accountId: String, requestId: String, proposal: JobProposal) {
        dataStore.edit { prefs ->
            val key = proposalsKey(accountId)
            val current = prefs[key]?.let { raw ->
                runCatching { json.decodeFromString<Map<String, StoredProposal>>(raw) }.getOrNull()
            }.orEmpty().toMutableMap()
            current[requestId] = proposal.toStored(requestId)
            prefs[key] = json.encodeToString(current)
            val cKey = conflictsKey(accountId)
            prefs[cKey]?.let { conflicts ->
                if (requestId in conflicts) prefs[cKey] = conflicts - requestId
            }
        }
    }

    override suspend fun replaceProposals(accountId: String, proposals: Map<String, JobProposal>) {
        dataStore.edit { prefs ->
            prefs[proposalsKey(accountId)] = json.encodeToString(
                proposals.mapValues { (requestId, proposal) -> proposal.toStored(requestId) }
            )
            val cKey = conflictsKey(accountId)
            prefs[cKey]?.let { conflicts ->
                val remaining = conflicts - proposals.keys
                if (remaining != conflicts) prefs[cKey] = remaining
            }
        }
    }

    override suspend fun removeProposal(accountId: String, requestId: String) {
        dataStore.edit { prefs ->
            val key = proposalsKey(accountId)
            val current = prefs[key]?.let { raw ->
                runCatching { json.decodeFromString<Map<String, StoredProposal>>(raw) }.getOrNull()
            }?.toMutableMap() ?: return@edit
            if (current.remove(requestId) != null) {
                prefs[key] = json.encodeToString(current)
            }
        }
    }

    override suspend fun getConflictRequestIds(accountId: String): Set<String> =
        dataStore.data.first()[conflictsKey(accountId)].orEmpty()

    override suspend fun markConflict(accountId: String, requestId: String) {
        dataStore.edit { prefs ->
            val cKey = conflictsKey(accountId)
            prefs[cKey] = prefs[cKey].orEmpty() + requestId
        }
    }

    override suspend fun clearConflict(accountId: String, requestId: String) {
        dataStore.edit { prefs ->
            val cKey = conflictsKey(accountId)
            val current = prefs[cKey] ?: return@edit
            if (requestId in current) prefs[cKey] = current - requestId
        }
    }
}

internal class InMemorySubmittedProposalsStore : SubmittedProposalsStore {
    private val mutex = Mutex()
    private val proposals = mutableMapOf<String, MutableMap<String, JobProposal>>()
    private val conflicts = mutableMapOf<String, MutableSet<String>>()

    private fun scope(accountId: String) = accountId.ifBlank { "default" }

    override suspend fun getProposals(accountId: String): Map<String, JobProposal> = mutex.withLock {
        proposals[scope(accountId)]?.toMap().orEmpty()
    }

    override suspend fun getProposal(accountId: String, requestId: String): JobProposal? = mutex.withLock {
        proposals[scope(accountId)]?.get(requestId)
    }

    override suspend fun saveProposal(accountId: String, requestId: String, proposal: JobProposal) {
        mutex.withLock {
            val key = scope(accountId)
            proposals.getOrPut(key) { mutableMapOf() }[requestId] = proposal
            conflicts[key]?.remove(requestId)
        }
    }

    override suspend fun replaceProposals(accountId: String, proposals: Map<String, JobProposal>) {
        mutex.withLock {
            val key = scope(accountId)
            this.proposals[key] = proposals.toMutableMap()
            conflicts[key]?.removeAll(proposals.keys)
        }
    }

    override suspend fun removeProposal(accountId: String, requestId: String) {
        mutex.withLock {
            proposals[scope(accountId)]?.remove(requestId)
        }
    }

    override suspend fun getConflictRequestIds(accountId: String): Set<String> = mutex.withLock {
        conflicts[scope(accountId)]?.toSet().orEmpty()
    }

    override suspend fun markConflict(accountId: String, requestId: String) {
        mutex.withLock {
            conflicts.getOrPut(scope(accountId)) { mutableSetOf() }.add(requestId)
        }
    }

    override suspend fun clearConflict(accountId: String, requestId: String) {
        mutex.withLock {
            conflicts[scope(accountId)]?.remove(requestId)
        }
    }
}
