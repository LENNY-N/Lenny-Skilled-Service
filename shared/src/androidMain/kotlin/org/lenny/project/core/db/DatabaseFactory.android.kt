package org.lenny.project.core.db

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase

actual fun buildLennyDatabase(context: Any?): LennyDatabase {
    val appContext = requireNotNull(context as? Context) { "Android Context required" }
    return Room.databaseBuilder<LennyDatabase>(
        context = appContext,
        name = appContext.getDatabasePath("lenny.db").absolutePath
    ).build()
}
