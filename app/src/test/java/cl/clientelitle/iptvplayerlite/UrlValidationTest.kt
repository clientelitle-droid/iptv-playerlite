package cl.clientelitle.iptvplayerlite

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlValidationTest {
    private fun valid(raw: String): Boolean = runCatching {
        val uri = java.net.URI(raw)
        uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.path.orEmpty().contains(".m3u8", true)
    }.getOrDefault(false)

    @Test fun acceptsHttpsHlsManifest() { assertTrue(valid("https://example.org/live/index.m3u8")) }
    @Test fun rejectsHttpManifest() { assertFalse(valid("http://example.org/live/index.m3u8")) }
    @Test fun rejectsNonHlsUrl() { assertFalse(valid("https://example.org/live.mp4")) }
}
