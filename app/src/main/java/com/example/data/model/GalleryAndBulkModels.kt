package com.example.data.model

import androidx.annotation.Keep
import com.example.data.remote.VinValidator
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToLong

enum class GuidedPhotoSlotType(
    val slotKey: String,
    val label: String,
    val shortLabel: String,
    val hint: String,
    val sortOrder: Int
) {
    COVER_FRONT(
        slotKey = "COVER_FRONT",
        label = "Front 3/4 Cover",
        shortLabel = "Front Cover",
        hint = "Well-lit exterior hero angle",
        sortOrder = 0
    ),
    REAR_SIDE(
        slotKey = "REAR_SIDE",
        label = "Rear & Side",
        shortLabel = "Rear/Side",
        hint = "Opposite profile & tail lights",
        sortOrder = 1
    ),
    INTERIOR_CABIN(
        slotKey = "INTERIOR_CABIN",
        label = "Interior Cabin",
        shortLabel = "Interior",
        hint = "Seats, console & trim",
        sortOrder = 2
    ),
    ODOMETER_DASH(
        slotKey = "ODOMETER_DASH",
        label = "Odometer & Dash",
        shortLabel = "Odometer",
        hint = "Powered cluster & mileage",
        sortOrder = 3
    ),
    VIN_ENGINE(
        slotKey = "VIN_ENGINE",
        label = "Engine / VIN Plate",
        shortLabel = "Engine/VIN",
        hint = "Under-hood or door VIN sticker",
        sortOrder = 4
    ),
    EXTRA_1(
        slotKey = "EXTRA_1",
        label = "Extra Detail",
        shortLabel = "Extra",
        hint = "Tires, trunk or service folder",
        sortOrder = 5
    );

    companion object {
        val ALL_ORDERED: List<GuidedPhotoSlotType> = entries.sortedBy { it.sortOrder }

        fun fromKey(raw: String?): GuidedPhotoSlotType? =
            entries.firstOrNull { it.slotKey.equals(raw, ignoreCase = true) }
    }
}

