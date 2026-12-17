package cn.wuji.app

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import android.graphics.Color as AndroidColor

private val swatches = listOf(
    "全部颜色" to null, "红" to 0xffb65543, "橙" to 0xffc98543,
    "黄" to 0xffc3a34f, "绿" to 0xff78916a, "青" to 0xff668f8a,
    "蓝" to 0xff697e9f, "紫" to 0xff947c9c, "粉" to 0xffc68e96,
    "浅色" to 0xffded2bb, "深色" to 0xff40362f
)

internal fun photoColorGroup(item: Item): String? {
    if (item.photo == null || item.accent == null) return null
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(item.accent, hsv)
    if (hsv[2] < .28f) return "深色"
    if (hsv[1] < .20f) return if (hsv[2] >= .70f) "浅色" else "深色"
    return when (hsv[0]) {
        in 0f..<15f, in 345f..360f -> "红"
        in 15f..<40f -> "橙"
        in 40f..<70f -> "黄"
        in 70f..<160f -> "绿"
        in 160f..<195f -> "青"
        in 195f..<260f -> "蓝"
        in 260f..<315f -> "紫"
        else -> "粉"
    }
}

@Composable
internal fun ColorFilterStrip(selected: String, change: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        swatches.forEach { (label, color) ->
            FilterChip(selected == label, { change(label) },
                label = { Text(label) },
                leadingIcon = if (color == null) null else ({
                    Spacer(Modifier.size(13.dp).background(Color(color), CircleShape))
                }))
        }
    }
}
