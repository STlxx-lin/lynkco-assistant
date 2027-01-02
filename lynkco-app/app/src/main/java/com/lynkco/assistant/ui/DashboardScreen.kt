package com.lynkco.assistant.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lynkco.assistant.data.AccountTaskItem
import com.lynkco.assistant.data.CouponCenterItem
import com.lynkco.assistant.data.DashboardData
import com.lynkco.assistant.data.GeetestResult
import com.lynkco.assistant.data.LynkCoSession
import com.lynkco.assistant.data.PowertrainKind
import com.lynkco.assistant.data.SignAttemptLog
import com.lynkco.assistant.data.VehicleInfo
import com.lynkco.assistant.data.VehicleStatus
import com.lynkco.assistant.data.cleanMetricValue
import com.lynkco.assistant.data.formatMetricPercent
import com.lynkco.assistant.data.formatMetricWithUnit
import com.lynkco.assistant.data.fuelOrCombinedRangeKm
import com.lynkco.assistant.data.isInChinaBounds
import com.lynkco.assistant.data.resolvePowertrainKind
import com.lynkco.assistant.data.resolveVehicleGeoPoint
import com.lynkco.assistant.ui.components.AutoSizeText
import com.lynkco.assistant.ui.components.ButtonVariant
import com.lynkco.assistant.ui.components.GalleryBottomSheet
import com.lynkco.assistant.ui.components.GalleryButton
import com.lynkco.assistant.ui.components.GalleryHairline
import com.lynkco.assistant.ui.components.GalleryIconButton
import com.lynkco.assistant.ui.components.GalleryInlineAlert
import com.lynkco.assistant.ui.components.NetworkImage
import com.lynkco.assistant.ui.components.GalleryPill
import com.lynkco.assistant.ui.components.GallerySectionHeader
import com.lynkco.assistant.ui.components.GallerySurface
import com.lynkco.assistant.ui.components.GalleryTextField
import com.lynkco.assistant.ui.components.GalleryToastHost
import com.lynkco.assistant.ui.components.PillTone
import com.lynkco.assistant.ui.components.UserAvatar
import com.lynkco.assistant.ui.theme.GalleryCardPadding
import com.lynkco.assistant.ui.theme.GalleryColors
import com.lynkco.assistant.ui.theme.GalleryContentMaxWidth
import com.lynkco.assistant.ui.theme.GalleryMinTouchTarget
import com.lynkco.assistant.ui.theme.GallerySectionGap
import com.lynkco.assistant.ui.theme.GallerySpacing
import com.lynkco.assistant.ui.theme.GalleryType
import com.lynkco.assistant.ui.theme.RamsEasing
import com.lynkco.assistant.ui.theme.rememberGalleryHorizontalPadding
import com.lynkco.assistant.ui.theme.tnum
import java.time.DayOfWeek
import java.time.Instant
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

private enum class DashboardTab(val label: String, val icon: ImageVector) {
    TODAY("今日", Icons.Rounded.CheckCircleOutline),
    VEHICLE("车况", Icons.Rounded.DirectionsCar),
    ASSETS("权益", Icons.Rounded.CreditCard),
    RECORDS("记录", Icons.Rounded.History),
}

/** 顶栏最小高度（大字号下可自然撑高，不再裁字）。 */
private val DashboardTopBarHeight = 60.dp

/** 底部 dock 药丸高度。 */
private val DashboardDockBarHeight = 56.dp

/** 底部 dock 上下内边距。 */
private val DashboardDockVerticalPadding = 10.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: MainUiState,
    onRefresh: () -> Unit,
    onSignNow: () -> Unit,
    onSupplementSign: (String) -> Unit,
    onShareTask: () -> Unit,
    onCommentTask: (String, String?) -> Unit,
    onPartnerClockIn: (String?, String) -> Unit,
    onScanCoupons: () -> Unit,
    onPullCoupons: () -> Unit,
    onGeetestSuccess: (GeetestResult) -> Unit,
    onGeetestError: (String) -> Unit,
    onDismissGeetest: () -> Unit,
    onDismissError: () -> Unit,
    onClearStatusBanner: () -> Unit,
    onOpenSettings: (SettingsSubpage?) -> Unit,
) {
    var selectedTab by rememberSaveable { mutableStateOf(DashboardTab.TODAY) }
    var showCommentSheet by remember { mutableStateOf(false) }
    var showPartnerSheet by remember { mutableStateOf(false) }
    var pendingSupplementDate by remember { mutableStateOf<String?>(null) }

    val todayScroll = rememberScrollState()
    val vehicleScroll = rememberScrollState()
    val assetsScroll = rememberScrollState()
    val recordsScroll = rememberScrollState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearStatusBanner()
        }
    }

    state.activeGeetestConfig?.let { cfg ->
        GeetestWebViewDialog(
            config = cfg,
            onSuccess = onGeetestSuccess,
            onError = onGeetestError,
            onDismiss = onDismissGeetest,
        )
    }

    if (showCommentSheet) {
        AutoCommentBottomSheet(
            customCommentLines = state.session.autoCommentLines,
            onSubmit = { text, artId ->
                showCommentSheet = false
                onCommentTask(text, artId.ifBlank { null })
            },
            onDismiss = { showCommentSheet = false },
        )
    }

    if (showPartnerSheet) {
        PartnerClockInBottomSheet(
            onSubmit = { hbId, text ->
                showPartnerSheet = false
                onPartnerClockIn(hbId.ifBlank { null }, text)
            },
            onDismiss = { showPartnerSheet = false },
        )
    }

    pendingSupplementDate?.let { dateStr ->
        val cards = state.dashboard?.continueInfo?.signCardNumber ?: 0
        val parsed = runCatching { LocalDate.parse(dateStr) }.getOrNull()
        val titleDate = if (parsed != null) "${parsed.monthValue} 月 ${parsed.dayOfMonth} 日" else dateStr
        GalleryBottomSheet(
            title = "补签 $titleDate",
            onDismiss = { pendingSupplementDate = null },
            confirmText = if (cards > 0) "确认补签" else "补签卡不足",
            confirmEnabled = cards > 0 && !state.isSigning,
            cancelText = if (cards > 0) "取消" else "知道了",
            onConfirm = {
                val target = dateStr
                pendingSupplementDate = null
                onSupplementSign(target)
            },
        ) {
            Text(
                text = if (cards > 0) {
                    "补签将消耗 1 张补签卡，当前可用 $cards 张。"
                } else {
                    "补签将消耗 1 张补签卡，当前可用 0 张，暂无法补签。"
                },
                style = MaterialTheme.typography.bodyMedium.tnum(),
                color = GalleryColors.InkSecondary,
            )
        }
    }

    val activeScroll = when (selectedTab) {
        DashboardTab.TODAY -> todayScroll
        DashboardTab.VEHICLE -> vehicleScroll
        DashboardTab.ASSETS -> assetsScroll
        DashboardTab.RECORDS -> recordsScroll
    }
    val topBarElevated = activeScroll.value > 4
    val horizontalPadding = rememberGalleryHorizontalPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GalleryColors.Background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = GalleryContentMaxWidth)
                .fillMaxSize(),
        ) {
            // Unified minimal topbar
            DashboardTopBar(
                state = state,
                showHairline = topBarElevated,
                onRefresh = onRefresh,
                onOpenSettings = { onOpenSettings(null) },
            )

            // Dismissible inline error alert
            state.errorMessage?.let { err ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = GallerySpacing.s8),
                ) {
                    GalleryInlineAlert(
                        message = err,
                        onDismiss = onDismissError,
                        actionLabel = "重试",
                        onAction = onRefresh,
                    )
                }
            }

            // Tab content area（支持下拉刷新；只刷新数据，不触发签到）
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (state.isLoading && state.dashboard == null && selectedTab != DashboardTab.RECORDS) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = GalleryColors.Accent,
                                modifier = Modifier.size(26.dp),
                            )
                            Text(
                                text = "正在同步账号与车况",
                                style = MaterialTheme.typography.bodySmall,
                                color = GalleryColors.InkSecondary,
                            )
                        }
                    }
                } else {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            fadeIn(tween(220, easing = RamsEasing)) togetherWith
                                fadeOut(tween(150, easing = RamsEasing))
                        },
                        label = "dashboardTab",
                    ) { tab ->
                        when (tab) {
                            DashboardTab.TODAY -> TodayTabContent(
                                state = state,
                                scrollState = todayScroll,
                                onRefresh = onRefresh,
                                onSignNow = onSignNow,
                                onShareTask = onShareTask,
                                onOpenCommentSheet = { showCommentSheet = true },
                                onOpenPartnerSheet = { showPartnerSheet = true },
                                onOpenTimerSettings = { onOpenSettings(SettingsSubpage.TIMER) },
                            )

                            DashboardTab.VEHICLE -> VehicleTabContent(
                                state = state,
                                scrollState = vehicleScroll,
                            )

                            DashboardTab.ASSETS -> AssetsTabContent(
                                state = state,
                                scrollState = assetsScroll,
                                onMissedDateClick = { pendingSupplementDate = it },
                                onScanCoupons = onScanCoupons,
                                onPullCoupons = onPullCoupons,
                            )

                            DashboardTab.RECORDS -> RecordsTabContent(
                                state = state,
                                scrollState = recordsScroll,
                                onOpenTimerSettings = { onOpenSettings(SettingsSubpage.TIMER) },
                                onOpenCloudSettings = { onOpenSettings(SettingsSubpage.CLOUD) },
                            )
                        }
                    }
                }
            }

            // Floating bottom dock resting on clean white safe floor
            DashboardBottomDock(
                selected = selectedTab,
                onSelect = { selectedTab = it },
            )
        }

        GalleryToastHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    bottom = DashboardDockBarHeight +
                        DashboardDockVerticalPadding * 2 +
                        GallerySpacing.s16,
                ),
        )
    }
}

