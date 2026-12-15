#!/usr/bin/env python3
"""
领克 APP (Lynk & Co) GitHub Actions 每日自动签到 / 分享 / 打卡 / 领券脚本

特性：
- 由 Android 客户端 (lynkco-app) 一键加密推送 Session 到 GitHub Actions Secret (LYNKCO_SESSION)
- 自动检查并续期 UAA Token，支持通过 GH_PAT + PyNaCl SealedBox 自动回写最新 Session 到 GitHub Secret
- 早晚双定时幂等执行：每日安全签到 (Native 203760416 + KeyVault SIGN_IN)、分享热爱、领地伙伴打卡（遇极验自动跳过）、免费优惠券一键拉取（永久跳过 Co 积分券）
- 输出 GitHub Step Summary，支持 Bark / Server酱 / PushPlus / 企业微信 / 飞书 / 钉钉 / Telegram 多渠道通知
- 登录态失效时自动在仓库创建/追加告警 Issue，手机重新同步恢复后自动关闭该 Issue
"""

from __future__ import annotations

import argparse
import base64
import datetime as dt
import email.utils
import hashlib
import hmac
import json
import os
import random
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid
from dataclasses import asdict, dataclass
from pathlib import Path
from typing import Any

try:
    import requests as _requests
except ImportError:
    _requests = None

# ======================== UAA Gateway Constants ========================
UAA_APP_KEY = "204644386"
UAA_APP_SECRET = b"QCl7udM3PB9cOIOwquwPglikFQnzJRsX"
UAA_SIG_METHOD = "HmacSHA256"
UAA_SIGN_ORDER = (
    "X-Ca-Key",
    "X-Ca-Nonce",
    "X-Ca-Signature-Method",
    "X-Ca-Timestamp",
)
UAA_SIG_HEADERS_VALUE = "X-Ca-Key,X-Ca-Timestamp,X-Ca-Nonce,X-Ca-Signature-Method"

NATIVE_UAA_APP_KEY = "203760416"
NATIVE_UAA_APP_SECRET = b"e1msl9aqd101gfcjpo873hrs5jg752og"
NATIVE_UAA_APPCODE = "SWGeelyCode"
NATIVE_UAA_USER_AGENT = "ALIYUN-ANDROID-UA"
SIGN_IN_SCENE_CODE = "SIGN_IN"
SIGN_IN_SCENE_PARAMS = '{"path":"/sign/upgrade/secured"}'

HOST_APP_SERVICES = "https://app-services.lynkco.com.cn"
HOST_API_GW_TOC = "https://app-api-gw-toc.lynkco.com"

EXPIRED_ISSUE_TITLE = "[领克自动签到] 登录态已失效，请在手机 App 重新同步"
BEIJING_TZ = dt.timezone(dt.timedelta(hours=8))


def _now_ms() -> int:
    return int(time.time() * 1000)


def _now_bj_str() -> str:
    return dt.datetime.now(BEIJING_TZ).strftime("%Y-%m-%d %H:%M:%S (UTC+8)")


def _env_bool(name: str, default: bool = True) -> bool:
    raw = os.environ.get(name, "").strip().lower()
    if not raw:
        return default
    return raw in ("1", "true", "yes", "on")


def _mask_text(val: str) -> str:
    val = str(val or "").strip()
    if len(val) <= 4:
        return "***"
    return f"{val[:2]}***{val[-2:]}"


def _http_json(
    method: str,
    url: str,
    headers: dict[str, str],
    body_bytes: bytes | None = None,
    timeout: int = 20,
) -> tuple[int, dict[str, Any]]:
    if _requests is not None:
        resp = _requests.request(
            method=method.upper(),
            url=url,
            headers=headers,
            data=body_bytes,
            timeout=timeout,
        )
        try:
            data = resp.json()
            if not isinstance(data, dict):
                data = {"raw": data}
        except Exception:
            data = {"raw": resp.text}
        return resp.status_code, data

    req = urllib.request.Request(url, data=body_bytes, headers=headers, method=method.upper())
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            status = resp.status
            raw = resp.read().decode("utf-8", errors="replace")
    except urllib.error.HTTPError as exc:
        status = exc.code
        raw = exc.read().decode("utf-8", errors="replace")
    try:
        data = json.loads(raw) if raw.strip() else {}
        if not isinstance(data, dict):
            data = {"raw": data}
    except Exception:
        data = {"raw": raw}
    return status, data


# ======================== Session Model ========================
@dataclass
class LynkCoSession:
    uaa_token: str = ""
    uaa_refresh_token: str = ""
    uaa_expire_at: int = 0
    uaa_refresh_expire_at: int = 0
    uaa_device_id: str = ""
    account_id: str = ""
    gric_access_token: str = ""
    gric_refresh_token: str = ""
    gric_expire_at: int = 0
    gric_device_id: str = ""
    gric_user_id: str = ""

    @classmethod
    def from_dict(cls, raw: dict[str, Any]) -> "LynkCoSession":
        return cls(**{k: raw[k] for k in cls.__dataclass_fields__ if k in raw})

    def ensure_device_ids(self) -> None:
        if not self.uaa_device_id:
            self.uaa_device_id = uuid.uuid4().hex
        if not self.gric_device_id:
            self.gric_device_id = str(uuid.uuid4())

    def to_json(self) -> str:
        return json.dumps(asdict(self), ensure_ascii=False, separators=(",", ":"))


# ======================== UAA Signers ========================
def build_uaa_signature(
    method: str,
    url_path: str,
    ts_ms: str | None = None,
    nonce: str | None = None,
) -> tuple[dict[str, str], str]:
    ts = ts_ms or str(_now_ms())
    nc = nonce or str(uuid.uuid4())
    hdr_map = {
        "X-Ca-Key": UAA_APP_KEY,
        "X-Ca-Nonce": nc,
        "X-Ca-Signature-Method": UAA_SIG_METHOD,
        "X-Ca-Timestamp": ts,
    }
    parsed = urllib.parse.urlsplit(url_path)
    if parsed.query:
        kv = urllib.parse.parse_qs(parsed.query, keep_blank_values=True)
        pairs: list[str] = []
        for k in sorted(kv):
            for v in kv[k]:
                pairs.append(f"{k}={v}" if v != "" else k)
        signed_path = f"{parsed.path}?{'&'.join(pairs)}"
    else:
        signed_path = parsed.path

    lines = [method.upper(), "*/*", "", "application/json", ""]
    for k in UAA_SIGN_ORDER:
        lines.append(f"{k}:{hdr_map[k]}")
    lines.append(signed_path)
    sts = "\n".join(lines)
    sig = base64.b64encode(hmac.new(UAA_APP_SECRET, sts.encode("utf-8"), hashlib.sha256).digest()).decode("ascii")
    out = {
        "Accept": "*/*",
        "Content-Type": "application/json",
        "X-Ca-Key": UAA_APP_KEY,
        "X-Ca-Timestamp": ts,
        "X-Ca-Nonce": nc,
        "X-Ca-Signature-Method": UAA_SIG_METHOD,
        "X-Ca-Signature-Headers": UAA_SIG_HEADERS_VALUE,
        "X-Ca-Signature": sig,
    }
    return out, sts


