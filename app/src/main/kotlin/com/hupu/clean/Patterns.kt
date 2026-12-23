package com.hupu.clean

/**
 * 广告特征库 —— 基于 real 虎扑 APK（com.hupu.games，classes.dex 84844 类）提取的精确规则。
 *
 * 提取结果（tools/hupu-out/）：
 *  - 虎扑自家广告框架 com.hupu.adver_*（creative/base/feed/drama/boot/game/float/
 *    banner/popup/project/report/dialog 等，约 3500 类）
 *  - 虎扑自家广告联盟 com.noah.adn（慧川，约 235 类）
 *  - 第三方 SDK 实际存在：穿山甲 com.bytedance.sdk.openadsdk（274 类）、
 *    优量汇 com.qq.e（165 类）；快手/百度/TopOn/Mintegral/Sigmob 均不存在。
 *
 * 设计原则：宁可漏判，不要误伤。
 * 注意 "com.hupu.ad" 这种短前缀会误伤 com.hupu.android.*（主业务包），
 * 必须用 "com.hupu.adver"。
 */
object Patterns {

    /** 广告包名前缀（已对照真实 dex 核实存在） */
    val AD_PACKAGES = arrayOf(
        "com.hupu.adver",               // 虎扑自家广告框架（覆盖全部 adver_* 子包）
        "com.noah.adn",                 // 虎扑自家广告联盟「慧川」
        "com.bytedance.sdk.openadsdk",  // 穿山甲 / Pangle
        "com.pangle",
        "com.qq.e",                     // 优量汇 / GDT
        "com.tencent.gdt"
    )

    /** 长关键字：作为子串命中不会误伤常规类名。
     *  注意："admanager"/"adlayout" 会误伤 PreloadManager、downloadlayout（prelo+admanager），
     *  已移除，真正的 AdManager 由包名前缀与 SIMPLE_AD 规则覆盖 */
    private val STRONG = arrayOf(
        "splashad", "nativeexpress", "expressad", "feedad", "bannerad", "interstitialad",
        "rewardvideo", "drawad", "adwrapper", "adproxy", "adloader", "adsdk"
    )

    /** 简单类名形如 AdView / AdItem / AdBannerDispatch 命中；Adapter、Address 不命中。
     *  覆盖虎扑主包内的广告分发类（AdBbsRecommendThreadDispatch、AdTagSquareThreadDispatchV2 等） */
    private val SIMPLE_AD = Regex("^(Ads?|AD)[A-Z]")

    /** 资源 id 名按 _ - . 切分后的片段命中。
     *  真实 arsc 核对：ad 独立片段 695 条全部为真广告位；
     *  但 "banner"/"splash" 独立片段误伤大量正常 UI（app_splash_launcher、djx_banner 等），已移除 */
    private val ID_SEGMENTS = setOf(
        "ad", "ads", "adv", "adver", "advert", "adview",
        "promotion", "promoted", "guanggao", "tuiguang", "feedad", "adcard", "adtag"
    )

    /** 资源 id 名中的强特征子串（虎扑实际资源名：ad_drama_* / ad_ylh_* / ad_tt_* / ad_api_*） */
    private val STRONG_ID = arrayOf(
        "splash_ad", "ad_container", "ad_layout", "ad_card", "adcard", "feed_ad",
        "ad_banner", "banner_ad", "bottom_ad", "top_ad", "native_ad", "express_ad", "ad_view",
        "ad_drama", "ad_ylh", "ad_tt", "ad_api"
    )

    /** 广告角标文案（归一化后全等匹配） */
    private val LABELS = arrayOf("广告", "广告推广", "赞助内容", "推广", "赞助", "AD", "Promoted", "Sponsored")

    /** 开屏跳过按钮文案（去掉数字、空格、s 后全等匹配） */
    private val SKIP = arrayOf(
        "跳过", "跳過", "跳过广告", "点击跳过", "关闭广告", "跳过后关闭", "后跳过", "skip", "skipad"
    )

