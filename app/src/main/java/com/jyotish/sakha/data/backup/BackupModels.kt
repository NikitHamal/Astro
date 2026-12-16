package com.jyotish.sakha.data.backup

import com.jyotish.sakha.core.model.Gender
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.ai.provider.AiGenerationSettings
import com.jyotish.sakha.data.ai.provider.ProviderConfig
import com.jyotish.sakha.data.ai.provider.ProviderModel
import com.jyotish.sakha.data.ai.provider.ProviderProtocol
import com.jyotish.sakha.data.local.ChartEntity
import com.jyotish.sakha.data.local.ConversationEntity
import com.jyotish.sakha.data.local.MessageEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

enum class RestoreMode {
    MERGE,
    REPLACE
}

sealed class BackupValidationError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class InvalidJson(cause: Throwable? = null) :
        BackupValidationError("Invalid JSON format", cause)

    class UnsupportedSchemaVersion(val foundVersion: Int, val maxSupported: Int) :
        BackupValidationError("Unsupported schema version: $foundVersion (max supported: $maxSupported)")

    class CorruptData(val reason: String) :
        BackupValidationError("Corrupt backup data: $reason")
}

data class BackupPreview(
    val schemaVersion: Int,
    val appVersion: String,
    val createdAt: Long,
    val chartCount: Int,
    val conversationCount: Int,
    val messageCount: Int
)

data class BackupSummary(
    val chartCount: Int,
    val conversationCount: Int,
    val messageCount: Int
)

@Serializable
data class JyotishBackupArchive(
    val schemaVersion: Int,
    val appVersion: String = "",
    val createdAt: Long = 0L,
    val charts: List<BackupChart> = emptyList(),
    val conversations: List<BackupConversation> = emptyList(),
    val messages: List<BackupMessage> = emptyList(),
    val preferences: BackupPreferences = BackupPreferences()
)

@Serializable
data class BackupChart(
    val id: Long = 0L,
    val name: String,
    val dateTime: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val location: String,
    val julianDay: Double,
    val ayanamsa: Double,
    val ayanamsaName: String,
    val ascendant: Double,
    val midheaven: Double,
    val planetPositions: List<BackupPlanetPosition>,
    val houseCusps: List<Double>,
    val houseSystem: String,
    val gender: String = Gender.OTHER.name,
    val createdAt: Long = 0L
)

@Serializable
data class BackupPlanetPosition(
    val planet: String,
    val longitude: Double,
    val latitude: Double,
    val distance: Double,
    val speed: Double,
    val sign: String,
    val degree: Double,
    val minutes: Double,
    val seconds: Double,
    val isRetrograde: Boolean,
    val nakshatra: String,
    val nakshatraPada: Int,
    val house: Int,
    val isOnHouseCusp: Boolean = false
)

@Serializable
data class BackupConversation(
    val id: Long = 0L,
    val title: String,
    val providerId: String,
    val model: String,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val pinned: Boolean = false,
    val qwenChatId: String? = null,
    val qwenParentId: String? = null
)

@Serializable
data class BackupMessage(
    val id: Long = 0L,
    val conversationId: Long,
    val role: String,
    val content: String,
    val thinking: String? = null,
    val toolCallsJson: String? = null,
    val toolCallId: String? = null,
    val toolName: String? = null,
    val createdAt: Long = 0L
)

@Serializable
data class BackupPreferences(
    val astrology: BackupAstrologySettings? = null,
    val themeMode: String? = null,
    val languageCode: String? = null,
    val hasCompletedOnboarding: Boolean? = null,
    val lastSelectedChartId: Long? = null,
    val wisdomDraw: BackupWisdomDraw? = null,
    val ai: BackupAiPreferences? = null
)

@Serializable
data class BackupAstrologySettings(
    val nodeMode: String,
    val ayanamsa: String,
    val houseSystem: String,
    val dashaYearBasis: String,
    val ashtamangalaMode: String,
    val outerPlanetMode: String
)

@Serializable
data class BackupWisdomDraw(
    val epochDay: Long,
    val nakshatra: Int,
    val quote: Int
)

@Serializable
data class BackupAiPreferences(
    val selectedProviderId: String? = null,
    val selectedModelId: String? = null,
    val settings: BackupAiGenerationSettings? = null,
    val providers: List<BackupProviderConfig> = emptyList()
)

@Serializable
data class BackupAiGenerationSettings(
    val temperature: Float = 0.7f,
    val topP: Float = 1.0f,
    val maxTokens: Int = 8192,
    val reasoningEffort: String = "medium",
    val customSystemPrompt: String = "",
    val attachChartDossier: Boolean = true,
    val enableTools: Boolean = true,
    val maxAgentSteps: Int = 12
)

/**
 * Non-secret AI provider configuration for backup.
 * Intentionally omits `apiKey` so credentials are never serialized into backup files.
 */
