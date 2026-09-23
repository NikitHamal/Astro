package com.jyotish.sakha.data.ai.provider

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Base64
import java.util.Random
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object QwenCookieGenerator {

    private const val CUSTOM_BASE64_CHARS = "DGi0YA7BemWnQjCl4_bR3f8SKIF9tUz/xhr2oEOgPpac=61ZqwTudLkM5vHyNXsVJ"

    private val random = Random()

    private val HASH_FIELDS = mapOf(
        16 to "split",  // plugin hash: "count|hash" (replace only hash part)
        17 to "full",   // canvas hash
        18 to "full",   // UA hash 1
        31 to "full",   // UA hash 2
        34 to "full",   // URL hash
        36 to "full"    // doc attribute hash (10-100)
    )

    private data class BrowserPreset(
        val platform: String,
        val webglRenderer: String,
        val vendor: String
    )

    // Mirrors Neb qwen_proxy PLATFORM_PRESETS. Default to a Mac profile + zh-CN:
    // that is what a typical Qwen web user looks like and it passes the WAF
    // more often than Win32 + en-US.
    private val MAC_M4 = BrowserPreset(
        platform = "MacIntel",
        webglRenderer = "ANGLE (Apple, ANGLE Metal Renderer: Apple M4, Unspecified Version)|Google Inc. (Apple)",
        vendor = "Google Inc."
    )
    private val MAC_M1 = BrowserPreset(
        platform = "MacIntel",
        webglRenderer = "ANGLE (Apple, ANGLE Metal Renderer: Apple M1, Unspecified Version)|Google Inc. (Apple)",
        vendor = "Google Inc."
    )

    private val SCREEN_PRESETS = listOf(
        "1920|1080|283|1080|158|0|1920|1080|1920|922|0|0",
        "1470|956|283|797|158|0|1470|956|1470|798|0|0",
        "2560|1440|283|1440|158|0|2560|1440|2560|1282|0|0"
    )

    private val FIXED_TEMPLATE = mapOf(
        "deviceId" to "84985177a19a010dea49",
        "sdkVersion" to "websdk-2.3.15d",
        "field3" to "91",
        "field4" to "1|15",
        "language" to "zh-CN",
        "timezoneOffset" to "-480",
        "colorDepth" to "16705151|12791",
        "field9" to "5",
        "field11" to "10",
        "field13" to "30|30",
        "field14" to "0",
        "field15" to "28",
        "pluginCount" to "5",
        "field29" to "8",
        "touchInfo" to "-1|0|0|0|0",
        "field32" to "11",
        "field35" to "0",
        "mode" to "P"
    )

    fun generateDeviceId(): String {
        val chars = "0123456789abcdef"
        val sb = StringBuilder()
        for (i in 0 until 20) {
            sb.append(chars[random.nextInt(chars.length)])
        }
        return sb.toString()
    }

    fun generateHash(): Long {
        return random.nextLong() and 0xFFFFFFFFL
    }

    fun generateFingerprint(): String {
        val config = FIXED_TEMPLATE.toMutableMap()
        val preset = if (random.nextBoolean()) MAC_M4 else MAC_M1
        val deviceId = generateDeviceId()
        val currentTimestamp = System.currentTimeMillis()

        val pluginHash = generateHash()
        val canvasHash = generateHash()
        val uaHash1 = generateHash()
        val uaHash2 = generateHash()
        val urlHash = generateHash()
        val docHash = random.nextInt(91) + 10 // 10..100

        val fields = mutableListOf<String>()
        fields.add(deviceId)
        fields.add(config["sdkVersion"] ?: "")
        fields.add(currentTimestamp.toString())
        fields.add(config["field3"] ?: "")
        fields.add(config["field4"] ?: "")
        fields.add(config["language"] ?: "")
        fields.add(config["timezoneOffset"] ?: "")
        fields.add(config["colorDepth"] ?: "")
        fields.add(SCREEN_PRESETS[random.nextInt(SCREEN_PRESETS.size)])
        fields.add(config["field9"] ?: "")
        fields.add(preset.platform)
        fields.add(config["field11"] ?: "")
        fields.add(preset.webglRenderer)
        fields.add(config["field13"] ?: "")
        fields.add(config["field14"] ?: "")
        fields.add(config["field15"] ?: "")
        fields.add("${config["pluginCount"]}|$pluginHash")
        fields.add(canvasHash.toString())
        fields.add(uaHash1.toString())
        fields.add("1")
        fields.add("0")
        fields.add("1")
        fields.add("0")
        fields.add(config["mode"] ?: "P")
        fields.add("0")
        fields.add("0")
        fields.add("0")
        fields.add("416")
        fields.add(preset.vendor)
        fields.add(config["field29"] ?: "")
        fields.add(config["touchInfo"] ?: "")
        fields.add(uaHash2.toString())
        fields.add(config["field32"] ?: "")
        fields.add(currentTimestamp.toString())
        fields.add(urlHash.toString())
        fields.add(config["field35"] ?: "")
        fields.add(docHash.toString())

        return fields.joinToString("^")
    }

    fun lzwCompress(data: String?, bits: Int, charFunc: (Int) -> Char): String {
        if (data == null) return ""

        val dictionary = mutableMapOf<String, Int>()
        val dictToCreate = mutableMapOf<String, Boolean>()

        var enlargeIn = 2
        var dictSize = 3
        var numBits = 2

        val result = mutableListOf<Char>()
        var value = 0
        var position = 0

        for (i in 0 until data.length) {
            val c = data[i].toString()
            if (!dictionary.containsKey(c)) {
                dictionary[c] = dictSize
                dictSize++
                dictToCreate[c] = true
            }
        }

        var w = ""
        for (i in 0 until data.length) {
            val c = data[i].toString()
            val wc = w + c
            if (dictionary.containsKey(wc)) {
                w = wc
            } else {
                if (dictToCreate.containsKey(w)) {
                    if (w[0].code < 256) {
                        for (b in 0 until numBits) {
                            value = value shl 1
                            if (position == bits - 1) {
                                position = 0
                                result.add(charFunc(value))
                                value = 0
                            } else {
                                position++
                            }
                        }
                        var charCode = w[0].code
                        for (b in 0 until 8) {
                            value = (value shl 1) or (charCode and 1)
                            if (position == bits - 1) {
                                position = 0
                                result.add(charFunc(value))
                                value = 0
                            } else {
                                position++
                            }
                            charCode = charCode shr 1
                        }
                    } else {
                        var charCode = 1
                        for (b in 0 until numBits) {
                            value = (value shl 1) or charCode
                            if (position == bits - 1) {
                                position = 0
                                result.add(charFunc(value))
                                value = 0
                            } else {
                                position++
                            }
                            charCode = 0
                        }
                        charCode = w[0].code
                        for (b in 0 until 16) {
                            value = (value shl 1) or (charCode and 1)
                            if (position == bits - 1) {
                                position = 0
                                result.add(charFunc(value))
                                value = 0
                            } else {
                                position++
                            }
                            charCode = charCode shr 1
                        }
                    }
                    enlargeIn--
                    if (enlargeIn == 0) {
                        enlargeIn = 1 shl numBits
                        numBits++
                    }
                    dictToCreate.remove(w)
                } else {
                    var charCode = dictionary[w] ?: 0
                    for (b in 0 until numBits) {
                        value = (value shl 1) or (charCode and 1)
                        if (position == bits - 1) {
                            position = 0
                            result.add(charFunc(value))
                            value = 0
                        } else {
                            position++
                        }
                        charCode = charCode shr 1
                    }
                }
                enlargeIn--
                if (enlargeIn == 0) {
                    enlargeIn = 1 shl numBits
                    numBits++
                }
                dictionary[wc] = dictSize
                dictSize++
                w = c
            }
        }

        if (w.isNotEmpty()) {
            if (dictToCreate.containsKey(w)) {
                if (w[0].code < 256) {
                    for (b in 0 until numBits) {
                        value = value shl 1
                        if (position == bits - 1) {
                            position = 0
                            result.add(charFunc(value))
                            value = 0
                        } else {
                            position++
                        }
                    }
                    var charCode = w[0].code
                    for (b in 0 until 8) {
                        value = (value shl 1) or (charCode and 1)
                        if (position == bits - 1) {
                            position = 0
                            result.add(charFunc(value))
                            value = 0
                        } else {
                            position++
                        }
                        charCode = charCode shr 1
                    }
                } else {
                    var charCode = 1
                    for (b in 0 until numBits) {
                        value = (value shl 1) or charCode
                        if (position == bits - 1) {
                            position = 0
                            result.add(charFunc(value))
                            value = 0
                        } else {
                            position++
                        }
                        charCode = 0
                    }
                    charCode = w[0].code
                    for (b in 0 until 16) {
                        value = (value shl 1) or (charCode and 1)
                        if (position == bits - 1) {
                            position = 0
                            result.add(charFunc(value))
                            value = 0
                        } else {
                            position++
                        }
                        charCode = charCode shr 1
                    }
                }
                enlargeIn--
                if (enlargeIn == 0) {
                    enlargeIn = 1 shl numBits
                    numBits++
                }
                dictToCreate.remove(w)
            } else {
                var charCode = dictionary[w] ?: 0
                for (b in 0 until numBits) {
                    value = (value shl 1) or (charCode and 1)
                    if (position == bits - 1) {
                        position = 0
                        result.add(charFunc(value))
                        value = 0
                    } else {
                        position++
                    }
                    charCode = charCode shr 1
                }
            }
            enlargeIn--
            if (enlargeIn == 0) {
                numBits++
            }
        }

        var endCode = 2
        for (b in 0 until numBits) {
            value = (value shl 1) or (endCode and 1)
            if (position == bits - 1) {
                position = 0
                result.add(charFunc(value))
                value = 0
            } else {
                position++
            }
            endCode = endCode shr 1
        }

        while (true) {
            value = value shl 1
            if (position == bits - 1) {
                result.add(charFunc(value))
                break
            }
            position++
        }

        return result.joinToString("")
    }

    fun customEncode(data: String?, urlSafe: Boolean): String {
        if (data == null) return ""
        val compressed = lzwCompress(data, 6) { index ->
            CUSTOM_BASE64_CHARS[index]
        }
        if (!urlSafe) {
            val mod = compressed.length % 4
            if (mod == 1) return "$compressed==="
            if (mod == 2) return "$compressed=="
            if (mod == 3) return "$compressed="
        }
        return compressed
    }

    fun generateCookies(fingerprint: String): Map<String, String> {
        val fields = fingerprint.split("^").toMutableList()
        val currentTimestamp = System.currentTimeMillis()

        for (entry in HASH_FIELDS.entries) {
            val idx = entry.key
            if (idx >= fields.size) continue
            val typ = entry.value
            if (typ == "split") {
                val parts = fields[idx].split("|")
                if (parts.size == 2) {
                    fields[idx] = "${parts[0]}|${generateHash()}"
                }
            } else if (typ == "full") {
                if (idx == 36) {
                    fields[idx] = (random.nextInt(91) + 10).toString()
                } else {
                    fields[idx] = generateHash().toString()
                }
            }
        }

        if (33 < fields.size) {
            fields[33] = currentTimestamp.toString()
        }

        val ssxmodItnaData = fields.joinToString("^")
        val ssxmodItna = "1-" + customEncode(ssxmodItnaData, true)

        val ssxmodItna2Data = listOf(
            fields[0],
            fields[1],
            fields[23],
            "0", "", "0", "", "", "0", "0", "0",
            fields[32],
            fields[33],
            "0", "0", "0", "0", "0"
        ).joinToString("^")
        val ssxmodItna2 = "1-" + customEncode(ssxmodItna2Data, true)

        return mapOf(
            "ssxmod_itna" to ssxmodItna,
            "ssxmod_itna2" to ssxmodItna2,
            "rawData" to ssxmodItnaData
        )
    }

    private fun generateKeyIv(seed: String): Pair<ByteArray, ByteArray> {
        val digest = MessageDigest.getInstance("SHA-256")
        val seedHash = digest.digest(seed.toByteArray(Charsets.UTF_8))
        val key = seedHash.copyOfRange(0, 16)
        val iv = seedHash.copyOfRange(16, 32)
        return key to iv
    }

    private fun encryptAesCbc(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray {
        val secretKeySpec = SecretKeySpec(key, "AES")
        val ivParameterSpec = IvParameterSpec(iv)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec, ivParameterSpec)
        return cipher.doFinal(data)
    }

    private fun md5(str: String): String {
        val digest = MessageDigest.getInstance("MD5")
        val hash = digest.digest(str.toByteArray(Charsets.UTF_8))
        val sb = java.lang.StringBuilder()
        for (b in hash) {
            sb.append(String.format("%02x", b))
        }
        return sb.toString()
    }

    fun generateBxUa(fingerprint: String, timestamp: Long = System.currentTimeMillis()): String {
        val fields = fingerprint.split("^")
        if (fields.size < 29) return ""

        fun q(s: String): String {
            val sb = StringBuilder("\"")
            for (c in s) {
                when (c) {
                    '"' -> sb.append("\\\"")
                    '\\' -> sb.append("\\\\")
                    '\n' -> sb.append("\\n")
                    '\r' -> sb.append("\\r")
                    '\t' -> sb.append("\\t")
                    else -> if (c.code < 0x20) sb.append(String.format("\\u%04x", c.code)) else sb.append(c)
                }
            }
            return sb.append("\"").toString()
        }

        val rnd = random.nextInt(9000) + 1000
        val checksumStr = "$fingerprint$timestamp$rnd"
        val cs = md5(checksumStr).take(8)
        // Compact separators (no spaces), exactly like the web client / Neb reference.
        val payloadJson = StringBuilder().apply {
            append("{\"v\":\"231\",\"ts\":").append(timestamp)
            append(",\"fp\":").append(q(fingerprint))
            append(",\"d\":{\"deviceId\":").append(q(fields[0]))
            append(",\"sdkVer\":").append(q(fields[1]))
            append(",\"lang\":").append(q(fields[5]))
            append(",\"tz\":").append(q(fields[6]))
            append(",\"platform\":").append(q(fields[10]))
            append(",\"renderer\":").append(q(fields[12]))
            append(",\"mode\":").append(q(fields[23]))
            append(",\"vendor\":").append(q(fields[28]))
            append("},\"rnd\":").append(rnd)
            append(",\"seq\":1,\"cs\":").append(q(cs))
            append("}")
        }.toString()

        val (key, iv) = generateKeyIv(fingerprint)
        val encrypted = encryptAesCbc(payloadJson.toByteArray(Charsets.UTF_8), key, iv)

        val encryptedB64 = Base64.getEncoder().encodeToString(encrypted)
        return "231!$encryptedB64"
    }

    // Midtoken cache: one token is good for ~50 calls (mirrors Neb). Call
    // invalidateMidtoken() when an attempt fails so the next one mints fresh.
    @Volatile private var cachedMidtoken: String? = null
    @Volatile private var midtokenUses: Int = 0

    fun invalidateMidtoken() {
        cachedMidtoken = null
        midtokenUses = 0
    }

    suspend fun fetchMidtoken(forceRefresh: Boolean = false): String? = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            val cached = cachedMidtoken
            if (!cached.isNullOrBlank() && midtokenUses < 50) {
                midtokenUses++
                return@withContext cached
            }
        }
        try {
            val url = URL("https://sg-wum.alibaba.com/w/wu.json")
            val connection = url.openConnection() as HttpURLConnection
            connection.apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 10000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            }
            if (connection.responseCode == 200) {
                val text = connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
                val match = Regex("""(?:umx\.wu|__fycb)\('([^']+)'\)""").find(text)
                val token = match?.groupValues?.get(1)
                if (!token.isNullOrBlank()) {
                    cachedMidtoken = token
                    midtokenUses = 1
                    return@withContext token
                }
            }
            null
        } catch (e: Exception) {
            null
        }
    }
}
