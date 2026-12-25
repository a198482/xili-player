package com.xili.player.data

import com.google.gson.JsonObject
import com.google.gson.JsonParser

data class Site(
    val key: String,
    val name: String,
    val api: String,
    val type: Int = 0,
    val searchable: Boolean = true,
    val ext: String = "",
    val playUrl: String = "",
)

data class VodClass(val typeId: String, val typeName: String)

data class VodItem(
    val vodId: String,
    val name: String,
    val pic: String,
    val remarks: String = "",
)

data class VodSource(val name: String, val episodes: List<Episode>)

data class Episode(val title: String, val url: String)

data class VodDetail(
    val vodId: String,
    val name: String,
    val pic: String,
    val content: String = "",
    val year: String = "",
    val typeName: String = "",
    val area: String = "",
    val director: String = "",
    val actor: String = "",
    val remarks: String = "",
    val sources: List<VodSource> = emptyList(),
)

data class LiveGroup(
    val name: String,
    val channels: List<LiveChannel>,
    val remoteUrl: String = "",
)

data class LiveChannel(
    val name: String,
    val urls: List<String>,
    val logo: String = "",
    val group: String = "",
)

data class XiliConfig(
    val sites: List<Site> = emptyList(),
    val liveGroups: List<LiveGroup> = emptyList(),
    val spider: String = "",
)

object ConfigParser {

    fun parseConfig(json: String): XiliConfig {
        val root = JsonParser.parseString(json).asJsonObject
        val sites = mutableListOf<Site>()
        root.getAsJsonArray("sites")?.forEach { el ->
            val o = el.asJsonObject
            sites.add(
                Site(
                    key = o.str("key"),
                    name = o.str("name"),
                    api = o.str("api"),
                    type = o.int("type", 0),
                    searchable = o.int("searchable", 1) == 1,
                    ext = o.str("ext"),
                    playUrl = o.str("playUrl"),
                )
            )
        }
        val liveGroups = mutableListOf<LiveGroup>()
        root.getAsJsonArray("lives")?.forEach { el ->
            val o = el.asJsonObject
            when {
                o.has("channels") -> {
                    val channels = mutableListOf<LiveChannel>()
                    o.getAsJsonArray("channels")?.forEach { c ->
                        val co = c.asJsonObject
                        val urls = mutableListOf<String>()
                        co.getAsJsonArray("urls")?.forEach { u -> urls.add(u.asString) }
                        channels.add(LiveChannel(co.str("name"), urls, group = o.str("group")))
                    }
                    liveGroups.add(LiveGroup(o.str("group", "直播"), channels))
                }
                o.has("url") -> {
                    liveGroups.add(LiveGroup("", emptyList(), remoteUrl = o.str("url")))
                }
            }
        }
        return XiliConfig(sites, liveGroups, root.str("spider"))
    }

    fun parseVodClass(json: String): List<VodClass> {
        val list = mutableListOf<VodClass>()
        runCatching {
            val arr = JsonParser.parseString(json).asJsonObject.getAsJsonArray("class") ?: return list
            arr.forEach { el ->
                val o = el.asJsonObject
                val id = o.str("type_id")
                if (id.isNotEmpty()) list.add(VodClass(id, o.str("type_name", "未分类")))
            }
        }
        return list
    }

    fun parseVodList(json: String): Pair<List<VodItem>, Int> {
        val items = mutableListOf<VodItem>()
        var pages = 1
        runCatching {
            val root = JsonParser.parseString(json).asJsonObject
            root.getAsJsonObject("page")?.let { pages = it.int("pagecount", 1).coerceAtLeast(1) }
            val arr = root.getAsJsonArray("list") ?: return items to pages
            arr.forEach { el ->
                val o = el.asJsonObject
                items.add(
                    VodItem(
                        vodId = o.str("vod_id"),
                        name = o.str("vod_name"),
                        pic = o.str("vod_pic"),
                        remarks = o.str("vod_remarks"),
                    )
                )
            }
        }
        return items to pages
    }

