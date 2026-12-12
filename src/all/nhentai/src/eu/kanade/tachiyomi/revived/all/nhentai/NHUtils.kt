package eu.kanade.tachiyomi.revived.all.nhentai

import java.text.SimpleDateFormat
import java.util.Locale
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object NHUtils {
    fun getArtists(document: Document): String =
        document.getTagNames("Artists").joinToString(", ")

    fun getGroups(document: Document): String? =
        document.getTagNames("Groups").takeIf(List<String>::isNotEmpty)?.joinToString(", ")

    fun getTagDescription(document: Document): String {
        val stringBuilder = StringBuilder()

        document.getTagNames("Categories").takeIf(List<String>::isNotEmpty)?.let { categories ->
            stringBuilder.append("Categories: ")
            stringBuilder.append(categories.joinToString(", "))
            stringBuilder.append("\n\n")
        }

        document.getTagNames("Parodies").takeIf(List<String>::isNotEmpty)?.let { parodies ->
            stringBuilder.append("Parodies: ")
            stringBuilder.append(parodies.joinToString(", "))
            stringBuilder.append("\n\n")
        }

        document.getTagNames("Characters").takeIf(List<String>::isNotEmpty)?.let { characters ->
            stringBuilder.append("Characters: ")
            stringBuilder.append(characters.joinToString(", "))
        }

        return stringBuilder.toString()
    }

    fun getTags(document: Document): String =
        document.getTagNames("Tags").sorted().joinToString(", ")

    fun getNumPages(document: Document): String =
        document.getTagNames("Pages").firstOrNull() ?: "Unknown"

    fun getFavorites(document: Document): String =
        document.selectFirst("button.fav-btn span.nobold")?.text()?.removeSurrounding("(", ")").orEmpty()

    fun getTime(document: Document): Long {
        val timeString = document
            .selectFirst("#tags .tag-container.field-name:matchesOwn((?i)^\\s*Uploaded:?\\s*$)")
            ?.nextElementSibling()
            ?.selectFirst("time[datetime]")
            ?.attr("datetime")
            ?.takeIf { it.isNotBlank() }
            ?: document.selectFirst("time[datetime]")?.attr("datetime").orEmpty()

        if (timeString.isBlank()) return 0L

        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSZ",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ssZ",
        )

        return formats.firstNotNullOfOrNull { pattern ->
            runCatching {
                SimpleDateFormat(pattern, Locale.US).parse(timeString)?.time
            }.getOrNull()
        } ?: 0L
    }

    /**
     * Values of the `#tags` section with the given heading. Sections are emitted per gallery and
     * omitted when empty, so positional selectors shift; the heading is the only stable anchor.
     */
    private fun Document.getTagNames(fieldName: String): List<String> =
        select("#tags > div.tag-container.field-name:matchesOwn((?i)^\\s*${Regex.escape(fieldName)}:?\\s*$)")
            .flatMap { it.select("> span > a .name") }
            .map { it.cleanTag() }
            .filter(String::isNotEmpty)

    private fun Element.cleanTag(): String = text().replace(Regex("\\(.*\\)"), "").trim()
}
