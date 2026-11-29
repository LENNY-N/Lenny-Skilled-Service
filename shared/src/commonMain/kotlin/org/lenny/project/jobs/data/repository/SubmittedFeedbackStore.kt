package org.lenny.project.jobs.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lenny.project.jobs.domain.model.JobsRole

/** Local persistence for bookings that have already been reviewed by the authenticated account and role. */
internal interface SubmittedFeedbackStore {
    suspend fun isSubmitted(accountId: String, role: JobsRole, bookingId: String): Boolean
    suspend fun markSubmitted(accountId: String, role: JobsRole, bookingId: String)
}

internal class DataStoreSubmittedFeedbackStore(
    private val dataStore: DataStore<Preferences>
) : SubmittedFeedbackStore {
    private fun key(accountId: String, role: JobsRole) =
        stringSetPreferencesKey("feedback_${role.name.lowercase()}_${accountId.ifBlank { "default" }}_submitted_bookings")

    override suspend fun isSubmitted(accountId: String, role: JobsRole, bookingId: String): Boolean {
        if (bookingId.isBlank()) return false
        return bookingId in dataStore.data.first()[key(accountId, role)].orEmpty()
    }

    override suspend fun markSubmitted(accountId: String, role: JobsRole, bookingId: String) {
        if (bookingId.isBlank()) return
        dataStore.edit { prefs ->
            val prefKey = key(accountId, role)
            prefs[prefKey] = prefs[prefKey].orEmpty() + bookingId
        }
    }
}

internal class InMemorySubmittedFeedbackStore : SubmittedFeedbackStore {
    private val mutex = Mutex()
    private val submitted = mutableMapOf<Pair<String, JobsRole>, MutableSet<String>>()

    private fun scope(accountId: String, role: JobsRole) = accountId.ifBlank { "default" } to role

    override suspend fun isSubmitted(accountId: String, role: JobsRole, bookingId: String): Boolean = mutex.withLock {
        if (bookingId.isBlank()) return@withLock false
        submitted[scope(accountId, role)]?.contains(bookingId) == true
    }

    override suspend fun markSubmitted(accountId: String, role: JobsRole, bookingId: String) {
        if (bookingId.isBlank()) return
        mutex.withLock {
            submitted.getOrPut(scope(accountId, role)) { mutableSetOf() }.add(bookingId)
        }
    }
}
