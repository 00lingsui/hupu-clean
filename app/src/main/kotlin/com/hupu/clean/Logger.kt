package com.hupu.clean

import android.util.Log
import io.github.libxposed.api.XposedModule

/**
 * 日志走框架日志（LSPosed / Vector 的日志页）。
 * INFO 及以上始终输出，DEBUG 仅在「详细日志」开关打开时输出。
 */
object Logger {

    const val TAG = "HupuClean"

    @Volatile var enabled: Boolean = false

    private var module: XposedModule? = null

    fun attach(m: XposedModule) {
        module = m
    }

    private fun out(priority: Int, msg: String, tr: Throwable?) {
        if (!enabled && priority > Log.INFO) return
        val m = module ?: return
        try {
            if (tr == null) m.log(priority, TAG, msg) else m.log(priority, TAG, msg, tr)
        } catch (t: Throwable) {
            // 日志失败不影响主流程
        }
    }

    fun d(msg: String) {
        if (enabled) out(Log.DEBUG, msg, null)
    }

    fun i(msg: String) = out(Log.INFO, msg, null)

    fun e(msg: String, t: Throwable? = null) = out(Log.ERROR, msg, t)
}
