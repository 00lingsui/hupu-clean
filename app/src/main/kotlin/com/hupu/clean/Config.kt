package com.hupu.clean

import android.content.SharedPreferences

/**
 * 配置项。模块 App 写入自己的 SharedPreferences，
 * 被注入的虎扑进程通过 XposedInterface.getRemotePreferences() 读取同一份文件。
 */
object Config {

    /** 与 SharedPreferences 文件名 / remote preferences 的 group 同名 */
    const val PREFS = "hupu_clean"

    /** 作用域（与 META-INF/xposed/scope.list 保持一致） */
    const val TARGET_PKG = "com.hupu.games"

    const val STYLE_MIUIX = "miuix"
    const val STYLE_MD3E = "md3e"

    const val MODE_LIGHT = "light"
    const val MODE_DARK = "dark"

    const val KEY_STYLE = "ui_style"
    const val KEY_MODE = "ui_mode"
    const val KEY_SPLASH = "block_splash"
    const val KEY_VIEW = "block_view"
    const val KEY_SDK_SHOW = "block_sdk_show"
    const val KEY_SDK_LOAD = "block_sdk_load"
    const val KEY_POPUP = "block_popup"
    const val KEY_LABEL = "block_label"
    const val KEY_LOG = "log_enabled"

    const val DEF_SPLASH = true
    const val DEF_VIEW = true
    const val DEF_SDK_SHOW = true
    const val DEF_SDK_LOAD = false
    const val DEF_POPUP = true
    const val DEF_LABEL = true
    const val DEF_LOG = false

    @Volatile var uiStyle: String = STYLE_MIUIX
    @Volatile var dark: Boolean = false
    @Volatile var splash: Boolean = DEF_SPLASH
    @Volatile var view: Boolean = DEF_VIEW
    @Volatile var sdkShow: Boolean = DEF_SDK_SHOW
    @Volatile var sdkLoad: Boolean = DEF_SDK_LOAD
    @Volatile var popup: Boolean = DEF_POPUP
    @Volatile var label: Boolean = DEF_LABEL
    @Volatile var logging: Boolean = DEF_LOG

    fun load(sp: SharedPreferences?) {
        if (sp == null) return
        try {
            uiStyle = sp.getString(KEY_STYLE, STYLE_MIUIX) ?: STYLE_MIUIX
            dark = sp.getString(KEY_MODE, MODE_LIGHT) == MODE_DARK
            splash = sp.getBoolean(KEY_SPLASH, DEF_SPLASH)
            view = sp.getBoolean(KEY_VIEW, DEF_VIEW)
            sdkShow = sp.getBoolean(KEY_SDK_SHOW, DEF_SDK_SHOW)
            sdkLoad = sp.getBoolean(KEY_SDK_LOAD, DEF_SDK_LOAD)
            popup = sp.getBoolean(KEY_POPUP, DEF_POPUP)
            label = sp.getBoolean(KEY_LABEL, DEF_LABEL)
            logging = sp.getBoolean(KEY_LOG, DEF_LOG)
            Logger.enabled = logging
        } catch (t: Throwable) {
            // 远程偏好不可读时保持默认值
        }
    }

    fun apply(key: String, value: Boolean) {
        when (key) {
            KEY_SPLASH -> splash = value
            KEY_VIEW -> view = value
            KEY_SDK_SHOW -> sdkShow = value
            KEY_SDK_LOAD -> sdkLoad = value
            KEY_POPUP -> popup = value
            KEY_LABEL -> label = value
            KEY_LOG -> {
                logging = value
                Logger.enabled = value
            }
        }
    }

    /** 首次运行时落盘默认值，保证被注入进程读到的配置与 UI 一致 */
    fun writeDefaults(sp: SharedPreferences) {
        sp.edit()
            .putString(KEY_STYLE, uiStyle)
            .putString(KEY_MODE, if (dark) MODE_DARK else MODE_LIGHT)
            .putBoolean(KEY_SPLASH, DEF_SPLASH)
            .putBoolean(KEY_VIEW, DEF_VIEW)
            .putBoolean(KEY_SDK_SHOW, DEF_SDK_SHOW)
            .putBoolean(KEY_SDK_LOAD, DEF_SDK_LOAD)
            .putBoolean(KEY_POPUP, DEF_POPUP)
            .putBoolean(KEY_LABEL, DEF_LABEL)
            .putBoolean(KEY_LOG, DEF_LOG)
            .apply()
    }
}
