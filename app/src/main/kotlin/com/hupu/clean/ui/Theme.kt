package com.hupu.clean.ui

import android.graphics.Color
import com.hupu.clean.Config

/**
 * 设计令牌。两套风格共用同一套组件，只替换令牌 —— 这就是「风格切换」的实现方式。
 * 之所以不用 miuix / material3-expressive 官方库：两者加起来远超 200KB 体积上限，
 * 所以这里用纯 framework 视图手绘两套视觉。
 *
 * 每套风格各有浅色 / 深色两副令牌，共 4 组，通过 Themes.of(style, dark) 选取。
 */
data class Tokens(
    val bg: Int,
    val card: Int,
    val stroke: Int,
    val divider: Int,
    val text: Int,
    val sub: Int,
    val accent: Int,
    val accentSoft: Int,
    val trackOff: Int,
    val thumbOff: Int,
    val segTrack: Int,
    val segSelected: Int,
    val segSelectedText: Int,
    val segUnselectedText: Int,
    val rCard: Float,
    val rPill: Float,
    val title: Float,
    val body: Float,
    val small: Float,
    /** 是否走 expressive 手法（更大字号 / 更圆角 / 控件轻微放大 / 有描边卡片） */
    val expressive: Boolean
)

object Themes {

    /** 小米 HyperOS 风：浅灰底 + 纯白卡片 + 小米蓝 #3482FF，无描边、20dp 圆角 */
    val MIUIX = Tokens(
        bg = 0xFFF2F3F5.toInt(),
        card = Color.WHITE,
        stroke = 0x00000000.toInt(),
        divider = 0x11000000.toInt(),
        text = 0xFF191919.toInt(),
        sub = 0xFF8A8A8E.toInt(),
        accent = 0xFF3482FF.toInt(),
        accentSoft = 0x1A3482FF.toInt(),
        trackOff = 0xFFE3E5E8.toInt(),
        thumbOff = Color.WHITE,
        segTrack = 0xFFE9EBEF.toInt(),
        segSelected = Color.WHITE,
        segSelectedText = 0xFF3482FF.toInt(),
        segUnselectedText = 0xFF6B6B70.toInt(),
        rCard = 20f,
        rPill = 100f,
        title = 25f,
        body = 15.5f,
        small = 12.5f,
        expressive = false
    )

    /** MiuiX 深色：深灰底 + 深卡片，小米蓝不变，分段选中块用浅灰而非纯白 */
    val MIUIX_DARK = MIUIX.copy(
        bg = 0xFF121314.toInt(),
        card = 0xFF1E1F21.toInt(),
        stroke = 0x00000000.toInt(),
        divider = 0x22FFFFFF.toInt(),
        text = 0xFFE8E9EA.toInt(),
        sub = 0xFF9BA0A6.toInt(),
        accentSoft = 0x333482FF.toInt(),
        trackOff = 0xFF2A2C2F.toInt(),
        thumbOff = Color.WHITE,
        segTrack = 0xFF26282B.toInt(),
        segSelected = 0xFF3C3F43.toInt(),
        segSelectedText = 0xFF7FB3FF.toInt(),
        segUnselectedText = 0xFFA8ABB0.toInt()
    )

    /** Material 3 Expressive 风：淡紫底 + 描边卡片 + primary #6750A4，28dp 大圆角 */
    val MD3E = Tokens(
        bg = 0xFFF6F1FA.toInt(),
        card = 0xFFFFFBFE.toInt(),
        stroke = 0xFFE7E0EC.toInt(),
        divider = 0x1F6750A4.toInt(),
        text = 0xFF1D1B20.toInt(),
        sub = 0xFF49454F.toInt(),
        accent = 0xFF6750A4.toInt(),
        accentSoft = 0xFFEADDFF.toInt(),
        trackOff = 0xFFE7E0EC.toInt(),
        thumbOff = 0xFF79747E.toInt(),
        segTrack = 0xFFEADDFF.toInt(),
        segSelected = 0xFF6750A4.toInt(),
        segSelectedText = Color.WHITE,
        segUnselectedText = 0xFF21005D.toInt(),
        rCard = 28f,
        rPill = 100f,
        title = 28f,
        body = 16f,
        small = 13f,
        expressive = true
    )

    /** MD3E 深色：按 M3 dark scheme，primary 提亮为 #D0BCFF，卡片 #211F26 */
    val MD3E_DARK = MD3E.copy(
        bg = 0xFF141218.toInt(),
        card = 0xFF211F26.toInt(),
        stroke = 0xFF49454F.toInt(),
        divider = 0x2FD0BCFF.toInt(),
        text = 0xFFE6E0E9.toInt(),
        sub = 0xFFCAC4D0.toInt(),
        accent = 0xFFD0BCFF.toInt(),
        accentSoft = 0xFF4A4458.toInt(),
        trackOff = 0xFF49454F.toInt(),
        thumbOff = 0xFFCAC4D0.toInt(),
        segTrack = 0xFF4A4458.toInt(),
        segSelected = 0xFFD0BCFF.toInt(),
        segSelectedText = 0xFF381E72.toInt(),
        segUnselectedText = 0xFFEADDFF.toInt()
    )

    /** 按风格 + 深浅色取令牌 */
    fun of(style: String, dark: Boolean): Tokens = when (style) {
        Config.STYLE_MD3E -> if (dark) MD3E_DARK else MD3E
        else -> if (dark) MIUIX_DARK else MIUIX
    }
}
