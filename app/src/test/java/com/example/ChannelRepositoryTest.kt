package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CategoryLocalization
import com.example.data.ChannelRepository
import com.example.data.LogoRepository
import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChannelRepositoryTest {

    @Test
    fun `parses channels stream and strictly excludes adult channels`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ChannelRepository(context)
        val sampleJson = """
            [
              {
                "id": "AlJazeera.qa",
                "name": "Al Jazeera",
                "alt_names": ["الجزيرة"],
                "network": "Al Jazeera Media Network",
                "owners": ["Qatar Media"],
                "country": "QA",
                "categories": ["news"],
                "is_nsfw": false,
                "launched": "1996-11-01",
                "closed": null,
                "replaced_by": null,
                "website": "https://www.aljazeera.net"
              },
              {
                "id": "AdultTest.us",
                "name": "Adult Test",
                "alt_names": [],
                "network": null,
                "owners": [],
                "country": "US",
                "categories": ["movies"],
                "is_nsfw": true,
                "launched": null,
                "closed": null,
                "replaced_by": null,
                "website": null
              },
              {
                "id": "XxxCategory.fr",
                "name": "XXX Channel",
                "alt_names": [],
                "network": null,
                "owners": [],
                "country": "FR",
                "categories": ["xxx"],
                "is_nsfw": false,
                "launched": null,
                "closed": null,
                "replaced_by": null,
                "website": null
              }
            ]
        """.trimIndent()

        val data = repo.parseChannelsStream(ByteArrayInputStream(sampleJson.toByteArray(Charsets.UTF_8)))
        assertEquals(1, data.stats.totalAllChannels)
        assertEquals(1, data.stats.totalRegularChannels)
        assertEquals(1, data.regularChannels.size)
        assertEquals("AlJazeera.qa", data.regularChannels.first().id)
        assertFalse(data.channelsById.containsKey("AdultTest.us"))
        assertFalse(data.channelsById.containsKey("XxxCategory.fr"))
        assertEquals("https://iptv-org.github.io/api/channels.json", ChannelRepository.IPTV_ORG_CHANNELS_URL)
        assertFalse(data.categories.any { it.key == CategoryLocalization.ADULT_KEY })
    }

    @Test
    fun `parses logos json and prefers active PNG over inactive SVG`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val logoRepo = LogoRepository(context)
        val sampleLogos = """
            [
              {"channel":"AlJazeera.qa","feed":null,"in_use":false,"width":500,"height":500,"format":"SVG","url":"https://example.com/old.svg"},
              {"channel":"AlJazeera.qa","feed":null,"in_use":true,"width":512,"height":512,"format":"PNG","url":"https://example.com/live.png"}
            ]
        """.trimIndent()

        val map = logoRepo.parseLogosStream(ByteArrayInputStream(sampleLogos.toByteArray(Charsets.UTF_8)))
        assertEquals("https://example.com/live.png", map["AlJazeera.qa"])
        assertEquals("https://iptv-org.github.io/api/logos.json", LogoRepository.IPTV_ORG_LOGOS_URL)
    }
}
