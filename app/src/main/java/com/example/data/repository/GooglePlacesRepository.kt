package com.example.data.repository

import com.example.BuildConfig
import com.example.data.model.PlacesDealerSpot
import com.example.data.model.SafeExchangeZone
import com.example.data.model.SafeExchangeZoneType
import com.example.location.GeoUtils
import com.example.ui.components.MapViewHelpers
import com.example.util.ErrorMessageMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class PlacesSearchResult {
    data class Success(val places: List<SafeExchangeZone>) : PlacesSearchResult()
    data class KeyNotConfigured(val message: String) : PlacesSearchResult()
    data class Error(val message: String) : PlacesSearchResult()
}

sealed class PlacesDealerSearchResult {
    data class Success(val spots: List<PlacesDealerSpot>) : PlacesDealerSearchResult()
    data class KeyNotConfigured(val message: String) : PlacesDealerSearchResult()
    data class Error(val message: String) : PlacesDealerSearchResult()
}

class GooglePlacesRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun searchSafeMeetupSpots(
        query: String,
        nearLat: Double,
        nearLng: Double,
        cityLabel: String,
        suggestedType: SafeExchangeZoneType = SafeExchangeZoneType.POLICE_SAFE_ZONE,
        apiKey: String = BuildConfig.MAPS_API_KEY
    ): PlacesSearchResult = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.length < 2) {
            return@withContext PlacesSearchResult.Error("Enter at least 2 characters to search meetup spots.")
        }
        if (!MapViewHelpers.isMapsApiKeyConfigured(apiKey)) {
            return@withContext PlacesSearchResult.KeyNotConfigured(
                "Add MAPS_API_KEY in AI Studio Secrets for live Google Places search, or add a custom meetup address below."
            )
        }

        val payload = JSONObject().apply {
            put("textQuery", if (cityLabel.isNotBlank()) "$cleanQuery near $cityLabel" else cleanQuery)
            put("maxResultCount", 6)
            put(
                "locationBias",
                JSONObject().put(
                    "circle",
                    JSONObject()
                        .put("center", JSONObject().put("latitude", nearLat).put("longitude", nearLng))
                        .put("radius", 15000.0)
                )
            )
        }

        val request = Request.Builder()
            .url("https://places.googleapis.com/v1/places:searchText")
            .addHeader("X-Goog-Api-Key", apiKey)
            .addHeader(
                "X-Goog-FieldMask",
                "places.id,places.displayName,places.formattedAddress,places.location,places.types"
            )
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext PlacesSearchResult.Error(
                        "Places search unavailable (HTTP ${response.code}). Try Retry or enter a custom address."
                    )
                }
                val body = response.body?.string().orEmpty()
                val places = parsePlacesResponse(body, cityLabel, suggestedType)
                PlacesSearchResult.Success(places)
            }
        }.getOrElse { err ->
            PlacesSearchResult.Error(
                ErrorMessageMapper.toUserMessage(
                    err,
                    "Could not search nearby places. Check your connection or add a custom address."
                )
            )
        }
    }

    internal fun parsePlacesResponse(
        rawJson: String,
        cityLabel: String,
        fallbackType: SafeExchangeZoneType
    ): List<SafeExchangeZone> {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        val array = root.optJSONArray("places") ?: return emptyList()
        val results = mutableListOf<SafeExchangeZone>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val placeId = obj.optString("id").ifBlank { "place_$i" }
            val name = obj.optJSONObject("displayName")?.optString("text").orEmpty().trim()
            val address = obj.optString("formattedAddress").orEmpty().trim()
            val loc = obj.optJSONObject("location") ?: continue
            val lat = loc.optDouble("latitude", Double.NaN)
            val lng = loc.optDouble("longitude", Double.NaN)
            if (name.isBlank() || lat.isNaN() || lng.isNaN()) continue

            val typesArray = obj.optJSONArray("types")
            val typeStrings = buildList {
                if (typesArray != null) {
                    for (j in 0 until typesArray.length()) {
                        add(typesArray.optString(j).lowercase())
                    }
                }
            }
            val inferredType = when {
                typeStrings.any { it.contains("police") } || name.contains("police", ignoreCase = true) ->
                    SafeExchangeZoneType.POLICE_SAFE_ZONE
                typeStrings.any { it.contains("bank") || it.contains("credit_union") } ||
                    name.contains("bank", ignoreCase = true) || name.contains("credit union", ignoreCase = true) ->
                    SafeExchangeZoneType.BANK_BRANCH
                typeStrings.any { it.contains("local_government") || it.contains("city_hall") } ||
                    name.contains("dmv", ignoreCase = true) || name.contains("title", ignoreCase = true) ->
                    SafeExchangeZoneType.DMV_OFFICE
                else -> fallbackType
            }

            results += SafeExchangeZone(
                id = "gplace_$placeId",
                name = name,
                subtitle = address.ifBlank { "Verified Google Place" },
                type = inferredType,
                latitude = lat,
                longitude = lng,
                cityLabel = cityLabel.ifBlank { "Local Area" },
                address = address,
                isLivePlace = true
            )
        }
        return results
    }

    suspend fun searchNearbyDealerships(
        query: String,
        nearLat: Double,
        nearLng: Double,
        cityLabel: String,
        apiKey: String = BuildConfig.MAPS_API_KEY
    ): PlacesDealerSearchResult = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        val effectiveQuery = when {
            cleanQuery.isBlank() && cityLabel.isNotBlank() -> "used car dealership near $cityLabel"
            cleanQuery.length == 1 ->
                return@withContext PlacesDealerSearchResult.Error(
                    "Enter at least 2 characters to search nearby dealerships."
                )
            cleanQuery.contains("dealer", ignoreCase = true) ||
                cleanQuery.contains("auto", ignoreCase = true) ||
                cleanQuery.contains("motors", ignoreCase = true) ->
                if (cityLabel.isNotBlank()) "$cleanQuery near $cityLabel" else cleanQuery
            else ->
                if (cityLabel.isNotBlank()) "$cleanQuery car dealership near $cityLabel" else "$cleanQuery car dealership"
        }

        if (!MapViewHelpers.isMapsApiKeyConfigured(apiKey)) {
            return@withContext PlacesDealerSearchResult.KeyNotConfigured(
                "Add MAPS_API_KEY in AI Studio Secrets for live Google Places dealership discovery."
            )
        }

        val payload = JSONObject().apply {
            put("textQuery", effectiveQuery)
            put("maxResultCount", 8)
            put(
                "locationBias",
                JSONObject().put(
                    "circle",
                    JSONObject()
                        .put("center", JSONObject().put("latitude", nearLat).put("longitude", nearLng))
                        .put("radius", 25000.0)
                )
            )
        }

        val request = Request.Builder()
            .url("https://places.googleapis.com/v1/places:searchText")
            .addHeader("X-Goog-Api-Key", apiKey)
            .addHeader(
                "X-Goog-FieldMask",
                "places.id,places.displayName,places.formattedAddress,places.location,places.types"
            )
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext PlacesDealerSearchResult.Error(
                        "Dealership lookup unavailable (HTTP ${response.code}). Tap Retry to try again."
                    )
                }
                val body = response.body?.string().orEmpty()
                val spots = parseDealerPlacesResponse(
                    rawJson = body,
                    cityLabel = cityLabel,
                    nearLat = nearLat,
                    nearLng = nearLng
                )
                PlacesDealerSearchResult.Success(spots)
            }
        }.getOrElse { err ->
            PlacesDealerSearchResult.Error(
                ErrorMessageMapper.toUserMessage(
                    err,
                    "Could not search nearby Google Places dealerships. Check your connection and retry."
                )
            )
        }
    }

    internal fun parseDealerPlacesResponse(
        rawJson: String,
        cityLabel: String,
        nearLat: Double,
        nearLng: Double
    ): List<PlacesDealerSpot> {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        val array = root.optJSONArray("places") ?: return emptyList()
        val results = mutableListOf<PlacesDealerSpot>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val placeId = obj.optString("id").ifBlank { "dealer_place_$i" }
            val name = obj.optJSONObject("displayName")?.optString("text").orEmpty().trim()
            val address = obj.optString("formattedAddress").orEmpty().trim()
            val loc = obj.optJSONObject("location") ?: continue
            val lat = loc.optDouble("latitude", Double.NaN)
            val lng = loc.optDouble("longitude", Double.NaN)
            if (name.isBlank() || lat.isNaN() || lng.isNaN()) continue
            val distance = GeoUtils.distanceMiles(nearLat, nearLng, lat, lng)
            results += PlacesDealerSpot(
                placeId = "gplace_$placeId",
                name = name,
                address = address.ifBlank { cityLabel.ifBlank { "Local Dealership" } },
                latitude = lat,
                longitude = lng,
                cityLabel = cityLabel.ifBlank { "Local Area" },
                distanceMiles = distance
            )
        }
        return results.sortedBy { it.distanceMiles }
    }
}
