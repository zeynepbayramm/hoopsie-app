package com.hoopsie.app.data.project

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun get(id: Long): ProjectEntity?

    /** Returns the new row id, or -1 when an existing row was updated. */
    @Upsert
    suspend fun upsert(project: ProjectEntity): Long

    @Query("UPDATE projects SET note = :note WHERE id = :id")
    suspend fun setNote(id: Long, note: String)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun delete(id: Long)
}
