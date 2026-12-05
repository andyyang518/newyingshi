package com.andyyang.newyingshi.ui

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.SurfaceHolder
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.andyyang.newyingshi.App
import com.andyyang.newyingshi.data.ConfigStore
import com.andyyang.newyingshi.databinding.ActivityPlayBinding
import com.andyyang.newyingshi.player.FsPlayerEngine
import com.andyyang.newyingshi.player.Media3Engine
import com.andyyang.newyingshi.player.PlayerEngine
import com.andyyang.newyingshi.player.PlayerInfo
import com.andyyang.newyingshi.player.PlayerListener

class PlayActivity : AppCompatActivity(), SurfaceHolder.Callback {

    private lateinit var binding: ActivityPlayBinding
    private var engine: PlayerEngine? = null
    private var url: String = ""
    private var infoVisible = false
    private val handler = Handler(Looper.getMainLooper())
    private val infoTick = object : Runnable {
        override fun run() {
            if (infoVisible) refreshInfo()
            handler.postDelayed(this, 1000)
        }
    }
    private val listener = object : PlayerListener {
        override fun onPrepared() {
            engine?.start()
            refreshInfo()
        }
        override fun onCompletion() { finish() }
        override fun onError(message: String) {
            Toast.makeText(this@PlayActivity, message, Toast.LENGTH_LONG).show()
        }
        override fun onInfo(info: PlayerInfo) {
            if (infoVisible) binding.infoOverlay.update(info)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPlayBinding.inflate(layoutInflater)
        setContentView(binding.root)
        url = intent.getStringExtra(EXTRA_URL).orEmpty()
        binding.tvTitle.text = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        if (url.isBlank()) {
            Toast.makeText(this, "播放地址为空", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        binding.surfaceView.holder.addCallback(this)
        createEngine(App.from(this).configStore.playerKernel)
        handler.post(infoTick)
    }

    private fun createEngine(kernel: String) {
        engine?.release()
        engine = when (kernel) {
            ConfigStore.KERNEL_MEDIA3 -> Media3Engine(this)
            else -> FsPlayerEngine(this)
        }
        engine?.setListener(listener)
        if (binding.surfaceView.holder.surface?.isValid == true) {
            engine?.setSurface(binding.surfaceView.holder)
            engine?.setDataSource(url)
            engine?.prepareAsync()
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        engine?.setSurface(holder)
        engine?.setDataSource(url)
        engine?.prepareAsync()
    }
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
    override fun surfaceDestroyed(holder: SurfaceHolder) { engine?.release() }

    /** Fix: overlay previously showed duration in the resolution field. */
    private fun refreshInfo() {
        val e = engine ?: return
        val info = when (e) {
            is FsPlayerEngine -> e.currentInfo()
            is Media3Engine -> e.currentInfo()
            else -> PlayerInfo(kernel = e.kernelName())
        }
        binding.infoOverlay.update(info)
    }

    private fun toggleInfo() {
        infoVisible = !infoVisible
        binding.infoOverlay.visibility = if (infoVisible) View.VISIBLE else View.GONE
        if (infoVisible) refreshInfo()
    }

    private fun switchKernel() {
        val store = App.from(this).configStore
        val next = if (store.playerKernel == ConfigStore.KERNEL_FSPLAYER)
            ConfigStore.KERNEL_MEDIA3 else ConfigStore.KERNEL_FSPLAYER
        store.playerKernel = next
        engine?.release()
        engine = null
        createEngine(next)
        binding.surfaceView.holder.surface?.let { engine?.setSurface(it) }
        engine?.setDataSource(url)
        engine?.prepareAsync()
        Toast.makeText(this, "已切换内核: ${engine?.kernelName()}", Toast.LENGTH_SHORT).show()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val e = engine ?: return super.onKeyDown(keyCode, event)
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                if (e.isPlaying()) e.pause() else e.start(); return true
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> { e.seekTo(e.getCurrentPosition() + 10_000); return true }
            KeyEvent.KEYCODE_DPAD_LEFT -> { e.seekTo((e.getCurrentPosition() - 10_000).coerceAtLeast(0)); return true }
            KeyEvent.KEYCODE_DPAD_UP -> { toggleInfo(); return true }
            KeyEvent.KEYCODE_DPAD_DOWN -> { switchKernel(); return true }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        handler.removeCallbacks(infoTick)
        engine?.release()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_URL = "url"
        const val EXTRA_TITLE = "title"
    }
}