@Serializable
data class BackupProviderConfig(
    val id: String,
    val name: String,
    val description: String = "",
    val protocol: String,
    val baseUrl: String,
    val isBuiltIn: Boolean = true,
    val requiresApiKey: Boolean = true,
    val enabled: Boolean = true,
    val models: List<BackupProviderModel> = emptyList(),
    val customHeaders: Map<String, String> = emptyMap(),
    val chatPath: String = "",
    val modelsPath: String = "",
    val authHeaderName: String = "",
    val authHeaderPrefix: String = "",
    val queryParams: Map<String, String> = emptyMap(),
    val extraBodyJson: String = "",
    val useStreaming: Boolean = true,
    val sendTools: Boolean = true
)

@Serializable
data class BackupProviderModel(
    val id: String,
    val label: String,
    val providerId: String,
    val thinking: Boolean = false,
    val nativeTools: Boolean = true,
    val context: String = "",
    val isCustom: Boolean = false,
    val protocolOverride: String? = null
)

/**
 * Pure serialization, validation, and secret-stripping codec for JyotishSakha backups.
 */
object BackupCodec {
    const val CURRENT_SCHEMA_VERSION = 1

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    private val sensitiveKeyFragments = listOf(
        "authorization",
        "api-key",
        "apikey",
        "api_key",
        "token",
        "secret",
        "cookie",
        "password",
        "credential",
        "bearer",
        "auth"
    )

    fun encode(archive: JyotishBackupArchive): String = json.encodeToString(archive)

    /**
     * Parses and validates raw backup JSON without mutating any local app state.
     * Throws [BackupValidationError] if malformed, unsupported version, or structurally corrupt.
     */
    fun decodeAndValidate(rawJson: String): JyotishBackupArchive {
        if (rawJson.isBlank()) {
            throw BackupValidationError.InvalidJson()
        }

        val rootObject = try {
            val element = json.parseToJsonElement(rawJson)
            element as? JsonObject ?: throw BackupValidationError.InvalidJson()
        } catch (e: BackupValidationError) {
            throw e
        } catch (e: Exception) {
            throw BackupValidationError.InvalidJson(e)
        }

        val versionElement = rootObject["schemaVersion"]
            ?: throw BackupValidationError.InvalidJson()
        val version = versionElement.jsonPrimitive.intOrNull
            ?: throw BackupValidationError.InvalidJson()

        if (version > CURRENT_SCHEMA_VERSION) {
            throw BackupValidationError.UnsupportedSchemaVersion(
                foundVersion = version,
                maxSupported = CURRENT_SCHEMA_VERSION
            )
        }
        if (version < 1) {
            throw BackupValidationError.CorruptData("schemaVersion must be >= 1")
        }

        val archive = try {
            json.decodeFromString<JyotishBackupArchive>(rawJson)
        } catch (e: Exception) {
            throw BackupValidationError.InvalidJson(e)
        }

        validateArchive(archive)
        return archive
    }

