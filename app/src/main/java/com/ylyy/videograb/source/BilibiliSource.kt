package com.ylyy.videograb.source

import com.ylyy.videograb.model.Author
import com.ylyy.videograb.model.Platform
import com.ylyy.videograb.model.Video
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest

/**
 * Bilibili source — fully implemented against the public web API (WBI signed).
 * Anonymous access is limited to ~480P but listing and single-file playback work.
 */
class BilibiliSource(private val cookieProvider: () -> String) : VideoSource {

    override val platform = Platform.BILIBILI
    override val reliabilityNote = "已完整实现（WBI 签名 / 公开接口），未登录最高约 480P"

    private val mixinKeyTab = intArrayOf(
        46, 47, 18, 2, 53, 8, 23, 32, 15, 50, 10, 31, 58, 3, 45, 35, 27, 43, 5, 49,
        33, 9, 42, 19, 29, 28, 14, 39, 12, 38, 41, 13, 37, 48, 7, 16, 24, 55, 40, 61,
        26, 17, 0, 1, 60, 51, 30, 4, 22, 25, 54, 21, 56, 59, 6, 63, 57, 62, 11, 36,
        20, 34, 44, 52,
    )

    @Volatile
    private var cachedMixinKey: String? = null

    private fun headers(referer: String = "https://www.bilibili.com/"): Map<String, String> {
        val base = mutableMapOf(
            "Referer" to referer,
            "Origin" to "https://www.bilibili.com",
            "Accept" to "application/json, text/plain, */*",
            "Accept-Language" to "zh-CN,zh;q=0.9",
        )
        val cookie = cookieProvider().trim()
        if (cookie.isNotEmpty()) base["Cookie"] = cookie
        return base
    }

    private fun md5(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
    }

    private fun mixinKey(): String {
        cachedMixinKey?.let { return it }
        val nav = Http.getJson("https://api.bilibili.com/x/web-interface/nav", headers())
        val wbi = nav.optJSONObject("data")?.optJSONObject("wbi_img")
        val imgUrl = wbi?.optString("img_url").orEmpty()
        val subUrl = wbi?.optString("sub_url").orEmpty()
        val imgKey = imgUrl.substringAfterLast('/').substringBefore('.')
        val subKey = subUrl.substringAfterLast('/').substringBefore('.')
        val raw = imgKey + subKey
        val key = mixinKeyTab.map { raw.getOrElse(it) { '0' } }.joinToString("")
        cachedMixinKey = key.take(32)
        return cachedMixinKey!!
    }

    private fun wbiQuery(params: Map<String, String>): String {
        val withWts = HashMap(params)
        withWts["wts"] = (System.currentTimeMillis() / 1000).toString()
        val query = withWts.toSortedMap().entries.joinToString("&") {
            "${enc(it.key)}=${enc(it.value)}"
        }
        return "$query&w_rid=${md5(query + mixinKey())}"
    }

    private fun enc(s: String) =
        URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    private fun parseDuration(length: String): Long {
        val parts = length.split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            3 -> (parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000
            2 -> (parts[0] * 60 + parts[1]) * 1000
            1 -> parts[0] * 1000
            else -> 0L
        }
    }

    private fun extractMid(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.all { it.isDigit() } && trimmed.isNotEmpty()) return trimmed
        Regex("space\\.bilibili\\.com/(\\d+)").find(trimmed)?.let { return it.groupValues[1] }
        // BV link -> resolve owner from the video detail
        Regex("(BV[0-9A-Za-z]+)").find(trimmed)?.let { m ->
            val bvid = m.groupValues[1]
            val view = runCatching {
                Http.getJson("https://api.bilibili.com/x/web-interface/view?bvid=$bvid", headers())
            }.getOrNull()
            view?.optJSONObject("data")?.optJSONObject("owner")?.optString("mid")
                ?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return null
    }

