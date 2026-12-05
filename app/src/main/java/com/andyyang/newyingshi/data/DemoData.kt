package com.andyyang.newyingshi.data

/**
 * Built-in demo catalog for first-run validation.
 * Metadata is embedded; video files are public sample media hosted by W3C.
 * No commercial content is bundled or distributed.
 */
object DemoData {
    const val SITE_KEY = "demo"
    const val SITE_API = "demo://local"

    val site = SiteConfig(
        key = SITE_KEY,
        name = "演示",
        api = SITE_API,
        searchable = 0,
        filterable = 0
    )

    val config: AppConfig = AppConfig(sitePrimary = listOf(site))

    val categories = listOf(
        VodCategory(typeId = "1", typeName = "演示影片"),
        VodCategory(typeId = "2", typeName = "开放样片")
    )

    val items = listOf(
        VodItem(
            vodId = "sintel-trailer",
            vodName = "Sintel 预告片",
            vodPic = "https://media.w3.org/2010/05/sintel/poster.png",
            vodYear = "2010",
            vodArea = "CC-BY",
            vodActor = "Blender Foundation",
            vodDirector = "Blender Foundation",
            vodContent = "开放授权样片，用于验证详情页、选集、播放与历史记录。",
            vodPlayFrom = "演示线路",
            vodPlayUrl = "预告片\$https://media.w3.org/2010/05/sintel/trailer.mp4"
        ),
        VodItem(
            vodId = "bunny-trailer",
            vodName = "Big Buck Bunny 预告片",
            vodPic = "https://media.w3.org/2010/05/bunny/poster.png",
            vodYear = "2008",
            vodArea = "CC-BY",
            vodActor = "Blender Foundation",
            vodDirector = "Blender Foundation",
            vodContent = "开放授权样片，用于验证 FSPlayer / Media3 双内核播放。",
            vodPlayFrom = "演示线路",
            vodPlayUrl = "预告片\$https://media.w3.org/2010/05/bunny/trailer.mp4"
        )
    )
}
