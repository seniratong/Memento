package cn.wuji.app

import android.content.ContentResolver
import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore.Images.Media
import android.util.Size
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

private data class LocalAlbum(val volume: String, val path: String, val name: String) {
    val key = "$volume:$path"
}

private data class LocalPhoto(val id: Long, val album: LocalAlbum, val label: String) {
    val uri: Uri get() = ContentUris.withAppendedId(Media.EXTERNAL_CONTENT_URI, id)
}

private suspend fun ContentResolver.readPhotos(): List<LocalPhoto> {
    val columns = arrayOf(Media._ID, Media.BUCKET_DISPLAY_NAME, Media.DISPLAY_NAME,
        Media.VOLUME_NAME, Media.RELATIVE_PATH)
    val cursor = query(Media.EXTERNAL_CONTENT_URI, columns, null, null,
        "${Media.DATE_ADDED} DESC, ${Media._ID} DESC") ?: error("图库暂不可用")
    return cursor.use {
        buildList {
            while (it.moveToNext()) {
                currentCoroutineContext().ensureActive()
                val album = LocalAlbum(it.getString(3).orEmpty(), it.getString(4).orEmpty(),
                    it.getString(1).orEmpty().ifBlank { "其他" })
                add(LocalPhoto(it.getLong(0), album,
                    it.getString(2).orEmpty().ifBlank { "照片" }))
            }
        }
    }
}

private val thumbnailSlots = Semaphore(4)

@Composable
private fun PhotoSquare(photo: LocalPhoto, select: (Uri) -> Unit) {
    val resolver = LocalContext.current.contentResolver
    val image by produceState<ImageBitmap?>(null, photo.id) {
        value = try {
            thumbnailSlots.withPermit {
                withContext(Dispatchers.IO) {
                    resolver.loadThumbnail(photo.uri, Size(320, 320), null).asImageBitmap()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) { null }
    }
    Box(Modifier.fillMaxWidth().aspectRatio(1f).background(palette.surfaceVariant)
        .clickable(role = Role.Button, onClickLabel = "选取照片") { select(photo.uri) },
        contentAlignment = Alignment.Center) {
        val bitmap = image
        if (bitmap == null) Text(photo.label, Modifier.padding(5.dp), maxLines = 2,
            overflow = TextOverflow.Ellipsis, color = quiet, fontSize = 12.sp)
        else Image(bitmap, photo.label, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

@Composable
internal fun LocalPhotos(reload: Int, close: () -> Unit, select: (Uri) -> Unit,
                         reselect: () -> Unit, system: () -> Unit, settings: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = (LocalActivity.current as? LifecycleOwner)?.lifecycle
    var resumed by remember { mutableIntStateOf(0) }
    var album by rememberSaveable(reload) { mutableStateOf<String?>(null) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumed++
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    val access = remember(reload, resumed) { context.currentPhotoAccess() }
    val photos by key(reload, resumed) {
        produceState<List<LocalPhoto>?>(null) {
            value = if (access == PhotoAccess.None) emptyList() else try {
                withContext(Dispatchers.IO) { context.contentResolver.readPhotos() }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
    val albums = remember(photos) { photos.orEmpty().groupingBy { it.album }.eachCount() }
    val folder = albums.keys.firstOrNull { it.key == album }
    val repeated = remember(albums) { albums.keys.groupingBy { it.name }.eachCount() }
    val visible = remember(photos, folder) {
        if (folder == null) photos.orEmpty() else photos.orEmpty().filter { it.album == folder }
    }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = palette.background) {
            Column(Modifier.safeDrawingPadding().padding(horizontal = 12.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 58.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(close) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "返回编辑") }
                    Text("本地相册", Modifier.weight(1f), fontSize = 23.sp, fontFamily = AlbumSerif)
                    TextButton(system) { Text("系统选图") }
                }
                HorizontalDivider(color = palette.outline)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).clickable(enabled = albums.isNotEmpty(), role = Role.Button) {
                        choosing = true
                    }.heightIn(min = 50.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(folder?.name ?: if (access == PhotoAccess.Selected) "已授权照片" else "全部照片",
                            Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            fontFamily = AlbumSerif, fontSize = 16.sp)
                        if (photos != null) Text("${visible.size} 张", Modifier.padding(start = 6.dp),
                            color = quiet, fontSize = 14.sp)
                        if (albums.isNotEmpty()) Icon(Icons.Outlined.KeyboardArrowDown, "切换相册")
                    }
                    if (access == PhotoAccess.Selected) TextButton(reselect) { Text("管理授权") }
                }
                when {
                    photos == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    visible.isEmpty() -> Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(top = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (access == PhotoAccess.None) "未授权本地照片" else "暂时没有可读取的照片",
                            fontFamily = AlbumSerif, fontSize = 18.sp)
                        Spacer(Modifier.height(14.dp))
                        if (access == PhotoAccess.None) {
                            OutlinedButton(settings) { Text("应用权限设置") }
                            TextButton({ resumed++ }) { Text("重新读取") }
                        } else {
                            OutlinedButton({ resumed++ }) { Text("重新读取") }
                            TextButton(settings) { Text("应用权限设置") }
                        }
                    }
                    else -> key(folder, reload, resumed) {
                        LazyVerticalGrid(GridCells.Adaptive(96.dp), Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            contentPadding = PaddingValues(bottom = 14.dp)) {
                            items(visible, key = { it.id }) { PhotoSquare(it, select) }
                        }
                    }
                }
            }
        }
        if (choosing && albums.isNotEmpty()) {
            AlertDialog(onDismissRequest = { choosing = false },
                title = { Text("选择相册", fontFamily = AlbumSerif) },
                text = {
                    LazyColumn {
                        item {
                            DropdownMenuItem(text = { Text(if (access == PhotoAccess.Selected) "已授权照片" else "全部照片") },
                                onClick = { album = null; choosing = false })
                        }
                        items(albums.keys.toList()) { entry ->
                            val title = if (repeated[entry.name] == 1) entry.name else {
                                val volume = if (entry.volume == "external_primary") "内部存储" else entry.volume
                                "$volume · ${entry.path.trimEnd('/')}"
                            }
                            DropdownMenuItem(text = { Text(title) }, trailingIcon = { Text("${albums[entry]} 张") },
                                onClick = { album = entry.key; choosing = false })
                        }
                    }
                }, confirmButton = { TextButton({ choosing = false }) { Text("取消") } })
        }
    }
}
