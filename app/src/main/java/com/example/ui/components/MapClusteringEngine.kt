package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.viewmodel.ListingWithDistance
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

sealed interface MapClusterNode {
    data class Single(
        val item: ListingWithDistance,
        val latitude: Double,
        val longitude: Double,
        val isSpreadPin: Boolean = false
    ) : MapClusterNode

    data class Cluster(
        val id: String,
        val items: List<ListingWithDistance>,
        val centerLat: Double,
        val centerLng: Double,
        val minPriceUsd: Long,
        val verifiedCount: Int,
        val minLat: Double,
        val maxLat: Double,
        val minLng: Double,
        val maxLng: Double
    ) : MapClusterNode {
        val isCoLocated: Boolean
            get() = (maxLat - minLat) < 0.0009 && (maxLng - minLng) < 0.0009
    }
}

object MapClusteringEngine {

    const val STREET_UNCLUSTER_ZOOM = 14.5f
    const val MIN_MAP_ZOOM = 6.0f
    const val MAX_MAP_ZOOM = 16.5f
    private const val CO_LOCATED_DEG = 0.0009

    fun quantizeZoomBucket(zoomLevel: Float): Float =
        ((zoomLevel.coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM) * 4f).roundToInt()) / 4f

    fun clusterThresholdDegrees(zoomLevel: Float): Double {
        val clampedZoom = zoomLevel.coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM)
        return (0.35 / 2.0.pow((clampedZoom - 9.0f).toDouble())).coerceIn(0.0025, 1.5)
    }

    fun radarSpanMilesForZoom(zoomLevel: Float): Double {
        val clampedZoom = zoomLevel.coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM)
        return (25.0 * 2.0.pow((11.0f - clampedZoom).toDouble())).coerceIn(1.5, 450.0)
    }

    fun computeClusterFocusZoom(
        cluster: MapClusterNode.Cluster,
        currentZoom: Float
    ): Float {
        if (cluster.isCoLocated) {
            return maxOf(15.2f, currentZoom + 1.2f).coerceAtMost(MAX_MAP_ZOOM)
        }
        val spanLat = (cluster.maxLat - cluster.minLat).coerceAtLeast(0.001)
        val cosLat = cos(Math.toRadians(cluster.centerLat)).coerceAtLeast(0.25)
        val spanLng = ((cluster.maxLng - cluster.minLng) * cosLat).coerceAtLeast(0.001)
        val maxSpan = maxOf(spanLat, spanLng)
        val zoomFromSpan = (9.6 - ln(maxSpan / 0.35) / ln(2.0)).toFloat() + 0.8f
        return maxOf(currentZoom + 1.8f, zoomFromSpan).coerceIn(MIN_MAP_ZOOM, 15.8f)
    }

    fun clusterListings(
        items: List<ListingWithDistance>,
        zoomLevel: Float,
        verifiedSellerIds: Set<String> = emptySet()
    ): List<MapClusterNode> {
        if (items.isEmpty()) return emptyList()

        val sorted = items.sortedBy { it.listing.id }

        if (zoomLevel >= STREET_UNCLUSTER_ZOOM) {
            return expandCoLocatedListings(sorted)
        }

        val threshold = clusterThresholdDegrees(zoomLevel)
        val visited = BooleanArray(sorted.size)
        val result = mutableListOf<MapClusterNode>()

        for (i in sorted.indices) {
            if (visited[i]) continue
            visited[i] = true

            val seed = sorted[i]
            val seedLat = seed.listing.latitude
            val seedLng = seed.listing.longitude
            val cosLat = cos(Math.toRadians(seedLat)).coerceAtLeast(0.25)

            val group = mutableListOf(seed)
            for (j in (i + 1) until sorted.size) {
                if (visited[j]) continue
                val candidate = sorted[j]
                val dLat = candidate.listing.latitude - seedLat
                val dLng = (candidate.listing.longitude - seedLng) * cosLat
                if (hypot(dLat, dLng) <= threshold) {
                    visited[j] = true
                    group.add(candidate)
                }
            }

            if (group.size == 1) {
                result.add(
                    MapClusterNode.Single(
                        item = seed,
                        latitude = seedLat,
                        longitude = seedLng,
                        isSpreadPin = false
                    )
                )
            } else {
                val minLat = group.minOf { it.listing.latitude }
                val maxLat = group.maxOf { it.listing.latitude }
                val minLng = group.minOf { it.listing.longitude }
                val maxLng = group.maxOf { it.listing.longitude }
                val centerLat = group.map { it.listing.latitude }.average()
                val centerLng = group.map { it.listing.longitude }.average()
                val minPriceUsd = group.minOf { it.listing.price }
                val verifiedCount = group.count {
                    it.listing.sellerVerified || verifiedSellerIds.contains(it.listing.sellerId)
                }
                val clusterId = "cluster_${group.joinToString("_") { it.listing.id }}"
                result.add(
                    MapClusterNode.Cluster(
                        id = clusterId,
                        items = group,
                        centerLat = centerLat,
                        centerLng = centerLng,
                        minPriceUsd = minPriceUsd,
                        verifiedCount = verifiedCount,
                        minLat = minLat,
                        maxLat = maxLat,
                        minLng = minLng,
                        maxLng = maxLng
                    )
                )
            }
        }

        return result
    }

    private fun expandCoLocatedListings(sorted: List<ListingWithDistance>): List<MapClusterNode> {
        val visited = BooleanArray(sorted.size)
        val result = mutableListOf<MapClusterNode>()

        for (i in sorted.indices) {
            if (visited[i]) continue
            visited[i] = true

            val seed = sorted[i]
            val seedLat = seed.listing.latitude
            val seedLng = seed.listing.longitude
            val cosLat = cos(Math.toRadians(seedLat)).coerceAtLeast(0.25)

            val coLocated = mutableListOf(seed)
            for (j in (i + 1) until sorted.size) {
                if (visited[j]) continue
                val candidate = sorted[j]
                val dLat = candidate.listing.latitude - seedLat
                val dLng = (candidate.listing.longitude - seedLng) * cosLat
                if (hypot(dLat, dLng) <= CO_LOCATED_DEG) {
                    visited[j] = true
                    coLocated.add(candidate)
                }
            }

            if (coLocated.size == 1) {
                result.add(
                    MapClusterNode.Single(
                        item = seed,
                        latitude = seedLat,
                        longitude = seedLng,
                        isSpreadPin = false
                    )
                )
            } else {
                val avgLat = coLocated.map { it.listing.latitude }.average()
                val avgLng = coLocated.map { it.listing.longitude }.average()
                val ringCosLat = cos(Math.toRadians(avgLat)).coerceAtLeast(0.25)
                val fanRadiusDeg = 0.0018
                coLocated.forEachIndexed { index, item ->
                    val angle = (2.0 * PI * index) / coLocated.size
                    val spreadLat = avgLat + sin(angle) * fanRadiusDeg
                    val spreadLng = avgLng + (cos(angle) * fanRadiusDeg) / ringCosLat
                    result.add(
                        MapClusterNode.Single(
                            item = item,
                            latitude = spreadLat,
                            longitude = spreadLng,
                            isSpreadPin = true
                        )
                    )
                }
            }
        }

        return result
    }
}

