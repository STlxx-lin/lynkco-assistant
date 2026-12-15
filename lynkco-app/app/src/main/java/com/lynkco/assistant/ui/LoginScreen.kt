package com.lynkco.assistant.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lynkco.assistant.data.GeetestResult
import com.lynkco.assistant.ui.components.BrandMark
import com.lynkco.assistant.ui.components.ButtonVariant
import com.lynkco.assistant.ui.components.GalleryButton
import com.lynkco.assistant.ui.components.GalleryInlineAlert
import com.lynkco.assistant.ui.components.GallerySegmentedControl
import com.lynkco.assistant.ui.components.GalleryTextField
import com.lynkco.assistant.ui.components.GalleryToastHost
import com.lynkco.assistant.ui.theme.GalleryColors
import com.lynkco.assistant.ui.theme.GalleryHorizontalPadding
import com.lynkco.assistant.ui.theme.RamsEasing

@Composable
fun LoginScreen(
    state: MainUiState,
    onModeChange: (LoginMode) -> Unit,
    onMobileChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSmsCodeChange: (String) -> Unit,
    onRequestGeetestSms: () -> Unit,
    onRequestGeetestPwdLogin: () -> Unit,
    onLoginSms: () -> Unit,
    onImportTokens: (String, String) -> Unit,
    onGeetestSuccess: (GeetestResult) -> Unit,
    onGeetestError: (String) -> Unit,
    onDismissGeetest: () -> Unit,
    onDismissError: () -> Unit,
    onClearStatusBanner: () -> Unit,
) {
    var passwordVisible by remember { mutableStateOf(false) }
    var uaaTokenInput by remember { mutableStateOf("") }
    var uaaRefreshInput by remember { mutableStateOf("") }

    var phoneErr by remember { mutableStateOf<String?>(null) }
    var pwdErr by remember { mutableStateOf<String?>(null) }
    var smsErr by remember { mutableStateOf<String?>(null) }
    var tokenErr by remember { mutableStateOf<String?>(null) }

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

    val modes = remember { listOf(LoginMode.PASSWORD, LoginMode.SMS, LoginMode.TOKEN) }
    val modeLabels = remember { listOf("密码登录", "短信验证", "导入 Token") }
    val selectedIdx = modes.indexOf(state.loginMode).coerceAtLeast(0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GalleryColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GalleryHorizontalPadding)
                .padding(top = 28.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BrandMark(size = 36.dp)
                Text(
                    text = "领克签到助手",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                    color = GalleryColors.Ink,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "登录领克账号",
                style = MaterialTheme.typography.headlineMedium,
                color = GalleryColors.Ink,
            )

            GallerySegmentedControl(
                items = modeLabels,
                selectedIndex = selectedIdx,
                onSelect = { idx ->
                    phoneErr = null
                    pwdErr = null
                    smsErr = null
                    tokenErr = null
                    onModeChange(modes[idx])
                },
            )

            state.errorMessage?.let { err ->
                GalleryInlineAlert(
                    message = err,
                    onDismiss = onDismissError,
                )
            }

            AnimatedContent(
                targetState = state.loginMode,
                transitionSpec = {
                    fadeIn(tween(220, easing = RamsEasing)) togetherWith
                        fadeOut(tween(160, easing = RamsEasing))
                },
                label = "loginMode",
            ) { mode ->
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (mode == LoginMode.TOKEN) {
                        GalleryTextField(
                            label = "UAA Token",
                            value = uaaTokenInput,
                            onValueChange = {
                                uaaTokenInput = it
                                tokenErr = null
                            },
                            placeholder = "粘贴 bearer...",
                            errorText = tokenErr,
                            singleLine = false,
                            minLines = 3,
                            maxLines = 4,
                            monospace = true,
                        )
                        GalleryTextField(
                            label = "Refresh Token（可选，用于自动续期）",
                            value = uaaRefreshInput,
                            onValueChange = { uaaRefreshInput = it },
                            placeholder = "留空则只做一次性校验",
                            singleLine = false,
                            minLines = 2,
                            maxLines = 3,
                            monospace = true,
                        )
                        GalleryButton(
                            text = "校验并进入",
                            onClick = {
                                if (uaaTokenInput.trim().isBlank()) {
                                    tokenErr = "请粘贴完整的 UAA Token"
                                } else {
                                    onImportTokens(uaaTokenInput.trim(), uaaRefreshInput.trim())
                                }
                            },
                            loading = state.isLoading,
                            enabled = !state.isLoading,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        GalleryTextField(
                            label = "手机号",
                            value = state.mobileInput,
                            onValueChange = {
                                phoneErr = null
                                onMobileChange(it)
                            },
                            placeholder = "请输入 11 位手机号",
                            errorText = phoneErr,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        )

                        if (mode == LoginMode.PASSWORD) {
                            GalleryTextField(
                                label = "登录密码",
                                value = state.passwordInput,
                                onValueChange = {
                                    pwdErr = null
                                    onPasswordChange(it)
                                },
                                placeholder = "请输入登录密码",
                                errorText = pwdErr,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                visualTransformation = if (passwordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                trailing = {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                            ) { passwordVisible = !passwordVisible }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = if (passwordVisible) "隐藏" else "显示",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GalleryColors.InkSecondary,
                                        )
                                    }
                                },
                            )

                            GalleryButton(
                                text = "滑块验证并登录",
                                onClick = {
                                    val okPhone = state.mobileInput.trim().length == 11
                                    val okPwd = state.passwordInput.isNotBlank()
                                    phoneErr = if (okPhone) null else "请输入正确的 11 位手机号"
                                    pwdErr = if (okPwd) null else "请输入登录密码"
                                    if (okPhone && okPwd) onRequestGeetestPwdLogin()
                                },
                                loading = state.isLoading,
                                enabled = !state.isLoading,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Text(
                                text = "新设备首次密码登录若触发安全校验，将自动切换至短信验证。",
                                style = MaterialTheme.typography.bodySmall,
                                color = GalleryColors.InkSecondary,
                            )
                        } else {
                            Column {
                                Text(
                                    text = "短信验证码",
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                                    color = GalleryColors.InkSecondary,
                                    modifier = Modifier.padding(bottom = 7.dp),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    GalleryTextField(
                                        label = "",
                                        value = state.smsCodeInput,
                                        onValueChange = {
                                            smsErr = null
                                            onSmsCodeChange(it)
                                        },
                                        placeholder = "6 位验证码",
                                        errorText = smsErr,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    GalleryButton(
                                        text = if (state.smsCountdownSec > 0) "${state.smsCountdownSec}s 后重发" else "滑块发短信",
                                        onClick = {
                                            if (state.mobileInput.trim().length < 11) {
                                                phoneErr = "请先输入正确的 11 位手机号"
                                            } else {
                                                onRequestGeetestSms()
                                            }
                                        },
                                        variant = ButtonVariant.SURFACE,
                                        enabled = !state.isLoading && state.smsCountdownSec == 0,
                                    )
                                }
                            }

                            GalleryButton(
                                text = "登录领克账号",
                                onClick = {
                                    val okPhone = state.mobileInput.trim().length == 11
                                    val okCode = state.smsCodeInput.trim().length >= 4
                                    phoneErr = if (okPhone) null else "请输入正确的 11 位手机号"
                                    smsErr = if (okCode) null else "请输入完整的短信验证码"
                                    if (okPhone && okCode) onLoginSms()
                                },
                                loading = state.isLoading,
                                enabled = !state.isLoading,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))

            Text(
                text = "凭据仅保存在本机加密存储；云端自动签到使用独立仓库 Secret 加密传输。",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = GalleryColors.InkTertiary,
                modifier = Modifier.padding(top = 16.dp),
            )
        }

        GalleryToastHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp),
        )
    }
}
