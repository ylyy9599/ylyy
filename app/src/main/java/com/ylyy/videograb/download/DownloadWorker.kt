package com.ylyy.videograb.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.ylyy.videograb.App
import com.ylyy.videograb.model.Platform
import com.ylyy.videograb.source.Http
import okhttp3.Request
import java.io.IOException

/** Downloads a single video with streaming + progress, then records it in the database. */
class DownloadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val videoId = inputData.getString(KEY_VIDEO) ?: return Result.failure()
        val app = applicationContext as App
        val videoDao = app.db.videoDao()
        val video = videoDao.get(videoId) ?: return Result.failure()
        val platform = Platform.fromId(video.platform) ?: return Result.failure()

        setForegroundSafe(video.title)
        videoDao.setState(videoId, 1, 0)

        val url = runCatching { app.repository.resolvePlayUrl(videoId) }.getOrDefault("")
        if (url.isBlank()) {
            videoDao.setState(videoId, 3, 0)
            return Result.failure()
        }

        val authorName = app.db.authorDao().get(video.authorId)?.name ?: platform.label
        val fileName = StorageHelper.sanitize(video.title)
            .ifBlank { videoId.substringAfter(':') } + ".mp4"
        val target = StorageHelper.createVideoFile(applicationContext, platform, authorName, fileName)
        if (target == null) {
            videoDao.setState(videoId, 3, 0)
            return Result.failure()
        }

        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", Http.DESKTOP_UA)
                .header("Referer", referer(platform))
                .build()
            Http.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                val body = response.body ?: throw IOException("empty body")
                val total = body.contentLength()
                var read = 0L
                var lastUpdate = 0L
                body.byteStream().use { input ->
                    target.stream.use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            output.write(buffer, 0, n)
                            read += n
                            val now = System.currentTimeMillis()
                            if (now - lastUpdate > 400) {
                                lastUpdate = now
                                val pct = if (total > 0) ((read * 100) / total).toInt() else 0
                                setForegroundSafe(video.title, pct)
                                setProgress(workDataOf(KEY_PROGRESS to pct))
                                videoDao.setState(videoId, 1, pct)
                            }
                        }
                    }
                }
                StorageHelper.finish(applicationContext, target.uri)
                videoDao.markDone(videoId, target.displayPath, read, System.currentTimeMillis())
            }
            Result.success()
        } catch (e: Exception) {
            videoDao.setState(videoId, 3, 0)
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private fun referer(platform: Platform): String = when (platform) {
        Platform.BILIBILI -> "https://www.bilibili.com/"
        Platform.DOUYIN -> "https://www.douyin.com/"
        Platform.KUAISHOU -> "https://www.kuaishou.com/"
    }

    private fun setForegroundSafe(title: String, progress: Int = 0) {
        runCatching { setForeground(buildForeground(title, progress)) }
    }

    private fun buildForeground(title: String, progress: Int): ForegroundInfo {
        val manager = applicationContext
            .getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            manager.getNotificationChannel(CHANNEL_ID) == null
        ) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "视频下载", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("正在下载")
            .setContentText(title)
            .setProgress(100, progress, progress == 0)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val KEY_VIDEO = "video_id"
        const val KEY_PROGRESS = "progress"
        private const val CHANNEL_ID = "videograb_download"
        private const val NOTIFICATION_ID = 1001
    }
}
