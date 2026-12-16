package com.jyotish.sakha.ephemeris.platform

/**
 * Pure-JVM bounded cache interface replacing `android.util.LruCache` in ephemeris calculators.
 */
interface ChartCache<K : Any, V : Any> {
    fun get(key: K): V?
    fun put(key: K, value: V): V?
    fun remove(key: K): V?
    fun clear()
    fun size(): Int
    fun maxSize(): Int
}

/**
 * Thread-safe, pure-JVM LRU cache backed by an access-ordered [LinkedHashMap].
 */
class InMemoryLruChartCache<K : Any, V : Any>(
    private val maxEntries: Int
) : ChartCache<K, V> {

    init {
        require(maxEntries > 0) { "maxEntries must be positive, was $maxEntries" }
    }

    private val map = object : LinkedHashMap<K, V>(maxEntries, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean {
            return size > maxEntries
        }
    }

    @Synchronized
    override fun get(key: K): V? = map[key]

    @Synchronized
    override fun put(key: K, value: V): V? = map.put(key, value)

    @Synchronized
    override fun remove(key: K): V? = map.remove(key)

    @Synchronized
    override fun clear() {
        map.clear()
    }

    @Synchronized
    override fun size(): Int = map.size

    override fun maxSize(): Int = maxEntries
}
