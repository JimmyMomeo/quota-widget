package com.kuyermqi.quotawidget.provider

import com.kuyermqi.quotawidget.domain.QuotaSnapshot
import com.kuyermqi.quotawidget.kimiopen.KimiOpenBalanceClient
import com.kuyermqi.quotawidget.platform.PlatformIds
import com.kuyermqi.quotawidget.platform.PlatformRegistry
import com.kuyermqi.quotawidget.platform.QuotaPlatform
import com.kuyermqi.quotawidget.settings.PlatformSettingsRepository

class KimiOpenQuotaProvider(
    private val client: KimiOpenBalanceClient,
) : QuotaProvider {
    override val platform: QuotaPlatform =
        PlatformRegistry.find(PlatformIds.KIMI_OPEN)
            ?: error("Kimi Open platform missing from registry")

    override suspend fun isConfigured(repo: PlatformSettingsRepository): Boolean =
        repo.getKimiOpenSettings().isConfigured

    override suspend fun fetch(repo: PlatformSettingsRepository): QuotaSnapshot {
        val settings = repo.getKimiOpenSettings()
        require(settings.isConfigured) { "Kimi 开放平台 API Key 未配置" }
        return client.fetchBalance(apiKey = settings.apiKey)
    }
}