@Composable
private fun DashboardTopBar(
    state: MainUiState,
    showHairline: Boolean,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val profile = state.dashboard?.profile
    val displayName = profile?.displayName?.ifBlank { "领克签到助手" } ?: "领克签到助手"
    val horizontalPadding = rememberGalleryHorizontalPadding()
    val meta = if (profile != null) {
        listOfNotNull(
            profile.levelName.takeIf { it.isNotBlank() },
            "能量体 ${profile.growth}",
        ).joinToString(" · ")
    } else {
        "领克签到助手"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(GalleryColors.Background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = DashboardTopBarHeight)
                .padding(start = horizontalPadding, end = GallerySpacing.s16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s12),
                modifier = Modifier.weight(1f),
            ) {
                UserAvatar(
                    avatarUrl = profile?.avatarUrl.orEmpty(),
                    displayName = displayName,
                    size = 36.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = GalleryType.titleS,
                        color = GalleryColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = meta,
                        style = GalleryType.labelM.tnum(),
                        color = GalleryColors.InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (state.isLoading || state.isRefreshing) {
                    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = GalleryColors.Accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    GalleryIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "刷新数据",
                        onClick = onRefresh,
                    )
                }
                GalleryIconButton(
                    icon = Icons.Rounded.Tune,
                    contentDescription = "设置与凭据",
                    onClick = onOpenSettings,
                )
            }
        }
        if (showHairline) {
            GalleryHairline()
        }
    }
}

@Composable
private fun DashboardBottomDock(
    selected: DashboardTab,
    onSelect: (DashboardTab) -> Unit,
) {
    val horizontalPadding = rememberGalleryHorizontalPadding()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(GalleryColors.DockBackground),
    ) {
        GalleryHairline()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    horizontal = horizontalPadding,
                    vertical = DashboardDockVerticalPadding,
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = DashboardDockBarHeight)
                    .clip(CircleShape)
                    .background(GalleryColors.Surface)
                    .border(1.dp, GalleryColors.Border, CircleShape)
                    .padding(GallerySpacing.s4),
                horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DashboardTab.entries.forEach { tab ->
                    val isSelected = tab == selected
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 0.94f else 1f,
                        animationSpec = tween(160, easing = RamsEasing),
                        label = "dockScale",
                    )
                    val bg by animateColorAsState(
                        targetValue = if (isSelected) GalleryColors.Background else Color.Transparent,
                        animationSpec = tween(220, easing = RamsEasing),
                        label = "dockBg",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) GalleryColors.Accent else GalleryColors.InkSecondary,
                        animationSpec = tween(220, easing = RamsEasing),
                        label = "dockColor",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = GalleryMinTouchTarget)
                            .scale(scale)
                            .clip(CircleShape)
                            .background(bg)
                            .then(
                                if (isSelected) Modifier.border(1.dp, GalleryColors.Border, CircleShape)
                                else Modifier,
                            )
                            .selectable(
                                selected = isSelected,
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelect(tab) },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = GalleryType.labelS.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/* ==================== TAB 1: TODAY ==================== */

