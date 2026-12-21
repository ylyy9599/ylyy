package com.ylyy.videograb.source

import com.ylyy.videograb.model.Author
import com.ylyy.videograb.model.Platform
import com.ylyy.videograb.model.Video
import org.json.JSONArray
import org.json.JSONObject

/**
 * Kuaishou source — BEST EFFORT ONLY.
 * Kuaishou's GraphQL API is signed (X-Gorgon / did cookies). We attempt to read
 * the server-rendered page state (window.__APOLLO_STATE__) which occasionally
 * still contains the profile feed / single video data.
 */
class KuaishouSource(private val cookieProvider: () -> String) : VideoSource {

    override val platform = Platform.KUAISHOU
    override val reliabilityNote =
        "尽力实现：GraphQL 需签名。尝试解析页面 __APOLLO_STATE__，成功率不稳定。"

    private fun headers(): Map<String, String> {
        val h = mutableMapOf(
            "Referer" to "https://www.kuaishou.com/",
            "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
            "Accept-Language" to "zh-CN,zh;q=0.9",
        )
        val cookie = cookieProvider().trim()
        if (cookie.isNotEmpty()) h["Cookie"] = cookie
        return h
    }

    private fun shareUrl(text: String): String =
        Regex("https?://[\\w./?=&%\\-]+").find(text)?.value ?: text

    private fun resolveShare(text: String): String {
        val url = shareUrl(text)
        return runCatching { Http.get(url, headers(), mobile = true).finalUrl }.getOrDefault(url)
    }

    private fun userId(input: String): String? {
        Regex("profile/([A-Za-z0-9_\\-]+)").find(input)?.let { return it.groupValues[1] }
        Regex("user/([A-Za-z0-9_\\-]+)").find(input)?.let { return it.groupValues[1] }
        return null
    }

    private fun photoId(input: String): String? =
        Regex("short-video/([A-Za-z0-9_\\-]+)").find(input)?.groupValues?.get(1)
            ?: Regex("photoId=([A-Za-z0-9_\\-]+)").find(input)?.groupValues?.get(1)

    private fun apolloState(html: String): JSONObject? {
        val m = Regex(
            "window\\.__APOLLO_STATE__\\s*=\\s*(\\{.*?\\});?\\s*</script>",
            RegexOption.DOT_MATCHES_ALL,
        ).find(html) ?: return null
        return runCatching { JSONObject(m.groupValues[1]) }.getOrNull()
    }

    override suspend fun resolveAuthor(input: String): Author {
        val resolved = resolveShare(input)
        val uid = userId(resolved) ?: userId(input)
        ?: throw IllegalArgumentException("快手需填主页链接（含 /profile/）或分享链接")
        var name = "快手作者 " + uid.takeLast(6)
        var avatar = ""
        var sign = ""
        runCatching {
            val html = Http.get("https://www.kuaishou.com/profile/$uid", headers()).body
            val state = apolloState(html) ?: return@runCatching
            val user = findUser(state)
            if (user != null) {
                name = user.optString("name").ifBlank { user.optString("userName", name) }
                avatar = user.optString("headUrl").ifBlank { user.optString("headurl") }
                sign = user.optString("userText")
            }
        }
        return Author(
            id = "kuaishou:$uid",
            platform = platform,
            mid = uid,
            name = name,
            avatar = avatar,
            sign = sign,
        )
    }

    override suspend fun fetchVideos(author: Author, page: Int, pageSize: Int): List<Video> {
        if (page > 1) return emptyList()
        return runCatching {
            val html = Http.get("https://www.kuaishou.com/profile/${author.mid}", headers()).body
            val state = apolloState(html) ?: return@runCatching emptyList()
            val photos = collectPhotos(state)
            photos.mapNotNull { toVideo(it, author.id) }
        }.getOrDefault(emptyList())
    }

    override suspend fun resolvePlayUrl(video: Video): String {
        if (video.playUrl.isNotBlank()) return video.playUrl
        val id = video.id.substringAfter(':')
        return fetchSingle("https://www.kuaishou.com/short-video/$id")?.playUrl.orEmpty()
    }

    override suspend fun fetchSingle(input: String): Video? {
        val resolved = resolveShare(input)
        val id = photoId(resolved) ?: photoId(input) ?: return null
        return runCatching {
            val html = Http.get("https://www.kuaishou.com/short-video/$id", headers()).body
            val state = apolloState(html) ?: return@runCatching null
            val photos = collectPhotos(state)
            photos.firstNotNullOfOrNull { toVideo(it, "") }
        }.getOrNull()
    }

    private fun toVideo(photo: JSONObject, authorId: String): Video? {
        val id = photo.optString("id").ifBlank {
            photo.optString("photoId").ifBlank { return null }
        }
        val playUrl = photo.optString("photoUrl").ifBlank {
            photo.optJSONArray("mainMvUrls")?.optJSONObject(0)?.optString("url").orEmpty()
        }
        val title = photo.optString("caption").ifBlank { photo.optString("title") }
        val ts = photo.optLong("timestamp")
        return Video(
            id = "kuaishou:$id",
            authorId = authorId,
            platform = platform,
            title = title,
            cover = photo.optString("coverUrl").ifBlank { photo.optString("coverUrls") },
            durationMs = photo.optLong("duration"),
            pageUrl = "https://www.kuaishou.com/short-video/$id",
            pubTime = if (ts in 1..9_999_999_999L) ts * 1000L else ts,
            playUrl = playUrl,
        )
    }

    private fun findUser(node: Any?): JSONObject? {
        when (node) {
            is JSONObject -> {
                if (node.has("headUrl") || node.has("userText") || node.has("userId")) return node
                val keys = node.keys()
                while (keys.hasNext()) {
                    findUser(node.opt(keys.next()))?.let { return it }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) findUser(node.opt(i))?.let { return it }
            }
        }
        return null
    }

    private fun collectPhotos(node: Any?, out: MutableList<JSONObject> = ArrayList()): List<JSONObject> {
        when (node) {
            is JSONObject -> {
                if (node.has("photoUrl") || node.has("mainMvUrls")) {
                    out.add(node)
                } else {
                    val keys = node.keys()
                    while (keys.hasNext()) collectPhotos(node.opt(keys.next()), out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) collectPhotos(node.opt(i), out)
            }
        }
        return out
    }
}