    fun validateArchive(archive: JyotishBackupArchive) {
        if (archive.schemaVersion < 1 || archive.schemaVersion > CURRENT_SCHEMA_VERSION) {
            throw BackupValidationError.UnsupportedSchemaVersion(
                foundVersion = archive.schemaVersion,
                maxSupported = CURRENT_SCHEMA_VERSION
            )
        }

        archive.charts.forEachIndexed { index, chart ->
            if (chart.name.isBlank()) {
                throw BackupValidationError.CorruptData("chart[$index] has blank name")
            }
            if (!chart.latitude.isFinite() || !chart.longitude.isFinite()) {
                throw BackupValidationError.CorruptData("chart[$index] has non-finite coordinates")
            }
            if (!chart.julianDay.isFinite() || !chart.ayanamsa.isFinite() ||
                !chart.ascendant.isFinite() || !chart.midheaven.isFinite()
            ) {
                throw BackupValidationError.CorruptData("chart[$index] has non-finite astronomical values")
            }
            try {
                LocalDateTime.parse(chart.dateTime, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            } catch (e: Exception) {
                throw BackupValidationError.CorruptData("chart[$index] has invalid dateTime")
            }
            chart.planetPositions.forEachIndexed { pIndex, pos ->
                if (runCatching { Planet.valueOf(pos.planet) }.isFailure) {
                    throw BackupValidationError.CorruptData("chart[$index].planetPositions[$pIndex] unknown planet '${pos.planet}'")
                }
                if (runCatching { ZodiacSign.valueOf(pos.sign) }.isFailure) {
                    throw BackupValidationError.CorruptData("chart[$index].planetPositions[$pIndex] unknown sign '${pos.sign}'")
                }
                if (runCatching { Nakshatra.valueOf(pos.nakshatra) }.isFailure) {
                    throw BackupValidationError.CorruptData("chart[$index].planetPositions[$pIndex] unknown nakshatra '${pos.nakshatra}'")
                }
            }
        }

        val conversationIds = HashSet<Long>(archive.conversations.size)
        archive.conversations.forEachIndexed { index, conv ->
            if (conv.title.isBlank()) {
                throw BackupValidationError.CorruptData("conversation[$index] has blank title")
            }
            if (conv.providerId.isBlank() || conv.model.isBlank()) {
                throw BackupValidationError.CorruptData("conversation[$index] missing provider or model")
            }
            if (!conversationIds.add(conv.id)) {
                throw BackupValidationError.CorruptData("duplicate conversation id ${conv.id}")
            }
        }

        archive.messages.forEachIndexed { index, msg ->
            if (msg.conversationId !in conversationIds) {
                throw BackupValidationError.CorruptData(
                    "message[$index] references missing conversationId ${msg.conversationId}"
                )
            }
            if (msg.role.isBlank()) {
                throw BackupValidationError.CorruptData("message[$index] has blank role")
            }
        }
    }

    fun previewOf(archive: JyotishBackupArchive): BackupPreview = BackupPreview(
        schemaVersion = archive.schemaVersion,
        appVersion = archive.appVersion,
        createdAt = archive.createdAt,
        chartCount = archive.charts.size,
        conversationCount = archive.conversations.size,
        messageCount = archive.messages.size
    )

    /**
     * Strips sensitive authentication headers (Authorization, API keys, cookies, tokens,
     * and the provider's configured authHeaderName) before writing a backup.
     */
    fun sanitizeHeaders(
        headers: Map<String, String>,
        authHeaderName: String = ""
    ): Map<String, String> {
        val normalizedAuthHeader = authHeaderName.trim().lowercase()
        val result = LinkedHashMap<String, String>()
        for ((key, value) in headers) {
            val lower = key.trim().lowercase()
            if (lower.isEmpty()) continue
            if (normalizedAuthHeader.isNotEmpty() && lower == normalizedAuthHeader) continue
            if (isSensitiveKey(lower)) continue
            result[key] = value
        }
        return result
    }

    /**
     * Strips sensitive query parameters (e.g. `key`, `api_key`, `token`) before writing a backup.
     */
    fun sanitizeQueryParams(params: Map<String, String>): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        for ((key, value) in params) {
            val lower = key.trim().lowercase()
            if (lower.isEmpty()) continue
            if (lower == "key" || isSensitiveKey(lower)) continue
            result[key] = value
        }
        return result
    }

    private fun isSensitiveKey(lowerKey: String): Boolean {
        return sensitiveKeyFragments.any { fragment -> lowerKey.contains(fragment) }
    }

    fun ChartEntity.toBackup(): BackupChart = BackupChart(
        id = id,
        name = name,
        dateTime = dateTime,
        latitude = latitude,
        longitude = longitude,
        timezone = timezone,
        location = location,
        julianDay = julianDay,
        ayanamsa = ayanamsa,
        ayanamsaName = ayanamsaName,
        ascendant = ascendant,
        midheaven = midheaven,
        planetPositions = planetPositions.map { it.toBackup() },
        houseCusps = houseCusps,
        houseSystem = houseSystem,
        gender = gender,
        createdAt = createdAt
    )

    fun BackupChart.toEntity(overrideId: Long? = null): ChartEntity = ChartEntity(
        id = overrideId ?: id,
        name = name,
        dateTime = dateTime,
        latitude = latitude,
        longitude = longitude,
        timezone = timezone,
        location = location,
        julianDay = julianDay,
        ayanamsa = ayanamsa,
        ayanamsaName = ayanamsaName,
        ascendant = ascendant,
        midheaven = midheaven,
        planetPositions = planetPositions.map { it.toModel() },
        houseCusps = houseCusps,
        houseSystem = houseSystem,
        gender = Gender.fromString(gender).name,
        createdAt = createdAt
    )

    fun PlanetPosition.toBackup(): BackupPlanetPosition = BackupPlanetPosition(
        planet = planet.name,
        longitude = longitude,
        latitude = latitude,
        distance = distance,
        speed = speed,
        sign = sign.name,
        degree = degree,
        minutes = minutes,
        seconds = seconds,
        isRetrograde = isRetrograde,
        nakshatra = nakshatra.name,
        nakshatraPada = nakshatraPada,
        house = house,
        isOnHouseCusp = isOnHouseCusp
    )

    fun BackupPlanetPosition.toModel(): PlanetPosition = PlanetPosition(
        planet = Planet.valueOf(planet),
        longitude = longitude,
        latitude = latitude,
        distance = distance,
        speed = speed,
        sign = ZodiacSign.valueOf(sign),
        degree = degree,
        minutes = minutes,
        seconds = seconds,
        isRetrograde = isRetrograde,
        nakshatra = Nakshatra.valueOf(nakshatra),
        nakshatraPada = nakshatraPada,
        house = house,
        isOnHouseCusp = isOnHouseCusp
    )

