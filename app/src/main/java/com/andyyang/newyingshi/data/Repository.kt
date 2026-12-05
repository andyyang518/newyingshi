package com.andyyang.newyingshi.data

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Fetches user-supplied config JSON and MacCMS-compatible APIs.
 * All network I/O is off the main thread. No content is bundled by the app.
 */
class Repository(private val configStore: ConfigStore) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    private val gson = Gson()

    suspend fun loadConfig(url: String): Result<AppConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val body = get(url.trim())
            val config = gson.fromJson(body, AppConfig::class.java)
                ?: error("配置内容为空")
            if (config.site.isEmpty()) error("配置中未找到站点列表")
            config
        }
    }

    suspend fun loadCategories(site: SiteConfig): Result<List<VodCategory>> = withContext(Dispatchers.IO) {
        if (site.api == DemoData.SITE_API) return@withContext Result.success(DemoData.categories)
        runCatching {
            val body = get("${site.api.trimEnd('/')}?ac=list")
            gson.fromJson(body, CategoryResponse::class.java)?.categories ?: emptyList()
        }
    }

    suspend fun loadVodList(
        site: SiteConfig,
        categoryId: String = "",
        page: Int = 1,
        keyword: String = ""
    ): Result<List<VodItem>> = withContext(Dispatchers.IO) {
        if (site.api == DemoData.SITE_API) {
            return@withContext Result.success(
                DemoData.items.filter { categoryId.isBlank() || it.vodId.startsWith("sintel") == (categoryId == "1") }
            )
        }
        runCatching {
            val base = site.api.trimEnd('/')
            val url = if (keyword.isNotBlank()) {
                "$base?ac=videolist&wd=${URLEncoder.encode(keyword, "UTF-8")}&pg=$page"
            } else {
                "$base?ac=videolist&t=$categoryId&pg=$page"
            }
            gson.fromJson(get(url), VodListResponse::class.java)?.list ?: emptyList()
        }
    }

    /** Fetches a user-supplied M3U/TXT live playlist and parses it into channels. */
    suspend fun loadLivePlaylist(url: String): Result<List<LiveChannel>> = withContext(Dispatchers.IO) {
        runCatching { LivePlaylistParser.parse(get(url.trim())) }
    }

    suspend fun loadDetail(site: SiteConfig, vodId: String): Result<VodItem> = withContext(Dispatchers.IO) {
        if (site.api == DemoData.SITE_API) {
            val item = DemoData.items.firstOrNull { it.vodId == vodId }
            return@withContext if (item != null) Result.success(item) else Result.failure(Exception("未找到演示条目"))
        }
        runCatching {
            val body = get("${site.api.trimEnd('/')}?ac=videolist&ids=$vodId")
            val list = gson.fromJson(body, VodListResponse::class.java)?.list
            list?.firstOrNull() ?: error("未找到详情")
        }
    }

    private fun get(url: String): String {
        require(url.startsWith("http://") || url.startsWith("https://")) { "仅支持 http/https 地址" }
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "NewYingShi/0.1 (open-source TV shell)")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            return response.body?.string() ?: error("响应体为空")
        }
    }
}
