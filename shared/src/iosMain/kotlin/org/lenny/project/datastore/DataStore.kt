package org.lenny.project.datastore

import org.lenny.project.auth.core.dataStore.APP_DATASTORE_FILE
import org.lenny.project.auth.core.dataStore.SESSION_DATASTORE_FILE
import org.lenny.project.auth.core.dataStore.createDataStore


import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

fun createSessionDataStore(): DataStore<Preferences> {
    return createDataStore {
        getDataStorePath(SESSION_DATASTORE_FILE)
    }
}

fun createAppDataStore(): DataStore<Preferences> {
    return createDataStore {
        getDataStorePath(APP_DATASTORE_FILE)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun getDataStorePath(fileName: String): String {
    val directory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null
    ) ?: error("Application Support directory unavailable")

    return requireNotNull(
        directory.URLByAppendingPathComponent(fileName)?.path
    )
}