package com.kuyermqi.quotawidget.provider

import com.kuyermqi.quotawidget.domain.QuotaSnapshot
import com.kuyermqi.quotawidget.platform.PlatformIds
import com.kuyermqi.quotawidget.platform.PlatformRegistry
import com.kuyermqi.quotawidget.platform.QuotaPlatform
import com.kuyermqi.quotawidget.settings.PlatformSettingsRepository
import com.kuyermqi.quotawidget.zhipubigmodel.ZhipuBigModelBalanceClient

class ZhipuBigModelQuotaProvider(
    private val client: ZhipuBigModelBalanceClient,
) : QuotaProvider {
    override val platform: QuotaPlatform =
        PlatformRegistry.find(PlatformIds.ZHIPU_BIG_MODEL)
            ?: error("Zhipu BigModel platform missing from registry")

    override suspend fun isConfigured(repo: PlatformSettingsRepository): Boolean =
        repo.getZhipuBigModelSettings().isConfigured

    override suspend fun fetch(repo: PlatformSettingsRepository): QuotaSnapshot {
        val settings = repo.getZhipuBigModelSettings()
        require(settings.isConfigured) { "智谱 BigModel API Key 未配置" }
        return client.fetchBalance(apiKey = settings.apiKey)
    }
}
