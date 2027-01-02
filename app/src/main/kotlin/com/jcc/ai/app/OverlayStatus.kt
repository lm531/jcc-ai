package com.jcc.ai.app

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView

/** 悬浮状态层：显示在游戏画面之上的精简状态（需 SYSTEM_ALERT_WINDOW 授权）。 */
class OverlayStatus(private val ctx: Context) {
    private var view: TextView? = null
    private val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    fun canDraw(): Boolean =
        if (Build.VERSION.SDK_INT >= 23) Settings.canDrawOverlays(ctx) else true

    fun show() {
        if (view != null || !canDraw()) return
        val tv = TextView(ctx).apply {
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0x99000000.toInt())
            textSize = 13f
            setPadding(16, 8, 16, 8)
        }
        val type = if (Build.VERSION.SDK_INT >= 26)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.END
        lp.x = 16; lp.y = 120
        try { wm.addView(tv, lp); view = tv } catch (_: Throwable) { }
    }

    fun update(text: String) { view?.text = text }

    fun hide() {
        view?.let { try { wm.removeView(it) } catch (_: Throwable) { } }
        view = null
    }
}