    /**
     * 需要拦截方法调用的第三方广告类 —— 仅保留真实存在于虎扑 dex 中的 16 个
     * （提取器 sdk-hit.txt 核实），其余 SDK 的条目已裁掉以缩短 hook 装配时间。
     * 类不存在时会被静默跳过，因此后续追加也不会出错。
     */
    val AD_CLASSES = arrayOf(
        // 穿山甲 / Pangle（9 个全部存在）
        "com.bytedance.sdk.openadsdk.TTAdSdk",
        "com.bytedance.sdk.openadsdk.TTAdNative",
        "com.bytedance.sdk.openadsdk.TTAdManager",
        "com.bytedance.sdk.openadsdk.TTNativeExpressAd",
        "com.bytedance.sdk.openadsdk.TTFeedAd",
        "com.bytedance.sdk.openadsdk.TTNativeAd",
        "com.bytedance.sdk.openadsdk.TTDrawFeedAd",
        "com.bytedance.sdk.openadsdk.TTFullScreenVideoAd",
        "com.bytedance.sdk.openadsdk.TTRewardVideoAd",
        // 优量汇 / GDT（7 个全部存在）
        "com.qq.e.ads.NativeAbstractAD",
        "com.qq.e.ads.nativ.NativeExpressAD",
        "com.qq.e.ads.nativ.NativeUnifiedAD",
        "com.qq.e.ads.splash.SplashAD",
        "com.qq.e.ads.banner2.UnifiedBannerView",
        "com.qq.e.ads.interstitial2.UnifiedInterstitialAD",
        "com.qq.e.ads.rewardvideo.RewardVideoAD"
    )

    /** 视图/类名是否为广告 */
    fun isAdClass(name: String?): Boolean {
        if (name.isNullOrEmpty()) return false
        if (name.startsWith("android.") || name.startsWith("androidx.") ||
            name.startsWith("java.") || name.startsWith("kotlin.")
        ) {
            return false
        }
        val n = name.lowercase()
        for (p in AD_PACKAGES) {
            if (n.startsWith(p)) return true
        }
        for (k in STRONG) {
            if (n.contains(k)) return true
        }
        val simple = name.substringAfterLast('.')
        return SIMPLE_AD.containsMatchIn(simple)
    }

    /** 资源 id 名是否为广告位 */
    fun isAdResName(entry: String?): Boolean {
        if (entry.isNullOrEmpty() || entry.length > 48) return false
        val n = entry.lowercase()
        for (k in STRONG_ID) {
            if (n.contains(k)) return true
        }
        for (seg in n.split('_', '-', '.')) {
            if (seg in ID_SEGMENTS) return true
        }
        return false
    }

    /** 文案是否为广告角标 */
    fun isAdLabel(t: CharSequence?): Boolean {
        if (t == null) return false
        val len = t.length
        if (len == 0 || len > 8) return false
        val s = t.toString().trim().trim('·', '|', '｜', ' ', '\u3000')
        if (s.isEmpty()) return false
        for (l in LABELS) {
            if (l.equals(s, ignoreCase = true)) return true
        }
        return false
    }

    /** 文案是否为开屏跳过按钮 */
    fun isSkipText(t: CharSequence?): Boolean {
        if (t == null) return false
        val len = t.length
        if (len == 0 || len > 14) return false
        val sb = StringBuilder(len)
        for (c in t) {
            if (c.isDigit() || c == 's' || c == 'S' || c.isWhitespace()) continue
            if (c == '·' || c == '|' || c == '｜' || c == '\u3000') continue
            sb.append(c)
        }
        val s = sb.toString()
        if (s.isEmpty() || s.length > 8) return false
        for (k in SKIP) {
            if (k.equals(s, ignoreCase = true)) return true
        }
        return false
    }
}
