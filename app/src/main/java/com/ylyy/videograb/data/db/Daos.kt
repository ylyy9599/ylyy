package com.ylyy.videograb.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AuthorDao {
    @Query("SELECT * FROM authors ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<AuthorEntity>>

    @Query("SELECT * FROM authors WHERE platform = :platform ORDER BY updatedAt DESC")
    fun observeByPlatform(platform: String): Flow<List<AuthorEntity>>

    @Query("SELECT * FROM authors WHERE id = :id")
    suspend fun get(id: String): AuthorEntity?

    @Upsert
    suspend fun upsert(author: AuthorEntity)

    @Query("DELETE FROM authors WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface VideoDao {
    @Query("SELECT * FROM videos WHERE authorId = :authorId ORDER BY pubTime DESC")
    fun observeByAuthor(authorId: String): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE downloadState IN (1, 2, 3) ORDER BY savedAt DESC")
    fun observeDownloads(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE id = :id")
    suspend fun get(id: String): VideoEntity?

    @Query("SELECT * FROM videos WHERE id = :id")
    fun observe(id: String): Flow<VideoEntity?>

    @Upsert
    suspend fun upsertAll(videos: List<VideoEntity>)

    @Upsert
    suspend fun upsert(video: VideoEntity)

    @Query("UPDATE videos SET downloadState = :state, progress = :progress WHERE id = :id")
    suspend fun setState(id: String, state: Int, progress: Int)

    @Query(
        "UPDATE videos SET localPath = :path, sizeBytes = :size, downloadState = 2, " +
            "progress = 100, savedAt = :time WHERE id = :id"
    )
    suspend fun markDone(id: String, path: String, size: Long, time: Long)
}
