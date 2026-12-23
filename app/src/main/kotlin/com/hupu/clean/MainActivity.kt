package com.hupu.clean

import android.app.Activity
import android.content.SharedPreferences
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import com.hupu.clean.ui.Tokens
import com.hupu.clean.ui.Themes
import com.hupu.clean.ui.Ui

class MainActivity : Activity() {

    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences(Config.PREFS, MODE_PRIVATE)
        if (!prefs.contains(Config.KEY_STYLE)) Config.writeDefaults(prefs)
        Config.load(prefs)
        render()
    }

    @Suppress("DEPRECATION")
    private fun render() {
        val t = Themes.of(Config.uiStyle, Config.dark)
        val w = window
        if (w != null) {
            w.setBackgroundDrawable(ColorDrawable(t.bg))
            w.statusBarColor = t.bg
            w.navigationBarColor = t.bg
            // 深色模式下深色文字会看不见，LIGHT 标志只在浅色模式开
            var flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            if (!Config.dark) {
                flags = flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                    View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            }
            w.decorView.systemUiVisibility = flags
        }
        setContentView(build(t))
    }

    private fun build(t: Tokens): View {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        val pad = Ui.dp(this, 18f)
        root.setPadding(pad, Ui.dp(this, 30f), pad, Ui.dp(this, 34f))

        // ---- 头部
        val head = LinearLayout(this)
        head.orientation = LinearLayout.VERTICAL
        head.addView(Ui.h1(this, t, "虎扑净化"))
        head.addView(Ui.sub(this, t, "Xposed 模块 · 作用域 com.hupu.games"))
        root.addView(head)

        // ---- 状态
        root.addView(Ui.section(this, t, "模块状态"))
        val status = Ui.card(this, t)
        status.addView(Ui.kv(this, t, "Xposed API", "min 102 · target 102"))
        status.addView(Ui.divider(this, t))
        status.addView(Ui.kv(this, t, "生效范围", "com.hupu.games（静态作用域）"))
        status.addView(Ui.divider(this, t))
        status.addView(Ui.kv(this, t, "激活状态", "API 102 下模块无法自检，请在框架中查看"))
        root.addView(status)

        // ---- 风格
        root.addView(Ui.section(this, t, "外观风格"))
        root.addView(
            Ui.segmented(
                this, t, "MiuiX", "MD3 Expressive",
                Config.uiStyle == Config.STYLE_MD3E
            ) { md3e ->
                val style = if (md3e) Config.STYLE_MD3E else Config.STYLE_MIUIX
                prefs.edit().putString(Config.KEY_STYLE, style).apply()
                Config.uiStyle = style
                render()
            }
        )
        root.addView(
            Ui.segmented(
                this, t, "浅色", "深色",
                Config.dark
            ) { dark ->
                prefs.edit().putString(Config.KEY_MODE, if (dark) Config.MODE_DARK else Config.MODE_LIGHT).apply()
                Config.dark = dark
                render()
            }
        )

        // ---- 规则
        root.addView(Ui.section(this, t, "屏蔽规则"))
        val rules = Ui.card(this, t)
        rules.addView(
            toggle(t, "开屏广告跳过", "自动识别并点击「跳过」按钮", Config.splash, Config.KEY_SPLASH)
        )
        rules.addView(Ui.divider(this, t))
        rules.addView(
            toggle(t, "广告视图隐藏", "命中广告类名 / 资源名的视图直接折叠", Config.view, Config.KEY_VIEW)
        )
        rules.addView(Ui.divider(this, t))
        rules.addView(
            toggle(t, "广告 SDK 展示拦截", "穿山甲 / 优量汇 / 快手 / 百度等 show、render 调用", Config.sdkShow, Config.KEY_SDK_SHOW)
        )
        rules.addView(Ui.divider(this, t))
        rules.addView(
            toggle(t, "广告 SDK 加载拦截", "更彻底，但可能让对方「等待广告」逻辑超时，默认关闭", Config.sdkLoad, Config.KEY_SDK_LOAD)
        )
        rules.addView(Ui.divider(this, t))
        rules.addView(
            toggle(t, "弹窗 / 插屏拦截", "弹窗内容命中广告特征时自动关闭", Config.popup, Config.KEY_POPUP)
        )
        rules.addView(Ui.divider(this, t))
        rules.addView(
            toggle(t, "「广告」角标隐藏", "信息流中带广告角标的条目整行折叠", Config.label, Config.KEY_LABEL)
        )
        rules.addView(Ui.divider(this, t))
        rules.addView(
            toggle(t, "详细日志", "命中记录写入框架日志，便于排查", Config.logging, Config.KEY_LOG)
        )
        root.addView(rules)

        // ---- 说明
        root.addView(Ui.section(this, t, "说明"))
        val tips = Ui.card(this, t)
        tips.addView(Ui.para(this, t, "· 修改开关后建议重启虎扑，规则在应用启动时装载。"))
        tips.addView(Ui.para(this, t, "· 规则基于广告 SDK 包名与视觉特征识别。虎扑更新后若出现新广告位，打开详细日志可看到命中情况。"))
        tips.addView(Ui.para(this, t, "· 只在虎扑进程内生效，不注入系统与其它应用。"))
        root.addView(tips)

        // ---- 底部
        root.addView(
            Ui.footer(this, t, "重置为默认", "HupuClean v1.1.0 · libxposed API 102") {
                prefs.edit().clear().apply()
                Config.writeDefaults(prefs)
                Config.load(prefs)
                render()
            }
        )

        val sv = ScrollView(this)
        sv.setBackgroundColor(t.bg)
        sv.isFillViewport = true
        sv.addView(
            root,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        return sv
    }

    private fun toggle(t: Tokens, title: String, desc: String, current: Boolean, key: String): View =
        Ui.row(this, t, title, desc, current) { value ->
            prefs.edit().putBoolean(key, value).apply()
            Config.apply(key, value)
        }
}
