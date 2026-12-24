package com.example.data.repository

import com.example.BuildConfig
import com.example.data.model.MeetupNavigationEngine
import com.example.data.model.MeetupRouteResult
import com.example.ui.components.MapViewHelpers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GoogleRoutesRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun computeDrivingRoute(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double,
        apiKey: String = BuildConfig.MAPS_API_KEY
    ): MeetupRouteResult = withContext(Dispatchers.IO) {
        if (!MapViewHelpers.isMapsApiKeyConfigured(apiKey)) {
            return@withContext MeetupNavigationEngine.estimateStraightLineRoute(
                originLat = originLat,
                originLng = originLng,
                destLat = destLat,
                destLng = destLng,
                fallbackReason = "Estimated route — add MAPS_API_KEY in AI Studio Secrets for live Google Routes"
            )
        }

        val payload = JSONObject().apply {
            put(
                "origin",
                JSONObject().put(
                    "location",
                    JSONObject().put(
                        "latLng",
                        JSONObject().put("latitude", originLat).put("longitude", originLng)
                    )
                )
            )
            put(
                "destination",
                JSONObject().put(
                    "location",
                    JSONObject().put(
                        "latLng",
                        JSONObject().put("latitude", destLat).put("longitude", destLng)
                    )
                )
            )
            put("travelMode", "DRIVE")
            put("routingPreference", "TRAFFIC_AWARE")
        }

        val request = Request.Builder()
            .url("https://routes.googleapis.com/directions/v2:computeRoutes")
            .addHeader("X-Goog-Api-Key", apiKey)
            .addHeader("X-Goog-FieldMask", "routes.distanceMeters,routes.duration,routes.polyline.encodedPolyline")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext MeetupNavigationEngine.estimateStraightLineRoute(
                        originLat = originLat,
                        originLng = originLng,
                        destLat = destLat,
                        destLng = destLng,
                        fallbackReason = "Live route unavailable (HTTP ${response.code}) — showing estimated route"
                    )
                }
                val body = response.body?.string().orEmpty()
                val root = JSONObject(body)
                val firstRoute = root.optJSONArray("routes")?.optJSONObject(0)
                    ?: return@withContext MeetupNavigationEngine.estimateStraightLineRoute(
                        originLat = originLat,
                        originLng = originLng,
                        destLat = destLat,
                        destLng = destLng,
                        fallbackReason = "No road route returned — showing estimated route"
                    )
                val distanceMeters = firstRoute.optLong("distanceMeters", 0L)
                val durationRaw = firstRoute.optString("duration", "0s").removeSuffix("s")
                val durationSeconds = durationRaw.toLongOrNull() ?: 0L
                val encodedPolyline = firstRoute.optJSONObject("polyline")
                    ?.optString("encodedPolyline")
                    .orEmpty()

                if (distanceMeters <= 0L || encodedPolyline.isBlank()) {
                    MeetupNavigationEngine.estimateStraightLineRoute(
                        originLat = originLat,
                        originLng = originLng,
                        destLat = destLat,
                        destLng = destLng,
                        fallbackReason = "Incomplete live route data — showing estimated route"
                    )
                } else {
                    MeetupNavigationEngine.fromGoogleRouteMetrics(
                        distanceMeters = distanceMeters,
                        durationSeconds = durationSeconds,
                        encodedPolyline = encodedPolyline
                    )
                }
            }
        }.getOrElse {
            MeetupNavigationEngine.estimateStraightLineRoute(
                originLat = originLat,
                originLng = originLng,
                destLat = destLat,
                destLng = destLng,
                fallbackReason = "Offline or Routes API unreachable — showing estimated route"
            )
        }
    }
}
