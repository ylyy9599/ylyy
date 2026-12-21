package com.ylyy.videograb.source

import com.ylyy.videograb.model.Platform
import com.ylyy.videograb.settings.Prefs

class SourceRegistry(prefs: Prefs) {
    private val sources: Map<Platform, VideoSource> = mapOf(
        Platform.BILIBILI to BilibiliSource { prefs.cookie(Platform.BILIBILI) },
        Platform.DOUYIN to DouyinSource { prefs.cookie(Platform.DOUYIN) },
        Platform.KUAISHOU to KuaishouSource { prefs.cookie(Platform.KUAISHOU) },
    )

    fun get(platform: Platform): VideoSource = sources.getValue(platform)
}