def build_native_uaa_signature(
    method: str,
    url_path: str,
    token: str = "",
    body_bytes: bytes | None = None,
    ts_ms: str | None = None,
    nonce: str | None = None,
    date_header: str | None = None,
) -> tuple[dict[str, str], str]:
    upper_method = method.upper()
    ts = ts_ms or str(_now_ms())
    nc = nonce or str(uuid.uuid4())
    rfc1123_date = date_header or email.utils.formatdate(usegmt=True)
    accept = "application/json; charset=utf-8"

    if upper_method == "GET" or body_bytes is None:
        content_type = "application/x-www-form-urlencoded; charset=utf-8"
        content_md5 = ""
    else:
        content_type = "application/json; charset=utf-8"
        content_md5 = base64.b64encode(hashlib.md5(body_bytes).digest()).decode("ascii")

    signed_map: dict[str, str] = {
        "x-ca-appcode": NATIVE_UAA_APPCODE,
        "x-ca-key": NATIVE_UAA_APP_KEY,
        "x-ca-nonce": nc,
        "x-ca-timestamp": ts,
    }
    if token:
        signed_map["token"] = token

    sig_hdr_keys = sorted(signed_map.keys())
    parsed = urllib.parse.urlsplit(url_path)
    if parsed.query:
        kv = urllib.parse.parse_qs(parsed.query, keep_blank_values=True)
        pairs = []
        for k in sorted(kv):
            for v in kv[k]:
                pairs.append(f"{k}={v}" if v != "" else k)
        signed_path = f"{parsed.path}?{'&'.join(pairs)}"
    else:
        signed_path = parsed.path

    parts = [upper_method, accept, content_md5, content_type, rfc1123_date]
    for k in sig_hdr_keys:
        parts.append(f"{k}:{signed_map[k]}")
    parts.append(signed_path)
    sts = "\n".join(parts)
    sig = base64.b64encode(hmac.new(NATIVE_UAA_APP_SECRET, sts.encode("utf-8"), hashlib.sha256).digest()).decode("ascii")

    out: dict[str, str] = {
        "Accept": accept,
        "Content-Type": content_type,
        "Date": rfc1123_date,
        "Ca_version": "1",
        "User-Agent": NATIVE_UAA_USER_AGENT,
        "X-Ca-Appcode": NATIVE_UAA_APPCODE,
        "X-Ca-Key": NATIVE_UAA_APP_KEY,
        "X-Ca-Nonce": nc,
        "X-Ca-Timestamp": ts,
        "X-Ca-Signature-Headers": ",".join(sig_hdr_keys),
        "X-Ca-Signature": sig,
    }
    if content_md5:
        out["Content-MD5"] = content_md5
    if token:
        out["token"] = token
    return out, sts


def build_scene_signature(
    scene_code: str,
    ts_ms: str,
    nonce: str,
    scene_params: str,
    dynamic_secret: str,
) -> str:
    raw = f"{ts_ms}|{nonce}|{scene_params}|{scene_code}|{dynamic_secret}"
    return hashlib.sha256(raw.encode("utf-8")).hexdigest()


# ======================== LynkCo API Client ========================
class SessionExpiredError(RuntimeError):
    """Raised when UAA token and refreshToken are both invalid/expired."""


