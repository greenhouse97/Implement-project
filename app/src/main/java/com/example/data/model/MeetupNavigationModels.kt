package com.example.data.model

import android.net.Uri
import com.example.location.GeoUtils
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class MapLayerStyle(val label: String) {
    NORMAL("Map"),
    SATELLITE("Satellite"),
    TRAFFIC("Traffic")
}

enum class SafeExchangeZoneType(val label: String) {
    VEHICLE_AREA("Listing Area"),
    POLICE_SAFE_ZONE("Police Zone"),
    BANK_BRANCH("Bank Lobby"),
    DMV_OFFICE("Title / DMV")
}

data class SafeExchangeZone(
    val id: String,
    val name: String,
    val subtitle: String,
    val type: SafeExchangeZoneType,
    val latitude: Double,
    val longitude: Double,
    val cityLabel: String,
    val address: String = "",
    val isLivePlace: Boolean = false,
    val isCustomManualSpot: Boolean = false
)

data class RoutePoint(
    val latitude: Double,
    val longitude: Double
)

data class MeetupRouteResult(
    val distanceMiles: Double,
    val durationMinutes: Int,
    val encodedPolylinePoints: List<RoutePoint>,
    val isLiveGoogleRoute: Boolean,
    val sourceLabel: String
)

object MeetupNavigationEngine {
    private const val ROAD_DISTANCE_FACTOR = 1.25
    private const val AVERAGE_LOCAL_SPEED_MPH = 28.0
    private const val MILES_PER_METER = 0.000621371

    fun buildSafeExchangeZones(car: CarListing): List<SafeExchangeZone> {
        val city = car.city.ifBlank { "Local Area" }
        val baseLat = car.latitude
        val baseLng = car.longitude
        return listOf(
            SafeExchangeZone(
                id = "vehicle_${car.id.ifBlank { "target" }}",
                name = "Listing Area ($city)",
                subtitle = "Approximate neighborhood of seller's vehicle",
                type = SafeExchangeZoneType.VEHICLE_AREA,
                latitude = baseLat,
                longitude = baseLng,
                cityLabel = city
            ),
            SafeExchangeZone(
                id = "police_safe_${car.id.ifBlank { "target" }}",
                name = "Police Safe-Exchange Lot",
                subtitle = "Suggested public meetup zone — confirm exact station address",
                type = SafeExchangeZoneType.POLICE_SAFE_ZONE,
                latitude = baseLat + 0.011,
                longitude = baseLng + 0.009,
                cityLabel = city
            ),
            SafeExchangeZone(
                id = "bank_branch_${car.id.ifBlank { "target" }}",
                name = "Local Bank / Credit Union",
                subtitle = "Public branch for cashier's check verification & notary",
                type = SafeExchangeZoneType.BANK_BRANCH,
                latitude = baseLat - 0.008,
                longitude = baseLng + 0.012,
                cityLabel = city
            ),
            SafeExchangeZone(
                id = "dmv_office_${car.id.ifBlank { "target" }}",
                name = "DMV / County Title Office",
                subtitle = "Convenient stop for title transfer & temporary tags",
                type = SafeExchangeZoneType.DMV_OFFICE,
                latitude = baseLat + 0.006,
                longitude = baseLng - 0.014,
                cityLabel = city
            )
        )
    }

    fun estimateStraightLineRoute(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double,
        fallbackReason: String = "Estimated route · configure MAPS_API_KEY for live Google Routes"
    ): MeetupRouteResult {
        val directMiles = GeoUtils.distanceMiles(originLat, originLng, destLat, destLng)
            .coerceAtLeast(0.2)
        val estimatedRoadMiles = (directMiles * ROAD_DISTANCE_FACTOR)
        val durationMinutes = ceil((estimatedRoadMiles / AVERAGE_LOCAL_SPEED_MPH) * 60.0)
            .toInt()
            .coerceAtLeast(3)

        val midLat = (originLat + destLat) / 2.0 + (destLng - originLng) * 0.06
        val midLng = (originLng + destLng) / 2.0 - (destLat - originLat) * 0.06
        val curvePoints = listOf(
            RoutePoint(originLat, originLng),
            RoutePoint((originLat + midLat) / 2.0, (originLng + midLng) / 2.0),
            RoutePoint(midLat, midLng),
            RoutePoint((midLat + destLat) / 2.0, (midLng + destLng) / 2.0),
            RoutePoint(destLat, destLng)
        )

        return MeetupRouteResult(
            distanceMiles = estimatedRoadMiles,
            durationMinutes = durationMinutes,
            encodedPolylinePoints = curvePoints,
            isLiveGoogleRoute = false,
            sourceLabel = fallbackReason
        )
    }

    fun fromGoogleRouteMetrics(
        distanceMeters: Long,
        durationSeconds: Long,
        encodedPolyline: String
    ): MeetupRouteResult {
        val miles = (distanceMeters * MILES_PER_METER).coerceAtLeast(0.1)
        val minutes = (durationSeconds / 60.0).roundToInt().coerceAtLeast(1)
        val decoded = decodeGooglePolyline(encodedPolyline)
        return MeetupRouteResult(
            distanceMiles = miles,
            durationMinutes = minutes,
            encodedPolylinePoints = decoded,
            isLiveGoogleRoute = true,
            sourceLabel = "Google Routes · live road distance & ETA"
        )
    }

    /**
     * Decodes a Google Encoded Polyline string into latitude/longitude pairs.
     */
    fun decodeGooglePolyline(encoded: String): List<RoutePoint> {
        if (encoded.isBlank()) return emptyList()
        val path = mutableListOf<RoutePoint>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                if (index >= len) return path
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLat = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lat += dLat

            shift = 0
            result = 0
            do {
                if (index >= len) return path
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLng = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lng += dLng

            path += RoutePoint(lat / 1e5, lng / 1e5)
        }
        return path
    }

    fun formatEtaSummary(route: MeetupRouteResult): String {
        val distStr = String.format(Locale.US, "%.1f mi", route.distanceMiles)
        val timeStr = if (route.durationMinutes >= 60) {
            val h = route.durationMinutes / 60
            val m = route.durationMinutes % 60
            if (m == 0) "${h} hr" else "${h} hr ${m} min"
        } else {
            "${route.durationMinutes} min"
        }
        return "$timeStr · $distStr"
    }

    fun buildGoogleMapsNavigationUriString(destLat: Double, destLng: Double): String =
        "google.navigation:q=${String.format(Locale.US, "%.6f,%.6f", destLat, destLng)}&mode=d"

    fun buildGoogleMapsWebDirectionsUrl(destLat: Double, destLng: Double): String =
        "https://www.google.com/maps/dir/?api=1&destination=" +
            Uri.encode(String.format(Locale.US, "%.6f,%.6f", destLat, destLng)) +
            "&travelmode=driving"

    fun buildSharePinMessage(
        vehicleTitle: String,
        zone: SafeExchangeZone,
        route: MeetupRouteResult?
    ): String = buildString {
        append("Proposed Meetup Pin — ")
        append(zone.name)
        if (vehicleTitle.isNotBlank()) {
            append("\nVehicle: ")
            append(vehicleTitle)
        }
        append("\nArea: ")
        append(zone.cityLabel)
        if (zone.address.isNotBlank()) {
            append("\nAddress: ")
            append(zone.address)
        }
        if (route != null) {
            append("\nApprox. drive: ")
            append(formatEtaSummary(route))
            if (!route.isLiveGoogleRoute) append(" (estimated)")
        }
        append("\nMap: ")
        append(buildGoogleMapsWebDirectionsUrl(zone.latitude, zone.longitude))
    }
}
