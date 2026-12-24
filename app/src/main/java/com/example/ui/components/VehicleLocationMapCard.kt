package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.data.model.CarListing
import com.example.data.model.LocationFilterState
import com.example.data.model.SellerRatingSummary
import com.example.ui.viewmodel.ListingWithDistance
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState

@Composable
fun VehicleLocationMapCard(
    car: CarListing,
    distanceMiles: Double,
    isSellerVerified: Boolean,
    onExpandMap: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDirections: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isMapsKeyConfigured = remember {
        MapViewHelpers.isMapsApiKeyConfigured(BuildConfig.MAPS_API_KEY)
    }
    val hasCoarseLocation = remember(context) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    val carLatLng = remember(car.latitude, car.longitude) {
        LatLng(car.latitude, car.longitude)
    }
    val cameraPositionState = rememberCameraPositionState(key = car.id) {
        position = CameraPosition.fromLatLngZoom(carLatLng, 12.8f)
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("detail_location_map_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.detail_location_map_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = car.city,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = Formatters.distance(distanceMiles),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onExpandMap)
                    .testTag("detail_location_map_preview")
            ) {
                if (isMapsKeyConfigured) {
                    val circleStroke = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                    val circleFill = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState,
                        properties = MapProperties(isMyLocationEnabled = hasCoarseLocation),
                        uiSettings = MapUiSettings(
                            zoomControlsEnabled = false,
                            myLocationButtonEnabled = false,
                            scrollGesturesEnabled = false,
                            zoomGesturesEnabled = false,
                            mapToolbarEnabled = false
                        ),
                        onMapClick = { onExpandMap() }
                    ) {
                        Circle(
                            center = carLatLng,
                            radius = 3218.69, // 2-mile safe meetup zone
                            strokeWidth = 3f,
                            strokeColor = circleStroke,
                            fillColor = circleFill
                        )
                        val markerState = rememberUpdatedMarkerState(position = carLatLng)
                        MarkerComposable(
                            keys = arrayOf<Any>(car.id, isSellerVerified, car.price),
                            state = markerState,
                            onClick = {
                                onExpandMap()
                                true
                            }
                        ) {
                            VehiclePricePinBadge(
                                priceLabel = MapViewHelpers.formatCompactPinPrice(car.price),
                                status = if (isSellerVerified) MapPinStatus.VERIFIED_SELLER else MapPinStatus.SELECTED,
                                isVerified = isSellerVerified
                            )
                        }
                    }
                } else {
                    SingleVehicleRadarPreview(
                        car = car,
                        distanceMiles = distanceMiles,
                        isSellerVerified = isSellerVerified,
                        onClick = onExpandMap,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Neighborhood safe meetup badge overlay
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isSellerVerified) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = "2-mi Safe Meetup Zone · ${car.city}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.detail_location_map_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onExpandMap,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("detail_expand_map_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.detail_expand_map_cta),
                        maxLines = 1
                    )
                }
                if (onOpenDirections != null) {
                    Button(
                        onClick = onOpenDirections,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("detail_directions_button")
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
            }
        }
    }
}

@Composable
private fun SingleVehicleRadarPreview(
    car: CarListing,
    distanceMiles: Double,
    isSellerVerified: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val ringColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    val fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)

    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .clickable(onClick = onClick)
            .testTag("detail_location_radar_preview")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = minOf(size.width, size.height) * 0.34f
            drawLine(gridColor, Offset(0f, cy), Offset(size.width, cy), strokeWidth = 1.5f)
            drawLine(gridColor, Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 1.5f)
            drawCircle(color = fillColor, radius = radius, center = Offset(cx, cy))
            drawCircle(
                color = ringColor,
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f))
            )
            drawCircle(
                color = ringColor.copy(alpha = 0.25f),
                radius = radius * 1.45f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.5f)
            )
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            VehiclePricePinBadge(
                priceLabel = MapViewHelpers.formatCompactPinPrice(car.price),
                status = if (isSellerVerified) MapPinStatus.VERIFIED_SELLER else MapPinStatus.SELECTED,
                isVerified = isSellerVerified
            )
            Text(
                text = Formatters.distance(distanceMiles),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpandedVehicleMapDialog(
    car: CarListing,
    nearbyListings: List<ListingWithDistance>,
    locationFilter: LocationFilterState,
    favoriteIds: Set<String>,
    sellerRatingsMap: Map<String, SellerRatingSummary>,
    verifiedSellerIds: Set<String>,
    onToggleFavorite: (CarListing) -> Unit,
    onOpenListing: (String) -> Unit,
    onRadiusChange: (Int) -> Unit,
    onToggleLimitByRadius: (Boolean) -> Unit,
    onRecenterToMyLocation: () -> Unit,
    onDismiss: () -> Unit,
    onOpenDirections: (() -> Unit)? = null
) {
    val focusedLocationFilter = remember(car.latitude, car.longitude, car.city, locationFilter) {
        if (locationFilter.isLiveGps) {
            locationFilter
        } else {
            locationFilter.copy(
                latitude = car.latitude,
                longitude = car.longitude,
                cityLabel = car.city
            )
        }
    }

    val mapListings = remember(car, nearbyListings) {
        if (nearbyListings.any { it.listing.id == car.id }) {
            val currentItem = nearbyListings.first { it.listing.id == car.id }
            listOf(currentItem) + nearbyListings.filter { it.listing.id != car.id }
        } else {
            listOf(ListingWithDistance(car, 0.0)) + nearbyListings
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = car.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1
                            )
                            Text(
                                text = "${car.city} · Live Interactive Map",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_expanded_map_button")
                        ) {
                            Icon(imageVector = Icons.Rounded.Close, contentDescription = "Close map")
                        }
                    },
                    actions = {
                        if (onOpenDirections != null) {
                            IconButton(
                                onClick = {
                                    onDismiss()
                                    onOpenDirections()
                                },
                                modifier = Modifier.testTag("expanded_map_directions_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Directions,
                                    contentDescription = stringResource(R.string.directions_detail_cta),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = onRecenterToMyLocation,
                            modifier = Modifier.testTag("expanded_map_gps_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = stringResource(R.string.map_my_location_cd)
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            NearbyCarsMapView(
                listings = mapListings,
                locationFilter = focusedLocationFilter,
                favoriteIds = favoriteIds,
                sellerRatingsMap = sellerRatingsMap,
                verifiedSellerIds = verifiedSellerIds,
                onToggleFavorite = onToggleFavorite,
                onOpenListing = { selectedId ->
                    onDismiss()
                    if (selectedId != car.id) {
                        onOpenListing(selectedId)
                    }
                },
                onRadiusChange = onRadiusChange,
                onToggleLimitByRadius = onToggleLimitByRadius,
                onRecenterToMyLocation = onRecenterToMyLocation,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        }
    }
}