    override suspend fun resolveAuthor(input: String): Author {
        val mid = extractMid(input) ?: throw IllegalArgumentException("无法识别 B 站用户，请填写 UID 或空间链接")
        // Primary: card endpoint
        runCatching {
            val json = Http.getJson("https://api.bilibili.com/x/web-interface/card?mid=$mid", headers())
            val card = json.optJSONObject("data")?.optJSONObject("card")
            if (card != null && card.optString("name").isNotBlank()) {
                return Author(
                    id = "bilibili:$mid",
                    platform = platform,
                    mid = mid,
                    name = card.optString("name"),
                    avatar = card.optString("face"),
                    sign = card.optString("sign"),
                )
            }
        }
        // Fallback: wbi acc/info
        val q = wbiQuery(mapOf("mid" to mid))
        val json = Http.getJson(
            "https://api.bilibili.com/x/space/wbi/acc/info?$q",
            headers("https://space.bilibili.com/$mid"),
        )
        val data = json.optJSONObject("data")
            ?: throw IllegalStateException("获取 B 站用户失败：${json.optString("message")}")
        return Author(
            id = "bilibili:$mid",
            platform = platform,
            mid = mid,
            name = data.optString("name"),
            avatar = data.optString("face"),
            sign = data.optString("sign"),
        )
    }

    override suspend fun fetchVideos(author: Author, page: Int, pageSize: Int): List<Video> {
        val q = wbiQuery(
            mapOf(
                "mid" to author.mid,
                "ps" to pageSize.toString(),
                "pn" to page.toString(),
                "order" to "pubdate",
                "platform" to "web",
                "web_location" to "1550101",
                "tid" to "0",
            )
        )
        val json = Http.getJson(
            "https://api.bilibili.com/x/space/wbi/arc/search?$q",
            headers("https://space.bilibili.com/${author.mid}/video"),
        )
        val list = json.optJSONObject("data")?.optJSONObject("list")?.optJSONArray("vlist")
            ?: return emptyList()
        val result = ArrayList<Video>(list.length())
        for (i in 0 until list.length()) {
            val v = list.optJSONObject(i) ?: continue
            val bvid = v.optString("bvid")
            if (bvid.isBlank()) continue
            result.add(
                Video(
                    id = "bilibili:$bvid",
                    authorId = author.id,
                    platform = platform,
                    title = v.optString("title"),
                    cover = normalizeUrl(v.optString("pic")),
                    durationMs = parseDuration(v.optString("length")),
                    pageUrl = "https://www.bilibili.com/video/$bvid",
                    pubTime = v.optLong("created") * 1000L,
                )
            )
        }
        return result
    }

    override suspend fun resolvePlayUrl(video: Video): String {
        val bvid = video.id.substringAfter(':')
        val view = Http.getJson(
            "https://api.bilibili.com/x/web-interface/view?bvid=$bvid",
            headers("https://www.bilibili.com/video/$bvid"),
        )
        val data = view.optJSONObject("data") ?: return ""
        val cid = data.optLong("cid")
        if (cid == 0L) return ""
        val q = wbiQuery(
            mapOf(
                "bvid" to bvid,
                "cid" to cid.toString(),
                "qn" to "32",
                "fnval" to "0",
                "fnver" to "0",
                "fourk" to "0",
                "platform" to "html5",
                "high_quality" to "1",
            )
        )
        val play = Http.getJson(
            "https://api.bilibili.com/x/player/playurl?$q",
            headers("https://www.bilibili.com/video/$bvid"),
        )
        val durl = play.optJSONObject("data")?.optJSONArray("durl") ?: return ""
        if (durl.length() == 0) return ""
        val first = durl.optJSONObject(0) ?: return ""
        val url = first.optString("url")
        if (url.isNotBlank()) return url
        val backups = first.optJSONArray("backup_url")
        return if (backups != null && backups.length() > 0) backups.optString(0) else ""
    }

    override suspend fun fetchSingle(input: String): Video? {
        val bvid = Regex("(BV[0-9A-Za-z]+)").find(input)?.groupValues?.get(1) ?: return null
        val view = Http.getJson("https://api.bilibili.com/x/web-interface/view?bvid=$bvid", headers())
        val data = view.optJSONObject("data") ?: return null
        val owner = data.optJSONObject("owner")
        val mid = owner?.optString("mid").orEmpty()
        return Video(
            id = "bilibili:$bvid",
            authorId = "bilibili:$mid",
            platform = platform,
            title = data.optString("title"),
            cover = normalizeUrl(data.optString("pic")),
            durationMs = data.optLong("duration") * 1000L,
            pageUrl = "https://www.bilibili.com/video/$bvid",
            cid = data.optLong("cid").toString(),
            pubTime = data.optLong("pubdate") * 1000L,
        )
    }

    private fun normalizeUrl(url: String): String = when {
        url.startsWith("//") -> "https:$url"
        url.startsWith("http") -> url
        url.isBlank() -> ""
        else -> "https://$url"
    }
}
