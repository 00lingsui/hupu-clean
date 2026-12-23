package com.hupu.clean

import android.app.Activity
import android.app.Dialog
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.PopupWindow
import android.widget.TextView
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.lang.reflect.Method

/**
 * 广告拦截引擎。
 *
 * 五条防线：
 *  1) 开屏：hook Activity.onResume，轮询查找「跳过」按钮并点击
 *  2) 视图：hook ViewGroup.addView，命中广告类名 / 资源名的视图直接折叠
 *  3) 文案：hook TextView.setText，出现「广告」角标则整行折叠（信息流）
 *  4) 弹窗：hook Dialog.show / PopupWindow.show*，内容命中广告特征则自动关闭
 *  5) SDK：对已知广告 SDK 的 void 方法（show/render/load/init 等）直接拦截
 *
 * 全部 hook 使用 PROTECTIVE 异常模式：hooker 抛错时框架会自动回退到原逻辑，
 * 不会让虎扑崩溃。
 */
class AdBlocker(private val module: XposedModule, private val cl: ClassLoader) {

    private val classCache = HashMap<Class<*>, Boolean>(64)
    private val idCache = HashMap<Int, Boolean>(64)
    private val main = Handler(Looper.getMainLooper())

    /** int.class */
    private val INT: Class<*> = Int::class.javaPrimitiveType!!

    /** 防止折叠视图时递归触发自身 hook */
    @Volatile private var busy = false

    private var hookCount = 0

    fun install() {
        hookViewAdd()
        hookText()
        hookActivity()
        hookPopup()
        hookSdk()
        Logger.i(
            "HupuClean ready | hooks=$hookCount | splash=${Config.splash} view=${Config.view} " +
                "sdkShow=${Config.sdkShow} sdkLoad=${Config.sdkLoad} popup=${Config.popup} label=${Config.label}"
        )
    }

    // ------------------------------------------------------------------ 1) 视图

    private fun hookViewAdd() {
        if (!Config.view) return
        val m = method(
            ViewGroup::class.java, "addView",
            View::class.java, INT, ViewGroup.LayoutParams::class.java
        ) ?: return
        hook(m, "vg_addview") { chain ->
            val r = chain.proceed()
            val child = chain.getArg(0) as? View
            if (child != null && isAdView(child)) {
                Logger.d("collapse ad view: ${child.javaClass.name}")
                collapse(child)
            }
            r
        }
    }

    private fun isAdView(v: View): Boolean {
        val c = v.javaClass
        val cached = classCache[c]
        if (cached != null) return cached

        var hit = false
        var k: Class<*>? = c
        var depth = 0
        while (depth < 4) {
            val kk = k ?: break
            if (Patterns.isAdClass(kk.name)) {
                hit = true
                break
            }
            k = kk.superclass
            depth++
        }

        if (!hit) {
            val id = v.id
            if (id != View.NO_ID) {
                val cid = idCache[id]
                hit = cid ?: resNameHit(v, id)
                if (cid == null && idCache.size < 2048) idCache[id] = hit
            }
        }

        if (classCache.size < 4096) classCache[c] = hit
        return hit
    }

    private fun resNameHit(v: View, id: Int): Boolean = try {
        Patterns.isAdResName(v.resources.getResourceEntryName(id))
    } catch (t: Throwable) {
        false
    }

    private fun collapse(v: View) {
        try {
            if (v.visibility != View.GONE) v.visibility = View.GONE
            val lp = v.layoutParams
            if (lp != null && lp.height != 0) lp.height = 0
            (v.parent as? ViewGroup)?.requestLayout()
        } catch (t: Throwable) {
            Logger.e("collapse failed", t)
        }
    }

    // ------------------------------------------------------------------ 2) 广告角标

