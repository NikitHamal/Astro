package com.astro.vajra.di

import android.content.Context
import com.astro.vajra.data.ai.agent.AstroAgent
import com.astro.vajra.data.ai.agent.AstroToolExecutor
import com.astro.vajra.data.ai.provider.AiProvider
import com.astro.vajra.data.ai.provider.ProviderInfo
import com.astro.vajra.data.ai.provider.ProviderModel
import com.astro.vajra.data.ai.provider.ProviderRegistry
import com.astro.vajra.data.ai.provider.QwenProvider
import com.astro.vajra.data.local.ChartDao
import com.astro.vajra.data.local.ChartDatabase
import com.astro.vajra.data.local.ConversationDao
import com.astro.vajra.data.localization.LocalizationManager
import com.astro.vajra.data.preferences.AstrologySettingsManager
import com.astro.vajra.data.preferences.OnboardingManager
import com.astro.vajra.data.preferences.ThemeManager
import com.astro.vajra.data.repository.ConversationRepository
import com.astro.vajra.ephemeris.*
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
    fun provideQwenProvider(): QwenProvider {
        return QwenProvider()
    }

    @Provides
    @Singleton
    fun provideProviderRegistry(qwenProvider: QwenProvider): ProviderRegistry {
        val registry = ProviderRegistry
        registry.register(
            provider = qwenProvider,
            info = ProviderInfo(
                id = AiProvider.QWEN,
                name = "Qwen (Free)",
                description = "Qwen AI - Free, no authentication required",
                isOfficial = true,
                isFree = true,
                requiresApiKey = false,
                models = QwenProvider.MODELS,
                supportsStreaming = true,
                supportsThinking = true,
                supportsToolCalls = true
            )
        )
        return registry
    }

    @Provides
    @Singleton
    fun provideSwissEphemerisEngine(
        @ApplicationContext context: Context,
        astrologySettingsManager: AstrologySettingsManager
    ): SwissEphemerisEngine {
        return SwissEphemerisEngine.getInstance(context, astroSettings = astrologySettingsManager)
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
        chartRepository: com.astro.vajra.data.repository.ChartRepository,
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
        qwenProvider: QwenProvider
    ): AstroAgent {
        return AstroAgent(
            toolExecutor = toolExecutor,
            conversationRepository = conversationRepository,
            qwenProvider = qwenProvider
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

    @Provides
    @Singleton
    fun provideChartDao(database: ChartDatabase): ChartDao {
        return database.chartDao()
    }

    @Provides
    @Singleton
    fun provideSwissEphemerisEngine(
        @ApplicationContext context: Context,
        astrologySettingsManager: AstrologySettingsManager
    ): SwissEphemerisEngine {
        // Initialize the singleton instance
        return SwissEphemerisEngine.getInstance(context, astroSettings = astrologySettingsManager)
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
    fun templateSelector(): com.astro.vajra.data.templates.TemplateSelector
}
