package cn.wuji.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

@Composable
internal fun MoveDialog(
    model: Museum, pieces: List<Item>, allowRemoval: Boolean = false,
    close: () -> Unit, submit: (String) -> Unit
) {
    val original = remember(pieces) { pieces.map { it.place }.distinct().singleOrNull() }
    var location by rememberSaveable { mutableStateOf(if (allowRemoval) original.orEmpty() else "") }
    val places = remember(model.items, original) {
        model.items.filterNot { it.archived }.locations().map { it.key.trim() }
            .filter { it.isNotEmpty() && it != original }.distinct()
    }
    val destination = location.trim()
    val tooLong = destination.length > 120
    val unchanged = destination == original
    val allowed = !tooLong && !unchanged && (allowRemoval || destination.isNotBlank())
    val dismiss = { if (!model.busy) close() }
    AlertDialog(
        onDismissRequest = dismiss, containerColor = paper, shape = RoundedCornerShape(6.dp),
        title = {
            Text(when {
                !allowRemoval -> "移动 ${pieces.size} 件藏品"
                original.isNullOrBlank() -> "设置存放位置"
                else -> "移动物品"
            }, fontFamily = AlbumSerif, fontWeight = FontWeight.Bold)
        },
        text = {
            val focus = LocalFocusManager.current
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (!original.isNullOrBlank()) Text("原位置 · $original", Modifier.padding(bottom = 10.dp),
                    color = quiet, maxLines = 2, overflow = TextOverflow.Ellipsis)
                OutlinedTextField(location, { location = it }, Modifier.fillMaxWidth(),
                    enabled = !model.busy, singleLine = true, isError = tooLong,
                    label = { Text("新位置") }, placeholder = { Text("例如，书桌左侧抽屉") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    trailingIcon = {
                        if (location.isNotEmpty()) IconButton({ location = "" }, enabled = !model.busy) {
                            Icon(Icons.Outlined.Close, "清空位置")
                        }
                    })
                if (places.isNotEmpty()) LazyRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(places, key = { it }) { option ->
                        FilterChip(destination == option, { location = option; focus.clearFocus() },
                            enabled = !model.busy, label = {
                                Text(option, Modifier.widthIn(max = 165.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            })
                    }
                }
                Text(when {
                    tooLong -> "位置最多 120 个字"
                    unchanged && destination.isNotEmpty() -> if (allowRemoval) "物品当前已在这个位置" else "所选藏品已在这里"
                    allowRemoval && destination.isEmpty() && !original.isNullOrBlank() -> "保存后，这件物品将显示在「未设置位置」中"
                    else -> "位置变更会自动记入足迹"
                }, Modifier.padding(top = 12.dp), fontSize = 13.sp, color = if (tooLong) palette.error else quiet)
            }
        },
        confirmButton = {
            TextButton({ submit(destination) }, enabled = allowed && !model.busy) {
                Text(when {
                    !allowRemoval -> "确认移动"
                    destination.isEmpty() -> "移除位置"
                    else -> "保存位置"
                })
            }
        },
        dismissButton = { TextButton(dismiss, enabled = !model.busy) { Text("取消") } }
    )
}