    fun parseVodDetail(json: String): VodDetail? {
        return runCatching {
            val arr = JsonParser.parseString(json).asJsonObject.getAsJsonArray("list") ?: return null
            if (arr.size() == 0) return null
            val o = arr.get(0).asJsonObject
            val froms = o.str("vod_play_from").split("$$$").filter { it.isNotBlank() }
            val urlBlocks = o.str("vod_play_url").split("$$$")
            val sources = mutableListOf<VodSource>()
            froms.forEachIndexed { i, from ->
                val eps = mutableListOf<Episode>()
                val block = urlBlocks.getOrElse(i) { "" }
                block.split("#").forEach { seg ->
                    val idx = seg.indexOf('$')
                    if (idx > 0) eps.add(Episode(seg.substring(0, idx), seg.substring(idx + 1)))
                }
                if (eps.isNotEmpty()) sources.add(VodSource(from, eps))
            }
            VodDetail(
                vodId = o.str("vod_id"),
                name = o.str("vod_name"),
                pic = o.str("vod_pic"),
                content = o.str("vod_content"),
                year = o.str("vod_year"),
                typeName = o.str("type_name"),
                area = o.str("vod_area"),
                director = o.str("vod_director"),
                actor = o.str("vod_actor"),
                remarks = o.str("vod_remarks"),
                sources = sources,
            )
        }.getOrNull()
    }

    fun parsePlayResult(json: String): String {
        return runCatching {
            val el = JsonParser.parseString(json.trim())
            if (el.isJsonObject) {
                val url = el.asJsonObject.str("url")
                if (url.isNotEmpty()) return url
            }
            json.trim()
        }.getOrDefault("")
    }

    fun parseM3U(text: String): List<LiveGroup> {
        val groups = LinkedHashMap<String, MutableList<LiveChannel>>()
        var name = ""; var logo = ""; var group = "默认分组"
        text.lines().forEach { line ->
            val l = line.trim()
            when {
                l.startsWith("#EXTINF") -> {
                    logo = Regex("tvg-logo=\\"([^\\"]*)\\"").find(l)?.groupValues?.get(1) ?: ""
                    group = Regex("group-title=\\"([^\\"]*)\\"").find(l)?.groupValues?.get(1) ?: "默认分组"
                    name = l.substringAfterLast(",").trim()
                }
                l.isNotEmpty() && !l.startsWith("#") -> {
                    val ch = LiveChannel(name.ifEmpty { "频道" }, listOf(l), logo, group)
                    groups.getOrPut(group) { mutableListOf() }.add(ch)
                    name = ""
                }
            }
        }
        return groups.map { LiveGroup(it.key, it.value) }
    }

    fun parseTxt(text: String): List<LiveGroup> {
        val groups = LinkedHashMap<String, MutableList<LiveChannel>>()
        var current = "默认分组"
        text.lines().forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty()) return@forEach
            if (line.endsWith(",#genre#")) {
                current = line.removeSuffix(",#genre#")
                groups.getOrPut(current) { mutableListOf() }
                return@forEach
            }
            val parts = line.split(",")
            if (parts.size >= 2) {
                val name = parts[0].trim()
                val urls = parts.subList(1, parts.size).map { it.trim() }.filter { it.isNotEmpty() }
                if (urls.isNotEmpty()) {
                    groups.getOrPut(current) { mutableListOf() }
                        .add(LiveChannel(name, urls, group = current))
                }
            }
        }
        return groups.map { LiveGroup(it.key, it.value) }
    }

    private fun JsonObject.str(key: String, def: String = ""): String =
        if (has(key) && !get(key).isJsonNull) get(key).asString else def

    private fun JsonObject.int(key: String, def: Int = 0): Int =
        if (has(key) && !get(key).isJsonNull) get(key).asInt else def
}
