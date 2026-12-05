package com.kuyermqi.quotawidget.amdtf

import com.kuyermqi.quotawidget.domain.HttpStatusException
import com.kuyermqi.quotawidget.domain.NeutralUsageLabels
import com.kuyermqi.quotawidget.domain.QuotaSnapshot
import com.kuyermqi.quotawidget.domain.QuotaUnavailableException
import com.kuyermqi.quotawidget.domain.QuotaWindow
import com.kuyermqi.quotawidget.domain.QuotaWindowKind
import com.kuyermqi.quotawidget.domain.SessionExpiredException
import com.kuyermqi.quotawidget.domain.formatUsagePrimaryDisplay
import com.kuyermqi.quotawidget.platform.PlatformIds
import com.kuyermqi.quotawidget.platform.PlatformRegistry
import com.kuyermqi.quotawidget.util.currentTimeMillis
import com.kuyermqi.quotawidget.util.parseDateTimeToEpochMs
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * AMD Radeon Token Factory daily quota.
 *
 * `GET /v1/usage` on developer.amd.com.cn with an `rc-` API key as Bearer token.
 * The single daily window (`daily_cost_limit_usd` / `daily_cost_used_usd`) is reported in
 * pts, not real currency; the daily quota resets at midnight Beijing time.
 *
 * [AMD Radeon Token Factory docs]: https://amd-aim.github.io/radeon-cloud-docs/
 */
class AmdTokenFactoryUsageClient(
    private val httpClient: HttpClient,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    },
) {
    suspend fun fetchUsage(
        apiKey: String,
        nowEpochMs: Long = currentTimeMillis(),
    ): QuotaSnapshot {
        val usage = requestUsage(apiKey)
        val window = toWindow(usage, nowEpochMs)
            ?: throw QuotaUnavailableException(
                "AMD Token Factory 已认证，但未返回可展示的每日额度（可能账号尚未生成 Key 或接口暂不可用）",
            )
        val windows = listOf(window)
        return QuotaSnapshot(
            platformId = PlatformIds.AMD_TOKEN_FACTORY,
            platformName = PlatformRegistry.displayName(PlatformIds.AMD_TOKEN_FACTORY),
            windows = windows,
            primaryDisplay = formatUsagePrimaryDisplay(windows, NeutralUsageLabels),
            updatedAtEpochMs = nowEpochMs,
        )
    }

    private suspend fun requestUsage(apiKey: String): AmdTfUsageDto {
        val response = try {
            httpClient.get(USAGE_URL) {
                header(HttpHeaders.Authorization, "Bearer $apiKey")
                accept(ContentType.Application.Json)
                parameter("include_recent", "false")
            }
        } catch (e: ResponseException) {
            throw e.toHttpFailure()
        }
        val body = response.bodyAsText()
        if (body.isBlank()) {
            error("AMD Token Factory 返回为空")
        }
        return try {
            json.decodeFromString(AmdTfUsageDto.serializer(), body)
        } catch (e: SerializationException) {
            throw IllegalStateException("AMD Token Factory 返回无法解析", e)
        }
    }

    private fun ResponseException.toHttpFailure(): Exception {
        val status = response.status
        return when (status) {
            HttpStatusCode.Unauthorized,
            HttpStatusCode.Forbidden,
            -> SessionExpiredException("AMD Token Factory API Key 无效或已失效，请检查配置")
            else -> HttpStatusException(
                statusCode = status.value,
                message = "查询 AMD Token Factory 额度失败: $status",
                cause = this,
            )
        }
    }

    companion object {
        const val USAGE_URL = "https://developer.amd.com.cn/radeon/api/v1/usage"
        private const val PERCENT_SCALE = 100.0
        private const val MILLIS_PER_SECOND = 1_000L

        /** Daily window; `resetInSec` clamps a past `daily_reset_at` to 0. */
        fun toWindow(usage: AmdTfUsageDto, nowEpochMs: Long): QuotaWindow? {
            val limit = usage.dailyCostLimit
            val used = usage.dailyCostUsed
            val denominator = (limit ?: 0.0).takeIf { it > 0.0 }
                ?: (used ?: 0.0).takeIf { it > 0.0 }
                ?: return null
            val percent = ((used ?: 0.0) / denominator * PERCENT_SCALE)
                .coerceIn(0.0, PERCENT_SCALE)
            return QuotaWindow(
                kind = QuotaWindowKind.FIVE_HOUR,
                usedPercent = percent,
                resetInSec = resetInSeconds(usage.dailyResetAt, nowEpochMs),
            )
        }

        /** `daily_reset_at` is ISO-8601 with offset; a past or missing value clamps to 0. */
        fun resetInSeconds(dailyResetAt: String?, nowEpochMs: Long): Long? {
            val resetEpochMs = dailyResetAt
                ?.takeIf { it.isNotBlank() }
                ?.let(::parseDateTimeToEpochMs)
                ?: return null
            return ((resetEpochMs - nowEpochMs) / MILLIS_PER_SECOND).coerceAtLeast(0L)
        }
    }
}

@Serializable
data class AmdTfUsageDto(
    @SerialName("rpm_limit") val rpmLimit: Double? = null,
    @SerialName("daily_cost_limit_usd") val dailyCostLimit: Double? = null,
    @SerialName("daily_cost_used_usd") val dailyCostUsed: Double? = null,
    @SerialName("daily_cost_remaining_usd") val dailyCostRemaining: Double? = null,
    @SerialName("daily_reset_at") val dailyResetAt: String? = null,
)
