package com.ylyy.videograb.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.ylyy.videograb.data.db.AuthorEntity
import com.ylyy.videograb.model.Platform
import com.ylyy.videograb.ui.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlatformScreen(
    platformId: String,
    vm: AppViewModel,
    onBack: () -> Unit,
    onAuthor: (String) -> Unit,
) {
    val platform = Platform.fromId(platformId) ?: return
    val authors by vm.authors(platform).collectAsStateWithLifecycle(initialValue = emptyList())
    var input by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(platform.label) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text(inputHint(platform)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.addAuthor(platform, input); input = "" },
                        modifier = Modifier.weight(1f),
                    ) { Text("添加作者") }
                    OutlinedButton(
                        onClick = { vm.addSingle(platform, input); input = "" },
                        modifier = Modifier.weight(1f),
                    ) { Text("解析单条") }
                }
                if (platform != Platform.BILIBILI) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "提示：${platform.label} 无公开接口，需在「设置」填入 Cookie 后重试；成功率不稳定。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider()
            if (authors.isEmpty()) {
                Text(
                    "还没有作者，先在上面添加一个吧",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(authors, key = { it.id }) { author ->
                        AuthorRow(author = author, onClick = { onAuthor(author.id) }, onDelete = { vm.deleteAuthor(author.id) })
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthorRow(author: AuthorEntity, onClick: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (author.avatar.isNotBlank()) {
            AsyncImage(
                model = author.avatar,
                contentDescription = null,
                modifier = Modifier.size(48.dp).clip(CircleShape),
            )
        } else {
            Icon(
                Icons.Default.Person,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
            )
        }
        Spacer(Modifier.size(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(author.name, style = MaterialTheme.typography.titleMedium)
            Text(
                author.sign.ifBlank { author.mid },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "删除")
        }
    }
}

private fun inputHint(platform: Platform): String = when (platform) {
    Platform.BILIBILI -> "UID / space.bilibili.com/xxx 或 BV 链接"
    Platform.DOUYIN -> "主页链接(含 /user/) 或 分享链接"
    Platform.KUAISHOU -> "主页链接(含 /profile/) 或 分享链接"
}
