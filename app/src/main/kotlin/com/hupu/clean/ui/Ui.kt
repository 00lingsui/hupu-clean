package com.hupu.clean.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView

/** 纯 framework 视图的手绘组件库 */
object Ui {

    fun dp(ctx: Context, v: Float): Int = (v * ctx.resources.displayMetrics.density + 0.5f).toInt()

    private fun fill(
        ctx: Context,
        color: Int,
        radius: Float,
        strokeColor: Int = 0,
        strokeWidth: Float = 0f
    ): GradientDrawable {
        val d = GradientDrawable()
        d.shape = GradientDrawable.RECTANGLE
        d.setColor(color)
        d.cornerRadius = dp(ctx, radius).toFloat()
        if (strokeColor != 0 && strokeWidth > 0f) d.setStroke(dp(ctx, strokeWidth), strokeColor)
        return d
    }

    private fun tint(checked: Int, unchecked: Int): ColorStateList = ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
        intArrayOf(checked, unchecked)
    )

    private fun text(ctx: Context, t: Tokens, s: String, size: Float, color: Int, medium: Boolean): TextView =
        TextView(ctx).apply {
            text = s
            setTextColor(color)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
            if (medium) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }

    fun h1(ctx: Context, t: Tokens, s: String): TextView = text(ctx, t, s, t.title, t.text, true).apply {
        setPadding(dp(ctx, 4f), 0, 0, dp(ctx, 4f))
    }

    fun sub(ctx: Context, t: Tokens, s: String): TextView = text(ctx, t, s, t.small, t.sub, false).apply {
        setPadding(dp(ctx, 4f), 0, 0, 0)
    }

    fun section(ctx: Context, t: Tokens, s: String): TextView = text(ctx, t, s, t.small, t.sub, true).apply {
        letterSpacing = 0.06f
        setPadding(dp(ctx, 6f), dp(ctx, 20f), dp(ctx, 6f), dp(ctx, 8f))
    }

    fun card(ctx: Context, t: Tokens): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        background = fill(ctx, t.card, t.rCard, t.stroke, if (t.stroke != 0) 1f else 0f)
        setPadding(dp(ctx, 16f), dp(ctx, 5f), dp(ctx, 16f), dp(ctx, 5f))
    }

    fun divider(ctx: Context, t: Tokens): View = View(ctx).apply {
        setBackgroundColor(t.divider)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 1f))
    }

    fun kv(ctx: Context, t: Tokens, k: String, v: String): View {
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(ctx, 12f), 0, dp(ctx, 12f))
        row.addView(
            text(ctx, t, k, t.body, t.text, true),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        row.addView(
            text(ctx, t, v, t.small, t.sub, false).apply { gravity = Gravity.END },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        return row
    }

    fun para(ctx: Context, t: Tokens, s: String): TextView = text(ctx, t, s, t.small, t.sub, false).apply {
        setLineSpacing(0f, 1.25f)
        setPadding(0, dp(ctx, 9f), 0, dp(ctx, 9f))
    }

    fun row(
        ctx: Context,
        t: Tokens,
        title: String,
        desc: String?,
        checked: Boolean,
        onChange: (Boolean) -> Unit
    ): View {
        val wrap = LinearLayout(ctx)
        wrap.orientation = LinearLayout.HORIZONTAL
        wrap.gravity = Gravity.CENTER_VERTICAL
        wrap.setPadding(0, dp(ctx, 11f), 0, dp(ctx, 11f))

        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        col.addView(text(ctx, t, title, t.body, t.text, true))
        if (!desc.isNullOrEmpty()) {
            col.addView(text(ctx, t, desc, t.small, t.sub, false).apply {
                setPadding(0, dp(ctx, 3f), 0, 0)
            })
        }

        val sw = Switch(ctx)
        sw.isChecked = checked
        sw.trackTintList = tint(t.accent, t.trackOff)
        sw.thumbTintList = tint(Color.WHITE, t.thumbOff)
        if (t.expressive) {
            sw.scaleX = 1.1f
            sw.scaleY = 1.1f
        }

        wrap.addView(
            col,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        wrap.addView(
            sw,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(ctx, 12f) }
        )

        wrap.isClickable = true
        wrap.setOnClickListener { sw.toggle() }
        sw.setOnCheckedChangeListener { _, value -> onChange(value) }
        return wrap
    }

    fun segmented(
        ctx: Context,
        t: Tokens,
        first: String,
        second: String,
        secondSelected: Boolean,
        onPick: (Boolean) -> Unit
    ): View {
        val wrap = LinearLayout(ctx)
        wrap.orientation = LinearLayout.HORIZONTAL
        wrap.background = fill(ctx, t.segTrack, t.rPill)
        wrap.setPadding(dp(ctx, 4f), dp(ctx, 4f), dp(ctx, 4f), dp(ctx, 4f))
        wrap.addView(segItem(ctx, t, first, !secondSelected) { onPick(false) })
        wrap.addView(segItem(ctx, t, second, secondSelected) { onPick(true) })
        return wrap
    }

    private fun segItem(
        ctx: Context,
        t: Tokens,
        label: String,
        selected: Boolean,
        cb: () -> Unit
    ): TextView = TextView(ctx).apply {
        text = label
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, t.body)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(if (selected) t.segSelectedText else t.segUnselectedText)
        background = if (selected) fill(ctx, t.segSelected, t.rPill) else null
        layoutParams = LinearLayout.LayoutParams(0, dp(ctx, 40f), 1f)
        isClickable = true
        setOnClickListener { cb() }
    }

    fun footer(ctx: Context, t: Tokens, label: String, version: String, onClick: () -> Unit): View {
        val wrap = LinearLayout(ctx)
        wrap.orientation = LinearLayout.VERTICAL

        val btn = text(ctx, t, label, t.body, t.accent, true).apply {
            gravity = Gravity.CENTER
            background = fill(ctx, t.accentSoft, t.rPill, t.accent, 1f)
            setPadding(dp(ctx, 18f), dp(ctx, 12f), dp(ctx, 18f), dp(ctx, 12f))
            isClickable = true
            setOnClickListener { onClick() }
        }
        wrap.addView(btn)

        wrap.addView(text(ctx, t, version, t.small, t.sub, false).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(ctx, 16f), 0, 0)
        })
        return wrap
    }
}
