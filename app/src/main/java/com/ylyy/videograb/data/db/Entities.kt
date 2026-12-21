package com.ylyy.videograb.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "authors")
data class AuthorEntity(
    @PrimaryKey val id: String,
    val platform: String,
    val mid: String,
    val name: String,
    val avatar: String,
    val sign: String,
    val updatedAt: Long,
)

@Entity(tableName = "videos")
data class VideoEntity(
    @PrimaryKey val id: String,
    val authorId: String,
    val platform: String,
    val title: String,
    val cover: String,
    val durationMs: Long,
    val pageUrl: String,
    val cid: String,
    val pubTime: Long,
    val downloadState: Int = 0, // 0 none, 1 running, 2 done, 3 failed
    val progress: Int = 0,
    val localPath: String = "",
    val sizeBytes: Long = 0L,
    val savedAt: Long = 0L,
)
