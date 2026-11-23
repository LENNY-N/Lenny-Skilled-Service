package org.lenny.project.core.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DistrictDao {

    @Query("SELECT * FROM districts ORDER BY name ASC")
    fun observeAll(): Flow<List<DistrictEntity>>

    @Query("SELECT * FROM districts ORDER BY name ASC")
    suspend fun getAll(): List<DistrictEntity>

    @Upsert
    suspend fun upsertAll(districts: List<DistrictEntity>)

    @Query("DELETE FROM districts")
    suspend fun deleteAll()
}
