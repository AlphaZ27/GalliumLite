package com.example.galliumlite.data.local.dao

import androidx.room.*
import com.example.galliumlite.data.local.entities.Folder
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: Folder): Long

    @Update
    suspend fun updateFolder(folder: Folder)

    @Delete
    suspend fun deleteFolder(folder: Folder)

    // Get all folders (including subfolders)
    @Query("SELECT * FROM folders ORDER BY name ASC")
    fun getAllFolders(): Flow<List<Folder>>

    // Get root folders (folders with no parent)
    @Query("SELECT * FROM folders WHERE parentId IS NULL")
    fun getRootFolders(): Flow<List<Folder>>

    // Get subfolders
    @Query("SELECT * FROM folders WHERE parentId = :parentId")
    fun getSubFolders(parentId: Long): Flow<List<Folder>>
}