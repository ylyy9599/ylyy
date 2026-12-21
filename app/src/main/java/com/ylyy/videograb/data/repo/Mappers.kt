package com.ylyy.videograb.data.repo

import com.ylyy.videograb.data.db.AuthorEntity
import com.ylyy.videograb.data.db.VideoEntity
import com.ylyy.videograb.model.Author
import com.ylyy.videograb.model.Platform
import com.ylyy.videograb.model.Video

fun Author.toEntity(): AuthorEntity = AuthorEntity(
    id = id,
    platform = platform.id,
    mid = mid,
    name = name,
    avatar = avatar,
    sign = sign,
    updatedAt = System.currentTimeMillis(),
)

fun AuthorEntity.toDomain(): Author = Author(
    id = id,
    platform = Platform.fromId(platform) ?: Platform.BILIBILI,
    mid = mid,
    name = name,
    avatar = avatar,
    sign = sign,
)

fun Video.toEntity(): VideoEntity = VideoEntity(
    id = id,
    authorId = authorId,
    platform = platform.id,
    title = title,
    cover = cover,
    durationMs = durationMs,
    pageUrl = pageUrl,
    cid = cid,
    pubTime = pubTime,
    downloadState = 0,
    progress = 0,
    localPath = "",
    sizeBytes = 0L,
    savedAt = 0L,
)

fun VideoEntity.toDomain(): Video = Video(
    id = id,
    authorId = authorId,
    platform = Platform.fromId(platform) ?: Platform.BILIBILI,
    title = title,
    cover = cover,
    durationMs = durationMs,
    pageUrl = pageUrl,
    cid = cid,
    pubTime = pubTime,
)