    fun ConversationEntity.toBackup(): BackupConversation = BackupConversation(
        id = id,
        title = title,
        providerId = providerId,
        model = model,
        createdAt = createdAt,
        updatedAt = updatedAt,
        pinned = pinned,
        qwenChatId = qwenChatId,
        qwenParentId = qwenParentId
    )

    fun BackupConversation.toEntity(overrideId: Long? = null): ConversationEntity = ConversationEntity(
        id = overrideId ?: id,
        title = title,
        providerId = providerId,
        model = model,
        createdAt = createdAt,
        updatedAt = updatedAt,
        pinned = pinned,
        qwenChatId = qwenChatId,
        qwenParentId = qwenParentId
    )

    fun MessageEntity.toBackup(): BackupMessage = BackupMessage(
        id = id,
        conversationId = conversationId,
        role = role,
        content = content,
        thinking = thinking,
        toolCallsJson = toolCallsJson,
        toolCallId = toolCallId,
        toolName = toolName,
        createdAt = createdAt
    )

    fun BackupMessage.toEntity(
        mappedConversationId: Long,
        overrideId: Long? = null
    ): MessageEntity = MessageEntity(
        id = overrideId ?: id,
        conversationId = mappedConversationId,
        role = role,
        content = content,
        thinking = thinking,
        toolCallsJson = toolCallsJson,
        toolCallId = toolCallId,
        toolName = toolName,
        createdAt = createdAt
    )

    fun ProviderConfig.toSanitizedBackup(): BackupProviderConfig = BackupProviderConfig(
        id = id,
        name = name,
        description = description,
        protocol = protocol.id,
        baseUrl = baseUrl,
        isBuiltIn = isBuiltIn,
        requiresApiKey = requiresApiKey,
        enabled = enabled,
        models = models.map { m ->
            BackupProviderModel(
                id = m.id,
                label = m.label,
                providerId = m.providerId,
                thinking = m.thinking,
                nativeTools = m.nativeTools,
                context = m.context,
                isCustom = m.isCustom,
                protocolOverride = m.protocolOverride?.id
            )
        },
        customHeaders = sanitizeHeaders(customHeaders, authHeaderName),
        chatPath = chatPath,
        modelsPath = modelsPath,
        authHeaderName = authHeaderName,
        authHeaderPrefix = authHeaderPrefix,
        queryParams = sanitizeQueryParams(queryParams),
        extraBodyJson = extraBodyJson,
        useStreaming = useStreaming,
        sendTools = sendTools
    )

    fun BackupProviderConfig.toProviderConfig(): ProviderConfig = ProviderConfig(
        id = id,
        name = name,
        description = description,
        protocol = ProviderProtocol.fromId(protocol),
        baseUrl = baseUrl,
        apiKey = "",
        isBuiltIn = isBuiltIn,
        requiresApiKey = requiresApiKey,
        enabled = enabled,
        models = models.map { m ->
            ProviderModel(
                id = m.id,
                label = m.label,
                providerId = m.providerId.ifBlank { id },
                thinking = m.thinking,
                nativeTools = m.nativeTools,
                context = m.context,
                isCustom = m.isCustom,
                protocolOverride = ProviderProtocol.fromIdOrNull(m.protocolOverride)
            )
        },
        customHeaders = sanitizeHeaders(customHeaders, authHeaderName),
        chatPath = chatPath,
        modelsPath = modelsPath,
        authHeaderName = authHeaderName,
        authHeaderPrefix = authHeaderPrefix,
        queryParams = sanitizeQueryParams(queryParams),
        extraBodyJson = extraBodyJson,
        useStreaming = useStreaming,
        sendTools = sendTools
    )

    fun AiGenerationSettings.toBackup(): BackupAiGenerationSettings = BackupAiGenerationSettings(
        temperature = temperature,
        topP = topP,
        maxTokens = maxTokens,
        reasoningEffort = reasoningEffort,
        customSystemPrompt = customSystemPrompt,
        attachChartDossier = attachChartDossier,
        enableTools = enableTools,
        maxAgentSteps = maxAgentSteps
    )

    fun BackupAiGenerationSettings.toModel(): AiGenerationSettings = AiGenerationSettings(
        temperature = temperature.coerceIn(0f, 2f),
        topP = topP.coerceIn(0.05f, 1f),
        maxTokens = maxTokens.coerceIn(512, 65536),
        reasoningEffort = reasoningEffort,
        customSystemPrompt = customSystemPrompt,
        attachChartDossier = attachChartDossier,
        enableTools = enableTools,
        maxAgentSteps = maxAgentSteps.coerceIn(1, 20)
    )
}
