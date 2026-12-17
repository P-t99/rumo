package com.hirden.flomofloat

import android.content.Context
import android.content.pm.PackageManager
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView

enum class OverlayMode {
    EDGE, BALL, VERTICAL;
    val label: String get() = when (this) {
        EDGE -> "弧形悬浮条"; BALL -> "悬浮球"; VERTICAL -> "贴边竖条"
    }
    val positionKey: String get() = when (this) {
        EDGE -> "rumo_tab_position"; BALL -> "rumo_bubble_position"
        VERTICAL -> "rumo_vertical_position"
    }
}
data class FloatingAppearance(val mode: OverlayMode = OverlayMode.EDGE, val transparency: Int = 20) {
    val opacity: Float get() = 1f - transparency.coerceIn(0, 80) / 100f
    fun createEntry(context: Context): View = when (mode) {
        OverlayMode.EDGE, OverlayMode.VERTICAL -> EdgeTabView(context, mode)
        OverlayMode.BALL -> Ui.text(context, "墨", 21f, Ui.onPrimary, true).apply {
            gravity = Gravity.CENTER
            Ui.background(this, Ui.primary, 24)
            elevation = Ui.dp(context, 4).toFloat()
            layoutParams = ViewGroup.LayoutParams(Ui.dp(context, 48), Ui.dp(context, 48))
        }
    }.apply { alpha = opacity; setEntryExpanded(false) }

    fun createFlomoShortcut(context: Context, width: Int, onClick: () -> Unit): View {
        val icon = try {
            context.packageManager.getApplicationIcon(FLOMO_PACKAGE)
        } catch (_: PackageManager.NameNotFoundException) { null }
          catch (_: SecurityException) { null }
        val size = Ui.dp(context, if (mode == OverlayMode.BALL) 40 else 36)
        val badge = if (icon != null) ImageView(context).apply {
            setImageDrawable(icon)
            scaleType = ImageView.ScaleType.FIT_CENTER
        } else Ui.text(context, "flomo", 10f, Ui.onPrimary, bold = true).apply {
            gravity = Gravity.CENTER
            setSingleLine()
            setAutoSizeTextTypeUniformWithConfiguration(7, 11, 1, android.util.TypedValue.COMPLEX_UNIT_DIP)
            Ui.background(this, Ui.primary, 18)
        }
        return FrameLayout(context).apply {
            id = R.id.open_flomo
            contentDescription = "打开 flomo"
            alpha = opacity
            layoutParams = ViewGroup.LayoutParams(width, Ui.dp(context, 48))
            badge.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            addView(badge, FrameLayout.LayoutParams(size, size, Gravity.CENTER))
            setOnClickListener { onClick() }
        }
    }
}

internal const val FLOMO_PACKAGE = "com.flomo.app"

internal fun View.setEntryExpanded(expanded: Boolean) {
    when (this) {
        is EdgeTabView -> this.expanded = expanded
        is TextView -> {
            text = if (expanded) "×" else "墨"
            textSize = if (expanded) 26f else 21f
            contentDescription = if (expanded) "收起入墨笔记，草稿自动保存" else "入墨悬浮球，点击写笔记，拖动调整位置"
        }
    }
}
