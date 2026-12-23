#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
从虎扑 APK 中提取「精确广告规则」候选。

做的事：
  1. 扫描 classes*.dex 里的类型描述符 -> 全部类名
  2. 用 Patterns.kt 的同一套判定逻辑筛出「疑似广告类」
  3. 解析 resources.arsc 的字符串池 -> 资源名 id，筛出广告位名
  4. 报告当前规则表里哪些 SDK 类真的存在于这个 APK（命中/未命中）
  5. 检查「广告」「跳过」等关键文案是否存在

用法：
  python extract_ad_rules.py <apk路径> [-o 输出目录]

输出：
  <输出目录>/sdk-hit.txt          规则表里命中的 SDK 类
  <输出目录>/sdk-miss.txt         规则表里未命中（可删）的 SDK 类
  <输出目录>/hupu-ad-classes.txt  虎扑自身的疑似广告类
  <输出目录>/ad-res-names.txt     疑似广告位资源名
  <输出目录>/pool-all.txt         资源字符串池全量（调试用）
"""

import argparse
import os
import re
import sys
import zipfile
from collections import Counter

# ---------------- 与 Patterns.kt 保持一致的判定规则 ----------------

AD_PACKAGES = [
    "com.bytedance.sdk.openadsdk", "com.pangle", "com.qq.e", "com.tencent.gdt",
    "com.kwad", "com.baidu.mobads", "com.anythink", "com.mbridge", "com.sigmob",
    "com.jd.ad", "com.ciba", "com.qumeng", "com.umeng.ads", "com.hupu.ad",
]

STRONG = [
    "splashad", "nativeexpress", "expressad", "feedad", "bannerad", "interstitialad",
    "rewardvideo", "drawad", "adwrapper", "adproxy", "adloader", "admanager",
    "adlayout", "adslot", "adsdk",
]

SIMPLE_AD = re.compile(r"^(Ads?|AD)[A-Z]")

ID_SEGMENTS = {
    "ad", "ads", "adv", "advert", "adview", "banner", "splash",
    "promotion", "promoted", "guanggao", "tuiguang", "feedad", "adcard", "adtag",
}

STRONG_ID = [
    "splash_ad", "ad_container", "ad_layout", "ad_card", "adcard", "feed_ad",
    "ad_banner", "banner_ad", "bottom_ad", "top_ad", "native_ad", "express_ad", "ad_view",
]

SDK_CLASSES = [
    "com.bytedance.sdk.openadsdk.TTAdSdk",
    "com.bytedance.sdk.openadsdk.TTAdNative",
    "com.bytedance.sdk.openadsdk.TTAdManager",
    "com.bytedance.sdk.openadsdk.TTSplashAd",
    "com.bytedance.sdk.openadsdk.TTNativeExpressAd",
    "com.bytedance.sdk.openadsdk.TTFeedAd",
    "com.bytedance.sdk.openadsdk.TTNativeAd",
    "com.bytedance.sdk.openadsdk.TTDrawFeedAd",
    "com.bytedance.sdk.openadsdk.TTFullScreenVideoAd",
    "com.bytedance.sdk.openadsdk.TTRewardVideoAd",
    "com.bytedance.sdk.openadsdk.TTBannerAd",
    "com.qq.e.comm.managers.GDTADManager",
    "com.qq.e.ads.NativeAbstractAD",
    "com.qq.e.ads.nativ.NativeExpressAD",
    "com.qq.e.ads.nativ.NativeUnifiedAD",
    "com.qq.e.ads.splash.SplashAD",
    "com.qq.e.ads.banner2.UnifiedBannerView",
    "com.qq.e.ads.interstitial2.UnifiedInterstitialAD",
    "com.qq.e.ads.rewardvideo.RewardVideoAD",
    "com.qq.e.ads.dfa.GDTAppDialog",
    "com.kwad.sdk.api.KsAdSDK",
    "com.kwad.sdk.api.KsSplashScreenAd",
    "com.kwad.sdk.api.KsNativeAd",
    "com.kwad.sdk.api.KsFeedAd",
    "com.kwad.sdk.api.KsRewardVideoAd",
    "com.kwad.sdk.api.KsFullScreenVideoAd",
    "com.kwad.sdk.api.KsDrawAd",
    "com.baidu.mobads.sdk.api.SplashAd",
    "com.baidu.mobads.sdk.api.BaiduNativeManager",
    "com.baidu.mobads.sdk.api.BannerAd",
    "com.baidu.mobads.sdk.api.ExpressInterstitialAd",
    "com.baidu.mobads.sdk.api.RewardVideoAd",
    "com.baidu.mobads.sdk.api.NativeResponse",
    "com.anythink.core.api.ATAdManager",
    "com.anythink.splashad.api.ATSplashAd",
    "com.anythink.nativead.api.ATNative",
    "com.anythink.rewardvideo.api.ATRewardVideoAd",
    "com.anythink.interstitial.api.ATInterstitial",
    "com.mbridge.msdk.out.MBridgeSDK",
    "com.mbridge.msdk.out.MBMultiStateNativeAd",
    "com.mbridge.msdk.newout.RewardVideoHandler",
    "com.mbridge.msdk.out.SplashAd",
    "com.sigmob.windad.WindAds",
    "com.sigmob.windad.rewardVideo.RewardVideoAd",
    "com.sigmob.windad.splash.WindSplashAd",
    "com.jd.ad.sdk.dl.AdSdkManager",
    "com.ciba.wholeworld.CibaAd",
]

SYS_PREFIX = ("android.", "androidx.", "java.", "kotlin.", "kotlinx.", "dalvik.")


def is_ad_class(name):
    if not name or name.startswith(SYS_PREFIX):
        return False
    n = name.lower()
    if any(k in n for k in STRONG):
        return True
    if any(n.startswith(p) for p in AD_PACKAGES):
        return True
    simple = name.rsplit(".", 1)[-1]
    return bool(SIMPLE_AD.match(simple))


def is_ad_res_name(entry):
    if not entry or len(entry) > 48:
        return False
    n = entry.lower()
    if any(k in n for k in STRONG_ID):
        return True
    return any(seg in ID_SEGMENTS for seg in re.split(r"[_\-.]+", n))


# ---------------- dex ----------------

DEX_TYPE = re.compile(rb"L([A-Za-z0-9_$/]{2,240});")
DEX_ASCII = re.compile(rb"[\x20-\x7e]{5,120}")


def scan_dex(blob):
    classes = set()
    strings = set()
    for m in DEX_TYPE.finditer(blob):
        try:
            s = m.group(1).decode("ascii")
        except UnicodeDecodeError:
            continue
        classes.add(s.replace("/", "."))
    for m in DEX_ASCII.finditer(blob):
        strings.add(m.group(0).decode("ascii", "replace"))
    return classes, strings


def contains_bytes(blob, text):
    return text.encode("utf-8") in blob


# ---------------- resources.arsc ----------------

def u16(b, o):
    return int.from_bytes(b[o:o + 2], "little")


def u32(b, o):
    return int.from_bytes(b[o:o + 4], "little")


def parse_string_pool(data, off, header_size, size):
    out = []
    try:
        count = u32(data, off + 8)
        flags = u32(data, off + 16)
        strings_start = u32(data, off + 20)
    except IndexError:
        return out
    utf8 = bool(flags & (1 << 8))
    offs_base = off + header_size
    data_base = off + strings_start
    for i in range(count):
        if offs_base + 4 * i + 4 > off + size:
            break
        p = data_base + u32(data, offs_base + 4 * i)
        if p >= off + size:
            continue
        try:
            if utf8:
                n1 = data[p]
                p += 1
                if n1 & 0x80:
                    n1 = ((n1 & 0x7F) << 8) | data[p]
                    p += 1
                n2 = data[p]
                p += 1
                if n2 & 0x80:
                    n2 = ((n2 & 0x7F) << 8) | data[p]
                    p += 1
                out.append(data[p:p + n1].decode("utf-8", "replace"))
            else:
                n = u16(data, p)
                if n & 0x8000:
                    n = ((n & 0x7FFF) << 16) | u16(data, p + 2)
                    p += 4
                else:
                    p += 2
                out.append(data[p:p + n * 2].decode("utf-16-le", "replace"))
        except (IndexError, UnicodeDecodeError):
            continue
    return out


def walk_chunks(data, start, end, pools, depth=0):
    if depth > 6:
        return
    off = start
    guard = 0
    while off + 8 <= end and guard < 100000:
        guard += 1
        ctype = u16(data, off)
        header_size = u16(data, off + 2)
        size = u32(data, off + 4)
        if size < 8 or off + size > end:
            break
        if ctype == 0x0001:
            pools.extend(parse_string_pool(data, off, header_size, size))
        elif ctype == 0x0002:          # RES_TABLE_TYPE
            walk_chunks(data, off + header_size, off + size, pools, depth + 1)
        elif ctype == 0x0200:          # RES_TABLE_PACKAGE_TYPE
            walk_chunks(data, off + header_size, off + size, pools, depth + 1)
        off += size


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("apk")
    ap.add_argument("-o", "--out", default="rules")
    args = ap.parse_args()

    if not os.path.isfile(args.apk):
        print("找不到 APK: " + args.apk)
        return 1
    os.makedirs(args.out, exist_ok=True)

    all_classes = set()
    all_strings = set()
    dex_blobs = []

    with zipfile.ZipFile(args.apk) as z:
        names = z.namelist()
        dex_names = sorted(n for n in names if re.fullmatch(r"classes\d*\.dex", n))
        print("[*] dex 数量: %d" % len(dex_names))
        for n in dex_names:
            blob = z.read(n)
            dex_blobs.append(blob)
            c, s = scan_dex(blob)
            all_classes |= c
            all_strings |= s
        arsc = z.read("resources.arsc") if "resources.arsc" in names else None

    print("[*] dex 类名总数: %d" % len(all_classes))

    # 1) 规则表命中情况
    hit, miss = [], []
    for c in SDK_CLASSES:
        (hit if c in all_classes else miss).append(c)
    with open(os.path.join(args.out, "sdk-hit.txt"), "w", encoding="utf-8") as f:
        f.write("\n".join(hit) + "\n")
    with open(os.path.join(args.out, "sdk-miss.txt"), "w", encoding="utf-8") as f:
        f.write("\n".join(miss) + "\n")

    # 2) 疑似广告类
    ad_classes = sorted(c for c in all_classes if is_ad_class(c))
    with open(os.path.join(args.out, "hupu-ad-classes.txt"), "w", encoding="utf-8") as f:
        f.write("\n".join(ad_classes) + "\n")

    pkg_stat = Counter(".".join(c.split(".")[:3]) for c in ad_classes)

    # 3) 资源名
    res_names = []
    if arsc:
        pools = []
        walk_chunks(arsc, 0, len(arsc), pools)
        pools = sorted(set(pools))
        with open(os.path.join(args.out, "pool-all.txt"), "w", encoding="utf-8") as f:
            f.write("\n".join(pools) + "\n")
        res_names = sorted(n for n in pools if is_ad_res_name(n))
        with open(os.path.join(args.out, "ad-res-names.txt"), "w", encoding="utf-8") as f:
            f.write("\n".join(res_names) + "\n")
        print("[*] 资源字符串池条数: %d" % len(pools))

    # 4) 关键文案
    kw = {}
    for t in ("广告", "跳过", "关闭广告", "广告推广", "赞助内容"):
        kw[t] = any(contains_bytes(b, t) for b in dex_blobs)

    print()
    print("========== 结果 ==========")
    print("规则表命中 SDK 类: %d / %d" % (len(hit), len(SDK_CLASSES)))
    for c in hit:
        print("   [命中] " + c)
    print("疑似广告类总数: %d" % len(ad_classes))
    print("   Top 包名:")
    for p, n in pkg_stat.most_common(15):
        print("     %-52s %d" % (p, n))
    print("疑似广告资源名: %d" % len(res_names))
    for n in res_names[:60]:
        print("   " + n)
    print("关键文案是否存在:")
    for k, v in kw.items():
        print("   %-8s %s" % (k, "是" if v else "否"))
    print()
    print("完整列表已写入目录: " + os.path.abspath(args.out))
    return 0


if __name__ == "__main__":
    sys.exit(main())
