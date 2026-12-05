package com.kuyermqi.quotawidget.amdtf

import com.kuyermqi.quotawidget.domain.QuotaUnavailableException
import com.kuyermqi.quotawidget.domain.QuotaWindowKind
import kotlinx.serialization.json.Json
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class AmdTokenFactoryUsageClientTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun toWindow_mapsDailyPercent() {
        val window = AmdTokenFactoryUsageClient.toWindow(
            AmdTfUsageDto(
                dailyCostLimit = 10.0,
                dailyCostUsed = 1.8412,
                dailyResetAt = "2026-08-26T00:00:00+08:00",
            ),
            nowEpochMs = NOW,
        )

        assertEquals(QuotaWindowKind.FIVE_HOUR, window?.kind)
        assertEquals(18.412, window?.usedPercent ?: 0.0, 0.001)
        assertEquals(6L * 3600L, window?.resetInSec)
    }

    @Test
    fun toWindow_clampsPercentWhenOverQuota() {
        val window = AmdTokenFactoryUsageClient.toWindow(
            AmdTfUsageDto(dailyCostLimit = 10.0, dailyCostUsed = 12.0),
            nowEpochMs = NOW,
        )

        assertEquals(100.0, window?.usedPercent)
        assertNull(window?.resetInSec)
    }

    @Test
    fun toWindow_requiresAnyDailyAmount() {
        assertNull(AmdTokenFactoryUsageClient.toWindow(AmdTfUsageDto(), nowEpochMs = NOW))
    }

    @Test
    fun toWindow_clampsPastResetToZero() {
        val window = AmdTokenFactoryUsageClient.toWindow(
            AmdTfUsageDto(
                dailyCostLimit = 10.0,
                dailyCostUsed = 1.0,
                dailyResetAt = "2026-08-25T00:00:00+08:00",
            ),
            nowEpochMs = NOW,
        )

        assertEquals(0L, window?.resetInSec)
    }

    @Test
    fun fetchUsage_decodesDocumentedPayload() = runTest {
        val client = AmdTokenFactoryUsageClient(
            httpClient = clientResponding(
                """
                {
                  "rpm_limit": 30,
                  "daily_cost_limit_usd": 10,
                  "daily_cost_used_usd": 1.8412,
                  "daily_cost_remaining_usd": 8.1588,
                  "daily_reset_timezone": "Asia/Shanghai",
                  "daily_reset_at": "2026-08-26T00:00:00+08:00",
                  "today": { "requests": 142, "cost": 1.8412 },
                  "by_model": []
                }
                """.trimIndent(),
            ),
        )

        val snapshot = client.fetchUsage(apiKey = "rc-test", nowEpochMs = NOW)

        assertEquals("amd_token_factory", snapshot.platformId)
        val window = snapshot.windows.single()
        assertEquals(18.412, window.usedPercent ?: 0.0, 0.001)
        assertEquals(6L * 3600L, window.resetInSec)
    }

    @Test
    fun fetchUsage_withoutDailyAmountsIsQuotaUnavailable() = runTest {
        val client = AmdTokenFactoryUsageClient(
            httpClient = clientResponding("""{"status":"not_available"}"""),
        )

        assertFailsWith<QuotaUnavailableException> {
            client.fetchUsage(apiKey = "rc-test", nowEpochMs = NOW)
        }
    }

    private fun clientResponding(body: String): HttpClient = HttpClient(
        MockEngine {
            respond(
                content = body,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        },
    ) { expectSuccess = true }

    private companion object {
        // 2026-08-25T18:00:00Z, i.e. 6h before the documented +08:00 midnight reset.
        const val NOW = 1_787_652_000_000L
    }
}
