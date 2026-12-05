package com.kuyermqi.quotawidget.kimiopen

import com.kuyermqi.quotawidget.domain.CurrencyPreference
import com.kuyermqi.quotawidget.domain.QuotaUnavailableException
import com.kuyermqi.quotawidget.domain.QuotaWindowKind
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

class KimiOpenBalanceClientTest {
    private val NOW = 1_787_680_800_000L

    @Test
    fun toSnapshot_formatsAvailableBalance() {
        val snapshot = KimiOpenBalanceClient.toSnapshot(
            KimiOpenBalanceDto(
                availableBalance = "56.8",
                voucherBalance = "10",
            ),
            updatedAtEpochMs = NOW,
        )

        assertEquals("kimi_open", snapshot.platformId)
        assertEquals("￥56.80", snapshot.primaryDisplay)
        assertEquals(CurrencyPreference.CNY, snapshot.currency)
        assertEquals("56.8", snapshot.totalBalance)
        assertEquals(QuotaWindowKind.BALANCE, snapshot.windows.single().kind)
        assertEquals(NOW, snapshot.updatedAtEpochMs)
    }

    @Test
    fun toSnapshot_withoutBalanceIsQuotaUnavailable() {
        assertFailsWith<QuotaUnavailableException> {
            KimiOpenBalanceClient.toSnapshot(KimiOpenBalanceDto(), updatedAtEpochMs = NOW)
        }
    }

    @Test
    fun fetchUsage_decodesDocumentedPayload() = runTest {
        val client = KimiOpenBalanceClient(
            httpClient = clientResponding(
                """{"available_balance":"56.80","voucher_balance":"0"}""",
            ),
        )

        val snapshot = client.fetchBalance(apiKey = "sk-test", nowEpochMs = NOW)

        assertEquals("￥56.80", snapshot.primaryDisplay)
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
}
