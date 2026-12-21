package com.ylyy.videograb.model

enum class Platform(val id: String, val label: String) {
    BILIBILI("bilibili", "哔哩哔哩"),
    DOUYIN("douyin", "抖音"),
    KUAISHOU("kuaishou", "快手");

    companion object {
        fun fromId(id: String): Platform? = entries.firstOrNull { it.id == id }
    }
}

/** Domain author returned by a [com.ylyy.videograb.source.VideoSource]. */
data class Author(
    val id: String,
    val platform: Platform,
    val mid: String,
    val name: String,
    val avatar: String = "",
    val sign: String = "",
)

/** Domain video returned by a [com.ylyy.videograb.source.VideoSource]. */
data class Video(
    val id: String,
    val authorId: String,
    val platform: Platform,
    val title: String,
    val cover: String = "",
    val durationMs: Long = 0L,
    val pageUrl: String = "",
    val cid: String = "",
    val pubTime: Long = 0L,
    val playUrl: String = "",
)
