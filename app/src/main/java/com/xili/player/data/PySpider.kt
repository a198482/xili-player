package com.xili.player.data

import com.chaquo.python.Python

/** 在应用进程内执行 TVBox / OK 影视 Python 爬虫，并以其 JSON 返回值对接原生界面。 */
object PySpider {
    private val sourceCache = mutableMapOf<String, String>()

    fun home(site: Site): String = dispatch(site, "home")

    fun category(site: Site, typeId: String, page: Int): String =
        dispatch(site, "category", typeId, page.toString())

    fun search(site: Site, keyword: String, page: Int = 1): String =
        dispatch(site, "search", keyword, page.toString())

    fun detail(site: Site, vodId: String): String = dispatch(site, "detail", vodId)

    fun play(site: Site, playId: String): String = dispatch(site, "play", playId)

    private fun dispatch(
        site: Site,
        action: String,
        arg1: String = "",
        arg2: String = "",
    ): String {
        val cached = synchronized(sourceCache) { sourceCache[site.api] }
        val source = cached ?: Repository.httpGet(site.api).also { text ->
            synchronized(sourceCache) { sourceCache[site.api] = text }
        }
        val bridge = Python.getInstance().getModule("xili_bridge")
        return bridge.callAttr(
            "dispatch",
            action,
            site.key,
            site.api,
            source,
            site.ext,
            arg1,
            arg2,
        ).toString()
    }
}
