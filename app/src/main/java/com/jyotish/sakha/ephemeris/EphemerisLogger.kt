package com.jyotish.sakha.ephemeris

import android.util.Log

/**
 * Lightweight logger abstraction so ephemeris components do not call
 * [android.util.Log] directly when executed in pure-JVM tests.
 */
interface EphemerisLogger {
    fun d(tag: String, message: String) {}
    fun i(tag: String, message: String) {}
    fun w(tag: String, message: String, throwable: Throwable? = null) {}
    fun e(tag: String, message: String, throwable: Throwable? = null) {}

    companion object {
        val NO_OP: EphemerisLogger = object : EphemerisLogger {}
    }
}

/**
 * Default Android implementation delegating to [android.util.Log].
 */
object AndroidEphemerisLogger : EphemerisLogger {
    override fun d(tag: String, message: String) {
        Log.d(tag, message)
    }

    override fun i(tag: String, message: String) {
        Log.i(tag, message)
    }

    override fun w(tag: String, message: String, throwable: Throwable?) {
        if (throwable != null) {
            Log.w(tag, message, throwable)
        } else {
            Log.w(tag, message)
        }
    }

    override fun e(tag: String, message: String, throwable: Throwable?) {
        if (throwable != null) {
            Log.e(tag, message, throwable)
        } else {
            Log.e(tag, message)
        }
    }
}
