package org.lenny.project.core.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CategoryEntity::class, DistrictEntity::class],
    version = 1,
    exportSchema = true
)
abstract class LennyDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun districtDao(): DistrictDao
}
