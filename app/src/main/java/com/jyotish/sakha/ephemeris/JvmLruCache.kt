package com.jyotish.sakha.ephemeris

/**
 * Pure-JVM thread-safe bounded LRU cache to replace [android.util.LruCache]
 * in ephemeris calculators so they execute cleanly on standard JVM test runners.
 */
class JvmLruCache<K : Any, V : Any>(private val maxSize: Int) {
    init {
        require(maxSize > 0) { "maxSize must be > 0, got $maxSize" }
    }

    private val map = object : LinkedHashMap<K, V>(maxSize + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean {
            return size > maxSize
        }
    }

    @Synchronized
    fun get(key: K): V? = map[key]

    @Synchronized
    fun put(key: K, value: V): V? = map.put(key, value)

    @Synchronized
    fun remove(key: K): V? = map.remove(key)

    @Synchronized
    fun evictAll() {
        map.clear()
    }

    @Synchronized
    fun size(): Int = map.size
}
