package com.kestriel.cobalt

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class CobaltPickerItem(
    val type: String,
    val url: String,
    val thumb: String? = null,
)

sealed class CobaltResult {
    data class Tunnel(val url: String, val filename: String?) : CobaltResult()
    data class Redirect(val url: String, val filename: String?) : CobaltResult()
    data class Picker(val items: List<CobaltPickerItem>) : CobaltResult()
    data class Error(val message: String) : CobaltResult()
}

class CobaltClient(private val http: OkHttpClient) {
    fun request(
        baseUrl: String,
        apiKey: String?,
        mediaUrl: String,
        videoQuality: String = "1080",
        audioFormat: String = "mp3",
        downloadMode: String = "auto",
    ): CobaltResult {
        val root = baseUrl.trim().trimEnd('/')
        if (root.isEmpty()) return CobaltResult.Error("Set Cobalt instance URL in Settings")

        val payload = JSONObject()
            .put("url", mediaUrl)
            .put("videoQuality", videoQuality)
            .put("audioFormat", audioFormat)
            .put("downloadMode", downloadMode)
            .toString()

        val builder = Request.Builder()
            .url("$root/")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")

        if (!apiKey.isNullOrBlank()) {
            builder.header("Authorization", "Api-Key $apiKey")
        }

        http.newCall(builder.build()).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                return CobaltResult.Error("Cobalt HTTP ${response.code}")
            }
            return parseCobalt(body)
        }
    }

    companion object {
        fun parseCobalt(body: String): CobaltResult {
            val json = try {
                JSONObject(body)
            } catch (_: Exception) {
                return CobaltResult.Error("Invalid Cobalt JSON")
            }
            return when (json.optString("status")) {
                "tunnel", "stream" -> CobaltResult.Tunnel(
                    url = json.optString("url"),
                    filename = json.optString("filename").ifBlank { null },
                )
                "redirect" -> CobaltResult.Redirect(
                    url = json.optString("url"),
                    filename = json.optString("filename").ifBlank { null },
                )
                "picker" -> {
                    val items = mutableListOf<CobaltPickerItem>()
                    val arr: JSONArray = json.optJSONArray("picker") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        items += CobaltPickerItem(
                            type = o.optString("type", "video"),
                            url = o.optString("url"),
                            thumb = o.optString("thumb").ifBlank { null },
                        )
                    }
                    if (items.isEmpty()) CobaltResult.Error("Empty picker")
                    else CobaltResult.Picker(items)
                }
                "error" -> CobaltResult.Error(
                    json.optJSONObject("error")?.optString("code")
                        ?: json.optString("text", "Cobalt error"),
                )
                "local-processing" -> CobaltResult.Error(
                    "Instance requires local processing; not supported in Kestriel yet",
                )
                else -> CobaltResult.Error("Unknown Cobalt status: ${json.optString("status")}")
            }
        }
    }
}
