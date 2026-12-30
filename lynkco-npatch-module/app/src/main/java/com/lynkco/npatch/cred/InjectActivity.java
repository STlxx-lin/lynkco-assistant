package com.lynkco.npatch.cred;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Paste a .lynkco_session.json payload and store it as the pending
 * credential-injection source for the Xposed module.
 */
public class InjectActivity extends Activity {

    private static final int COLOR_BG = 0xFFF5F5F7;
    private static final int COLOR_CARD = 0xFFFFFFFF;
    private static final int COLOR_SURFACE = 0xFFF5F5F7;
    private static final int COLOR_BORDER = 0x14111113;
    private static final int COLOR_INK = 0xFF111113;
    private static final int COLOR_INK_SECONDARY = 0x8C111113;
    private static final int COLOR_INK_TERTIARY = 0x57111113;
    private static final int COLOR_ACCENT = 0xFFE8521A;
    private static final int COLOR_DANGER = 0xFFD93025;
    private static final int COLOR_DANGER_TINT = 0x12D93025;
    private static final int COLOR_OK = 0xFF18794E;
    private static final int COLOR_OK_TINT = 0x1418794E;
    private static final int COLOR_WARN = 0xFFB45309;
    private static final int COLOR_WARN_TINT = 0x14B45309;
    private static final int MAX_CONTENT_WIDTH_DP = 560;

    private Typeface mediumTypeface;
    private EditText editJson;
    private TextView tvStatusPill;
    private TextView tvStatusInfo;
    private ScrollView scrollView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mediumTypeface = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        getWindow().setStatusBarColor(COLOR_BG);
        getWindow().setNavigationBarColor(COLOR_BG);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        setContentView(buildUi());
        loadStoredJson();
        refreshStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        scrollView = scroll;
        scroll.setBackgroundColor(COLOR_BG);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int side = contentSideDp();
        root.setPadding(dp(side), dp(16), dp(side), dp(24));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        Button btnBack = button("‹ 返回", 13.5f, COLOR_ACCENT, 0x00000000, 0, false);
        btnBack.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        btnBack.setPadding(0, 0, dp(12), 0);
        btnBack.setOnClickListener(v -> finish());
        topRow.addView(btnBack, new LinearLayout.LayoutParams(0, dp(32), 1f));
        tvStatusPill = pill("未写入", COLOR_INK_TERTIARY, COLOR_SURFACE);
        topRow.addView(tvStatusPill);
        root.addView(topRow);

        TextView title = textView("写入凭证（免登录）", 25, COLOR_INK,
                Typeface.create("sans-serif", Typeface.BOLD));
        title.setLetterSpacing(-0.01f);
        title.setPadding(0, dp(2), 0, 0);
        root.addView(title);

        TextView sub = textView("把 Session JSON 写入领克 App 的 UAA / GRIC 登录态",
                12.5f, COLOR_INK_SECONDARY, Typeface.DEFAULT);
        sub.setLineSpacing(0, 1.35f);
        sub.setPadding(0, dp(4), 0, dp(16));
        root.addView(sub);

        // Status card
        LinearLayout statusCard = card();
        statusCard.addView(sectionTitle("当前状态"));
        tvStatusInfo = textView("", 12.5f, COLOR_INK_SECONDARY, Typeface.DEFAULT);
        tvStatusInfo.setLineSpacing(0, 1.45f);
        tvStatusInfo.setPadding(0, dp(8), 0, 0);
        statusCard.addView(tvStatusInfo);
        root.addView(statusCard);

        // JSON card
        LinearLayout jsonCard = card();
        jsonCard.addView(sectionTitle("Session JSON"));
        TextView jsonHint = textView(
                "至少包含 uaa_token 与 uaa_refresh_token，支持 .lynkco_session.json 或驼峰字段；已捕获的用户信息会在写入时自动合并。",
                12.5f, COLOR_INK_SECONDARY, Typeface.DEFAULT);
        jsonHint.setLineSpacing(0, 1.4f);
        jsonHint.setPadding(0, dp(6), 0, dp(12));
        jsonCard.addView(jsonHint);

        editJson = new EditText(this);
        editJson.setHint("粘贴 Session JSON，例如 {\"uaa_token\":\"bearer...\",\"uaa_refresh_token\":\"bearer...\"}");
        editJson.setHintTextColor(COLOR_INK_TERTIARY);
        editJson.setTextColor(COLOR_INK);
        editJson.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        editJson.setTypeface(Typeface.MONOSPACE);
        editJson.setGravity(Gravity.TOP | Gravity.START);
        editJson.setHorizontallyScrolling(false);
        editJson.setMinLines(9);
        editJson.setMaxLines(14);
        editJson.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editJson.setBackground(rounded(COLOR_SURFACE, 12));
        int p = dp(12);
        editJson.setPadding(p, p, p, p);
        jsonCard.addView(editJson, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout editorActions = new LinearLayout(this);
        editorActions.setOrientation(LinearLayout.HORIZONTAL);
        editorActions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams editorActionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        editorActionsLp.topMargin = dp(8);
        Button btnFill = button("从当前提取凭证填入", 12.5f, COLOR_ACCENT, 0x00000000, 0, false);
        btnFill.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        btnFill.setPadding(0, 0, dp(8), 0);
        btnFill.setOnClickListener(v -> fillFromCurrentSession());
        editorActions.addView(btnFill, new LinearLayout.LayoutParams(0, dp(36), 1f));
        Button btnClearInput = button("清空输入", 12.5f, COLOR_INK_SECONDARY, 0x00000000, 0, false);
        btnClearInput.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        btnClearInput.setPadding(dp(8), 0, 0, 0);
        btnClearInput.setOnClickListener(v -> editJson.setText(""));
        editorActions.addView(btnClearInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));
        jsonCard.addView(editorActions, editorActionsLp);

