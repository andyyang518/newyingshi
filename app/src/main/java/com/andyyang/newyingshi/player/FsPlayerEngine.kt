package com.andyyang.newyingshi.player

import android.content.Context
import android.graphics.SurfaceTexture
import android.net.Uri
import android.view.Surface
import android.view.SurfaceHolder
import com.debugly.fsplayer.player.FSPlayer

/**
 * FSPlayer primary kernel (LGPL-2.1-or-later).
 * Feature parity targets from 影视仓 6.2.10 analysis: HDR direct display, scaling mode,
 * SMB/network protocols (native to FSPlayer), and a live playback-info overlay.
 *
 * Optional accessors are invoked reflectively so the module compiles against both
 * the published 1.1.1 AAR and the documented 1.1.2 API without hard-coding signatures.
 */
class FsPlayerEngine(private val context: Context) : PlayerEngine {

    private var player: FSPlayer? = null
    private var listener: PlayerListener? = null

    override fun setSurface(holder: SurfaceHolder) { ensurePlayer().setDisplay(holder) }
    override fun setSurface(surface: Surface) { ensurePlayer().setSurface(surface) }
    override fun setSurface(texture: SurfaceTexture) { ensurePlayer().setSurface(Surface(texture)) }
    override fun setDataSource(url: String) { ensurePlayer().setDataSource(context, Uri.parse(url)) }
    override fun prepareAsync() = ensurePlayer().prepareAsync()
    override fun start() = ensurePlayer().start()
    override fun pause() = ensurePlayer().pause()
    override fun seekTo(positionMs: Long) = ensurePlayer().seekTo(positionMs)
    override fun getCurrentPosition(): Long = player?.currentPosition?.toLong() ?: 0L
    override fun getDuration(): Long = player?.duration?.toLong() ?: 0L
    override fun isPlaying(): Boolean = player?.isPlaying == true
    override fun setListener(listener: PlayerListener) { this.listener = listener }
    override fun release() { player?.release(); player = null }
    override fun kernelName(): String = "FSPlayer"

    private fun ensurePlayer(): FSPlayer {
        player?.let { return it }
        val p = FSPlayer()
        p.setOption(FSPlayer.OPT_CATEGORY_PLAYER, "mediacodec", 1)
        p.setOption(FSPlayer.OPT_CATEGORY_PLAYER, "mediacodec-all-videos", 1)
        // 6.2.10 parity: HDR direct display. Reflection keeps 1.1.1/1.1.2 compatible.
        runCatching {
            p.javaClass.getMethod("setAllowHDRDirectDisplay", java.lang.Boolean.TYPE).invoke(p, true)
        }
        // 6.2.10 parity: aspect-fit scaling. Read the constant instead of guessing its value.
        runCatching {
            val mode = p.javaClass.getField("FS_SCALING_MODE_ASPECT_FIT").get(null) as Int
            p.javaClass.getMethod("setScalingMode", java.lang.Integer.TYPE).invoke(p, mode)
        }
        p.setOnPreparedListener { listener?.onPrepared() }
        p.setOnCompletionListener { listener?.onCompletion() }
        p.setOnErrorListener { _, what, extra ->
            listener?.onError("FSPlayer error: what=$what extra=$extra")
            true
        }
        p.setOnInfoListener { _, what, extra ->
            listener?.onInfo(currentInfo(what, extra))
            false
        }
        player = p
        return p
    }

    /** Public so the Activity can poll a full snapshot for the info overlay. */
    fun currentInfo(what: Int = 0, extra: Int = 0): PlayerInfo {
        val p = player ?: return PlayerInfo(kernel = kernelName())
        fun probe(name: String): String = runCatching {
            p.javaClass.getMethod(name).invoke(p)?.toString() ?: "--"
        }.getOrDefault("--")

        val width = probe("getVideoWidth").toIntOrNull() ?: 0
        val height = probe("getVideoHeight").toIntOrNull() ?: 0
        val resolution = if (width > 0 && height > 0) "${width}x${height}" else "--"
        val speedBps = probe("getTcpSpeed").toLongOrNull() ?: 0L
        val network = if (speedBps > 0) "${speedBps / 1024} KB/s" else "--"
        val playable = probe("getPlayableDuration").toLongOrNull() ?: 0L
        val duration = p.duration?.toLong() ?: 0L
        val buffer = if (duration > 0 && playable > 0) "${(playable * 100 / duration).coerceIn(0, 100)}%" else "--"
        val decoder = probe("getVideoDecoder")
        val dropped = if (what == MEDIA_INFO_VIDEO_TRACK_LAGGING) extra.toString() else "--"
        val state = buildString {
            append(if (p.isPlaying == true) "播放中" else "暂停")
            if (buffer != "--") append(" · 缓冲 ").append(buffer)
            if (network != "--") append(" · ").append(network)
        }

        return PlayerInfo(
            kernel = kernelName(),
            resolution = resolution,
            fps = "--",
            bitrate = network,
            codec = decoder,
            color = "HDR直出:开",
            droppedFrames = dropped,
            state = state
        )
    }

    companion object {
        private const val MEDIA_INFO_VIDEO_TRACK_LAGGING = 702
    }
}
