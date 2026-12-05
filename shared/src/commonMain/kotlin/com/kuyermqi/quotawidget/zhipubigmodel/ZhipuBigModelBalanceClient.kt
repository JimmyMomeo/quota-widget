package com.kuyermqi.quotawidget.zhipubigmodel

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
 * Zhipu BigModel open platform account balance.
 *
 * `GET /api/biz/account/query-customer-account-report` on bigmodel.cn with the
 * API key as Bearer token — the finance report the official console front end
 * uses. The `balance` field is the current account balance in CNY and becomes
 * the primary display; `totalSpendAmount` is cumulative spend, not shown.
 */
class ZhipuBigModelBalanceClient(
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
        val envelope = requestReport(apiKey)
        val data = envelope.data
            ?: throw QuotaUnavailableException("智谱 BigModel 未返回余额信息")
        return toSnapshot(data, nowEpochMs)
    }

    private suspend fun requestReport(apiKey: String): ZhipuBigModelReportEnvelope {
        val body = fetchReportBody(apiKey)
        if (body.isBlank()) {
            error("智谱 BigModel 返回为空")
        }
        val envelope = try {
            json.decodeFromString(ZhipuBigModelReportEnvelope.serializer(), body)
        } catch (e: SerializationException) {
            throw IllegalStateException("智谱 BigModel 返回无法解析", e)
        }
        if (envelope.success != true) {
            throw IllegalStateException(
                envelope.msg?.takeIf { it.isNotBlank() } ?: "查询智谱 BigModel 余额失败",
            )
        }
        return envelope
    }

    private suspend fun fetchReportBody(apiKey: String): String {
        val response = try {
            httpClient.get(REPORT_URL) {
                header(HttpHeaders.Authorization, "Bearer $apiKey")
                accept(ContentType.Application.Json)
            }
        } catch (e: ResponseException) {
            throw httpFailure(
                statusCode = e.response.status.value,
                sessionExpiredMessage = "智谱 BigModel API Key 无效或已失效，请检查配置",
                failureMessage = "查询智谱 BigModel 余额失败: HTTP ${e.response.status.value}",
                cause = e,
            )
        }
        return response.bodyAsText()
    }

    companion object {
        const val REPORT_URL = "https://bigmodel.cn/api/biz/account/query-customer-account-report"

        fun toSnapshot(
            data: ZhipuBigModelAccountReportDto,
            updatedAtEpochMs: Long,
        ): QuotaSnapshot {
            val balance = data.balance
            if (balance == null) {
                throw QuotaUnavailableException("智谱 BigModel 未返回余额信息")
            }
            return QuotaSnapshot(
                platformId = PlatformIds.ZHIPU_BIG_MODEL,
                platformName = PlatformRegistry.displayName(PlatformIds.ZHIPU_BIG_MODEL),
                windows = listOf(QuotaWindow(kind = QuotaWindowKind.BALANCE)),
                primaryDisplay = formatBalance(CurrencyPreference.CNY, balance.toString()),
                updatedAtEpochMs = updatedAtEpochMs,
                currency = CurrencyPreference.CNY,
                totalBalance = balance.toString(),
            )
        }
    }
}

@Serializable
data class ZhipuBigModelReportEnvelope(
    val success: Boolean? = null,
    val code: Int? = null,
    val msg: String? = null,
    val data: ZhipuBigModelAccountReportDto? = null,
)

@Serializable
data class ZhipuBigModelAccountReportDto(
    /** Current account balance in CNY. */
    val balance: Double? = null,
    @SerialName("availableBalance") val availableBalance: Double? = null,
    @SerialName("totalSpendAmount") val totalSpendAmount: Double? = null,
    @SerialName("rechargeAmount") val rechargeAmount: Double? = null,
    @SerialName("giveAmount") val giveAmount: Double? = null,
    @SerialName("frozenBalance") val frozenBalance: Double? = null,
)
