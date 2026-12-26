package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CarListing
import com.example.data.remote.CarsXeHistoryApi
import com.example.data.remote.HistoryEventRecord
import com.example.data.remote.LemonCheckStatus
import com.example.data.remote.NhtsaRecallApi
import com.example.data.remote.NhtsaRecallRecord
import com.example.data.remote.NhtsaRecallResponse
import com.example.data.remote.VehicleHistoryReport
import com.example.data.remote.VehicleHistoryService
import com.example.data.remote.computeLemonCheckSummary
import com.example.data.remote.formatReportFreshness
import com.example.data.repository.VehicleHistoryCacheStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VehicleHistoryCacheAndLemonCheckTest {

    private lateinit var context: Context
    private lateinit var cacheStore: VehicleHistoryCacheStore
    private var simulatedTime: Long = 1_700_000_000_000L

    private class FakeNhtsaRecallApi : NhtsaRecallApi {
        var callCount = 0
        var shouldFail = false
        var recallsToReturn: List<NhtsaRecallRecord> = emptyList()

        override suspend fun getRecallsByVehicle(
            make: String,
            model: String,
            modelYear: String
        ): NhtsaRecallResponse {
            callCount++
            if (shouldFail) throw RuntimeException("NHTSA network failure")
            return NhtsaRecallResponse(count = recallsToReturn.size, resultsLower = recallsToReturn)
        }
    }

    private class FakeCarsXeHistoryApi : CarsXeHistoryApi {
        var callCount = 0
        var shouldFail = false
        var payloadToReturn: Map<String, Any?> = mapOf(
            "success" to true,
            "historyInformation" to emptyList<Any>()
        )

        override suspend fun getVehicleHistory(vin: String, apiKey: String): Map<String, Any?> {
            callCount++
            if (shouldFail) throw RuntimeException("CarsXE network failure")
            return payloadToReturn
        }
    }

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        cacheStore = VehicleHistoryCacheStore(
            context = context,
            ioDispatcher = Dispatchers.Unconfined,
            clock = { simulatedTime }
        )
        cacheStore.clear()
    }

    private fun createTestListing(
        id: String = "car_123",
        vin: String? = "1HGCR2F83HA123456",
        make: String = "Honda",
        model: String = "Accord",
        year: Long = 2017
    ): CarListing {
        return CarListing(
            id = id,
            title = "$year $make $model",
            price = 14500,
            year = year,
            mileage = 65000,
            city = "Seattle, WA",
            sellerId = "seller_abc",
            sellerName = "Alice Seller",
            make = make,
            model = model,
            vin = vin
        )
    }

    @Test
    fun repeatFetchWithin7DaysCallsCarsXeOnlyOnceAndReturnsFromCache() = runBlocking {
        val recallApi = FakeNhtsaRecallApi()
        val carsXeApi = FakeCarsXeHistoryApi()
        val service = VehicleHistoryService(
            recallApi = recallApi,
            carsXeApi = carsXeApi,
            carsXeApiKeyProvider = { "VALID_CARSXE_TEST_KEY" },
            cacheStore = cacheStore,
            clock = { simulatedTime }
        )

        val listing = createTestListing()

        // 1st fetch: Cache miss -> calls CarsXE and NHTSA
        val result1 = service.fetchReport(listing)
        assertTrue(result1.isSuccess)
        val report1 = result1.getOrThrow()
        assertEquals(1, carsXeApi.callCount)
        assertEquals(1, recallApi.callCount)
        assertFalse(report1.fromCache)
        assertTrue(report1.carsXeSucceeded)

        // Advance 2 days (within 7-day TTL)
        simulatedTime += 2L * 24 * 60 * 60 * 1000

        // 2nd fetch: Cache hit -> 0 API calls, returns fromCache = true
        val result2 = service.fetchReport(listing)
        assertTrue(result2.isSuccess)
        val report2 = result2.getOrThrow()
        assertEquals(1, carsXeApi.callCount) // Did not increment!
        assertEquals(1, recallApi.callCount) // Did not increment!
        assertTrue(report2.fromCache)
        assertEquals(report1.fetchedAtEpochMs, report2.fetchedAtEpochMs)
    }

    @Test
    fun expiredCacheTriggersFreshFetch() = runBlocking {
        val recallApi = FakeNhtsaRecallApi()
        val carsXeApi = FakeCarsXeHistoryApi()
        val service = VehicleHistoryService(
            recallApi = recallApi,
            carsXeApi = carsXeApi,
            carsXeApiKeyProvider = { "VALID_CARSXE_TEST_KEY" },
            cacheStore = cacheStore,
            clock = { simulatedTime }
        )

        val listing = createTestListing()

        // 1st fetch
        service.fetchReport(listing)
        assertEquals(1, carsXeApi.callCount)

        // Advance 8 days (past 7-day TTL)
        simulatedTime += 8L * 24 * 60 * 60 * 1000

        // 2nd fetch: Expired -> triggers fresh lookup
        val result = service.fetchReport(listing)
        assertTrue(result.isSuccess)
        val report = result.getOrThrow()
        assertEquals(2, carsXeApi.callCount)
        assertFalse(report.fromCache)
        assertEquals(simulatedTime, report.fetchedAtEpochMs)
    }

    @Test
    fun forceRefreshBypassesCache() = runBlocking {
        val recallApi = FakeNhtsaRecallApi()
        val carsXeApi = FakeCarsXeHistoryApi()
        val service = VehicleHistoryService(
            recallApi = recallApi,
            carsXeApi = carsXeApi,
            carsXeApiKeyProvider = { "VALID_CARSXE_TEST_KEY" },
            cacheStore = cacheStore,
            clock = { simulatedTime }
        )

        val listing = createTestListing()

        // 1st fetch
        service.fetchReport(listing)
        assertEquals(1, carsXeApi.callCount)

        // Advance 1 hour
        simulatedTime += 3600_000L

        // 2nd fetch with forceRefresh = true
        val result = service.fetchReport(listing, forceRefresh = true)
        assertTrue(result.isSuccess)
        val report = result.getOrThrow()
        assertEquals(2, carsXeApi.callCount)
        assertFalse(report.fromCache)
        assertEquals(simulatedTime, report.fetchedAtEpochMs)
    }

    @Test
    fun failedCarsXeLookupIsNotCachedAndDoesNotOverwriteValidCache() = runBlocking {
        val recallApi = FakeNhtsaRecallApi()
        val carsXeApi = FakeCarsXeHistoryApi()
        val service = VehicleHistoryService(
            recallApi = recallApi,
            carsXeApi = carsXeApi,
            carsXeApiKeyProvider = { "VALID_CARSXE_TEST_KEY" },
            cacheStore = cacheStore,
            clock = { simulatedTime }
        )

        val listing = createTestListing(vin = "2HGCR2F83HA654321")

        // 1. Initial lookup fails
        carsXeApi.shouldFail = true
        val failResult = service.fetchReport(listing)
        assertTrue(failResult.isSuccess)
        assertFalse(failResult.getOrThrow().carsXeSucceeded)

        // Verify nothing was saved to cache
        assertNull(cacheStore.get("2HGCR2F83HA654321"))

        // 2. Successful lookup
        carsXeApi.shouldFail = false
        val successResult = service.fetchReport(listing)
        assertTrue(successResult.isSuccess)
        assertTrue(successResult.getOrThrow().carsXeSucceeded)

        // Verify cached
        val cached = cacheStore.get("2HGCR2F83HA654321")
        assertNotNull(cached)
        assertTrue(cached!!.carsXeSucceeded)

        // 3. Force refresh that fails CarsXE should NOT overwrite valid cache
        carsXeApi.shouldFail = true
        val forcedFailResult = service.fetchReport(listing, forceRefresh = true)
        assertTrue(forcedFailResult.isSuccess)
        assertFalse(forcedFailResult.getOrThrow().carsXeSucceeded)

        // Verify prior valid cached entry remains untouched
        val stillCached = cacheStore.get("2HGCR2F83HA654321")
        assertNotNull(stillCached)
        assertTrue(stillCached!!.carsXeSucceeded)
    }

    @Test
    fun computeLemonCheckSummaryStatusAccuracy() {
        val baseReport = VehicleHistoryReport(
            listingId = "car_1",
            vin = "1HGCR2F83HA123456",
            vehicleLabel = "2017 Honda Accord",
            recalls = emptyList(),
            recallStatusMessage = "0 open recalls",
            recallFetchSucceeded = true,
            commercialApiConfigured = true,
            commercialEvents = emptyList(),
            commercialStatusMessage = "Verified",
            carfaxPurchaseUrl = "https://carfax.com",
            autoCheckPurchaseUrl = "https://autocheck.com",
            fromCache = false,
            fetchedAtEpochMs = 1_700_000_000_000L,
            carsXeSucceeded = true
        )

        // 1. CLEAN: Valid VIN, CarsXE configured & succeeded, NHTSA succeeded with 0 recalls, 0 flagged events
        val cleanSummary = computeLemonCheckSummary(baseReport)
        assertEquals(LemonCheckStatus.CLEAN, cleanSummary.status)
        assertEquals("Clean History", cleanSummary.badgeLabel)

        // 2. FLAGGED: Salvage, Rebuilt, Flood, Lemon, Total Loss, Frame Damage, Odometer Rollback, Fire
        val flaggedTitles = listOf(
            "Salvage Certificate Issued",
            "State Rebuilt Inspection Passed",
            "Flood Damage Declared",
            "Lemon Law Buyback Record",
            "Total Loss Insurance Event",
            "Vehicle Fire Damage Reported",
            "Odometer Rollback Warning",
            "Structural Frame Damage"
        )
        for (flag in flaggedTitles) {
            val flaggedReport = baseReport.copy(
                commercialEvents = listOf(HistoryEventRecord(title = flag, detail = "Historical event"))
            )
            val summary = computeLemonCheckSummary(flaggedReport)
            assertEquals("Flag for '$flag' must yield FLAGGED status", LemonCheckStatus.FLAGGED, summary.status)
            assertEquals("Flagged Issue", summary.badgeLabel)
        }

        // 3. OPEN_RECALLS: No flagged events, but open recall campaigns
        val recallReport = baseReport.copy(
            recalls = listOf(
                NhtsaRecallRecord(campaignNumber = "21V999", component = "Airbag", summary = "Inflator defect")
            )
        )
        val recallSummary = computeLemonCheckSummary(recallReport)
        assertEquals(LemonCheckStatus.OPEN_RECALLS, recallSummary.status)
        assertEquals("1 Open Recall", recallSummary.badgeLabel)

        // 4. NEEDS_VIN: VIN is null or blank
        val noVinReport = baseReport.copy(vin = null)
        val noVinSummary = computeLemonCheckSummary(noVinReport)
        assertEquals(LemonCheckStatus.NEEDS_VIN, noVinSummary.status)
        assertEquals("VIN Required", noVinSummary.badgeLabel)

        // 5. PARTIAL:
        // (a) CarsXE unconfigured
        val unconfiguredReport = baseReport.copy(commercialApiConfigured = false, carsXeSucceeded = false)
        val unconfiguredSummary = computeLemonCheckSummary(unconfiguredReport)
        assertEquals(LemonCheckStatus.PARTIAL, unconfiguredSummary.status)
        assertEquals("Partial Check", unconfiguredSummary.badgeLabel)

        // (b) CarsXE lookup failed
        val failedCarsXeReport = baseReport.copy(carsXeSucceeded = false)
        val failedCarsXeSummary = computeLemonCheckSummary(failedCarsXeReport)
        assertEquals(LemonCheckStatus.PARTIAL, failedCarsXeSummary.status)

        // (c) NHTSA recall service failed
        val failedNhtsaReport = baseReport.copy(recallFetchSucceeded = false)
        val failedNhtsaSummary = computeLemonCheckSummary(failedNhtsaReport)
        assertEquals(LemonCheckStatus.PARTIAL, failedNhtsaSummary.status)
    }

    @Test
    fun formatReportFreshnessOutputsAccurateRelativeTime() {
        val reportJustNow = VehicleHistoryReport(
            listingId = "c1",
            vin = "1HGCR2F83HA123456",
            vehicleLabel = "Car",
            recalls = emptyList(),
            recallStatusMessage = "",
            recallFetchSucceeded = true,
            commercialApiConfigured = true,
            commercialEvents = emptyList(),
            commercialStatusMessage = "",
            carfaxPurchaseUrl = "",
            autoCheckPurchaseUrl = "",
            fromCache = false,
            fetchedAtEpochMs = simulatedTime
        )
        assertEquals("Checked just now", formatReportFreshness(reportJustNow, now = simulatedTime + 10_000L))

        val cached10MinAgo = reportJustNow.copy(fromCache = true)
        assertEquals("Cached · Updated 10 min ago", formatReportFreshness(cached10MinAgo, now = simulatedTime + 10 * 60 * 1000L))

        val fresh2HoursAgo = reportJustNow.copy(fromCache = false)
        assertEquals("Checked 2 hrs ago", formatReportFreshness(fresh2HoursAgo, now = simulatedTime + 2 * 3600 * 1000L))
    }
}
