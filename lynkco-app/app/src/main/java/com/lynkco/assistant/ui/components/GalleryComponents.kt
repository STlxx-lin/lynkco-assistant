package com.lynkco.assistant.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lynkco.assistant.ui.theme.GalleryCardPadding
import com.lynkco.assistant.ui.theme.GalleryColors
import com.lynkco.assistant.ui.theme.GalleryContentMaxWidth
import com.lynkco.assistant.ui.theme.GallerySpacing
import com.lynkco.assistant.ui.theme.GalleryType
import com.lynkco.assistant.ui.theme.RamsEasing
import com.lynkco.assistant.ui.theme.rememberGalleryHorizontalPadding
import com.lynkco.assistant.ui.theme.tnum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

internal object NetworkImageLoader {
    private val cache = ConcurrentHashMap<String, Bitmap>()
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun load(url: String): Bitmap? {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return null
        cache[trimmed]?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder().url(trimmed).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val bytes = resp.body?.bytes() ?: return@use null
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.also { bmp ->
                        cache[trimmed] = bmp
                    }
                }
            }.getOrNull()
        }
    }
}

@Composable
fun BrandMark(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(GalleryColors.Accent),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "L",
            color = GalleryColors.OnAccent,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.5f).sp,
            letterSpacing = (-0.5).sp,
        )
    }
}

@Composable
fun UserAvatar(
    avatarUrl: String,
    displayName: String,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    var bitmap by remember(avatarUrl) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(avatarUrl) {
        bitmap = NetworkImageLoader.load(avatarUrl)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(GalleryColors.Surface)
            .border(1.dp, GalleryColors.Border, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size),
            )
        } else {
            val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "L"
            Text(
                text = initial,
                color = GalleryColors.Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun GallerySurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = GalleryColors.Surface,
        border = BorderStroke(1.dp, GalleryColors.Border),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Column(content = content)
    }
}

@Composable
fun GalleryHairline(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = GalleryColors.Border,
    )
}

@Composable
fun GallerySectionHeader(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = GallerySpacing.s12),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = GalleryType.titleS,
            color = GalleryColors.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = GalleryType.bodyS.tnum(),
                color = GalleryColors.InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = GallerySpacing.s8),
            )
        }
    }
}

enum class PillTone {
    NEUTRAL,
    ACCENT,
    OK,
}

@Composable
fun GalleryPill(
    text: String,
    tone: PillTone = PillTone.NEUTRAL,
    modifier: Modifier = Modifier,
) {
    val bg = when (tone) {
        PillTone.ACCENT -> GalleryColors.AccentTint
        PillTone.OK, PillTone.NEUTRAL -> GalleryColors.Surface
    }
    val borderColor = when (tone) {
        PillTone.ACCENT -> Color.Transparent
        PillTone.OK, PillTone.NEUTRAL -> GalleryColors.Border
    }
    val textColor = when (tone) {
        PillTone.ACCENT -> GalleryColors.Accent
        PillTone.OK -> GalleryColors.Ink
        PillTone.NEUTRAL -> GalleryColors.InkSecondary
    }
    val dotColor = when (tone) {
        PillTone.ACCENT -> GalleryColors.Accent
        PillTone.OK -> GalleryColors.Ok
        PillTone.NEUTRAL -> GalleryColors.InkSecondary
    }

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .then(
                if (borderColor != Color.Transparent) Modifier.border(1.dp, borderColor, CircleShape)
                else Modifier,
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = text,
            style = GalleryType.labelM,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
        )
    }
}

enum class ButtonVariant {
    ACCENT,
    INK,
    SURFACE,
    DANGER,
}

