package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CategoryLocalization
import com.example.data.ChannelRepository
import kotlinx.coroutines.test.runTest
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
    fun `loads all 32292 channels and isolates all 378 adult channels`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ChannelRepository(context)
        val data = repo.loadDirectory()

        // Total count matches source JSON
        assertEquals(32292, data.stats.totalAllChannels)
        assertEquals(378, data.stats.totalAdultChannels)
        assertEquals(31914, data.stats.totalRegularChannels)

        // All 29 regular categories + uncategorized
        assertEquals(30, data.categories.size)
        assertTrue(data.categories.any { it.key == CategoryLocalization.UNCATEGORIZED_KEY })
        assertFalse(data.categories.any { it.key == CategoryLocalization.ADULT_KEY })

        // All 231 countries
        assertEquals(231, data.stats.countriesCount)
        assertTrue(data.stats.arabChannelsCount > 1000)
        assertTrue(data.stats.networksCount > 0)

        // Strict adult isolation invariant
        assertTrue(data.regularChannels.none { it.isAdult })
        assertTrue(data.regularChannels.none { it.isNsfw })
        assertTrue(data.regularChannels.none { "xxx" in it.categories })
        assertTrue(data.adultChannels.all { it.isAdult })

        // Field completeness spot checks
        assertTrue(data.stats.withWebsiteRegularCount > 24000)
        assertTrue(data.stats.closedRegularCount > 1500)
        assertTrue(data.regularChannels.any { it.altNames.isNotEmpty() })
        assertTrue(data.regularChannels.any { it.owners.isNotEmpty() })
        assertTrue(data.regularChannels.any { !it.launched.isNullOrBlank() })
        assertTrue(data.regularChannels.any { !it.replacedBy.isNullOrBlank() })

        // Requested PIN check
        assertEquals("12345", ChannelRepository.ADULT_PIN)
    }
}
