package app.orchard.tv.ui.wallpaper

import android.content.Context
import org.json.JSONObject

internal enum class LegalPage { Agreement, Privacy, Licenses }

internal data class LegalSection(val heading: String, val paragraphs: List<String>)
internal data class LegalDocument(val title: String, val sections: List<LegalSection>)

internal object LegalDocuments {
    fun load(context: Context, page: LegalPage): LegalDocument {
        val locale = if (java.util.Locale.getDefault().language == "zh") "zh" else "en"
        val key = if (page == LegalPage.Agreement) "terms" else "privacy"
        val root = JSONObject(context.assets.open("legal_content.json").bufferedReader().use { it.readText() })
        val document = root.getJSONObject("locales").getJSONObject(locale).getJSONObject(key)
        val sections = document.getJSONArray("sections")
        return LegalDocument(document.getString("title"), buildList {
            for (index in 0 until sections.length()) {
                val section = sections.getJSONObject(index)
                val paragraphs = section.getJSONArray("paragraphs")
                add(LegalSection(section.getString("heading"), buildList {
                    for (paragraph in 0 until paragraphs.length()) add(paragraphs.getString(paragraph))
                }))
            }
        })
    }
}
