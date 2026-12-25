package com.xili.player.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object Repository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private const val UA =
        "Mozilla/5.0 (Linux; Android 12; XiliPlayer) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"

    fun httpGet(url: String, headers: Map<String, String> = emptyMap()): String {
        val req = Request.Builder().url(url)
            .header("User-Agent", UA)
            .apply { headers.forEach { (k, v) -> header(k, v) } }
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw java.io.IOException("HTTP ${resp.code}")
            return resp.body?.string() ?: ""
        }
    }

    suspend fun loadConfig(context: Context): XiliConfig = withContext(Dispatchers.IO) {
        val url = Settings.vodConfigUrl(context).trim()
        if (url.isEmpty()) XiliConfig()
        else runCatching { ConfigParser.parseConfig(httpGet(url)) }
            .getOrElse {
                val groups = parseLiveText(url, httpGet(url))
                XiliConfig(liveGroups = groups)
            }
    }

    suspend fun loadLiveGroups(context: Context, config: XiliConfig): List<LiveGroup> =
        withContext(Dispatchers.IO) {
            val result = mutableListOf<LiveGroup>()
            config.liveGroups.forEach { g ->
                if (g.remoteUrl.isNotEmpty()) {
                    runCatching {
                        result.addAll(parseLiveText(g.remoteUrl, httpGet(g.remoteUrl)))
                    }
                } else if (g.channels.isNotEmpty()) {
                    result.add(g)
                }
            }
            val extra = Settings.liveUrl(context).trim()
            if (extra.isNotEmpty()) {
                runCatching { result.addAll(parseLiveText(extra, httpGet(extra))) }
            }
            result
        }

    private fun parseLiveText(url: String, text: String): List<LiveGroup> {
        val t = text.trim()
        return when {
            t.startsWith("#EXTM3U") -> ConfigParser.parseM3U(t)
            t.contains("#genre#") -> ConfigParser.parseTxt(t)
            url.endsWith(".m3u") || url.endsWith(".m3u8") -> ConfigParser.parseM3U(t)
            else -> ConfigParser.parseTxt(t)
        }
    }

    suspend fun fetchVodClass(site: Site): List<VodClass> = withContext(Dispatchers.IO) {
        runCatching { ConfigParser.parseVodClass(httpGet(vodApi(site, "ac=list"))) }
            .getOrDefault(emptyList())
    }

    suspend fun fetchVodList(site: Site, typeId: String, page: Int): Pair<List<VodItem>, Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                ConfigParser.parseVodList(httpGet(vodApi(site, "ac=list&class=$typeId&page=$page")))
            }.getOrDefault(emptyList<VodItem>() to 1)
        }

    suspend fun fetchVodDetail(site: Site, vodId: String): VodDetail? =
        withContext(Dispatchers.IO) {
            runCatching {
                ConfigParser.parseVodDetail(httpGet(vodApi(site, "ac=videolist&ids=$vodId")))
            }.getOrNull()
        }

    suspend fun search(site: Site, keyword: String): List<VodItem> =
        withContext(Dispatchers.IO) {
            runCatching {
                ConfigParser.parseVodList(
                    httpGet(vodApi(site, "ac=list&wd=${URLEncoder.encode(keyword, \"UTF-8\")}"))
                ).first
            }.getOrDefault(emptyList())
        }

    suspend fun resolvePlayUrl(site: Site, rawUrl: String): Pair<String, Map<String, String>> =
        withContext(Dispatchers.IO) {
            var finalUrl = rawUrl
            var headers = emptyMap<String, String>()
            if (site.playUrl.isNotEmpty()) {
                runCatching {
                    val resp = httpGet(site.playUrl + URLEncoder.encode(rawUrl, "UTF-8"))
                    finalUrl = ConfigParser.parsePlayResult(resp).ifEmpty { rawUrl }
                }
            }
            val idx = finalUrl.indexOf('|')
            if (idx > 0) {
                finalUrl.substring(idx + 1).split("&").forEach { kv ->
                    val p = kv.split("=", limit = 2)
                    if (p.size == 2) headers = headers + (p[0] to p[1])
                }
                finalUrl = finalUrl.substring(0, idx)
            }
            finalUrl to headers
        }

    private fun vodApi(site: Site, query: String): String {
        val base = site.api.trim()
        return if (base.contains("?")) "$base&$query" else "$base?$query"
    }
}

object Settings {
    private const val SP = "xili_settings"

    private fun sp(context: Context): SharedPreferences =
        context.getSharedPreferences(SP, Context.MODE_PRIVATE)

    fun vodConfigUrl(context: Context): String =
        sp(context).getString("vod_config", "") ?: ""

    fun saveVodConfigUrl(context: Context, url: String) =
        sp(context).edit().putString("vod_config", url).apply()

    fun liveUrl(context: Context): String =
        sp(context).getString("live_url", "") ?: ""

    fun saveLiveUrl(context: Context, url: String) =
        sp(context).edit().putString("live_url", url).apply()
}

data class HistoryEntry(
    val siteKey: String,
    val vodId: String,
    val name: String,
    val pic: String,
    val sourceIndex: Int,
    val episodeIndex: Int,
    val positionMs: Long,
)

object HistoryStore {
    private const val SP = "xili_history"
    private const val KEY = "entries"

    private fun sp(context: Context) = context.getSharedPreferences(SP, Context.MODE_PRIVATE)

    fun load(context: Context): List<HistoryEntry> {
        val raw = sp(context).getString(KEY, "") ?: ""
        if (raw.isEmpty()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val p = line.split("\u0001")
            if (p.size < 7) return@mapNotNull null
            HistoryEntry(p[0], p[1], p[2], p[3], p[4].toIntOrNull() ?: 0, p[5].toIntOrNull() ?: 0, p[6].toLongOrNull() ?: 0L)
        }.sortedByDescending { it.positionMs }.take(30)
    }

    fun save(context: Context, entry: HistoryEntry) {
        val list = load(context).toMutableList()
        list.removeAll { it.siteKey == entry.siteKey && it.vodId == entry.vodId }
        list.add(0, entry.copy(positionMs = System.currentTimeMillis()))
        val raw = list.take(30).joinToString("\n") {
            listOf(it.siteKey, it.vodId, it.name, it.pic, it.sourceIndex, it.episodeIndex, it.positionMs)
                .joinToString("\u0001")
        }
        sp(context).edit().putString(KEY, raw).apply()
    }
}
