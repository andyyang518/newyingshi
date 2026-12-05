package com.andyyang.newyingshi.player

import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.SurfaceHolder

/** Runtime playback information shown in the on-screen diagnostics overlay. */
data class PlayerInfo(
    val kernel: String = "",
    val resolution: String = "--",
    val fps: String = "--",
    val bitrate: String = "--",
    val codec: String = "--",
    val color: String = "--",
    val droppedFrames: String = "--",
    val state: String = ""
)

interface PlayerListener {
    fun onPrepared() {}
    fun onCompletion() {}
    fun onError(message: String) {}
    fun onInfo(info: PlayerInfo) {}
}

/**
 * Common abstraction over two kernels. The app switches kernels via settings;
 * both implementations satisfy the same contract so the Activity stays kernel-agnostic.
 */
interface PlayerEngine {
    fun setSurface(holder: SurfaceHolder)
    fun setSurface(surface: Surface)
    fun setSurface(texture: SurfaceTexture)
    fun setDataSource(url: String)
    fun prepareAsync()
    fun start()
    fun pause()
    fun seekTo(positionMs: Long)
    fun getCurrentPosition(): Long
    fun getDuration(): Long
    fun isPlaying(): Boolean
    fun setListener(listener: PlayerListener)
    fun release()
    fun kernelName(): String
}
