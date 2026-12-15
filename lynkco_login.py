#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
领克 APP 登录 —— 获取 accessToken

与 lynkco_sign.py 共用同一套阿里云网关 HMAC-SHA256 签名。

auth 服务：https://h5-api.lynkco.com   （路径带 /auth 前缀）

────────────────────────────────────────────────────────────
接口实测状态
────────────────────────────────────────────────────────────
  GET  /auth/login/verifycode/image?mobile=         可用，返回 base64 JPEG
  POST /auth/login/mobileCodeLogin?mobile=&verificationCode=
                                                    可用，参数走 query
  POST /auth/login/sliding/sendSms                 需滑块 challenge，JSON body
  POST /auth/login/sliding/login?username=&password=&challenge=
                                                    需滑块 challenge
  POST /auth/login/onekey/mobileLogin              需运营商 oneid accessToken
  POST /auth/login/thirdparty/login                需第三方类型字段
  GET  /auth/user/info                             可用，校验 token
  POST /auth/login/sendSms                         502，上游已下线
  POST /auth/login/refresh                         502，上游已下线

────────────────────────────────────────────────────────────
滑块验证（极验 Geetest v4）
────────────────────────────────────────────────────────────
抓包确认滑块服务是 captcha4.geely.com（极验 v4 域名）。
APK 里带 libgtcore.so + gt_core + gt_gid3，是极验 SDK。
服务端拿到 challenge 后回调极验后端校验 —— 传假值返回
  {"code":"sliding.check.error","message":"极验校验错误"}

sliding/sendSms 的 body 是严格 DTO，字段全集实测只有 3 个：
  mobile, challenge, appId
多传任何其它字段都会返回 "请求体格式错误"
（已逐个试过 43 个候选字段名，包括 geetest_validate / seccode / gt 等，全部被拒）

所以滑块 token 只通过单个 challenge 字段传递。

本脚本不做滑块自动破解 —— 那是专门拦自动化的安全控件。
需要你自己过一次滑块，把 challenge 交给脚本（和手动输验证码同理）。
challenge 的获取方式见文件末尾。

────────────────────────────────────────────────────────────
用法
────────────────────────────────────────────────────────────
  # 1) 已有滑块 challenge，发短信
  python lynkco_login.py --send-sms --mobile 138xxxxxxxx --challenge <challenge>

  # 2) 短信验证码登录（验证码从短信里拿）
  python lynkco_login.py --sms --mobile 138xxxxxxxx --code 123456

  # 3) 滑块 + 密码登录
  python lynkco_login.py --pwd --mobile 138xxxxxxxx --password xxx --challenge <challenge>

  # 4) 校验 token
  python lynkco_login.py --check

