package com.estrin217.editormarkup.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.estrin217.editormarkup.data.model.CodeFile
import kotlinx.coroutines.flow.Flow

@Dao
interface CodeFileDao {

    @Query("SELECT * FROM code_files WHERE isDeleted = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun getAllFiles(): Flow<List<CodeFile>>

    @Query("SELECT * FROM code_files WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun getTrashedFiles(): Flow<List<CodeFile>>

    @Query("SELECT * FROM code_files WHERE id = :id LIMIT 1")
    suspend fun getFileById(id: Long): CodeFile?

    @Query("SELECT * FROM code_files WHERE name = :name AND isDeleted = 0 LIMIT 1")
    suspend fun getFileByName(name: String): CodeFile?

    @Query("SELECT * FROM code_files WHERE id = :id AND isDeleted = 1 LIMIT 1")
    suspend fun getTrashedFileById(id: Long): CodeFile?

    @Query("SELECT * FROM code_files ORDER BY isPinned DESC, updatedAt DESC LIMIT 1")
    suspend fun getLatestFile(): CodeFile?

    @Query("SELECT * FROM code_files")
    suspend fun getAllFilesOnceIncludingTrashed(): List<CodeFile>

    @Query("SELECT * FROM code_files WHERE isDeleted = 0")
    suspend fun getAllFilesOnce(): List<CodeFile>

    @Query("SELECT * FROM code_files WHERE isDeleted = 1 AND deletedAt > 0 AND deletedAt < :cutoff")
    suspend fun getOldTrashedFiles(cutoff: Long): List<CodeFile>

    @Query("SELECT * FROM code_files WHERE isDeleted = 1")
    suspend fun getTrashedFilesOnce(): List<CodeFile>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFile(file: CodeFile): Long

    @Update
    suspend fun updateFile(file: CodeFile)

    @Delete
    suspend fun deleteFile(file: CodeFile)

    @Query("DELETE FROM code_files WHERE id = :id")
    suspend fun deleteFileById(id: Long)

    @Query("DELETE FROM code_files WHERE isDeleted = 1")
    suspend fun deleteAllTrashedFiles()
}