@Composable
fun GalleryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.ACCENT,
    enabled: Boolean = true,
    loading: Boolean = false,
    compact: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !loading) 0.98f else 1f,
        animationSpec = tween(durationMillis = 160, easing = RamsEasing),
        label = "btnScale",
    )

    val containerColor = when (variant) {
        ButtonVariant.ACCENT -> if (pressed) GalleryColors.AccentPressed else GalleryColors.Accent
        ButtonVariant.INK -> if (pressed) GalleryColors.InkPressed else GalleryColors.Ink
        ButtonVariant.SURFACE -> if (pressed) GalleryColors.SurfacePressed else GalleryColors.Surface
        ButtonVariant.DANGER -> if (pressed) GalleryColors.DangerTint else GalleryColors.Surface
    }
    val contentColor = when (variant) {
        ButtonVariant.ACCENT -> GalleryColors.OnAccent
        ButtonVariant.INK -> GalleryColors.OnInk
        ButtonVariant.SURFACE -> GalleryColors.Ink
        ButtonVariant.DANGER -> GalleryColors.Danger
    }
    val border = when (variant) {
        ButtonVariant.SURFACE -> BorderStroke(1.dp, GalleryColors.Border)
        ButtonVariant.DANGER -> BorderStroke(1.dp, GalleryColors.DangerBorder)
        else -> null
    }
    val shape = RoundedCornerShape(if (compact) 11.dp else 14.dp)
    val height = if (compact) 48.dp else 50.dp

    Box(
        modifier = modifier
            .scale(scale)
            .alpha(if (enabled) 1f else 0.42f)
            .defaultMinSize(minHeight = height)
            .clip(shape)
            .background(containerColor)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = if (compact) 14.dp else 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = contentColor,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Text(
                text = text,
                style = if (compact) GalleryType.labelL else GalleryType.titleS,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
            )
        }
    }
}

@Composable
fun GalleryIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = GalleryColors.Ink,
    iconSize: Dp = 20.dp,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = tween(durationMillis = 160, easing = RamsEasing),
        label = "icoScale",
    )
    val bg by animateColorAsState(
        targetValue = if (pressed && enabled) GalleryColors.SurfacePressed else Color.Transparent,
        animationSpec = tween(durationMillis = 160, easing = RamsEasing),
        label = "icoBg",
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .scale(scale)
            .alpha(if (enabled) 1f else 0.36f)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun GallerySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) GalleryColors.Accent else GalleryColors.Track,
        animationSpec = tween(durationMillis = 220, easing = RamsEasing),
        label = "swTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(durationMillis = 240, easing = RamsEasing),
        label = "swThumb",
    )
    Box(
        modifier = modifier
            .size(width = 48.dp, height = 28.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(CircleShape)
            .background(trackColor)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .clip(CircleShape)
                .background(GalleryColors.Thumb),
        )
    }
}

/** 统一的敏感字段显隐切换（48dp 触控区 + Role.Button + 状态化 contentDescription）。 */
@Composable
fun GalleryVisibilityToggle(
    visible: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = if (visible) "隐藏内容" else "显示内容",
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClickLabel = contentDescription, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            contentDescription = contentDescription,
            tint = GalleryColors.InkSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
fun GallerySegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup()
            .clip(RoundedCornerShape(13.dp))
            .background(GalleryColors.Surface)
            .border(1.dp, GalleryColors.Border, RoundedCornerShape(13.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val bg by animateColorAsState(
                targetValue = if (selected) GalleryColors.Background else Color.Transparent,
                animationSpec = tween(durationMillis = 220, easing = RamsEasing),
                label = "segBg",
            )
            val txtColor by animateColorAsState(
                targetValue = if (selected) GalleryColors.Ink else GalleryColors.InkSecondary,
                animationSpec = tween(durationMillis = 220, easing = RamsEasing),
                label = "segTxt",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(bg)
                    .then(
                        if (selected) Modifier.border(1.dp, GalleryColors.Border, RoundedCornerShape(9.dp))
                        else Modifier,
                    )
                    .selectable(
                        selected = selected,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(idx) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                AutoSizeText(
                    text = label,
                    style = GalleryType.labelL.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = txtColor,
                    minFontSize = 11.sp,
                )
            }
        }
    }
}

@Composable
fun GalleryTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    monospace: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val hasError = !errorText.isNullOrBlank()

    val bgColor by animateColorAsState(
        targetValue = if (focused || hasError) GalleryColors.Background else GalleryColors.Surface,
        animationSpec = tween(durationMillis = 180, easing = RamsEasing),
        label = "fieldBg",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            hasError -> GalleryColors.Danger
            focused -> GalleryColors.Ink
            else -> GalleryColors.Border
        },
        animationSpec = tween(durationMillis = 180, easing = RamsEasing),
        label = "fieldBorder",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = GalleryType.bodyS.copy(fontWeight = FontWeight.Medium),
                color = GalleryColors.InkSecondary,
                modifier = Modifier.padding(bottom = GallerySpacing.s8),
            )
        }
        val shape = RoundedCornerShape(13.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = if (singleLine) 50.dp else 86.dp)
                .clip(shape)
                .background(bgColor)
                .border(1.dp, borderColor, shape)
                .padding(
                    start = 16.dp,
                    end = if (trailing != null) 8.dp else 16.dp,
                    top = if (singleLine) 0.dp else 13.dp,
                    bottom = if (singleLine) 0.dp else 13.dp,
                ),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = (if (monospace) GalleryType.bodyS else GalleryType.bodyL).copy(
                            fontFamily = if (monospace) FontFamily.Monospace else FontFamily.SansSerif,
                        ),
                        color = GalleryColors.InkTertiary,
                        maxLines = if (singleLine) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = singleLine,
                    minLines = minLines,
                    maxLines = maxLines,
                    keyboardOptions = keyboardOptions,
                    visualTransformation = visualTransformation,
                    interactionSource = interactionSource,
                    cursorBrush = SolidColor(GalleryColors.Accent),
                    textStyle = (if (monospace) GalleryType.bodyM else GalleryType.bodyL).copy(
                        color = GalleryColors.Ink,
                        fontFamily = if (monospace) FontFamily.Monospace else FontFamily.SansSerif,
                        fontFeatureSettings = "tnum",
                    ),
                )
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(6.dp))
                trailing()
            }
        }
        if (hasError) {
            Text(
                text = errorText.orEmpty(),
                style = GalleryType.labelM,
                color = GalleryColors.Danger,
                modifier = Modifier.padding(top = GallerySpacing.s6),
            )
        }
    }
}

