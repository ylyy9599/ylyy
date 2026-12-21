package com.ylyy.videograb.settings

import android.content.Context
import com.ylyy.videograb.model.Platform

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("videograb", Context.MODE_PRIVATE)

    fun cookie(platform: Platform): String =
        sp.getString("cookie_${platform.id}", "").orEmpty()

    fun setCookie(platform: Platform, value: String) {
        sp.edit().putString("cookie_${platform.id}", value).apply()
    }

    var localRootUri: String
        get() = sp.getString("local_root_uri", "").orEmpty()
        set(value) {
            sp.edit().putString("local_root_uri", value).apply()
        }
}
