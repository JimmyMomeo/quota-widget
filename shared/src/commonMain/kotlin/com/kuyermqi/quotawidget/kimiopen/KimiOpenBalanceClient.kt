package com.kuyermqi.quotawidget.kimiopen

import com.kuyermqi.quotawidget.domain.CurrencyPreference
import com.kuyermqi.quotawidget.domain.QuotaSnapshot
import com.kuyermqi.quotawidget.domain.QuotaUnavailableException
import com.kuyermqi.quotawidget.domain.QuotaWindow
import com.kuyermqi.quotawidget.domain.QuotaWindowKind
import com.kuyermqi.quotawidget.domain.formatBalance
import com.kuyermqi.quotawidget.domain.httpFailure
import com.kuyermqi.quotawidget.platform.PlatformIds
import com.kuyermqi.quotawidget.platform.PlatformRegistry
import com.kuyermqi.quotawidget.util.currentTimeMillis
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Kimi open platform (platform.kimi.com) account balance.
 *
 * `GET /v1/users/me/balance` with the platform API key as Bearer token. The response
 * is `{"available_balance": "...", "voucher_balance": ...}`; `available_balance` is
 * the chargeable cash balance, so it becomes the primary display.
 *
 * [Kimi balance docs]: https://platform.kimi.com/docs/api/balance
 */
class KimiOpenBalanceClient(
    private val httpClient: HttpClient,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    },
) {
    suspend fun fetchBalance(
        apiKey: String,
        nowEpochMs: Long = currentTimeMillis(),
    ): QuotaSnapshot {
        val response = try {
            httpClient.get(BALANCE_URL) {
                header(HttpHeaders.Authorization, "Bearer $apiKey")
                accept(ContentType.Application.Json)
            }
        } catch (e: ResponseException) {
            throw httpFailure(
                statusCode = e.response.status.value,
                sessionExpiredMessage = "Kimi 开放平台 API Key 无效或已失效，请检查配置",
                failureMessage = "查询 Kimi 开放平台余额失败: HTTP ${e.response.status.value}",
                cause = e,
            )
        }
        val body = response.bodyAsText()
        if (body.isBlank()) {
            error("Kimi 开放平台返回为空")
        }
        val balance = try {
            json.decodeFromString(KimiOpenBalanceDto.serializer(), body)
        } catch (e: SerializationException) {
            throw IllegalStateException("Kimi 开放平台返回无法解析", e)
        }
        return toSnapshot(balance, nowEpochMs)
    }

    companion object {
        const val BALANCE_URL = "https://api.moonshot.cn/v1/users/me/balance"

        fun toSnapshot(
            balance: KimiOpenBalanceDto,
            updatedAtEpochMs: Long,
        ): QuotaSnapshot {
            val amount = balance.availableBalance
            if (amount.isNullOrBlank()) {
                throw QuotaUnavailableException("Kimi 开放平台未返回余额信息")
            }
            val display = formatBalance(CurrencyPreference.CNY, amount)
            return QuotaSnapshot(
                platformId = PlatformIds.KIMI_OPEN,
                platformName = PlatformRegistry.displayName(PlatformIds.KIMI_OPEN),
                windows = listOf(QuotaWindow(kind = QuotaWindowKind.BALANCE)),
                primaryDisplay = display,
                updatedAtEpochMs = updatedAtEpochMs,
                currency = CurrencyPreference.CNY,
                totalBalance = amount,
            )
        }
    }
}

@Serializable
data class KimiOpenBalanceDto(
    @SerialName("available_balance") val availableBalance: String? = null,
    @SerialName("voucher_balance") val voucherBalance: String? = null,
)