    private fun hookText() {
        if (!Config.label) return
        val m = method(TextView::class.java, "setText", CharSequence::class.java) ?: return
        hook(m, "tv_settext") { chain ->
            val r = chain.proceed()
            val arg = chain.getArg(0)
            if (arg is CharSequence && Patterns.isAdLabel(arg)) {
                val v = chain.getThisObject() as? View
                if (v != null) collapseLabelRow(v)
            }
            r
        }
    }

    /** 从「广告」角标往上爬到列表项，把整行折叠 */
    private fun collapseLabelRow(label: View) {
        if (busy) return
        busy = true
        try {
            var node: View = label
            var depth = 0
            while (depth < 7) {
                val p = node.parent
                if (p !is ViewGroup) break
                if (isListContainer(p)) break
                node = p
                depth++
            }
            if (node !== label) {
                Logger.d("collapse ad row by label: ${node.javaClass.name}")
                collapse(node)
            }
        } catch (t: Throwable) {
            Logger.e("collapseLabelRow failed", t)
        } finally {
            busy = false
        }
    }

    private fun isListContainer(p: View): Boolean {
        val n = p.javaClass.name
        return n.contains("RecyclerView") || n.contains("ListView") ||
            n.contains("GridView") || n.contains("ViewPager") || n.contains("AdapterView")
    }

    // ------------------------------------------------------------------ 3) 开屏

    private fun hookActivity() {
        val m = method(Activity::class.java, "onResume") ?: return
        hook(m, "activity_onresume") { chain ->
            val r = chain.proceed()
            if (Config.splash) {
                val a = chain.getThisObject() as? Activity
                if (a != null) watchSplash(a)
            }
            r
        }
    }

    private fun watchSplash(a: Activity) {
        val decor = try {
            a.window?.decorView
        } catch (t: Throwable) {
            null
        } ?: return

        var tries = 0
        val task = object : Runnable {
            override fun run() {
                try {
                    if (a.isFinishing || a.isDestroyed) return
                    tries++
                    val hit = findSkipView(decor)
                    if (hit != null) {
                        clickView(hit)
                        Logger.i("splash skip clicked: ${hit.javaClass.name}")
                        return
                    }
                    if (tries < 9) main.postDelayed(this, 200L + tries * 90L)
                } catch (t: Throwable) {
                    Logger.e("watchSplash failed", t)
                }
            }
        }
        main.postDelayed(task, 120L)
    }

    private fun findSkipView(root: View): View? {
        val queue = ArrayDeque<View>()
        queue.addLast(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < 500) {
            val v = queue.removeFirst()
            visited++
            if (v.visibility == View.GONE) continue

            if (v is TextView && Patterns.isSkipText(v.text)) return v
            val cd = v.contentDescription
            if (cd != null && Patterns.isSkipText(cd)) return v

            if (v is ViewGroup) {
                val n = v.childCount
                for (i in 0 until n) queue.addLast(v.getChildAt(i))
            }
        }
        return null
    }

    /** 找到最近的可点击祖先并点击 */
    private fun clickView(v: View) {
        var node: View? = v
        var i = 0
        while (node != null && i < 4) {
            try {
                if (node.isClickable && node.isEnabled && node.performClick()) return
            } catch (t: Throwable) {
                Logger.e("click failed", t)
            }
            node = node.parent as? View
            i++
        }
        try {
            v.performClick()
        } catch (t: Throwable) {
            // 忽略
        }
    }

    // ------------------------------------------------------------------ 4) 弹窗 / 插屏