@Composable
fun VehicleClusterPinBadge(
    count: Int,
    minPriceUsd: Long,
    verifiedCount: Int,
    modifier: Modifier = Modifier
) {
    val compactPrice = MapViewHelpers.formatCompactPinPrice(minPriceUsd)
    val clusterDescription = stringResource(R.string.map_cluster_cd, count, compactPrice)
    val hasVerified = verifiedCount > 0
    val circleContainer = if (hasVerified) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.primary
    }
    val circleContent = if (hasVerified) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    val ringColor = if (hasVerified) {
        MaterialTheme.colorScheme.tertiary
    } else {
        Color.White
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy((-6).dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics { contentDescription = clusterDescription }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(circleContainer)
                .border(width = 2.5.dp, color = ringColor, shape = CircleShape)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = circleContent,
                    maxLines = 1
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(50.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            modifier = Modifier.border(
                width = 1.dp,
                color = ringColor.copy(alpha = 0.85f),
                shape = RoundedCornerShape(50.dp)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (hasVerified) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(11.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.map_cluster_from_price, compactPrice),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun MapZoomControlPill(
    zoomLevel: Float,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canZoomIn = zoomLevel < MapClusteringEngine.MAX_MAP_ZOOM - 0.1f
    val canZoomOut = zoomLevel > MapClusteringEngine.MIN_MAP_ZOOM + 0.1f

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        modifier = modifier
            .width(48.dp)
            .testTag("map_zoom_control_pill")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IconButton(
                onClick = onZoomIn,
                enabled = canZoomIn,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("map_zoom_in_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.map_zoom_in_cd),
                    tint = if (canZoomIn) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                    }
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Text(
                text = "${zoomLevel.roundToInt()}x",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            IconButton(
                onClick = onZoomOut,
                enabled = canZoomOut,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("map_zoom_out_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.map_zoom_out_cd),
                    tint = if (canZoomOut) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                    }
                )
            }
        }
    }
}
