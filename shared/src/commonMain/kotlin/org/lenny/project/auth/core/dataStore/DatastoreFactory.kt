package org.lenny.project.auth.core.dataStore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath

fun createDataStore(
    producePath: () -> String
): DataStore<Preferences> {
    return PreferenceDataStoreFactory.createWithPath(
        produceFile = {
            producePath().toPath()
        }
    )
}

internal const val SESSION_DATASTORE_FILE = "session.preferences_pb"

internal const val APP_DATASTORE_FILE = "app.preferences_pb"