    private fun hookPopup() {
        if (!Config.popup) return

        val d = method(Dialog::class.java, "show")
        hook(d, "dialog_show") { chain ->
            val r = chain.proceed()
            val dlg = chain.getThisObject() as? Dialog
            if (dlg != null) {
                val decor = try {
                    dlg.window?.decorView
                } catch (t: Throwable) {
                    null
                }
                inspectPopup(decor, "dialog") {
                    try {
                        dlg.dismiss()
                    } catch (t: Throwable) {
                        // 忽略
                    }
                }
            }
            r
        }

        val at = method(
            PopupWindow::class.java, "showAtLocation",
            View::class.java, INT, INT, INT
        )
        hook(at, "popup_at_location") { chain ->
            val r = chain.proceed()
            val pw = chain.getThisObject() as? PopupWindow
            if (pw != null) inspectPopup(pw.contentView, "popup") { dismissQuietly(pw) }
            r
        }

        val dd = method(
            PopupWindow::class.java, "showAsDropDown",
            View::class.java, INT, INT
        )
        hook(dd, "popup_dropdown") { chain ->
            val r = chain.proceed()
            val pw = chain.getThisObject() as? PopupWindow
            if (pw != null) inspectPopup(pw.contentView, "popup") { dismissQuietly(pw) }
            r
        }
    }

    private fun dismissQuietly(pw: PopupWindow) {
        try {
            pw.dismiss()
        } catch (t: Throwable) {
            // 忽略
        }
    }

    private fun inspectPopup(root: View?, tag: String, close: () -> Unit) {
        if (root == null) return
        main.post {
            try {
                if (containsAd(root)) {
                    Logger.i("dismiss ad $tag")
                    close()
                }
            } catch (t: Throwable) {
                Logger.e("inspectPopup failed", t)
            }
        }
    }

    private fun containsAd(root: View): Boolean {
        val queue = ArrayDeque<View>()
        queue.addLast(root)
        var n = 0
        while (queue.isNotEmpty() && n < 300) {
            val v = queue.removeFirst()
            n++
            if (isAdView(v)) return true
            if (v is TextView && Patterns.isAdLabel(v.text)) return true
            if (v is ViewGroup) {
                val c = v.childCount
                for (i in 0 until c) queue.addLast(v.getChildAt(i))
            }
        }
        return false
    }

    // ------------------------------------------------------------------ 5) 广告 SDK

    private fun hookSdk() {
        for (fqcn in Patterns.AD_CLASSES) {
            val cls = try {
                Class.forName(fqcn, false, cl)
            } catch (t: Throwable) {
                null
            } ?: continue

            val methods = try {
                cls.declaredMethods
            } catch (t: Throwable) {
                continue
            }

            for (m in methods) {
                if (m.isSynthetic || m.isBridge) continue
                // 只拦 void 方法：返回 null 不会破坏调用方对返回值的依赖
                if (m.returnType != Void.TYPE) continue

                val name = m.name.lowercase()
                val isLoad = name == "init" || name == "initialize" ||
                    name.startsWith("load") || name.startsWith("fetch") || name.startsWith("preload")
                val isShow = name.startsWith("show") || name.startsWith("render") ||
                    name.startsWith("bind") || name.startsWith("display")

                if (isLoad && Config.sdkLoad) {
                    block(m, fqcn, "load")
                } else if (isShow && Config.sdkShow) {
                    block(m, fqcn, "show")
                }
            }
        }
    }

    private fun block(m: Method, fqcn: String, kind: String) {
        hook(m, "sdk_${fqcn}#${m.name}", XposedInterface.PRIORITY_HIGHEST) { chain ->
            Logger.i("blocked [$kind] ${chain.getExecutable().name} @ $fqcn")
            null
        }
    }

    // ------------------------------------------------------------------ 工具

    private fun hook(
        m: Method?,
        id: String,
        priority: Int = XposedInterface.PRIORITY_DEFAULT,
        body: (XposedInterface.Chain) -> Any?
    ): Boolean {
        if (m == null) return false
        return try {
            module.hook(m)
                .setPriority(priority)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .setId(id)
                .intercept { chain -> body(chain) }
            hookCount++
            true
        } catch (t: Throwable) {
            Logger.e("hook failed: $id", t)
            false
        }
    }

    private fun method(cls: Class<*>, name: String, vararg params: Class<*>): Method? = try {
        cls.getDeclaredMethod(name, *params)
    } catch (t: Throwable) {
        null
    }
}