@Composable
private fun TodayTabContent(
    state: MainUiState,
    scrollState: androidx.compose.foundation.ScrollState,
    onRefresh: () -> Unit,
    onSignNow: () -> Unit,
    onShareTask: () -> Unit,
    onOpenCommentSheet: () -> Unit,
    onOpenPartnerSheet: () -> Unit,
    onOpenTimerSettings: () -> Unit,
) {
    val dash = state.dashboard
    val today = rememberToday()
    val horizontalPadding = rememberGalleryHorizontalPadding()
    val dateLabel = remember(today) {
        "${today.monthValue} 月 ${today.dayOfMonth} 日 · 周${weekdayZh(today.dayOfWeek)}"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = horizontalPadding)
            .padding(top = GallerySpacing.s16, bottom = GallerySpacing.s24),
        verticalArrangement = Arrangement.spacedBy(GallerySpacing.s24),
    ) {
        if (dash != null) {
            val signed = dash.signToday.isSigned
            val monthSignedCount = remember(dash.monthCalendar, signed) {
                val base = dash.monthCalendar.values.count { it == 1 }
                if (signed && dash.monthCalendar[today.toString()] != 1) base + 1 else base
            }

            // Sculptural Focal Point — open directly on pure white
            Column(verticalArrangement = Arrangement.spacedBy(GallerySectionGap)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = dateLabel,
                        style = GalleryType.bodyS.copy(fontWeight = FontWeight.Medium).tnum(),
                        color = GalleryColors.InkSecondary,
                    )
                    GalleryPill(
                        text = if (signed) "今日已签到" else "今日未签到",
                        tone = if (signed) PillTone.OK else PillTone.ACCENT,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = dash.continueInfo.continueDays.toString(),
                                style = MaterialTheme.typography.displayLarge,
                                color = GalleryColors.Ink,
                            )
                            Text(
                                text = "天",
                                style = GalleryType.titleM,
                                color = GalleryColors.InkSecondary,
                                modifier = Modifier.padding(start = GallerySpacing.s4, bottom = GallerySpacing.s8),
                            )
                        }
                        Spacer(modifier = Modifier.height(GallerySpacing.s6))
                        Text(
                            text = "连续签到 · 补签卡 ${dash.continueInfo.signCardNumber} 张",
                            style = GalleryType.bodyS.tnum(),
                            color = GalleryColors.InkSecondary,
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.padding(bottom = GallerySpacing.s4),
                    ) {
                        Text(
                            text = "$monthSignedCount 天",
                            style = GalleryType.numM,
                            color = GalleryColors.Ink,
                        )
                        Text(
                            text = "本月已签",
                            style = GalleryType.bodyS,
                            color = GalleryColors.InkSecondary,
                        )
                    }
                }

                // 7-day rolling strip framed with crisp top & bottom hairlines
                WeekRollingStrip(
                    today = today,
                    monthCalendar = dash.monthCalendar,
                    signedToday = signed,
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    GalleryButton(
                        text = if (signed) "重新校验签到状态" else "立即签到",
                        onClick = onSignNow,
                        variant = if (signed) ButtonVariant.SURFACE else ButtonVariant.ACCENT,
                        loading = state.isSigning,
                        enabled = !state.isSigning,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val timerText = if (state.session.autoSignEnabled) {
                        "本地定时 %02d:%02d 已开启 ›".format(state.session.autoSignHour, state.session.autoSignMinute)
                    } else {
                        "本地定时已关闭 ›"
                    }
                    Text(
                        text = timerText,
                        style = MaterialTheme.typography.bodySmall.tnum(),
                        color = GalleryColors.InkSecondary,
                        modifier = Modifier
                            .defaultMinSize(minHeight = GalleryMinTouchTarget)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClickLabel = "打开定时策略",
                                onClick = onOpenTimerSettings,
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // Core Interactive Zone: 今日代办
            TodayTasksSection(
                dash = dash,
                session = state.session,
                isSigning = state.isSigning,
                isTaskRunning = state.isTaskRunning,
                onSignNow = onSignNow,
                onShareTask = onShareTask,
                onOpenCommentSheet = onOpenCommentSheet,
                onOpenPartnerSheet = onOpenPartnerSheet,
            )
        } else {
            GallerySurface {
                Column(
                    modifier = Modifier.padding(GallerySpacing.s24),
                    verticalArrangement = Arrangement.spacedBy(GallerySpacing.s8),
                ) {
                    Text("暂无签到数据", style = GalleryType.titleS, color = GalleryColors.Ink)
                    Text("点击刷新或下拉重新同步账号信息。", style = GalleryType.bodyS, color = GalleryColors.InkSecondary)
                    GalleryButton(
                        text = "立即刷新",
                        onClick = onRefresh,
                        variant = ButtonVariant.SURFACE,
                        compact = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekRollingStrip(
    today: LocalDate,
    monthCalendar: Map<String, Int>,
    signedToday: Boolean,
) {
    val days = remember(today) { (6L downTo 0L).map { today.minusDays(it) } }
    val earliestSigned = remember(today, monthCalendar, signedToday) {
        earliestSignedDate(monthCalendar, today, signedToday)
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        GalleryHairline()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            days.forEach { d ->
                val isToday = d == today
                val signed = if (isToday) signedToday else (monthCalendar[d.toString()] == 1)
                val missed = isMissedDate(d, today, monthCalendar, earliestSigned)
                val dotColor = when {
                    signed -> GalleryColors.Ok
                    isToday -> GalleryColors.Accent
                    missed -> GalleryColors.Danger
                    else -> GalleryColors.BorderStrong
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isToday) GalleryColors.Surface else Color.Transparent)
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = weekdayZh(d.dayOfWeek),
                        style = GalleryType.labelS,
                        color = GalleryColors.InkSecondary,
                    )
                    Text(
                        text = d.dayOfMonth.toString(),
                        style = GalleryType.bodyS.copy(
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        ).tnum(),
                        color = if (isToday && !signed) GalleryColors.Accent else GalleryColors.Ink,
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }
        }
        GalleryHairline()
    }
}

@Composable
private fun TodayTasksSection(
    dash: DashboardData,
    session: com.lynkco.assistant.data.LynkCoSession,
    isSigning: Boolean,
    isTaskRunning: Boolean,
    onSignNow: () -> Unit,
    onShareTask: () -> Unit,
    onOpenCommentSheet: () -> Unit,
    onOpenPartnerSheet: () -> Unit,
) {
    val dailyTasks = remember(dash.accountTasks) {
        dash.accountTasks.filter { it.catalogueName == "日常任务" }
    }
    val signTask = remember(dailyTasks) { dailyTasks.firstOrNull { it.taskName == "签到" } }
    val shareTask = remember(dailyTasks) { dailyTasks.firstOrNull { it.taskName.contains("分享") } }
    val commentTask = remember(dailyTasks) { dailyTasks.firstOrNull { it.taskName.contains("评论") } }
    val partnerTask = remember(dailyTasks) { dailyTasks.firstOrNull { it.taskName.contains("打卡领地") } }

    val coreIds = remember(signTask, shareTask, commentTask, partnerTask) {
        listOfNotNull(signTask?.taskId, shareTask?.taskId, commentTask?.taskId, partnerTask?.taskId).toSet()
    }
    val extraDailyTasks = remember(dailyTasks, coreIds) {
        dailyTasks.filter { it.taskId !in coreIds }
    }

    val todayStr = rememberToday().toString()
    val signDone = dash.signToday.isSigned || (signTask?.isDone == true)
    val shareDone = shareTask?.isDone == true
    val commentFeaturedDone = commentTask?.isDone == true
    val commentDone = commentFeaturedDone || session.lastAutoCommentDate == todayStr
    val partnerDone = partnerTask?.isDone == true
    val trackedStatuses = if (session.autoCommentEnabled) {
        listOf(signDone, shareDone, commentDone, partnerDone)
    } else {
        listOf(signDone, shareDone, partnerDone)
    }
    val pendingCount = trackedStatuses.count { !it }
    var expandExtras by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        GallerySectionHeader(
            title = "今日代办",
            trailing = if (pendingCount > 0) "$pendingCount 项待完成" else "今日已全部完成",
        )
        GallerySurface {
            TaskActionRow(
                title = "每日签到",
                meta = buildString {
                    append("连续 ${dash.continueInfo.continueDays} 天 · ")
                    append(if (signDone) "今日已完成" else "今日未完成")
                    signTask?.rewardText?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                },
                done = signDone,
                actionLabel = "签到",
                busy = isSigning,
                onAction = onSignNow,
            )
            GalleryHairline()
            TaskActionRow(
                title = "自动分享热爱",
                meta = listOfNotNull(
                    "浏览结算",
                    shareTask?.rewardText?.takeIf { it.isNotBlank() },
                ).joinToString(" · "),
                done = shareDone,
                actionLabel = "执行",
                busy = isTaskRunning,
                onAction = onShareTask,
            )
            GalleryHairline()
            TaskActionRow(
                title = "自动发表评论",
                meta = when {
                    commentFeaturedDone -> "评论已加精 · ${commentTask?.rewardText.orEmpty()}".trimEnd(' ', '·')
                    commentDone -> "今日已发评 · 官奖需被加精"
                    session.autoCommentEnabled -> "随机文章评论 · 自动已开启"
                    else -> "随机文章评论 · 手动触发（可在定时策略开启）"
                },
                done = commentDone,
                actionLabel = "发表",
                busy = isTaskRunning,
                onAction = onOpenCommentSheet,
            )
            GalleryHairline()
            TaskActionRow(
                title = "领地伙伴打卡",
                meta = listOfNotNull(
                    "到店评价打卡",
                    partnerTask?.rewardText?.takeIf { it.isNotBlank() } ?: "+2 能量体",
                ).joinToString(" · "),
                done = partnerDone,
                actionLabel = "打卡",
                busy = isTaskRunning,
                onAction = onOpenPartnerSheet,
            )
        }

        if (extraDailyTasks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { expandExtras = !expandExtras }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "其余日常任务（${extraDailyTasks.size}）",
                    style = MaterialTheme.typography.bodySmall.tnum(),
                    color = GalleryColors.InkSecondary,
                )
                Icon(
                    imageVector = if (expandExtras) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = GalleryColors.InkSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
            if (expandExtras) {
                Spacer(modifier = Modifier.height(6.dp))
                GallerySurface {
                    extraDailyTasks.forEachIndexed { idx, task ->
                        if (idx > 0) GalleryHairline()
                        ExtraTaskRow(task)
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskActionRow(
    title: String,
    meta: String,
    done: Boolean,
    actionLabel: String,
    busy: Boolean,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GalleryCardPadding, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s12),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = GalleryType.bodyL.copy(fontWeight = FontWeight.Medium),
                color = if (done) GalleryColors.InkSecondary else GalleryColors.Ink,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = meta,
                style = GalleryType.bodyS.tnum(),
                color = GalleryColors.InkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (done) {
            Text(
                text = "已完成",
                style = GalleryType.bodyS.copy(fontWeight = FontWeight.Medium),
                color = GalleryColors.InkSecondary,
            )
        } else {
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (pressed && !busy) 0.95f else 1f,
                animationSpec = tween(150, easing = RamsEasing),
                label = "rowActScale",
            )
            Box(
                modifier = Modifier
                    .scale(scale)
                    .clip(CircleShape)
                    .background(if (pressed) GalleryColors.SurfacePressed else GalleryColors.Background)
                    .border(1.dp, GalleryColors.Border, CircleShape)
                    .defaultMinSize(minHeight = GalleryMinTouchTarget)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = !busy,
                        role = Role.Button,
                        onClick = onAction,
                    )
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(
                    text = if (busy) "处理中" else actionLabel,
                    style = GalleryType.bodyS.copy(fontWeight = FontWeight.SemiBold),
                    color = if (busy) GalleryColors.InkSecondary else GalleryColors.Ink,
                )
            }
        }
    }
}

@Composable
private fun ExtraTaskRow(task: AccountTaskItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GalleryCardPadding, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s12),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.taskName,
                style = GalleryType.bodyM.copy(fontWeight = FontWeight.Medium),
                color = if (task.isDone) GalleryColors.InkSecondary else GalleryColors.Ink,
            )
            val detail = listOfNotNull(
                task.taskExplain.takeIf { it.isNotBlank() },
                task.rewardText.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (detail.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = GalleryColors.InkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = if (task.isDone) "已完成" else "待完成",
            style = MaterialTheme.typography.labelMedium,
            color = if (task.isDone) GalleryColors.InkSecondary else GalleryColors.Accent,
        )
    }
}

/* ==================== TAB 2: VEHICLE ==================== */

@Composable
private fun VehicleTabContent(
    state: MainUiState,
    scrollState: androidx.compose.foundation.ScrollState,
) {
    val dash = state.dashboard
    val horizontalPadding = rememberGalleryHorizontalPadding()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = horizontalPadding)
            .padding(top = GallerySpacing.s16, bottom = GallerySpacing.s24),
        verticalArrangement = Arrangement.spacedBy(GallerySpacing.s24),
    ) {
        if (dash != null && dash.vehicles.isNotEmpty()) {
            dash.vehicles.forEach { (veh, st) ->
                VehicleGalleryUnit(
                    veh = veh,
                    st = st,
                    session = state.session,
                    refreshedAt = dash?.refreshedAt.orEmpty(),
                )
            }
        } else if (!dash?.gricError.isNullOrBlank()) {
            GallerySurface {
                Column(
                    modifier = Modifier.padding(GallerySpacing.s24),
                    verticalArrangement = Arrangement.spacedBy(GallerySpacing.s8),
                ) {
                    Text("车况采集提示", style = GalleryType.titleM, color = GalleryColors.Ink)
                    Text(
                        text = dash?.gricError.orEmpty(),
                        style = GalleryType.bodyM,
                        color = GalleryColors.InkSecondary,
                    )
                }
            }
        } else {
            GallerySurface {
                Column(
                    modifier = Modifier.padding(GallerySpacing.s24),
                    verticalArrangement = Arrangement.spacedBy(GallerySpacing.s8),
                ) {
                    Text("暂无绑定车辆", style = GalleryType.titleS, color = GalleryColors.Ink)
                    Text(
                        text = "登录认证车主账号并刷新后，将在此展示实时车况与遥测数据。",
                        style = GalleryType.bodyS,
                        color = GalleryColors.InkSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun VehicleGalleryUnit(
    veh: VehicleInfo,
    st: VehicleStatus?,
    session: LynkCoSession,
    refreshedAt: String = "",
) {
    val context = LocalContext.current
    val title = veh.nickName.ifBlank { veh.modelName.ifBlank { veh.seriesName } }
    val subtitle = listOfNotNull(
        veh.seriesName.takeIf { it.isNotBlank() },
        veh.plateNo.takeIf { it.isNotBlank() },
    ).joinToString(" · ")

    Column(verticalArrangement = Arrangement.spacedBy(GallerySpacing.s24)) {
        // Sculptural pure-white gallery Vehicle Hero Surface
        GallerySurface {
            Column(
                modifier = Modifier.padding(GalleryCardPadding),
                verticalArrangement = Arrangement.spacedBy(GallerySectionGap),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = GalleryType.titleL,
                            color = GalleryColors.Ink,
                        )
                        if (subtitle.isNotBlank()) {
                            Spacer(modifier = Modifier.height(GallerySpacing.s4))
                            Text(
                                text = subtitle,
                                style = GalleryType.bodyS,
                                color = GalleryColors.InkSecondary,
                            )
                        }
                    }
                    if (st != null) {
                        GalleryPill(
                            text = if (st.doorLockAllClosed) "全车已落锁" else "存在未锁车门",
                            tone = if (st.doorLockAllClosed) PillTone.OK else PillTone.ACCENT,
                        )
                    }
                }

                if (veh.skuImg.isNotBlank()) {
                    NetworkImage(
                        url = veh.skuImg,
                        contentDescription = "${title}车辆图片",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        fallback = {},
                    )
                }

                if (st != null) {
                    val powertrain = resolvePowertrainKind(veh.engineType, st)
                    when (powertrain) {
                        PowertrainKind.HYBRID -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                RangeHeroBlock(
                                    label = "纯电续航",
                                    value = cleanMetricValue(st.electricDistanceToEmptyKm).ifEmpty { "—" },
                                    modifier = Modifier.weight(1f),
                                )
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier.padding(bottom = GallerySpacing.s4),
                                ) {
                                    Text("综合/燃油续航", style = GalleryType.labelM, color = GalleryColors.InkSecondary)
                                    Spacer(modifier = Modifier.height(GallerySpacing.s4))
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        AutoSizeText(
                                            text = fuelOrCombinedRangeKm(st),
                                            style = GalleryType.numL,
                                            color = GalleryColors.Ink,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        Text(
                                            text = "km",
                                            style = GalleryType.bodyS,
                                            color = GalleryColors.InkSecondary,
                                            modifier = Modifier.padding(start = GallerySpacing.s4, bottom = 2.dp),
                                        )
                                    }
                                }
                            }

                            EnergyLevelBar(
                                label = "动力电池电量",
                                rawPercent = st.stateOfChargePct,
                                lowHint = "电量偏低，建议及时充电",
                            )
                            EnergyLevelBar(
                                label = "燃油液位",
                                rawPercent = st.fuelLevelPct,
                                lowHint = "油量偏低，建议顺路补能",
                            )

                            if (cleanMetricValue(st.averPowerConsumption).isNotEmpty() ||
                                cleanMetricValue(st.aveFuelConsumption).isNotEmpty()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s12),
                                ) {
                                    if (cleanMetricValue(st.averPowerConsumption).isNotEmpty()) {
                                        SpecCell(
                                            label = "平均电耗",
                                            value = formatMetricWithUnit(st.averPowerConsumption, "kWh/100km"),
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (cleanMetricValue(st.aveFuelConsumption).isNotEmpty()) {
                                        SpecCell(
                                            label = "平均油耗",
                                            value = formatMetricWithUnit(st.aveFuelConsumption, "L/100km"),
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }

                        PowertrainKind.BEV -> {
                            RangeHeroBlock(
                                label = "纯电续航",
                                value = cleanMetricValue(st.electricDistanceToEmptyKm)
                                    .ifEmpty { cleanMetricValue(st.distanceToEmptyKm).ifEmpty { "—" } },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            EnergyLevelBar(
                                label = "动力电池电量",
                                rawPercent = st.stateOfChargePct,
                                lowHint = "电量偏低，建议及时充电",
                            )
                            if (cleanMetricValue(st.averPowerConsumption).isNotEmpty()) {
                                SpecCell(
                                    label = "平均电耗",
                                    value = formatMetricWithUnit(st.averPowerConsumption, "kWh/100km"),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        PowertrainKind.ICE -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                RangeHeroBlock(
                                    label = "剩余续航",
                                    value = cleanMetricValue(st.distanceToEmptyKm).ifBlank { "--" },
                                    modifier = Modifier.weight(1f),
                                )
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier.padding(bottom = GallerySpacing.s4),
                                ) {
                                    Text(
                                        text = "平均油耗",
                                        style = GalleryType.labelM,
                                        color = GalleryColors.InkSecondary,
                                    )
                                    Spacer(modifier = Modifier.height(GallerySpacing.s4))
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        AutoSizeText(
                                            text = st.aveFuelConsumption.ifBlank { "--" },
                                            style = GalleryType.numL,
                                            color = GalleryColors.Ink,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        Text(
                                            text = "L",
                                            style = GalleryType.bodyS,
                                            color = GalleryColors.InkSecondary,
                                            modifier = Modifier.padding(start = GallerySpacing.s4, bottom = 2.dp),
                                        )
                                    }
                                }
                            }
                            EnergyLevelBar(
                                label = "燃油液位",
                                rawPercent = st.fuelLevelPct,
                                lowHint = "油量偏低，建议顺路补能",
                            )
                        }
                    }

                    GalleryHairline()

                    // 车辆规格（车身颜色 / 车内温度 / 引擎状态 / 门锁与手刹 / 采集时间 / VIN）
                    Column(verticalArrangement = Arrangement.spacedBy(GallerySpacing.s12)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s12)) {
                            SpecCell(
                                label = "车身颜色",
                                value = veh.colorName.ifBlank { "—" },
                                modifier = Modifier.weight(1f),
                            )
                            SpecCell(
                                label = "车内温度",
                                value = formatInteriorTemp(st.interiorTemp),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s12)) {
                            SpecCell(
                                label = "引擎状态",
                                value = formatEngineStatus(st.engineStatus),
                                modifier = Modifier.weight(1f),
                            )
                            SpecCell(
                                label = "电子手刹",
                                value = if (st.parkBrakeOn) "已拉起" else "已松开",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s12)) {
                            SpecCell(
                                label = "车门",
                                value = if (st.doorLockAllClosed) "全车已锁" else "未完全落锁",
                                modifier = Modifier.weight(1f),
                            )
                            SpecCell(
                                label = "采集时间",
                                value = formatShortTime(st.updateTimeMs),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s12)) {
                            SpecCell(
                                label = "车架号",
                                value = veh.vin,
                                monospace = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    Text(
                        text = "VIN ${veh.vin} · 暂未获取到实时车况数据",
                        style = GalleryType.bodyS.copy(fontFamily = FontFamily.Monospace),
                        color = GalleryColors.InkSecondary,
                    )
                }
            }
        }

        // Dedicated flat Telemetry card underneath (no nested boxes!)
        if (st != null) {
            Column {
                GallerySectionHeader(
                    title = "车辆遥测",
                    trailing = "未读 ${st.totalUnread} · 提醒 ${st.remindsUnread} · 告警 ${st.alarmsUnread}",
                )
                GallerySurface {
                    Column(
                        modifier = Modifier.padding(GalleryCardPadding),
                        verticalArrangement = Arrangement.spacedBy(GallerySpacing.s16),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s12),
                        ) {
                            TelemetryBigMetric(
                                label = "总里程",
                                value = st.odometerKm.ifBlank { "--" },
                                unit = "km",
                                modifier = Modifier.weight(1f),
                            )
                            TelemetryBigMetric(
                                label = "电瓶电压",
                                value = st.batteryVoltage.ifBlank { "--" },
                                unit = "V",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        GalleryHairline()

                        Column(verticalArrangement = Arrangement.spacedBy(GallerySpacing.s12)) {
                            Text(
                                text = "四轮胎压（kPa）",
                                style = GalleryType.bodyS.copy(fontWeight = FontWeight.Medium),
                                color = GalleryColors.Ink,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(GallerySectionGap),
                            ) {
                                TpmsItem("左前", st.tyreDriver, Modifier.weight(1f))
                                TpmsItem("右前", st.tyrePassenger, Modifier.weight(1f))
                            }
                            GalleryHairline()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(GallerySectionGap),
                            ) {
                                TpmsItem("左后", st.tyreDriverRear, Modifier.weight(1f))
                                TpmsItem("右后", st.tyrePassengerRear, Modifier.weight(1f))
                            }
                        }

                        val mapPoint = resolveVehicleGeoPoint(st.latitude, st.longitude, st.marsCoordinates)
                        val hasExpire = session.gricExpireAt > 0L
                        if (mapPoint != null || hasExpire || refreshedAt.isNotBlank()) {
                            GalleryHairline()
                            Column(verticalArrangement = Arrangement.spacedBy(GallerySpacing.s4)) {
                                if (mapPoint != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "车辆定位：%.5f, %.5f".format(mapPoint.latitude, mapPoint.longitude),
                                            style = GalleryType.bodyS.tnum(),
                                            color = GalleryColors.InkSecondary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .defaultMinSize(minWidth = 48.dp, minHeight = GalleryMinTouchTarget)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable(role = Role.Button, onClickLabel = "打开地图") {
                                                    openMapIntent(context, mapPoint.latitude, mapPoint.longitude)
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "打开地图",
                                                style = GalleryType.labelM.copy(fontWeight = FontWeight.SemiBold),
                                                color = GalleryColors.Accent,
                                            )
                                        }
                                    }
                                }
                                if (mapPoint != null && !st.posCanBeTrusted) {
                                    Text(
                                        text = "位置可信度较低，可能为车辆最后上报的历史位置",
                                        style = GalleryType.labelM,
                                        color = GalleryColors.Accent,
                                    )
                                }
                                if (refreshedAt.isNotBlank()) {
                                    Text(
                                        text = "最近刷新：$refreshedAt",
                                        style = GalleryType.bodyS.tnum(),
                                        color = GalleryColors.InkSecondary,
                                    )
                                }
                                if (hasExpire) {
                                    Text(
                                        text = "车联网令牌有效期至 ${formatFullDateTime(session.gricExpireAt)}",
                                        style = GalleryType.bodyS.tnum(),
                                        color = GalleryColors.InkSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RangeHeroBlock(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(text = label, style = GalleryType.labelM, color = GalleryColors.InkSecondary)
        Spacer(modifier = Modifier.height(GallerySpacing.s4))
        Row(verticalAlignment = Alignment.Bottom) {
            AutoSizeText(
                text = value,
                style = GalleryType.hero,
                color = GalleryColors.Ink,
                minFontSize = 28.sp,
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(
                text = "km",
                style = GalleryType.bodyL.copy(fontWeight = FontWeight.Medium),
                color = GalleryColors.InkSecondary,
                modifier = Modifier.padding(start = GallerySpacing.s4, bottom = GallerySpacing.s8),
            )
        }
    }
}

@Composable
private fun EnergyLevelBar(
    label: String,
    rawPercent: String,
    lowHint: String,
) {
    val clean = cleanMetricValue(rawPercent).removeSuffix("%").trim()
    val pctInt = clean.toDoubleOrNull()?.toInt()?.coerceIn(0, 100)
    val low = pctInt != null && pctInt <= 20
    Column(verticalArrangement = Arrangement.spacedBy(GallerySpacing.s8)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = GalleryType.bodyS, color = GalleryColors.InkSecondary)
            Text(
                text = if (pctInt != null) "$pctInt%" else formatMetricPercent(rawPercent),
                style = GalleryType.bodyS.copy(fontWeight = FontWeight.SemiBold).tnum(),
                color = GalleryColors.Ink,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(GalleryColors.Track),
        ) {
            val ratio = ((pctInt ?: 0) / 100f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(if (low) GalleryColors.Accent else GalleryColors.Ink),
            )
        }
        if (low) {
            Text(text = lowHint, style = GalleryType.labelM, color = GalleryColors.Accent)
        }
    }
}

@Composable
private fun SpecCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    monospace: Boolean = false,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = GalleryType.labelM,
            color = GalleryColors.InkSecondary,
        )
        Spacer(modifier = Modifier.height(GallerySpacing.s4))
        Text(
            text = value.ifBlank { "--" },
            style = (if (monospace) GalleryType.labelM else GalleryType.bodyM).copy(
                fontWeight = FontWeight.Medium,
                fontFamily = if (monospace) FontFamily.Monospace else FontFamily.SansSerif,
            ).tnum(),
            color = GalleryColors.Ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TelemetryBigMetric(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(text = label, style = GalleryType.labelM, color = GalleryColors.InkSecondary)
        Spacer(modifier = Modifier.height(GallerySpacing.s4))
        Row(verticalAlignment = Alignment.Bottom) {
            AutoSizeText(
                text = value,
                style = GalleryType.numL,
                color = GalleryColors.Ink,
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(
                text = unit,
                style = GalleryType.bodyS,
                color = GalleryColors.InkSecondary,
                modifier = Modifier.padding(start = GallerySpacing.s4, bottom = 2.dp),
            )
        }
    }
}

@Composable
private fun TpmsItem(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = GalleryType.bodyS, color = GalleryColors.InkSecondary)
        Text(
            text = value.ifBlank { "--" },
            style = GalleryType.bodyL.copy(fontWeight = FontWeight.SemiBold).tnum(),
            color = GalleryColors.Ink,
        )
    }
}

/* ==================== TAB 3: ASSETS ==================== */

@Composable
private fun AssetsTabContent(
    state: MainUiState,
    scrollState: androidx.compose.foundation.ScrollState,
    onMissedDateClick: (String) -> Unit,
    onScanCoupons: () -> Unit,
    onPullCoupons: () -> Unit,
) {
    val dash = state.dashboard
    val horizontalPadding = rememberGalleryHorizontalPadding()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = horizontalPadding)
            .padding(top = GallerySpacing.s16, bottom = GallerySpacing.s24),
        verticalArrangement = Arrangement.spacedBy(GallerySpacing.s24),
    ) {
        if (dash != null) {
            // 1. 资产总览
            val p = dash.profile
            Column {
                GallerySectionHeader(
                    title = "资产总览",
                    trailing = if (p.isCarOwner) "认证车主" else p.levelName,
                )
                GallerySurface {
                    Column(
                        modifier = Modifier.padding(GalleryCardPadding),
                        verticalArrangement = Arrangement.spacedBy(GallerySpacing.s12),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            AssetMetric(p.pointBalance, "Co 积分", Modifier.weight(1f))
                            AssetMetric(p.growth.toString(), "能量体", Modifier.weight(1f))
                            AssetMetric(p.medalCount.toString(), "勋章", Modifier.weight(1f))
                            AssetMetric(p.couponCount, "卡券", Modifier.weight(1f))
                        }
                        GalleryHairline()
                        val foot = buildString {
                            append("累计 Co 积分 ${p.pointIncome}")
                            if (p.expireDate.isNotBlank()) {
                                append(" · 最近过期 Co 积分 ${p.expirePoint}（${p.expireDate}）")
                            }
                        }
                        Text(
                            text = foot,
                            style = GalleryType.bodyS.tnum(),
                            color = GalleryColors.InkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // 2. 签到日历 (Monday-aligned real calendar)
            MonthCalendarSection(
                calendarMap = dash.monthCalendar,
                signedToday = dash.signToday.isSigned,
                onMissedDateClick = onMissedDateClick,
            )

            // 3. 连续签到任务
            Column {
                GallerySectionHeader(
                    title = "连续签到任务",
                    trailing = "${dash.tasks.size} 项",
                )
                GallerySurface {
                    if (dash.tasks.isEmpty()) {
                        Text(
                            text = "暂无连续签到任务数据",
                            style = GalleryType.bodyS,
                            color = GalleryColors.InkSecondary,
                            modifier = Modifier.padding(GalleryCardPadding),
                        )
                    } else {
                        Column(modifier = Modifier.padding(horizontal = GalleryCardPadding, vertical = GallerySpacing.s8)) {
                            dash.tasks.forEachIndexed { idx, task ->
                                if (idx > 0) GalleryHairline()
                                val targetNum = Regex("(\\d+)").find(task.taskName)
                                    ?.groupValues?.getOrNull(1)?.toFloatOrNull() ?: 100f
                                val progNum = task.taskProcess.toFloatOrNull() ?: 0f
                                val ratio = (progNum / targetNum.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                Column(
                                    modifier = Modifier.padding(vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(GallerySpacing.s8),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = task.taskName,
                                            style = GalleryType.bodyM.copy(fontWeight = FontWeight.Medium),
                                            color = GalleryColors.Ink,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "${task.taskProcess} / ${targetNum.toInt()}",
                                            style = GalleryType.bodyS.copy(fontWeight = FontWeight.SemiBold).tnum(),
                                            color = GalleryColors.Ink,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(GalleryColors.Track),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(ratio)
                                                .height(4.dp)
                                                .clip(CircleShape)
                                                .background(GalleryColors.Ink),
                                        )
                                    }
                                    if (task.rewardContent.isNotEmpty()) {
                                        Text(
                                            text = "奖励 ${task.rewardContent.joinToString(" + ")}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GalleryColors.InkSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. 领券中心
            CouponCenterSection(
                coupons = state.centerCoupons,
                heldCount = dash.profile.couponCount,
                isRunning = state.isCouponRunning,
                onScanCoupons = onScanCoupons,
                onPullCoupons = onPullCoupons,
            )
        } else {
            GallerySurface {
                Text(
                    text = "暂无权益数据，请点击右上角刷新。",
                    style = GalleryType.bodyS,
                    color = GalleryColors.InkSecondary,
                    modifier = Modifier.padding(GallerySpacing.s24),
                )
            }
        }
    }
}

@Composable
private fun AssetMetric(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AutoSizeText(
            text = value.ifBlank { "0" },
            style = GalleryType.numL,
            color = GalleryColors.Ink,
        )
        Spacer(modifier = Modifier.height(GallerySpacing.s4))
        Text(
            text = label,
            style = GalleryType.labelS,
            color = GalleryColors.InkSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun MonthCalendarSection(
    calendarMap: Map<String, Int>,
    signedToday: Boolean,
    onMissedDateClick: (String) -> Unit,
) {
    val today = rememberToday()
    val ym = remember(today) { YearMonth.from(today) }
    val earliestSigned = remember(calendarMap, today, signedToday) {
        earliestSignedDate(calendarMap, today, signedToday)
    }
    val daysInMonth = ym.lengthOfMonth()
    // Monday = 0 ... Sunday = 6
    val leadingBlanks = ym.atDay(1).dayOfWeek.value - 1

    val signedCount = remember(calendarMap, signedToday, ym, today) {
        (1..daysInMonth).count { d ->
            val date = ym.atDay(d)
            if (date == today) signedToday else (calendarMap[date.toString()] == 1)
        }
    }
    val missedCount = remember(calendarMap, ym, today, earliestSigned) {
        (1..daysInMonth).count { d ->
            isMissedDate(ym.atDay(d), today, calendarMap, earliestSigned)
        }
    }

    val cells = remember(ym, leadingBlanks, daysInMonth) {
        val list = mutableListOf<Int?>()
        repeat(leadingBlanks) { list.add(null) }
        for (d in 1..daysInMonth) list.add(d)
        while (list.size % 7 != 0) list.add(null)
        list.chunked(7)
    }

    Column {
        GallerySectionHeader(
            title = "${ym.monthValue} 月签到日历",
            trailing = "已签 $signedCount · 漏签 $missedCount",
        )
        GallerySurface {
            Column(
                modifier = Modifier.padding(GalleryCardPadding),
                verticalArrangement = Arrangement.spacedBy(GallerySpacing.s8),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s4),
                ) {
                    listOf("一", "二", "三", "四", "五", "六", "日").forEach { w ->
                        Text(
                            text = w,
                            style = GalleryType.labelS,
                            color = GalleryColors.InkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                cells.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s4),
                    ) {
                        week.forEach { day ->
                            if (day == null) {
                                Spacer(modifier = Modifier.weight(1f).heightIn(min = GalleryMinTouchTarget))
                            } else {
                                val date = ym.atDay(day)
                                val dateStr = date.toString()
                                val isToday = date == today
                                val signed = if (isToday) signedToday else (calendarMap[dateStr] == 1)
                                val missed = isMissedDate(date, today, calendarMap, earliestSigned)
                                val future = date.isAfter(today)

                                val cellBg = if (isToday) GalleryColors.Accent else Color.Transparent
                                val numColor = when {
                                    isToday -> GalleryColors.OnAccent
                                    missed -> GalleryColors.Danger
                                    future -> GalleryColors.InkTertiary
                                    else -> GalleryColors.Ink
                                }
                                val dotColor = when {
                                    isToday -> GalleryColors.OnAccent
                                    signed -> GalleryColors.Ok
                                    missed -> GalleryColors.Danger
                                    else -> Color.Transparent
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = GalleryMinTouchTarget)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(cellBg)
                                        .then(
                                            if (missed) {
                                                Modifier.semantics {
                                                    contentDescription = "${date.monthValue} 月 ${date.dayOfMonth} 日，漏签可补"
                                                }
                                            } else Modifier,
                                        )
                                        .clickable(enabled = missed, role = Role.Button) { onMissedDateClick(dateStr) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = day.toString(),
                                        style = GalleryType.bodyS.copy(
                                            fontWeight = if (isToday || signed) FontWeight.Bold else FontWeight.Medium,
                                        ).tnum(),
                                        color = numColor,
                                    )
                                    Spacer(modifier = Modifier.height(GallerySpacing.s4))
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(dotColor),
                                    )
                                }
                            }
                        }
                    }
                }

                GalleryHairline()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s16),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CalendarLegendItem(GalleryColors.Ok, "已签到")
                    CalendarLegendItem(GalleryColors.Danger, "漏签可补")
                    CalendarLegendItem(GalleryColors.Accent, "今日")
                }
            }
        }
    }
}

@Composable
private fun CalendarLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s4)) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(text = label, style = GalleryType.labelS, color = GalleryColors.InkSecondary)
    }
}

@Composable
private fun CouponCenterSection(
    coupons: List<CouponCenterItem>,
    heldCount: String,
    isRunning: Boolean,
    onScanCoupons: () -> Unit,
    onPullCoupons: () -> Unit,
) {
    val freeCount = coupons.count { it.couponGetType == 1 && it.isFreeClaimable }
    val trailing = if (coupons.isNotEmpty()) {
        "在架 ${coupons.size} · 可领 $freeCount"
    } else {
        "已持有 ${heldCount.ifBlank { "0" }} 张"
    }

    Column {
        GallerySectionHeader(title = "领券中心", trailing = trailing)
        GallerySurface {
            Column(
                modifier = Modifier.padding(GalleryCardPadding),
                verticalArrangement = Arrangement.spacedBy(GallerySpacing.s12),
            ) {
                Text(
                    text = "自动扫描在架券，仅领取免费优惠券；需消耗 Co 积分兑换的券自动跳过。",
                    style = GalleryType.bodyS,
                    color = GalleryColors.InkSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s12),
                ) {
                    GalleryButton(
                        text = if (isRunning) "处理中…" else "扫描在架券",
                        onClick = onScanCoupons,
                        variant = ButtonVariant.SURFACE,
                        enabled = !isRunning,
                        compact = true,
                        modifier = Modifier.weight(1f),
                    )
                    GalleryButton(
                        text = if (isRunning) "拉取中…" else "一键拉取免费券",
                        onClick = onPullCoupons,
                        variant = ButtonVariant.INK,
                        enabled = !isRunning,
                        compact = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (coupons.isNotEmpty()) {
                    val sorted = remember(coupons) {
                        coupons.sortedWith(
                            compareByDescending<CouponCenterItem> { it.couponGetType == 1 && it.isFreeClaimable }
                                .thenBy { it.alreadyGot }
                                .thenBy { it.isPaidPoints },
                        )
                    }
                    Column {
                        sorted.take(15).forEach { item ->
                            GalleryHairline()
                            val isFree = item.couponGetType == 1 && item.isFreeClaimable
                            val statusText = when {
                                item.isPaidPoints -> "需 ${item.integralNumber} 积分"
                                item.alreadyGot -> "已领取"
                                isFree -> "免费可领"
                                item.buttonText.isNotBlank() -> item.buttonText
                                else -> "暂不可领"
                            }
                            val meta = listOfNotNull(
                                item.typeName.takeIf { it.isNotBlank() },
                                item.interestsDesc.takeIf { it.isNotBlank() },
                                "剩余 ${item.remainCount}".takeIf { item.remainCount > 0 },
                            ).joinToString(" · ")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = GallerySpacing.s12),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = GallerySpacing.s12)) {
                                    Text(
                                        text = item.name,
                                        style = GalleryType.bodyM.copy(fontWeight = FontWeight.Medium),
                                        color = GalleryColors.Ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (meta.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = meta,
                                            style = GalleryType.bodyS.tnum(),
                                            color = GalleryColors.InkSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Text(
                                    text = statusText,
                                    style = GalleryType.labelM.copy(fontWeight = FontWeight.SemiBold).tnum(),
                                    color = if (isFree) GalleryColors.Accent else GalleryColors.InkSecondary,
                                )
                            }
                        }
                        if (coupons.size > 15) {
                            GalleryHairline()
                            Text(
                                text = "其余 ${coupons.size - 15} 张已在扫描结果中统计",
                                style = GalleryType.bodyS.tnum(),
                                color = GalleryColors.InkSecondary,
                                modifier = Modifier.padding(top = GallerySpacing.s12),
                            )
                        }
                    }
                }
            }
        }
    }
}

/* ==================== TAB 4: RECORDS ==================== */

@Composable
private fun RecordsTabContent(
    state: MainUiState,
    scrollState: androidx.compose.foundation.ScrollState,
    onOpenTimerSettings: () -> Unit,
    onOpenCloudSettings: () -> Unit,
) {
    val s = state.session
    val cloudConfigured = s.githubRepo.isNotBlank() && s.githubPat.isNotBlank()
    val cloudTime = if (s.githubBackupEnabled) {
        "%02d:%02d + %02d:%02d".format(s.githubPrimaryHour, s.githubPrimaryMinute, s.githubBackupHour, s.githubBackupMinute)
    } else {
        "%02d:%02d".format(s.githubPrimaryHour, s.githubPrimaryMinute)
    }

    val horizontalPadding = rememberGalleryHorizontalPadding()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = horizontalPadding)
            .padding(top = GallerySpacing.s16, bottom = GallerySpacing.s24),
        verticalArrangement = Arrangement.spacedBy(GallerySpacing.s24),
    ) {
        Column {
            GallerySectionHeader(title = "执行链路", trailing = "双通道")
            GallerySurface {
                ChannelRow(
                    title = "本地定时签到",
                    meta = if (s.autoSignEnabled) {
                        "每天 %02d:%02d · 后台定时执行".format(s.autoSignHour, s.autoSignMinute)
                    } else {
                        "已暂停后台定时"
                    },
                    pillText = if (s.autoSignEnabled) "已开启" else "已关闭",
                    pillTone = if (s.autoSignEnabled) PillTone.OK else PillTone.NEUTRAL,
                    onClick = onOpenTimerSettings,
                )
                GalleryHairline()
                ChannelRow(
                    title = "云端兜底签到",
                    meta = if (cloudConfigured) {
                        "${s.githubRepo} · $cloudTime"
                    } else {
                        "GitHub Actions · 未配置仓库"
                    },
                    pillText = if (cloudConfigured) "已配置" else "去配置",
                    pillTone = if (cloudConfigured) PillTone.OK else PillTone.NEUTRAL,
                    onClick = onOpenCloudSettings,
                )
            }
        }

        Column {
            GallerySectionHeader(title = "签到与风控日志", trailing = "${state.signLogs.size} 条")
            GallerySurface {
                if (state.signLogs.isEmpty()) {
                    Text(
                        text = "暂无记录。执行签到、任务或云端同步后，将在此记录每次请求结果与降级链路。",
                        style = GalleryType.bodyS,
                        color = GalleryColors.InkSecondary,
                        modifier = Modifier.padding(GallerySpacing.s20),
                    )
                } else {
                    Column(modifier = Modifier.padding(horizontal = GalleryCardPadding, vertical = GallerySpacing.s8)) {
                        state.signLogs.take(20).forEachIndexed { idx, log ->
                            if (idx > 0) GalleryHairline()
                            LogRow(log)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelRow(
    title: String,
    meta: String,
    pillText: String,
    pillTone: PillTone,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = GalleryCardPadding, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s12),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = GalleryType.bodyL.copy(fontWeight = FontWeight.Medium),
                color = GalleryColors.Ink,
            )
            Spacer(modifier = Modifier.height(GallerySpacing.s4))
            Text(
                text = meta,
                style = GalleryType.bodyS.tnum(),
                color = GalleryColors.InkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        GalleryPill(text = pillText, tone = pillTone)
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = GalleryColors.InkTertiary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun LogRow(log: SignAttemptLog) {
    Column(
        modifier = Modifier.padding(vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(GallerySpacing.s4),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GallerySpacing.s6),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (log.success) GalleryColors.Ok else GalleryColors.Danger),
                )
                Text(
                    text = log.action,
                    style = GalleryType.bodyM.copy(fontWeight = FontWeight.SemiBold),
                    color = GalleryColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = log.timestamp,
                style = GalleryType.labelM.tnum(),
                color = GalleryColors.InkSecondary,
            )
        }
        Text(
            text = "${log.endpoint} → ${log.message}",
            style = GalleryType.bodyS,
            color = GalleryColors.InkSecondary,
        )
    }
}

/* ==================== BOTTOM SHEETS ==================== */

@Composable
private fun AutoCommentBottomSheet(
    customCommentLines: String,
    onSubmit: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val pool = remember(customCommentLines) {
        com.lynkco.assistant.network.LynkCoApiClient.resolveCommentPool(customCommentLines)
    }
    var poolIdx by remember(pool) { mutableStateOf((pool.indices).random()) }
    var content by remember(pool) { mutableStateOf(pool[poolIdx]) }
    var articleId by remember { mutableStateOf("") }

    GalleryBottomSheet(
        title = "自动发表评论",
        onDismiss = onDismiss,
        confirmText = if (articleId.isBlank()) "随机选文并发布" else "发布评论",
        confirmEnabled = content.isNotBlank(),
        onConfirm = { onSubmit(content.trim(), articleId.trim()) },
    ) {
        GalleryTextField(
            label = "评论正文",
            value = content,
            onValueChange = { content = it },
            singleLine = false,
            minLines = 3,
            maxLines = 4,
            trailing = {
                Text(
                    text = "换一句",
                    style = MaterialTheme.typography.labelMedium,
                    color = GalleryColors.Accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            poolIdx = (poolIdx + 1) % pool.size
                            content = pool[poolIdx]
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            },
        )
        GalleryTextField(
            label = "文章 ID（留空则拉取文章列表随机选择）",
            value = articleId,
            onValueChange = { articleId = it.filter(Char::isDigit) },
            placeholder = "留空随机选择文章",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }
}

@Composable
private fun PartnerClockInBottomSheet(
    onSubmit: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var hbId by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("环境不错，领克车主到店打卡体验很好！") }

    GalleryBottomSheet(
        title = "领地伙伴打卡",
        onDismiss = onDismiss,
        confirmText = "立即打卡",
        confirmEnabled = content.isNotBlank(),
        onConfirm = { onSubmit(hbId.trim(), content.trim()) },
    ) {
        GalleryTextField(
            label = "门店 ID（留空自动筛选可用门店）",
            value = hbId,
            onValueChange = { hbId = it.filter(Char::isDigit) },
            placeholder = "留空自动选择",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        GalleryTextField(
            label = "打卡评价（默认 5 星）",
            value = content,
            onValueChange = { content = it },
            singleLine = false,
            minLines = 3,
            maxLines = 4,
        )
    }
}

/* ==================== HELPERS ==================== */

private fun weekdayZh(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> "一"
    DayOfWeek.TUESDAY -> "二"
    DayOfWeek.WEDNESDAY -> "三"
    DayOfWeek.THURSDAY -> "四"
    DayOfWeek.FRIDAY -> "五"
    DayOfWeek.SATURDAY -> "六"
    DayOfWeek.SUNDAY -> "日"
}

private fun formatShortTime(ms: Long): String {
    if (ms <= 0L) return "--"
    return runCatching {
        Instant.ofEpochMilli(ms)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))
    }.getOrDefault("--")
}

private fun formatFullDateTime(ms: Long): String {
    if (ms <= 0L) return "--"
    return runCatching {
        Instant.ofEpochMilli(ms)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
    }.getOrDefault("--")
}

/**
 * 当前日期：跨零点后自动更新，避免 `remember { LocalDate.now() }` 的日期停留在首次组合时刻。
 */
@Composable
private fun rememberToday(): LocalDate {
    val todayState = remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = LocalDateTime.now()
            val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
            val delayMs = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L) + 500L
            delay(delayMs)
            todayState.value = LocalDate.now()
        }
    }
    return todayState.value
}

/**
 * 当前日历中最早可见的已签到日期，作为「漏签」判定的下界：
 * 早于该日期的空白日期不标记为漏签，避免把账号启用/首次签到之前的日子标红。
 */
private fun earliestSignedDate(
    calendar: Map<String, Int>,
    today: LocalDate,
    signedToday: Boolean,
): LocalDate? {
    var earliest: LocalDate? = if (signedToday) today else null
    for ((key, status) in calendar) {
        if (status != 1) continue
        val date = runCatching { LocalDate.parse(key) }.getOrNull() ?: continue
        if (earliest == null || date.isBefore(earliest)) earliest = date
    }
    return earliest
}

private fun isMissedDate(
    date: LocalDate,
    today: LocalDate,
    calendar: Map<String, Int>,
    earliestSigned: LocalDate?,
): Boolean {
    if (earliestSigned == null) return false
    if (!date.isBefore(today)) return false
    if (calendar[date.toString()] == 1) return false
    return !date.isBefore(earliestSigned)
}

/** 引擎状态原始码（0/1 等）映射；未知值保留原始文本回退。 */
/**
 * 引擎状态：官方 VehicleLockControlFragment 以 "0" == engineStatus 判定已启动，
 * 即 0 = 运行中、1 = 已熄火/未启动；兼容旧协议枚举字符串。
 */
internal fun formatEngineStatus(raw: String): String = when (raw.trim().lowercase()) {
    "", "-", "null" -> "—"
    "0", "engine_running" -> "运行中"
    "1", "engine_stopped", "engine_off" -> "已熄火"
    else -> raw.trim()
}

/**
 * 车内温度：-40℃ 是车端温度传感器未上报/休眠时的默认哨兵值（非真实温度），
 * 超出合理区间 (-39, 80] 或占位符一律显示 —。
 */
internal fun formatInteriorTemp(raw: String): String {
    val value = raw.trim().removeSuffix("°C").removeSuffix("℃").trim()
    val num = value.toDoubleOrNull() ?: return "—"
    if (num.isNaN() || num <= -39.0 || num > 80.0) return "—"
    val text = if (num % 1.0 == 0.0) num.toInt().toString() else num.toString()
    return "$text°C"
}

/** 传入坐标统一为 GCJ-02（境内已纠偏），跳转时告知地图 App 坐标系，避免二次偏移。 */
private fun openMapIntent(context: Context, lat: Double, lng: Double) {
    val candidates = mutableListOf<Uri>()
    if (isInChinaBounds(lat, lng)) {
        candidates += Uri.parse("androidamap://viewMap?sourceApplication=lynkco&poiname=%E8%BD%A6%E8%BE%86%E4%BD%8D%E7%BD%AE&lat=$lat&lon=$lng&dev=0")
        candidates += Uri.parse("baidumap://map/marker?location=$lat,$lng&title=%E8%BD%A6%E8%BE%86%E4%BD%8D%E7%BD%AE&coord_type=gcj02&src=lynkco.assistant")
    }
    candidates += Uri.parse("geo:$lat,$lng?q=$lat,$lng")
    val opened = candidates.any { uri ->
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }.isSuccess
    }
    if (!opened) {
        Toast.makeText(context, "未找到地图应用，位置：$lat, $lng", Toast.LENGTH_SHORT).show()
    }
}
