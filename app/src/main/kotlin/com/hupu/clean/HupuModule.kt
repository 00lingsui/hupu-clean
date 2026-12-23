package com.hupu.clean

import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam

/**
 * 模块入口。
 * 注册方式：META-INF/xposed/java_init.list（每行一个全限定类名）。
 */
class HupuModule : XposedModule() {

    @Volatile private var installed = false

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        Logger.attach(this)
        Logger.enabled = true
        Logger.i("loaded | process=${param.processName} | systemServer=${param.isSystemServer}")
        Logger.enabled = Config.logging
    }

    override fun onPackageReady(param: PackageReadyParam) {
        if (param.packageName != Config.TARGET_PKG) return
        if (installed) return
        installed = true

        Logger.attach(this)
        Config.load(remotePrefs())

        try {
            AdBlocker(this, param.classLoader).install()
        } catch (t: Throwable) {
            Logger.e("install failed", t)
        }
        // 注意：绝不能调 detach() —— API 102 里 detach() 会连同卸掉本模块
        // 已注册的全部 hook（见 XposedInterfaceWrapper.detach 的 javadoc），
        // 模块会立刻失效。
    }

    /** 读取模块 App 写入的偏好；框架不支持 remote 时返回 null，走默认值 */
    private fun remotePrefs() = try {
        if (frameworkProperties and XposedInterface.PROP_CAP_REMOTE != 0L) {
            getRemotePreferences(Config.PREFS)
        } else {
            null
        }
    } catch (t: Throwable) {
        null
    }
}
