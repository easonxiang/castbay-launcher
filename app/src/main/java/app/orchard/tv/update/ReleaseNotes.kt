package app.orchard.tv.update

import org.json.JSONObject

/**
 * What a release changed, as the update page shows it. The website's changelog-notes.json, curated
 * alongside each release:
 * {"releases": [{"v": "1.77", "zh": [...], "en": [...]}, ...]}, newest first.
 */
data class ReleaseNotes(val version: String, val changes: List<String>)

internal object ReleaseNotesParser {
    /** The product site's update endpoint uses Android version codes; curated notes map them to tags. */
    fun versionForCode(json: String, code: Int): String? {
        if (code <= 0) return null
        val releases = JSONObject(json).optJSONArray("releases") ?: return null
        return (0 until releases.length()).firstNotNullOfOrNull { i ->
            val release = releases.optJSONObject(i) ?: return@firstNotNullOfOrNull null
            val version = release.optString("v").takeIf { it.matches(Regex("\\d+(?:\\.\\d+)+")) }
                ?: return@firstNotNullOfOrNull null
            version.takeIf { release.optInt("code", -1) == code }
        }
    }

    /**
     * The releases after [current] up to [latest], newest first, in Chinese when [zh] (else English;
     * either falls back to the other where a release has only one). An owner several versions
     * behind sees everything the update brings, not only the latest release's notes.
     */
    fun parse(json: String, current: String, latest: String, zh: Boolean): List<ReleaseNotes> {
        val releases = JSONObject(json).optJSONArray("releases") ?: return emptyList()
        return (0 until releases.length()).mapNotNull { i ->
            val r = releases.optJSONObject(i) ?: return@mapNotNull null
            val v = r.optString("v").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            if (!Updates.newer(v, current) || Updates.newer(v, latest)) return@mapNotNull null
            val changes = lines(r, if (zh) "zh" else "en").ifEmpty { lines(r, if (zh) "en" else "zh") }
            changes.takeIf { it.isNotEmpty() }?.let { ReleaseNotes(v, it) }
        }.sortedWith { a, b -> if (Updates.newer(a.version, b.version)) -1 else if (Updates.newer(b.version, a.version)) 1 else 0 }
    }

    private fun lines(r: JSONObject, key: String): List<String> {
        val a = r.optJSONArray(key) ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optString(it).trim().takeIf(String::isNotEmpty) }
    }
}
