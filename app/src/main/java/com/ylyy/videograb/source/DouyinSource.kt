package com.ylyy.videograb.source

import com.ylyy.videograb.model.Author
import com.ylyy.videograb.model.Platform
import com.ylyy.videograb.model.Video
import org.json.JSONObject

/**
 * Douyin source — BEST EFFORT ONLY.
 * Douyin has no public API and its web endpoints require request signing
 * (X-Bogus / a_bogus) plus a valid cookie. Listing an author's whole homepage
 * is generally not possible without it; single-video resolution via the share
 * page is attempted and may work depending on region / risk control.
 */
class DouyinSource(private val cookieProvider: () -> String) : VideoSource {

    override val platform = Platform.DOUYIN
    override val reliabilityNote =
        "尽力实现：无公开接口、需签名与 cookie。主页批量采集通常拿不到，建议用分享链接加单条。"

    private fun headers(): Map<String, String> {
        val h = mutableMapOf(
            "Referer" to "https://www.douyin.com/",
            "Accept-Language" to "zh-CN,zh;q=0.9",
        )
        val cookie = cookieProvider().trim()
        if (cookie.isNotEmpty()) h["Cookie"] = cookie
        return h
    }

    private fun secUserId(input: String): String? {
        val trimmed = input.trim()
        Regex("user/([A-Za-z0-9_\\-]+)").find(trimmed)?.let { return it.groupValues[1] }
        if (trimmed.startsWith("MS4wLjAB")) return trimmed
        Regex("sec_user_id=([A-Za-z0-9_\\-]+)").find(trimmed)?.let { return it.groupValues[1] }
        return null
    }

    private fun awemeId(input: String): String? {
        val trimmed = input.trim()
        Regex("video/(\\d{6,})").find(trimmed)?.let { return it.groupValues[1] }
        Regex("(\\d{15,})").find(trimmed)?.let { return it.groupValues[1] }
        return null
    }

    private fun resolveShare(text: String): String {
        val url = Regex("https?://[\\w./?=&%\\-]+").find(text)?.value ?: return text
        return runCatching { Http.get(url, headers(), mobile = true).finalUrl }.getOrDefault(url)
    }

    /** Douyin embeds page state either as window._ROUTER_DATA or a RENDER_DATA script. */
    private fun extractRouterData(html: String): JSONObject? {
        Regex("window\\._ROUTER_DATA\\s*=\\s*(\\{.*?\\});", RegexOption.DOT_MATCHES_ALL)
            .find(html)?.let { m ->
                runCatching { return JSONObject(m.groupValues[1]) }
            }
        Regex("id=\"RENDER_DATA\"[^>]*>(.*?)</script>", RegexOption.DOT_MATCHES_ALL)
            .find(html)?.let { m ->
                runCatching {
                    val decoded = java.net.URLDecoder.decode(m.groupValues[1], "UTF-8")
                    return JSONObject(decoded)
                }
            }
        return null
    }

    override suspend fun resolveAuthor(input: String): Author {
        val resolved = resolveShare(input)
        val secUid = secUserId(resolved) ?: secUserId(input)
        ?: throw IllegalArgumentException("抖音需填主页链接（含 /user/）或分享链接")
        var name = "抖音作者 " + secUid.takeLast(6)
        var avatar = ""
        var sign = ""
        runCatching {
            val html = Http.get("https://www.douyin.com/user/$secUid", headers(), mobile = true).body
            val root = extractRouterData(html) ?: return@runCatching
            val user = findFirstObjectWithKey(root, "user")
            if (user != null) {
                name = user.optString("nickname", name).ifBlank { name }
                avatar = user.optJSONObject("avatar_larger")?.optJSONArray("url_list")
                    ?.optString(0).orEmpty().ifBlank { avatar }
                sign = user.optString("signature", sign)
            }
        }
        return Author(
            id = "douyin:$secUid",
            platform = platform,
            mid = secUid,
            name = name,
            avatar = avatar,
            sign = sign,
        )
    }

