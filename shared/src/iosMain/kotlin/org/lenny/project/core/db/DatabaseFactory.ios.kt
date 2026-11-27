package org.lenny.project.core.db

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import platform.Foundation.NSHomeDirectory

actual fun buildLennyDatabase(context: Any?): LennyDatabase {
    val dbPath = NSHomeDirectory() + "/Documents/lenny.db"
    return Room.databaseBuilder<LennyDatabase>(
        name = dbPath
    ).setDriver(BundledSQLiteDriver()).build()
}