登录成功后 token 存到 .lynkco_token，签到脚本自动读取。
"""

import argparse
import base64
import json
import os
import sys

import requests

from lynkco_sign import build_signature

AUTH_HOST = "https://h5-api.lynkco.com"
APP_ID = "30000090"          # officialClientId，见 APK 字符串
TOKEN_FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                          ".lynkco_token")


class AuthClient:
    def __init__(self, host: str = AUTH_HOST, debug: bool = False):
        self.host = host.rstrip("/")
        self.debug = debug
        self.session = requests.Session()
        self.session.headers.update({
            "User-Agent": "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 "
                          "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36",
            "Origin": "https://h5.lynkco.com",
            "Referer": "https://h5.lynkco.com/lynkco3-cordova/index.html",
        })

    def _req(self, method: str, path: str, body: bytes = b"",
             extra: dict = None, token: str = None):
        """
        签名规则与签到一致。
        auth 接口的参数走 query，query 必须参与签名（build_signature 内部处理）。
        """
        headers, sts = build_signature(method, path)
        headers["token"] = token or ""
        if extra:
            headers.update(extra)

        url = self.host + path
        if self.debug:
            print(f"\n--- {method} {url}")
            print(f"--- string_to_sign ---\n{sts}\n----------------------")

        if method.upper() == "GET":
            r = self.session.get(url, headers=headers, timeout=20)
        else:
            r = self.session.post(url, headers=headers, data=body, timeout=20)

        if self.debug:
            print(f"--- HTTP {r.status_code}")
            print(f"--- body: {r.text[:800]}")

        try:
            return r.status_code, r.json()
        except Exception:
            return r.status_code, {"code": "http-%d" % r.status_code,
                                   "message": r.text[:400]}

    # ---------------- 无需滑块

    def get_image_captcha(self, mobile: str):
        """图形验证码。返回 (base64 jpeg, 原始响应)。"""
        _, r = self._req("GET", f"/auth/login/verifycode/image?mobile={mobile}")
        if str(r.get("code")) == "success" and r.get("data"):
            return r["data"], r
        return None, r

    def sms_login(self, mobile: str, verification_code: str):
        """短信验证码登录。参数走 query。"""
        path = (f"/auth/login/mobileCodeLogin"
                f"?mobile={mobile}&verificationCode={verification_code}")
        return self._req("POST", path)

    def user_info(self, token: str):
        return self._req("GET", "/auth/user/info", token=token)

    # ---------------- 需要滑块

    def send_sms(self, mobile: str, challenge: str, app_id: str = APP_ID):
        """
        发短信验证码。JSON body，严格 DTO，只能是这三个字段：
          mobile, challenge, appId
        challenge 需先过极验滑块拿到。
        """
        body = {"mobile": mobile, "challenge": challenge, "appId": app_id}
        return self._req("POST", "/auth/login/sliding/sendSms",
                         body=json.dumps(body, ensure_ascii=False).encode())

    def pwd_login(self, username: str, password: str, challenge: str):
        """滑块 + 密码登录。参数走 query。"""
        path = (f"/auth/login/sliding/login"
                f"?username={username}&password={password}&challenge={challenge}")
        return self._req("POST", path)

    # ---------------- 其它

    def onekey_login(self, access_token: str, body: dict = None):
        """阿里一键登录，需运营商返回的 oneid accessToken。"""
        b = dict(body or {})
        b["accessToken"] = access_token
        return self._req("POST", "/auth/login/onekey/mobileLogin",
                         body=json.dumps(b, ensure_ascii=False).encode())

    def thirdparty_login(self, body: dict):
        return self._req("POST", "/auth/login/thirdparty/login",
                         body=json.dumps(body, ensure_ascii=False).encode())


# ---------------------------------------------------------------- token 存取

def save_token(data: dict, path: str = TOKEN_FILE) -> str:
    token = data.get("accessToken") or data.get("token") or ""
    refresh = data.get("refreshToken") or ""
    with open(path, "w", encoding="utf8") as f:
        json.dump({"token": token, "refreshToken": refresh, "raw": data},
                  f, ensure_ascii=False, indent=2)
    try:
        os.chmod(path, 0o600)
    except Exception:
        pass
    return token


def load_token(path: str = TOKEN_FILE) -> str:
    if not os.path.exists(path):
        return ""
    try:
        with open(path, encoding="utf8") as f:
            return json.load(f).get("token", "")
    except Exception:
        return ""


def extract_token(resp: dict) -> dict:
    """从登录响应里挖 token 字段，兼容多层嵌套。"""
    if not isinstance(resp, dict):
        return {}
    for key in ("data", "result"):
        inner = resp.get(key)
        if isinstance(inner, dict):
            hit = extract_token(inner)
            if hit:
                return hit
    if any(k in resp for k in ("accessToken", "token", "refreshToken")):
        return resp
    return {}


def explain_slider():
    print("""
滑块 challenge 怎么拿
─────────────────────
滑块是极验 v4（captcha4.geely.com），SDK 在 App 原生层（libgtcore.so），
captchaId 在加壳后的 dex 里，静态读不出来。

前提：代理要做 MITM 解密。
如果 HAR 里全是 CONNECT 条目，说明代理只做了隧道转发、没解密 HTTPS，
抓不到请求体 —— 需要在代理上装 CA 证书，并让 App 信任它。

可行做法：
  1) mitmproxy 装好 CA，在 App 登录页手动拖一次滑块，
     从 /auth/login/sliding/sendSms 的请求体里复制 challenge
  2) 同一个 HAR 里找打到 app-api-gw-toc.lynkco.com 的请求，
     请求头的 token 字段就是社区用的 UAA token

注意：抓到的 token 要看 audience。
  aud = auth_client_lynkco_phone  ->  车机 token，签到用不了
  社区用的是 h5-api.lynkco.com auth 服务签发的 UAA token

拿到 challenge 后：
  python lynkco_login.py --send-sms --mobile 138xxxxxxxx --challenge <challenge>
  python lynkco_login.py --sms --mobile 138xxxxxxxx --code 123456
