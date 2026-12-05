package com.andyyang.newyingshi.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.andyyang.newyingshi.App
import com.andyyang.newyingshi.R
import com.andyyang.newyingshi.data.AppConfig
import com.andyyang.newyingshi.data.LiveChannel
import kotlinx.coroutines.launch

/** Live TV channel list, mirroring 影视仓's live-info panel entry point. */
class LiveActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: View
    private lateinit var tvEmpty: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_live)
        recyclerView = findViewById(R.id.recyclerView)
        progressBar = findViewById(R.id.progressBar)
        tvEmpty = findViewById(R.id.tvEmpty)
        recyclerView.layoutManager = GridLayoutManager(this, 4)

        val rawUrl = intent.getStringExtra(EXTRA_LIVE_URL).orEmpty()
        val channels = intent.getParcelableExtraCompat(EXTRA_CHANNELS)
        if (channels != null) {
            showChannels(channels)
        } else if (rawUrl.isNotBlank()) {
            load(rawUrl)
        } else {
            tvEmpty.visibility = View.VISIBLE
        }
    }

    private fun load(url: String) {
        progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            App.from(this@LiveActivity).repository.loadLivePlaylist(url)
                .onSuccess { showChannels(it) }
                .onFailure { e ->
                    progressBar.visibility = View.GONE
                    tvEmpty.visibility = View.VISIBLE
                    tvEmpty.text = "${getString(R.string.error_network)}: ${e.message}"
                }
        }
    }

    private fun showChannels(list: List<LiveChannel>) {
        progressBar.visibility = View.GONE
        if (list.isEmpty()) {
            tvEmpty.visibility = View.VISIBLE
            return
        }
        recyclerView.adapter = object : RecyclerView.Adapter<VH>() {
            override fun onCreateViewHolder(parent: android.view.ViewGroup, type: Int): VH {
                val v = layoutInflater.inflate(R.layout.item_live, parent, false)
                return VH(v)
            }
            override fun onBindViewHolder(holder: VH, pos: Int) {
                val ch = list[pos]
                holder.text.text = if (ch.group.isBlank()) ch.name else "[${ch.group}] ${ch.name}"
                holder.text.setOnClickListener { openPlayer(ch) }
            }
            override fun getItemCount() = list.size
        }
    }

    private fun openPlayer(ch: LiveChannel) {
        startActivity(Intent(this, PlayActivity::class.java).apply {
            putExtra(PlayActivity.EXTRA_URL, ch.url)
            putExtra(PlayActivity.EXTRA_TITLE, ch.name)
        })
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val text: TextView = view.findViewById(R.id.tvChannel)
    }

    companion object {
        const val EXTRA_LIVE_URL = "live_url"
        const val EXTRA_CHANNELS = "channels"
    }
}

private fun <T> android.os.Bundle.getParcelableExtraCompat(key: String): T? =
    @Suppress("DEPRECATION")
    getParcelable<T>(key)
