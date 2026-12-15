#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
从 mitmproxy HAR 里提取登录态，喂给 lynkco_sign.py / lynkco_login.py。

HAR 里的 token 有两种：
  - Aliyun SLS 日志 token（authorization: "LOG STS.xxx"）  -> 不要
  - 真实 JWT（authorization: "eyJ..."，三段）            -> 要这个

用法：
    python har_extract.py <har 文件路径> [--save] [--show]
"""

import argparse
import base64
import datetime
import json
import os
import sys

TOKEN_FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                          ".lynkco_token")


def decode_jwt(tok: str) -> dict:
    def seg(s):
        s += "=" * (-len(s) % 4)
        return json.loads(base64.urlsafe_b64decode(s))
    parts = tok.split(".")
    out = {}
    if len(parts) >= 2:
        try:
            out["header"] = seg(parts[0])
            out["payload"] = seg(parts[1])
        except Exception as e:
            out["error"] = str(e)
    return out


def extract(har_path: str) -> dict:
    d = json.load(open(har_path, encoding="utf8", errors="replace"))
    entries = d.get("log", {}).get("entries", [])

    jwt = None
    ctx = {}
    hosts = {}

    for e in entries:
        req = e.get("request", {})
        url = req.get("url", "")
        host = url.split("/")[2] if "://" in url else "?"
        hosts[host] = hosts.get(host, 0) + 1

        for h in req.get("headers", []):
            n, v = h.get("name", "").lower(), h.get("value", "")
            # 真实 JWT：三段，以 eyJ 开头
            if v.startswith("eyJ") and v.count(".") == 2:
                jwt = v
            # 上下文头（取第一个出现的）
            if n.startswith("x-") or n in ("authorization",):
                ctx.setdefault(n, v)

    return {"jwt": jwt, "ctx": ctx, "hosts": hosts,
            "entry_count": len(entries)}


def main():
    ap = argparse.ArgumentParser(description="从 HAR 提取登录态")
    ap.add_argument("har", help="HAR 文件路径")
    ap.add_argument("--save", action="store_true", help="写入 .lynkco_token")
    ap.add_argument("--show", action="store_true", help="打印 token 内容")
    args = ap.parse_args()

    r = extract(args.har)

    print("=" * 56)
    print(f"HAR 条目数：{r['entry_count']}")
    print("=" * 56)

    print("\n域名分布：")
    for h, n in sorted(r["hosts"].items(), key=lambda x: -x[1]):
        print(f"  {n:3}  {h}")

    if not r["jwt"]:
        print("\n没找到 JWT（三段 eyJ 开头的 authorization 头）。")
        print("这个 HAR 可能只抓到隧道流量，没有解密 HTTPS。")
        print("\n注意：Har 里的 CONNECT 条目说明代理没做 MITM 解密，")
        print("想要登录请求体需要在代理上装 CA 证书并让 App 信任。")
        sys.exit(1)

    jwt = r["jwt"]
    dec = decode_jwt(jwt)
    pl = dec.get("payload", {})

    # 社区/签到用的是 UAA token（h5-api.lynkco.com 的 auth 服务签发），
    # 车机服务的是另一个 audience，两者不通。
    aud = pl.get("aud", "")
    iss = pl.get("iss", "")
    usable = aud in ("auth_client_lynkco_phone",) and "gric" in iss
    if usable:
        usable = False   # 车机 token 对社区接口无效，见下方说明

    print("\n" + "=" * 56)
    print("找到 JWT")
    print("=" * 56)
    print(f"长度：{len(jwt)}")
    print(f"alg ：{dec.get('header', {}).get('alg')}")
    print(f"kid ：{dec.get('header', {}).get('kid')}")
    print(f"iss ：{iss}")
    print(f"aud ：{aud}")
    print(f"userId：{pl.get('userId')}")
    print(f"deviceId：{pl.get('deviceId')}")
    print(f"brand：{pl.get('brand')}")
    for k in ("iat", "exp", "nbf"):
        if k in pl:
            print(f"{k:5}：{pl[k]} -> "
                  f"{datetime.datetime.fromtimestamp(pl[k])}")

    if args.show:
        print(f"\n完整 token：\n{jwt}")

    print("\n设备/会话上下文：")
    for k in sorted(r["ctx"]):
        v = r["ctx"][k]
        if k == "authorization":
            continue
        print(f"  {k:28} = {v[:60]}{'...' if len(v) > 60 else ''}")

    # 判断这个 token 能不能用于社区/签到
    print("\n" + "=" * 56)
    if aud == "auth_client_lynkco_phone":
        print("这个 token 不能用于签到")
        print("=" * 56)
        print("""
aud = auth_client_lynkco_phone，iss 是 gric-mid-inner.geely.com，
这是车机服务（gric-hf-api.geely.com）的 token。

社区/签到用的是另一套 UAA token，由 h5-api.lynkco.com 的 auth 服务签发。
实测拿这个 JWT 去打签到接口：
  token 头         -> uaa.oauthAccessToken.not.exist
  Authorization 头 -> 用户未登录

要用签到，需要抓到 UAA token，特征：
  请求头 token / Authorization 打到 app-api-gw-toc.lynkco.com
  或 /auth/user/info 能在 h5-api.lynkco.com 上返回用户信息
""")
        if args.save:
            print("未写入 .lynkco_token（避免用错 token）。")
        sys.exit(3)

    print("token 看起来是社区用的，可以试")
    print("=" * 56)

    if args.save:
        with open(TOKEN_FILE, "w", encoding="utf8") as f:
            json.dump({"token": jwt, "refreshToken": "",
                       "source": "har", "payload": pl},
                      f, ensure_ascii=False, indent=2)
        try:
            os.chmod(TOKEN_FILE, 0o600)
        except Exception:
            pass
        print(f"\n已写入 {TOKEN_FILE}")
        print("现在可以跑：python lynkco_sign.py --status")


if __name__ == "__main__":
    main()
