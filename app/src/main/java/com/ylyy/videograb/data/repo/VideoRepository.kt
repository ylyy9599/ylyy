package com.ylyy.videograb.data.repo

import android.content.Context
import com.ylyy.videograb.data.db.AppDatabase
import com.ylyy.videograb.data.db.AuthorEntity
import com.ylyy.videograb.data.db.VideoEntity
import com.ylyy.videograb.download.StorageHelper
import com.ylyy.videograb.model.Platform
import com.ylyy.videograb.source.SourceRegistry
import kotlinx.coroutines.flow.Flow

class VideoRepository(
    private val context: Context,
    db: AppDatabase,
    private val sources: SourceRegistry,
) {
    private val authorDao = db.authorDao()
    private val videoDao = db.videoDao()

    fun authors(platform: Platform): Flow<List<AuthorEntity>> =
        authorDao.observeByPlatform(platform.id)

    fun allAuthors(): Flow<List<AuthorEntity>> = authorDao.observeAll()

    fun videos(authorId: String): Flow<List<VideoEntity>> = videoDao.observeByAuthor(authorId)

    fun downloads(): Flow<List<VideoEntity>> = videoDao.observeDownloads()

    fun video(id: String): Flow<VideoEntity?> = videoDao.observe(id)

    suspend fun addAuthor(platform: Platform, input: String): AuthorEntity {
        val source = sources.get(platform)
        val author = source.resolveAuthor(input)
        authorDao.upsert(author.toEntity())
        val videos = runCatching { source.fetchVideos(author, page = 1) }.getOrDefault(emptyList())
        if (videos.isNotEmpty()) {
            videoDao.upsertAll(videos.map { it.toEntity() })
        }
        return authorDao.get(author.id) ?: author.toEntity()
    }

    suspend fun refreshAuthor(authorId: String, page: Int = 1): Int {
        val stored = authorDao.get(authorId) ?: return 0
        val platform = Platform.fromId(stored.platform) ?: return 0
        val source = sources.get(platform)
        val videos = source.fetchVideos(stored.toDomain(), page = page)
        if (videos.isNotEmpty()) {
            videoDao.upsertAll(videos.map { it.toEntity() })
        }
        authorDao.upsert(stored.copy(updatedAt = System.currentTimeMillis()))
        return videos.size
    }

    /** Best-effort: add one video from a share link. Returns null when the source can't parse it. */
    suspend fun addSingle(platform: Platform, input: String): VideoEntity? {
        val source = sources.get(platform)
        val video = source.fetchSingle(input) ?: return null
        if (authorDao.get(video.authorId) == null) {
            val mid = video.authorId.substringAfter(':')
            authorDao.upsert(
                AuthorEntity(
                    id = video.authorId,
                    platform = platform.id,
                    mid = mid,
                    name = "作者 $mid",
                    avatar = "",
                    sign = "",
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
        val entity = video.toEntity()
        videoDao.upsert(entity)
        return entity
    }

    suspend fun deleteAuthor(id: String) = authorDao.delete(id)

    suspend fun resolvePlayUrl(videoId: String): String {
        val video = videoDao.get(videoId) ?: return ""
        if (video.downloadState == 2 && video.localPath.isNotBlank()) {
            StorageHelper.playableUri(context, video.localPath)?.let { return it }
        }
        val platform = Platform.fromId(video.platform) ?: return ""
        return sources.get(platform).resolvePlayUrl(video.toDomain())
    }

    suspend fun author(id: String): AuthorEntity? = authorDao.get(id)
}
