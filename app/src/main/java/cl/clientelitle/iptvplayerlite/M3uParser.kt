package cl.clientelitle.iptvplayerlite

import java.net.URI

data class TvChannel(
    val name: String,
    val url: String,
    val category: String,
    val logo: String? = null,
)

object M3uParser {
    private val attribute = Regex("""([\\w-]+)="([^"]*)"""")

    fun parse(text: String): List<TvChannel> {
        val result = linkedMapOf<String, TvChannel>()
        var pendingName: String? = null
        var pendingCategory = "Otros"
        var pendingLogo: String? = null

        text.removePrefix("\uFEFF").lineSequence().forEach { raw ->
            val line = raw.trim()
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    val comma = line.indexOf(',')
                    val metadata = if (comma >= 0) line.substring(0, comma) else line
                    val attrs = attribute.findAll(metadata)
                        .associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                    pendingName = if (comma >= 0) line.substring(comma + 1).trim()
                        else attrs["tvg-name"]?.trim()
                    pendingCategory = attrs["group-title"]?.trim()
                        ?.takeIf { it.isNotEmpty() } ?: "Otros"
                    pendingLogo = attrs["tvg-logo"]?.trim()?.takeIf { it.isNotEmpty() }
                }
                line.isNotEmpty() && !line.startsWith("#") && pendingName != null -> {
                    val uri = runCatching { URI(line) }.getOrNull()
                    if (uri?.scheme.equals("https", ignoreCase = true) &&
                        !uri?.host.isNullOrBlank()
                    ) {
                        val name = pendingName!!.ifBlank { "Canal" }
                        result.putIfAbsent(line, TvChannel(name, line, pendingCategory, pendingLogo))
                    }
                    pendingName = null
                    pendingCategory = "Otros"
                    pendingLogo = null
                }
            }
        }
        return result.values.toList()
    }
}
