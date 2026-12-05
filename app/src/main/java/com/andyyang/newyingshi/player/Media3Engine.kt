package com.andyyang.newyingshi.player

import android.content.Context
import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.SurfaceHolder
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/** Media3 ExoPlayer fallback kernel (Apache-2.0). Used when FSPlayer is unavailable. */
class Media3Engine(private val context: Context) : PlayerEngine {

    private var player: ExoPlayer? = null
    private var listener: PlayerListener? = null

    override fun setSurface(holder: SurfaceHolder) {
        ensurePlayer().setVideoSurfaceHolder(holder)
    }

    override fun setSurface(surface: Surface) {
        ensurePlayer().setVideoSurface(surface)
    }

    override fun setSurface(texture: SurfaceTexture) {
        ensurePlayer().setVideoSurface(Surface(texture))
    }

    override fun setDataSource(url: String) {
        ensurePlayer().setMediaItem(MediaItem.fromUri(url))
    }

    override fun prepareAsync() = ensurePlayer().prepare()

    override fun start() = ensurePlayer().play()

    override fun pause() = ensurePlayer().pause()

    override fun seekTo(positionMs: Long) = ensurePlayer().seekTo(positionMs)

    override fun getCurrentPosition(): Long = player?.currentPosition ?: 0L

    override fun getDuration(): Long = player?.duration ?: 0L

    override fun isPlaying(): Boolean = player?.isPlaying == true

    override fun setListener(listener: PlayerListener) {
        this.listener = listener
    }

    override fun release() {
        player?.release()
        player = null
    }

    override fun kernelName(): String = "Media3"

    private fun ensurePlayer(): ExoPlayer {
        player?.let { return it }
        val p = ExoPlayer.Builder(context).build()
        p.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> listener?.onPrepared()
                    Player.STATE_ENDED -> listener?.onCompletion()
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                listener?.onError("Media3 error: ${error.message}")
            }
        })
        player = p
        return p
    }

    fun currentInfo(): PlayerInfo {
        val p = player ?: return PlayerInfo(kernel = kernelName())
        val format = p.videoSize.let { "${it.width}x${it.height}" }
        return PlayerInfo(
            kernel = kernelName(),
            resolution = format,
            state = p.playbackState.toString()
        )
    }
}
