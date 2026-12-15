package dev.nitroos

import java.util.concurrent.CopyOnWriteArraySet

/** Minimal in-memory model. No notification body, title, preview or image is stored. */
data class NitroOngoingActivityCard(
    val key: String,
    val appName: String,
    val categoryLabel: String,
    val postedAt: Long
)

/** Process-local state shared by the notification listener and the Live Hub view. */
object NitroOngoingActivityStore {
    private val lock = Any()
    private val cards = LinkedHashMap<String, NitroOngoingActivityCard>()
    private val observers = CopyOnWriteArraySet<() -> Unit>()

    fun snapshot(): List<NitroOngoingActivityCard> = synchronized(lock) {
        cards.values.sortedByDescending { it.postedAt }
    }

    fun replace(items: List<NitroOngoingActivityCard>) {
        synchronized(lock) {
            cards.clear()
            items.sortedByDescending { it.postedAt }.take(MAX_CARDS).forEach { cards[it.key] = it }
        }
        notifyObservers()
    }

    fun upsert(card: NitroOngoingActivityCard) {
        synchronized(lock) {
            cards[card.key] = card
            while (cards.size > MAX_CARDS) {
                val oldest = cards.values.minByOrNull { it.postedAt } ?: break
                cards.remove(oldest.key)
            }
        }
        notifyObservers()
    }

    fun remove(key: String) {
        val changed = synchronized(lock) { cards.remove(key) != null }
        if (changed) notifyObservers()
    }

    fun clear() {
        val changed = synchronized(lock) {
            val hadItems = cards.isNotEmpty()
            cards.clear()
            hadItems
        }
        if (changed) notifyObservers()
    }

    fun addObserver(observer: () -> Unit) {
        observers.add(observer)
        observer()
    }

    fun removeObserver(observer: () -> Unit) {
        observers.remove(observer)
    }

    private fun notifyObservers() {
        observers.forEach { observer -> runCatching { observer() } }
    }

    private const val MAX_CARDS = 12
}