class LynkCoRunnerClient:
    def __init__(self, session: LynkCoSession, debug: bool = False):
        self.session = session
        self.debug = debug
        self.session_mutated = False

    def request(
        self,
        host: str,
        method: str,
        path: str,
        body: dict[str, Any] | None = None,
        extra_headers: dict[str, str] | None = None,
        include_token: bool = True,
    ) -> dict[str, Any]:
        sig_headers, _ = build_uaa_signature(method, path)
        headers: dict[str, str] = {
            "User-Agent": (
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 "
                "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
            ),
            "Origin": "https://h5.lynkco.com",
            "Referer": "https://h5.lynkco.com/lynkco3-cordova/index.html",
        }
        headers.update(sig_headers)
        if include_token and self.session.uaa_token:
            headers["token"] = self.session.uaa_token
        if extra_headers:
            headers.update(extra_headers)

        raw_body = None
        if method.upper() != "GET":
            payload_obj = body if body is not None else {}
            raw_body = json.dumps(payload_obj, separators=(",", ":"), ensure_ascii=False).encode("utf-8")

        url = host.rstrip("/") + path
        status, data = _http_json(method, url, headers, raw_body)
        if self.debug:
            print(f"[UAA] {method} {path} -> HTTP {status} | code={data.get('code')}")
        return data

    def native_request(
        self,
        host: str,
        method: str,
        path: str,
        body: dict[str, Any] | None = None,
        extra_headers: dict[str, str] | None = None,
        include_token: bool = True,
        scene_code: str | None = None,
        scene_params: str = "",
        dynamic_secret: str | None = None,
    ) -> dict[str, Any]:
        ts_ms = str(_now_ms())
        nonce = str(uuid.uuid4())
        token = self.session.uaa_token if include_token else ""
        raw_body = None
        if method.upper() != "GET":
            payload_obj = body if body is not None else {}
            raw_body = json.dumps(payload_obj, separators=(",", ":"), ensure_ascii=False).encode("utf-8")

        headers, _ = build_native_uaa_signature(
            method=method,
            url_path=path,
            token=token,
            body_bytes=raw_body,
            ts_ms=ts_ms,
            nonce=nonce,
        )
        if extra_headers:
            headers.update(extra_headers)
        if scene_code and dynamic_secret:
            headers["X-Signature"] = build_scene_signature(scene_code, ts_ms, nonce, scene_params, dynamic_secret)

        url = host.rstrip("/") + path
        status, data = _http_json(method, url, headers, raw_body)
        if self.debug:
            print(f"[UAA-NATIVE] {method} {path} -> HTTP {status} | code={data.get('code')}")
        return data

    def refresh_uaa_token(self) -> bool:
        if not self.session.uaa_refresh_token:
            return False
        self.session.ensure_device_ids()
        qs = urllib.parse.urlencode({
            "refreshToken": self.session.uaa_refresh_token,
            "deviceId": self.session.uaa_device_id,
        })
        res = self.request(
            HOST_APP_SERVICES,
            "GET",
            f"/auth/login/refresh?{qs}",
            extra_headers={"OAUTH": "false", "x-requireToken": "false"},
            include_token=False,
        )
        dto = (res.get("data") or {}).get("centerTokenDto") if isinstance(res.get("data"), dict) else None
        if res.get("code") == "success" and isinstance(dto, dict) and dto.get("token"):
            old_tok = self.session.uaa_token
            old_ref = self.session.uaa_refresh_token
            self.session.uaa_token = dto["token"]
            self.session.uaa_refresh_token = dto.get("refreshToken") or self.session.uaa_refresh_token
            self.session.uaa_expire_at = int(dto.get("expireAt") or 0)
            self.session.uaa_refresh_expire_at = int(dto.get("refreshExpireAt") or 0)
            if self.session.uaa_token != old_tok or self.session.uaa_refresh_token != old_ref:
                self.session_mutated = True
            return True
        return False

    def ensure_uaa_token(self) -> dict[str, Any]:
        if not self.session.uaa_token:
            raise SessionExpiredError("LYNKCO_SESSION 缺少 uaa_token，请先在手机 App 设置页一键同步到 GitHub。")
        if self.session.uaa_expire_at and _now_ms() >= (self.session.uaa_expire_at - 180_000):
            self.refresh_uaa_token()
        probe = self.request(HOST_APP_SERVICES, "GET", "/auth/user/info")
        if probe.get("code") == "success":
            return probe
        if self.refresh_uaa_token():
            probe2 = self.request(HOST_APP_SERVICES, "GET", "/auth/user/info")
            if probe2.get("code") == "success":
                return probe2
            probe = probe2
        raise SessionExpiredError(f"UAA 登录态已失效且续期失败: {probe.get('code')} / {probe.get('message') or probe}")

    # ---------------- 1. 每日安全签到 ----------------
    def fetch_dynamic_secret(self, scene_code: str = SIGN_IN_SCENE_CODE) -> str:
        res = self.native_request(
            HOST_API_GW_TOC,
            "GET",
            "/app/signature/secret",
            extra_headers={"X-Scene-Code": scene_code},
        )
        data = res.get("data") if isinstance(res.get("data"), dict) else {}
        return str(data.get("secret") or "")

    def run_daily_sign(self) -> dict[str, Any]:
        day_info = self.request(HOST_API_GW_TOC, "GET", "/up/api/v1/user/sign/day/info")
        day_data = day_info.get("data") if isinstance(day_info.get("data"), dict) else {}
        if int(day_data.get("signStatus") or 0) == 1:
            return {"status": "skipped", "message": f"今日 ({day_data.get('date', '')}) 已签到，幂等跳过"}

        secret = self.fetch_dynamic_secret(SIGN_IN_SCENE_CODE)
        res: dict[str, Any] = {}
        if secret:
            res = self.native_request(
                HOST_API_GW_TOC,
                "POST",
                "/up/api/v1/user/sign/upgrade/secured",
                body={},
                extra_headers={"use_security": "true"},
                scene_code=SIGN_IN_SCENE_CODE,
                scene_params=SIGN_IN_SCENE_PARAMS,
                dynamic_secret=secret,
            )
            if str(res.get("code")) == "40002":
                secret2 = self.fetch_dynamic_secret(SIGN_IN_SCENE_CODE)
                if secret2:
                    res = self.native_request(
                        HOST_API_GW_TOC,
                        "POST",
                        "/up/api/v1/user/sign/upgrade/secured",
                        body={},
                        extra_headers={"use_security": "true"},
                        scene_code=SIGN_IN_SCENE_CODE,
                        scene_params=SIGN_IN_SCENE_PARAMS,
                        dynamic_secret=secret2,
                    )
        if not res or (str(res.get("code")) not in ("200", "success") and not res.get("success")):
            legacy = self.native_request(
                HOST_API_GW_TOC,
                "POST",
                "/up/api/v1/user/sign/upgrade",
                body={},
                extra_headers={"use_security": "true"},
            )
            if str(legacy.get("code")) in ("200", "success") or legacy.get("success"):
                res = legacy

        ok = str(res.get("code")) in ("200", "success") or bool(res.get("success"))
        if ok:
            return {"status": "ok", "message": "签到成功（Native 203760416 + SIGN_IN）"}
        return {"status": "failed", "message": f"签到失败: {res.get('code')} {res.get('message') or res}"}

    # ---------------- 任务状态查询 ----------------
    def get_task_status_map(self) -> dict[str, bool]:
        """Return mapping of normalized taskName -> completed(bool) across energy & point task lists."""
        status_map: dict[str, bool] = {}
        for path in (
            "/up/api/v1/user/collection/detail/energy",
            "/up/api/v1/user/collection/detail/point",
        ):
            res = self.request(HOST_API_GW_TOC, "GET", path)
            cats = (res.get("data") or {}).get("catalogueList") if isinstance(res.get("data"), dict) else None
            if not isinstance(cats, list):
                continue
            for cat in cats:
                for t in cat.get("taskList") or []:
                    name = str(t.get("taskName") or "").strip()
                    done = int(t.get("taskStatus") or 0) == 1
                    if name:
                        status_map[name] = status_map.get(name, False) or done
        return status_map

    DEFAULT_COMMENT_POOL: tuple[str, ...] = (
        "领克设计质感在线，日常出行好伙伴！",
        "分享很用心，给领克车主点赞！",
        "拍得真不错，领克的颜值和质感一直很能打。",
        "实用分享已收藏，祝一路平安顺畅！",
        "领克社区氛围真好，来支持一下精彩内容！",
        "细节体验写得很真实，感谢车友分享！",
    )

    @staticmethod
    def filter_valid_explore_articles(items: Any) -> list[dict[str, Any]]:
        if not isinstance(items, list):
            return []
        valid: list[dict[str, Any]] = []
        for it in items:
            if not isinstance(it, dict):
                continue
            raw_id = it.get("id")
            if raw_id is None:
                continue
            art_id = str(raw_id).strip()
            if not art_id or art_id.lower() == "null":
                continue
            valid.append(it)
        return valid

    def pick_random_explore_article(self, page_size: int = 20) -> dict[str, Any] | None:
        for page_num in (1, 2):
            feed = self.request(
                HOST_API_GW_TOC,
                "GET",
                f"/app/explore/home-page/v3/list?pageNum={page_num}&pageSize={page_size}",
                include_token=False,
            )
            items = ((feed.get("data") or {}).get("queryResult") or {}).get("items")
            valid = self.filter_valid_explore_articles(items)
            if valid:
                return random.choice(valid)
        return None

    # ---------------- 2. 自动分享热爱 ----------------
    def run_auto_share(self, task_map: dict[str, bool]) -> dict[str, Any]:
        for name, done in task_map.items():
            if "分享热爱" in name and done:
                return {"status": "skipped", "message": "今日「分享热爱」任务已完成，幂等跳过"}

        picked = self.pick_random_explore_article(page_size=20)
        if not picked:
            return {"status": "failed", "message": "未能从探索文章列表获取有效文章"}
        article_id = str(picked["id"]).strip()

        deep = f"lynkco://wx/?routeUrl=/pages/exploration/article/index.js?id={article_id}"
        share_url = (
            "https://h5.lynkco.com/app-h5/dist/web/pages/exploration/article/index.html"
            f"?id={article_id}&isShare={urllib.parse.quote(deep, safe='')}"
        )
        risk_info = json.dumps(
            {
                "openTimeStamp": _now_ms(),
                "shareContentType": 1,
                "shareContentURL": share_url,
            },
            separators=(",", ":"),
            ensure_ascii=False,
        )
        share_code_res = self.request(
            HOST_API_GW_TOC,
            "GET",
            "/app/v1/task/getShareCode",
            extra_headers={
                "use_security": "true",
                "risk_type": "1",
                "appVersion": "4.3.1",
                "risk_request_info": risk_info,
            },
        )
        code_str = str(share_code_res.get("code") or "")
        if "validate" in code_str:
            return {"status": "warn", "message": f"分享码申请触发极验风控 ({code_str})，本次跳过"}

        share_code = str(share_code_res.get("data") or "") if code_str == "success" else ""
        payload = {
            "businessNo": article_id,
            "eventData": {"firstClassification": "文章", "secondClassification": ""},
        }
        rep99 = self.request(HOST_API_GW_TOC, "POST", "/app/v1/task/reporting?type=99", body=payload)
        self.request(
            HOST_API_GW_TOC,
            "POST",
            f"/app/explore/home-page/article/countingservice/add?itemId={article_id}&types=ShareCount",
            body={},
        )
        view_ok = False
        if share_code:
            view_res = self.request(
                HOST_API_GW_TOC,
                "POST",
                f"/app/v1/task/shareReporting?shareCode={urllib.parse.quote(share_code, safe='')}",
                body=payload,
                include_token=False,
            )
            view_ok = view_res.get("code") == "success"

        rep_ok = rep99.get("code") == "success"
        if rep_ok and view_ok:
            return {"status": "ok", "message": f"自动分享 + 模拟浏览完成 (article={article_id})"}
        return {
            "status": "failed",
            "message": f"分享上报异常 (rep99={rep99.get('code')}, shareCode={'ok' if share_code else 'empty'}, view={view_ok})",
        }

    @classmethod
    def resolve_comment_pool(cls, content: str = "", content_b64: str = "") -> list[str]:
        candidates: list[str] = []
        b64 = (content_b64 or "").strip()
        if b64:
            try:
                decoded = base64.b64decode(b64).decode("utf-8")
                candidates = [ln.strip() for ln in decoded.splitlines() if ln.strip()]
            except Exception:
                candidates = []
        if not candidates and content:
            candidates = [ln.strip() for ln in content.splitlines() if ln.strip()]
        return candidates if candidates else list(cls.DEFAULT_COMMENT_POOL)

    # ---------------- 2.5 随机文章自动评论 ----------------
    def run_auto_comment(
        self,
        task_map: dict[str, bool],
        content: str = "",
        content_b64: str = "",
        event_name: str = "",
        event_schedule: str = "",
        primary_cron: str = "",
        only_primary: bool = True,
    ) -> dict[str, Any]:
        for name, done in task_map.items():
            if "评论" in name and done:
                return {"status": "skipped", "message": "今日「评论加精」任务已完成，幂等跳过"}

        if (
            only_primary
            and event_name == "schedule"
            and primary_cron
            and event_schedule
            and event_schedule.strip() != primary_cron.strip()
        ):
            return {"status": "skipped", "message": "补漏时段跳过自动评论（仅主定时执行，防每日重复刷评）"}

        picked = self.pick_random_explore_article(page_size=20)
        if not picked:
            return {"status": "failed", "message": "未能从探索文章列表获取有效文章"}

        article_id = str(picked["id"]).strip()
        picked_title = str(picked.get("title") or "").strip()
        picked_author = str(picked.get("authorId") or "").strip()
        picked_cover = str(picked.get("coverImage") or "").strip()

        detail_res = self.request(
            HOST_API_GW_TOC,
            "GET",
            f"/app/explore/home-page/article/content/{article_id}?typeCode=content",
            include_token=False,
        )
        detail = ((detail_res.get("data") or {}).get("data")) or {}
        if not isinstance(detail, dict):
            detail = {}
        author_id = str(detail.get("authorId") or picked_author or "").strip()
        cover = str(detail.get("videoCover") or detail.get("coverUrl") or picked_cover or "").strip()
        title = str(detail.get("title") or picked_title or "").strip()

        pool = self.resolve_comment_pool(content=content, content_b64=content_b64)
        text = random.choice(pool)
        body = {
            "content": text,
            "insideMessage": {
                "accountId": author_id,
                "param": {
                    "contentType": "文章",
                    "contentTitle": text[:50],
                    "baseContent": cover,
                    "baseType": 1,
                },
            },
            "insideMessageJumpUrl": f"pages/exploration/article/index.js?pageCode=LYNKCO_APP_1019&id={article_id}",
        }
        path = (
            "/app/explore/home-page/comment/create"
            f"?displayParentId=0&isPublishLocation=false&logicalParentId=0"
            f"&relaCode={article_id}&relaTypeCode=content&pageType=2&additionalRelaCode=undefined"
        )
        res = self.request(HOST_API_GW_TOC, "POST", path, body=body)
        code_str = str(res.get("code") or "")
        title_hint = f"《{title[:24]}》({article_id})" if title else f"article={article_id}"
        if code_str == "success":
            return {"status": "ok", "message": f"已随机选文发表评论 ({title_hint})"}
        if "validate" in code_str:
            return {"status": "warn", "message": f"发表评论触发极验风控 ({code_str})，本次跳过"}
        return {"status": "failed", "message": f"发表评论失败 ({title_hint}): {code_str} {res.get('message', '')}".strip()}

    # ---------------- 3. 自动领地伙伴打卡 ----------------
    def run_partner_clockin(self, task_map: dict[str, bool], content: str) -> dict[str, Any]:
        for name, done in task_map.items():
            if "领地" in name and "打卡" in name and done:
                return {"status": "skipped", "message": "今日「打卡领地伙伴」任务已完成，幂等跳过"}

        act_res = self.request(HOST_API_GW_TOC, "GET", "/app/evaluate/partner/clockIn/rule/active", include_token=False)
        if not (act_res.get("code") == "success" and act_res.get("data")):
            return {"status": "skipped", "message": "当前无进行中的领地伙伴打卡活动"}

        plist_res = self.request(
            HOST_API_GW_TOC, "GET", "/app/explore/partner/list?pageNum=1&pageSize=10", include_token=False
        )
        partners = (plist_res.get("data") or {}).get("items") or []
        if not partners:
            return {"status": "failed", "message": "获取领地伙伴列表为空"}

        chosen_id = ""
        for p in partners:
            pid = str(p.get("hbId") or "")
            if not pid:
                continue
            chk = self.request(
                HOST_API_GW_TOC,
                "GET",
                f"/app/evaluate/partner/clockIn/rule/check?hbId={urllib.parse.quote(pid, safe='')}",
            )
            cdata = chk.get("data") if isinstance(chk.get("data"), dict) else {}
            if chk.get("code") == "success" and cdata.get("available"):
                chosen_id = pid
                break

        if not chosen_id:
            return {"status": "warn", "message": "未找到今日可打卡的领地伙伴门店（可能已达日限额）"}

        detail_res = self.request(
            HOST_API_GW_TOC,
            "GET",
            f"/app/explore/partner/detail?hbId={urllib.parse.quote(chosen_id, safe='')}",
            include_token=False,
        )
        detail = detail_res.get("data") if isinstance(detail_res.get("data"), dict) else {}
        if not detail:
            return {"status": "failed", "message": f"获取门店详情失败 (hbId={chosen_id})"}

        hb_name = str(detail.get("hbName") or "")
        lon = str(detail.get("longitude") or "")
        lat = str(detail.get("latitude") or "")
        contacts_res = self.request(
            HOST_API_GW_TOC, "GET", "/app/evaluate/partner/contact?contactCodeStatus=1", include_token=False
        )
        contacts = contacts_res.get("data") if isinstance(contacts_res.get("data"), list) else []
        dimensions = [dict(c, score=100) for c in contacts]

        qr_url = (
            "https://h5.lynkco.com/app-h5/dist/web/pages/club/partners/publishEval/page-publish-eval.html"
            f"?isSign=1&id={chosen_id}&scanType=5"
        )
        risk_info = json.dumps(
            {
                "scanQRCheckInStoreID": chosen_id,
                "scanQRCheckInStoreName": urllib.parse.quote(hb_name, safe=""),
                "scanQRCheckInStoreQRURL": urllib.parse.quote(qr_url, safe=""),
                "scanQRCheckInStoreGPSLongitude": lon,
                "scanQRCheckInStoreGPSLatitude": lat,
                "scanQRCheckInTimeStamp": _now_ms(),
            },
            separators=(",", ":"),
            ensure_ascii=False,
        )
        payload = {
            "assessAttachmentDtos": [],
            "objId": chosen_id,
            "bizDesc": hb_name,
            "content": content,
            "dimensions": dimensions,
            "latitude": lat,
            "longitude": lon,
            "city": str(detail.get("city") or ""),
            "cityCode": str(detail.get("cityCode") or ""),
            "province": str(detail.get("province") or ""),
            "provinceCode": str(detail.get("provinceCode") or ""),
            "cAmount": 0,
        }
        res = self.request(
            HOST_API_GW_TOC,
            "POST",
            "/app/evaluate/partner/clockIn",
            body=payload,
            extra_headers={
                "use_security": "true",
                "risk_type": "3",
                "risk_request_info": risk_info,
            },
        )
        code = str(res.get("code") or "")
        if code in ("success", "200") or res.get("success"):
            return {"status": "ok", "message": f"打卡成功：{hb_name} ({chosen_id})"}
        if "validate" in code:
            return {
                "status": "warn",
                "message": f"门店 {hb_name} 触发极验风控 ({code})，无头环境已跳过（可在手机 App 手动点一次打卡）",
            }
        return {"status": "failed", "message": f"打卡失败 [{hb_name}]: {code} {res.get('message') or res}"}

    # ---------------- 4. 领券中心免费优惠券一键拉取 ----------------
    @staticmethod
    def is_free_claimable_coupon(item: dict[str, Any]) -> bool:
        if int(item.get("couponGetType") or 0) != 1:
            return False
        if int(item.get("integralNumber") or 0) > 0:
            return False
        st = item.get("couponStatusModel") or {}
        disp = item.get("couponDisplayModel") or {}
        if st.get("flagOfAlreadyGet"):
            return False
        if disp:
            return int(disp.get("buttonType") or 0) == 1 and bool(disp.get("buttonEnabled"))
        return bool(st.get("flagOfGet")) and int(st.get("countOfGet") or 0) > 0 and bool(item.get("realReceFlag"))

    def fetch_all_center_coupons(self) -> list[dict[str, Any]]:
        by_id: dict[str, dict[str, Any]] = {}

        def _collect(coupon_type: int | None, flag_rec: bool, sort_type: int) -> None:
            page_no = 1
            cursor = ""
            while page_no <= 10:
                params = [f"sortType={sort_type}"]
                if flag_rec:
                    params.append("flagOfRecommend=true")
                elif coupon_type is not None:
                    params.append(f"couponType={coupon_type}")
                params.extend([f"pageNo={page_no}", "pageSize=20", "backgroundUrlVersion=2"])
                if page_no > 1 and cursor:
                    params.append(f"nextCursor={urllib.parse.quote(cursor, safe='')}")
                res = self.request(HOST_API_GW_TOC, "POST", f"/app/coupon/list?{'&'.join(params)}", body={})
                pdata = res.get("data") if isinstance(res.get("data"), dict) else {}
                rows = pdata.get("data") or []
                for item in rows:
                    cid = str(item.get("id") or "")
                    if cid and cid not in by_id:
                        by_id[cid] = item
                cursor = str(pdata.get("nextCursor") or "")
                total = int(pdata.get("total") or 0)
                if not rows or page_no * 20 >= total:
                    break
                page_no += 1

        _collect(None, True, 3)
        type_res = self.request(HOST_API_GW_TOC, "POST", "/app/coupon/type/list", body={})
        cats = type_res.get("data") if isinstance(type_res.get("data"), list) else []
        for cat in cats:
            if int(cat.get("couponCount") or 0) > 0 and cat.get("id") is not None:
                _collect(int(cat["id"]), False, 1)
        return list(by_id.values())

    def run_pull_free_coupons(self) -> dict[str, Any]:
        items = self.fetch_all_center_coupons()
        paid_count = 0
        claimed: list[str] = []
        ineligible_count = 0
        failed: list[str] = []

        for item in items:
            if int(item.get("couponGetType") or 0) == 2 or int(item.get("integralNumber") or 0) > 0:
                paid_count += 1
                continue
            if not self.is_free_claimable_coupon(item):
                continue
            cid = item.get("id")
            ccode = str(item.get("couponCode") or "")
            cname = str(item.get("couponProductName") or item.get("couponName") or f"#{cid}")
            res = self.request(
                HOST_API_GW_TOC,
                "POST",
                f"/app/coupon/receive?couponId={cid}&couponCode={urllib.parse.quote(ccode, safe='')}",
                body={},
            )
            if res.get("code") == "success":
                claimed.append(cname)
            else:
                msg = str(res.get("message") or res.get("code") or "")
                if "条件" in msg:
                    ineligible_count += 1
                else:
                    failed.append(f"{cname}: {msg}")

        if claimed and not failed:
            detail = f"成功领取 {len(claimed)} 张（{'、'.join(claimed[:5])}）"
            if ineligible_count or paid_count:
                detail += f"；跳过条件不符 {ineligible_count} 张、积分券 {paid_count} 张"
            return {"status": "ok", "message": detail}
        if not claimed and not failed:
            return {
                "status": "skipped",
                "message": f"扫描 {len(items)} 张在架券，无新增符合条件的免费券（跳过条件不符 {ineligible_count} 张、积分券 {paid_count} 张）",
            }
        return {
            "status": "ok" if claimed else "failed",
            "message": f"扫描 {len(items)} 张：领取 {len(claimed)} 张，失败 {len(failed)} 张（{'; '.join(failed[:2])}）",
        }

    # ---------------- 5. 资产摘要 ----------------
    def get_asset_summary(self) -> dict[str, Any]:
        cnt = self.request(HOST_API_GW_TOC, "GET", "/app/setUp/all/count").get("data") or {}
        eng = self.request(HOST_API_GW_TOC, "GET", "/app/energy/myEnergy").get("data") or {}
        cont = self.request(HOST_API_GW_TOC, "GET", "/up/api/v1/userReward/getContinueDaysAndSignCard").get("data") or {}
        return {
            "co_points": cnt.get("pointBalance"),
            "growth": cnt.get("growth"),
            "coupon_count": cnt.get("couponCount"),
            "energy": eng.get("incomePoint") if eng.get("incomePoint") is not None else eng.get("point"),
            "continue_days": cont.get("continueDays"),
            "sign_cards": cont.get("signCardNumber"),
        }


