package com.example

import com.example.data.M3uParser
import com.example.data.StreamFormat
import com.example.data.detectStreamFormat
import com.example.data.isLikelyM3uPlaylistUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamSupportTest {

    @Test
    fun `detects all major IPTV and media formats accurately`() {
        assertEquals(StreamFormat.HLS, detectStreamFormat("https://example.com/live/channel.m3u8?token=abc"))
        assertEquals(StreamFormat.DASH, detectStreamFormat("https://cdn.example.com/stream.mpd"))
        assertEquals(StreamFormat.SMOOTH_STREAMING, detectStreamFormat("https://cdn.example.com/live.ism/manifest"))
        assertEquals(StreamFormat.RTSP, detectStreamFormat("rtsp://cam.example.com:554/stream1"))
        assertEquals(StreamFormat.TS, detectStreamFormat("http://server.example.com:8080/live/123.ts"))
        assertEquals(StreamFormat.MP4, detectStreamFormat("https://cdn.example.com/video.mp4"))
        assertEquals(StreamFormat.MKV, detectStreamFormat("https://cdn.example.com/movie.mkv"))
        assertEquals(StreamFormat.WEBM, detectStreamFormat("https://cdn.example.com/clip.webm"))
        assertEquals(StreamFormat.FLV, detectStreamFormat("http://cdn.example.com/live.flv"))
        assertEquals(StreamFormat.AUDIO, detectStreamFormat("https://radio.example.com/stream.mp3"))
        assertEquals(StreamFormat.WEB, detectStreamFormat("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(isLikelyM3uPlaylistUrl("https://example.com/playlist.m3u"))
    }

    @Test
    fun `parses M3U playlist with headers and group titles`() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 group-title="News",Sample News HD
            #EXTVLCOPT:http-user-agent=CustomAgent/1.0
            #EXTVLCOPT:http-referrer=https://news.example.com/
            https://cdn.example.com/news.m3u8
            #EXTINF:-1 group-title="Sports",Sample Sports
            https://cdn.example.com/sports.mpd
        """.trimIndent()

        val items = M3uParser.parseText(sample)
        assertEquals(2, items.size)
        assertEquals("Sample News HD", items[0].title)
        assertEquals("News", items[0].group)
        assertEquals("CustomAgent/1.0", items[0].userAgent)
        assertEquals("https://news.example.com/", items[0].referrer)
        assertEquals(StreamFormat.HLS, items[0].format)
        assertEquals("Sample Sports", items[1].title)
        assertEquals(StreamFormat.DASH, items[1].format)
    }

    @Test
    fun `classifies imported IPTV entries into exact categories and isolates adult channels`() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 tvg-id="beinsports.qa" tvg-country="QA" group-title="رياضة",beIN Sports 1
            https://example.com/bein.m3u8
            #EXTINF:-1 group-title="XXX Adults",Red Channel +18
            https://example.com/red.m3u8
            #EXTINF:-1 group-title="قنوات للكبار",Adult Arabic Test
            https://example.com/adult.m3u8
            #EXTINF:-1 group-title="Movies",Cinema HD
            https://example.com/cinema.mpd
        """.trimIndent()

        val items = M3uParser.parseText(sample)
        assertEquals(4, items.size)

        val c0 = com.example.data.IptvClassifier.classify(items[0])
        assertEquals(false, c0.isAdult)
        assertEquals("sports", c0.categoryKey)
        assertEquals("QA", c0.countryCode)

        val c1 = com.example.data.IptvClassifier.classify(items[1])
        assertEquals(true, c1.isAdult)

        val c2 = com.example.data.IptvClassifier.classify(items[2])
        assertEquals(true, c2.isAdult)

        val c3 = com.example.data.IptvClassifier.classify(items[3])
        assertEquals(false, c3.isAdult)
        assertEquals("movies", c3.categoryKey)
    }
}
