package org.lenny.project.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import org.lenny.project.auth.core.dataStore.APP_DATASTORE_FILE
import org.lenny.project.auth.core.dataStore.SESSION_DATASTORE_FILE
import org.lenny.project.auth.core.dataStore.createDataStore
import java.io.File

fun createSessionDataStore(
    context: Context
): DataStore<Preferences> {
    return createDataStore {
        File(
            context.applicationContext.noBackupFilesDir,
            SESSION_DATASTORE_FILE
        ).absolutePath
    }
}

fun createAppDataStore(
    context: Context
): DataStore<Preferences> {
    return createDataStore {
        File(
            context.applicationContext.filesDir,
            APP_DATASTORE_FILE
        ).absolutePath
    }
}