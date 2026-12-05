package com.kuyermqi.quotawidget.provider

import com.kuyermqi.quotawidget.amdtf.AmdTokenFactoryUsageClient
import com.kuyermqi.quotawidget.domain.QuotaSnapshot
import com.kuyermqi.quotawidget.platform.PlatformIds
import com.kuyermqi.quotawidget.platform.PlatformRegistry
import com.kuyermqi.quotawidget.platform.QuotaPlatform
import com.kuyermqi.quotawidget.settings.PlatformSettingsRepository

class AmdTokenFactoryQuotaProvider(
    private val client: AmdTokenFactoryUsageClient,
) : QuotaProvider {
    override val platform: QuotaPlatform =
        PlatformRegistry.find(PlatformIds.AMD_TOKEN_FACTORY)
            ?: error("AMD Token Factory platform missing from registry")

    override suspend fun isConfigured(repo: PlatformSettingsRepository): Boolean =
        repo.getAmdTokenFactorySettings().isConfigured

    override suspend fun fetch(repo: PlatformSettingsRepository): QuotaSnapshot {
        val settings = repo.getAmdTokenFactorySettings()
        require(settings.isConfigured) { "AMD Token Factory API Key 未配置" }
        return client.fetchUsage(apiKey = settings.apiKey)
    }
}
