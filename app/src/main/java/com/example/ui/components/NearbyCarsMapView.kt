package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.LocationFilterState
import com.example.data.model.SellerRatingSummary
import com.example.ui.viewmodel.ListingWithDistance
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt

enum class MapPinStatus {
    SELECTED,
    VERIFIED_SELLER,
    GREAT_VALUE,
    STANDARD
}

object MapViewHelpers {

    fun isMapsApiKeyConfigured(rawKey: String): Boolean {
        val trimmed = rawKey.trim()
        return trimmed.isNotEmpty() && !trimmed.contains("DEFAULT_VALUE", ignoreCase = true)
    }

    fun zoomForRadiusMiles(radiusMiles: Int, limitByRadius: Boolean): Float {
        if (!limitByRadius) return 8.5f
        return when {
            radiusMiles <= 10 -> 12.2f
            radiusMiles <= 25 -> 11.0f
            radiusMiles <= 50 -> 10.0f
            radiusMiles <= 100 -> 9.0f
            radiusMiles <= 250 -> 7.8f
            else -> 7.2f
        }
    }

    fun computeInitialCameraTarget(
        items: List<ListingWithDistance>,
        loc: LocationFilterState
    ): LatLng {
        if (loc.limitByRadius || items.isEmpty()) {
            return LatLng(loc.latitude, loc.longitude)
        }
        val validCoords = items.filter { it.listing.latitude != 0.0 || it.listing.longitude != 0.0 }
        if (validCoords.isEmpty()) {
            return LatLng(loc.latitude, loc.longitude)
        }
        val avgLat = validCoords.map { it.listing.latitude }.average()
        val avgLng = validCoords.map { it.listing.longitude }.average()
        return LatLng(avgLat, avgLng)
    }

    fun resolvePinStatus(
        car: CarListing,
        isSelected: Boolean,
        isSellerVerified: Boolean
    ): MapPinStatus = when {
        isSelected -> MapPinStatus.SELECTED
        isSellerVerified -> MapPinStatus.VERIFIED_SELLER
        car.price in 1L..25_000L -> MapPinStatus.GREAT_VALUE
        else -> MapPinStatus.STANDARD
    }

    fun formatCompactPinPrice(priceUsd: Long): String = when {
        priceUsd >= 100_000L -> String.format(Locale.US, "$%.0fk", priceUsd / 1000.0)
        priceUsd >= 1000L -> {
            val thousands = priceUsd / 1000.0
            if (priceUsd % 1000L == 0L) "$${priceUsd / 1000L}k"
            else String.format(Locale.US, "$%.1fk", thousands)
        }
        else -> "$$priceUsd"
    }

    fun markerHueForCar(
        fuelType: String,
        isSelected: Boolean,
        isSellerVerified: Boolean = false
    ): Float {
        if (isSelected) return BitmapDescriptorFactory.HUE_RED
        if (isSellerVerified) return BitmapDescriptorFactory.HUE_AZURE
        return when (fuelType.lowercase()) {
            "electric" -> BitmapDescriptorFactory.HUE_AZURE
            "hybrid", "plug-in hybrid" -> BitmapDescriptorFactory.HUE_GREEN
            "diesel" -> BitmapDescriptorFactory.HUE_VIOLET
            else -> BitmapDescriptorFactory.HUE_ORANGE
        }
    }
}

