package com.example.data.model

import com.example.location.GeoUtils

data class SavedSearchMatchSummary(
    val savedSearch: SavedSearch,
    val matchingListingIds: List<String>,
    val sampleListingTitle: String
) {
    val matchCount: Int get() = matchingListingIds.size
}

object SavedSearchMatchEngine {

    fun findMatches(
        savedSearches: List<SavedSearch>,
        listings: List<CarListing>
    ): List<SavedSearchMatchSummary> {
        if (savedSearches.isEmpty() || listings.isEmpty()) return emptyList()
        val activeListings = listings.filter { it.status.equals("active", ignoreCase = true) }
        if (activeListings.isEmpty()) return emptyList()

        return savedSearches
            .filter { it.alertsEnabled }
            .mapNotNull { search ->
                val matches = activeListings.filter { car -> matchesSavedSearch(search, car) }
                if (matches.isEmpty()) {
                    null
                } else {
                    SavedSearchMatchSummary(
                        savedSearch = search,
                        matchingListingIds = matches.map { it.id },
                        sampleListingTitle = matches.first().title
                    )
                }
            }
            .sortedByDescending { it.matchCount }
    }

    fun uniqueMatchCount(summaries: List<SavedSearchMatchSummary>): Int =
        summaries.flatMap { it.matchingListingIds }.toSet().size

    fun matchesSavedSearch(search: SavedSearch, car: CarListing): Boolean {
        if (!search.bodyType.equals("All", ignoreCase = true) && search.bodyType.isNotBlank()) {
            val isEvAlias = search.bodyType.equals("EV", ignoreCase = true) &&
                car.fuelType.equals("Electric", ignoreCase = true)
            if (!isEvAlias && !car.bodyType.equals(search.bodyType, ignoreCase = true)) {
                return false
            }
        }
        val minPrice = search.minPrice ?: 0L
        if (car.price < minPrice || car.price > search.maxPrice) return false

        val maxMileage = search.maxMileage
        if (maxMileage != null && maxMileage in 1L..199_999L && car.mileage > maxMileage) {
            return false
        }
        val trans = search.transmission
        if (!trans.isNullOrBlank() && !trans.equals("All", ignoreCase = true) &&
            !car.transmission.equals(trans, ignoreCase = true)
        ) {
            return false
        }
        val fuel = search.fuelType
        if (!fuel.isNullOrBlank() && !fuel.equals("All", ignoreCase = true) &&
            !car.fuelType.equals(fuel, ignoreCase = true)
        ) {
            return false
        }
        val drivetrain = search.drivetrain
        if (!drivetrain.isNullOrBlank() && !drivetrain.equals("All", ignoreCase = true) &&
            car.drivetrain?.equals(drivetrain, ignoreCase = true) != true
        ) {
            return false
        }
        val minMpg = search.minMpg ?: 0L
        if (minMpg > 0L) {
            val effectiveMpg = car.mpgCombined
                ?: if (car.fuelType.equals("Electric", ignoreCase = true)) 110L else null
            if (effectiveMpg == null || effectiveMpg < minMpg) return false
        }
        if (search.radiusMiles in 1L..249L) {
            val dist = GeoUtils.distanceMiles(
                search.centerLat,
                search.centerLng,
                car.latitude,
                car.longitude
            )
            if (dist > search.radiusMiles.toDouble()) return false
        }
        val keyword = search.keyword.trim()
        if (keyword.isNotEmpty()) {
            val haystack = listOfNotNull(
                car.title,
                car.make,
                car.model,
                car.year.toString(),
                car.city,
                car.bodyType,
                car.fuelType,
                car.transmission,
                car.description
            ).joinToString(" ").lowercase()
            val terms = keyword.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (terms.any { !haystack.contains(it) }) return false
        }
        return true
    }
}