# ======================== GitHub Secrets Write-back & Issues ========================
def encrypt_github_secret(public_key_b64: str, secret_value: str) -> str:
    from nacl import encoding, public

    pub_key = public.PublicKey(public_key_b64.encode("utf-8"), encoding.Base64Encoder())
    sealed_box = public.SealedBox(pub_key)
    encrypted = sealed_box.encrypt(secret_value.encode("utf-8"))
    return base64.b64encode(encrypted).decode("ascii")


def update_github_secret(repo: str, pat: str, secret_name: str, secret_value: str, api_base: str = "https://api.github.com") -> tuple[bool, str]:
    if not (repo and pat and secret_name):
        return False, "未配置 GH_PAT 或 GITHUB_REPOSITORY，跳过回写"
    base = api_base.rstrip("/")
    headers = {
        "Accept": "application/vnd.github+json",
        "Authorization": f"Bearer {pat}",
        "X-GitHub-Api-Version": "2022-11-28",
        "User-Agent": "LynkCo-Auto-Runner",
    }
    st, pk_data = _http_json("GET", f"{base}/repos/{repo}/actions/secrets/public-key", headers)
    if st != 200 or not pk_data.get("key") or not pk_data.get("key_id"):
        return False, f"获取仓库公钥失败: HTTP {st} {pk_data.get('message', '')}"

    try:
        encrypted_b64 = encrypt_github_secret(str(pk_data["key"]), secret_value)
    except Exception as exc:
        return False, f"PyNaCl 加密失败: {exc}"

    put_headers = dict(headers)
    put_headers["Content-Type"] = "application/json"
    body = json.dumps(
        {"encrypted_value": encrypted_b64, "key_id": str(pk_data["key_id"])},
        separators=(",", ":"),
    ).encode("utf-8")
    st2, put_data = _http_json("PUT", f"{base}/repos/{repo}/actions/secrets/{secret_name}", put_headers, body)
    if st2 in (201, 204):
        return True, f"已自动回写续期 Session 到 Secret `{secret_name}`"
    return False, f"回写 Secret 失败: HTTP {st2} {put_data.get('message', '')}"


