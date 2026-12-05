package com.andyyang.newyingshi.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.andyyang.newyingshi.App
import com.andyyang.newyingshi.data.PlayUrlParser
import com.andyyang.newyingshi.data.SiteConfig
import com.andyyang.newyingshi.databinding.ActivityDetailBinding
import kotlinx.coroutines.launch

class DetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val siteKey = intent.getStringExtra(EXTRA_SITE_KEY).orEmpty()
        val siteApi = intent.getStringExtra(EXTRA_SITE_API).orEmpty()
        val vodId = intent.getStringExtra(EXTRA_VOD_ID).orEmpty()
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val pic = intent.getStringExtra(EXTRA_PIC).orEmpty()

        binding.tvTitle.text = title
        val site = SiteConfig(key = siteKey, api = siteApi)

        lifecycleScope.launch {
            App.from(this@DetailActivity).repository.loadDetail(site, vodId)
                .onSuccess { vod ->
                    binding.tvMeta.text = listOf(vod.vodYear, vod.vodArea, vod.vodActor)
                        .filter { it.isNotBlank() }.joinToString(" · ")
                    binding.tvDesc.text = vod.vodContent.replace(Regex("<[^>]+>"), "")

                    val episodes = PlayUrlParser.parse(vod)
                    binding.episodeContainer.removeAllViews()
                    episodes.forEach { ep ->
                        val view = TextView(this@DetailActivity).apply {
                            text = "${ep.sourceName} · ${ep.title}"
                            textSize = 16f
                            setTextColor(resources.getColor(com.andyyang.newyingshi.R.color.category_text, theme))
                            setPadding(16, 20, 16, 20)
                            isFocusable = true
                            setOnClickListener {
                                App.from(this@DetailActivity).configStore.addHistory(
                                    com.andyyang.newyingshi.data.HistoryItem(
                                        vodId = vodId, siteKey = siteKey, title = title,
                                        pic = pic, episodeUrl = ep.url, episodeTitle = ep.title
                                    )
                                )
                                startActivity(Intent(this@DetailActivity, PlayActivity::class.java).apply {
                                    putExtra(PlayActivity.EXTRA_URL, ep.url)
                                    putExtra(PlayActivity.EXTRA_TITLE, "$title · ${ep.title}")
                                })
                            }
                        }
                        binding.episodeContainer.addView(view)
                    }
                    if (episodes.isEmpty()) {
                        binding.tvDesc.append("\n\n未解析到可播放地址")
                    }
                }
                .onFailure { e ->
                    Toast.makeText(this@DetailActivity, "详情加载失败: ${e.message}", Toast.LENGTH_LONG).show()
                }
        }
    }

    companion object {
        const val EXTRA_SITE_KEY = "site_key"
        const val EXTRA_SITE_API = "site_api"
        const val EXTRA_VOD_ID = "vod_id"
        const val EXTRA_TITLE = "title"
        const val EXTRA_PIC = "pic"
    }
}
