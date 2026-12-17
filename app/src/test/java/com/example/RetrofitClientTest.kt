package com.example

import com.example.network.AlooshApiService
import com.example.network.ChannelsResponse
import com.example.network.NetworkResult
import com.example.network.RetrofitClient
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.converter.gson.GsonConverterFactory

class RetrofitClientTest {

    @Test
    fun `retrofit client configures gson converter and base url`() {
        val retrofit = RetrofitClient.retrofit
        assertEquals(RetrofitClient.DEFAULT_BASE_URL, retrofit.baseUrl().toString())
        assertTrue(retrofit.converterFactories().any { it is GsonConverterFactory })
        assertNotNull(RetrofitClient.apiService)
    }

    @Test
    fun `createRetrofit normalizes missing trailing slash`() {
        val custom = RetrofitClient.createRetrofit("https://example.com/api")
        assertEquals("https://example.com/api/", custom.baseUrl().toString())
        val service = RetrofitClient.createService<AlooshApiService>("https://example.com/api")
        assertNotNull(service)
    }

    @Test
    fun `gson deserializes channels api payload accurately`() {
        val json = """
            {
              "ok": true,
              "count": 1,
              "channels": [
                {
                  "id": "bein1",
                  "name": "beIN SPORTS 1",
                  "group": "SPORT",
                  "groupLabel": "القنوات الرياضية",
                  "streamUrl": "http://edge02.cdn.omxx.net/live/ar/qa/bein/bein_sports_fhd/tracks-v1a1/mono.ts.m3u8"
                }
              ]
            }
        """.trimIndent()

        val parsed = RetrofitClient.gson.fromJson(json, ChannelsResponse::class.java)
        assertTrue(parsed.ok)
        assertEquals(1, parsed.count)
        assertEquals("bein1", parsed.channels.first().id)
        assertEquals("beIN SPORTS 1", parsed.channels.first().name)
    }

    @Test
    fun `safeApiCall wraps success and exception cleanly`() = runTest {
        val success = RetrofitClient.safeApiCall { "ok" }
        assertEquals(NetworkResult.Success("ok"), success)

        val failure = RetrofitClient.safeApiCall<String> {
            throw IllegalStateException("test error")
        }
        assertTrue(failure is NetworkResult.Error)
        assertEquals("test error", (failure as NetworkResult.Error).message)
    }
}