def sync_expiry_issue(
    repo: str,
    gh_token: str,
    expired: bool,
    detail_msg: str,
    api_base: str = "https://api.github.com",
) -> str:
    if not (repo and gh_token):
        return ""
    base = api_base.rstrip("/")
    headers = {
        "Accept": "application/vnd.github+json",
        "Authorization": f"Bearer {gh_token}",
        "X-GitHub-Api-Version": "2022-11-28",
        "User-Agent": "LynkCo-Auto-Runner",
        "Content-Type": "application/json",
    }
    st, issues_raw = _http_json(
        "GET",
        f"{base}/repos/{repo}/issues?state=open&per_page=30",
        headers,
    )
    existing_num: int | None = None
    items = issues_raw.get("raw") if isinstance(issues_raw.get("raw"), list) else []
    if st == 200:
        for it in items:
            if isinstance(it, dict) and it.get("title") == EXPIRED_ISSUE_TITLE and "pull_request" not in it:
                existing_num = int(it["number"])
                break

    if expired:
        body_md = (
            f"检测到领克登录态失效，自动签到已暂停。\n\n"
            f"- **时间**：{_now_bj_str()}\n"
            f"- **详情**：`{detail_msg}`\n\n"
            f"### 恢复方法\n"
            f"1. 打开手机端 **领克签到助手 (`lynkco-app`)**，确认已处于登录状态；\n"
            f"2. 进入右上角「设置」→「GitHub 自动签到云同步」→ 点击 **「一键同步到 GitHub」**；\n"
            f"3. 下次定时或手动触发成功后，本 Issue 将自动关闭。"
        )
        if existing_num is not None:
            _http_json(
                "POST",
                f"{base}/repos/{repo}/issues/{existing_num}/comments",
                headers,
                json.dumps({"body": body_md}, ensure_ascii=False).encode("utf-8"),
            )
            return f"已在已有告警 Issue #{existing_num} 追加提醒"
        st_c, created = _http_json(
            "POST",
            f"{base}/repos/{repo}/issues",
            headers,
            json.dumps({"title": EXPIRED_ISSUE_TITLE, "body": body_md}, ensure_ascii=False).encode("utf-8"),
        )
        if st_c == 201 and created.get("number"):
            return f"已创建失效告警 Issue #{created['number']}"
        return f"创建告警 Issue 失败 (HTTP {st_c})"

    # Recovery: close existing expired issue if open
    if existing_num is not None:
        _http_json(
            "POST",
            f"{base}/repos/{repo}/issues/{existing_num}/comments",
            headers,
            json.dumps(
                {"body": f"登录态已恢复正常（{_now_bj_str()}），自动关闭本告警 Issue。"},
                ensure_ascii=False,
            ).encode("utf-8"),
        )
        _http_json(
            "PATCH",
            f"{base}/repos/{repo}/issues/{existing_num}",
            headers,
            json.dumps({"state": "closed"}).encode("utf-8"),
        )
        return f"已自动关闭历史失效告警 Issue #{existing_num}"
    return ""


