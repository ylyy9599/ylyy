package com.ylyy.videograb.source

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Thin OkHttp wrapper shared by all sources. */
object Http {
    const val DESKTOP_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"
    const val MOBILE_UA =
        "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36"

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    data class Resp(val code: Int, val body: String, val finalUrl: String)

    fun get(
        url: String,
        headers: Map<String, String> = emptyMap(),
        mobile: Boolean = false,
    ): Resp {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", if (mobile) MOBILE_UA else DESKTOP_UA)
        headers.forEach { (k, v) -> builder.header(k, v) }
        client.newCall(builder.build()).execute().use { resp ->
            return Resp(resp.code, resp.body?.string().orEmpty(), resp.request.url.toString())
        }
    }

    fun getJson(
        url: String,
        headers: Map<String, String> = emptyMap(),
        mobile: Boolean = false,
    ): JSONObject = JSONObject(get(url, headers, mobile).body)
}
