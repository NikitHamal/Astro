package com.jyotish.sakha.data.ai.provider

/**
 * Lightweight view of a provider for UI lists and pickers.
 */
data class ProviderInfo(
    val id: String,
    val name: String,
    val description: String,
    val protocol: ProviderProtocol,
    val baseUrl: String,
    val isBuiltIn: Boolean,
    val requiresApiKey: Boolean,
    val isConfigured: Boolean,
    val models: List<ProviderModel>
) {
    companion object {
        fun fromConfig(config: ProviderConfig): ProviderInfo = ProviderInfo(
            id = config.id,
            name = config.name,
            description = config.description,
            protocol = config.protocol,
            baseUrl = config.baseUrl,
            isBuiltIn = config.isBuiltIn,
            requiresApiKey = config.requiresApiKey,
            isConfigured = config.isConfigured,
            models = config.models
        )
    }
}