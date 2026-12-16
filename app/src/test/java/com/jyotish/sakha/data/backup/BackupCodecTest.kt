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
import com.jyotish.sakha.data.backup.BackupCodec.toBackup
import com.jyotish.sakha.data.backup.BackupCodec.toEntity
import com.jyotish.sakha.data.backup.BackupCodec.toProviderConfig
import com.jyotish.sakha.data.backup.BackupCodec.toSanitizedBackup
import com.jyotish.sakha.data.local.ChartEntity
import com.jyotish.sakha.data.local.ConversationEntity
import com.jyotish.sakha.data.local.MessageEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupCodecTest {

    private fun sampleChartEntity(): ChartEntity = ChartEntity(
        id = 42L,
        name = "Aarav Sharma",
        dateTime = "1995-05-14T08:30:00",
        latitude = 27.7172,
        longitude = 85.3240,
        timezone = "Asia/Kathmandu",
        location = "Kathmandu, Nepal",
        julianDay = 2449851.618,
        ayanamsa = 23.79,
        ayanamsaName = "Lahiri",
        ascendant = 75.5,
        midheaven = 345.2,
        planetPositions = listOf(
            PlanetPosition(
                planet = Planet.SUN,
                longitude = 29.4,
                latitude = 0.0,
                distance = 1.01,
                speed = 0.96,
                sign = ZodiacSign.ARIES,
                degree = 29.0,
                minutes = 24.0,
                seconds = 0.0,
                isRetrograde = false,
                nakshatra = Nakshatra.KRITTIKA,
                nakshatraPada = 1,
                house = 11,
                isOnHouseCusp = false
            )
        ),
        houseCusps = listOf(75.5, 105.5, 135.5, 165.5, 195.5, 225.5, 255.5, 285.5, 315.5, 345.5, 15.5, 45.5),
        houseSystem = "WHOLE_SIGN",
        gender = Gender.MALE.name,
        createdAt = 1700000000000L
    )

    private fun sampleArchive(): JyotishBackupArchive {
        val chart = sampleChartEntity().toBackup()
        val conv = ConversationEntity(
            id = 7L,
            title = "Career Transit Reading",
            providerId = "openai",
            model = "gpt-5",
            createdAt = 1700000001000L,
            updatedAt = 1700000005000L,
            pinned = true
        ).toBackup()
        val msg = MessageEntity(
            id = 101L,
            conversationId = 7L,
            role = "user",
            content = "How is my Saturn transit?",
            createdAt = 1700000002000L
        ).toBackup()

        val provider = ProviderConfig(
            id = "custom_1234",
            name = "My Proxy",
            description = "Custom OpenAI endpoint",
            protocol = ProviderProtocol.OPENAI_COMPATIBLE,
            baseUrl = "https://proxy.example.com/v1",
            apiKey = "sk-super-secret-live-key-999",
            isBuiltIn = false,
            requiresApiKey = true,
            enabled = true,
            models = listOf(
                ProviderModel(
                    id = "my-model",
                    label = "My Model",
                    providerId = "custom_1234",
                    isCustom = true
                )
            ),
            customHeaders = mapOf(
                "Authorization" to "Bearer secret-token",
                "X-API-Key" to "secret-api-key",
                "X-Custom-Auth-Header" to "secret-custom",
                "Cookie" to "session=abc",
                "HTTP-Referer" to "https://jyotishsakha.app",
                "X-Title" to "JyotishSakha"
            ),
            authHeaderName = "X-Custom-Auth-Header",
            queryParams = mapOf(
                "key" to "secret-query-key",
                "api_key" to "another-secret",
                "api-version" to "2025-01-01"
            )
        )

        return JyotishBackupArchive(
            schemaVersion = BackupCodec.CURRENT_SCHEMA_VERSION,
            appVersion = "1.0.0",
            createdAt = 1700000010000L,
            charts = listOf(chart),
            conversations = listOf(conv),
            messages = listOf(msg),
            preferences = BackupPreferences(
                astrology = BackupAstrologySettings(
                    nodeMode = "TRUE",
                    ayanamsa = "LAHIRI",
                    houseSystem = "WHOLE_SIGN",
                    dashaYearBasis = "SAVANA_360",
                    ashtamangalaMode = "DETERMINISTIC_DAILY",
                    outerPlanetMode = "INCLUDE_IN_EXTENDED"
                ),
                themeMode = "DARK",
                languageCode = "ne",
                hasCompletedOnboarding = true,
                lastSelectedChartId = 42L,
                wisdomDraw = BackupWisdomDraw(epochDay = 20000L, nakshatra = 3, quote = 12),
                ai = BackupAiPreferences(
                    selectedProviderId = "custom_1234",
                    selectedModelId = "my-model",
                    settings = AiGenerationSettings(temperature = 0.5f, maxTokens = 4096).toBackup(),
                    providers = listOf(provider.toSanitizedBackup())
                )
            )
        )
    }

    @Test
    fun roundTripPreservesChartsChatsAndSettingsWithoutSecrets() {
        val archive = sampleArchive()
        val encoded = BackupCodec.encode(archive)

        // Secrets must never appear anywhere in the serialized backup JSON
        assertFalse(encoded.contains("sk-super-secret-live-key-999"))
        assertFalse(encoded.contains("Bearer secret-token"))
        assertFalse(encoded.contains("secret-api-key"))
        assertFalse(encoded.contains("secret-custom"))
        assertFalse(encoded.contains("session=abc"))
        assertFalse(encoded.contains("secret-query-key"))
        assertFalse(encoded.contains("another-secret"))
        assertFalse(encoded.contains("\"apiKey\""))

        val decoded = BackupCodec.decodeAndValidate(encoded)
        assertEquals(BackupCodec.CURRENT_SCHEMA_VERSION, decoded.schemaVersion)
        assertEquals(1, decoded.charts.size)
        assertEquals(1, decoded.conversations.size)
        assertEquals(1, decoded.messages.size)

        val restoredChart = decoded.charts.first().toEntity()
        assertEquals(42L, restoredChart.id)
        assertEquals(Gender.MALE.name, restoredChart.gender)
        assertEquals(1700000000000L, restoredChart.createdAt)
        assertEquals(1, restoredChart.planetPositions.size)
        assertEquals(Planet.SUN, restoredChart.planetPositions.first().planet)

        val restoredProvider = decoded.preferences.ai?.providers?.first()?.toProviderConfig()
        assertNotNull(restoredProvider)
        assertEquals("", restoredProvider!!.apiKey)
        assertEquals("https://proxy.example.com/v1", restoredProvider.baseUrl)
        assertEquals(mapOf("HTTP-Referer" to "https://jyotishsakha.app", "X-Title" to "JyotishSakha"), restoredProvider.customHeaders)
        assertEquals(mapOf("api-version" to "2025-01-01"), restoredProvider.queryParams)
    }

    @Test
    fun rejectsMalformedJsonAndMissingSchemaVersion() {
        try {
            BackupCodec.decodeAndValidate("{not valid json")
            fail("Expected InvalidJson")
        } catch (_: BackupValidationError.InvalidJson) {
            // expected
        }

        try {
            BackupCodec.decodeAndValidate("""{"hello": "world"}""")
            fail("Expected InvalidJson when schemaVersion is missing")
        } catch (_: BackupValidationError.InvalidJson) {
            // expected
        }
    }

    @Test
    fun rejectsNewerSchemaVersion() {
        val futureJson = """{"schemaVersion": 99, "charts": [], "conversations": [], "messages": []}"""
        try {
            BackupCodec.decodeAndValidate(futureJson)
            fail("Expected UnsupportedSchemaVersion")
        } catch (e: BackupValidationError.UnsupportedSchemaVersion) {
            assertEquals(99, e.foundVersion)
            assertEquals(BackupCodec.CURRENT_SCHEMA_VERSION, e.maxSupported)
        }
    }

    @Test
    fun rejectsOrphanMessageForeignKey() {
        val base = sampleArchive()
        val broken = base.copy(
            messages = listOf(base.messages.first().copy(conversationId = 9999L))
        )
        val encoded = BackupCodec.encode(broken)
        try {
            BackupCodec.decodeAndValidate(encoded)
            fail("Expected CorruptData for orphan conversationId")
        } catch (e: BackupValidationError.CorruptData) {
            assertTrue(e.reason.contains("9999"))
        }
    }

    @Test
    fun rejectsInvalidChartDateTime() {
        val base = sampleArchive()
        val broken = base.copy(
            charts = listOf(base.charts.first().copy(dateTime = "not-a-date"))
        )
        val encoded = BackupCodec.encode(broken)
        try {
            BackupCodec.decodeAndValidate(encoded)
            fail("Expected CorruptData for invalid dateTime")
        } catch (e: BackupValidationError.CorruptData) {
            assertTrue(e.reason.contains("dateTime"))
        }
    }
}