# ======================== Multi-Channel Notifications ========================
def send_notifications(title: str, content_md: str) -> list[str]:
    sent: list[str] = []

    bark_url = os.environ.get("BARK_URL", "").strip()
    if bark_url:
        try:
            url = bark_url.rstrip("/")
            body = json.dumps({"title": title, "body": content_md, "group": "LynkCo"}, ensure_ascii=False).encode("utf-8")
            st, _ = _http_json("POST", url, {"Content-Type": "application/json; charset=utf-8"}, body)
            sent.append(f"Bark(HTTP {st})")
        except Exception as exc:
            sent.append(f"Bark(ERR:{exc})")

    sc_key = os.environ.get("SERVERCHAN_SENDKEY", "").strip()
    if sc_key:
        try:
            form = urllib.parse.urlencode({"title": title, "desp": content_md}).encode("utf-8")
            st, _ = _http_json(
                "POST",
                f"https://sctapi.ftqq.com/{sc_key}.send",
                {"Content-Type": "application/x-www-form-urlencoded"},
                form,
            )
            sent.append(f"ServerChan(HTTP {st})")
        except Exception as exc:
            sent.append(f"ServerChan(ERR:{exc})")

    pp_token = os.environ.get("PUSHPLUS_TOKEN", "").strip()
    if pp_token:
        try:
            body = json.dumps(
                {"token": pp_token, "title": title, "content": content_md, "template": "markdown"},
                ensure_ascii=False,
            ).encode("utf-8")
            st, _ = _http_json("POST", "https://www.pushplus.plus/send", {"Content-Type": "application/json"}, body)
            sent.append(f"PushPlus(HTTP {st})")
        except Exception as exc:
            sent.append(f"PushPlus(ERR:{exc})")

    wecom = os.environ.get("WECOM_WEBHOOK", "").strip()
    if wecom:
        try:
            body = json.dumps({"msgtype": "markdown", "markdown": {"content": f"### {title}\n{content_md}"}}, ensure_ascii=False).encode("utf-8")
            st, _ = _http_json("POST", wecom, {"Content-Type": "application/json"}, body)
            sent.append(f"WeCom(HTTP {st})")
        except Exception as exc:
            sent.append(f"WeCom(ERR:{exc})")

    feishu = os.environ.get("FEISHU_WEBHOOK", "").strip()
    if feishu:
        try:
            body = json.dumps({"msg_type": "text", "content": {"text": f"{title}\n\n{content_md}"}}, ensure_ascii=False).encode("utf-8")
            st, _ = _http_json("POST", feishu, {"Content-Type": "application/json"}, body)
            sent.append(f"Feishu(HTTP {st})")
        except Exception as exc:
            sent.append(f"Feishu(ERR:{exc})")

    dingtalk = os.environ.get("DINGTALK_WEBHOOK", "").strip()
    if dingtalk:
        try:
            body = json.dumps(
                {"msgtype": "markdown", "markdown": {"title": title, "text": f"### {title}\n{content_md}"}},
                ensure_ascii=False,
            ).encode("utf-8")
            st, _ = _http_json("POST", dingtalk, {"Content-Type": "application/json"}, body)
            sent.append(f"DingTalk(HTTP {st})")
        except Exception as exc:
            sent.append(f"DingTalk(ERR:{exc})")

    tg_token = os.environ.get("TG_BOT_TOKEN", "").strip()
    tg_chat = os.environ.get("TG_CHAT_ID", "").strip()
    if tg_token and tg_chat:
        try:
            body = json.dumps({"chat_id": tg_chat, "text": f"{title}\n\n{content_md}"}, ensure_ascii=False).encode("utf-8")
            st, _ = _http_json("POST", f"https://api.telegram.org/bot{tg_token}/sendMessage", {"Content-Type": "application/json"}, body)
            sent.append(f"Telegram(HTTP {st})")
        except Exception as exc:
            sent.append(f"Telegram(ERR:{exc})")

    ntfy_url = os.environ.get("NTFY_URL", "").strip()
    if ntfy_url:
        try:
            ntfy_headers = {
                "Content-Type": "text/plain; charset=utf-8",
                "Title": "LynkCo Auto Check-in",
                "Tags": "car,white_check_mark",
                "Markdown": "yes",
            }
            ntfy_token = os.environ.get("NTFY_TOKEN", "").strip()
            if ntfy_token:
                ntfy_headers["Authorization"] = f"Bearer {ntfy_token}"
            st, _ = _http_json("POST", ntfy_url, ntfy_headers, f"{title}\n\n{content_md}".encode("utf-8"))
            sent.append(f"ntfy(HTTP {st})")
        except Exception as exc:
            sent.append(f"ntfy(ERR:{exc})")

    return sent