        root.addView(jsonCard);

        TextView footnote = textView(
                "写入后模块会在领克 App 启动或重启时自动应用；重复写入会覆盖上一次配置。",
                12, COLOR_INK_TERTIARY, Typeface.DEFAULT);
        footnote.setLineSpacing(0, 1.4f);
        footnote.setPadding(dp(4), 0, dp(4), dp(4));
        root.addView(footnote);

        scroll.addView(root, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundColor(COLOR_BG);
        container.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        container.addView(buildBottomBar(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return container;
    }

    private View buildBottomBar() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(COLOR_CARD);
        View topLine = new View(this);
        topLine.setBackgroundColor(COLOR_BORDER);
        wrap.addView(topLine, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 1));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int side = contentSideDp();
        bar.setPadding(dp(side), dp(12), dp(side), dp(12));

        Button btnWrite = button("写入并注入", 14, 0xFFFFFFFF, COLOR_ACCENT, 0, true);
        btnWrite.setOnClickListener(v -> writeInject());
        LinearLayout.LayoutParams writeLp = new LinearLayout.LayoutParams(0, dp(48), 1.5f);
        writeLp.rightMargin = dp(10);
        bar.addView(btnWrite, writeLp);

        Button btnClear = button("清除注入", 13.5f, COLOR_DANGER, COLOR_CARD, COLOR_BORDER, false);
        btnClear.setOnClickListener(v -> confirmClear());
        bar.addView(btnClear, new LinearLayout.LayoutParams(0, dp(48), 1f));

        wrap.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return wrap;
    }

    // ---------------------------------------------------------------------
    // Actions
    // ---------------------------------------------------------------------

    private void loadStoredJson() {
        String stored = CredStore.getInjectSessionJson(this);
        if (stored == null || stored.trim().isEmpty()) {
            return;
        }
        String pretty = stored;
        try {
            pretty = new JSONObject(stored).toString(2);
        } catch (Throwable ignored) {
        }
        editJson.setText(pretty);
    }

    private void fillFromCurrentSession() {
        String session = CredStore.getSessionJson(this);
        if (session == null || session.trim().isEmpty()) {
            Toast.makeText(this, "尚未提取到凭证，请先在首页刷新", Toast.LENGTH_SHORT).show();
            return;
        }
        String pretty = session;
        try {
            JSONObject obj = new JSONObject(session);
            if (pick(obj, "user_data", "uaa_user_data", "userData").isEmpty()) {
                String ud = CredStore.getUserDataJson(this);
                if (ud != null && ud.trim().startsWith("{")) {
                    obj.put("user_data", new JSONObject(ud.trim()));
                }
            }
            pretty = obj.toString(2);
        } catch (Throwable ignored) {
        }
        editJson.setText(pretty);
        Toast.makeText(this, "已填入当前提取的凭证", Toast.LENGTH_SHORT).show();
    }

