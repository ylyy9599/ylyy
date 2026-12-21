package com.ylyy.videograb.source

import com.ylyy.videograb.model.Author
import com.ylyy.videograb.model.Platform
import com.ylyy.videograb.model.Video

/**
 * A content source (one per platform). Implementations are best-effort for
 * Douyin / Kuaishou because those platforms have no public, stable API.
 */
interface VideoSource {
    val platform: Platform

    /** Human readable note about how reliable this source is. */
    val reliabilityNote: String get() = ""

    /** Resolve an author from arbitrary user input (uid / url / share text / keyword). */
    suspend fun resolveAuthor(input: String): Author

    /** Fetch a page of the author's videos. [page] starts at 1. */
    suspend fun fetchVideos(author: Author, page: Int = 1, pageSize: Int = 30): List<Video>

    /** Resolve a directly playable / downloadable media url for [video]. */
    suspend fun resolvePlayUrl(video: Video): String

    /** Best-effort: build a single [Video] from a share link / text. Null if unsupported. */
    suspend fun fetchSingle(input: String): Video? = null
}
