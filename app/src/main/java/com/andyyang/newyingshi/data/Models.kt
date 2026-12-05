package com.andyyang.newyingshi.data

import com.google.gson.annotations.SerializedName

/**
 * TVBox-compatible site configuration. Fields follow the de-facto TVBox JSON schema.
 * The app is a shell: it never bundles content, all endpoints are user-supplied.
 */
data class SiteConfig(
    @SerializedName("key") val key: String = "",
    @SerializedName("name") val name: String = "",
    @SerializedName("api") val api: String = "",
    @SerializedName("searchable") val searchable: Int = 1,
    @SerializedName("filterable") val filterable: Int = 1,
    @SerializedName("playerType") val playerType: Int? = null
)

data class LiveConfig(
    @SerializedName("name") val name: String = "",
    @SerializedName("url") val url: String = ""
)

/** Accepts both `site`/`live` and the common TVBox `sites`/`lives` spellings. */
data class AppConfig(
    @SerializedName("site") private val sitePrimary: List<SiteConfig> = emptyList(),
    @SerializedName("sites") private val sitesAlt: List<SiteConfig> = emptyList(),
    @SerializedName("live") private val livePrimary: List<LiveConfig> = emptyList(),
    @SerializedName("lives") private val livesAlt: List<LiveConfig> = emptyList()
) {
    val site: List<SiteConfig>
        get() = if (sitePrimary.isNotEmpty()) sitePrimary else sitesAlt

    val live: List<LiveConfig>
        get() = if (livePrimary.isNotEmpty()) livePrimary else livesAlt
}

data class VodCategory(
    @SerializedName("type_id") val typeId: String = "",
    @SerializedName("type_name") val typeName: String = ""
)

data class VodItem(
    @SerializedName("vod_id") val vodId: String = "",
    @SerializedName("vod_name") val vodName: String = "",
    @SerializedName("vod_pic") val vodPic: String = "",
    @SerializedName("vod_remarks") val vodRemarks: String = "",
    @SerializedName("vod_year") val vodYear: String = "",
    @SerializedName("vod_area") val vodArea: String = "",
    @SerializedName("vod_actor") val vodActor: String = "",
    @SerializedName("vod_director") val vodDirector: String = "",
    @SerializedName("vod_content") val vodContent: String = "",
    @SerializedName("vod_play_from") val vodPlayFrom: String = "",
    @SerializedName("vod_play_url") val vodPlayUrl: String = ""
)

data class CategoryResponse(
    @SerializedName("class") val categories: List<VodCategory> = emptyList()
)

data class VodListResponse(
    @SerializedName("list") val list: List<VodItem> = emptyList(),
    @SerializedName("pagecount") val pageCount: Int = 1,
    @SerializedName("total") val total: Int = 0
)

/** A playable episode parsed from the MacCMS play URL string. */
data class Episode(
    val sourceName: String,
    val title: String,
    val url: String
)

data class HistoryItem(
    val vodId: String,
    val siteKey: String,
    val title: String,
    val pic: String,
    val episodeUrl: String,
    val episodeTitle: String,
    val positionMs: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

/** Parses MacCMS `vod_play_from` / `vod_play_url` strings into sources and episodes. */
object PlayUrlParser {
    fun parse(vod: VodItem): List<Episode> {
        val sources = vod.vodPlayFrom.split("$$$").filter { it.isNotBlank() }
        val groups = vod.vodPlayUrl.split("$$$").filter { it.isNotBlank() }
        val result = mutableListOf<Episode>()
        for ((index, source) in sources.withIndex()) {
            val group = groups.getOrNull(index) ?: continue
            // Each episode is "title$url", separated by '#'
            group.split('#').forEach { entry ->
                val parts = entry.split('$', limit = 2)
                if (parts.size == 2 && parts[1].isNotBlank()) {
                    result.add(Episode(source.trim(), parts[0].trim(), parts[1].trim()))
                }
            }
        }
        return result
    }
}
