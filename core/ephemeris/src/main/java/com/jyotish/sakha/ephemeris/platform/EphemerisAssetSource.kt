package com.jyotish.sakha.ephemeris.platform

import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream

/**
 * Pure-JVM abstraction for locating and provisioning Swiss Ephemeris data files (.se1 / .eph).
 *
 * On Android, implementations copy bundled assets from `assets/ephe/` into `context.filesDir/ephe`.
 * In pure-JVM tests or CLI tools, [FileSystemEphemerisAssetSource] points directly at a directory on disk.
 */
interface EphemerisAssetSource {
    /** Directory where Swiss Ephemeris data files live (or will be copied to). */
    fun getEphemerisDirectory(): File

    /** Optional asset filenames available to copy into [getEphemerisDirectory]. */
    fun listAssetFiles(): List<String> = emptyList()

    /** Opens an [InputStream] for an asset filename returned by [listAssetFiles]. */
    fun openAsset(filename: String): InputStream
}

/**
 * Pure-JVM [EphemerisAssetSource] backed by an existing directory on disk.
 */
class FileSystemEphemerisAssetSource(
    private val ephemerisDirectory: File
) : EphemerisAssetSource {

    override fun getEphemerisDirectory(): File = ephemerisDirectory

    override fun listAssetFiles(): List<String> = emptyList()

    override fun openAsset(filename: String): InputStream {
        val file = File(ephemerisDirectory, filename)
        if (!file.exists()) {
            throw FileNotFoundException("Ephemeris file not found: ${file.absolutePath}")
        }
        return file.inputStream()
    }
}
