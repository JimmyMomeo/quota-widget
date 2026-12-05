package com.kuyermqi.quotawidget.zhipubigmodel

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

class ZhipuBigModelBalanceClientTest {
    private val NOW = 1_787_652_000_000L

    @Test
    fun toSnapshot_formatsBalance() {
        val snapshot = ZhipuBigModelBalanceClient.toSnapshot(
            ZhipuBigModelAccountReportDto(
                balance = 128.0,
                availableBalance = 100.0,
                totalSpendAmount = 45.5,
            ),
            updatedAtEpochMs = NOW,
        )

        assertEquals("zhipu_big_model", snapshot.platformId)
        assertEquals("￥128.00", snapshot.primaryDisplay)
        assertEquals(CurrencyPreference.CNY, snapshot.currency)
        assertEquals("128.0", snapshot.totalBalance)
        assertEquals(QuotaWindowKind.BALANCE, snapshot.windows.single().kind)
        assertEquals(NOW, snapshot.updatedAtEpochMs)
    }

    @Test
    fun toSnapshot_withoutBalanceIsQuotaUnavailable() {
        assertFailsWith<QuotaUnavailableException> {
            ZhipuBigModelBalanceClient.toSnapshot(
                ZhipuBigModelAccountReportDto(),
                updatedAtEpochMs = NOW,
            )
        }
    }

    @Test
    fun fetchBalance_decodesDocumentedPayload() = runTest {
        val client = ZhipuBigModelBalanceClient(
            httpClient = clientResponding(
                """
                {
                  "success": true,
                  "code": 200,
                  "data": {
                    "balance": 128.0,
                    "availableBalance": 100.0,
                    "rechargeAmount": 200.0,
                    "giveAmount": 20.0,
                    "totalSpendAmount": 72.0,
                    "frozenBalance": 0.0
                  }
                }
                """.trimIndent(),
            ),
        )

        val snapshot = client.fetchBalance(apiKey = "sk-test", nowEpochMs = NOW)

        assertEquals("￥128.00", snapshot.primaryDisplay)
    }

    @Test
    fun fetchBalance_businessFailureThrows() = runTest {
        val client = ZhipuBigModelBalanceClient(
            httpClient = clientResponding("""{"success":false,"code":1001,"msg":"no permission"}"""),
        )

        assertFailsWith<IllegalStateException> {
            client.fetchBalance(apiKey = "sk-test", nowEpochMs = NOW)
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
}
