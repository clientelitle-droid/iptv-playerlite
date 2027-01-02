package cl.clientelitle.iptvplayerlite

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uParserTest {
    @Test fun readsNamesGroupsAndLogos() {
        val list = M3uParser.parse(
            """#EXTM3U
#EXTINF:-1 tvg-id="one" tvg-logo="https://img.example/one.png" group-title="Noticias",Canal Uno
https://media.example/one.m3u8
#EXTINF:-1 group-title="Deportes",Canal Dos
https://media.example/two/index.m3u8
"""
        )
        assertEquals(2, list.size)
        assertEquals("Canal Uno", list[0].name)
        assertEquals("Noticias", list[0].category)
        assertEquals("https://img.example/one.png", list[0].logo)
    }

    @Test fun ignoresHttpAndInvalidEntries() {
        val list = M3uParser.parse(
            """#EXTM3U
#EXTINF:-1,No seguro
http://media.example/live.m3u8
#EXTINF:-1,Seguro
https://media.example/live.m3u8
"""
        )
        assertEquals(1, list.size)
        assertEquals("Seguro", list.single().name)
    }

    @Test fun removesDuplicateUrls() {
        val list = M3uParser.parse(
            """#EXTM3U
#EXTINF:-1,Uno
https://media.example/live.m3u8
#EXTINF:-1,Dos
https://media.example/live.m3u8
"""
        )
        assertEquals(1, list.size)
    }
}