""")


# ---------------------------------------------------------------- 主流程

def main():
    ap = argparse.ArgumentParser(
        description="领克 APP 登录获取 token",
        formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--host", default=AUTH_HOST)
    ap.add_argument("--mobile", help="手机号")
    ap.add_argument("--code", help="短信验证码（不给则交互输入）")
    ap.add_argument("--challenge", help="极验滑块 challenge")
    ap.add_argument("--app-id", default=APP_ID, help=f"appId，默认 {APP_ID}")
    ap.add_argument("--password", help="登录密码")

    ap.add_argument("--send-sms", action="store_true",
                    help="发短信验证码（需 --challenge）")
    ap.add_argument("--sms", action="store_true", help="短信验证码登录")
    ap.add_argument("--pwd", action="store_true", help="滑块+密码登录")
    ap.add_argument("--check", action="store_true", help="校验 token")
    ap.add_argument("--token", help="要校验的 token（默认读 .lynkco_token）")
    ap.add_argument("--explain", action="store_true", help="说明滑块 challenge 获取方式")
    ap.add_argument("--debug", action="store_true")
    args = ap.parse_args()

    if args.explain:
        explain_slider()
        return

    c = AuthClient(host=args.host, debug=args.debug)

    # ---- 校验 token
    if args.check:
        token = args.token or load_token()
        if not token:
            print("没有 token 可校验，先登录。", file=sys.stderr)
            sys.exit(2)
        _, r = c.user_info(token)
        print(f"{json.dumps(r, ensure_ascii=False)[:400]}")
        ok = str(r.get("code")) in ("success", "200")
        print("token 有效" if ok else "token 无效或已过期")
        sys.exit(0 if ok else 1)

    # ---- 发短信
    if args.send_sms:
        if not args.mobile:
            print("需要 --mobile", file=sys.stderr)
            sys.exit(2)
        if not args.challenge:
            print("需要 --challenge（极验滑块 token）", file=sys.stderr)
            explain_slider()
            sys.exit(2)
        http, r = c.send_sms(args.mobile, args.challenge, args.app_id)
        print(f"[{http}] {json.dumps(r, ensure_ascii=False)[:500]}")
        if str(r.get("code")) == "sliding.check.error":
            print("\n滑块校验未通过（极验校验错误）。challenge 无效或已过期。")
            sys.exit(1)
        if str(r.get("code")) in ("success", "200"):
            print("\n短信已发送，去收验证码，然后：")
            print(f"  python lynkco_login.py --sms --mobile {args.mobile} --code <验证码>")
        return

    # ---- 短信登录
    if args.sms:
        if not args.mobile:
            print("需要 --mobile", file=sys.stderr)
            sys.exit(2)

        img, _ = c.get_image_captcha(args.mobile)
        if img:
            out = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                               "captcha.jpg")
            try:
                with open(out, "wb") as f:
                    f.write(base64.b64decode(img))
                print(f"图形验证码已保存：{out}")
            except Exception as e:
                print(f"(验证码保存失败：{e})")

        code_str = args.code
        if not code_str:
            print("\n发短信需要先过滑块：")
            print(f"  python lynkco_login.py --send-sms --mobile {args.mobile} "
                  f"--challenge <challenge>")
            print("拿到短信后回到这里。\n")
            code_str = input("请输入收到的短信验证码：").strip()

        if not code_str:
            print("未输入验证码。", file=sys.stderr)
            sys.exit(2)

        http, r = c.sms_login(args.mobile, code_str)
        print(f"\n[{http}] {json.dumps(r, ensure_ascii=False)[:600]}")

        if str(r.get("code")) not in ("success", "200"):
            print("\n登录失败。")
            sys.exit(1)

        tok = extract_token(r)
        if not tok:
            print("响应里没找到 token 字段。", file=sys.stderr)
            sys.exit(1)

        token = save_token(tok)
        print(f"\n登录成功，token 已保存到 {TOKEN_FILE}")
        print(f"accessToken: {token[:24]}...")
        print("\n现在可以直接跑：python lynkco_sign.py")
        return

    # ---- 密码登录
    if args.pwd:
        if not args.mobile or not args.password:
            print("需要 --mobile 和 --password", file=sys.stderr)
            sys.exit(2)
        if not args.challenge:
            print("需要 --challenge（极验滑块 token）", file=sys.stderr)
            explain_slider()
            sys.exit(2)
        http, r = c.pwd_login(args.mobile, args.password, args.challenge)
        print(f"[{http}] {json.dumps(r, ensure_ascii=False)[:500]}")
        if str(r.get("code")) == "sliding.check.error":
            print("\n滑块校验未通过。challenge 无效或已过期。")
            sys.exit(1)
        if str(r.get("code")) not in ("success", "200"):
            print("\n登录失败。")
            sys.exit(1)
        tok = extract_token(r)
        if tok:
            token = save_token(tok)
            print(f"\n登录成功，token 已存 {TOKEN_FILE}")
            print(f"accessToken: {token[:24]}...")
        return

    ap.print_help()


if __name__ == "__main__":
    main()
