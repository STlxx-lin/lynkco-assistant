#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
领克 APP 社区签到 —— Python 实现

还原自 lynkco-64-v4.3.3.apk 内的 H5 bundle：
  h5.lynkco.com/lynkco3-cordova/static/js/index.4d909587.js
      模块 2b4d (接口定义)  /  模块 4d8d (buildApiSigature 签名)
  h5.lynkco.com/lynkco3-cordova/static/js/pages-sign-index.6e04bb25.js
      pages-sign-index 组件 (sign / getSignStatus / supplementSign)

网关：https://app-api-gw-toc.lynkco.com
签名：阿里云 API 网关 HMAC-SHA256

用法：
    export LYNKCO_TOKEN="你的 accessToken"
    python lynkco_sign.py              # 查状态 + 签到
    python lynkco_sign.py --status     # 只查状态
    python lynkco_sign.py --debug      # 打印签名串和完整响应
    python lynkco_sign.py --selftest   # 不联网，自检签名实现
"""

import argparse
import base64
import hashlib
import hmac
import json
import os
import random
import sys
import time
import urllib.parse

import requests

# ---------------------------------------------------------------- 常量

HOST = "https://app-api-gw-toc.lynkco.com"
HOST_UAT = "https://app-api-gw-toc-uat.lynkco-test.com"

APP_KEY = "204644386"                               # X-Ca-Key
APP_SECRET = b"QCl7udM3PB9cOIOwquwPglikFQnzJRsX"    # HMAC 密钥（bundle 内明文）
SIG_METHOD = "HmacSHA256"

# 签名串里请求头的顺序 = JS 里 h 对象的插入序
SIGN_ORDER = [
    "X-Ca-Key",
    "X-Ca-Nonce",
    "X-Ca-Signature-Method",
    "X-Ca-Timestamp",
]
# X-Ca-Signature-Headers 的值（JS 里是硬编码字符串拼接，顺序与上面不同）
SIG_HEADERS_VALUE = "X-Ca-Key,X-Ca-Timestamp,X-Ca-Nonce,X-Ca-Signature-Method"

# 接口路径
P_SIGN_STATUS = "/up/api/v1/user/sign/day/info"               # GET  今日签到状态
P_SIGN_DATE = "/up/api/v1/user/sign/sign/info"                # POST 日历签到状态
P_SIGN_V2 = "/up/api/v1/user/sign/upgrade/secured"            # POST 签到（>=4.3.0）
P_SIGN_V1 = "/up/api/v1/user/sign/upgrade"                    # POST 签到（旧版）
P_SUPPLEMENT = "/up/api/v1/user/sign/supplementSign"          # POST 补签
P_365 = "/up/api/v1/user/sign/365DisplayInfo"                 # GET  365 展示信息
P_CONTINUE = "/up/api/v1/userReward/getContinueDaysAndSignCard"
P_TASK_LIST = "/up/api/v1/userReward/getTaskList"
P_TIP_CFG = "/up/api/v1/userSignTip/getTipConfig"


# ---------------------------------------------------------------- 签名

def gen_nonce() -> str:
    """
    还原 JS：
      ("xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx").replace(/[xy]/g, function(e){
        var n = 16*Math.random()|0;
        return (e === "x" ? n : 3 & n | 8).toString(16)
      })
    """
    out = []
    for ch in "xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx":
        if ch in "xy":
            n = random.getrandbits(4) & 0xF
            out.append(format(n if ch == "x" else ((3 & n) | 8), "x"))
        else:
            out.append(ch)
    return "".join(out)


def _signed_query(url_path: str) -> str:
    """
    还原 JS 里 p() 对 url 的处理：
      - 取 "?" 前的部分做 base
      - query 逐项 decodeURIComponent 后放进 Map
      - 按 key 升序拼 "k=v"（值为空则只留 key）
    注意：签名用解码后的值，实际请求 URL 用编码后的值。
    """
    base = url_path.split("?")[0]
    if "?" not in url_path:
        return url_path

    params = {}
    for kv in url_path.split("?", 1)[1].split("&"):
        if not kv:
            continue
        if "=" in kv:
            k, v = kv.split("=", 1)
            params[k] = urllib.parse.unquote(v) if v else v
        else:
            params[k] = kv

    if not params:
        return url_path

    qs = "&".join(
        f"{k}={params[k]}" if params[k] else k
        for k in sorted(params)
    )
    return f"{base}?{qs}"


def build_signature(method: str, url_path: str,
                    content_type: str = "application/json",
                    accept: str = "*/*",
                    nonce: str = None, timestamp: str = None):
    """
    还原 bundle 模块 4d8d 的 buildApiSigature()。

    待签串（\\n 连接）：
        METHOD
        Accept
        ""                     # Content-MD5 占位
        Content-Type
        ""                     # JS 多出来的一个空串，照原样保留
        X-Ca-Key:...
        X-Ca-Nonce:...
        X-Ca-Signature-Method:...
        X-Ca-Timestamp:...
        <path?sortedQuery>

    签名 = base64(HMAC-SHA256(待签串, APP_SECRET))

    返回 (headers, string_to_sign)
    """
    headers = {
        "X-Ca-Key": APP_KEY,
        "X-Ca-Nonce": nonce or gen_nonce(),
        "X-Ca-Signature-Method": SIG_METHOD,
        "X-Ca-Timestamp": timestamp or str(int(time.time() * 1000)),
    }

    parts = [method.upper(), accept, "", content_type, ""]
    for h in SIGN_ORDER:
        parts.append(f"{h}:{headers[h]}")
    parts.append(_signed_query(url_path))

    string_to_sign = "\n".join(parts)
    signature = base64.b64encode(
        hmac.new(APP_SECRET, string_to_sign.encode("utf-8"), hashlib.sha256).digest()
    ).decode()

    out = dict(headers)
    out["X-Ca-Signature-Headers"] = SIG_HEADERS_VALUE
    out["X-Ca-Signature"] = signature
    out["Content-Type"] = content_type
    out["Accept"] = accept
    return out, string_to_sign


# ---------------------------------------------------------------- 客户端

class LynkCoClient:
    def __init__(self, token: str, host: str = HOST, debug: bool = False):
        self.token = token
        self.host = host.rstrip("/")
        self.debug = debug
        self.session = requests.Session()
        self.session.headers.update({
            "User-Agent": "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 "
                          "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36",
            "Origin": "https://h5.lynkco.com",
            "Referer": "https://h5.lynkco.com/lynkco3-cordova/index.html",
        })

    def request(self, method: str, path: str, body: dict = None,
                query: dict = None, extra_headers: dict = None):
        body = body or {}

        url_path = path
        if query:
            url_path = f"{path}?{urllib.parse.urlencode(query)}"

        sig_headers, sts = build_signature(method, url_path)

        headers = dict(sig_headers)
        headers["token"] = self.token        # H5 侧统一用 token 头带 accessToken
        if extra_headers:
            headers.update(extra_headers)

        url = self.host + url_path
        if self.debug:
            print(f"\n--- {method} {url}")
            print(f"--- string_to_sign ---\n{sts}\n----------------------")

        if method.upper() == "GET":
            resp = self.session.get(url, headers=headers, timeout=20)
        else:
            payload = json.dumps(body, separators=(",", ":"),
                                 ensure_ascii=False).encode("utf-8")
            resp = self.session.post(url, headers=headers, data=payload, timeout=20)

        if self.debug:
            print(f"--- HTTP {resp.status_code}")
            print(f"--- body: {resp.text[:1500]}")

        try:
            return resp.json()
        except Exception:
            return {"code": str(resp.status_code), "message": resp.text[:500]}

    # ---------------- 业务接口

    def get_sign_status(self):
        """今日是否已签。data.signStatus == 1 表示已签。"""
        return self.request("GET", P_SIGN_STATUS)

    def get_sign_date_info(self, start_ms: int, end_ms: int):
        """日历签到状态，毫秒时间戳。"""
        return self.request("POST", P_SIGN_DATE,
                            {"startDate": start_ms, "endDate": end_ms})

    def do_sign_v2(self):
        """>= 4.3.0 的签到接口，带 use_security 和 X-Scene-Code。"""
        return self.request("POST", P_SIGN_V2, {},
                            extra_headers={"use_security": "true",
                                           "X-Scene-Code": "SIGN_IN"})

    def do_sign_v1(self):
        return self.request("POST", P_SIGN_V1, {},
                            extra_headers={"use_security": "true"})

    def supplement_sign(self, date_ms: int):
        return self.request("POST", P_SUPPLEMENT, {"date": date_ms},
                            extra_headers={"use_security": "true"})

    def get_continue_days(self):
        return self.request("GET", P_CONTINUE)

    def get_task_list(self):
        return self.request("GET", P_TASK_LIST)

    def get_365_display(self):
        return self.request("GET", P_365)


# ---------------------------------------------------------------- 自检

def selftest() -> int:
    """不联网，验证签名算法与 bundle 里的原版 JS 一致。"""
    import re
    import subprocess
    import tempfile

    here = os.path.dirname(os.path.abspath(__file__))
    verifier = os.path.join(here, "out", "work", "verify_sig.js")
    if not os.path.exists(verifier):
        print("找不到 verify_sig.js（需要在 out/work 下跑过 verify_sig.js）")
        return 2

    out = subprocess.run(["node", verifier], capture_output=True, text=True,
                         cwd=os.path.dirname(verifier))
    if out.returncode != 0:
        print("JS 侧运行失败：\n" + out.stderr[:1500])
        return 1

    data = json.loads(out.stdout.strip().splitlines()[-1])

    cases = [
        ("POST", P_SIGN_V2),
        ("GET", P_SIGN_STATUS),
        ("POST", P_SIGN_DATE),
        ("GET", "/up/api/v1/user/task/status?taskId=123&zz=1"),
        ("GET", "/up/api/v1/user/task/status?b=2&a=%E7%AD%BE%E5%88%B0"),
    ]
    ok = True
    for method, path in cases:
        want = data[path]
        got, sts = build_signature(method, path,
                                   nonce=want["nonce"],
                                   timestamp=want["timestamp"])
        same_sts = (sts == want["string_to_sign"])
        same_sig = (got["X-Ca-Signature"] == want["X-Ca-Signature"])
        mark = "OK  " if (same_sts and same_sig) else "FAIL"
        if not (same_sts and same_sig):
            ok = False
        print(f"[{mark}] {method} {path}")
        if not same_sts:
            print("  待签串不一致")
            print("  JS: " + repr(want["string_to_sign"]))
            print("  PY: " + repr(sts))
        if not same_sig:
            print(f"  JS sig: {want['X-Ca-Signature']}")
            print(f"  PY sig: {got['X-Ca-Signature']}")

    print("\n自检结果：" + ("全部通过" if ok else "存在不一致"))
    return 0 if ok else 1


# ---------------------------------------------------------------- 主流程

def is_signed(resp: dict) -> bool:
    data = resp.get("data") or {}
    return isinstance(data, dict) and data.get("signStatus") == 1


def main():
    ap = argparse.ArgumentParser(description="领克 APP 社区自动签到")
    ap.add_argument("--token", help="accessToken（默认读环境变量 LYNKCO_TOKEN）")
    ap.add_argument("--host", default=HOST, help=f"网关域名，默认 {HOST}")
    ap.add_argument("--status", action="store_true", help="只查状态，不签到")
    ap.add_argument("--debug", action="store_true", help="打印签名串和完整响应")
    ap.add_argument("--selftest", action="store_true", help="不联网，自检签名实现")
    args = ap.parse_args()

    if args.selftest:
        sys.exit(selftest())

    token = args.token or os.environ.get("LYNKCO_TOKEN")
    if not token:
        # 读 lynkco_login.py 存下的 token
        token_file = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                  ".lynkco_token")
        if os.path.exists(token_file):
            try:
                with open(token_file, encoding="utf8") as f:
                    token = json.load(f).get("token", "")
            except Exception:
                token = ""
    if not token:
        print("缺少 accessToken。三种方式：", file=sys.stderr)
        print("  1) python lynkco_login.py --sms --mobile 138xxxx  先登录", file=sys.stderr)
        print("  2) export LYNKCO_TOKEN='你的token'", file=sys.stderr)
        print("  3) python lynkco_sign.py --token '你的token'", file=sys.stderr)
        sys.exit(2)

    c = LynkCoClient(token, host=args.host, debug=args.debug)

    print("=" * 56)
    print("领克社区签到")
    print("=" * 56)

    # 1. 查今日状态
    r = c.get_sign_status()
    code = str(r.get("code"))
    if code != "200":
        print(f"[状态查询失败] code={code} message={r.get('message')}")
        if code in ("401", "user-not-login", "user-login-invalid-expired") \
                or "oauthAccessToken" in str(r.get("message", "")):
            print("→ accessToken 无效或已过期，需要重新获取（见文件末尾说明）")
        print(json.dumps(r, ensure_ascii=False, indent=2)[:800])
        sys.exit(1)

    already = is_signed(r)
    print(f"今日状态：{'已签到' if already else '未签到'}")

    # 2. 连续天数 / 补签卡
    try:
        rc = c.get_continue_days()
        if str(rc.get("code")) == "200":
            d = rc.get("data") or {}
            print(f"连续签到：{d.get('continueDays')} 天，"
                  f"补签卡：{d.get('signCardNumber')} 张")
    except Exception as e:
        print(f"(连续天数查询失败：{e})")

    if args.status or already:
        print("\n无需签到，退出。")
        return

    # 3. 签到
    print("\n开始签到 ...")
    rs = c.do_sign_v2()
    code = str(rs.get("code"))

    if code != "200":
        print(f"[签到失败] code={code} message={rs.get('message')}")
        if code in ("401", "user-not-login", "user-login-invalid-expired") \
                or "oauthAccessToken" in str(rs.get("message", "")):
            print("→ accessToken 无效或已过期，需要重新获取")
        else:
            print("→ 签到 POST 在 APP 里走 SWNetworkPlugin（原生层签名），")
            print("  H5 层签名可能不被接受。用 --debug 看网关返回的具体错误。")
        print(json.dumps(rs, ensure_ascii=False, indent=2)[:1000])
        sys.exit(1)

    data = rs.get("data") or {}
    print("[签到成功]")
    print(f"  今日首次签到：{data.get('todayFirstSign')}")
    for k in ("continueDays", "signCardNumber", "point", "rewardList"):
        if k in data:
            print(f"  {k}: {data[k]}")

    # 4. 顺带拉一下任务列表
    try:
        rt = c.get_task_list()
        if str(rt.get("code")) == "200":
            tasks = rt.get("data") or []
            print(f"\n签到任务（{len(tasks)} 个）：")
            for t in tasks[:8]:
                print(f"  - {t.get('taskName', t.get('name', '?'))} "
                      f"进度 {t.get('taskProcess')}")
    except Exception:
        pass


if __name__ == "__main__":
    main()
