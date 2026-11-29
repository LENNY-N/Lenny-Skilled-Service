package org.lenny.project.jobs

import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.PreferencesSerializer
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toPath
import org.lenny.project.jobs.data.repository.DataStoreSubmittedFeedbackStore
import org.lenny.project.jobs.domain.model.JobsRole
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SubmittedFeedbackDataStoreTest {
    @Test fun persistsSubmittedFeedbackByAccountAndRoleAcrossRestarts() = runTest {
        val file = File.createTempFile("lenny-feedback-", ".preferences_pb")
        file.delete()
        val dispatcher = StandardTestDispatcher(testScheduler)
        var job = SupervisorJob()
        var scope = CoroutineScope(dispatcher + job)
        try {
            var dataStore = PreferenceDataStoreFactory.create(
                scope = scope,
                storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) { file.absolutePath.toPath() }
            )
            var store = DataStoreSubmittedFeedbackStore(dataStore)
            store.markSubmitted("user-1", JobsRole.CUSTOMER, "booking-1")
            store.markSubmitted("user-1", JobsRole.PROVIDER, "booking-2")
            store.markSubmitted("user-1", JobsRole.CUSTOMER, "")
            scope.cancel()
            job.join()

            job = SupervisorJob()
            scope = CoroutineScope(dispatcher + job)
            dataStore = PreferenceDataStoreFactory.create(
                scope = scope,
                storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) { file.absolutePath.toPath() }
            )
            store = DataStoreSubmittedFeedbackStore(dataStore)

            assertTrue(store.isSubmitted("user-1", JobsRole.CUSTOMER, "booking-1"))
            assertFalse(store.isSubmitted("user-1", JobsRole.PROVIDER, "booking-1"))
            assertTrue(store.isSubmitted("user-1", JobsRole.PROVIDER, "booking-2"))
            assertFalse(store.isSubmitted("user-1", JobsRole.CUSTOMER, "booking-2"))
            assertFalse(store.isSubmitted("user-2", JobsRole.CUSTOMER, "booking-1"))
            assertFalse(store.isSubmitted("user-1", JobsRole.CUSTOMER, ""))
        } finally {
            scope.cancel()
            job.join()
            file.delete()
        }
    }
}
