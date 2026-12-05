package com.andyyang.newyingshi.player

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/**
 * On-screen diagnostics overlay, mirroring 影视仓 6.2.10's playback info panel:
 * resolution / fps / bitrate / codec / color space / dropped frames / render state.
 */
class PlayerInfoOverlay @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var info = PlayerInfo()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 22f
    }
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(160, 0, 0, 0)
    }

    fun update(info: PlayerInfo) {
        this.info = info
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val lines = listOf(
            "内核: ${info.kernel}",
            "分辨率: ${info.resolution}",
            "帧率: ${info.fps}",
            "码率: ${info.bitrate}",
            "编码: ${info.codec}",
            "色彩: ${info.color}",
            "丢帧: ${info.droppedFrames}",
            "状态: ${info.state}"
        )
        val padding = 16f
        val lineHeight = paint.textSize * 1.35f
        val width = lines.maxOf { paint.measureText(it) } + padding * 2
        val height = lineHeight * lines.size + padding * 2
        canvas.drawRoundRect(RectF(0f, 0f, width, height), 12f, 12f, bgPaint)
        var y = padding + paint.textSize
        lines.forEach { line ->
            canvas.drawText(line, padding, y, paint)
            y += lineHeight
        }
    }
}
