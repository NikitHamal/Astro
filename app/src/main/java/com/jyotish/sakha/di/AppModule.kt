package com.jyotish.sakha.di

import android.content.Context
import com.jyotish.sakha.data.ai.agent.AstroAgent
import com.jyotish.sakha.data.ai.agent.AstroToolExecutor
import com.jyotish.sakha.data.ai.provider.AiProvider
import com.jyotish.sakha.data.ai.provider.DeepAIProvider
import com.jyotish.sakha.data.ai.provider.ProviderInfo
import com.jyotish.sakha.data.ai.provider.ProviderModel
import com.jyotish.sakha.data.ai.provider.ProviderRegistry
import com.jyotish.sakha.data.ai.provider.QwenCloudProvider
import com.jyotish.sakha.data.ai.provider.QwenProvider
import com.jyotish.sakha.data.ai.provider.TryingOpenProvider
import com.jyotish.sakha.data.ai.provider.UnikeyProvider
import com.jyotish.sakha.data.local.ChartDao
import com.jyotish.sakha.data.local.ChartDatabase
import com.jyotish.sakha.data.local.ConversationDao
import com.jyotish.sakha.data.localization.LocalizationManager
import com.jyotish.sakha.data.preferences.AstrologySettingsManager
import com.jyotish.sakha.data.preferences.OnboardingManager
import com.jyotish.sakha.data.preferences.ThemeManager
import com.jyotish.sakha.data.repository.ConversationRepository
import com.jyotish.sakha.ephemeris.*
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
    fun provideTryingOpenProvider(): TryingOpenProvider {
        return TryingOpenProvider()
    }

    @Provides
    @Singleton
    fun provideUnikeyProvider(): UnikeyProvider {
        return UnikeyProvider()
    }

    @Provides
    @Singleton
    fun provideDeepAIProvider(): DeepAIProvider {
        return DeepAIProvider()
    }

    @Provides
    @Singleton
    fun provideQwenCloudProvider(
        @ApplicationContext context: Context
    ): QwenCloudProvider {
        return QwenCloudProvider(context)
    }

    @Provides
    @Singleton
    fun provideProviderRegistry(
        qwenProvider: QwenProvider,
        tryingOpenProvider: TryingOpenProvider,
        unikeyProvider: UnikeyProvider,
        deepAiProvider: DeepAIProvider,
        qwenCloudProvider: QwenCloudProvider
    ): ProviderRegistry {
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
        registry.register(
            provider = tryingOpenProvider,
            info = ProviderInfo(
                id = AiProvider.TRYINGOPEN,
                name = "TryingOpen (Free)",
                description = "16 open models via TryingOpen - Free, no authentication required",
                isOfficial = false,
                isFree = true,
                requiresApiKey = false,
                models = TryingOpenProvider.MODELS,
                supportsStreaming = true,
                supportsThinking = true,
                supportsToolCalls = false
            )
        )
        registry.register(
            provider = unikeyProvider,
            info = ProviderInfo(
                id = AiProvider.UNIKEY,
                name = "Unikey (Free trial)",
                description = "GPT, Gemini, Grok, DeepSeek, Claude via Unikey anonymous trial",
                isOfficial = false,
                isFree = true,
                requiresApiKey = false,
                models = UnikeyProvider.MODELS,
                supportsStreaming = true,
                supportsThinking = true,
                supportsToolCalls = false
            )
        )
        registry.register(
            provider = deepAiProvider,
            info = ProviderInfo(
                id = AiProvider.DEEPAI,
                name = "DeepAI (Free)",
                description = "DeepAI anonymous try-it chat - Free, no authentication required",
                isOfficial = false,
                isFree = true,
                requiresApiKey = false,
                models = DeepAIProvider.MODELS,
                supportsStreaming = true,
                supportsThinking = true,
                supportsToolCalls = false
            )
        )
        registry.register(
            provider = qwenCloudProvider,
            info = ProviderInfo(
                id = AiProvider.QWENCLOUD,
                name = "QwenCloud (Free)",
                description = "Alibaba QwenCloud playground - needs a browser risk token, see model sheet",
                isOfficial = false,
                isFree = true,
                requiresApiKey = false,
                models = QwenCloudProvider.MODELS,
                supportsStreaming = true,
                supportsThinking = true,
                supportsToolCalls = false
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
