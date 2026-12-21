package com.ylyy.videograb.ui

import com.ylyy.videograb.model.Platform

fun formatDuration(ms: Long): String {
    if (ms <= 0) return ""
    val totalSeconds = ms / 1000
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

fun formatSize(bytes: Long): String {
    if (bytes <= 0) return ""
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1 -> "%.2f GB".format(gb)
        mb >= 1 -> "%.1f MB".format(mb)
        else -> "%.0f KB".format(kb)
    }
}

fun Platform.accentHex(): Long = when (this) {
    Platform.BILIBILI -> 0xFFFB7299
    Platform.DOUYIN -> 0xFF161823
    Platform.KUAISHOU -> 0xFFFF4906
}

fun downloadStateLabel(state: Int): String = when (state) {
    1 -> "下载中"
    2 -> "已完成"
    3 -> "失败"
    else -> "未下载"
}
