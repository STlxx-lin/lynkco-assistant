package com.lynkco.assistant.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * 单行自适应字号文本：按可用宽度从 [style] 的字号逐级下调到 [minFontSize]，
 * 仍然放不下时才截断。用于资产四宫格、车辆大字指标这类「数字可能很长、又必须单行」的位置，
 * 避免系统字体放大或窄屏时直接被裁掉。
 */
@Composable
fun AutoSizeText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    minFontSize: TextUnit = 16.sp,
    maxLines: Int = 1,
) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = modifier) {
        val availableWidthPx = constraints.maxWidth
        val resolvedStyle = remember(text, style, availableWidthPx, minFontSize) {
            resolveFittingStyle(
                measurer = measurer,
                text = text,
                style = style,
                availableWidthPx = availableWidthPx,
                minSizeSp = minFontSize.value,
            )
        }
        Text(
            text = text,
            style = resolvedStyle,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun resolveFittingStyle(
    measurer: TextMeasurer,
    text: String,
    style: TextStyle,
    availableWidthPx: Int,
    minSizeSp: Float,
): TextStyle {
    if (text.isBlank() || availableWidthPx <= 0 || availableWidthPx == Constraints.Infinity) return style
    val baseSize = style.fontSize.value
    if (baseSize <= minSizeSp) return style

    var size = baseSize
    while (size > minSizeSp) {
        val candidate = style.copy(fontSize = size.sp)
        val measuredWidth = runCatching {
            measurer.measure(
                text = AnnotatedString(text),
                style = candidate,
                softWrap = false,
                maxLines = 1,
            ).size.width
        }.getOrDefault(0)
        if (measuredWidth in 1..availableWidthPx) return candidate
        size -= 1f
    }
    return style.copy(fontSize = minSizeSp.sp)
}
