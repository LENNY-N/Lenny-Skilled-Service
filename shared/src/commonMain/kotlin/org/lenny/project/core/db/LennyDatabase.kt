package org.lenny.project.core.db

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor

@Database(
    entities = [CategoryEntity::class, DistrictEntity::class],
    version = 1,
    exportSchema = true
)
@ConstructedBy(
    LennyDatabaseConstructor::class
)
abstract class LennyDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun districtDao(): DistrictDao
}
@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object LennyDatabaseConstructor :
    RoomDatabaseConstructor<LennyDatabase> {

    override fun initialize(): LennyDatabase
}