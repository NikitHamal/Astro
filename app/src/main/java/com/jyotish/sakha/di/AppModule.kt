package com.jyotish.sakha.di

import android.content.Context
import com.jyotish.sakha.data.ai.agent.AstroAgent
import com.jyotish.sakha.data.ai.agent.AstroToolExecutor
import com.jyotish.sakha.data.ai.provider.ProviderConfigStore
import com.jyotish.sakha.data.local.ChartDao
import com.jyotish.sakha.data.local.ChartDatabase
import com.jyotish.sakha.data.local.ConversationDao
import com.jyotish.sakha.data.localization.LocalizationManager
import com.jyotish.sakha.data.preferences.AstrologySettingsManager
import com.jyotish.sakha.data.preferences.OnboardingManager
import com.jyotish.sakha.data.preferences.ThemeManager
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.repository.ConversationRepository
import com.jyotish.sakha.data.templates.TemplateSelector
import com.jyotish.sakha.ephemeris.*
import com.jyotish.sakha.ephemeris.platform.AndroidEphemerisAssetSource
import com.jyotish.sakha.ephemeris.platform.AndroidEphemerisLogger
import com.jyotish.sakha.ephemeris.platform.AndroidEphemerisSettingsProvider
import com.jyotish.sakha.ephemeris.platform.ChartCache
import com.jyotish.sakha.ephemeris.platform.EphemerisAssetSource
import com.jyotish.sakha.ephemeris.platform.EphemerisLogger
import com.jyotish.sakha.ephemeris.platform.EphemerisLogging
import com.jyotish.sakha.ephemeris.platform.EphemerisSettingsProvider
import com.jyotish.sakha.ephemeris.platform.EphemerisStringProvider
import com.jyotish.sakha.ephemeris.platform.InMemoryLruChartCache
import com.jyotish.sakha.ephemeris.platform.PredictionTemplateLookup
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideChartDatabase(
        @ApplicationContext context: Context
    ): ChartDatabase {
        return ChartDatabase.getInstance(context)
    }

    @Provides
    @Singleton
    fun provideChartDao(database: ChartDatabase): ChartDao {
        return database.chartDao()
    }

    @Provides
    @Singleton
    fun provideConversationDao(database: ChartDatabase): ConversationDao {
        return database.conversationDao()
    }

    @Provides
    @Singleton
    fun provideEphemerisAssetSource(
        @ApplicationContext context: Context
    ): EphemerisAssetSource = AndroidEphemerisAssetSource(context)

    @Provides
    @Singleton
    fun provideEphemerisLogger(): EphemerisLogger {
        EphemerisLogging.logger = AndroidEphemerisLogger
        return AndroidEphemerisLogger
    }

    @Provides
    @Singleton
    fun provideEphemerisSettingsProvider(
        astrologySettingsManager: AstrologySettingsManager
    ): EphemerisSettingsProvider = AndroidEphemerisSettingsProvider(astrologySettingsManager)

    @Provides
    @Singleton
    fun provideEphemerisStringProvider(
        localizationManager: LocalizationManager
    ): EphemerisStringProvider = localizationManager

    @Provides
    @Singleton
    fun providePredictionTemplateLookup(
        templateSelector: TemplateSelector
    ): PredictionTemplateLookup = templateSelector

    @Provides
    @Singleton
    fun provideChartCache(): ChartCache<String, VedicChart> = InMemoryLruChartCache(48)

    @Provides
    @Singleton
    fun provideSwissEphemerisEngine(
        assetSource: EphemerisAssetSource,
        settingsProvider: EphemerisSettingsProvider,
        logger: EphemerisLogger,
        chartCache: ChartCache<String, VedicChart>
    ): SwissEphemerisEngine {
        return SwissEphemerisEngine.getInstance(
            assetSource = assetSource,
            settingsProvider = settingsProvider,
            logger = logger,
            chartCache = chartCache
        )
    }

    @Provides
    @Singleton
    fun provideConversationRepository(conversationDao: ConversationDao): ConversationRepository {
        return ConversationRepository(conversationDao)
    }

    @Provides
    @Singleton
    fun provideAstroToolExecutor(
        @ApplicationContext context: Context,
        chartRepository: com.jyotish.sakha.data.repository.ChartRepository,
        ephemerisEngine: SwissEphemerisEngine,
        transitAnalyzer: TransitAnalyzer
    ): AstroToolExecutor {
        return AstroToolExecutor(
            chartRepository = chartRepository,
            ephemerisEngine = ephemerisEngine,
            transitAnalyzer = transitAnalyzer,
            appContext = context
        )
    }

    @Provides
    @Singleton
    fun provideAstroAgent(
        toolExecutor: AstroToolExecutor,
        conversationRepository: ConversationRepository,
        providerStore: ProviderConfigStore
    ): AstroAgent {
        return AstroAgent(
            toolExecutor = toolExecutor,
            conversationRepository = conversationRepository,
            providerStore = providerStore
        )
    }

    @Provides
    @Singleton
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Singleton
    @DefaultDispatcher
    fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default
}

/**
 * Entry point for common core dependencies
 */
@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
@dagger.hilt.EntryPoint
interface CoreEntryPoint {
    fun ephemerisEngine(): SwissEphemerisEngine
    fun localizationManager(): LocalizationManager
    fun astrologySettingsManager(): AstrologySettingsManager
    fun themeManager(): ThemeManager
    fun onboardingManager(): OnboardingManager
    fun templateSelector(): com.jyotish.sakha.data.templates.TemplateSelector
}
