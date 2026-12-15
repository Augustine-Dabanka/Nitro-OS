package dev.nitroos

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NitroOngoingActivityStoreTest {
    @Before
    fun setUp() {
        NitroOngoingActivityStore.clear()
    }

    @After
    fun tearDown() {
        NitroOngoingActivityStore.clear()
    }

    @Test
    fun replaceSortsNewestFirstAndCapsAtTwelveCards() {
        val items = (1L..14L).map { timestamp ->
            NitroOngoingActivityCard(
                key = "key-$timestamp",
                appName = "App $timestamp",
                categoryLabel = "Progress",
                postedAt = timestamp
            )
        }

        NitroOngoingActivityStore.replace(items)

        val result = NitroOngoingActivityStore.snapshot()
        assertEquals(12, result.size)
        assertEquals("App 14", result.first().appName)
        assertEquals("App 3", result.last().appName)
    }

    @Test
    fun upsertReplacesAnExistingCardAndRemoveClearsIt() {
        NitroOngoingActivityStore.upsert(
            NitroOngoingActivityCard("same-key", "Old name", "Navigation", 1L)
        )
        NitroOngoingActivityStore.upsert(
            NitroOngoingActivityCard("same-key", "Updated name", "Call", 2L)
        )

        val result = NitroOngoingActivityStore.snapshot()
        assertEquals(1, result.size)
        assertEquals("Updated name", result.single().appName)
        assertEquals("Call", result.single().categoryLabel)

        NitroOngoingActivityStore.remove("same-key")
        assertTrue(NitroOngoingActivityStore.snapshot().isEmpty())
    }

    @Test
    fun clearRemovesAllCardsAndObserverCanBeDetached() {
        var notifications = 0
        val observer: () -> Unit = { notifications++ }
        NitroOngoingActivityStore.addObserver(observer)
        try {
            NitroOngoingActivityStore.upsert(
                NitroOngoingActivityCard("key", "Maps", "Navigation", 1L)
            )
            assertEquals(2, notifications)
            NitroOngoingActivityStore.clear()
            assertTrue(NitroOngoingActivityStore.snapshot().isEmpty())
            assertEquals(3, notifications)
        } finally {
            NitroOngoingActivityStore.removeObserver(observer)
        }
        NitroOngoingActivityStore.upsert(
            NitroOngoingActivityCard("another", "Clock", "Background activity", 2L)
        )
        assertEquals(3, notifications)
        assertFalse(NitroOngoingActivityStore.snapshot().isEmpty())
    }
}
