package com.jyotish.sakha.ephemeris.platform

/**
 * Pure-JVM logging abstraction replacing `android.util.Log` in ephemeris calculators.
 */
interface EphemerisLogger {
    fun d(tag: String, message: String)
    fun i(tag: String, message: String)
    fun w(tag: String, message: String, throwable: Throwable? = null)
    fun e(tag: String, message: String, throwable: Throwable? = null)
}

/**
 * No-op logger used by default in pure-JVM environments and unit tests.
 */
object NoOpEphemerisLogger : EphemerisLogger {
    override fun d(tag: String, message: String) = Unit
    override fun i(tag: String, message: String) = Unit
    override fun w(tag: String, message: String, throwable: Throwable?) = Unit
    override fun e(tag: String, message: String, throwable: Throwable?) = Unit
}

/**
 * Process-wide default logger hook for stateless calculator singletons.
 */
object EphemerisLogging {
    @Volatile
    var logger: EphemerisLogger = NoOpEphemerisLogger
}
