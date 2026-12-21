package com.ylyy.videograb.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ylyy.videograb.App
import com.ylyy.videograb.data.db.AuthorEntity
import com.ylyy.videograb.data.db.VideoEntity
import com.ylyy.videograb.model.Platform
import com.ylyy.videograb.scan.LocalVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(private val app: App) : ViewModel() {

    private val repo = app.repository

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy

    private val _localVideos = MutableStateFlow<List<LocalVideo>>(emptyList())
    val localVideos: StateFlow<List<LocalVideo>> = _localVideos

    fun authors(platform: Platform): Flow<List<AuthorEntity>> = repo.authors(platform)
    fun allAuthors(): Flow<List<AuthorEntity>> = repo.allAuthors()
    fun videos(authorId: String): Flow<List<VideoEntity>> = repo.videos(authorId)
    fun downloads(): Flow<List<VideoEntity>> = repo.downloads()
    fun video(id: String): Flow<VideoEntity?> = repo.video(id)

    suspend fun resolvePlayUrl(videoId: String): String =
        withContext(Dispatchers.IO) { repo.resolvePlayUrl(videoId) }

    suspend fun authorName(id: String): String = repo.author(id)?.name.orEmpty()

    fun addAuthor(platform: Platform, input: String) {
        if (input.isBlank()) return
        viewModelScope.launch {
            _busy.value = true
            runCatching { withContext(Dispatchers.IO) { repo.addAuthor(platform, input) } }
                .onSuccess { _message.value = "已添加作者：${it.name}" }
                .onFailure { _message.value = "添加失败：${it.message}" }
            _busy.value = false
        }
    }

    fun addSingle(platform: Platform, input: String) {
        if (input.isBlank()) return
        viewModelScope.launch {
            _busy.value = true
            runCatching { withContext(Dispatchers.IO) { repo.addSingle(platform, input) } }
                .onSuccess {
                    _message.value = if (it != null) "已添加视频：${it.title}"
                    else "无法解析该链接（平台限制，建议填 Cookie 后重试）"
                }
                .onFailure { _message.value = "解析失败：${it.message}" }
            _busy.value = false
        }
    }

    fun refresh(authorId: String) {
        viewModelScope.launch {
            _busy.value = true
            runCatching { withContext(Dispatchers.IO) { repo.refreshAuthor(authorId) } }
                .onSuccess {
                    _message.value = if (it > 0) "已更新 $it 条视频"
                    else "没有获取到视频（可能被平台限制）"
                }
                .onFailure { _message.value = "更新失败：${it.message}" }
            _busy.value = false
        }
    }

    fun download(videoId: String) {
        app.downloads.enqueue(videoId)
        _message.value = "已加入下载队列"
    }

    fun deleteAuthor(id: String) {
        viewModelScope.launch { repo.deleteAuthor(id) }
    }

    fun scanLocal() {
        viewModelScope.launch {
            _busy.value = true
            _localVideos.value = app.scanner.scanBuiltIn()
            _busy.value = false
            if (_localVideos.value.isEmpty()) {
                _message.value = "未发现本地视频（下载目录 Download/VideoGrab 为空）"
            }
        }
    }

    fun scanTree(uri: Uri) {
        viewModelScope.launch {
            _busy.value = true
            val builtIn = app.scanner.scanBuiltIn()
            val extra = app.scanner.scanTree(uri)
            _localVideos.value = (builtIn + extra).distinctBy { it.uri }
            _busy.value = false
        }
    }

    fun cookie(platform: Platform): String = app.prefs.cookie(platform)

    fun saveCookie(platform: Platform, value: String) {
        app.prefs.setCookie(platform, value.trim())
        _message.value = "已保存 ${platform.label} Cookie"
    }

    fun consumeMessage() {
        _message.value = null
    }

    class Factory(private val app: App) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AppViewModel(app) as T
    }
}
