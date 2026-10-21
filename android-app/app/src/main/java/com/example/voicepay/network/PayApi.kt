package com.example.voicepay.network

import android.util.Base64
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

fun interface PayBackend {
    /** Sends a WAV recording to POST /pay. Throws [PayApiException] or [IOException]. */
    suspend fun pay(wav: ByteArray, languageCode: String): PayResponse
}

/** The backend answered with an error status (400 for bad audio, 502 when STT failed, …). */
class PayApiException(val httpStatus: Int, message: String) : Exception(message)

class PayApi(baseUrl: String) : PayBackend {
    private val endpoint = baseUrl.trimEnd('/') + "/pay"

    private val json = Json { ignoreUnknownKeys = true }

    // The backend retries STT up to 3 times with a 20 s timeout each (~61 s worst case),
    // so the overall call timeout must be longer than that.
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(75, TimeUnit.SECONDS)
        .callTimeout(80, TimeUnit.SECONDS)
        .build()

    override suspend fun pay(wav: ByteArray, languageCode: String): PayResponse {
        val payload = json.encodeToString(
            PayRequest.serializer(),
            PayRequest(audio = Base64.encodeToString(wav, Base64.NO_WRAP), languageCode = languageCode),
        )
        val request = Request.Builder()
            .url(endpoint)
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        val (code, body) = client.newCall(request).await()
        if (code !in 200..299) {
            val message = runCatching { json.decodeFromString(ErrorBody.serializer(), body).error }.getOrNull()
            throw PayApiException(code, message?.ifBlank { null } ?: "HTTP $code")
        }
        return try {
            json.decodeFromString(PayResponse.serializer(), body)
        } catch (e: SerializationException) {
            throw PayApiException(code, "Unexpected response from server")
        } catch (e: IllegalArgumentException) {
            throw PayApiException(code, "Unexpected response from server")
        }
    }

    /** Runs the call on OkHttp's thread pool; cancelling the coroutine cancels the HTTP call. */
    private suspend fun Call.await(): Pair<Int, String> = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!cont.isCancelled) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                val result = try {
                    response.use { it.code to it.body?.string().orEmpty() }
                } catch (e: IOException) {
                    cont.resumeWithException(e)
                    return
                }
                cont.resume(result)
            }
        })
    }
}