@Keep
@IgnoreExtraProperties
data class ListingPhotoSlot(
    @DocumentId val id: String = "",
    val slotId: String = "",
    val listingId: String = "",
    val sellerId: String = "",
    val slotKey: String = GuidedPhotoSlotType.COVER_FRONT.slotKey,
    val slotLabel: String = GuidedPhotoSlotType.COVER_FRONT.label,
    val sortOrder: Int = 0,
    val photoBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class EditableGallerySlot(
    val slotType: GuidedPhotoSlotType,
    val photoBase64: String? = null
)

data class GalleryDisplayItem(
    val slotType: GuidedPhotoSlotType,
    val label: String,
    val photoBase64: String
)

object GuidedPhotoSlotEngine {
    const val MAX_SLOTS = 6

    fun initialEditableSlots(
        coverPhotoBase64: String? = null,
        existingSubcollectionSlots: List<ListingPhotoSlot> = emptyList()
    ): List<EditableGallerySlot> {
        val byKey = existingSubcollectionSlots
            .filter { it.photoBase64.isNotBlank() }
            .associateBy { it.slotKey }

        return GuidedPhotoSlotType.ALL_ORDERED.map { type ->
            val subPhoto = byKey[type.slotKey]?.photoBase64?.takeIf { it.isNotBlank() }
            val resolvedPhoto = when {
                subPhoto != null -> subPhoto
                type == GuidedPhotoSlotType.COVER_FRONT && !coverPhotoBase64.isNullOrBlank() -> coverPhotoBase64
                else -> null
            }
            EditableGallerySlot(slotType = type, photoBase64 = resolvedPhoto)
        }
    }

    fun updateSlotPhoto(
        slots: List<EditableGallerySlot>,
        targetType: GuidedPhotoSlotType,
        newPhotoBase64: String?
    ): List<EditableGallerySlot> {
        val normalized = normalizeSlots(slots)
        return normalized.map { slot ->
            if (slot.slotType == targetType) slot.copy(photoBase64 = newPhotoBase64) else slot
        }
    }

    fun promoteSlotToCover(
        slots: List<EditableGallerySlot>,
        targetType: GuidedPhotoSlotType
    ): List<EditableGallerySlot> {
        val normalized = normalizeSlots(slots)
        if (targetType == GuidedPhotoSlotType.COVER_FRONT) return normalized
        val coverSlot = normalized.firstOrNull { it.slotType == GuidedPhotoSlotType.COVER_FRONT }
        val targetSlot = normalized.firstOrNull { it.slotType == targetType }
        val targetPhoto = targetSlot?.photoBase64 ?: return normalized
        val oldCoverPhoto = coverSlot?.photoBase64
        return normalized.map { slot ->
            when (slot.slotType) {
                GuidedPhotoSlotType.COVER_FRONT -> slot.copy(photoBase64 = targetPhoto)
                targetType -> slot.copy(photoBase64 = oldCoverPhoto)
                else -> slot
            }
        }
    }

    fun normalizeSlots(slots: List<EditableGallerySlot>): List<EditableGallerySlot> {
        val map = slots.associateBy { it.slotType }
        return GuidedPhotoSlotType.ALL_ORDERED.map { type ->
            map[type] ?: EditableGallerySlot(slotType = type, photoBase64 = null)
        }
    }

    fun populatedSlots(slots: List<EditableGallerySlot>): List<EditableGallerySlot> =
        normalizeSlots(slots).filter { !it.photoBase64.isNullOrBlank() }

    fun effectiveCoverPhotoBase64(
        slots: List<EditableGallerySlot>,
        fallbackCoverBase64: String? = null
    ): String? {
        val populated = populatedSlots(slots)
        return populated.firstOrNull { it.slotType == GuidedPhotoSlotType.COVER_FRONT }?.photoBase64
            ?: populated.firstOrNull()?.photoBase64
            ?: fallbackCoverBase64?.takeIf { it.isNotBlank() }
    }

    fun buildDisplayGallery(
        listing: CarListing,
        fetchedSlots: List<ListingPhotoSlot>
    ): List<GalleryDisplayItem> {
        val sortedFetched = fetchedSlots
            .filter { it.photoBase64.isNotBlank() }
            .sortedBy { it.sortOrder }

        val items = mutableListOf<GalleryDisplayItem>()
        if (sortedFetched.isNotEmpty()) {
            val hasCoverSlot = sortedFetched.any { it.slotKey == GuidedPhotoSlotType.COVER_FRONT.slotKey }
            if (!hasCoverSlot && !listing.photoBase64.isNullOrBlank()) {
                items.add(
                    GalleryDisplayItem(
                        slotType = GuidedPhotoSlotType.COVER_FRONT,
                        label = GuidedPhotoSlotType.COVER_FRONT.label,
                        photoBase64 = listing.photoBase64
                    )
                )
            }
            sortedFetched.forEach { slot ->
                val resolvedType = GuidedPhotoSlotType.fromKey(slot.slotKey) ?: GuidedPhotoSlotType.EXTRA_1
                items.add(
                    GalleryDisplayItem(
                        slotType = resolvedType,
                        label = slot.slotLabel.ifBlank { resolvedType.label },
                        photoBase64 = slot.photoBase64
                    )
                )
            }
        } else if (!listing.photoBase64.isNullOrBlank()) {
            items.add(
                GalleryDisplayItem(
                    slotType = GuidedPhotoSlotType.COVER_FRONT,
                    label = GuidedPhotoSlotType.COVER_FRONT.label,
                    photoBase64 = listing.photoBase64
                )
            )
        }
        return items.take(MAX_SLOTS)
    }
}

enum class BulkPriceAdjustmentMode(val label: String) {
    PERCENT_DECREASE("% Off"),
    PERCENT_INCREASE("% Markup"),
    FIXED_DECREASE("-$ Flat"),
    FIXED_INCREASE("+$ Flat")
}

data class BulkVehicleDraftRow(
    val rowNumber: Int,
    val make: String,
    val model: String,
    val year: Long,
    val price: Long,
    val mileage: Long,
    val condition: String = "Good",
    val bodyType: String = "Sedan",
    val fuelType: String = "Gasoline",
    val transmission: String = "Automatic",
    val drivetrain: String = "FWD",
    val mpgCombined: Long? = null,
    val vin: String? = null,
    val city: String = "San Francisco, CA",
    val description: String = "",
    val applyDealerWarranty: Boolean = true,
    val validationError: String? = null
) {
    val isValid: Boolean get() = validationError == null

    fun builtTitle(): String = "$year $make $model".trim().take(100)

    fun defaultImageKey(): String = when (bodyType.lowercase()) {
        "suv", "truck" -> "suv"
        "coupe" -> "coupe"
        "hatchback" -> "hatchback"
        else -> "sedan"
    }
}

data class BulkParseResult(
    val rows: List<BulkVehicleDraftRow>,
    val validCount: Int,
    val errorCount: Int
)

object BulkInventoryEngine {
    const val MAX_BATCH_IMPORT_ROWS = 25

    val SAMPLE_CSV_TEMPLATE = """
        Year,Make,Model,Price,Mileage,Condition,BodyType,FuelType,Transmission,Drivetrain,MPG,VIN
        2022,Toyota,Camry SE,22900,34200,Excellent,Sedan,Hybrid,Automatic,FWD,51,
        2021,Honda,CR-V EX,24600,41800,Good,SUV,Gasoline,Automatic,AWD,29,
        2023,Hyundai,Ioniq 5 SEL,31400,19500,Excellent,EV,Electric,Automatic,AWD,114,
    """.trimIndent()

    fun parseBulkCsv(
        rawText: String,
        defaultCity: String,
        defaultDealerName: String? = null
    ): BulkParseResult {
        val lines = rawText
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(MAX_BATCH_IMPORT_ROWS + 1)
            .toList()

        if (lines.isEmpty()) {
            return BulkParseResult(emptyList(), 0, 0)
        }

        val parsedRows = mutableListOf<BulkVehicleDraftRow>()
        lines.forEachIndexed { idx, line ->
            val delimiter = if (line.contains('\t')) '\t' else ','
            val cols = splitDelimitedLine(line, delimiter)
            if (idx == 0 && looksLikeHeaderRow(cols)) {
                return@forEachIndexed
            }

            val rowNum = parsedRows.size + 1
            val yearRaw = cols.getOrNull(0).orEmpty().filter(Char::isDigit)
            val makeRaw = cols.getOrNull(1).orEmpty().trim()
            val modelRaw = cols.getOrNull(2).orEmpty().trim()
            val priceRaw = cols.getOrNull(3).orEmpty().replace("$", "").replace(",", "").trim()
            val mileageRaw = cols.getOrNull(4).orEmpty().replace(",", "").replace("mi", "", ignoreCase = true).trim()
            val condRaw = normalizeCondition(cols.getOrNull(5))
            val bodyRaw = normalizeBodyType(cols.getOrNull(6))
            val fuelRaw = normalizeFuelType(cols.getOrNull(7), bodyRaw)
            val transRaw = normalizeTransmission(cols.getOrNull(8))
            val driveRaw = normalizeDrivetrain(cols.getOrNull(9))
            val mpgRaw = cols.getOrNull(10).orEmpty().filter(Char::isDigit).toLongOrNull()?.takeIf { it in 1L..300L }
            val vinRaw = cols.getOrNull(11)?.trim()?.takeIf { it.isNotEmpty() }?.let { VinValidator.sanitizeInput(it) }

            val year = yearRaw.toLongOrNull()
            val price = priceRaw.toLongOrNull()
            val mileage = mileageRaw.toLongOrNull()

            val errors = mutableListOf<String>()
            if (year == null || year !in 1950L..2030L) errors.add("Year (1950–2030)")
            if (makeRaw.isBlank()) errors.add("Make")
            if (modelRaw.isBlank()) errors.add("Model")
            if (price == null || price !in 100L..10_000_000L) errors.add("Price ($100+)")
            if (mileage == null || mileage !in 0L..2_000_000L) errors.add("Mileage")
            if (vinRaw != null && !VinValidator.isValid(vinRaw)) errors.add("Invalid 17-char VIN")

            val dealerTag = defaultDealerName?.takeIf { it.isNotBlank() }?.let { " at $it" }.orEmpty()
            val autoDesc = buildString {
                append("${year ?: 2022} $makeRaw $modelRaw ($condRaw condition) available$dealerTag. ")
                append("$fuelRaw powertrain, $transRaw transmission")
                if (mpgRaw != null) append(", ~$mpgRaw MPG/MPGe")
                append(". Schedule a showroom test drive or inspect service history in-app.")
            }.take(1000)

            parsedRows.add(
                BulkVehicleDraftRow(
                    rowNumber = rowNum,
                    make = makeRaw.take(40),
                    model = modelRaw.take(40),
                    year = year ?: 2022L,
                    price = price ?: 0L,
                    mileage = mileage ?: 0L,
                    condition = condRaw,
                    bodyType = bodyRaw,
                    fuelType = fuelRaw,
                    transmission = transRaw,
                    drivetrain = driveRaw,
                    mpgCombined = mpgRaw,
                    vin = vinRaw?.takeIf { VinValidator.isValid(it) },
                    city = defaultCity.ifBlank { "San Francisco, CA" },
                    description = autoDesc,
                    validationError = if (errors.isEmpty()) null else "Check: ${errors.joinToString(", ")}"
                )
            )
        }

        val valid = parsedRows.count { it.isValid }
        return BulkParseResult(
            rows = parsedRows,
            validCount = valid,
            errorCount = parsedRows.size - valid
        )
    }

    fun computeAdjustedPrice(
        currentPrice: Long,
        mode: BulkPriceAdjustmentMode,
        rawValue: Long
    ): Long {
        val safeVal = rawValue.coerceAtLeast(0L)
        val raw = when (mode) {
            BulkPriceAdjustmentMode.PERCENT_DECREASE -> {
                val pct = safeVal.coerceAtMost(90L)
                (currentPrice * (100.0 - pct) / 100.0).roundToLong()
            }
            BulkPriceAdjustmentMode.PERCENT_INCREASE -> {
                val pct = safeVal.coerceAtMost(300L)
                (currentPrice * (100.0 + pct) / 100.0).roundToLong()
            }
            BulkPriceAdjustmentMode.FIXED_DECREASE -> currentPrice - safeVal
            BulkPriceAdjustmentMode.FIXED_INCREASE -> currentPrice + safeVal
        }
        return raw.coerceIn(100L, 10_000_000L)
    }

    private fun looksLikeHeaderRow(cols: List<String>): Boolean {
        val first = cols.firstOrNull().orEmpty().lowercase()
        val second = cols.getOrNull(1).orEmpty().lowercase()
        return first.contains("year") || second.contains("make")
    }

    private fun splitDelimitedLine(line: String, delimiter: Char): List<String> {
        if (delimiter == '\t') return line.split('\t').map { it.trim() }
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == delimiter && !inQuotes -> {
                    result.add(sb.toString().trim())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
        }
        result.add(sb.toString().trim())
        return result
    }

    private fun normalizeCondition(raw: String?): String {
        val v = raw.orEmpty().trim().lowercase()
        return when {
            v.startsWith("exc") -> "Excellent"
            v.startsWith("fair") -> "Fair"
            else -> "Good"
        }
    }

    private fun normalizeBodyType(raw: String?): String {
        val v = raw.orEmpty().trim().lowercase()
        return when {
            v.contains("suv") || v.contains("cross") -> "SUV"
            v.contains("truck") || v.contains("pick") -> "Truck"
            v.contains("coupe") -> "Coupe"
            v.contains("hatch") -> "Hatchback"
            v == "ev" || v.contains("elec") -> "EV"
            else -> "Sedan"
        }
    }

    private fun normalizeFuelType(raw: String?, bodyType: String): String {
        val v = raw.orEmpty().trim().lowercase()
        return when {
            v.contains("hyb") || v.contains("phev") -> "Hybrid"
            v.contains("elec") || v == "ev" || (v.isEmpty() && bodyType == "EV") -> "Electric"
            v.contains("dies") -> "Diesel"
            else -> "Gasoline"
        }
    }

    private fun normalizeTransmission(raw: String?): String {
        val v = raw.orEmpty().trim().lowercase()
        return if (v.startsWith("man") || v == "mt") "Manual" else "Automatic"
    }

    private fun normalizeDrivetrain(raw: String?): String {
        val v = raw.orEmpty().trim().uppercase()
        return if (v in MarketplaceConstants.DRIVETRAINS) v else "FWD"
    }
}
