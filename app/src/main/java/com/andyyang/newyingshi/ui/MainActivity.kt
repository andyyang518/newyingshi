package com.andyyang.newyingshi.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.andyyang.newyingshi.App
import com.andyyang.newyingshi.R
import com.andyyang.newyingshi.data.AppConfig
import com.andyyang.newyingshi.data.SiteConfig
import com.andyyang.newyingshi.data.VodItem
import com.andyyang.newyingshi.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var config: AppConfig
    private var currentSite: SiteConfig? = null
    private var currentCategoryId: String = ""
    private val adapter = VodAdapter { openDetail(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.recyclerView.layoutManager = GridLayoutManager(this, 5)
        binding.recyclerView.adapter = adapter

        loadConfig()
    }

    private fun isDirectApi(api: String): Boolean =
        api.startsWith("http://") || api.startsWith("https://")

    private fun loadConfig() {
        val url = App.from(this).configStore.configUrl
        if (url.isBlank()) {
            binding.tvHint.text = getString(R.string.config_empty)
            binding.tvHint.setOnClickListener { openSettings() }
            Toast.makeText(this, R.string.config_empty, Toast.LENGTH_LONG).show()
            return
        }
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            App.from(this@MainActivity).repository.loadConfig(url)
                .onSuccess { cfg ->
                    config = cfg
                    binding.tvHint.text = "站点: ${cfg.site.size} 个 · 直播: ${cfg.live.size} 个 · 长按打开设置"
                    binding.tvHint.setOnLongClickListener { openSettings(); true }
                    // 直播入口：在分类栏首位插入"直播"按钮
                    if (cfg.live.isNotEmpty()) {
                        val liveView = TextView(this@MainActivity).apply {
                            text = "直播"
                            textSize = 16f
                            setTextColor(resources.getColor(R.color.category_text, theme))
                            setPadding(24, 16, 24, 16)
                            isFocusable = true
                            setOnClickListener { openLive(cfg) }
                        }
                        binding.categoryContainer.addView(liveView)
                    }
                    val savedKey = App.from(this@MainActivity).configStore.selectedSiteKey
                    val site = cfg.site.firstOrNull { it.key == savedKey && isDirectApi(it.api) }
                        ?: cfg.site.firstOrNull { isDirectApi(it.api) }
                    if (site == null) {
                        binding.progressBar.visibility = View.GONE
                        binding.tvEmpty.visibility = View.VISIBLE
                        binding.tvEmpty.text = "配置中未找到可直接访问的 MacCMS 站点（当前版本不支持 spider/JS 站点）"
                        return@onSuccess
                    }
                    binding.tvEmpty.visibility = View.GONE
                    selectSite(site)
                }
                .onFailure { e ->
                    binding.progressBar.visibility = View.GONE
                    binding.tvEmpty.visibility = View.VISIBLE
                    binding.tvEmpty.text = "${getString(R.string.error_network)}: ${e.message}"
                }
        }
    }

    private fun selectSite(site: SiteConfig) {
        currentSite = site
        App.from(this).configStore.selectedSiteKey = site.key
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            App.from(this@MainActivity).repository.loadCategories(site)
                .onSuccess { categories ->
                    binding.categoryContainer.removeAllViews()
                    if (::config.isInitialized && config.live.isNotEmpty()) {
                        val liveView = TextView(this@MainActivity).apply {
                            text = "直播"
                            textSize = 16f
                            setTextColor(resources.getColor(R.color.category_text, theme))
                            setPadding(24, 16, 24, 16)
                            isFocusable = true
                            setOnClickListener { openLive(config) }
                        }
                        binding.categoryContainer.addView(liveView)
                    }
                    categories.forEach { category ->
                        val view = TextView(this@MainActivity).apply {
                            text = category.typeName
                            textSize = 16f
                            setTextColor(resources.getColor(R.color.category_text, theme))
                            setPadding(24, 16, 24, 16)
                            isFocusable = true
                            setOnClickListener { loadList(site, category.typeId) }
                        }
                        binding.categoryContainer.addView(view)
                    }
                    if (categories.isNotEmpty()) {
                        loadList(site, categories.first().typeId)
                    } else {
                        loadList(site, "")
                    }
                }
                .onFailure { loadList(site, "") }
        }
    }

    private fun loadList(site: SiteConfig, categoryId: String) {
        currentCategoryId = categoryId
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            App.from(this@MainActivity).repository.loadVodList(site, categoryId)
                .onSuccess { list ->
                    binding.progressBar.visibility = View.GONE
                    adapter.submit(list)
                    binding.tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                }
                .onFailure { e ->
                    binding.progressBar.visibility = View.GONE
                    binding.tvEmpty.visibility = View.VISIBLE
                    binding.tvEmpty.text = "${getString(R.string.error_network)}: ${e.message}"
                }
        }
    }

    private fun openDetail(item: VodItem) {
        val site = currentSite ?: return
        val intent = Intent(this, DetailActivity::class.java).apply {
            putExtra(DetailActivity.EXTRA_SITE_KEY, site.key)
            putExtra(DetailActivity.EXTRA_SITE_API, site.api)
            putExtra(DetailActivity.EXTRA_VOD_ID, item.vodId)
            putExtra(DetailActivity.EXTRA_TITLE, item.vodName)
            putExtra(DetailActivity.EXTRA_PIC, item.vodPic)
        }
        startActivity(intent)
    }

    private fun openLive(cfg: AppConfig) {
        val live = cfg.live.firstOrNull() ?: return
        startActivity(Intent(this, LiveActivity::class.java).apply {
            putExtra(LiveActivity.EXTRA_LIVE_URL, live.url)
        })
    }

    private fun openSettings(): Boolean {
        startActivity(Intent(this, SettingsActivity::class.java))
        return true
    }
}
