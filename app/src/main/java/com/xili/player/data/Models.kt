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

data class PlayResult(val url: String, val headers: Map<String, String> = emptyMap())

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
            runCatching {
                val o = el.asJsonObject
                val api = o.str("api")
                if (api.isNotBlank()) {
                    sites.add(
                        Site(
                            key = o.str("key").ifEmpty { o.str("name") },
                            name = o.str("name", "未命名源"),
                            api = api,
                            type = o.int("type", 0),
                            searchable = o.int("searchable", 1) == 1,
                            ext = o.str("ext"),
                            playUrl = o.str("playUrl"),
                        )
                    )
                }
            }
        }
        val liveGroups = mutableListOf<LiveGroup>()
        root.getAsJsonArray("lives")?.forEach { el ->
            runCatching {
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
                    else -> Unit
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
                runCatching {
                    val o = el.asJsonObject
                    val id = o.str("type_id")
                    if (id.isNotEmpty()) list.add(VodClass(id, o.str("type_name", "未分类")))
                }
            }
        }
        return list
    }

    fun parseVodList(json: String): Pair<List<VodItem>, Int> {
        val items = mutableListOf<VodItem>()
        var pages = 1
        runCatching {
            val root = JsonParser.parseString(json).asJsonObject
            pages = root.int("pagecount", 1).coerceAtLeast(1)
            val pageElement = root.get("page")
            if (pageElement?.isJsonObject == true) {
                pages = pageElement.asJsonObject.int("pagecount", pages).coerceAtLeast(1)
            }
            val arr = root.getAsJsonArray("list") ?: return items to pages
            arr.forEach { el ->
                runCatching {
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

    fun parsePlayResult(json: String): PlayResult {
        return runCatching {
            val el = JsonParser.parseString(json.trim())
            if (el.isJsonObject) {
                val obj = el.asJsonObject
                val urlElement = obj.get("url") ?: obj.get("playUrl")
                val url = when {
                    urlElement == null || urlElement.isJsonNull -> ""
                    urlElement.isJsonArray && urlElement.asJsonArray.size() > 0 ->
                        urlElement.asJsonArray.get(0).asString
                    urlElement.isJsonPrimitive -> urlElement.asString
                    else -> ""
                }
                val headerElement = when {
                    obj.get("header")?.isJsonObject == true -> obj.getAsJsonObject("header")
                    obj.get("headers")?.isJsonObject == true -> obj.getAsJsonObject("headers")
                    else -> null
                }
                val headers = mutableMapOf<String, String>()
                headerElement?.entrySet()?.forEach { (key, value) ->
                    if (value.isJsonPrimitive) headers[key] = value.asString
                }
                PlayResult(url, headers)
            } else if (el.isJsonPrimitive) {
                PlayResult(el.asString)
            } else {
                PlayResult("")
            }
        }.getOrDefault(PlayResult(json.trim()))
    }

    fun parseM3U(text: String): List<LiveGroup> {
        val groups = LinkedHashMap<String, MutableList<LiveChannel>>()
        var name = ""; var logo = ""; var group = "默认分组"
        text.lines().forEach { line ->
            val l = line.trim()
            when {
                l.startsWith("#EXTINF") -> {
                    logo = l.substringAfter("tvg-logo=\"", "").substringBefore("\"")
                    group = l.substringAfter("group-title=\"", "默认分组").substringBefore("\"")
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

    private fun JsonObject.str(key: String, def: String = ""): String {
        if (!has(key) || get(key).isJsonNull) return def
        val value = get(key)
        return runCatching {
            if (value.isJsonPrimitive) value.asString else value.toString()
        }.getOrDefault(def)
    }

    private fun JsonObject.int(key: String, def: Int = 0): Int {
        if (!has(key) || get(key).isJsonNull) return def
        return runCatching { get(key).asInt }.getOrDefault(def)
    }
}