@Composable
fun NearbyCarsMapView(
    listings: List<ListingWithDistance>,
    locationFilter: LocationFilterState,
    favoriteIds: Set<String>,
    sellerRatingsMap: Map<String, SellerRatingSummary>,
    onToggleFavorite: (CarListing) -> Unit,
    onOpenListing: (String) -> Unit,
    modifier: Modifier = Modifier,
    verifiedSellerIds: Set<String> = emptySet(),
    onRadiusChange: ((Int) -> Unit)? = null,
    onToggleLimitByRadius: ((Boolean) -> Unit)? = null,
    onRecenterToMyLocation: (() -> Unit)? = null,
    onOpenDirections: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val hasCoarseLocationPermission = remember(context, locationFilter.isLiveGps) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    val isMapsKeyConfigured = remember {
        MapViewHelpers.isMapsApiKeyConfigured(BuildConfig.MAPS_API_KEY)
    }

    var selectedListingId by rememberSaveable { mutableStateOf<String?>(null) }
    var cardDismissed by rememberSaveable { mutableStateOf(false) }
    var showRadiusOverlay by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(listings) {
        if (listings.isEmpty()) {
            selectedListingId = null
        } else if (selectedListingId == null || listings.none { it.listing.id == selectedListingId }) {
            selectedListingId = listings.first().listing.id
            cardDismissed = false
        }
    }

    val selectedItem = remember(listings, selectedListingId, cardDismissed) {
        if (cardDismissed) null
        else listings.firstOrNull { it.listing.id == selectedListingId } ?: listings.firstOrNull()
    }

    val initialTarget = remember(
        locationFilter.latitude,
        locationFilter.longitude,
        locationFilter.radiusMiles,
        locationFilter.limitByRadius
    ) {
        MapViewHelpers.computeInitialCameraTarget(listings, locationFilter)
    }
    val initialZoom = remember(locationFilter.radiusMiles, locationFilter.limitByRadius) {
        MapViewHelpers.zoomForRadiusMiles(locationFilter.radiusMiles, locationFilter.limitByRadius)
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialTarget, initialZoom)
    }

    var radarZoomLevel by rememberSaveable { mutableFloatStateOf(initialZoom) }
    var radarFocusLat by rememberSaveable { mutableDoubleStateOf(initialTarget.latitude) }
    var radarFocusLng by rememberSaveable { mutableDoubleStateOf(initialTarget.longitude) }

    val animatedRadarZoom by animateFloatAsState(
        targetValue = radarZoomLevel,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "radar_zoom_spring"
    )
    val animatedLatOffset by animateFloatAsState(
        targetValue = (radarFocusLat - initialTarget.latitude).toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "radar_lat_spring"
    )
    val animatedLngOffset by animateFloatAsState(
        targetValue = (radarFocusLng - initialTarget.longitude).toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "radar_lng_spring"
    )
    val effectiveRadarLat = initialTarget.latitude + animatedLatOffset.toDouble()
    val effectiveRadarLng = initialTarget.longitude + animatedLngOffset.toDouble()

    LaunchedEffect(
        locationFilter.latitude,
        locationFilter.longitude,
        locationFilter.radiusMiles,
        locationFilter.limitByRadius,
        isMapsKeyConfigured
    ) {
        val target = MapViewHelpers.computeInitialCameraTarget(listings, locationFilter)
        val zoom = MapViewHelpers.zoomForRadiusMiles(locationFilter.radiusMiles, locationFilter.limitByRadius)
        radarFocusLat = target.latitude
        radarFocusLng = target.longitude
        radarZoomLevel = zoom
        if (isMapsKeyConfigured) {
            cameraPositionState.animate(
                update = CameraUpdateFactory.newLatLngZoom(target, zoom),
                durationMs = 450
            )
        }
    }

    val quantizedGoogleZoom by remember {
        derivedStateOf { MapClusteringEngine.quantizeZoomBucket(cameraPositionState.position.zoom) }
    }
    val activeClusterZoom = if (isMapsKeyConfigured) {
        quantizedGoogleZoom
    } else {
        MapClusteringEngine.quantizeZoomBucket(animatedRadarZoom)
    }

    val clusterNodes = remember(listings, activeClusterZoom, verifiedSellerIds) {
        MapClusteringEngine.clusterListings(
            items = listings,
            zoomLevel = activeClusterZoom,
            verifiedSellerIds = verifiedSellerIds
        )
    }

    val focusListingOnMap: (ListingWithDistance, LatLng?, Boolean) -> Unit = { item, customCoord, unclusterIfGrouped ->
        selectedListingId = item.listing.id
        cardDismissed = false
        val coord = customCoord ?: LatLng(item.listing.latitude, item.listing.longitude)
        if (isMapsKeyConfigured) {
            coroutineScope.launch {
                val minZoom = if (unclusterIfGrouped) 14.8f else 12.0f
                val targetZoom = maxOf(cameraPositionState.position.zoom, minZoom)
                cameraPositionState.animate(
                    update = CameraUpdateFactory.newLatLngZoom(coord, targetZoom),
                    durationMs = 420
                )
            }
        } else {
            radarFocusLat = coord.latitude
            radarFocusLng = coord.longitude
            if (unclusterIfGrouped) {
                radarZoomLevel = maxOf(radarZoomLevel, 14.8f)
            }
        }
    }

    val onClusterTap: (MapClusterNode.Cluster) -> Unit = { cluster ->
        cardDismissed = true
        if (isMapsKeyConfigured) {
            coroutineScope.launch {
                if (cluster.isCoLocated) {
                    val splitZoom = MapClusteringEngine.computeClusterFocusZoom(
                        cluster = cluster,
                        currentZoom = cameraPositionState.position.zoom
                    )
                    cameraPositionState.animate(
                        update = CameraUpdateFactory.newLatLngZoom(
                            LatLng(cluster.centerLat, cluster.centerLng),
                            splitZoom
                        ),
                        durationMs = 480
                    )
                } else {
                    val boundsBuilder = LatLngBounds.builder()
                    cluster.items.forEach {
                        boundsBuilder.include(LatLng(it.listing.latitude, it.listing.longitude))
                    }
                    cameraPositionState.animate(
                        update = CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 140),
                        durationMs = 480
                    )
                    val minSplitZoom = MapClusteringEngine.computeClusterFocusZoom(
                        cluster = cluster,
                        currentZoom = activeClusterZoom
                    )
                    if (cameraPositionState.position.zoom < minSplitZoom) {
                        cameraPositionState.animate(
                            update = CameraUpdateFactory.zoomTo(minSplitZoom),
                            durationMs = 320
                        )
                    }
                }
            }
        } else {
            radarFocusLat = cluster.centerLat
            radarFocusLng = cluster.centerLng
            radarZoomLevel = MapClusteringEngine.computeClusterFocusZoom(
                cluster = cluster,
                currentZoom = radarZoomLevel
            )
        }
    }

    val onZoomIn: () -> Unit = {
        if (isMapsKeyConfigured) {
            coroutineScope.launch {
                val nextZoom = (cameraPositionState.position.zoom + 1.2f)
                    .coerceIn(MapClusteringEngine.MIN_MAP_ZOOM, MapClusteringEngine.MAX_MAP_ZOOM)
                cameraPositionState.animate(
                    update = CameraUpdateFactory.zoomTo(nextZoom),
                    durationMs = 380
                )
            }
        } else {
            radarZoomLevel = (radarZoomLevel + 1.2f)
                .coerceIn(MapClusteringEngine.MIN_MAP_ZOOM, MapClusteringEngine.MAX_MAP_ZOOM)
        }
    }

    val onZoomOut: () -> Unit = {
        if (isMapsKeyConfigured) {
            coroutineScope.launch {
                val nextZoom = (cameraPositionState.position.zoom - 1.2f)
                    .coerceIn(MapClusteringEngine.MIN_MAP_ZOOM, MapClusteringEngine.MAX_MAP_ZOOM)
                cameraPositionState.animate(
                    update = CameraUpdateFactory.zoomTo(nextZoom),
                    durationMs = 380
                )
            }
        } else {
            radarZoomLevel = (radarZoomLevel - 1.2f)
                .coerceIn(MapClusteringEngine.MIN_MAP_ZOOM, MapClusteringEngine.MAX_MAP_ZOOM)
        }
    }

    val triggerGpsRecenter: () -> Unit = {
        if (onRecenterToMyLocation != null) {
            onRecenterToMyLocation()
        }
        val center = MapViewHelpers.computeInitialCameraTarget(listings, locationFilter)
        val zoom = MapViewHelpers.zoomForRadiusMiles(
            locationFilter.radiusMiles,
            locationFilter.limitByRadius
        )
        radarFocusLat = center.latitude
        radarFocusLng = center.longitude
        radarZoomLevel = zoom
        if (isMapsKeyConfigured) {
            coroutineScope.launch {
                cameraPositionState.animate(
                    update = CameraUpdateFactory.newLatLngZoom(center, zoom),
                    durationMs = 450
                )
            }
        } else if (listings.isNotEmpty()) {
            selectedListingId = listings.first().listing.id
            cardDismissed = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("nearby_cars_map_container")
    ) {
        if (isMapsKeyConfigured) {
            val circleStroke = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            val circleFill = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)

            GoogleMap(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("google_map_view"),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(
                    isMyLocationEnabled = hasCoarseLocationPermission
                ),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    myLocationButtonEnabled = false,
                    compassEnabled = true,
                    mapToolbarEnabled = false
                ),
                onMapClick = {
                    cardDismissed = true
                }
            ) {
                if (locationFilter.limitByRadius) {
                    Circle(
                        center = LatLng(locationFilter.latitude, locationFilter.longitude),
                        radius = locationFilter.radiusMiles * 1609.34,
                        strokeWidth = 3f,
                        strokeColor = circleStroke,
                        fillColor = circleFill
                    )
                }

                clusterNodes.forEach { node ->
                    when (node) {
                        is MapClusterNode.Cluster -> {
                            key(node.id) {
                                val clusterPos = LatLng(node.centerLat, node.centerLng)
                                val markerState = rememberUpdatedMarkerState(position = clusterPos)
                                MarkerComposable(
                                    keys = arrayOf<Any>(
                                        node.id,
                                        node.items.size,
                                        node.minPriceUsd,
                                        node.verifiedCount
                                    ),
                                    state = markerState,
                                    zIndex = 3.5f,
                                    onClick = {
                                        onClusterTap(node)
                                        true
                                    }
                                ) {
                                    VehicleClusterPinBadge(
                                        count = node.items.size,
                                        minPriceUsd = node.minPriceUsd,
                                        verifiedCount = node.verifiedCount
                                    )
                                }
                            }
                        }

                        is MapClusterNode.Single -> {
                            val car = node.item.listing
                            val isSelected = selectedListingId == car.id && !cardDismissed
                            val isVerified = car.sellerVerified || verifiedSellerIds.contains(car.sellerId)
                            val pinStatus = MapViewHelpers.resolvePinStatus(car, isSelected, isVerified)
                            val coord = LatLng(node.latitude, node.longitude)
                            key(car.id) {
                                val markerState = rememberUpdatedMarkerState(position = coord)
                                MarkerComposable(
                                    keys = arrayOf<Any>(
                                        car.id,
                                        isSelected,
                                        isVerified,
                                        car.price,
                                        node.latitude,
                                        node.longitude
                                    ),
                                    state = markerState,
                                    zIndex = when (pinStatus) {
                                        MapPinStatus.SELECTED -> 4f
                                        MapPinStatus.VERIFIED_SELLER -> 3f
                                        MapPinStatus.GREAT_VALUE -> 2f
                                        MapPinStatus.STANDARD -> 1f
                                    },
                                    onClick = {
                                        focusListingOnMap(node.item, coord, false)
                                        true
                                    }
                                ) {
                                    VehiclePricePinBadge(
                                        priceLabel = MapViewHelpers.formatCompactPinPrice(car.price),
                                        status = pinStatus,
                                        isVerified = isVerified
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val radarSpanMiles = MapClusteringEngine.radarSpanMilesForZoom(animatedRadarZoom)
            RadarFallbackCanvas(
                clusterNodes = clusterNodes,
                locationFilter = locationFilter,
                centerLat = effectiveRadarLat,
                centerLng = effectiveRadarLng,
                spanMiles = radarSpanMiles,
                selectedListingId = if (cardDismissed) null else selectedListingId,
                verifiedSellerIds = verifiedSellerIds,
                onSelectCar = { item -> focusListingOnMap(item, null, false) },
                onClusterTap = onClusterTap,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top Overlay Controls (Missing Key Banner + Count Pill + Radius Toggle + Slider + Quick Pin Strip)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!isMapsKeyConfigured) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.96f),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_missing_key_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.map_api_key_missing_banner),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    shadowElevation = 3.dp,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = if (locationFilter.isLiveGps) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${listings.size} ${if (listings.size == 1) "car" else "cars"} · ${locationFilter.cityLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (onRadiusChange != null) {
                        FilledTonalButton(
                            onClick = { showRadiusOverlay = !showRadiusOverlay },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("map_radius_toggle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (locationFilter.limitByRadius) "${locationFilter.radiusMiles} mi" else "All mi",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = triggerGpsRecenter,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("map_recenter_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.map_recenter),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Floating Adjustable Radius Slider Card
            AnimatedVisibility(visible = onRadiusChange != null && showRadiusOverlay) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    tonalElevation = 4.dp,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_radius_slider_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (locationFilter.limitByRadius) {
                                    "${stringResource(R.string.map_radius_label)}: ${locationFilter.radiusMiles} miles"
                                } else {
                                    "${stringResource(R.string.map_radius_label)}: Nationwide"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (onToggleLimitByRadius != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Limit",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Switch(
                                        checked = locationFilter.limitByRadius,
                                        onCheckedChange = onToggleLimitByRadius,
                                        modifier = Modifier.testTag("map_limit_radius_switch")
                                    )
                                }
                            }
                        }
                        if (locationFilter.limitByRadius && onRadiusChange != null) {
                            Slider(
                                value = locationFilter.radiusMiles.toFloat().coerceIn(5f, 100f),
                                onValueChange = { onRadiusChange(it.roundToInt()) },
                                valueRange = 5f..100f,
                                steps = 18,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("map_radius_slider")
                            )
                        }
                        // Color-Coded Pin Status Legend
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PinLegendDot(
                                color = MaterialTheme.colorScheme.tertiary,
                                label = stringResource(R.string.map_verified_seller_pin)
                            )
                            PinLegendDot(
                                color = MaterialTheme.colorScheme.secondary,
                                label = stringResource(R.string.map_great_deal_pin)
                            )
                            PinLegendDot(
                                color = MaterialTheme.colorScheme.primary,
                                label = "Selected"
                            )
                            PinLegendDot(
                                color = MaterialTheme.colorScheme.outline,
                                label = "Cluster"
                            )
                        }
                    }
                }
            }

            if (listings.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listings.forEach { item ->
                        val car = item.listing
                        val isSelected = selectedListingId == car.id && !cardDismissed
                        val isVerified = car.sellerVerified || verifiedSellerIds.contains(car.sellerId)
                        FilterChip(
                            selected = isSelected,
                            onClick = { focusListingOnMap(item, null, true) },
                            leadingIcon = if (isVerified) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = "Verified seller",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else null,
                            label = {
                                Text(
                                    text = "${Formatters.price(car.price)} · ${car.make} ${car.model}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("map_pin_chip_${car.id}")
                        )
                    }
                }
            }
        }

        if (listings.isEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .widthIn(max = 420.dp)
            ) {
                EmptyStateCard(
                    icon = Icons.Rounded.DirectionsCar,
                    title = "No nearby cars on map",
                    subtitle = "Try expanding your distance radius or clearing filters to inspect more markers."
                )
            }
        }

        // Bottom Floating Controls: +/- Zoom Pill + My-Location GPS Recenter FAB + Selected Car Preview Card
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.End
        ) {
            MapZoomControlPill(
                zoomLevel = if (isMapsKeyConfigured) cameraPositionState.position.zoom else animatedRadarZoom,
                onZoomIn = onZoomIn,
                onZoomOut = onZoomOut
            )

            FloatingActionButton(
                onClick = triggerGpsRecenter,
                containerColor = if (locationFilter.isLiveGps) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                },
                contentColor = if (locationFilter.isLiveGps) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.primary
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("map_my_location_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = stringResource(R.string.map_my_location_cd)
                )
            }

            AnimatedVisibility(
                visible = selectedItem != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                selectedItem?.let { item ->
                    val car = item.listing
                    SelectedMapCarPreviewCard(
                        car = car,
                        distanceMiles = item.distanceMiles,
                        isFavorite = favoriteIds.contains(car.id),
                        sellerRating = sellerRatingsMap[car.sellerId],
                        isSellerVerified = car.sellerVerified || verifiedSellerIds.contains(car.sellerId),
                        onToggleFavorite = { onToggleFavorite(car) },
                        onDismiss = { cardDismissed = true },
                        onViewDetails = { onOpenListing(car.id) },
                        onDirections = onOpenDirections?.let { cb -> { cb(car.id) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedMapCarPreviewCard(
    car: CarListing,
    distanceMiles: Double,
    isFavorite: Boolean,
    sellerRating: SellerRatingSummary?,
    isSellerVerified: Boolean = false,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    onViewDetails: () -> Unit,
    onDirections: (() -> Unit)? = null
) {
    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .clickable(onClick = onViewDetails)
            .testTag("map_selected_car_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CarPhoto(
                    imageKey = car.imageKey,
                    photoBase64 = car.photoBase64,
                    contentDescription = "${car.title} thumbnail",
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(12.dp))
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = Formatters.price(car.price),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("map_favorite_button_${car.id}")
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = if (isFavorite) "Remove from favorites" else "Save car",
                                    tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("map_dismiss_preview_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Hide car preview"
                                )
                            }
                        }
                    }

                    Text(
                        text = car.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = buildString {
                            append(Formatters.mileage(car.mileage))
                            append(" · ${car.transmission}")
                            if (car.mpgCombined != null) {
                                val unit = if (car.fuelType.equals("Electric", ignoreCase = true)) "MPGe" else "MPG"
                                append(" · ${car.mpgCombined} $unit")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${car.city} · ${Formatters.distance(distanceMiles)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSellerVerified) {
                            Spacer(Modifier.width(6.dp))
                            SellerVerifiedBadge(compact = true)
                        }
                        if (sellerRating != null && sellerRating.reviewCount > 0) {
                            Spacer(Modifier.width(6.dp))
                            SellerRatingPill(summary = sellerRating)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onDirections != null) {
                    FilledTonalButton(
                        onClick = onDirections,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("map_open_directions_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Directions,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.directions_open_cta),
                            maxLines = 1
                        )
                    }
                }
                Button(
                    onClick = onViewDetails,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("map_open_car_details_button")
                ) {
                    Text(
                        text = stringResource(R.string.map_view_details),
                        maxLines = 1
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun VehiclePricePinBadge(
    priceLabel: String,
    status: MapPinStatus,
    isVerified: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = when (status) {
        MapPinStatus.SELECTED -> MaterialTheme.colorScheme.primary
        MapPinStatus.VERIFIED_SELLER -> MaterialTheme.colorScheme.tertiaryContainer
        MapPinStatus.GREAT_VALUE -> MaterialTheme.colorScheme.secondaryContainer
        MapPinStatus.STANDARD -> MaterialTheme.colorScheme.surface
    }
    val contentColor = when (status) {
        MapPinStatus.SELECTED -> MaterialTheme.colorScheme.onPrimary
        MapPinStatus.VERIFIED_SELLER -> MaterialTheme.colorScheme.onTertiaryContainer
        MapPinStatus.GREAT_VALUE -> MaterialTheme.colorScheme.onSecondaryContainer
        MapPinStatus.STANDARD -> MaterialTheme.colorScheme.onSurface
    }
    val borderColor = when (status) {
        MapPinStatus.SELECTED -> Color.White
        MapPinStatus.VERIFIED_SELLER -> MaterialTheme.colorScheme.tertiary
        MapPinStatus.GREAT_VALUE -> MaterialTheme.colorScheme.secondary
        MapPinStatus.STANDARD -> MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    }

    Surface(
        shape = RoundedCornerShape(50.dp),
        color = bgColor,
        shadowElevation = if (status == MapPinStatus.SELECTED) 6.dp else 3.dp,
        modifier = modifier.border(
            width = if (status == MapPinStatus.SELECTED) 2.dp else 1.2.dp,
            color = borderColor,
            shape = RoundedCornerShape(50.dp)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (isVerified) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = "Verified Seller",
                    tint = if (status == MapPinStatus.SELECTED) Color.White else MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = priceLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PinLegendDot(
    color: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RadarFallbackCanvas(
    clusterNodes: List<MapClusterNode>,
    locationFilter: LocationFilterState,
    centerLat: Double,
    centerLng: Double,
    spanMiles: Double,
    selectedListingId: String?,
    verifiedSellerIds: Set<String>,
    onSelectCar: (ListingWithDistance) -> Unit,
    onClusterTap: (MapClusterNode.Cluster) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val ringColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    val centerColor = if (locationFilter.isLiveGps) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondary
    }

    val infiniteTransition = rememberInfiniteTransition(label = "gps_radar_pulse")
    val pulseRadiusFactor by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 2.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gps_pulse_radius"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gps_pulse_alpha"
    )

    BoxWithConstraints(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .testTag("map_radar_fallback")
    ) {
        val maxSpanMiles = spanMiles.coerceAtLeast(1.5)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxRadius = minOf(size.width, size.height) * 0.38f

            // Subtle coordinate crosshair grid
            drawLine(
                color = gridColor,
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = 1.5f
            )
            drawLine(
                color = gridColor,
                start = Offset(cx, 0f),
                end = Offset(cx, size.height),
                strokeWidth = 1.5f
            )

            // Concentric distance rings
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
            listOf(0.35f, 0.7f, 1.0f).forEach { fraction ->
                drawCircle(
                    color = ringColor,
                    radius = maxRadius * fraction,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.5f, pathEffect = if (fraction < 1f) dashEffect else null)
                )
            }

            // Search center anchor / pulsing live GPS dot relative to zoomed center
            val anchorCosLat = cos(Math.toRadians(centerLat)).coerceAtLeast(0.2)
            val anchorDxMiles = (locationFilter.longitude - centerLng) * 69.0 * anchorCosLat
            val anchorDyMiles = (locationFilter.latitude - centerLat) * 69.0
            val anchorX = cx + (anchorDxMiles / maxSpanMiles).toFloat().coerceIn(-0.92f, 0.92f) * maxRadius
            val anchorY = cy + (-anchorDyMiles / maxSpanMiles).toFloat().coerceIn(-0.92f, 0.92f) * maxRadius

            drawCircle(
                color = centerColor.copy(alpha = pulseAlpha),
                radius = 16f * pulseRadiusFactor,
                center = Offset(anchorX, anchorY)
            )
            drawCircle(
                color = centerColor.copy(alpha = 0.22f),
                radius = 18f,
                center = Offset(anchorX, anchorY)
            )
            drawCircle(
                color = centerColor,
                radius = 8f,
                center = Offset(anchorX, anchorY)
            )
        }

        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        val cx = widthPx / 2f
        val cy = heightPx / 2f
        val plotRadius = minOf(widthPx, heightPx) * 0.36f
        val cosLat = cos(Math.toRadians(centerLat)).coerceAtLeast(0.2)

        clusterNodes.forEach { node ->
            when (node) {
                is MapClusterNode.Cluster -> {
                    key(node.id) {
                        val dLatMiles = (node.centerLat - centerLat) * 69.0
                        val dLngMiles = (node.centerLng - centerLng) * 69.0 * cosLat
                        val normX = (dLngMiles / maxSpanMiles).toFloat().coerceIn(-0.90f, 0.90f)
                        val normY = (-dLatMiles / maxSpanMiles).toFloat().coerceIn(-0.90f, 0.90f)

                        val targetOffset = IntOffset(
                            x = (cx + normX * plotRadius).roundToInt() - 48,
                            y = (cy + normY * plotRadius).roundToInt() - 36
                        )
                        val animatedOffset by animateIntOffsetAsState(
                            targetValue = targetOffset,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "cluster_offset_${node.id}"
                        )
                        val animatedScale by animateFloatAsState(
                            targetValue = 1.0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "cluster_scale_${node.id}"
                        )

                        VehicleClusterPinBadge(
                            count = node.items.size,
                            minPriceUsd = node.minPriceUsd,
                            verifiedCount = node.verifiedCount,
                            modifier = Modifier
                                .offset { animatedOffset }
                                .graphicsLayer(scaleX = animatedScale, scaleY = animatedScale)
                                .clickable { onClusterTap(node) }
                                .testTag("radar_cluster_${node.id}")
                        )
                    }
                }

                is MapClusterNode.Single -> {
                    val car = node.item.listing
                    key(car.id) {
                        val dLatMiles = (node.latitude - centerLat) * 69.0
                        val dLngMiles = (node.longitude - centerLng) * 69.0 * cosLat
                        val normX = (dLngMiles / maxSpanMiles).toFloat().coerceIn(-0.92f, 0.92f)
                        val normY = (-dLatMiles / maxSpanMiles).toFloat().coerceIn(-0.92f, 0.92f)

                        val targetOffset = IntOffset(
                            x = (cx + normX * plotRadius).roundToInt() - 38,
                            y = (cy + normY * plotRadius).roundToInt() - 18
                        )
                        val animatedOffset by animateIntOffsetAsState(
                            targetValue = targetOffset,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "pin_offset_${car.id}"
                        )

                        val isSelected = selectedListingId == car.id
                        val animatedScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.12f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "pin_scale_${car.id}"
                        )

                        val isVerified = car.sellerVerified || verifiedSellerIds.contains(car.sellerId)
                        val pinStatus = MapViewHelpers.resolvePinStatus(car, isSelected, isVerified)

                        VehiclePricePinBadge(
                            priceLabel = MapViewHelpers.formatCompactPinPrice(car.price),
                            status = pinStatus,
                            isVerified = isVerified,
                            modifier = Modifier
                                .offset { animatedOffset }
                                .graphicsLayer(scaleX = animatedScale, scaleY = animatedScale)
                                .clickable { onSelectCar(node.item) }
                                .testTag("radar_marker_${car.id}")
                        )
                    }
                }
            }
        }
    }
}
