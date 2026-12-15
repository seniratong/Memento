package cn.wuji.app

import android.Manifest.permission.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.core.content.ContextCompat

internal enum class PhotoAccess { None, Selected, All }

// The injected API level is Build.VERSION.SDK_INT in production. Constants are inlined
// strings and the version branches are covered by PhotoAccessTest down to API 29.
@android.annotation.SuppressLint("InlinedApi")
internal fun photoPermissions(api: Int) = when {
    api >= 34 -> listOf(READ_MEDIA_IMAGES, READ_MEDIA_VISUAL_USER_SELECTED)
    api >= 33 -> listOf(READ_MEDIA_IMAGES)
    else -> listOf(READ_EXTERNAL_STORAGE)
}

internal fun photoAccess(api: Int, granted: (String) -> Boolean): PhotoAccess {
    val permissions = photoPermissions(api)
    return when {
        granted(permissions.first()) -> PhotoAccess.All
        permissions.getOrNull(1)?.let(granted) == true -> PhotoAccess.Selected
        else -> PhotoAccess.None
    }
}

private fun Context.allowed(name: String) =
    ContextCompat.checkSelfPermission(this, name) == PackageManager.PERMISSION_GRANTED

internal fun Context.currentPhotoAccess() = photoAccess(Build.VERSION.SDK_INT, ::allowed)

internal data class PhotoActions(val camera: () -> Unit, val gallery: () -> Unit, val system: () -> Unit)
private enum class AccessPrompt { Camera, Gallery, CameraDenied, GalleryDenied }

@Composable
internal fun rememberPhotoActions(capture: () -> Unit, select: (Uri) -> Unit): PhotoActions {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val focus = LocalFocusManager.current
    var prompt by rememberSaveable { mutableStateOf<AccessPrompt?>(null) }
    var browsing by rememberSaveable { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }

    fun receive(uri: Uri?) {
        if (uri == null) return
        if (uri.scheme == "content") {
            browsing = false
            select(uri)
        } else Toast.makeText(context, "无法访问这张照片，请重新选择", Toast.LENGTH_SHORT).show()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia(), ::receive)
    val system = {
        focus.clearFocus()
        try {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: Exception) {
            Toast.makeText(context, "系统选图暂不可用，请尝试本地相册", Toast.LENGTH_SHORT).show()
        }
    }
    val cameraRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && context.allowed(CAMERA)) capture() else prompt = AccessPrompt.CameraDenied
    }
    val galleryRequest = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (context.currentPhotoAccess() != PhotoAccess.None) {
            reload++
            browsing = true
        } else {
            browsing = false
            prompt = AccessPrompt.GalleryDenied
        }
    }
    fun askGallery() = galleryRequest.launch(photoPermissions(Build.VERSION.SDK_INT).toTypedArray())
    fun openSettings() {
        try {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)))
        } catch (_: Exception) {
            Toast.makeText(context, "请打开手机设置，进入物迹的应用权限", Toast.LENGTH_LONG).show()
        }
    }
    if (browsing) {
        LocalPhotos(reload, close = { browsing = false }, select = ::receive,
            reselect = ::askGallery, system = system, settings = ::openSettings)
    }
    prompt?.let { reason ->
        val camera = reason == AccessPrompt.Camera || reason == AccessPrompt.CameraDenied
        val denied = reason == AccessPrompt.CameraDenied || reason == AccessPrompt.GalleryDenied
        val name = if (camera) "相机" else "照片"
        AlertDialog(onDismissRequest = { prompt = null },
            title = { Text(if (denied) "未获得${name}权限" else "允许访问${name}？", fontFamily = AlbumSerif) },
            text = {
                Text(when {
                    denied -> "可以在手机的应用权限中为物迹开启${name}访问，也可以用系统选图，或只填名称保存。"
                    camera -> "物迹需要相机权限来拍摄物品。照片只保存到本机。"
                    else -> "允许后可以在物迹中按相册浏览本地照片。也可以用系统选图，只分享一张照片。"
                })
            },
            confirmButton = { TextButton({
                prompt = null
                if (denied) openSettings() else if (camera) cameraRequest.launch(CAMERA) else askGallery()
            }) { Text(if (denied) "应用设置" else "继续") } },
            dismissButton = {
                Row {
                    TextButton({ prompt = null }) { Text("取消") }
                    TextButton({ prompt = null; system() }) { Text("系统选图") }
                }
            }
        )
    }
    return PhotoActions(camera = {
        focus.clearFocus()
        when {
            context.allowed(CAMERA) -> capture()
            activity?.shouldShowRequestPermissionRationale(CAMERA) == true -> prompt = AccessPrompt.Camera
            else -> cameraRequest.launch(CAMERA)
        }
    }, gallery = {
        focus.clearFocus()
        when {
            context.currentPhotoAccess() != PhotoAccess.None -> browsing = true
            activity?.shouldShowRequestPermissionRationale(photoPermissions(Build.VERSION.SDK_INT).first()) == true ->
                prompt = AccessPrompt.Gallery
            else -> askGallery()
        }
    }, system = system)
}
