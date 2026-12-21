package com.ylyy.videograb

import android.app.Application
import com.ylyy.videograb.data.db.AppDatabase
import com.ylyy.videograb.data.repo.VideoRepository
import com.ylyy.videograb.download.DownloadScheduler
import com.ylyy.videograb.scan.LocalScanner
import com.ylyy.videograb.settings.Prefs
import com.ylyy.videograb.source.SourceRegistry

class App : Application() {
    lateinit var db: AppDatabase
        private set
    lateinit var prefs: Prefs
        private set
    lateinit var sources: SourceRegistry
        private set
    lateinit var repository: VideoRepository
        private set
    lateinit var downloads: DownloadScheduler
        private set
    lateinit var scanner: LocalScanner
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        db = AppDatabase.build(this)
        prefs = Prefs(this)
        sources = SourceRegistry(prefs)
        repository = VideoRepository(this, db, sources)
        downloads = DownloadScheduler(this)
        scanner = LocalScanner(this)
    }

    companion object {
        lateinit var instance: App
            private set
    }
}
