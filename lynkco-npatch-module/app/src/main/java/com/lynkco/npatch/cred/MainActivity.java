package com.lynkco.npatch.cred;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int COLOR_BG = 0xFFF3F4F6;
    private static final int COLOR_CARD = 0xFFFFFFFF;
    private static final int COLOR_TEXT = 0xFF1F2937;
    private static final int COLOR_MUTED = 0xFF6B7280;
    private static final int COLOR_PRIMARY = 0xFF2563EB;
    private static final int COLOR_DANGER = 0xFFDC2626;

    private TextView tvStatus;
    private TextView tvUpdated;
    private TextView tvCreds;
    private Switch swEnabled;
    private Switch swGuard;
    private TextView tvGuardInfo;
    private ScrollView scrollView;
    private boolean bindingSwitch = false;
    private boolean bindingGuard = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(COLOR_BG);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        setContentView(buildUi());
        refreshUi();
        if (scrollView != null) {
            scrollView.post(() -> scrollView.scrollTo(0, 0));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshUi();
    }

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        scrollView = scroll;
        scroll.setBackgroundColor(COLOR_BG);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        root.setPadding(pad, dp(24), pad, dp(32));

        TextView title = new TextView(this);
        title.setText("LynkCo 凭证提取");
        title.setTextColor(COLOR_TEXT);
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("NPatch / Xposed 模块 · 作用域 com.lynkco.customer");
        sub.setTextColor(COLOR_MUTED);
        sub.setTextSize(13);
        sub.setPadding(0, dp(4), 0, dp(16));
        root.addView(sub);

        // Status card
        LinearLayout statusCard = card();
        TextView statusTitle = sectionTitle("模块状态");
        statusCard.addView(statusTitle);
        tvStatus = new TextView(this);
        tvStatus.setTextColor(COLOR_TEXT);
        tvStatus.setTextSize(14);
        tvStatus.setLineSpacing(0, 1.15f);
        tvStatus.setPadding(0, dp(8), 0, 0);
        statusCard.addView(tvStatus);
        tvUpdated = new TextView(this);
        tvUpdated.setTextColor(COLOR_MUTED);
        tvUpdated.setTextSize(12);
        tvUpdated.setPadding(0, dp(6), 0, 0);
        statusCard.addView(tvUpdated);
        root.addView(statusCard);

        // Config card
        LinearLayout configCard = card();
        LinearLayout switchRow = new LinearLayout(this);
        switchRow.setOrientation(LinearLayout.HORIZONTAL);
        switchRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout switchTexts = new LinearLayout(this);
        switchTexts.setOrientation(LinearLayout.VERTICAL);
        switchTexts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView swTitle = new TextView(this);
        swTitle.setText("启用凭证捕获");
        swTitle.setTextColor(COLOR_TEXT);
        swTitle.setTextSize(16);
        swTitle.setTypeface(Typeface.DEFAULT_BOLD);
        switchTexts.addView(swTitle);
        TextView swDesc = new TextView(this);
        swDesc.setText("关闭后模块不再写入新凭证（目标 App 重启后完全生效）");
        swDesc.setTextColor(COLOR_MUTED);
        swDesc.setTextSize(12);
        swDesc.setPadding(0, dp(2), 0, 0);
        switchTexts.addView(swDesc);
        switchRow.addView(switchTexts);
        swEnabled = new Switch(this);
        swEnabled.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (bindingSwitch) {
                return;
            }
            CredStore.setEnabled(this, isChecked);
            Toast.makeText(this, isChecked ? "已启用捕获" : "已停用捕获", Toast.LENGTH_SHORT).show();
            refreshUi();
        });
        switchRow.addView(swEnabled);
        configCard.addView(switchRow);
        root.addView(configCard);

        // Kiwi guard card
        LinearLayout guardCard = card();
        guardCard.addView(sectionTitle("Kiwi 守卫 (kiwi_guard.js)"));
        LinearLayout guardRow = new LinearLayout(this);
        guardRow.setOrientation(LinearLayout.HORIZONTAL);
        guardRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout guardTexts = new LinearLayout(this);
        guardTexts.setOrientation(LinearLayout.VERTICAL);
        guardTexts.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView guardTitle = new TextView(this);
        guardTitle.setText("启用 Kiwi 守卫");
        guardTitle.setTextColor(COLOR_TEXT);
        guardTitle.setTextSize(16);
        guardTitle.setTypeface(Typeface.DEFAULT_BOLD);
        guardTexts.addView(guardTitle);
        TextView guardDesc = new TextView(this);
        guardDesc.setText("绕过 Kiwi UniverseSecNo2 启动自杀；关闭后领克 App 约 6 秒会被杀（重启领克 App 生效）");
        guardDesc.setTextColor(COLOR_MUTED);
        guardDesc.setTextSize(12);
        guardDesc.setPadding(0, dp(2), 0, 0);
        guardTexts.addView(guardDesc);
        guardRow.addView(guardTexts);
        swGuard = new Switch(this);
        swGuard.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (bindingGuard) {
                return;
            }
            CredStore.setGuardEnabled(this, isChecked);
            Toast.makeText(this, isChecked ? "已启用 Kiwi 守卫" : "已停用 Kiwi 守卫", Toast.LENGTH_SHORT).show();
            refreshUi();
        });
        guardRow.addView(swGuard);
        guardCard.addView(guardRow);

        tvGuardInfo = new TextView(this);
        tvGuardInfo.setTextColor(COLOR_MUTED);
        tvGuardInfo.setTextSize(12);
        tvGuardInfo.setPadding(0, dp(8), 0, 0);
        guardCard.addView(tvGuardInfo);

        Button btnEditGuard = actionButton("查看 / 编辑守卫脚本", COLOR_PRIMARY);
        btnEditGuard.setOnClickListener(v -> openGuardScriptEditor());
        guardCard.addView(btnEditGuard);

        Button btnResetGuard = actionButton("恢复内置默认脚本", 0xFF111827);
        btnResetGuard.setOnClickListener(v -> {
            CredStore.clearGuardScript(this);
            Toast.makeText(this, "已恢复内置默认 kiwi_guard.js", Toast.LENGTH_SHORT).show();
            refreshUi();
        });
        guardCard.addView(btnResetGuard);
        root.addView(guardCard);

        // Credentials card
        LinearLayout credsCard = card();
        credsCard.addView(sectionTitle("当前凭证"));
        tvCreds = new TextView(this);
        tvCreds.setTextColor(COLOR_TEXT);
        tvCreds.setTextSize(13);
        tvCreds.setTypeface(Typeface.MONOSPACE);
        tvCreds.setTextIsSelectable(true);
        tvCreds.setLineSpacing(0, 1.2f);
        tvCreds.setPadding(0, dp(10), 0, 0);
        credsCard.addView(tvCreds);
        root.addView(credsCard);

        // Actions
        LinearLayout buttonRow = new LinearLayout(this);
        buttonRow.setOrientation(LinearLayout.HORIZONTAL);
        buttonRow.setPadding(0, dp(4), 0, dp(4));
        Button btnCopy = actionButton("复制 JSON", COLOR_PRIMARY);
        btnCopy.setOnClickListener(v -> copyJson());
        buttonRow.addView(btnCopy);
        Button btnClear = actionButton("清空", COLOR_DANGER);
        btnClear.setOnClickListener(v -> {
            CredStore.clearSession(this);
            Toast.makeText(this, "已清空本机显示的凭证", Toast.LENGTH_SHORT).show();
            refreshUi();
        });
        buttonRow.addView(btnClear);
        root.addView(buttonRow);

        Button btnRefresh = actionButton("刷新数据", COLOR_PRIMARY);
        btnRefresh.setOnClickListener(v -> refreshUi());
        root.addView(btnRefresh);

        Button btnManager = actionButton("打开 NPatch 管理器", 0xFF111827);
        btnManager.setOnClickListener(v -> openManager());
        root.addView(btnManager);

        // Help card
        LinearLayout helpCard = card();
        helpCard.addView(sectionTitle("使用说明"));
        TextView help = new TextView(this);
        help.setText("1. 在 NPatch 管理器中启用「LynkCo凭证提取」，作用域勾选领克 App（com.lynkco.customer）。\n"
                + "2. 使用 NPatch 打包版领克 App 登录。模块会从网络请求、响应和会话对象中提取 UAA / GRIC 凭证。\n"
                + "3. 返回本界面点击「刷新数据」查看结果，点击「复制 JSON」可按 .lynkco_session.json 格式复制。\n"
                + "4. 「Kiwi 守卫」卡片可开关守卫，并可查看/编辑 kiwi_guard.js 脚本（保存在本 APP 内，重启领克 App 后生效）。\n\n"
                + "模块同时会尝试写入：\n"
                + "/sdcard/Android/data/com.lynkco.customer/files/lynkco_session.json\n"
                + "也可用 adb 查看模块日志：\n"
                + "adb logcat -s LynkcoCred");
        help.setTextColor(COLOR_TEXT);
        help.setTextSize(13);
        help.setLineSpacing(0, 1.2f);
        help.setPadding(0, dp(8), 0, 0);
        helpCard.addView(help);
        root.addView(helpCard);

        scroll.addView(root, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        c.setPadding(p, p, p, p);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(COLOR_CARD);
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), 0x11000000);
        c.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(14);
        c.setLayoutParams(lp);
        return c;
    }

    private TextView sectionTitle(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(COLOR_TEXT);
        tv.setTextSize(16);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    private Button actionButton(String text, int color) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(14);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(10));
        b.setBackground(bg);
        LinearLayout.LayoutParams lp;
        if (text.equals("复制 JSON") || text.equals("清空")) {
            lp = new LinearLayout.LayoutParams(0, dp(46), 1f);
            lp.rightMargin = text.equals("复制 JSON") ? dp(8) : 0;
        } else {
            lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
            lp.topMargin = dp(8);
        }
        b.setLayoutParams(lp);
        return b;
    }

    private void refreshUi() {
        boolean enabled = CredStore.isEnabled(this);
        bindingSwitch = true;
        swEnabled.setChecked(enabled);
        bindingSwitch = false;

        boolean guardEnabled = CredStore.isGuardEnabled(this);
        bindingGuard = true;
        swGuard.setChecked(guardEnabled);
        bindingGuard = false;
        String customGuard = CredStore.getGuardScript(this);
        boolean hasCustom = customGuard != null && !customGuard.trim().isEmpty();
        String defaultGuard = readAssetText("frida/kiwi_guard.js");
        tvGuardInfo.setText((guardEnabled ? "守卫状态：已启用" : "守卫状态：已停用")
                + "\n脚本来源：" + (hasCustom
                ? "自定义（" + customGuard.length() + " 字符）"
                : "内置默认（" + defaultGuard.length() + " 字符）")
                + "\n修改后需重启领克 App 生效");

        tvStatus.setText(buildStatusText(enabled));

        long updated = CredStore.getUpdatedAt(this);
        tvUpdated.setText(updated > 0
                ? "最近写入：" + formatTime(updated)
                : "最近写入：暂无");

        String session = CredStore.getSessionJson(this);
        if (session == null || session.trim().isEmpty()) {
            tvCreds.setText("尚未捕获到凭证。\n\n请在 NPatch 管理器中启用本模块并勾选领克作用域，然后使用 NPatch 打包版领克 App 登录。");
        } else {
            tvCreds.setText(formatSession(session));
        }
    }

    private String buildStatusText(boolean enabled) {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        String status = CredStore.getStatusJson(this);
        long statusAt = CredStore.getStatusAt(this);
        boolean loaded = false;
        String process = "";
        String hooks = "";
        if (status != null && !status.trim().isEmpty()) {
            try {
                JSONObject o = new JSONObject(status);
                loaded = o.optBoolean("loaded", false);
                process = o.optString("process", "");
                hooks = o.optString("hooks", "");
            } catch (Throwable ignored) {
            }
        }
        String state = loaded ? "已加载到目标进程" : "尚未在目标进程加载";
        appendBold(sb, state, loaded ? 0xFF16A34A : 0xFFD97706);
        sb.append("\n");
        sb.append("捕获开关：").append(enabled ? "已启用" : "已停用").append("\n");
        if (loaded) {
            if (!process.isEmpty()) {
                sb.append("进程：").append(process).append("\n");
            }
            if (statusAt > 0) {
                sb.append("最近心跳：").append(formatTime(statusAt)).append("\n");
            }
            if (!hooks.isEmpty()) {
                sb.append("Hook：").append(hooks);
            }
        } else {
            sb.append("请安装 NPatch 打包版领克 App 并在管理器中启用本模块、勾选作用域。");
        }
        return sb.toString();
    }

    private static void appendBold(SpannableStringBuilder sb, String text, int color) {
        int start = sb.length();
        sb.append(text);
        int end = sb.length();
        sb.setSpan(new StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new ForegroundColorSpan(color), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private String formatSession(String raw) {
        try {
            JSONObject o = new JSONObject(raw);
            StringBuilder sb = new StringBuilder();
            appendField(sb, "UAA Token", o.optString("uaa_token", ""));
            appendField(sb, "UAA Refresh Token", o.optString("uaa_refresh_token", ""));
            appendField(sb, "UAA Device ID", o.optString("uaa_device_id", ""));
            appendField(sb, "Account ID", o.optString("account_id", ""));
            appendField(sb, "GRIC Access Token", o.optString("gric_access_token", ""));
            appendField(sb, "GRIC Refresh Token", o.optString("gric_refresh_token", ""));
            appendField(sb, "GRIC Device ID", o.optString("gric_device_id", ""));
            appendField(sb, "GRIC User ID", o.optString("gric_user_id", ""));
            long gricExp = o.optLong("gric_expire_at", 0L);
            if (gricExp > 0) {
                appendField(sb, "GRIC 过期时间", formatTime(gricExp));
            }
            return sb.toString().trim();
        } catch (Throwable t) {
            return raw;
        }
    }

    private static void appendField(StringBuilder sb, String label, String value) {
        sb.append(label).append(":\n");
        sb.append(value == null || value.trim().isEmpty() ? "（空）" : value.trim()).append("\n\n");
    }

    private void copyJson() {
        String session = CredStore.getSessionJson(this);
        if (session == null || session.trim().isEmpty()) {
            Toast.makeText(this, "还没有可复制的凭证", Toast.LENGTH_SHORT).show();
            return;
        }
        String pretty = session;
        try {
            pretty = new JSONObject(session).toString(2);
        } catch (Throwable ignored) {
        }
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("lynkco_session.json", pretty));
            Toast.makeText(this, "已复制 JSON 到剪贴板", Toast.LENGTH_SHORT).show();
        }
    }

    private void openGuardScriptEditor() {
        String custom = CredStore.getGuardScript(this);
        final boolean hasCustom = custom != null && !custom.trim().isEmpty();
        String current = hasCustom ? custom : readAssetText("frida/kiwi_guard.js");

        EditText edit = new EditText(this);
        edit.setText(current);
        edit.setTextSize(11);
        edit.setTypeface(Typeface.MONOSPACE);
        edit.setGravity(Gravity.TOP | Gravity.START);
        edit.setHorizontallyScrolling(false);
        edit.setMinLines(12);
        edit.setMaxLines(18);
        int p = dp(12);
        edit.setPadding(p, p, p, p);

        ScrollView wrap = new ScrollView(this);
        wrap.addView(edit);
        int mp = dp(16);
        wrap.setPadding(mp, dp(8), mp, 0);

        new AlertDialog.Builder(this)
                .setTitle("kiwi_guard.js")
                .setView(wrap)
                .setPositiveButton("保存", (d, w) -> {
                    String text = edit.getText().toString();
                    String def = readAssetText("frida/kiwi_guard.js");
                    if (text != null && text.trim().equals(def.trim())) {
                        CredStore.clearGuardScript(this);
                    } else {
                        CredStore.setGuardScript(this, text);
                    }
                    Toast.makeText(this, "已保存，重启领克 App 后生效", Toast.LENGTH_LONG).show();
                    refreshUi();
                })
                .setNeutralButton("恢复默认", (d, w) -> {
                    CredStore.clearGuardScript(this);
                    Toast.makeText(this, "已恢复内置默认脚本，重启领克 App 后生效", Toast.LENGTH_LONG).show();
                    refreshUi();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private String readAssetText(String name) {
        java.io.InputStream in = null;
        try {
            in = getAssets().open(name);
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            return new String(bos.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Throwable t) {
            return "";
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private void openManager() {
        try {
            Intent intent = getPackageManager().getLaunchIntentForPackage("top.nkbe.npatch");
            if (intent == null) {
                Toast.makeText(this, "未安装 NPatch 管理器", Toast.LENGTH_SHORT).show();
                return;
            }
            startActivity(intent);
        } catch (Throwable t) {
            Toast.makeText(this, "打开 NPatch 管理器失败：" + t, Toast.LENGTH_SHORT).show();
        }
    }

    private static String formatTime(long millis) {
        try {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                    .format(new Date(millis));
        } catch (Throwable t) {
            return String.valueOf(millis);
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
