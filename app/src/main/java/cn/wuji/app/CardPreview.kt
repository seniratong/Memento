package cn.wuji.app

import android.content.ClipData
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.provider.MediaStore
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import kotlinx.coroutines.*
import java.io.File

private fun saveCard(resolver: ContentResolver, bitmap: Bitmap) {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "Memento-${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Memento")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val uri = checkNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
    try {
        checkNotNull(resolver.openOutputStream(uri)).use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        check(resolver.update(uri, values, null, null) > 0)
    } catch (e: Exception) {
        resolver.delete(uri, null, null)
        throw e
    }
}

private fun shareRequest(context: Context, bitmap: Bitmap): Intent {
    val directory = File(context.cacheDir, "cards").apply { mkdirs() }
    val cutoff = System.currentTimeMillis() - 86_400_000
    directory.listFiles()?.filter {
        it.isFile && it.name.startsWith("Memento-") && it.extension == "png" && it.lastModified() < cutoff
    }?.forEach { it.delete() }
    val file = File.createTempFile("Memento-", ".png", directory)
    file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.itemphoto", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newUri(context.contentResolver, "收藏卡", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(send, "分享收藏卡")
}

@Composable
internal fun CardPreview(item: Item, today: Long, model: Museum, close: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var film by rememberSaveable { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    // A changed key invalidates the previous bitmap before either export button can run.
    var card by remember(item, today, film) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item, today, film) {
        try {
            card = withContext(Dispatchers.Default) { renderCard(item, today, film, context) }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            model.notifyUser("暂时无法生成收藏卡")
            close()
        }
    }

    fun export(share: Boolean) {
        val image = card ?: return
        if (working) return
        working = true
        scope.launch {
            try {
                if (share) {
                    val chooser = withContext(Dispatchers.IO) { shareRequest(context, image) }
                    context.startActivity(chooser)
                } else {
                    withContext(Dispatchers.IO) { saveCard(context.contentResolver, image) }
                    model.notifyUser("收藏卡已保存到相册")
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                model.notifyUser(if (share) "暂时无法分享，请保存后重试" else "保存失败，请检查存储空间")
            } finally {
                working = false
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!working) close() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val wide = windowDp.width > 550.dp && windowDp.height < 580.dp
        val image = card
        @Composable fun Preview(modifier: Modifier) {
            Box(modifier, contentAlignment = Alignment.Center) {
                if (image == null) CircularProgressIndicator()
                else Image(image.asImageBitmap(), "收藏卡预览",
                    Modifier.aspectRatio(.75f).shadow(5.dp, RoundedCornerShape(2.dp)))
            }
        }
        @Composable fun Header() {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("收藏卡", Modifier.weight(1f), fontFamily = AlbumSerif,
                    fontWeight = FontWeight.Bold, fontSize = 21.sp)
                IconButton(close, enabled = !working) { Icon(Icons.Outlined.Close, "关闭收藏卡") }
            }
        }
        @Composable fun Options(modifier: Modifier) {
            Column(modifier.verticalScroll(rememberScrollState())) {
                if (wide) Header()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("拍立得", "胶片").forEachIndexed { index, label ->
                        FilterChip(selected = film == (index == 1), enabled = !working,
                            onClick = { film = index == 1 }, shape = RoundedCornerShape(4.dp),
                            label = { Text(label, fontFamily = AlbumSerif) })
                    }
                }
                Text("不含价格、位置、备注和足迹", fontSize = 13.sp, lineHeight = 19.sp, color = quiet)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ export(true) }, enabled = image != null && !working,
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)) {
                        Icon(Icons.Outlined.Share, null, Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("分享")
                    }
                    Button({ export(false) }, Modifier.weight(1f), enabled = image != null && !working,
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Text(if (working) "处理中…" else "保存到相册")
                    }
                }
            }
        }
        Surface(
            Modifier.safeDrawingPadding().padding(12.dp).widthIn(max = if (wide) 680.dp else 410.dp)
                .fillMaxWidth().heightIn(max = 750.dp),
            color = paper, shape = RoundedCornerShape(10.dp)
        ) {
            if (wide) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Preview(Modifier.weight(.85f).fillMaxHeight())
                    Spacer(Modifier.width(18.dp))
                    Options(Modifier.weight(1f))
                }
            } else {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Header()
                    Preview(Modifier.weight(1f).fillMaxWidth()
                        .background(palette.surfaceContainer, RoundedCornerShape(6.dp)).padding(10.dp))
                    Spacer(Modifier.height(8.dp))
                    Options(Modifier.fillMaxWidth().heightIn(max = windowDp.height * .5f))
                }
            }
        }
    }
}
