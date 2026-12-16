package com.jyotish.sakha.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.jyotish.sakha.BuildConfig
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.model.Ayanamsa
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.data.ai.provider.ProviderConfigStore
import com.jyotish.sakha.data.backup.BackupCodec.toBackup
import com.jyotish.sakha.data.backup.BackupCodec.toEntity
import com.jyotish.sakha.data.backup.BackupCodec.toModel
import com.jyotish.sakha.data.backup.BackupCodec.toProviderConfig
import com.jyotish.sakha.data.backup.BackupCodec.toSanitizedBackup
import com.jyotish.sakha.data.local.ChartDao
import com.jyotish.sakha.data.local.ChartDatabase
import com.jyotish.sakha.data.local.ChartEntity
import com.jyotish.sakha.data.local.ConversationDao
import com.jyotish.sakha.data.local.ConversationEntity
import com.jyotish.sakha.data.localization.LocalizationManager
import com.jyotish.sakha.data.preferences.AshtamangalaMode
import com.jyotish.sakha.data.preferences.AstrologySettingsManager
import com.jyotish.sakha.data.preferences.DashaYearBasis
import com.jyotish.sakha.data.preferences.NodeCalculationMode
import com.jyotish.sakha.data.preferences.OnboardingManager
import com.jyotish.sakha.data.preferences.OuterPlanetMode
import com.jyotish.sakha.data.preferences.ThemeManager
import com.jyotish.sakha.data.preferences.ThemeMode
import com.jyotish.sakha.di.IoDispatcher
import com.jyotish.sakha.ui.components.wisdom.WisdomQuotes
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates manual Storage Access Framework (SAF) backup export and atomic restore
 * of all Room tables (charts, AI conversations, AI messages) and non-secret preferences.
 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: ChartDatabase,
    private val chartDao: ChartDao,
    private val conversationDao: ConversationDao,
    private val astrologySettingsManager: AstrologySettingsManager,
    private val themeManager: ThemeManager,
    private val localizationManager: LocalizationManager,
    private val onboardingManager: OnboardingManager,
    private val providerConfigStore: ProviderConfigStore,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {

    fun suggestedBackupFileName(): String {
        val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"))
        return "jyotishsakha-backup-$timestamp.jyotishbackup.json"
    }

    suspend fun createBackupArchive(): JyotishBackupArchive = withContext(ioDispatcher) {
        val charts = chartDao.getAllChartsFull().map { it.toBackup() }
        val conversations = conversationDao.getAllConversationsSync().map { it.toBackup() }
        val messages = conversationDao.getAllMessagesSync().map { it.toBackup() }

        val chartPrefs = context.getSharedPreferences(CHART_PREFS_NAME, Context.MODE_PRIVATE)
        val lastSelectedChartId = chartPrefs.getLong(KEY_LAST_SELECTED_CHART_ID, -1L)
            .takeIf { it != -1L }

        val wisdomPrefs = context.getSharedPreferences(WISDOM_PREFS_NAME, Context.MODE_PRIVATE)
        val wisdomDay = wisdomPrefs.getLong(KEY_WISDOM_DAY, -1L)
        val wisdomNakshatra = wisdomPrefs.getInt(KEY_WISDOM_NAKSHATRA, -1)
        val wisdomQuote = wisdomPrefs.getInt(KEY_WISDOM_QUOTE, -1)
        val wisdomDraw = if (wisdomDay != -1L && wisdomNakshatra >= 0 && wisdomQuote >= 0) {
            BackupWisdomDraw(
                epochDay = wisdomDay,
                nakshatra = wisdomNakshatra,
                quote = wisdomQuote
            )
        } else {
            null
        }

        val preferences = BackupPreferences(
            astrology = BackupAstrologySettings(
                nodeMode = astrologySettingsManager.nodeMode.value.name,
                ayanamsa = astrologySettingsManager.ayanamsa.value.name,
                houseSystem = astrologySettingsManager.houseSystem.value.name,
                dashaYearBasis = astrologySettingsManager.dashaYearBasis.value.name,
                ashtamangalaMode = astrologySettingsManager.ashtamangalaMode.value.name,
                outerPlanetMode = astrologySettingsManager.outerPlanetMode.value.name
            ),
            themeMode = themeManager.themeMode.value.name,
            languageCode = localizationManager.currentLanguage.code,
            hasCompletedOnboarding = onboardingManager.isOnboardingCompleted(),
            lastSelectedChartId = lastSelectedChartId,
            wisdomDraw = wisdomDraw,
            ai = BackupAiPreferences(
                selectedProviderId = providerConfigStore.getSelectedProviderId(),
                selectedModelId = providerConfigStore.getSelectedModelId(),
                settings = providerConfigStore.settings.value.toBackup(),
                providers = providerConfigStore.providers.value.map { it.toSanitizedBackup() }
            )
        )

        JyotishBackupArchive(
            schemaVersion = BackupCodec.CURRENT_SCHEMA_VERSION,
            appVersion = BuildConfig.VERSION_NAME,
            createdAt = System.currentTimeMillis(),
            charts = charts,
            conversations = conversations,
            messages = messages,
            preferences = preferences
        )
    }

    suspend fun writeBackupToUri(uri: Uri): Result<BackupSummary> = withContext(ioDispatcher) {
        runCatching {
            val archive = createBackupArchive()
            val encoded = BackupCodec.encode(archive)
            val outputStream = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("Unable to open output stream for backup URI")
            outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(encoded)
                writer.flush()
            }
            BackupSummary(
                chartCount = archive.charts.size,
                conversationCount = archive.conversations.size,
                messageCount = archive.messages.size
            )
        }
    }

    suspend fun inspectBackupUri(uri: Uri): Result<Pair<BackupPreview, JyotishBackupArchive>> =
        withContext(ioDispatcher) {
            runCatching {
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: throw IOException("Unable to open input stream for backup URI")
                val raw = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val archive = BackupCodec.decodeAndValidate(raw)
                BackupCodec.previewOf(archive) to archive
            }
        }

    /**
     * Restores [archive] using [mode].
     * All Room database writes execute inside a single atomic transaction; if anything fails,
     * Room rolls back completely and local SharedPreferences are left untouched.
     */
    suspend fun restoreFromArchive(
        archive: JyotishBackupArchive,
        mode: RestoreMode
    ): Result<BackupSummary> = withContext(ioDispatcher) {
        runCatching {
            BackupCodec.validateArchive(archive)

            val dbOutcome = database.withTransaction {
                when (mode) {
                    RestoreMode.REPLACE -> restoreReplaceInTransaction(archive)
                    RestoreMode.MERGE -> restoreMergeInTransaction(archive)
                }
            }

            // Preferences are applied only after the Room transaction has committed cleanly.
            applyRestoredPreferences(
                preferences = archive.preferences,
                chartIdMap = dbOutcome.chartIdMap,
                mode = mode
            )

            dbOutcome.summary
        }
    }

    private data class TransactionOutcome(
        val summary: BackupSummary,
        val chartIdMap: Map<Long, Long>
    )

    private suspend fun restoreReplaceInTransaction(
        archive: JyotishBackupArchive
    ): TransactionOutcome {
        conversationDao.deleteAllMessages()
        conversationDao.deleteAllConversations()
        chartDao.deleteAllCharts()

        val chartIdMap = HashMap<Long, Long>(archive.charts.size)
        for (chart in archive.charts) {
            val insertedId = chartDao.insertChart(chart.toEntity())
            chartIdMap[chart.id] = insertedId
        }

        val conversationIdMap = HashMap<Long, Long>(archive.conversations.size)
        for (conv in archive.conversations) {
            val insertedId = conversationDao.insertConversation(conv.toEntity())
            conversationIdMap[conv.id] = insertedId
        }

        val messagesToInsert = archive.messages.map { msg ->
            val mappedConvId = conversationIdMap[msg.conversationId]
                ?: throw BackupValidationError.CorruptData("missing mapped conversationId ${msg.conversationId}")
            msg.toEntity(mappedConversationId = mappedConvId)
        }
        if (messagesToInsert.isNotEmpty()) {
            conversationDao.insertMessages(messagesToInsert)
        }

        return TransactionOutcome(
            summary = BackupSummary(
                chartCount = archive.charts.size,
                conversationCount = archive.conversations.size,
                messageCount = messagesToInsert.size
            ),
            chartIdMap = chartIdMap
        )
    }

    private suspend fun restoreMergeInTransaction(
        archive: JyotishBackupArchive
    ): TransactionOutcome {
        val existingCharts = chartDao.getAllChartsFull()
        val existingChartByKey = existingCharts.associateBy { chartDedupeKey(it) }
        val chartIdMap = HashMap<Long, Long>(archive.charts.size)
        var importedCharts = 0

        for (chart in archive.charts) {
            val key = chartDedupeKey(chart)
            val existing = existingChartByKey[key]
            if (existing != null) {
                chartIdMap[chart.id] = existing.id
            } else {
                val newId = chartDao.insertChart(chart.toEntity(overrideId = 0L))
                chartIdMap[chart.id] = newId
                importedCharts++
            }
        }

        val existingConversations = conversationDao.getAllConversationsSync()
        val existingConvByKey = existingConversations.associateBy { conversationDedupeKey(it) }
        val conversationIdMap = HashMap<Long, Long>(archive.conversations.size)
        val skippedExistingConvIds = HashSet<Long>()
        var importedConversations = 0

        for (conv in archive.conversations) {
            val key = conversationDedupeKey(conv)
            val existing = existingConvByKey[key]
            if (existing != null) {
                conversationIdMap[conv.id] = existing.id
                if (conversationDao.getMessageCount(existing.id) > 0) {
                    skippedExistingConvIds.add(conv.id)
                }
            } else {
                val newId = conversationDao.insertConversation(conv.toEntity(overrideId = 0L))
                conversationIdMap[conv.id] = newId
                importedConversations++
            }
        }

        val messagesToInsert = archive.messages
            .filter { it.conversationId !in skippedExistingConvIds }
            .map { msg ->
                val mappedConvId = conversationIdMap[msg.conversationId]
                    ?: throw BackupValidationError.CorruptData("missing mapped conversationId ${msg.conversationId}")
                msg.toEntity(
                    mappedConversationId = mappedConvId,
                    overrideId = 0L
                )
            }
        if (messagesToInsert.isNotEmpty()) {
            conversationDao.insertMessages(messagesToInsert)
        }

        return TransactionOutcome(
            summary = BackupSummary(
                chartCount = importedCharts,
                conversationCount = importedConversations,
                messageCount = messagesToInsert.size
            ),
            chartIdMap = chartIdMap
        )
    }

    private fun applyRestoredPreferences(
        preferences: BackupPreferences,
        chartIdMap: Map<Long, Long>,
        mode: RestoreMode
    ) {
        val replace = mode == RestoreMode.REPLACE

        // 1. Astrology settings
        preferences.astrology?.let { astro ->
            runCatching { NodeCalculationMode.valueOf(astro.nodeMode) }
                .getOrNull()?.let { astrologySettingsManager.setNodeMode(it) }
            runCatching { Ayanamsa.valueOf(astro.ayanamsa) }
                .getOrNull()?.let { astrologySettingsManager.setAyanamsa(it) }
            runCatching { HouseSystem.valueOf(astro.houseSystem) }
                .getOrNull()?.let { astrologySettingsManager.setHouseSystem(it) }
            runCatching { DashaYearBasis.valueOf(astro.dashaYearBasis) }
                .getOrNull()?.let { astrologySettingsManager.setDashaYearBasis(it) }
            runCatching { AshtamangalaMode.valueOf(astro.ashtamangalaMode) }
                .getOrNull()?.let { astrologySettingsManager.setAshtamangalaMode(it) }
            runCatching { OuterPlanetMode.valueOf(astro.outerPlanetMode) }
                .getOrNull()?.let { astrologySettingsManager.setOuterPlanetMode(it) }
        }
        astrologySettingsManager.reloadFromPreferences()

        // 2. Theme
        preferences.themeMode?.let { modeName ->
            runCatching { ThemeMode.valueOf(modeName) }
                .getOrNull()?.let { themeManager.setThemeMode(it) }
        }
        themeManager.reloadFromPreferences()

        // 3. Language
        preferences.languageCode?.let { code ->
            localizationManager.setLanguage(Language.fromCode(code))
        }
        localizationManager.reloadFromPreferences()

        // 4. Onboarding
        preferences.hasCompletedOnboarding?.let { completed ->
            if (completed) {
                onboardingManager.completeOnboarding()
            } else if (replace) {
                onboardingManager.resetOnboarding()
            }
        }
        onboardingManager.reloadFromPreferences()

        // 5. Selected chart (chart_prefs)
        val chartPrefs = context.getSharedPreferences(CHART_PREFS_NAME, Context.MODE_PRIVATE)
        val mappedSelectedId = preferences.lastSelectedChartId?.let { oldId ->
            chartIdMap[oldId] ?: oldId
        }
        if (replace) {
            if (mappedSelectedId != null) {
                chartPrefs.edit().putLong(KEY_LAST_SELECTED_CHART_ID, mappedSelectedId).apply()
            } else {
                chartPrefs.edit().remove(KEY_LAST_SELECTED_CHART_ID).apply()
            }
        } else if (mappedSelectedId != null && chartPrefs.getLong(KEY_LAST_SELECTED_CHART_ID, -1L) == -1L) {
            chartPrefs.edit().putLong(KEY_LAST_SELECTED_CHART_ID, mappedSelectedId).apply()
        }

        // 6. Wisdom draw (wisdom_prefs)
        val wisdomPrefs = context.getSharedPreferences(WISDOM_PREFS_NAME, Context.MODE_PRIVATE)
        val draw = preferences.wisdomDraw
        if (draw != null &&
            draw.nakshatra in Nakshatra.entries.indices &&
            draw.quote in WisdomQuotes.all.indices
        ) {
            wisdomPrefs.edit()
                .putLong(KEY_WISDOM_DAY, draw.epochDay)
                .putInt(KEY_WISDOM_NAKSHATRA, draw.nakshatra)
                .putInt(KEY_WISDOM_QUOTE, draw.quote)
                .apply()
        } else if (replace) {
            wisdomPrefs.edit().clear().apply()
        }

        // 7. Non-secret AI provider configs and generation settings
        preferences.ai?.let { aiPrefs ->
            providerConfigStore.applyRestoredConfig(
                restoredProviders = aiPrefs.providers.map { it.toProviderConfig() },
                restoredSettings = aiPrefs.settings?.toModel(),
                selectedProviderId = aiPrefs.selectedProviderId,
                selectedModelId = aiPrefs.selectedModelId,
                replace = replace
            )
        } ?: if (replace) {
            providerConfigStore.reloadFromPreferences()
        } else {
            Unit
        }
    }

    private fun chartDedupeKey(chart: ChartEntity): String =
        "${chart.name}|${chart.dateTime}|${chart.latitude}|${chart.longitude}|${chart.location}|${chart.houseSystem}|${chart.ayanamsaName}"

    private fun chartDedupeKey(chart: BackupChart): String =
        "${chart.name}|${chart.dateTime}|${chart.latitude}|${chart.longitude}|${chart.location}|${chart.houseSystem}|${chart.ayanamsaName}"

    private fun conversationDedupeKey(conv: ConversationEntity): String =
        "${conv.title}|${conv.providerId}|${conv.model}|${conv.createdAt}"

    private fun conversationDedupeKey(conv: BackupConversation): String =
        "${conv.title}|${conv.providerId}|${conv.model}|${conv.createdAt}"

    companion object {
        private const val CHART_PREFS_NAME = "chart_prefs"
        private const val KEY_LAST_SELECTED_CHART_ID = "last_selected_chart_id"

        private const val WISDOM_PREFS_NAME = "wisdom_prefs"
        private const val KEY_WISDOM_DAY = "day"
        private const val KEY_WISDOM_NAKSHATRA = "nakshatra"
        private const val KEY_WISDOM_QUOTE = "quote"
    }
}