def write_step_summary(md: str) -> None:
    summary_file = os.environ.get("GITHUB_STEP_SUMMARY", "").strip()
    if summary_file:
        with open(summary_file, "a", encoding="utf-8") as f:
            f.write(md + "\n")


# ======================== Offline Self-test ========================
def run_selftest() -> int:
    # 1. Native UAA GET vector
    hdr_get, _ = build_native_uaa_signature(
        method="GET",
        url_path="/up/api/v1/user/sign/day/info",
        token="bearer00000000-0000-4000-8000-000000000001",
        ts_ms="1797222291841",
        nonce="9d9cbc2c-c045-49a2-a4b1-2defd3c2aba5",
        date_header="Mon, 14 Dec 2026 04:24:51 GMT",
    )
    assert hdr_get["X-Ca-Signature"] == "i2fa8HI5f5Do8OLKwO1DL+2dIUvFSkYId/6mg5EZFE8="

    # 2. KeyVault SIGN_IN dynamic scene signature vector
    scene_sig = build_scene_signature(
        scene_code=SIGN_IN_SCENE_CODE,
        ts_ms="1797222291841",
        nonce="9d9cbc2c-c045-49a2-a4b1-2defd3c2aba5",
        scene_params=SIGN_IN_SCENE_PARAMS,
        dynamic_secret="3ab54e5e3187b1024f89792f6291a20f",
    )
    assert scene_sig == "d83701be408d3dcc17ba0c5c5de96edd034f56e613dc94412477c627f870d6ed"

    # 3. Free vs Co-point coupon filter
    free_item = {
        "couponGetType": 1,
        "integralNumber": 0,
        "couponStatusModel": {"flagOfAlreadyGet": False, "flagOfGet": True, "countOfGet": 10},
        "couponDisplayModel": {"buttonType": 1, "buttonEnabled": True},
        "realReceFlag": True,
    }
    paid_item = dict(free_item, couponGetType=2, integralNumber=500)
    assert LynkCoRunnerClient.is_free_claimable_coupon(free_item) is True
    assert LynkCoRunnerClient.is_free_claimable_coupon(paid_item) is False

    # 4. Explore article list valid filter (skip null-id UGC dynamics)
    mixed_feed = [
        {"id": "2128813715481563136", "title": "有效文章 A", "origin": 1},
        {"id": None, "ugcId": "8421249882580452039", "title": None, "origin": 2},
        {"id": "null", "title": "无效占位"},
        {"id": "2129620379755556864", "title": "有效文章 B", "origin": 1},
    ]
    valid_articles = LynkCoRunnerClient.filter_valid_explore_articles(mixed_feed)
    assert [a["id"] for a in valid_articles] == ["2128813715481563136", "2129620379755556864"]

    # 4.5 Custom comment pool resolution (Base64 multi-line + default fallback)
    custom_b64 = base64.b64encode("自定义文案一\n\n自定义文案二".encode("utf-8")).decode("ascii")
    assert LynkCoRunnerClient.resolve_comment_pool(content_b64=custom_b64) == ["自定义文案一", "自定义文案二"]
    assert len(LynkCoRunnerClient.resolve_comment_pool()) >= 3

    # 5. PyNaCl SealedBox round-trip test
    from nacl import encoding, public

    sk = public.PrivateKey.generate()
    pk_b64 = sk.public_key.encode(encoding.Base64Encoder).decode("ascii")
    ct_b64 = encrypt_github_secret(pk_b64, '{"uaa_token":"bearer-test"}')
    plain = public.SealedBox(sk).decrypt(base64.b64decode(ct_b64)).decode("utf-8")
    assert plain == '{"uaa_token":"bearer-test"}'

    print("SELFTEST PASS: UAA H5/Native(203760416) + KeyVault SIGN_IN + Coupon Guard + PyNaCl SealedBox 全部通过。")
    return 0