    override suspend fun fetchVideos(author: Author, page: Int, pageSize: Int): List<Video> {
        // Attempt the (unsigned) web post endpoint — usually rejected, returns empty on failure.
        val maxCursor = if (page <= 1) "0" else ""
        if (maxCursor.isEmpty()) return emptyList()
        return runCatching {
            val url = "https://www.douyin.com/aweme/v1/web/aweme/post/?" +
                "device_platform=webapp&aid=6383&channel=channel_pc_web" +
                "&sec_user_id=${author.mid}&max_cursor=0&count=$pageSize" +
                "&version_code=170400&version_name=17.4.0&cookie_enabled=true" +
                "&platform=PC&downlink=10"
            val json = Http.getJson(url, headers(), mobile = true)
            val list = json.optJSONArray("aweme_list") ?: return@runCatching emptyList()
            val out = ArrayList<Video>()
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                mapAweme(item, author.id)?.let { out.add(it) }
            }
            out
        }.getOrDefault(emptyList())
    }

    override suspend fun resolvePlayUrl(video: Video): String {
        if (video.playUrl.isNotBlank()) return video.playUrl
        val id = video.id.substringAfter(':')
        return fetchSingle("https://www.douyin.com/video/$id")?.playUrl.orEmpty()
    }

    override suspend fun fetchSingle(input: String): Video? {
        val resolved = resolveShare(input)
        val id = awemeId(resolved) ?: awemeId(input) ?: return null
        return runCatching {
            val html = Http.get("https://www.douyin.com/video/$id", headers(), mobile = true).body
            val root = extractRouterData(html) ?: return@runCatching null
            val aweme = findAwemeItem(root) ?: return@runCatching null
            mapAweme(aweme, "")
        }.getOrNull()
    }

    private fun findAwemeItem(root: JSONObject): JSONObject? {
        val list = findFirstArrayWithKey(root, "item_list") ?: return null
        return if (list.length() > 0) list.optJSONObject(0) else null
    }

    private fun mapAweme(item: JSONObject, authorId: String): Video? {
        val id = item.optString("aweme_id").ifBlank { return null }
        val videoObj = item.optJSONObject("video")
        val playUrl = videoObj?.optJSONObject("play_addr")?.optJSONArray("url_list")?.optString(0)
            .orEmpty().replace("playwm", "play")
        val cover = videoObj?.optJSONObject("cover")?.optJSONArray("url_list")?.optString(0).orEmpty()
        val secUid = item.optJSONObject("author")?.optString("sec_uid").orEmpty()
        return Video(
            id = "douyin:$id",
            authorId = if (authorId.isNotBlank() && authorId != "douyin:") authorId else "douyin:$secUid",
            platform = platform,
            title = item.optString("desc"),
            cover = cover,
            durationMs = videoObj?.optLong("duration") ?: 0L,
            pageUrl = "https://www.douyin.com/video/$id",
            pubTime = item.optLong("create_time") * 1000L,
            playUrl = playUrl,
        )
    }

    // ---- recursive JSON helpers -------------------------------------------------

    private fun findFirstObjectWithKey(node: Any?, key: String): JSONObject? {
        when (node) {
            is JSONObject -> {
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (k == key) {
                        node.optJSONObject(k)?.let { return it }
                    }
                    findFirstObjectWithKey(node.opt(k), key)?.let { return it }
                }
            }
            is org.json.JSONArray -> {
                for (i in 0 until node.length()) {
                    findFirstObjectWithKey(node.opt(i), key)?.let { return it }
                }
            }
        }
        return null
    }

    private fun findFirstArrayWithKey(node: Any?, key: String): org.json.JSONArray? {
        when (node) {
            is JSONObject -> {
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (k == key) {
                        node.optJSONArray(k)?.let { return it }
                    }
                    findFirstArrayWithKey(node.opt(k), key)?.let { return it }
                }
            }
            is org.json.JSONArray -> {
                for (i in 0 until node.length()) {
                    findFirstArrayWithKey(node.opt(i), key)?.let { return it }
                }
            }
        }
        return null
    }
}