@Composable
fun GalleryInlineAlert(
    message: String,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(GalleryColors.DangerTint)
            .padding(start = 14.dp, end = if (onDismiss != null || onAction != null) 6.dp else 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = message,
            style = GalleryType.bodyS,
            color = GalleryColors.Danger,
            modifier = Modifier.weight(1f),
        )
        if (onAction != null && !actionLabel.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onAction),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionLabel,
                    style = GalleryType.labelM.copy(fontWeight = FontWeight.SemiBold),
                    color = GalleryColors.Danger,
                )
            }
        }
        if (onDismiss != null) {
            GalleryIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "关闭提示",
                onClick = onDismiss,
                tint = GalleryColors.Danger,
                iconSize = 16.dp,
            )
        }
    }
}

@Composable
fun GalleryToastHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val horizontalPadding = rememberGalleryHorizontalPadding()
    SnackbarHost(
        hostState = hostState,
        modifier = modifier,
    ) { data ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(GalleryColors.Ink)
                    .padding(horizontal = 18.dp, vertical = GallerySpacing.s12),
            ) {
                Text(
                    text = data.visuals.message,
                    style = GalleryType.bodyS.copy(fontWeight = FontWeight.Medium),
                    color = GalleryColors.OnInk,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    cancelText: String = "取消",
    confirmEnabled: Boolean = true,
    confirmDanger: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val horizontalPadding = rememberGalleryHorizontalPadding()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GalleryColors.Background,
        contentColor = GalleryColors.Ink,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = GallerySpacing.s12, bottom = GallerySpacing.s6)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(GalleryColors.Handle),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = GalleryContentMaxWidth)
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding)
                .padding(bottom = GallerySpacing.s24),
            verticalArrangement = Arrangement.spacedBy(GallerySpacing.s16),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = GalleryType.titleL,
                    color = GalleryColors.Ink,
                )
                GalleryIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "关闭",
                    onClick = onDismiss,
                    iconSize = 18.dp,
                )
            }
            content()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = GallerySpacing.s4),
                horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s12),
            ) {
                GalleryButton(
                    text = cancelText,
                    onClick = onDismiss,
                    variant = ButtonVariant.SURFACE,
                    modifier = Modifier.weight(1f),
                )
                GalleryButton(
                    text = confirmText,
                    onClick = onConfirm,
                    variant = if (confirmDanger) ButtonVariant.DANGER else ButtonVariant.ACCENT,
                    enabled = confirmEnabled,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** 通用网络图片：复用 OkHttp + BitmapFactory + 内存缓存，无新依赖。 */
@Composable
fun NetworkImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallback: @Composable () -> Unit = {},
) {
    var bitmap by remember(url) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(url) {
        bitmap = NetworkImageLoader.load(url)
    }
    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        fallback()
    }
}