# ======================== Main Entrypoint ========================
def main() -> int:
    parser = argparse.ArgumentParser(description="领克 GitHub Actions 每日自动任务运行器")
    parser.add_argument("--session", type=Path, help="本地测试会话文件路径（优先读取环境变量 LYNKCO_SESSION）")
    parser.add_argument("--no-jitter", action="store_true", help="跳过随机延迟")
    parser.add_argument("--debug", action="store_true", help="打印详细调试日志")
    parser.add_argument("--selftest", action="store_true", help="运行离线加密与逻辑自检")
    args = parser.parse_args()

    if args.selftest:
        return run_selftest()

    max_jitter = int(os.environ.get("MAX_JITTER_SECONDS", "120") or "0")
    if not args.no_jitter and not _env_bool("SKIP_JITTER", False) and max_jitter > 0:
        delay_sec = random.randint(0, max_jitter)
        print(f"[JITTER] 随机等待 {delay_sec} 秒防整点风控...")
        time.sleep(delay_sec)

    raw_session = os.environ.get("LYNKCO_SESSION", "").strip()
    if not raw_session and args.session and args.session.exists():
        raw_session = args.session.read_text(encoding="utf-8").strip()

    repo = os.environ.get("GITHUB_REPOSITORY", "").strip()
    gh_pat = os.environ.get("GH_PAT", "").strip()
    gh_token = os.environ.get("GITHUB_TOKEN", "").strip() or gh_pat
    secret_name = os.environ.get("LYNKCO_SECRET_NAME", "LYNKCO_SESSION").strip() or "LYNKCO_SESSION"

    if not raw_session:
        msg = "未找到 LYNKCO_SESSION 环境变量（请在手机 App 设置页点击「一键同步到 GitHub」）。"
        print(f"[ERROR] {msg}")
        write_step_summary(f"## 领克自动任务失败\n\n- 时间：{_now_bj_str()}\n- 原因：{msg}")
        send_notifications("领克自动签到失败（缺少 Session）", msg)
        return 1

    try:
        sess = LynkCoSession.from_dict(json.loads(raw_session))
    except Exception as exc:
        msg = f"LYNKCO_SESSION JSON 解析失败: {exc}"
        print(f"[ERROR] {msg}")
        write_step_summary(f"## 领克自动任务失败\n\n- 原因：`{msg}`")
        return 1

    client = LynkCoRunnerClient(sess, debug=args.debug or _env_bool("DEBUG", False))

    try:
        user_probe = client.ensure_uaa_token()
    except SessionExpiredError as exc:
        err_msg = str(exc)
        print(f"[EXPIRED] {err_msg}")
        issue_note = sync_expiry_issue(repo, gh_token, expired=True, detail_msg=err_msg)
        md = (
            f"## 领克自动任务：登录态已失效\n\n"
            f"- **时间**：{_now_bj_str()}\n"
            f"- **原因**：`{err_msg}`\n"
            f"- **Issue**：{issue_note or '未配置 GITHUB_TOKEN'}\n\n"
            f"请打开手机端 **领克签到助手** 重新登录后点击「一键同步到 GitHub」。"
        )
        write_step_summary(md)
        send_notifications("领克登录态失效，请手机重新同步", md)
        return 2

    user_data = user_probe.get("data") if isinstance(user_probe.get("data"), dict) else {}
    display_name = _mask_text(str(user_data.get("displayName") or user_data.get("id") or "车主"))

    enable_sign = _env_bool("ENABLE_SIGN", True)
    enable_share = _env_bool("ENABLE_SHARE", True)
    enable_comment = _env_bool("ENABLE_COMMENT", False)
    enable_coupons = _env_bool("ENABLE_COUPONS", True)
    enable_partner = _env_bool("ENABLE_PARTNER_CLOCKIN", True)
    comment_content = os.environ.get("COMMENT_CONTENT", "").strip()
    comment_content_b64 = os.environ.get("COMMENT_CONTENT_B64", "").strip()
    comment_primary_cron = os.environ.get("COMMENT_PRIMARY_CRON", "").strip()
    comment_only_primary = _env_bool("COMMENT_ONLY_PRIMARY", True)
    event_name = os.environ.get("GITHUB_EVENT_NAME", "").strip()
    event_schedule = os.environ.get("GITHUB_EVENT_SCHEDULE", "").strip()
    partner_content = os.environ.get("PARTNER_CLOCKIN_CONTENT", "环境不错，领克车主到店打卡体验很好！").strip()

    results: list[tuple[str, dict[str, Any]]] = []

    if enable_sign:
        results.append(("每日安全签到", client.run_daily_sign()))

    task_map = client.get_task_status_map() if (enable_share or enable_comment or enable_partner) else {}

    if enable_share:
        results.append(("分享热爱任务", client.run_auto_share(task_map)))

    if enable_comment:
        results.append(
            (
                "随机文章评论",
                client.run_auto_comment(
                    task_map,
                    content=comment_content,
                    content_b64=comment_content_b64,
                    event_name=event_name,
                    event_schedule=event_schedule,
                    primary_cron=comment_primary_cron,
                    only_primary=comment_only_primary,
                ),
            )
        )

    if enable_partner:
        results.append(("领地伙伴打卡", client.run_partner_clockin(task_map, partner_content)))

    if enable_coupons:
        results.append(("免费优惠券拉取", client.run_pull_free_coupons()))

    assets = client.get_asset_summary()

    # Session write-back if refreshed
    writeback_note = "本次未触发 Token 轮转，无需回写"
    if client.session_mutated:
        if args.session and args.session.exists():
            args.session.write_text(sess.to_json(), encoding="utf-8")
        ok_wb, msg_wb = update_github_secret(repo, gh_pat, secret_name, sess.to_json())
        writeback_note = msg_wb if ok_wb else f"回写跳过/失败：{msg_wb}"

    # Close any previously opened expiry issue on recovery
    issue_recovery = sync_expiry_issue(repo, gh_token, expired=False, detail_msg="")

    # Build report
    icon_map = {"ok": "成功", "skipped": "跳过", "warn": "提示", "failed": "失败"}
    lines = [
        f"## 领克每日自动任务报告",
        f"",
        f"- **执行时间**：{_now_bj_str()}",
        f"- **账号**：`{display_name}`",
        f"- **当前资产**：Co 积分 `{assets.get('co_points')}` | 能量体 `{assets.get('energy')}` | 成长值 `{assets.get('growth')}` | 优惠券 `{assets.get('coupon_count')}` | 连续签到 `{assets.get('continue_days')}` 天（补签卡 `{assets.get('sign_cards')}`）",
        f"- **会话保活**：{writeback_note}",
    ]
    if issue_recovery:
        lines.append(f"- **告警恢复**：{issue_recovery}")
    lines.extend(["", "| 任务项 | 状态 | 结果说明 |", "| --- | --- | --- |"])
    has_hard_fail = False
    for title_item, r in results:
        st = str(r.get("status") or "unknown")
        if st == "failed":
            has_hard_fail = True
        lines.append(f"| {title_item} | {icon_map.get(st, st)} | {r.get('message', '')} |")

    report_md = "\n".join(lines)
    print(report_md)
    write_step_summary(report_md)

    notif_title = "领克每日自动任务完成" if not has_hard_fail else "领克自动任务部分失败"
    sent = send_notifications(notif_title, report_md)
    if sent:
        print(f"[NOTIFY] {', '.join(sent)}")

    return 1 if has_hard_fail else 0


if __name__ == "__main__":
    sys.exit(main())
