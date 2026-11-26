package org.lenny.project.proposals

import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import org.lenny.project.jobs.data.repository.DataStoreSubmittedProposalsStore
import org.lenny.project.jobs.domain.model.JobProposal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SubmittedProposalsDataStoreTest {
    @Test fun persistsSubmittedProposalsAcrossRestartsAndRecoversFromCorruptJson() = runTest {
        val file = File.createTempFile("lenny-proposals-", ".preferences_pb")
        file.delete()
        val dispatcher = StandardTestDispatcher(testScheduler)
        var job = SupervisorJob()
        var scope = CoroutineScope(dispatcher + job)
        try {
            var dataStore = PreferenceDataStoreFactory.create(
                scope = scope,
                storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) { file.absolutePath.toPath() }
            )
            var store = DataStoreSubmittedProposalsStore(dataStore)
            val proposal = JobProposal(
                id = "prop-1",
                providerId = "prov-1",
                proposedPrice = 1500.0,
                expectedTimeline = "3 hours",
                providerMessage = "I will bring replacement gaskets.",
                status = "PENDING",
                createdAt = "2026-11-25T10:00:00Z",
                requestId = "req-1",
                conditions = "Materials excluded"
            )
            store.saveProposal("prov-1", "req-1", proposal)
            store.markConflict("prov-1", "req-2")
            scope.cancel()
            job.join()

            job = SupervisorJob()
            scope = CoroutineScope(dispatcher + job)
            dataStore = PreferenceDataStoreFactory.create(
                scope = scope,
                storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) { file.absolutePath.toPath() }
            )
            store = DataStoreSubmittedProposalsStore(dataStore)
            assertEquals(proposal, store.getProposal("prov-1", "req-1"))
            assertNull(store.getProposal("prov-2", "req-1"))
            assertEquals(setOf("req-2"), store.getConflictRequestIds("prov-1"))

            store.removeProposal("prov-1", "req-1")
            store.clearConflict("prov-1", "req-2")
            assertNull(store.getProposal("prov-1", "req-1"))
            assertTrue(store.getConflictRequestIds("prov-1").isEmpty())

            store.replaceProposals("prov-1", mapOf("req-3" to proposal.copy(id = "prop-3", requestId = "req-3")))
            assertEquals("prop-3", store.getProposal("prov-1", "req-3")?.id)
            store.replaceProposals("prov-1", emptyMap())
            assertTrue(store.getProposals("prov-1").isEmpty())

            dataStore.edit { it[stringPreferencesKey("provider_prov-1_submitted_proposals")] = "not-json" }
            assertTrue(store.getProposals("prov-1").isEmpty())
        } finally {
            scope.cancel()
            job.join()
            file.delete()
        }
    }
}