    private void writeInject() {
        String raw = editJson.getText().toString().trim();
        if (raw.isEmpty()) {
            Toast.makeText(this, "请先粘贴 Session JSON", Toast.LENGTH_SHORT).show();
            return;
        }
        JSONObject obj;
        try {
            obj = new JSONObject(raw);
        } catch (Throwable t) {
            Toast.makeText(this, "JSON 格式无效", Toast.LENGTH_SHORT).show();
            return;
        }
        String token = pick(obj, "uaa_token", "uaaToken", "token", "accessToken");
        String refresh = pick(obj, "uaa_refresh_token", "uaaRefreshToken", "refresh_token", "refreshToken");
        if (token.isEmpty() || refresh.isEmpty()) {
            Toast.makeText(this, "缺少 uaa_token 或 uaa_refresh_token", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            if (pick(obj, "user_data", "uaa_user_data", "userData").isEmpty()) {
                String ud = CredStore.getUserDataJson(this);
                if (ud != null && ud.trim().startsWith("{")) {
                    obj.put("user_data", new JSONObject(ud.trim()));
                }
            }
        } catch (Throwable ignored) {
        }
        CredStore.setInjectSession(this, obj.toString());
        Toast.makeText(this, "已写入凭证，重启领克 App 后生效（无需登录）", Toast.LENGTH_LONG).show();
        refreshStatus();
    }

    private void confirmClear() {
        String stored = CredStore.getInjectSessionJson(this);
        if (stored == null || stored.trim().isEmpty()) {
            Toast.makeText(this, "当前没有已写入的凭证", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("清除注入配置")
                .setMessage("仅清除本 APP 保存的待注入凭证，不会退出领克 App 当前登录态。")
                .setPositiveButton("清除", (d, w) -> {
                    CredStore.clearInjectSession(this);
                    editJson.setText("");
                    Toast.makeText(this, "已清除注入凭证", Toast.LENGTH_SHORT).show();
                    refreshStatus();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void refreshStatus() {
        String json = CredStore.getInjectSessionJson(this);
        boolean has = json != null && !json.trim().isEmpty();
        if (!has) {
            setPill("未写入", COLOR_INK_TERTIARY, COLOR_SURFACE);
            tvStatusInfo.setText("尚未写入凭证。\n粘贴 Session JSON 后点击底部「写入并注入」，模块会在领克 App 启动或重启时自动应用。");
            return;
        }
        long updated = CredStore.getInjectUpdatedAt(this);
        long statusAt = CredStore.getInjectStatusAt(this);
        boolean applied = false;
        String msg = "";
        String account = "";
        try {
            JSONObject st = new JSONObject(CredStore.getInjectStatusJson(this));
            applied = st.optBoolean("applied", false);
            msg = st.optString("message", "");
            account = st.optString("account_id", "");
        } catch (Throwable ignored) {
        }
        boolean hasReport = statusAt > 0 && statusAt >= updated;
        StringBuilder sb = new StringBuilder();
        sb.append("已写入：").append(formatTime(updated));
        if (hasReport) {
            sb.append("\n最近注入：").append(formatTime(statusAt))
                    .append(applied ? " · 成功" : " · 失败");
            if (!msg.isEmpty()) {
                sb.append("\n").append(msg);
            }
            if (!account.isEmpty()) {
                sb.append("\n账户：").append(maskAccount(account));
            }
        } else {
            sb.append("\n等待领克 App 启动 / 重启后自动注入。");
        }
        if (hasReport && applied) {
            setPill("已注入", COLOR_OK, COLOR_OK_TINT);
        } else if (hasReport) {
            setPill("注入失败", COLOR_DANGER, COLOR_DANGER_TINT);
        } else {
            setPill("待生效", COLOR_WARN, COLOR_WARN_TINT);
        }
        tvStatusInfo.setText(sb.toString());
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private static String pick(JSONObject o, String... keys) {
        if (o == null) {
            return "";
        }
        for (String k : keys) {
            try {
                if (o.has(k) && !o.isNull(k)) {
                    Object v = o.opt(k);
                    if (v != null) {
                        String s = String.valueOf(v).trim();
                        if (!s.isEmpty() && !"null".equalsIgnoreCase(s)) {
                            return s;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return "";
    }

    private static String maskAccount(String account) {
        if (account == null) {
            return "";
        }
        if (account.length() <= 8) {
            return account;
        }
        return account.substring(0, 4) + "…" + account.substring(account.length() - 4);
    }

    private void setPill(String text, int fg, int bg) {
        tvStatusPill.setText(text);
        tvStatusPill.setTextColor(fg);
        tvStatusPill.setBackground(rounded(bg, 20));
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        c.setPadding(p, p, p, p);
        GradientDrawable bg = rounded(COLOR_CARD, 16);
        bg.setStroke(1, COLOR_BORDER);
        c.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        c.setLayoutParams(lp);
        return c;
    }

    private TextView sectionTitle(String text) {
        return textView(text, 15, COLOR_INK, mediumTypeface);
    }

    private TextView textView(String text, float sizeSp, int color, Typeface typeface) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        tv.setTextColor(color);
        tv.setTypeface(typeface);
        return tv;
    }

    private TextView pill(String text, int fg, int bg) {
        TextView tv = textView(text, 11, fg, mediumTypeface);
        tv.setLetterSpacing(0.02f);
        tv.setBackground(rounded(bg, 20));
        tv.setPadding(dp(9), dp(4), dp(9), dp(4));
        return tv;
    }

    private Button button(String label, float sizeSp, int textColor,
                          int fillColor, int strokeColor, boolean lightRipple) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        b.setTypeface(mediumTypeface);
        b.setTextColor(textColor);
        b.setLetterSpacing(0.01f);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(8), 0, dp(8), 0);
        b.setGravity(Gravity.CENTER);
        b.setSingleLine(true);
        b.setEllipsize(TextUtils.TruncateAt.END);
        b.setStateListAnimator(null);
        GradientDrawable content = rounded(fillColor, 12);
        if (strokeColor != 0) {
            content.setStroke(1, strokeColor);
        }
        int rippleColor = lightRipple ? 0x33FFFFFF : 0x14111113;
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(rippleColor), content, null));
        return b;
    }

    private GradientDrawable rounded(int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private int contentSideDp() {
        int screenWidthDp = getResources().getConfiguration().screenWidthDp;
        return Math.max(20, (screenWidthDp - MAX_CONTENT_WIDTH_DP) / 2);
    }

    private static String formatTime(long millis) {
        try {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                    .format(new Date(millis));
        } catch (Throwable t) {
            return String.valueOf(millis);
        }
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
