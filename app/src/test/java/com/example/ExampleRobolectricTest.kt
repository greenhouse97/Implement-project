package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.BackupProtectionDraft
import com.example.data.model.BackupProtectionEngine
import com.example.data.model.CarListing
import com.example.data.model.CarSortOption
import com.example.data.model.Conversation
import com.example.data.model.DeliveryMethod
import com.example.data.model.FinancingMode
import com.example.data.model.FirstTimeTitleComplianceEngine
import com.example.data.model.FirestorePage
import com.example.data.model.GigAgreementDraft
import com.example.data.model.GigIntendedUse
import com.example.data.model.GigLeaseApplication
import com.example.data.model.GigLeaseApplicationStatus
import com.example.data.model.GigLeaseEngine
import com.example.data.model.GigLeaseFilterChip
import com.example.data.model.GigLeasePaymentLog
import com.example.data.model.GigLeasePickupPaymentEngine
import com.example.data.model.GigLeasePlanType
import com.example.data.model.GigLeaseTimelineTone
import com.example.data.model.GigLeaseTrackingEngine
import com.example.data.model.GigPlatformOption
import com.example.data.model.OutStateImportComplianceEngine
import com.example.data.model.TransferType
import com.example.data.model.GigAgreementMode
import com.example.data.model.GigPaymentCadence
import com.example.data.model.GigPlatformType
import com.example.data.model.GigWorkEngine
import com.example.data.model.InsuranceSummaryDocumentCodec
import com.example.data.model.JurisdictionRegistrationEngine
import com.example.data.model.LoanComparisonCalculator
import com.example.data.model.LoanComparisonOffer
import com.example.data.model.LoanLeaseCalculator
import com.example.data.model.LocationFilterState
import com.example.data.model.MarketplaceConstants
import com.example.data.model.PaymentCadence
import com.example.data.model.PaymentScheduleCalculator
import com.example.data.model.AuctionAttendee
import com.example.data.model.AuctionFormatters
import com.example.data.model.AuctionProxyBid
import com.example.data.model.AuctionProxyEngine
import com.example.data.model.AuctionStatus
import com.example.data.model.AuctionType
import com.example.data.model.VehicleAuction
import com.example.data.model.VehicleBid
import com.example.data.repository.AuctionRepository
import com.example.data.model.ProtectionGrade
import com.example.data.model.RegistrationPrepDraft
import com.example.data.model.SaleConfirmationHelpers
import com.example.data.model.SavedSearch
import com.example.data.model.SecondaryTitleHolder
import com.example.data.model.SecondaryTitleVestingMode
import com.example.data.model.ClosingKnowledgeQuizEngine
import com.example.data.model.ClosingPaymentMethod
import com.example.data.model.ClosingRoom
import com.example.data.model.ClosingRoomStatus
import com.example.data.model.ClosingWizardProgressCalculator
import com.example.data.model.CoSignerApprovalHelper
import com.example.data.model.CoSignerApprovalRecord
import com.example.data.model.CoSignerRole
import com.example.data.model.ElectronicApprovalStatus
import com.example.data.model.NotaryExecutionMode
import com.example.data.model.NotaryWitnessRecord
import com.example.data.model.OdometerBrandStatus
import com.example.data.model.SellerTitlePrep
import com.example.data.model.StateRuleComparisonEngine
import com.example.data.model.StatutoryTitlingCatalog
import com.example.ui.components.StateBillOfSalePdfExporter
import com.example.data.model.TitleComplianceTier
import com.example.data.model.TitleDeadlineEngine
import com.example.data.model.TitleDeadlineItem
import com.example.data.model.TitleDeadlineType
import com.example.data.model.TitleReadinessStatus
import com.example.data.model.TitleSecurityMode
import com.example.data.model.TitleServiceType
import com.example.data.model.TransitCoverageTier
import com.example.data.model.TransitDuration
import com.example.data.model.TransitInsurancePass
import com.example.data.model.TransitInsuranceQuoteCalculator
import com.example.data.model.TrueCostAssumptions
import com.example.data.model.TrueCostCalculator
import com.example.data.model.ClosingDocumentVault
import com.example.data.model.VerificationDocStatus
import com.example.data.model.VerificationDocType
import com.example.data.model.VerificationDocumentAttachment
import com.example.data.model.VerificationParty
import com.example.data.model.VehicleSaleConfirmation
import com.example.data.model.VideoCallHelpers
import com.example.data.model.VideoCallSession
import com.example.data.model.VideoCallStatus
import com.example.data.remote.NhtsaVinApi
import com.example.data.remote.NhtsaVinApiResponse
import com.example.data.remote.NhtsaVinResultItem
import com.example.data.remote.SellerVerificationService
import com.example.data.remote.VinLookupService
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import com.example.data.remote.VinValidator
import com.example.data.repository.TransitInsuranceRepository
import com.example.notifications.LocalNotificationHelper
import com.example.ui.components.BackupProtectionPdfExporter
import com.example.ui.components.DmvPreparationPacketPdfExporter
import com.example.ui.components.GigProposalPdfExporter
import com.example.ui.components.ImageCompressUtils
import com.example.ui.components.InsurancePdfExporter
import com.example.ui.components.LoanLeasePdfExporter
import com.example.ui.components.MapClusterNode
import com.example.ui.components.MapClusteringEngine
import com.example.ui.components.MapPinStatus
import com.example.ui.components.MapViewHelpers
import com.example.ui.components.PriceTrendsCalculator
import com.example.ui.components.PrintableTransitPassPdfExporter
import com.example.ui.components.ProfileHubHelpers
import com.example.ui.components.ClosingAuditTrailPdfExporter
import com.example.ui.components.UnifiedClosingBinderPdfExporter
import com.example.data.model.InstallmentPromissoryNoteEngine
import com.example.data.model.PromissoryMilestone
import com.example.data.model.PromissoryNoteDocument
import com.example.data.model.PromissoryPartySignature
import com.example.data.model.PromissorySchedule
import com.example.ui.components.PromissoryNotePdfExporter
import com.example.ui.screens.ListingInquiryHelper
import com.example.ui.viewmodel.ExploreFilterState
import com.example.ui.viewmodel.ListingWithDistance
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.matchesExploreFilters
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Local Lemon Car", appName)
  }

  @Test
  fun `camera photo target creates FileProvider content uri`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val (file, uri) = ImageCompressUtils.createCameraPhotoTarget(context)
    try {
      assertEquals("content", uri.scheme)
      assertEquals("${context.packageName}.fileprovider", uri.authority)
      assertTrue(file.exists())
    } finally {
      file.delete()
    }
  }

  @Test
  fun `vin validator sanitizes and enforces 17 char format`() {
    assertEquals("1HGCV1F34LA012345", VinValidator.sanitizeInput("1hg-cv1f34 ioq la01234599"))
    assertTrue(VinValidator.isValid("KM8KRDAF5PU123456"))
    assertFalse(VinValidator.isValid("KM8KRDAF5PU12345"))
    assertFalse(VinValidator.isValid("KM8KRDAF5PU12345O"))
  }

  @Test
  fun `vin lookup service decodes year make model and specs`() = runBlocking {
    val fakeApi = object : NhtsaVinApi {
      override suspend fun decodeVin(vin: String, format: String): NhtsaVinApiResponse {
        return NhtsaVinApiResponse(
          count = 1,
          results = listOf(
            NhtsaVinResultItem(
              make = "HONDA",
              model = "Civic",
              modelYear = "2022",
              bodyClass = "Sedan/Saloon",
              fuelTypePrimary = "Gasoline",
              transmissionStyle = "Continuously Variable Transmission (CVT)",
              driveType = "FWD/Front-Wheel Drive"
            )
          )
        )
      }
    }
    val service = VinLookupService(api = fakeApi)
    val result = service.decodeVin("1hgcv1f34la012345")
    assertTrue(result.isSuccess)
    val decoded = result.getOrThrow()
    assertEquals("1HGCV1F34LA012345", decoded.vin)
    assertEquals("2022", decoded.year)
    assertEquals("Honda", decoded.make)
    assertEquals("Civic", decoded.model)
    assertEquals("Sedan", decoded.suggestedBodyType)
    assertEquals("Gasoline", decoded.suggestedFuelType)
    assertEquals("Automatic", decoded.suggestedTransmission)
    assertEquals("FWD", decoded.suggestedDrivetrain)
    assertEquals("AWD", VinLookupService.mapDrivetrain("All-Wheel Drive"))
    assertEquals("4WD", VinLookupService.mapDrivetrain("4WD/4-Wheel Drive/4x4"))
    assertEquals("RWD", VinLookupService.mapDrivetrain("RWD/Rear-Wheel Drive"))
  }

  @Test
  fun `payment schedule calculator computes weekly biweekly and monthly zero deposit plans`() {
    val weekly = PaymentScheduleCalculator.calculate(
      price = 26000L,
      downPaymentPercent = 0,
      termMonths = 12,
      cadence = PaymentCadence.WEEKLY,
      includeAprEstimate = false
    )
    assertEquals(0L, weekly.depositAmount)
    assertEquals(52, weekly.totalPeriods)
    assertEquals(500L, weekly.perPeriodAmount)

    val biweekly = PaymentScheduleCalculator.calculate(
      price = 26000L,
      downPaymentPercent = 0,
      termMonths = 12,
      cadence = PaymentCadence.BIWEEKLY,
      includeAprEstimate = false
    )
    assertEquals(26, biweekly.totalPeriods)
    assertEquals(1000L, biweekly.perPeriodAmount)

    val monthly = PaymentScheduleCalculator.calculate(
      price = 24000L,
      downPaymentPercent = 0,
      termMonths = 24,
      cadence = PaymentCadence.MONTHLY,
      includeAprEstimate = false
    )
    assertEquals(24, monthly.totalPeriods)
    assertEquals(1000L, monthly.perPeriodAmount)

    val monthlyWithApr = PaymentScheduleCalculator.calculate(
      price = 24000L,
      downPaymentPercent = 10,
      termMonths = 24,
      cadence = PaymentCadence.MONTHLY,
      includeAprEstimate = true
    )
    assertEquals(2400L, monthlyWithApr.depositAmount)
    assertTrue(monthlyWithApr.perPeriodAmount > 900L)
  }

  @Test
  fun `explore filters match transmission fuel type and color accurately`() {
    val manualHybridBlue = CarListing(
      id = "car_1",
      title = "2023 Honda CR-V",
      make = "Honda",
      model = "CR-V",
      bodyType = "SUV",
      fuelType = "Hybrid",
      transmission = "Manual",
      color = "Blue",
      price = 29000L,
      city = "San Francisco, CA"
    )
    val loc = LocationFilterState(limitByRadius = false)

    val matching = ExploreFilterState(
      transmission = "Manual",
      fuelType = "Hybrid",
      color = "Blue"
    )
    assertEquals(3, matching.activeAdvancedFilterCount())
    assertTrue(matchesExploreFilters(manualHybridBlue, 5.0, loc, matching))

    assertFalse(
      matchesExploreFilters(
        manualHybridBlue,
        5.0,
        loc,
        matching.copy(transmission = "Automatic")
      )
    )
    assertFalse(
      matchesExploreFilters(
        manualHybridBlue,
        5.0,
        loc,
        matching.copy(fuelType = "Gasoline")
      )
    )
    assertFalse(
      matchesExploreFilters(
        manualHybridBlue,
        5.0,
        loc,
        matching.copy(color = "Red")
      )
    )
  }

  @Test
  fun `explore keyword matches separate terms year vin and description`() {
    val car = CarListing(
      id = "searchable_car",
      title = "Clean commuter sedan",
      make = "Honda",
      model = "Civic",
      year = 2023L,
      vin = "1HGCV1F34LA012345",
      description = "Well maintained with low miles",
      city = "Austin, TX"
    )
    val loc = LocationFilterState(limitByRadius = false)

    assertTrue(
      matchesExploreFilters(
        car,
        5.0,
        loc,
        ExploreFilterState(keyword = "2023 Honda")
      )
    )
    assertTrue(
      matchesExploreFilters(
        car,
        5.0,
        loc,
        ExploreFilterState(keyword = "LA012345 Civic")
      )
    )
    assertFalse(
      matchesExploreFilters(
        car,
        5.0,
        loc,
        ExploreFilterState(keyword = "Toyota 2023")
      )
    )
  }

  @Test
  fun `true cost estimate combines financing operating costs and local fees`() {
    val car = CarListing(
      id = "true_cost_car",
      price = 12_000L,
      fuelType = "Gasoline",
      mpgCombined = 30L,
      city = "San Francisco, CA"
    )
    val assumptions = TrueCostAssumptions(
      downPaymentPercent = 0,
      interestRatePercent = 0.0,
      loanTermMonths = 12,
      annualMiles = 12_000L,
      gasPricePerGallonUsd = 3.0,
      monthlyInsuranceUsd = 150L,
      monthlyMaintenanceUsd = 100L
    )

    val estimate = TrueCostCalculator.estimate(car, assumptions)

    assertEquals(1_000L, estimate.monthlyLoanPaymentUsd)
    assertEquals(100L, estimate.monthlyFuelOrEnergyUsd)
    assertEquals(1_350L, estimate.monthlyOwnershipCostUsd)
    assertTrue(estimate.localTitleAndRegistrationFeesUsd!! > 0L)
    assertEquals(
      16_200L + estimate.localTitleAndRegistrationFeesUsd!!,
      estimate.firstYearCostUsd
    )
  }

  @Test
  fun `true cost estimate uses MPGe and leaves unsupported costs unavailable`() {
    val electricCar = CarListing(
      id = "electric_true_cost_car",
      price = 20_000L,
      fuelType = "Electric",
      mpgCombined = 100L,
      city = "Somewhere, ZZ"
    )
    val assumptions = TrueCostAssumptions(
      downPaymentPercent = 0,
      interestRatePercent = 0.0,
      loanTermMonths = 12,
      annualMiles = 12_000L,
      electricityPricePerKwhUsd = 0.10,
      monthlyInsuranceUsd = 0L,
      monthlyMaintenanceUsd = 0L
    )

    val estimate = TrueCostCalculator.estimate(electricCar, assumptions)

    assertEquals(34L, estimate.monthlyFuelOrEnergyUsd)
    assertNotNull(estimate.monthlyOwnershipCostUsd)
    assertNull(estimate.localTitleAndRegistrationFeesUsd)
    assertNull(estimate.firstYearCostUsd)

    val missingEfficiency = TrueCostCalculator.estimate(
      electricCar.copy(mpgCombined = null),
      assumptions
    )
    assertNull(missingEfficiency.monthlyFuelOrEnergyUsd)
    assertNull(missingEfficiency.monthlyOwnershipCostUsd)
  }

  @Test
  fun `city presets include North Texas and Louisiana cities`() {
    val labels = MarketplaceConstants.CITY_PRESETS.map { it.label }
    assertTrue("Richardson, TX" in labels)
    assertTrue("Plano, TX" in labels)
    assertTrue("Dallas, TX" in labels)
    assertTrue("Denton, TX" in labels)
    assertTrue("Marksville, LA" in labels)
  }

  @Test
  fun `live support history normalizes alternating user and model turns`() {
    val msgs = listOf(
      com.example.data.model.SupportMessage(id = "1", role = "support", text = "Welcome"),
      com.example.data.model.SupportMessage(id = "2", role = "user", text = "How do I decode a VIN?"),
      com.example.data.model.SupportMessage(id = "3", role = "user", text = "Second user turn"),
      com.example.data.model.SupportMessage(id = "4", role = "support", text = "Enter 17 chars and tap Lookup."),
      com.example.data.model.SupportMessage(id = "5", role = "user", text = "Dangling user message")
    )
    val normalized = com.example.ui.viewmodel.LiveSupportViewModel.normalizeSupportHistory(msgs)
    assertEquals(2, normalized.size)
    assertEquals("user", normalized[0].role)
    assertEquals("model", normalized[1].role)
  }

  @Test
  fun `vehicle history service fetches NHTSA recalls, parses CarsXE events, and builds CARFAX and AutoCheck links`() = runBlocking {
    val fakeRecallApi = object : com.example.data.remote.NhtsaRecallApi {
      override suspend fun getRecallsByVehicle(
        make: String,
        model: String,
        modelYear: String
      ): com.example.data.remote.NhtsaRecallResponse {
        return com.example.data.remote.NhtsaRecallResponse(
          count = 1,
          resultsLower = listOf(
            com.example.data.remote.NhtsaRecallRecord(
              campaignNumber = "23V001000",
              component = "AIR BAGS",
              summary = "Sample recall summary",
              consequence = "Sample consequence",
              remedy = "Dealer replacement"
            )
          )
        )
      }
    }
    val fakeCarsXeApi = object : com.example.data.remote.CarsXeHistoryApi {
      override suspend fun getVehicleHistory(vin: String, apiKey: String): Map<String, Any?> {
        return mapOf(
          "success" to true,
          "historyInformation" to listOf(
            mapOf(
              "TitleIssuingAuthorityName" to "TX DMV",
              "TitleIssueDate" to "2023-05-12",
              "VehicleOdometerReadingMeasure" to "24100",
              "VehicleOdometerReadingUnitCode" to "mi",
              "VehicleTitleBrandName" to "Clean Title"
            )
          )
        )
      }
    }

    val service = com.example.data.remote.VehicleHistoryService(
      recallApi = fakeRecallApi,
      carsXeApi = fakeCarsXeApi,
      carsXeApiKeyProvider = { "test-key-configured" }
    )
    val listing = CarListing(
      id = "car_tx_1",
      title = "2022 Honda Civic",
      make = "Honda",
      model = "Civic",
      year = 2022L,
      vin = "1hgcv1f34la012345"
    )

    val report = service.fetchReport(listing).getOrThrow()
    assertEquals("1HGCV1F34LA012345", report.vin)
    assertEquals(1, report.recalls.size)
    assertEquals("23V001000", report.recalls.first().campaignNumber)
    assertTrue(report.commercialApiConfigured)
    assertEquals(1, report.commercialEvents.size)
    assertEquals("Clean Title", report.commercialEvents.first().title)
    assertTrue(report.carfaxPurchaseUrl.contains("1HGCV1F34LA012345"))
    assertTrue(report.autoCheckPurchaseUrl.contains("1HGCV1F34LA012345"))
  }

  @Test
  fun `explore filters match mileage drivetrain fuel efficiency and price range accurately`() {
    val hybridAwd = CarListing(
      id = "car_awd",
      title = "2023 Toyota RAV4 Hybrid",
      make = "Toyota",
      model = "RAV4",
      bodyType = "SUV",
      fuelType = "Hybrid",
      transmission = "Automatic",
      drivetrain = "AWD",
      mpgCombined = 40L,
      mileage = 24000L,
      price = 31500L,
      city = "Marksville, LA"
    )
    val evCar = CarListing(
      id = "car_ev",
      title = "2023 Tesla Model 3",
      make = "Tesla",
      model = "Model 3",
      bodyType = "Sedan",
      fuelType = "Electric",
      transmission = "Automatic",
      drivetrain = "RWD",
      mpgCombined = null,
      mileage = 18000L,
      price = 33000L,
      city = "Marksville, LA"
    )
    val loc = LocationFilterState(limitByRadius = false)

    val matchingFilter = ExploreFilterState(
      drivetrain = "AWD",
      maxMileage = 30000L,
      minMpg = 35,
      minPrice = 25000L,
      maxPrice = 35000L
    )
    assertEquals(5, matchingFilter.activeAdvancedFilterCount())
    assertTrue(matchesExploreFilters(hybridAwd, 4.0, loc, matchingFilter))

    assertFalse(matchesExploreFilters(hybridAwd, 4.0, loc, matchingFilter.copy(drivetrain = "FWD")))
    assertFalse(matchesExploreFilters(hybridAwd, 4.0, loc, matchingFilter.copy(maxMileage = 20000L)))
    assertFalse(matchesExploreFilters(hybridAwd, 4.0, loc, matchingFilter.copy(minMpg = 45)))
    assertFalse(matchesExploreFilters(hybridAwd, 4.0, loc, matchingFilter.copy(minPrice = 32000L)))
    assertFalse(matchesExploreFilters(hybridAwd, 4.0, loc, matchingFilter.copy(maxPrice = 30000L)))

    // Electric vehicles without explicit mpgCombined default to 110 MPGe for efficiency filters
    assertTrue(matchesExploreFilters(evCar, 4.0, loc, ExploreFilterState(minMpg = 90)))
    assertTrue(matchesExploreFilters(evCar, 4.0, loc, ExploreFilterState(drivetrain = "RWD", maxMileage = 25000L)))
  }

  @Test
  fun `saved search matcher validates radius make model price mileage transmission drivetrain and mpg`() {
    val marksvilleLat = 31.1277
    val marksvilleLng = -92.0662
    val matchingCar = CarListing(
      id = "car_la_1",
      title = "2022 Honda Accord Hybrid",
      make = "Honda",
      model = "Accord",
      year = 2022L,
      price = 25900L,
      mileage = 28500L,
      bodyType = "Sedan",
      fuelType = "Hybrid",
      transmission = "Automatic",
      drivetrain = "FWD",
      mpgCombined = 47L,
      city = "Marksville, LA",
      latitude = marksvilleLat,
      longitude = marksvilleLng
    )
    val search = SavedSearch(
      id = "search_1",
      label = "Marksville Hybrid Accord",
      locationLabel = "Marksville, LA",
      make = "Honda",
      model = "Accord",
      bodyType = "Sedan",
      minPrice = 20000L,
      maxPrice = 28000L,
      maxMileage = 40000L,
      transmission = "Automatic",
      fuelType = "Hybrid",
      drivetrain = "FWD",
      minMpg = 40L,
      radiusMiles = 25L,
      centerLat = marksvilleLat,
      centerLng = marksvilleLng
    )

    assertTrue(MainViewModel.matchesSavedSearch(matchingCar, search))
    assertFalse(MainViewModel.matchesSavedSearch(matchingCar.copy(make = "Toyota"), search))
    assertFalse(MainViewModel.matchesSavedSearch(matchingCar.copy(model = "Civic"), search))
    assertFalse(MainViewModel.matchesSavedSearch(matchingCar.copy(price = 18000L), search))
    assertFalse(MainViewModel.matchesSavedSearch(matchingCar.copy(price = 32000L), search))
    assertFalse(MainViewModel.matchesSavedSearch(matchingCar.copy(mileage = 55000L), search))
    assertFalse(MainViewModel.matchesSavedSearch(matchingCar.copy(transmission = "Manual"), search))
    assertFalse(MainViewModel.matchesSavedSearch(matchingCar.copy(drivetrain = "AWD"), search))
    assertFalse(MainViewModel.matchesSavedSearch(matchingCar.copy(mpgCombined = 32L), search))
    // Out of radius (Dallas, TX vs Marksville, LA)
    assertFalse(
      MainViewModel.matchesSavedSearch(
        matchingCar.copy(latitude = 32.7767, longitude = -96.7970),
        search
      )
    )
  }

  @Test
  fun `price trends calculator groups area listings by model year and computes trend delta`() {
    val marksvilleLoc = LocationFilterState(
      latitude = 31.1277,
      longitude = -92.0662,
      cityLabel = "Marksville, LA",
      radiusMiles = 25,
      limitByRadius = true
    )
    val listings = listOf(
      CarListing(
        id = "c1",
        make = "Honda",
        model = "Civic",
        year = 2020L,
        price = 18000L,
        latitude = 31.1277,
        longitude = -92.0662
      ),
      CarListing(
        id = "c2",
        make = "Honda",
        model = "Civic",
        year = 2020L,
        price = 20000L,
        latitude = 31.1300,
        longitude = -92.0600
      ),
      CarListing(
        id = "c3",
        make = "Honda",
        model = "Civic",
        year = 2022L,
        price = 22800L,
        latitude = 31.1280,
        longitude = -92.0650
      ),
      CarListing(
        id = "c4",
        make = "Toyota",
        model = "Camry",
        year = 2021L,
        price = 24000L,
        latitude = 31.1277,
        longitude = -92.0662
      ),
      // Distant Dallas listing should be excluded by Marksville radius
      CarListing(
        id = "c5",
        make = "Honda",
        model = "Civic",
        year = 2024L,
        price = 32000L,
        latitude = 32.7767,
        longitude = -96.7970
      )
    )

    val areaCars = PriceTrendsCalculator.areaListings(listings, marksvilleLoc)
    assertEquals(4, areaCars.size)

    val models = PriceTrendsCalculator.availableModels(areaCars)
    assertEquals(listOf("Honda Civic", "Toyota Camry"), models)

    val trend = PriceTrendsCalculator.computeTrendForModel(areaCars, "Honda Civic")!!
    assertEquals(3, trend.totalListings)
    assertEquals(20267L, trend.overallAveragePrice)
    assertEquals(2, trend.points.size)
    assertEquals(2020, trend.points[0].year)
    assertEquals(19000L, trend.points[0].averagePrice)
    assertEquals(18000L, trend.points[0].minPrice)
    assertEquals(20000L, trend.points[0].maxPrice)
    assertEquals(2, trend.points[0].listingCount)
    assertEquals(2022, trend.points[1].year)
    assertEquals(22800L, trend.points[1].averagePrice)
    assertEquals(20, trend.changePercent)
  }

  @Test
  fun `listing inquiry helper builds car-referenced prompts, deterministic conv id, and payment tags`() {
    val car = CarListing(
      id = "listing_77",
      sellerId = "seller_abc",
      title = "2022 Honda Civic Touring",
      make = "Honda",
      model = "Civic",
      year = 2022L,
      city = "Marksville, LA",
      vin = null,
      acceptedPaymentMethods = listOf("Cashier's Check", "Cash")
    )

    assertEquals(
      "listing_77_buyer_xyz",
      ListingInquiryHelper.resolveConversationId(car.id, "buyer_xyz")
    )

    val prompts = ListingInquiryHelper.buildQuickQuestions(car)
    assertTrue(prompts.any { it.contains("2022 Honda Civic") })
    assertTrue(prompts.any { it.contains("Marksville, LA") })
    assertTrue(prompts.any { it.contains("VIN") || it.contains("history report") })
    assertTrue(prompts.any { it.contains("Cashier's Check") })

    val tagged = ListingInquiryHelper.formatInquiryWithPaymentPreference(
      rawMessage = "  Can I inspect it tomorrow? ",
      selectedPaymentMethod = "Cash",
      includePaymentTag = true
    )
    assertEquals("Can I inspect it tomorrow? (Preferred payment: Cash)", tagged)

    val alreadyMentioned = ListingInquiryHelper.formatInquiryWithPaymentPreference(
      rawMessage = "Can I pay with Cash at the bank?",
      selectedPaymentMethod = "Cash",
      includePaymentTag = true
    )
    assertEquals("Can I pay with Cash at the bank?", alreadyMentioned)

    val plain = ListingInquiryHelper.formatInquiryWithPaymentPreference(
      rawMessage = "What is the tire tread depth?",
      selectedPaymentMethod = "Cash",
      includePaymentTag = false
    )
    assertEquals("What is the tire tread depth?", plain)
  }

  @Test
  fun `profile hub helpers filter received messages, validate listing edits, and format saved search summary`() {
    val me = "user_seller_1"
    val convs = listOf(
      // Buyer inquiry on my listing where buyer spoke last -> included first
      Conversation(
        id = "c1",
        buyerId = "buyer_a",
        sellerId = me,
        lastSenderId = "buyer_a",
        lastMessage = "Can we meet tomorrow?"
      ),
      // Buyer inquiry on my listing where I replied last -> still my seller conversation
      Conversation(
        id = "c2",
        buyerId = "buyer_b",
        sellerId = me,
        lastSenderId = me,
        lastMessage = "Yes, 4pm works!"
      ),
      // Buying thread where I messaged another seller and they haven't replied -> not received
      Conversation(
        id = "c3",
        buyerId = me,
        sellerId = "seller_other",
        lastSenderId = me,
        lastMessage = "Is this still available?"
      ),
      // Buying thread where other seller replied back -> received
      Conversation(
        id = "c4",
        buyerId = me,
        sellerId = "seller_other_2",
        lastSenderId = "seller_other_2",
        lastMessage = "Yes it is!"
      )
    )

    val received = ProfileHubHelpers.filterReceivedMessages(convs, me)
    assertEquals(3, received.size)
    assertTrue(received.none { it.id == "c3" })
    assertEquals("c2", received.last().id)

    assertEquals(
      null,
      ProfileHubHelpers.validateListingEditInput("21500", "32000", "Clean single-owner sedan.")
    )
    assertTrue(
      ProfileHubHelpers.validateListingEditInput("50", "32000", "Too cheap")?.contains("Price") == true
    )
    assertTrue(
      ProfileHubHelpers.validateListingEditInput("21500", "5000000", "High miles")?.contains("Mileage") == true
    )
    assertTrue(
      ProfileHubHelpers.validateListingEditInput("21500", "32000", "   ")?.contains("description") == true
    )

    val summary = ProfileHubHelpers.formatSavedSearchSummary(
      SavedSearch(
        id = "s1",
        label = "Marksville AWD SUV",
        locationLabel = "Marksville, LA",
        make = "Toyota",
        model = "RAV4",
        bodyType = "SUV",
        minPrice = 18000L,
        maxPrice = 34000L,
        maxMileage = 50000L,
        transmission = "Automatic",
        drivetrain = "AWD",
        fuelType = "Hybrid",
        minMpg = 35L,
        radiusMiles = 25L
      )
    )
    assertTrue(summary.contains("Marksville, LA (25 mi)"))
    assertTrue(summary.contains("Toyota RAV4"))
    assertTrue(summary.contains("AWD"))
    assertTrue(summary.contains("Hybrid"))
    assertTrue(summary.contains("≥35 MPG"))
  }

  @Test
  fun `map view helpers validate API key, zoom progression, camera target, and marker hues`() {
    assertFalse(MapViewHelpers.isMapsApiKeyConfigured(""))
    assertFalse(MapViewHelpers.isMapsApiKeyConfigured("   "))
    assertFalse(MapViewHelpers.isMapsApiKeyConfigured("MAPS_API_KEY_DEFAULT_VALUE"))
    assertTrue(MapViewHelpers.isMapsApiKeyConfigured("AIzaSyDummyValidLookingMapsKey123"))

    val z10 = MapViewHelpers.zoomForRadiusMiles(10, limitByRadius = true)
    val z25 = MapViewHelpers.zoomForRadiusMiles(25, limitByRadius = true)
    val z100 = MapViewHelpers.zoomForRadiusMiles(100, limitByRadius = true)
    assertTrue(z10 > z25 && z25 > z100)
    assertEquals(8.5f, MapViewHelpers.zoomForRadiusMiles(25, limitByRadius = false))

    val loc = LocationFilterState(
      latitude = 31.1277,
      longitude = -92.0662,
      cityLabel = "Marksville, LA",
      radiusMiles = 25,
      limitByRadius = true
    )
    val items = listOf(
      ListingWithDistance(
        listing = CarListing(id = "a", fuelType = "Electric", latitude = 31.0, longitude = -92.0),
        distanceMiles = 8.0
      ),
      ListingWithDistance(
        listing = CarListing(id = "b", fuelType = "Hybrid", latitude = 33.0, longitude = -96.0),
        distanceMiles = 140.0
      )
    )
    val radiusTarget = MapViewHelpers.computeInitialCameraTarget(items, loc)
    assertEquals(31.1277, radiusTarget.latitude, 0.0001)
    assertEquals(-92.0662, radiusTarget.longitude, 0.0001)

    val avgTarget = MapViewHelpers.computeInitialCameraTarget(items, loc.copy(limitByRadius = false))
    assertEquals(32.0, avgTarget.latitude, 0.0001)
    assertEquals(-94.0, avgTarget.longitude, 0.0001)

    assertEquals(BitmapDescriptorFactory.HUE_RED, MapViewHelpers.markerHueForCar("Electric", isSelected = true))
    assertEquals(BitmapDescriptorFactory.HUE_AZURE, MapViewHelpers.markerHueForCar("Electric", isSelected = false))
    assertEquals(BitmapDescriptorFactory.HUE_GREEN, MapViewHelpers.markerHueForCar("Hybrid", isSelected = false))
    assertEquals(BitmapDescriptorFactory.HUE_ORANGE, MapViewHelpers.markerHueForCar("Gasoline", isSelected = false))
  }

  @Test
  fun `video call helpers format durations, resolve remote participant, and classify call states`() {
    val callId = VideoCallHelpers.buildCallId("car/123", "buyer@abc", 1700000000L)
    assertTrue(callId.startsWith("call_car123_buyerabc_1700000000"))
    assertTrue(callId.matches(Regex("^[a-zA-Z0-9_\\-]+$")))

    assertEquals("00:00", VideoCallHelpers.formatCallDuration(-5))
    assertEquals("00:09", VideoCallHelpers.formatCallDuration(9))
    assertEquals("01:05", VideoCallHelpers.formatCallDuration(65))
    assertEquals("12:00", VideoCallHelpers.formatCallDuration(720))

    assertFalse(VideoCallHelpers.isTerminalStatus(VideoCallStatus.RINGING))
    assertFalse(VideoCallHelpers.isTerminalStatus(VideoCallStatus.CONNECTED))
    assertTrue(VideoCallHelpers.isTerminalStatus(VideoCallStatus.ENDED))
    assertTrue(VideoCallHelpers.isTerminalStatus(VideoCallStatus.DECLINED))
    assertTrue(VideoCallHelpers.isActiveOrRingingStatus(VideoCallStatus.RINGING))
    assertFalse(VideoCallHelpers.isActiveOrRingingStatus(VideoCallStatus.ENDED))

    val session = VideoCallSession(
      id = callId,
      listingId = "car_123",
      listingTitle = "2022 Honda Civic",
      callerId = "buyer_1",
      callerName = "Jordan",
      calleeId = "seller_9",
      calleeName = "Sam"
    )
    assertEquals("seller_9" to "Sam", VideoCallHelpers.resolveRemoteParty(session, "buyer_1"))
    assertEquals("buyer_1" to "Jordan", VideoCallHelpers.resolveRemoteParty(session, "seller_9"))
  }

  @Test
  fun `transit insurance quote calculator scales across durations, tiers, and vehicle brackets`() {
    val basic24h = TransitInsuranceQuoteCalculator.calculate(
      vehiclePrice = 15000L,
      vehicleYear = 2019L,
      duration = TransitDuration.HOURS_24,
      tier = TransitCoverageTier.BASIC
    )
    val full24h = TransitInsuranceQuoteCalculator.calculate(
      vehiclePrice = 15000L,
      vehicleYear = 2019L,
      duration = TransitDuration.HOURS_24,
      tier = TransitCoverageTier.FULL
    )
    val full7dLuxury = TransitInsuranceQuoteCalculator.calculate(
      vehiclePrice = 75000L,
      vehicleYear = 2025L,
      duration = TransitDuration.DAYS_7,
      tier = TransitCoverageTier.FULL
    )

    assertEquals(0L, basic24h.deductibleUsd)
    assertEquals(500L, full24h.deductibleUsd)
    assertTrue(full24h.totalPremiumUsd > basic24h.totalPremiumUsd)
    assertTrue(full7dLuxury.totalPremiumUsd > full24h.totalPremiumUsd)
    assertEquals("$30k / $60k / $25k Liability + 50-mi Tow", basic24h.liabilityLimitLabel)
    assertEquals("$100k / $300k + Collision & Comp", full7dLuxury.liabilityLimitLabel)

    assertEquals(
      "car_42_buyer_9",
      TransitInsuranceRepository.resolvePassId("car_42", "buyer_9")
    )
    val certCode = TransitInsuranceRepository.generateCertificateCode("car_42", "buyer_9")
    assertTrue(certCode.startsWith("LLC-CAR4-BUY-"))

    val pass = TransitInsurancePass(
      durationKey = "7D",
      coverageTier = "BASIC",
      deliveryMethod = "CARRIER_TRANSPORT"
    )
    assertEquals(TransitDuration.DAYS_7, pass.durationEnum())
    assertEquals(TransitCoverageTier.BASIC, pass.tierEnum())
    assertEquals("Carrier Delivery", pass.deliveryEnum().shortLabel)
  }

  @Test
  fun `seller verification parser validates valid license and rejects unreadable or screen-captured photos`() {
    val validJson = """
      {
        "isDriverLicense": true,
        "isReadable": true,
        "notExpired": true,
        "notScreenCapture": true,
        "nameConsistent": true,
        "rejectionReason": ""
      }
    """.trimIndent()
    val validResult = SellerVerificationService.parseVerificationResponse(validJson)
    assertTrue(validResult.verified)
    assertEquals(null, validResult.rejectionReason)

    val screenCaptureJson = """
      {
        "isDriverLicense": true,
        "isReadable": true,
        "notExpired": true,
        "notScreenCapture": false,
        "nameConsistent": true,
        "rejectionReason": "Please photograph your physical ID card directly, not a phone screen."
      }
    """.trimIndent()
    val rejectedScreen = SellerVerificationService.parseVerificationResponse(screenCaptureJson)
    assertFalse(rejectedScreen.verified)
    assertTrue(rejectedScreen.rejectionReason?.contains("physical ID card") == true)

    val expiredBlankReasonJson = """
      {
        "isDriverLicense": true,
        "isReadable": true,
        "notExpired": false,
        "notScreenCapture": true,
        "nameConsistent": true,
        "rejectionReason": ""
      }
    """.trimIndent()
    val rejectedExpired = SellerVerificationService.parseVerificationResponse(expiredBlankReasonJson)
    assertFalse(rejectedExpired.verified)
    assertTrue(rejectedExpired.rejectionReason?.contains("expired", ignoreCase = true) == true)
  }

  @Test
  fun `sale confirmation helpers resolve deterministic ids, certificate codes, and party states`() {
    assertEquals("car_42_buyer_9", SaleConfirmationHelpers.resolveSaleId("car_42", "buyer_9"))

    val code = SaleConfirmationHelpers.generateCertificateCode("car_42", "buyer_9", 17000012345L)
    assertTrue(code.startsWith("LLC-SALE-CAR4-BUY-"))
    assertTrue(code.endsWith("-12345"))

    val pendingSeller = VehicleSaleConfirmation(
      id = "car_42_buyer_9",
      listingId = "car_42",
      buyerId = "buyer_9",
      sellerId = "seller_1",
      status = "pending_seller",
      buyerConfirmed = true,
      sellerConfirmed = false
    )
    assertFalse(SaleConfirmationHelpers.isCompleted(pendingSeller))
    assertTrue(SaleConfirmationHelpers.isAwaitingMyConfirmation(pendingSeller, "seller_1"))
    assertFalse(SaleConfirmationHelpers.isAwaitingMyConfirmation(pendingSeller, "buyer_9"))
    assertTrue(SaleConfirmationHelpers.isWaitingForCounterparty(pendingSeller, "buyer_9"))
    assertFalse(SaleConfirmationHelpers.isWaitingForCounterparty(pendingSeller, "seller_1"))

    val pendingBuyer = VehicleSaleConfirmation(
      id = "car_42_buyer_9",
      listingId = "car_42",
      buyerId = "buyer_9",
      sellerId = "seller_1",
      status = "pending_buyer",
      buyerConfirmed = false,
      sellerConfirmed = true
    )
    assertFalse(SaleConfirmationHelpers.isCompleted(pendingBuyer))
    assertTrue(SaleConfirmationHelpers.isAwaitingMyConfirmation(pendingBuyer, "buyer_9"))
    assertTrue(SaleConfirmationHelpers.isWaitingForCounterparty(pendingBuyer, "seller_1"))

    val cancelled = pendingSeller.copy(status = "cancelled", buyerConfirmed = false, sellerConfirmed = false)
    assertFalse(SaleConfirmationHelpers.isCompleted(cancelled))
    assertFalse(SaleConfirmationHelpers.isAwaitingMyConfirmation(cancelled, "seller_1"))
    assertFalse(SaleConfirmationHelpers.isWaitingForCounterparty(cancelled, "buyer_9"))

    val completed = pendingSeller.copy(status = "completed", sellerConfirmed = true, certificateCode = code)
    assertTrue(SaleConfirmationHelpers.isCompleted(completed))
    assertFalse(SaleConfirmationHelpers.isAwaitingMyConfirmation(completed, "seller_1"))
    assertFalse(SaleConfirmationHelpers.isWaitingForCounterparty(completed, "buyer_9"))
  }

  @Test
  fun `insurance summary document codec round-trips transit pass and sale confirmation within message limit`() {
    val pass = TransitInsurancePass(
      id = "car_42_buyer_9",
      listingId = "car_42",
      listingTitle = "2022 Honda Civic Touring",
      listingYear = 2022L,
      listingPrice = 24500L,
      listingVin = "1HGCV1F34LA012345",
      buyerId = "buyer_9",
      buyerName = "Jordan Lee",
      sellerId = "seller_1",
      sellerName = "Sam Rivera",
      durationKey = "3D",
      coverageTier = "FULL",
      deliveryMethod = "IN_PERSON",
      handoffCity = "Dallas, TX",
      estimatedPremiumUsd = 69L,
      deductibleUsd = 500L,
      liabilityLimitLabel = "$100k / $300k + Collision & Comp",
      status = "issued",
      certificateCode = "LLC-CAR4-BUY-12345"
    )

    val fromPass = InsuranceSummaryDocumentCodec.fromTransitPass(pass)
    val passMessage = InsuranceSummaryDocumentCodec.formatMessage(fromPass)
    assertTrue(passMessage.startsWith(InsuranceSummaryDocumentCodec.HEADER_PREFIX))
    assertTrue(passMessage.length <= 1000)
    assertTrue(InsuranceSummaryDocumentCodec.isInsuranceCertificateMessage(passMessage))

    val parsedFromPass = InsuranceSummaryDocumentCodec.parse(passMessage)
    assertEquals("LLC-CAR4-BUY-12345", parsedFromPass?.certificateCode)
    assertEquals("2022 Honda Civic Touring", parsedFromPass?.vehicleSummary)
    assertEquals("1HGCV1F34LA012345", parsedFromPass?.vin)
    assertEquals("3 Days", parsedFromPass?.durationLabel)
    assertEquals("Full Protection", parsedFromPass?.tierLabel)
    assertEquals(69L, parsedFromPass?.estimatedPremiumUsd)
    assertEquals(500L, parsedFromPass?.deductibleUsd)
    assertEquals("$100k / $300k + Collision & Comp", parsedFromPass?.liabilityLimitLabel)
    assertEquals("Jordan Lee", parsedFromPass?.buyerName)
    assertEquals("Sam Rivera", parsedFromPass?.sellerName)
    assertEquals("In-Person Drive-Home Handoff", parsedFromPass?.deliveryLabel)
    assertEquals("Dallas, TX", parsedFromPass?.handoffCity)

    val sale = VehicleSaleConfirmation(
      id = "car_42_buyer_9",
      listingId = "car_42",
      listingTitle = "Honda Civic Touring",
      listingYear = 2022L,
      listingVin = "1HGCV1F34LA012345",
      agreedPriceUsd = 24000L,
      buyerId = "buyer_9",
      buyerName = "Jordan Lee",
      sellerId = "seller_1",
      sellerName = "Sam Rivera",
      status = "completed",
      buyerConfirmed = true,
      sellerConfirmed = true
    )
    val fromSale = InsuranceSummaryDocumentCodec.fromSaleConfirmation(
      sale = sale,
      listingPrice = 24500L,
      duration = TransitDuration.DAYS_7,
      tier = TransitCoverageTier.BASIC,
      deliveryMethod = DeliveryMethod.CARRIER_TRANSPORT,
      handoffCity = "Austin, TX",
      nowMillis = 17000012345L
    )
    assertTrue(fromSale.certificateCode.startsWith("LLC-INS-CAR4-BUY-"))
    val saleMessage = InsuranceSummaryDocumentCodec.formatMessage(fromSale)
    assertTrue(saleMessage.length <= 1000)
    val parsedFromSale = InsuranceSummaryDocumentCodec.parse(saleMessage)
    assertEquals(fromSale.certificateCode, parsedFromSale?.certificateCode)
    assertEquals("2022 Honda Civic Touring", parsedFromSale?.vehicleSummary)
    assertEquals("7 Days", parsedFromSale?.durationLabel)
    assertEquals("Basic Transit", parsedFromSale?.tierLabel)
    assertEquals("Enclosed / Flatbed Delivery", parsedFromSale?.deliveryLabel)
    assertEquals("Austin, TX", parsedFromSale?.handoffCity)
    assertEquals(null, InsuranceSummaryDocumentCodec.parse("Regular chat message"))
  }

  @Test
  fun `insurance pdf exporter creates valid non-empty PDF file`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val pass = TransitInsurancePass(
      id = "car_42_buyer_9",
      listingId = "car_42",
      listingTitle = "2022 Honda Civic",
      listingYear = 2022L,
      listingPrice = 22000L,
      listingVin = "1HGCV1F34LA012345",
      buyerId = "buyer_9",
      buyerName = "Jordan",
      sellerId = "seller_1",
      sellerName = "Sam",
      durationKey = "24H",
      coverageTier = "BASIC",
      deliveryMethod = "IN_PERSON",
      handoffCity = "Plano, TX",
      estimatedPremiumUsd = 24L,
      deductibleUsd = 0L,
      liabilityLimitLabel = "$30k / $60k / $25k Liability + 50-mi Tow",
      status = "issued",
      certificateCode = "LLC-CAR4-BUY-99999"
    )
    val doc = InsuranceSummaryDocumentCodec.fromTransitPass(pass)
    val pdfFile = InsurancePdfExporter.createPdfFile(context, doc)
    try {
      assertTrue(pdfFile.exists())
      assertTrue(pdfFile.length() > 100L)
      val header = pdfFile.inputStream().use { stream ->
        val bytes = ByteArray(5)
        stream.read(bytes)
        String(bytes, Charsets.US_ASCII)
      }
      assertEquals("%PDF-", header)
    } finally {
      pdfFile.delete()
    }
  }

  @Test
  fun `loan and lease calculator computes accurate monthly payments without credit or work history requirements`() {
    // 0% APR Loan Split
    val zeroAprLoan = LoanLeaseCalculator.calculate(
      vehiclePrice = 24000L,
      mode = FinancingMode.LOAN,
      downPaymentPercent = 0,
      interestRatePercent = 0.0,
      termMonths = 48
    )
    assertEquals(0L, zeroAprLoan.downPaymentAmount)
    assertEquals(24000L, zeroAprLoan.financedAmount)
    assertEquals(500L, zeroAprLoan.monthlyPayment)
    assertEquals(0L, zeroAprLoan.totalInterestOrCharge)
    assertEquals(24000L, zeroAprLoan.totalCost)
    assertFalse(zeroAprLoan.creditCheckRequired)
    assertFalse(zeroAprLoan.workHistoryRequired)

    // Amortized Auto Loan: $30,000 price, 10% down ($27,000 financed), 6.0% APR, 60 months -> ~$522/mo
    val amortizedLoan = LoanLeaseCalculator.calculate(
      vehiclePrice = 30000L,
      mode = FinancingMode.LOAN,
      downPaymentPercent = 10,
      interestRatePercent = 6.0,
      termMonths = 60
    )
    assertEquals(3000L, amortizedLoan.downPaymentAmount)
    assertEquals(27000L, amortizedLoan.financedAmount)
    assertEquals(522L, amortizedLoan.monthlyPayment)
    assertTrue(amortizedLoan.totalInterestOrCharge > 4200L)
    assertFalse(amortizedLoan.creditCheckRequired)
    assertFalse(amortizedLoan.workHistoryRequired)

    // Automotive Lease: $40,000 price, 10% down ($36,000 cap), 60% residual ($24,000), 4.8% APR (MF 0.002), 36 mo
    // Depreciation = (36000 - 24000) / 36 = 333.33 -> 333; Rent = (36000 + 24000) * 0.002 = 120; Total = 453/mo
    val lease = LoanLeaseCalculator.calculate(
      vehiclePrice = 40000L,
      mode = FinancingMode.LEASE,
      downPaymentPercent = 10,
      interestRatePercent = 4.8,
      termMonths = 36,
      residualPercent = 60
    )
    assertEquals(4000L, lease.downPaymentAmount)
    assertEquals(24000L, lease.residualValue)
    assertEquals(333L, lease.monthlyDepreciation)
    assertEquals(120L, lease.monthlyFinanceCharge)
    assertEquals(453L, lease.monthlyPayment)
    assertEquals(0.002, lease.moneyFactor, 0.00001)
    assertFalse(lease.creditCheckRequired)
    assertFalse(lease.workHistoryRequired)

    // Boundary safety when vehicle price is 0
    val zeroPrice = LoanLeaseCalculator.calculate(
      vehiclePrice = 0L,
      mode = FinancingMode.LEASE,
      downPaymentPercent = 20,
      interestRatePercent = 5.0,
      termMonths = 36,
      residualPercent = 55
    )
    assertEquals(0L, zeroPrice.monthlyPayment)
    assertEquals(0L, zeroPrice.totalCost)
  }

  @Test
  fun `loan and lease amortization schedule builds full monthly rows and exports multi-page PDF`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val listing = CarListing(
      id = "car_amort_84",
      title = "Honda Accord Touring",
      year = 2023L,
      vin = "1HGCV1F34PA012345",
      price = 36000L
    )

    // 1. 84-month Loan schedule spans 3 PDF pages and pays principal down to $0
    val loanEstimate = LoanLeaseCalculator.calculate(
      vehiclePrice = listing.price,
      mode = FinancingMode.LOAN,
      downPaymentPercent = 10,
      interestRatePercent = 6.5,
      termMonths = 84
    )
    val loanDoc = LoanLeaseCalculator.buildScheduleDocument(
      listing = listing,
      estimate = loanEstimate,
      instantApprovalActive = true,
      nowMillis = 1700000000000L
    )
    assertEquals(84, loanDoc.rows.size)
    assertEquals(1, loanDoc.rows.first().monthNumber)
    assertEquals(84, loanDoc.rows.last().monthNumber)
    assertEquals(loanEstimate.financedAmount, loanDoc.totalPrimaryPaid)
    assertEquals(0L, loanDoc.rows.last().endingBalance)
    assertTrue(loanDoc.rows.first().costComponent > loanDoc.rows.last().costComponent)
    loanDoc.rows.forEach { row ->
      assertEquals(row.primaryComponent + row.costComponent, row.paymentAmount)
    }

    assertEquals(listOf("Month", "Principal", "Interest", "Payment", "Balance"), LoanLeasePdfExporter.columnHeaders(FinancingMode.LOAN))
    val loanPages = LoanLeasePdfExporter.paginateRows(loanDoc.rows)
    assertEquals(3, loanPages.size)
    assertEquals(84, loanPages.sumOf { it.size })

    val loanPdfFile = LoanLeasePdfExporter.createPdfFile(context, loanDoc)
    try {
      assertTrue(loanPdfFile.exists())
      assertTrue(loanPdfFile.length() > 200L)
      val header = loanPdfFile.inputStream().use { stream ->
        val bytes = ByteArray(5)
        stream.read(bytes)
        String(bytes, Charsets.US_ASCII)
      }
      assertEquals("%PDF-", header)
    } finally {
      loanPdfFile.delete()
    }

    val loanFallbackOut = java.io.ByteArrayOutputStream()
    LoanLeasePdfExporter.writeFallbackMultiPagePdf14(loanDoc, loanPages, loanFallbackOut)
    val loanPdfAscii = loanFallbackOut.toString(Charsets.US_ASCII.name())
    assertTrue(loanPdfAscii.startsWith("%PDF-1.4"))
    assertTrue(loanPdfAscii.contains("/Count 3"))
    assertTrue(loanPdfAscii.contains("Page 3 of 3"))
    assertTrue(loanPdfAscii.contains("No Credit Check Required"))
    assertTrue(loanPdfAscii.contains("Instant Approval Active"))

    // 2. 36-month Lease schedule uses exact Depreciation / Rent Fee / Payment / Book Balance columns
    val leaseEstimate = LoanLeaseCalculator.calculate(
      vehiclePrice = 40000L,
      mode = FinancingMode.LEASE,
      downPaymentPercent = 10,
      interestRatePercent = 4.8,
      termMonths = 36,
      residualPercent = 60
    )
    val leaseDoc = LoanLeaseCalculator.buildScheduleDocument(
      listing = listing.copy(price = 40000L),
      estimate = leaseEstimate,
      instantApprovalActive = false,
      nowMillis = 1700000000000L
    )
    assertEquals(
      listOf("Month", "Depreciation", "Rent Fee", "Payment", "Book Balance"),
      LoanLeasePdfExporter.columnHeaders(FinancingMode.LEASE)
    )
    assertEquals(36, leaseDoc.rows.size)
    assertEquals(leaseEstimate.financedAmount - leaseEstimate.residualValue, leaseDoc.totalPrimaryPaid)
    assertEquals(leaseEstimate.residualValue, leaseDoc.rows.last().endingBalance)
    leaseDoc.rows.forEach { row ->
      assertEquals(row.primaryComponent + row.costComponent, row.paymentAmount)
      assertEquals(120L, row.costComponent)
    }

    val leasePages = LoanLeasePdfExporter.paginateRows(leaseDoc.rows)
    assertEquals(2, leasePages.size)
    val leaseFallbackOut = java.io.ByteArrayOutputStream()
    LoanLeasePdfExporter.writeFallbackMultiPagePdf14(leaseDoc, leasePages, leaseFallbackOut)
    val leasePdfAscii = leaseFallbackOut.toString(Charsets.US_ASCII.name())
    assertTrue(leasePdfAscii.contains("/Count 2"))
    assertTrue(leasePdfAscii.contains("Depreciation"))
    assertTrue(leasePdfAscii.contains("Rent Fee"))
    assertTrue(leasePdfAscii.contains("Book Balance"))
    assertTrue(leasePdfAscii.contains("Page 2 of 2"))

    val suggestedName = LoanLeasePdfExporter.suggestedFileName(leaseDoc)
    assertTrue(suggestedName.endsWith("_Lease_36mo_Schedule.pdf"))
  }

  @Test
  fun `loan comparison calculator ranks lowest monthly vs lowest interest and computes savings across 3 offers`() {
    val initial = LoanComparisonCalculator.defaultOffers(
      initialDownPaymentPercent = 10,
      initialRatePercent = 6.5,
      initialTermMonths = 60
    )
    assertEquals(2, initial.size)
    assertEquals("Current Plan", initial[0].lenderName)
    assertEquals("Local Credit Union", initial[1].lenderName)

    val third = LoanComparisonCalculator.createAdditionalOffer(
      existingOffers = initial,
      fallbackDownPaymentPercent = 10
    )
    assertEquals("offer_3", third.id)
    assertFalse(third.interestRatePercent == initial[1].interestRatePercent && third.termMonths == initial[1].termMonths)

    // Compare 3 distinct offers on a $30,000 vehicle with 10% down ($27,000 financed):
    // - Short Credit Union: 5.5% APR, 36 mo -> highest monthly, lowest total interest
    // - Bank Standard: 6.5% APR, 60 mo -> middle
    // - Extended Dealer: 8.9% APR, 72 mo -> lowest or competitive monthly? Wait: 72m@8.9% = $485/mo vs 36m@5.5% = $815/mo, highest interest
    val offers = listOf(
      LoanComparisonOffer("cu", "Local Credit Union", 10, 5.5, 36),
      LoanComparisonOffer("bank", "National Auto Bank", 10, 6.5, 60),
      LoanComparisonOffer("dealer", "Dealer Standard", 10, 8.9, 72)
    )
    val summary = LoanComparisonCalculator.evaluate(vehiclePrice = 30000L, offers = offers)
    assertEquals(3, summary.evaluatedOffers.size)
    assertEquals("dealer", summary.lowestMonthlyOfferId)
    assertEquals("cu", summary.lowestInterestOfferId)
    assertEquals("cu", summary.lowestTotalCostOfferId)

    val cuEval = summary.evaluatedOffers.first { it.offer.id == "cu" }
    val dealerEval = summary.evaluatedOffers.first { it.offer.id == "dealer" }
    assertTrue(cuEval.isLowestInterest)
    assertFalse(cuEval.isLowestMonthly)
    assertTrue(dealerEval.isLowestMonthly)
    assertFalse(dealerEval.isLowestInterest)
    assertEquals(0L, cuEval.interestDeltaVsBest)
    assertEquals(0L, dealerEval.monthlyDeltaVsBest)
    assertEquals(
      dealerEval.estimate.totalInterestOrCharge - cuEval.estimate.totalInterestOrCharge,
      summary.maxInterestSavingsUsd
    )
    assertTrue(summary.maxInterestSavingsUsd > 4000L)
    assertEquals(
      cuEval.estimate.monthlyPayment - dealerEval.estimate.monthlyPayment,
      summary.maxMonthlySavingsUsd
    )

    // Boundary safety when vehicle price is 0
    val zeroSummary = LoanComparisonCalculator.evaluate(vehiclePrice = 0L, offers = offers)
    assertEquals(0L, zeroSummary.maxInterestSavingsUsd)
    assertEquals(0L, zeroSummary.maxMonthlySavingsUsd)
    assertTrue(zeroSummary.evaluatedOffers.none { it.isLowestInterest || it.isLowestMonthly })
  }

  @Test
  fun `jurisdiction registration engine infers county fees, replacement vs first-time title, online notary, and valid temp permit windows`() {
    // 1. Auto-inference from listing city -> Texas / Collin County / Plano
    val planoListing = CarListing(
      id = "car_plano_1",
      title = "Toyota Camry SE",
      year = 2022L,
      price = 24000L,
      city = "Plano, TX",
      vin = "4T1G11AK2NU123456",
      sellerName = "Jordan"
    )
    val inferredTx = JurisdictionRegistrationEngine.defaultDraftForListing(planoListing)
    assertEquals("TX", inferredTx.stateCode)
    assertEquals("Collin County", inferredTx.countyName)
    assertEquals("Plano", inferredTx.cityName)

    // 2. First-Time Title & Reg with Verified Online Notary and 30d Permit in TX
    val firstTimeDraft = inferredTx.copy(
      titleServiceType = TitleServiceType.FIRST_TIME,
      includeOnlineNotary = true,
      onlineNotaryNote = "RON at 4 PM",
      includePrintableTransitPass = true,
      transitDurationDays = 30
    )
    val firstTimeBreakdown = JurisdictionRegistrationEngine.calculateBreakdown(planoListing.price, firstTimeDraft)
    assertEquals(33L, firstTimeBreakdown.titleOrReplacementFeeUsd)
    assertEquals(52L, firstTimeBreakdown.stateRegistrationFeeUsd)
    assertEquals(28L, firstTimeBreakdown.countyAndCityLocalFeeUsd) // $20 Collin + $8 Plano
    assertEquals(1500L, firstTimeBreakdown.estimatedSalesTaxUsd) // 6.25% of $24,000
    assertEquals(35L, firstTimeBreakdown.onlineNotaryFeeUsd)
    assertEquals(25L, firstTimeBreakdown.transitPermitFeeUsd)
    assertEquals(30, firstTimeBreakdown.validPermitDays)
    assertEquals(1673L, firstTimeBreakdown.totalEstimatedClosingFeesUsd)
    assertTrue(firstTimeBreakdown.checklistItems.any { it.contains("Verified Online Notary (RON)") })

    // 3. Replacement Title & Registration waives full sales tax and switches to replacement fees
    val replacementDraft = firstTimeDraft.copy(
      titleServiceType = TitleServiceType.REPLACEMENT,
      includeOnlineNotary = false
    )
    val replacementBreakdown = JurisdictionRegistrationEngine.calculateBreakdown(planoListing.price, replacementDraft)
    assertEquals(5L, replacementBreakdown.titleOrReplacementFeeUsd)
    assertEquals(7L, replacementBreakdown.stateRegistrationFeeUsd)
    assertEquals(0L, replacementBreakdown.estimatedSalesTaxUsd)
    assertEquals(0L, replacementBreakdown.onlineNotaryFeeUsd)
    assertEquals(65L, replacementBreakdown.totalEstimatedClosingFeesUsd) // $5 + $7 + $28 + $25

    // 4. Washington clamps transit permit window to max 3 days and infers King County / Seattle
    val waDraft = RegistrationPrepDraft(
      listingId = "car_wa",
      stateCode = "WA",
      countyName = "King County",
      cityName = "Seattle",
      titleServiceType = TitleServiceType.FIRST_TIME,
      includeOnlineNotary = true,
      includePrintableTransitPass = true,
      transitDurationDays = 30
    )
    val waBreakdown = JurisdictionRegistrationEngine.calculateBreakdown(30000L, waDraft)
    assertEquals(3, waBreakdown.validPermitDays)
    assertEquals(110L, waBreakdown.countyAndCityLocalFeeUsd) // $85 King + $25 Seattle
    assertEquals(10.25, waBreakdown.combinedTaxPercent, 0.001)
  }

  @Test
  fun `printable private transit pass and insurance PDF card writes valid PDF with jurisdiction and notary rules`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val listing = CarListing(
      id = "car_la_omv",
      title = "Honda CR-V EX",
      year = 2021L,
      price = 25000L,
      city = "New Orleans, LA",
      vin = "2HKRW2H50MH654321",
      sellerName = "Alex"
    )
    val draft = JurisdictionRegistrationEngine.defaultDraftForListing(listing).copy(
      titleServiceType = TitleServiceType.REPLACEMENT,
      includeOnlineNotary = true,
      onlineNotaryNote = "Remote RON scheduled",
      includePrintableTransitPass = true,
      transitDurationDays = 60
    )
    val breakdown = JurisdictionRegistrationEngine.calculateBreakdown(listing.price, draft)
    assertEquals("LA", breakdown.stateRule.stateCode)
    assertEquals("Orleans Parish", breakdown.countyRule.countyName)
    assertEquals("New Orleans", breakdown.cityRule.cityName)
    assertEquals(60, breakdown.validPermitDays)

    val doc = JurisdictionRegistrationEngine.buildPrintableTransitDocument(
      listing = listing,
      saleConfirmation = null,
      transitPass = null,
      buyerName = "Taylor Buyer",
      sellerName = "Alex",
      draft = draft,
      breakdown = breakdown,
      nowMillis = 1700000000000L
    )
    assertTrue(doc.passCode.startsWith("LLC-REG-LA-"))
    assertEquals(60, doc.validPermitDays)
    assertTrue(doc.onlineNotaryEnabled)
    assertTrue(doc.onlineNotarySummary.contains("Remote RON scheduled"))

    val pdfFile = PrintableTransitPassPdfExporter.createPdfFile(context, doc)
    try {
      assertTrue(pdfFile.exists())
      assertTrue(pdfFile.length() > 150L)
      val header = pdfFile.inputStream().use { stream ->
        val bytes = ByteArray(5)
        stream.read(bytes)
        String(bytes, Charsets.US_ASCII)
      }
      assertEquals("%PDF-", header)
    } finally {
      pdfFile.delete()
    }

    val fallbackOut = java.io.ByteArrayOutputStream()
    PrintableTransitPassPdfExporter.writeFallbackPdf14(doc, fallbackOut)
    val pdfAscii = fallbackOut.toString(Charsets.US_ASCII.name())
    assertTrue(pdfAscii.startsWith("%PDF-1.4"))
    assertTrue(pdfAscii.contains("New Orleans, Orleans Parish, LA"))
    assertTrue(pdfAscii.contains("Replacement Title & Registration"))
    assertTrue(pdfAscii.contains("Verified Online Notary \\(RON\\)"))
    assertTrue(pdfAscii.contains("INSURANCE SUMMARY CARD"))
    assertTrue(pdfAscii.contains("60-Day Validated Window"))
  }

  @Test
  fun `backup protection engine detects no-money-down scam risks and scores title hold vs guarantor reserve`() {
    val zeroDownListing = CarListing(
      id = "car_zero_down",
      title = "Ford Fusion Hybrid",
      year = 2020L,
      price = 18000L,
      vin = "3FA6P0LU1LR123456",
      sellerName = "Morgan",
      sellerVerified = true,
      allowZeroDepositPlan = true,
      installmentCadences = listOf("Every 2 Weeks", "Monthly")
    )

    // 1. Default Full Anti-Scam Shield with Seller Holding Title Until Payoff
    val fullDraft = BackupProtectionEngine.defaultDraftForListing(zeroDownListing)
    assertEquals(0L, fullDraft.downPaymentUsd)
    assertEquals("Every 2 Weeks", fullDraft.paymentCadence)
    assertEquals(TitleSecurityMode.HOLD_TITLE_UNTIL_PAYOFF, fullDraft.titleSecurityMode)

    val fullAssessment = BackupProtectionEngine.assessProtection(
      listing = zeroDownListing,
      isSellerVerified = true,
      draft = fullDraft
    )
    assertEquals(100, fullAssessment.protectionScore)
    assertEquals(ProtectionGrade.FULL_SHIELD, fullAssessment.grade)
    assertTrue(fullAssessment.redFlags.isEmpty())

    // 2. Unsecured title transfer with $0 down and no guarantor/reserve triggers scam red flag
    val unsecuredTransferDraft = fullDraft.copy(
      titleSecurityMode = TitleSecurityMode.TRANSFER_WITH_GUARANTOR_RESERVE,
      guarantorName = "",
      reserveBufferUsd = 0L,
      requireSafeBankOrPoliceMeetup = false
    )
    val riskyAssessment = BackupProtectionEngine.assessProtection(
      listing = zeroDownListing.copy(vin = null, sellerVerified = false),
      isSellerVerified = false,
      draft = unsecuredTransferDraft
    )
    assertEquals(ProtectionGrade.NEEDS_SAFEGUARDS, riskyAssessment.grade)
    assertTrue(riskyAssessment.hasCriticalRedFlags)
    assertTrue(riskyAssessment.redFlags.any { it.contains("no backup guarantor") })
    assertTrue(riskyAssessment.redFlags.any { it.contains("bank/police meetup lock disabled") })

    // 3. Adding a named Backup Guarantor + $1,000 Reserve Buffer restores Full Shield
    val backedDraft = fullDraft.copy(
      titleSecurityMode = TitleSecurityMode.TRANSFER_WITH_GUARANTOR_RESERVE,
      guarantorName = "Jordan Lee",
      guarantorRelationship = "Co-Signer",
      reserveBufferUsd = 1000L
    )
    val backedAssessment = BackupProtectionEngine.assessProtection(
      listing = zeroDownListing,
      isSellerVerified = true,
      draft = backedDraft
    )
    assertEquals(100, backedAssessment.protectionScore)
    assertEquals(ProtectionGrade.FULL_SHIELD, backedAssessment.grade)
  }

  @Test
  fun `backup protection PDF exporter builds valid PDF agreement with clauses and audit score`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val listing = CarListing(
      id = "car_bpp_pdf",
      title = "Chevrolet Malibu LT",
      year = 2021L,
      price = 19500L,
      vin = "1G1ZD5ST4MF098765",
      sellerName = "Morgan",
      sellerVerified = true,
      allowZeroDepositPlan = true
    )
    val draft = BackupProtectionDraft(
      listingId = listing.id,
      downPaymentUsd = 0L,
      monthlyPaymentUsd = 542L,
      termMonths = 36,
      paymentCadence = "Monthly",
      titleSecurityMode = TitleSecurityMode.TRANSFER_WITH_GUARANTOR_RESERVE,
      guarantorName = "Taylor Guarantor",
      guarantorRelationship = "Family Co-Signer",
      reserveBufferUsd = 1000L,
      cureGraceDays = 7,
      voluntaryReturnWindowDays = 14,
      customNote = "Meetup at local Chase bank branch."
    )
    val assessment = BackupProtectionEngine.assessProtection(listing, isSellerVerified = true, draft = draft)
    val doc = BackupProtectionEngine.buildDocument(
      listing = listing,
      isSellerVerified = true,
      buyerName = "Alex Buyer",
      sellerName = "Morgan",
      draft = draft,
      assessment = assessment,
      nowMillis = 1700000000000L
    )
    assertTrue(doc.agreementCode.startsWith("LLC-BPP-"))
    assertEquals(5, doc.clauses.size)
    assertTrue(doc.guarantorSummary.contains("Taylor Guarantor"))

    val pdfFile = BackupProtectionPdfExporter.createPdfFile(context, doc)
    try {
      assertTrue(pdfFile.exists())
      assertTrue(pdfFile.length() > 150L)
      val header = pdfFile.inputStream().use { stream ->
        val bytes = ByteArray(5)
        stream.read(bytes)
        String(bytes, Charsets.US_ASCII)
      }
      assertEquals("%PDF-", header)
    } finally {
      pdfFile.delete()
    }

    val fallbackOut = java.io.ByteArrayOutputStream()
    BackupProtectionPdfExporter.writeFallbackPdf14(doc, fallbackOut)
    val pdfAscii = fallbackOut.toString(Charsets.US_ASCII.name())
    assertTrue(pdfAscii.startsWith("%PDF-1.4"))
    assertTrue(pdfAscii.contains("BACKUP PROTECTION AGREEMENT"))
    assertTrue(pdfAscii.contains("Taylor Guarantor"))
    assertTrue(pdfAscii.contains("Cure Grace: 7 Days"))
    assertTrue(pdfAscii.contains("Voluntary Return Window: 14 Days"))
  }

  @Test
  fun `escrow deposit progress tracker advances across all 4 pre-signing stages and stops pulsing on completion`() {
    val listing = CarListing(
      id = "car_escrow_track",
      title = "Toyota Rav4 XLE",
      year = 2022L,
      price = 26000L,
      vin = "2T3P1RFV8NW123456",
      sellerName = "Morgan",
      sellerVerified = true,
      allowZeroDepositPlan = true
    )

    // Stage 0 -> 0%: Unsecured transfer with $0 down, no reserve/guarantor, and safety checks off
    val unconfiguredDraft = BackupProtectionDraft(
      listingId = listing.id,
      downPaymentUsd = 0L,
      titleSecurityMode = TitleSecurityMode.TRANSFER_WITH_GUARANTOR_RESERVE,
      guarantorName = "",
      reserveBufferUsd = 0L,
      requireSellerTitleAndVinCheck = false,
      requireBuyerIdAndInsuranceCheck = false,
      requireSafeBankOrPoliceMeetup = false,
      buyerEscrowDepositReady = false
    )
    val stage0 = BackupProtectionEngine.computeEscrowDepositProgress(listing, unconfiguredDraft, null)
    assertEquals(0, stage0.completedStages)
    assertEquals(0.0f, stage0.progressFraction, 0.001f)
    assertTrue(stage0.isActivePulsing)
    assertFalse(stage0.isCompleted)
    assertTrue(stage0.steps[0].isCurrent)

    // Stage 1 -> 25%: Reserve buffer configured, checks still pending
    val stage1Draft = unconfiguredDraft.copy(reserveBufferUsd = 500L)
    val stage1 = BackupProtectionEngine.computeEscrowDepositProgress(listing, stage1Draft, null)
    assertEquals(1, stage1.completedStages)
    assertEquals(0.25f, stage1.progressFraction, 0.001f)
    assertTrue(stage1.isActivePulsing)
    assertTrue(stage1.steps[0].isCompleted)
    assertTrue(stage1.steps[1].isCurrent)

    // Stage 2 -> 50%: Default draft with terms & mutual ID/VIN checks active, deposit not marked ready yet
    val defaultDraft = BackupProtectionEngine.defaultDraftForListing(listing)
    val stage2 = BackupProtectionEngine.computeEscrowDepositProgress(listing, defaultDraft, null)
    assertEquals(2, stage2.completedStages)
    assertEquals(0.50f, stage2.progressFraction, 0.001f)
    assertTrue(stage2.isActivePulsing)
    assertFalse(stage2.buyerDepositReady)
    assertTrue(stage2.steps[2].isCurrent)

    // Stage 3 -> 75%: Buyer toggles Deposit Ready in pre-signing chat (or confirms first party)
    val stage3Draft = defaultDraft.copy(buyerEscrowDepositReady = true)
    val pendingSellerSale = VehicleSaleConfirmation(
      id = "car_escrow_track_buyer",
      listingId = listing.id,
      agreedPriceUsd = 26000L,
      paymentMethod = "Certified Escrow",
      status = "pending_seller",
      buyerConfirmed = true,
      sellerConfirmed = false
    )
    val stage3FromToggle = BackupProtectionEngine.computeEscrowDepositProgress(listing, stage3Draft, null)
    assertEquals(3, stage3FromToggle.completedStages)
    assertEquals(0.75f, stage3FromToggle.progressFraction, 0.001f)
    assertTrue(stage3FromToggle.isActivePulsing)
    assertTrue(stage3FromToggle.buyerDepositReady)
    assertTrue(stage3FromToggle.steps[3].isCurrent)

    val stage3FromPending = BackupProtectionEngine.computeEscrowDepositProgress(listing, defaultDraft, pendingSellerSale)
    assertEquals(3, stage3FromPending.completedStages)
    assertEquals(0.75f, stage3FromPending.progressFraction, 0.001f)
    assertEquals("Waiting Seller Sign-Off", stage3FromPending.stageLabel)

    // Cancelled confirmation does NOT keep deposit ready from stale buyerConfirmed
    val cancelledSale = pendingSellerSale.copy(status = "cancelled")
    val afterCancel = BackupProtectionEngine.computeEscrowDepositProgress(listing, defaultDraft, cancelledSale)
    assertEquals(2, afterCancel.completedStages)
    assertEquals(0.50f, afterCancel.progressFraction, 0.001f)

    // Stage 4 -> 100%: Dual-confirmed sale stops pulsing and marks complete
    val completedSale = pendingSellerSale.copy(
      status = "completed",
      sellerConfirmed = true,
      certificateCode = "LLC-SALE-ESCROW-123"
    )
    val stage4 = BackupProtectionEngine.computeEscrowDepositProgress(listing, defaultDraft, completedSale)
    assertEquals(4, stage4.completedStages)
    assertEquals(1.0f, stage4.progressFraction, 0.001f)
    assertFalse(stage4.isActivePulsing)
    assertTrue(stage4.isCompleted)
    assertTrue(stage4.steps.all { it.isCompleted && !it.isCurrent })
  }

  @Test
  fun `secondary title holder supports joint co-owner, TOD beneficiary, and guardian custody hold with free zero-dollar fee`() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. Joint Co-Owner (Adult)
    val jointHolder = SecondaryTitleHolder(
      enabled = true,
      fullName = "Taylor Lee",
      relationship = "Spouse / Partner",
      isMinorOrChild = false,
      vestingMode = SecondaryTitleVestingMode.JOINT_CO_OWNER,
      jointJoiner = "OR"
    )
    assertTrue(jointHolder.isValid)
    assertEquals("Taylor Lee · Spouse / Partner · Joint Co-Owner (OR)", jointHolder.displaySummary)

    // 2. Minor Child Guardian Custody Hold
    val childGuardianHolder = SecondaryTitleHolder(
      enabled = true,
      fullName = "Sammy Lee",
      relationship = "Child / Minor",
      isMinorOrChild = true,
      vestingMode = SecondaryTitleVestingMode.GUARDIAN_HOLD,
      custodianName = "Taylor Lee"
    )
    assertTrue(childGuardianHolder.isValid)
    assertEquals(
      "Sammy Lee · Child / Minor (Minor Child) · Guardian Hold (Cust.: Taylor Lee)",
      childGuardianHolder.displaySummary
    )

    // 3. Minor Child TOD Beneficiary
    val todHolder = SecondaryTitleHolder(
      enabled = true,
      fullName = "Jordan Jr.",
      relationship = "Child / Minor",
      isMinorOrChild = true,
      vestingMode = SecondaryTitleVestingMode.TOD_BENEFICIARY
    )
    assertEquals(
      "Jordan Jr. · Child / Minor (Minor Child) · TOD Beneficiary",
      todHolder.displaySummary
    )

    // 4. Minor Title Legal Guidance across States
    assertEquals(
      "California DMV allows minor child on title with parent/guardian signature on REG 343; Transfer-on-Death (TOD) or joint 'OR' vesting recommended.",
      JurisdictionRegistrationEngine.minorOwnershipAdvisory("CA", childGuardianHolder)
    )
    assertEquals(
      "Texas DMV requires adult co-owner or custodian co-signature (Form 130-U) for minor title holders under 18.",
      JurisdictionRegistrationEngine.minorOwnershipAdvisory("TX", childGuardianHolder)
    )
    assertEquals(
      "Louisiana OMV requires notarized parent/guardian concurrence or Act of Donation for minor child title registration.",
      JurisdictionRegistrationEngine.minorOwnershipAdvisory("LA", childGuardianHolder)
    )
    assertEquals(
      "Washington DOL permits minor child title with parent/guardian co-signature on title application TD-420-001.",
      JurisdictionRegistrationEngine.minorOwnershipAdvisory("WA", childGuardianHolder)
    )
    assertEquals(
      "New York DMV requires parent/guardian consent (MV-82) for minor child title; joint custodian hold advised.",
      JurisdictionRegistrationEngine.minorOwnershipAdvisory("NY", childGuardianHolder)
    )

    // 5. Zero-dollar fee invariant ($0 free local feature)
    val listing = CarListing(
      id = "car_family_title",
      title = "Toyota Sienna XLE",
      year = 2022L,
      price = 32000L,
      city = "Plano, TX",
      vin = "5TDFZ3DC4NS123456",
      sellerName = "Alex"
    )
    val draftWithout = JurisdictionRegistrationEngine.defaultDraftForListing(listing)
    val breakdownWithout = JurisdictionRegistrationEngine.calculateBreakdown(listing.price, draftWithout)

    val draftWithChild = draftWithout.copy(secondaryHolder = childGuardianHolder)
    val breakdownWithChild = JurisdictionRegistrationEngine.calculateBreakdown(listing.price, draftWithChild)

    // Fee must be exactly equal ($0 added for secondary title holder)
    assertEquals(breakdownWithout.totalEstimatedClosingFeesUsd, breakdownWithChild.totalEstimatedClosingFeesUsd)
    assertEquals(childGuardianHolder.displaySummary, breakdownWithChild.secondaryHolderSummary)
    assertTrue(breakdownWithChild.checklistItems.any { it.contains("Secondary Title Holder ($0 Free Local)") })
    assertTrue(breakdownWithChild.checklistItems.any { it.contains("Minor / Family Title Rule (TX)") })

    // 6. Printable PDF document includes secondary title holder and writes valid PDF
    val doc = JurisdictionRegistrationEngine.buildPrintableTransitDocument(
      listing = listing,
      saleConfirmation = null,
      transitPass = null,
      buyerName = "Morgan Buyer",
      sellerName = "Alex",
      draft = draftWithChild,
      breakdown = breakdownWithChild,
      nowMillis = 1700000000000L
    )
    assertEquals(childGuardianHolder.displaySummary, doc.secondaryHolderSummary)
    assertEquals("Guardian Hold", doc.secondaryHolderVestingLabel)
    assertTrue(doc.secondaryHolderAdvisoryNote?.contains("Texas DMV requires adult co-owner") == true)

    val pdfFile = PrintableTransitPassPdfExporter.createPdfFile(context, doc)
    try {
      assertTrue(pdfFile.exists())
      assertTrue(pdfFile.length() > 150L)
    } finally {
      pdfFile.delete()
    }

    val fallbackOut = java.io.ByteArrayOutputStream()
    PrintableTransitPassPdfExporter.writeFallbackPdf14(doc, fallbackOut)
    val pdfAscii = fallbackOut.toString(Charsets.US_ASCII.name())
    assertTrue(pdfAscii.contains("Secondary Title Holder"))
    assertTrue(pdfAscii.contains("Sammy Lee"))
    assertTrue(pdfAscii.contains("Taylor Lee"))
    assertTrue(pdfAscii.contains("Texas DMV"))

    // 7. Chat summary includes secondary title holder
    val chatSummary = JurisdictionRegistrationEngine.formatChatSummary(
      vehicleTitle = "2022 Toyota Sienna XLE",
      draft = draftWithChild,
      breakdown = breakdownWithChild
    )
    assertTrue(chatSummary.contains("Secondary Title Holder: Sammy Lee"))
  }

  @org.junit.Test
  fun testAuctionRepository_biddingAndAntiSnipingClockExtension() {
    runBlocking {
      val repo = AuctionRepository()
      val initialTesla = repo.getAuction("auction_tesla_m3")!!
      assertEquals("auction_tesla_m3", initialTesla.id)
      assertEquals(32250L, initialTesla.currentHighBidUsd)
      assertEquals(32500L, initialTesla.minNextBidUsd)
      assertTrue(initialTesla.isReserveMet)

      // Bidding below min increment should fail
      val invalidBidResult = repo.placeBid(
        auctionId = "auction_tesla_m3",
        bidderId = "test_bidder_1",
        bidderName = "Jordan Buyer",
        amountUsd = 32300L
      )
      assertTrue(invalidBidResult.isFailure)

      // Valid bid should succeed and update high bidder
      val validBidResult = repo.placeBid(
        auctionId = "auction_tesla_m3",
        bidderId = "test_bidder_1",
        bidderName = "Jordan Buyer",
        amountUsd = 33000L
      )
      assertTrue(validBidResult.isSuccess)
      val (updatedAuction, antiSnipingTriggered) = validBidResult.getOrThrow()
      assertEquals(33000L, updatedAuction.currentHighBidUsd)
      assertEquals("test_bidder_1", updatedAuction.highBidderId)
      assertEquals("Jordan Buyer", updatedAuction.highBidderName)
      assertEquals(17, updatedAuction.totalBidsCount)
      assertFalse(antiSnipingTriggered)

      // Test anti-sniping trigger on porsche rapid auction
      val porsche = repo.getAuction("auction_porsche_rapid")!!
      val now = System.currentTimeMillis()
      val porscheNearEnd = porsche.copy(endTimeMillis = now + 45_000L)
      repo.hostAuction(porscheNearEnd)

      val snipeBid = repo.placeBid(
        auctionId = "auction_porsche_rapid",
        bidderId = "fast_bidder",
        bidderName = "Speedy B.",
        amountUsd = porscheNearEnd.minNextBidUsd
      )
      assertTrue(snipeBid.isSuccess)
      val (snipedAuction, snipeTriggered) = snipeBid.getOrThrow()
      assertTrue(snipeTriggered)
      assertTrue(snipedAuction.endTimeMillis >= now + 115_000L)
    }
  }

  @org.junit.Test
  fun testAuctionRepository_inPersonMeetupRsvpAndPaddle() {
    runBlocking {
      val repo = AuctionRepository()
      val meetup = repo.getAuction("auction_f150_meetup")!!
      assertEquals(AuctionType.IN_PERSON_MEETUP, meetup.auctionType)
      assertEquals("Presidio Car Paddock & Meetup Grounds", meetup.venueName)
      assertFalse(meetup.isUserAttendee("new_buyer_morgan"))

      // RSVP attendee
      val rsvpResult = repo.rsvpAttendee(
        auctionId = "auction_f150_meetup",
        userId = "new_buyer_morgan",
        displayName = "Morgan Reese"
      )
      assertTrue(rsvpResult.isSuccess)
      val attendee = rsvpResult.getOrThrow()
      assertEquals("new_buyer_morgan", attendee.userId)
      assertEquals("Morgan Reese", attendee.displayName)
      assertTrue(attendee.paddleNumber >= 100)

      val updatedMeetup = repo.getAuction("auction_f150_meetup")!!
      assertTrue(updatedMeetup.isUserAttendee("new_buyer_morgan"))
      assertEquals(attendee.paddleNumber, updatedMeetup.userPaddleNumber("new_buyer_morgan"))
    }
  }

  @org.junit.Test
  fun testAuctionTaxCompliance_stateCityCountyCalculations() {
    val listing = CarListing(
      id = "auction_sf_car",
      title = "2023 Tesla Model 3 Long Range",
      price = 32000L,
      city = "San Francisco, CA"
    )
    val draft = JurisdictionRegistrationEngine.defaultDraftForListing(listing)
    val breakdown = JurisdictionRegistrationEngine.calculateBreakdown(32000L, draft)

    assertEquals("CA", breakdown.stateRule.stateCode)
    assertEquals("San Francisco County", breakdown.countyRule.countyName)
    assertEquals(8.625, breakdown.combinedTaxPercent, 0.001)
    assertEquals(2760L, breakdown.estimatedSalesTaxUsd)
    assertEquals(27L, breakdown.titleOrReplacementFeeUsd)
    assertEquals(69L, breakdown.stateRegistrationFeeUsd)
    assertEquals(44L, breakdown.countyAndCityLocalFeeUsd)

    assertEquals(25L, breakdown.transitPermitFeeUsd)

    val totalClosing = breakdown.totalEstimatedClosingFeesUsd
    assertEquals(2925L, totalClosing)
    assertEquals(34925L, 32000L + totalClosing)
  }

  @Test
  fun testMapViewHelpers_pinStatusCompactPriceAndVerifiedHues() {
    val valueCar = CarListing(id = "c_val", price = 24500L, fuelType = "Gasoline")
    val luxuryCar = CarListing(id = "c_lux", price = 42000L, fuelType = "Gasoline")

    // Priority: SELECTED > VERIFIED_SELLER > GREAT_VALUE (<= $25k) > STANDARD
    assertEquals(
      MapPinStatus.SELECTED,
      MapViewHelpers.resolvePinStatus(car = valueCar, isSelected = true, isSellerVerified = true)
    )
    assertEquals(
      MapPinStatus.VERIFIED_SELLER,
      MapViewHelpers.resolvePinStatus(car = valueCar, isSelected = false, isSellerVerified = true)
    )
    assertEquals(
      MapPinStatus.GREAT_VALUE,
      MapViewHelpers.resolvePinStatus(car = valueCar, isSelected = false, isSellerVerified = false)
    )
    assertEquals(
      MapPinStatus.STANDARD,
      MapViewHelpers.resolvePinStatus(car = luxuryCar, isSelected = false, isSellerVerified = false)
    )

    // Compact price badge formatting
    assertEquals("$950", MapViewHelpers.formatCompactPinPrice(950L))
    assertEquals("$30k", MapViewHelpers.formatCompactPinPrice(30000L))
    assertEquals("$24.5k", MapViewHelpers.formatCompactPinPrice(24500L))
    assertEquals("$125k", MapViewHelpers.formatCompactPinPrice(125000L))

    // Marker hues respect selected & verified seller priority
    assertEquals(
      BitmapDescriptorFactory.HUE_RED,
      MapViewHelpers.markerHueForCar("Gasoline", isSelected = true, isSellerVerified = true)
    )
    assertEquals(
      BitmapDescriptorFactory.HUE_AZURE,
      MapViewHelpers.markerHueForCar("Gasoline", isSelected = false, isSellerVerified = true)
    )
    assertEquals(
      BitmapDescriptorFactory.HUE_ORANGE,
      MapViewHelpers.markerHueForCar("Gasoline", isSelected = false, isSellerVerified = false)
    )
  }

  @Test
  fun testMapClusteringEngine_clustersDenseUrbanListingsSplitsOnZoomAndFansCoLocatedPins() {
    val urbanItems = listOf(
      // Tight downtown SF group (3 listings)
      ListingWithDistance(
        listing = CarListing(
          id = "sf_1",
          sellerId = "seller_v1",
          sellerVerified = true,
          price = 28500L,
          latitude = 37.7749,
          longitude = -122.4194
        ),
        distanceMiles = 0.5
      ),
      ListingWithDistance(
        listing = CarListing(
          id = "sf_2",
          sellerId = "seller_u2",
          sellerVerified = false,
          price = 18200L,
          latitude = 37.7795,
          longitude = -122.4140
        ),
        distanceMiles = 0.8
      ),
      ListingWithDistance(
        listing = CarListing(
          id = "sf_3",
          sellerId = "seller_v3",
          sellerVerified = false,
          price = 23900L,
          latitude = 37.7810,
          longitude = -122.4110
        ),
        distanceMiles = 1.0
      ),
      // Farther South Bay outlier (~35 miles away)
      ListingWithDistance(
        listing = CarListing(
          id = "sj_1",
          sellerId = "seller_sj",
          sellerVerified = false,
          price = 34000L,
          latitude = 37.3382,
          longitude = -121.8863
        ),
        distanceMiles = 42.0
      )
    )

    // 1. At city overview zoom (10.5f), the 3 SF cars merge into 1 cluster while San Jose remains single
    val overviewNodes = MapClusteringEngine.clusterListings(
      items = urbanItems,
      zoomLevel = 10.5f,
      verifiedSellerIds = setOf("seller_v3")
    )
    val sfCluster = overviewNodes.filterIsInstance<MapClusterNode.Cluster>().single()
    val sjSingle = overviewNodes.filterIsInstance<MapClusterNode.Single>().single()
    assertEquals(3, sfCluster.items.size)
    assertEquals(18200L, sfCluster.minPriceUsd)
    assertEquals(2, sfCluster.verifiedCount)
    assertFalse(sfCluster.isCoLocated)
    assertEquals("sj_1", sjSingle.item.listing.id)

    // 2. Tapping cluster computes a zoom level that splits the cluster cleanly
    val splitZoom = MapClusteringEngine.computeClusterFocusZoom(sfCluster, currentZoom = 10.5f)
    assertTrue(splitZoom > 12.0f)
    val zoomedNodes = MapClusteringEngine.clusterListings(
      items = urbanItems,
      zoomLevel = MapClusteringEngine.STREET_UNCLUSTER_ZOOM,
      verifiedSellerIds = setOf("seller_v3")
    )
    assertEquals(4, zoomedNodes.filterIsInstance<MapClusterNode.Single>().size)
    assertEquals(0, zoomedNodes.filterIsInstance<MapClusterNode.Cluster>().size)

    // 3. Co-located cars at identical coordinates merge below street zoom and fan out in a ring at street zoom
    val identicalCoords = listOf(
      ListingWithDistance(CarListing(id = "dup_1", price = 19000L, latitude = 32.9483, longitude = -96.7299), 0.1),
      ListingWithDistance(CarListing(id = "dup_2", price = 21500L, latitude = 32.9483, longitude = -96.7299), 0.1)
    )
    val dupCluster = MapClusteringEngine.clusterListings(identicalCoords, zoomLevel = 12.5f)
      .filterIsInstance<MapClusterNode.Cluster>()
      .single()
    assertTrue(dupCluster.isCoLocated)
    val coLocatedFocusZoom = MapClusteringEngine.computeClusterFocusZoom(dupCluster, currentZoom = 12.5f)
    assertTrue(coLocatedFocusZoom >= MapClusteringEngine.STREET_UNCLUSTER_ZOOM)

    val fannedPins = MapClusteringEngine.clusterListings(identicalCoords, zoomLevel = coLocatedFocusZoom)
      .filterIsInstance<MapClusterNode.Single>()
    assertEquals(2, fannedPins.size)
    assertTrue(fannedPins.all { it.isSpreadPin })
    assertFalse(
      fannedPins[0].latitude == fannedPins[1].latitude &&
        fannedPins[0].longitude == fannedPins[1].longitude
    )
  }

  @Test
  fun testGigWorkEngine_compatibilityBuyoutMilestonesExploreFilterAndPdfExport() {
    val hybridSedan = CarListing(
      id = "gig_prius",
      title = "Toyota Prius LE",
      make = "Toyota",
      model = "Prius",
      year = 2022L,
      price = 18000L,
      bodyType = "Sedan",
      fuelType = "Hybrid",
      mpgCombined = 52L,
      city = "San Francisco, CA",
      sellerName = "Alex Kim",
      gigWorkEligible = true,
      gigPlatforms = listOf("Rideshare", "Food Delivery", "Package Courier"),
      allowRentToOwnZeroDown = true,
      allowZeroDepositPlan = true,
      installmentCadences = listOf("Weekly", "Every 2 Weeks")
    )
    val twoDoorCoupe = CarListing(
      id = "gig_coupe",
      title = "Ford Mustang",
      make = "Ford",
      model = "Mustang",
      year = 2021L,
      price = 22000L,
      bodyType = "Coupe",
      fuelType = "Gasoline",
      gigWorkEligible = false,
      allowZeroDepositPlan = true
    )

    // 1. Platform compatibility checks
    val sedanQuals = GigWorkEngine.evaluatePlatformCompatibility(hybridSedan, referenceYear = 2026)
    assertTrue(sedanQuals.all { it.vehicleQualified && it.sellerAuthorized })

    val coupeQuals = GigWorkEngine.evaluatePlatformCompatibility(twoDoorCoupe, referenceYear = 2026)
    val coupeRideshare = coupeQuals.first { it.platform == GigPlatformType.RIDESHARE }
    val coupeDelivery = coupeQuals.first { it.platform == GigPlatformType.FOOD_DELIVERY }
    assertFalse(coupeRideshare.vehicleQualified)
    assertTrue(coupeDelivery.vehicleQualified)

    // 2. Rent-to-Own ($0 down, Weekly, 78 wks, 60% buyout equity credit)
    val rtoDraft = GigAgreementDraft(
      listingId = hybridSedan.id,
      selectedPlatforms = setOf(GigPlatformType.RIDESHARE, GigPlatformType.FOOD_DELIVERY),
      mode = GigAgreementMode.RENT_TO_OWN,
      cadence = GigPaymentCadence.WEEKLY,
      termWeeks = 78,
      weeklyMileageCap = 850,
      buyoutEquityCreditPercent = 60,
      customDriverNote = "Evening Uber & DoorDash shifts"
    )
    val rtoBreakdown = GigWorkEngine.calculateBreakdown(hybridSedan, rtoDraft)
    assertEquals(0L, rtoBreakdown.downPaymentUsd)
    assertEquals(78, rtoBreakdown.totalPeriods)
    assertTrue(rtoBreakdown.perPeriodPaymentUsd in 240L..265L)
    assertEquals(3, rtoBreakdown.milestones.size) // 12, 26, 52 wks
    val m26 = rtoBreakdown.milestones.first { it.weeksElapsed == 26 }
    assertEquals(m26.totalPaidUsd * 60L / 100L, m26.equityCreditedUsd)
    assertEquals(hybridSedan.price - m26.equityCreditedUsd, m26.remainingBuyoutUsd)

    // 3. Purchase Split ($0 down, Biweekly, 52 wks, 100% principal)
    val splitDraft = rtoDraft.copy(
      mode = GigAgreementMode.PURCHASE_SPLIT,
      cadence = GigPaymentCadence.BIWEEKLY,
      termWeeks = 52
    )
    val splitBreakdown = GigWorkEngine.calculateBreakdown(hybridSedan, splitDraft)
    assertEquals(0L, splitBreakdown.downPaymentUsd)
    assertEquals(26, splitBreakdown.totalPeriods)
    assertEquals(100, splitBreakdown.buyoutEquityCreditPercent)
    assertEquals(18000L, splitBreakdown.totalScheduledUsd)
    val splitEnd = splitBreakdown.milestones.first { it.weeksElapsed == 52 }
    assertEquals(0L, splitEnd.remainingBuyoutUsd)

    // 4. Explore filters match gig-ready and platform sub-filter accurately
    val loc = LocationFilterState(limitByRadius = false)
    val onlyGigFilter = ExploreFilterState(onlyGigZeroDown = true, gigPlatformFilter = "Rideshare")
    assertTrue(matchesExploreFilters(hybridSedan, 5.0, loc, onlyGigFilter))
    assertFalse(matchesExploreFilters(twoDoorCoupe, 5.0, loc, onlyGigFilter))

    val courierOnlyFilter = ExploreFilterState(onlyGigZeroDown = true, gigPlatformFilter = "Package Courier")
    assertTrue(matchesExploreFilters(hybridSedan, 5.0, loc, courierOnlyFilter))
    assertTrue(matchesExploreFilters(twoDoorCoupe, 5.0, loc, courierOnlyFilter))

    // 5. Chat summary & PDF 1.4 export
    val chatMsg = GigWorkEngine.formatChatSummary(hybridSedan, rtoDraft, rtoBreakdown)
    assertTrue(chatMsg.contains("$0 deposit"))
    assertTrue(chatMsg.contains("Rideshare"))
    assertTrue(chatMsg.length <= 950)

    val doc = GigWorkEngine.buildProposalDocument(
      listing = hybridSedan,
      buyerName = "Jordan Lee",
      sellerName = hybridSedan.sellerName,
      draft = rtoDraft,
      breakdown = rtoBreakdown,
      nowMillis = 17000012345L
    )
    val out = java.io.ByteArrayOutputStream()
    GigProposalPdfExporter.writeFallbackPdf14(doc, out)
    val pdfString = out.toString(Charsets.US_ASCII.name())
    assertTrue(pdfString.startsWith("%PDF-1.4"))
    assertTrue(pdfString.contains("LLC-GIG-"))
    assertTrue(pdfString.contains("Toyota Prius LE"))
  }

  @Test
  fun `first-time MSO title compliance engine builds state county city requirements and verifies readiness states`() {
    val laReqs = FirstTimeTitleComplianceEngine.buildRequirementsForJurisdiction(
      stateCode = "LA",
      countyName = "Orleans Parish",
      cityName = "New Orleans"
    )
    assertEquals(7, laReqs.size)
    assertTrue(laReqs.any { it.tier == TitleComplianceTier.MSO_FEDERAL && it.id == "mso_original_chain" })
    assertTrue(laReqs.any { it.tier == TitleComplianceTier.STATE && it.formOrCodeRef.contains("DPSMV 1799") })
    assertTrue(laReqs.any { it.tier == TitleComplianceTier.COUNTY && it.title.contains("Orleans Parish") })
    assertTrue(laReqs.any { it.tier == TitleComplianceTier.CITY && it.title.contains("New Orleans") })

    val nyReqs = FirstTimeTitleComplianceEngine.buildRequirementsForJurisdiction(
      stateCode = "NY",
      countyName = "New York County",
      cityName = "New York"
    )
    assertTrue(nyReqs.any { it.tier == TitleComplianceTier.STATE && it.formOrCodeRef.contains("MV-82") })
    assertTrue(nyReqs.any { it.tier == TitleComplianceTier.CITY && it.guidance.contains("10 days") })

    // 1. Default prep starts as DRAFT (0/7)
    val draft = FirstTimeTitleComplianceEngine.createDefaultPrep(
      sellerId = "seller_1",
      cityLabel = "San Francisco, CA"
    )
    assertEquals("CA", draft.stateCode)
    assertEquals("San Francisco County", draft.countyName)
    assertEquals("San Francisco", draft.cityName)
    assertEquals(TitleReadinessStatus.DRAFT.key, draft.readinessStatus)
    assertEquals(0, draft.verifiedCount)
    assertEquals(7, draft.totalCount)

    // 2. Changing state resets County and City to valid defaults & recalculates fees
    val caEval = FirstTimeTitleComplianceEngine.evaluate(draft)
    val txPrep = FirstTimeTitleComplianceEngine.changeState(draft, "TX")
    val txEval = FirstTimeTitleComplianceEngine.evaluate(txPrep)
    assertEquals("TX", txPrep.stateCode)
    assertTrue(txPrep.countyName.isNotBlank() && txPrep.countyName != "San Francisco County")
    assertTrue(txPrep.cityName.isNotBlank() && txPrep.cityName != "San Francisco")
    assertTrue(txEval.estimatedFirstTimeFeesUsd != caEval.estimatedFirstTimeFeesUsd)

    // 3. Partial checks move status to IN_PROGRESS & track per-tier completion
    val partial = FirstTimeTitleComplianceEngine.normalizePrep(
      draft.copy(
        msoNumberHint = "992140",
        completedItemIds = listOf("mso_original_chain", "vin_fmvss_safety_label", "federal_odometer_bill_of_sale"),
        itemNotes = mapOf("mso_original_chain" to "Verified physical MSO")
      )
    )
    assertEquals(TitleReadinessStatus.IN_PROGRESS.key, partial.readinessStatus)
    assertEquals(3, partial.verifiedCount)
    val partialEval = FirstTimeTitleComplianceEngine.evaluate(partial)
    assertTrue(partialEval.tierVerified(TitleComplianceTier.MSO_FEDERAL))
    assertFalse(partialEval.tierVerified(TitleComplianceTier.STATE))

    // 4. All 7 checks verified -> VERIFIED_READY
    val allIds = FirstTimeTitleComplianceEngine.buildRequirementsForJurisdiction(
      draft.stateCode,
      draft.countyName,
      draft.cityName
    ).map { it.id }
    val verifiedReady = FirstTimeTitleComplianceEngine.normalizePrep(
      partial.copy(completedItemIds = allIds)
    )
    assertEquals(TitleReadinessStatus.VERIFIED_READY.key, verifiedReady.readinessStatus)
    assertEquals(7, verifiedReady.verifiedCount)

    val msoListing = CarListing(
      id = "car_mso_99",
      title = "2025 Rivian R2",
      firstTimeMsoTitle = true,
      titlePrepStatus = verifiedReady.readinessStatus,
      titlePrepVerifiedCount = verifiedReady.verifiedCount,
      titlePrepTotalCount = verifiedReady.totalCount,
      titlePrepJurisdiction = verifiedReady.jurisdictionLabel()
    )
    assertTrue(msoListing.isFirstTimeTitleVerifiedReady())
    assertEquals("1st-Time MSO Title Verified (7/7)", msoListing.titlePrepBadgeLabel())
  }

  @Test
  fun `out-of-state and import compliance engine builds requirements and verifies readiness`() {
    val outStateReqs = OutStateImportComplianceEngine.buildRequirements(
      transferType = TransferType.OUT_OF_STATE,
      stateCode = "CA",
      countyName = "San Francisco County",
      cityName = "San Francisco"
    )
    assertEquals(5, outStateReqs.size)
    assertTrue(outStateReqs.any { it.id == "outstate_vin_inspection" })
    assertTrue(outStateReqs.any { it.id == "outstate_smog_emissions" })

    val importReqs = OutStateImportComplianceEngine.buildRequirements(
      transferType = TransferType.IMPORTED,
      stateCode = "CA",
      countyName = "Los Angeles County",
      cityName = "Los Angeles"
    )
    assertEquals(5, importReqs.size)
    assertTrue(importReqs.any { it.id == "import_epa_3520_1" })
    assertTrue(importReqs.any { it.id == "import_dot_hs_7" })

    val draftPrep = OutStateImportComplianceEngine.createDefaultPrep(
      userId = "seller_1",
      transferType = TransferType.IMPORTED,
      sourceStateOrCountry = "Japan (JDM)",
      cityLabel = "Los Angeles, Los Angeles County, CA",
      vehicleTitle = "1999 Nissan Skyline GT-R"
    )
    assertEquals(TransferType.IMPORTED.key, draftPrep.transferType)
    assertEquals(TitleReadinessStatus.DRAFT.key, draftPrep.readinessStatus)
    assertEquals(0, draftPrep.verifiedCount)
    assertEquals(5, draftPrep.totalCount)

    val allIds = importReqs.map { it.id }
    val readyPrep = OutStateImportComplianceEngine.normalizePrep(
      draftPrep.copy(
        completedItemIds = allIds,
        vinInspected = true,
        emissionsOrEpaCleared = true
      )
    )
    assertEquals(TitleReadinessStatus.VERIFIED_READY.key, readyPrep.readinessStatus)
    assertEquals(5, readyPrep.verifiedCount)
  }

  @Test
  fun `denormalized seller rating summary and firestore page behave deterministically`() {
    val unrated = CarListing(id = "c1", sellerRatingAvg = null, sellerRatingCount = null)
    assertEquals(null, unrated.sellerRatingSummary())

    val zeroCount = CarListing(id = "c2", sellerRatingAvg = 5.0, sellerRatingCount = 0)
    assertEquals(null, zeroCount.sellerRatingSummary())

    val rated = CarListing(id = "c3", sellerRatingAvg = 4.75, sellerRatingCount = 12)
    val summary = rated.sellerRatingSummary()
    assertTrue(summary != null)
    assertEquals(4.75, summary!!.averageRating, 0.001)
    assertEquals(12, summary.reviewCount)

    val emptyPage = FirestorePage<CarListing>(items = emptyList())
    assertTrue(emptyPage.items.isEmpty())
    assertEquals(null, emptyPage.lastVisible)
    assertFalse(emptyPage.hasMore)

    val pageWithMore = FirestorePage(items = listOf(rated), lastVisible = null, hasMore = true)
    assertEquals(1, pageWithMore.items.size)
    assertTrue(pageWithMore.hasMore)
  }

  @Test
  fun `title deadline engine parses saves toggles and formats upcoming calendar deadlines accurately`() {
    val prep = SellerTitlePrep(
      id = "prep_rivian",
      vehicleTitle = "2025 Rivian R2",
      stateCode = "CA",
      countyName = "San Francisco County",
      cityName = "San Francisco"
    )

    // 1. Initial prep has no deadlines
    val initialDeadlines = TitleDeadlineEngine.parseDeadlines(prep)
    assertTrue(initialDeadlines.isEmpty())

    // 2. Schedule DMV Appointment & County Tax Due Date
    val now = 1774000000000L
    val dmvItem = TitleDeadlineItem(
      id = "dmv_vin_check",
      type = TitleDeadlineType.DMV_APPOINTMENT,
      title = "California DMV REG 31 VIN Verification",
      targetEpochMs = now + 86400000L * 2,
      prepId = prep.id,
      vehicleTitle = prep.vehicleTitle,
      jurisdictionLabel = prep.jurisdictionLabel(),
      completed = false,
      notes = "Bring original MSO and factory bill of sale"
    )
    val taxItem = TitleDeadlineItem(
      id = "sf_tax_due",
      type = TitleDeadlineType.COUNTY_TAX_DUE,
      title = "San Francisco County Tax Assessor Filing",
      targetEpochMs = now + 86400000L * 10,
      prepId = prep.id,
      vehicleTitle = prep.vehicleTitle,
      jurisdictionLabel = prep.jurisdictionLabel(),
      completed = false
    )

    val withDmv = TitleDeadlineEngine.saveDeadline(prep, dmvItem)
    val withBoth = TitleDeadlineEngine.saveDeadline(withDmv, taxItem)
    val parsed = TitleDeadlineEngine.parseDeadlines(withBoth)
    assertEquals(2, parsed.size)
    assertEquals("dmv_vin_check", parsed[0].id)
    assertEquals("sf_tax_due", parsed[1].id)
    assertEquals(TitleDeadlineType.DMV_APPOINTMENT, parsed[0].type)
    assertEquals("Bring original MSO and factory bill of sale", parsed[0].notes)

    // 3. Urgency classification
    val (label2d, isWarn2d) = TitleDeadlineEngine.urgencyLabel(dmvItem.targetEpochMs, false, now)
    assertEquals("In 2 days", label2d)
    assertFalse(isWarn2d)

    val (labelToday, isWarnToday) = TitleDeadlineEngine.urgencyLabel(now + 3600000L, false, now)
    assertEquals("Due Today", labelToday)
    assertTrue(isWarnToday)

    val (labelOverdue, isWarnOverdue) = TitleDeadlineEngine.urgencyLabel(now - 86400000L * 2, false, now)
    assertTrue(labelOverdue.startsWith("Overdue"))
    assertTrue(isWarnOverdue)

    val (labelDone, isWarnDone) = TitleDeadlineEngine.urgencyLabel(dmvItem.targetEpochMs, true, now)
    assertEquals("Verified Done", labelDone)
    assertFalse(isWarnDone)

    // 4. Toggle completion
    val toggled = TitleDeadlineEngine.toggleDeadline(withBoth, "dmv_vin_check")
    val parsedToggled = TitleDeadlineEngine.parseDeadlines(toggled)
    assertTrue(parsedToggled.first { it.id == "dmv_vin_check" }.completed)

    // 5. Remove deadline
    val removed = TitleDeadlineEngine.removeDeadline(toggled, "sf_tax_due")
    val parsedRemoved = TitleDeadlineEngine.parseDeadlines(removed)
    assertEquals(1, parsedRemoved.size)
    assertEquals("dmv_vin_check", parsedRemoved[0].id)

    // 6. Calendar grid for month generates accurate cells (e.g. October 2026: 31 days)
    val octCells = TitleDeadlineEngine.getCalendarDaysForMonth(2026, 10, now)
    assertEquals(35, octCells.size)
    assertEquals(1, octCells.filter { it.isCurrentMonth && it.dayOfMonth == 1 }.size)
    assertEquals(31, octCells.filter { it.isCurrentMonth }.size)
  }

  @Test
  fun `dmv preparation packet exporter builds document and creates non-empty PDF file`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prep = SellerTitlePrep(
      id = "prep_doc_test",
      vehicleTitle = "2025 Rivian R2",
      vin = "1HGCV1F34LA012345",
      msoNumberHint = "992140",
      stateCode = "TX",
      countyName = "Collin County",
      cityName = "Plano",
      completedItemIds = listOf("mso_original_chain", "vin_fmvss_safety_label"),
      itemNotes = mapOf(
        "mso_original_chain" to "Original MCO endorsed by manufacturer",
        "dl_m_dmv1" to "1774000000000",
        "dl_t_dmv1" to "DMV_APPOINTMENT",
        "dl_n_dmv1" to "TxDMV VTR-68-A Physical Inspection"
      )
    )

    val doc = DmvPreparationPacketPdfExporter.buildDocument(prep)
    assertEquals("2025 Rivian R2", doc.vehicleTitle)
    assertEquals("TX", doc.stateCode)
    assertEquals("Texas DMV", doc.dmvAgencyName)
    assertEquals(7, doc.requirements.size)
    assertEquals(1, doc.scheduledDeadlines.size)
    assertEquals("TxDMV VTR-68-A Physical Inspection", doc.scheduledDeadlines[0].title)
    assertTrue(doc.estimatedFirstTimeFeesUsd > 0)
    assertTrue(DmvPreparationPacketPdfExporter.suggestedFileName(doc).contains("Rivian"))

    val pdfFile = DmvPreparationPacketPdfExporter.createPdfFile(context, doc)
    try {
      assertTrue(pdfFile.exists())
      assertTrue(pdfFile.length() > 200L)
      val header = pdfFile.inputStream().use { stream ->
        val bytes = ByteArray(5)
        stream.read(bytes)
        String(bytes, Charsets.US_ASCII)
      }
      assertEquals("%PDF-", header)
    } finally {
      pdfFile.delete()
    }
  }

  @Test
  fun `nationwide compliance engine supports all 50 states plus DC with deterministic rules and forms`() {
    val allStates = JurisdictionRegistrationEngine.SUPPORTED_STATES
    assertEquals(51, allStates.size)

    val expectedCodes = listOf(
      "AL", "AK", "AZ", "AR", "CA", "CO", "CT", "DE", "FL", "GA",
      "HI", "ID", "IL", "IN", "IA", "KS", "KY", "LA", "ME", "MD",
      "MA", "MI", "MN", "MS", "MO", "MT", "NE", "NV", "NH", "NJ",
      "NM", "NY", "NC", "ND", "OH", "OK", "OR", "PA", "RI", "SC",
      "SD", "TN", "TX", "UT", "VT", "VA", "WA", "WV", "WI", "WY",
      "DC"
    )
    val stateCodeSet = allStates.map { it.stateCode }.toSet()
    for (code in expectedCodes) {
      assertTrue("State $code must be in SUPPORTED_STATES", stateCodeSet.contains(code))
    }

    // Verify each jurisdiction has non-empty rules, valid agency names, and counties/cities
    for (rule in allStates) {
      assertTrue("Rule for ${rule.stateCode} must have agency name", rule.dmvAgencyName.isNotBlank())
      assertTrue("Rule for ${rule.stateCode} must have counties", rule.counties.isNotEmpty())
      val firstCounty = rule.counties.first()
      assertTrue("County for ${rule.stateCode} must have name", firstCounty.countyName.isNotBlank())
      assertTrue("County for ${rule.stateCode} must have cities", firstCounty.cities.isNotEmpty())
      assertTrue("City for ${rule.stateCode} must have name", firstCounty.cities.first().cityName.isNotBlank())
      assertTrue("Base reg fee >= 0", rule.baseRegistrationFeeUsd >= 0)
      assertTrue("Title fee >= 0", rule.firstTimeTitleFeeUsd >= 0)

      val reqs = FirstTimeTitleComplianceEngine.buildRequirementsForJurisdiction(
        rule.stateCode,
        firstCounty.countyName,
        firstCounty.cities.first().cityName
      )
      assertEquals("Every state must produce 7 compliance requirements", 7, reqs.size)
      assertTrue(reqs.any { it.tier == TitleComplianceTier.STATE && it.title.contains(rule.dmvAgencyName) })
    }

    // Key statutory form checks
    val flRule = JurisdictionRegistrationEngine.stateRule("FL")
    assertEquals("Florida FLHSMV", flRule.dmvAgencyName)
    val flReqs = FirstTimeTitleComplianceEngine.buildRequirementsForJurisdiction("FL", flRule.counties.first().countyName, "Miami")
    assertTrue(flReqs.any { it.formOrCodeRef.contains("HSMV 82040") })

    val paRule = JurisdictionRegistrationEngine.stateRule("PA")
    assertEquals("Pennsylvania PennDOT", paRule.dmvAgencyName)
    val paReqs = FirstTimeTitleComplianceEngine.buildRequirementsForJurisdiction("PA", paRule.counties.first().countyName, "Philadelphia")
    assertTrue(paReqs.any { it.formOrCodeRef.contains("MV-1") })

    val ilRule = JurisdictionRegistrationEngine.stateRule("IL")
    assertEquals("Illinois Secretary of State", ilRule.dmvAgencyName)
    val ilReqs = FirstTimeTitleComplianceEngine.buildRequirementsForJurisdiction("IL", ilRule.counties.first().countyName, "Chicago")
    assertTrue(ilReqs.any { it.formOrCodeRef.contains("VSD 190") })

    val ohRule = JurisdictionRegistrationEngine.stateRule("OH")
    assertEquals("Ohio BMV", ohRule.dmvAgencyName)
    val ohReqs = FirstTimeTitleComplianceEngine.buildRequirementsForJurisdiction("OH", ohRule.counties.first().countyName, "Columbus")
    assertTrue(ohReqs.any { it.formOrCodeRef.contains("BMV 3774") })

    val coRule = JurisdictionRegistrationEngine.stateRule("CO")
    assertEquals("Colorado Dept of Revenue", coRule.dmvAgencyName)
    val coReqs = FirstTimeTitleComplianceEngine.buildRequirementsForJurisdiction("CO", coRule.counties.first().countyName, "Denver")
    assertTrue(coReqs.any { it.formOrCodeRef.contains("DR 2395") })

    val wiRule = JurisdictionRegistrationEngine.stateRule("WI")
    assertEquals("Wisconsin DOT", wiRule.dmvAgencyName)
    val wiReqs = FirstTimeTitleComplianceEngine.buildRequirementsForJurisdiction("WI", wiRule.counties.first().countyName, "Milwaukee")
    assertTrue(wiReqs.any { it.formOrCodeRef.contains("MV1") })
  }

  @Test
  fun `switching seller title prep across all regions updates fees and generates valid PDF packets`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val basePrep = FirstTimeTitleComplianceEngine.createDefaultPrep(
      sellerId = "seller_multi",
      cityLabel = "Austin, TX",
      listing = CarListing(id = "car_nationwide_1", title = "2024 Lucid Air Touring", vin = "5UXCR6C08N1234567", city = "Austin, TX")
    )
    assertEquals("TX", basePrep.stateCode)

    // Switch to Florida
    val flPrep = FirstTimeTitleComplianceEngine.changeState(basePrep, "FL")
    assertEquals("FL", flPrep.stateCode)
    val flSummary = FirstTimeTitleComplianceEngine.evaluate(flPrep)
    assertEquals("Florida FLHSMV", flSummary.stateRule.dmvAgencyName)
    assertTrue(flSummary.estimatedFirstTimeFeesUsd > 200) // FL $77 title + $225 initial reg

    val flPdfDoc = DmvPreparationPacketPdfExporter.buildDocument(flPrep)
    assertEquals("Florida FLHSMV", flPdfDoc.dmvAgencyName)
    val flPdf = DmvPreparationPacketPdfExporter.createPdfFile(context, flPdfDoc)
    try {
      assertTrue(flPdf.exists())
      assertTrue(flPdf.length() > 200L)
    } finally {
      flPdf.delete()
    }

    // Switch to Pennsylvania
    val paPrep = FirstTimeTitleComplianceEngine.changeState(basePrep, "PA")
    assertEquals("PA", paPrep.stateCode)
    val paSummary = FirstTimeTitleComplianceEngine.evaluate(paPrep)
    assertEquals("Pennsylvania PennDOT", paSummary.stateRule.dmvAgencyName)
    assertTrue(paSummary.estimatedFirstTimeFeesUsd > 100)

    val paPdfDoc = DmvPreparationPacketPdfExporter.buildDocument(paPrep)
    assertEquals("Pennsylvania PennDOT", paPdfDoc.dmvAgencyName)
    val paPdf = DmvPreparationPacketPdfExporter.createPdfFile(context, paPdfDoc)
    try {
      assertTrue(paPdf.exists())
      assertTrue(paPdf.length() > 200L)
    } finally {
      paPdf.delete()
    }
  }

  @Test
  fun `dmv packet exporter provides shareable FileProvider uri and supports out-of-state transfers`() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. MSO SellerTitlePrep -> FileProvider URI check + itemized fee/tax breakdown
    val msoPrep = FirstTimeTitleComplianceEngine.createDefaultPrep(
      sellerId = "seller_pdf_1",
      cityLabel = "San Francisco, CA",
      listing = CarListing(
        id = "car_pdf_1",
        title = "2026 Porsche Taycan",
        vin = "WP0AB2Y12TSA12345",
        city = "San Francisco, CA"
      )
    ).copy(
      msoNumberHint = "MSO-CA-9981",
      completedItemIds = listOf("mso_original_chain", "state_initial_title_filing")
    )
    val msoDoc = DmvPreparationPacketPdfExporter.buildDocument(msoPrep)
    assertEquals("2026 Porsche Taycan", msoDoc.vehicleTitle)
    assertEquals("WP0AB2Y12TSA12345", msoDoc.vin)
    assertEquals("MSO-CA-9981", msoDoc.sourceOrMsoValue)
    assertEquals("CA", msoDoc.stateCode)
    assertEquals("San Francisco County", msoDoc.countyName)
    assertTrue(msoDoc.stateTaxPercent > 0.0)
    assertTrue(msoDoc.countyTaxPercent > 0.0)
    assertTrue(msoDoc.feeBreakdown.isNotEmpty())
    assertEquals(7, msoDoc.requirements.size)

    val msoFile = DmvPreparationPacketPdfExporter.createPdfFile(context, msoDoc)
    try {
      assertEquals("dmv_packets", msoFile.parentFile?.name)
      assertTrue(msoFile.exists())
      assertTrue(msoFile.length() > 200L)
      val header = msoFile.inputStream().use { stream ->
        val bytes = ByteArray(5)
        stream.read(bytes)
        String(bytes, Charsets.US_ASCII)
      }
      assertEquals("%PDF-", header)
      val xmlParser = context.resources.getXml(R.xml.file_paths)
      val configuredPaths = buildList {
        var event = xmlParser.eventType
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
          if (event == org.xmlpull.v1.XmlPullParser.START_TAG) {
            xmlParser.getAttributeValue(null, "path")?.let { add(it) }
          }
          event = xmlParser.next()
        }
      }
      assertTrue("file_paths.xml must declare dmv_packets/", configuredPaths.contains("dmv_packets/"))
    } finally {
      msoFile.delete()
    }

    // 2. OutStateImportPrep -> PDF document + FileProvider URI + non-empty PDF output
    val importPrep = OutStateImportComplianceEngine.createDefaultPrep(
      userId = "buyer_import_1",
      transferType = TransferType.OUT_OF_STATE,
      sourceStateOrCountry = "OR",
      cityLabel = "Seattle, King County, WA",
      vehicleTitle = "2023 Subaru Outback Wilderness",
      vin = "4S4BTGPD2P3123456"
    ).copy(
      completedItemIds = listOf("outstate_vin_inspection"),
      vinInspected = true
    )
    val importDoc = DmvPreparationPacketPdfExporter.buildDocument(importPrep)
    assertEquals("WA", importDoc.stateCode)
    assertEquals("King County", importDoc.countyName)
    assertEquals("Washington DOL", importDoc.dmvAgencyName)
    assertEquals(5, importDoc.requirements.size)
    assertTrue(importDoc.requirements.first().verified)
    assertTrue(importDoc.estimatedFirstTimeFeesUsd > 0L)

    val importFile = DmvPreparationPacketPdfExporter.createPdfFile(context, importDoc)
    try {
      assertTrue(importFile.exists())
      assertTrue(importFile.length() > 200L)
      val header = importFile.inputStream().use { stream ->
        val bytes = ByteArray(5)
        stream.read(bytes)
        String(bytes, Charsets.US_ASCII)
      }
      assertEquals("%PDF-", header)
    } finally {
      importFile.delete()
    }
  }

  @Test
  fun `all 51 jurisdictions have verified statutory profiles and official https urls`() {
    val expectedCodes = setOf(
      "AL", "AK", "AZ", "AR", "CA", "CO", "CT", "DE", "DC", "FL",
      "GA", "HI", "ID", "IL", "IN", "IA", "KS", "KY", "LA", "ME",
      "MD", "MA", "MI", "MN", "MS", "MO", "MT", "NE", "NV", "NH",
      "NJ", "NM", "NY", "NC", "ND", "OH", "OK", "OR", "PA", "RI",
      "SC", "SD", "TN", "TX", "UT", "VT", "VA", "WA", "WV", "WI", "WY"
    )
    assertEquals(51, StatutoryTitlingCatalog.ALL_PROFILES.size)
    assertEquals(expectedCodes, StatutoryTitlingCatalog.ALL_PROFILES.keys)

    StatutoryTitlingCatalog.ALL_PROFILES.values.forEach { profile ->
      assertTrue("${profile.stateCode} citation blank", profile.statutoryCodeCitation.isNotBlank())
      assertTrue("${profile.stateCode} title form blank", profile.titleApplicationFormId.isNotBlank())
      assertTrue("${profile.stateCode} vin form blank", profile.vinInspectionFormId.isNotBlank())
      assertTrue("${profile.stateCode} release form blank", profile.billOfSaleOrReleaseFormId.isNotBlank())
      assertTrue("${profile.stateCode} late penalty blank", profile.latePenaltySummary.isNotBlank())
      assertTrue("${profile.stateCode} url must be https", profile.isSafeOfficialUrl())
      assertTrue("${profile.stateCode} buyer deadline must be > 0", profile.buyerTransferDeadlineDays > 0)
    }

    val mandatoryNotaryStates = StatutoryTitlingCatalog.ALL_PROFILES.values
      .filter { it.requiresMandatoryNotary }
      .map { it.stateCode }
      .toSet()
    assertEquals(setOf("KY", "LA", "NC", "OH", "OK", "PA", "WV", "WY"), mandatoryNotaryStates)
    assertFalse(StatutoryTitlingCatalog.profileFor("MT").requiresMandatoryNotary)
    assertFalse(StatutoryTitlingCatalog.profileFor("AZ").requiresMandatoryNotary)
  }

  @Test
  fun `federal odometer 49 CFR 580_17 rule handles 2010 exemption and 20 year window`() {
    val exempt2010 = StatutoryTitlingCatalog.evaluateFederalOdometer(2010)
    assertFalse(exempt2010.disclosureRequired)
    assertTrue(exempt2010.summary.contains("EXEMPT"))

    val req2011 = StatutoryTitlingCatalog.evaluateFederalOdometer(2011)
    assertTrue(req2011.disclosureRequired)
    assertEquals(2031, req2011.exemptionYear)

    val req2024 = StatutoryTitlingCatalog.evaluateFederalOdometer(2024)
    assertTrue(req2024.disclosureRequired)
    assertEquals(2044, req2024.exemptionYear)

    assertEquals(2023, StatutoryTitlingCatalog.extractModelYear("2023 Dodge Challenger SRT"))
  }

  @Test
  fun `out of state import requirements and PDF packets populate state specific statutory metadata`() {
    val ohReqs = OutStateImportComplianceEngine.buildRequirements(
      transferType = TransferType.OUT_OF_STATE,
      stateCode = "OH",
      countyName = "Franklin County",
      cityName = "Columbus"
    )
    val joinedRefs = ohReqs.joinToString(" | ") { "${it.title} ${it.formOrCodeRef} ${it.guidance}" }
    assertTrue("Expected Ohio form reference", joinedRefs.contains("BMV 3774") || joinedRefs.contains("Ohio Rev. Code"))
    assertFalse("Must not hardcode CA REG 31 for Ohio", joinedRefs.contains("REG 31"))
    assertFalse("Must not hardcode CA Air Resources Board for Ohio", joinedRefs.contains("Air Resources Board"))

    val sellerPrep = SellerTitlePrep(
      id = "stat_test_ky",
      sellerId = "seller_1",
      vehicleTitle = "2022 Dodge Challenger",
      stateCode = "KY",
      countyName = "Jefferson County",
      cityName = "Louisville"
    )
    val sellerDoc = DmvPreparationPacketPdfExporter.buildDocument(sellerPrep)
    assertTrue(sellerDoc.statutoryCodeCitation.contains("KRS"))
    assertTrue(sellerDoc.deadlineWindowSummary.contains("days"))
    assertTrue(sellerDoc.notarizationMandateDetail.contains("BOTH", ignoreCase = true))
    assertTrue(sellerDoc.odometerRuleSummary.contains("2042"))
    assertTrue(sellerDoc.officialDmvUrl.startsWith("https://"))

    val importPrep = OutStateImportComplianceEngine.createDefaultPrep(
      userId = "buyer_1",
      transferType = TransferType.OUT_OF_STATE,
      sourceStateOrCountry = "IN",
      cityLabel = "Columbus, Franklin County, OH",
      vehicleTitle = "2010 Honda Civic EX",
      vin = "2HGFG1B60AH123456"
    )
    val importDoc = DmvPreparationPacketPdfExporter.buildDocument(importPrep)
    assertTrue(importDoc.statutoryCodeCitation.contains("Ohio"))
    assertTrue(importDoc.odometerRuleSummary.contains("EXEMPT"))
    assertTrue(importDoc.officialDmvUrl.startsWith("https://"))
    assertTrue(importDoc.officialFormsSummary.contains("BMV 3774"))

    val paDraft = RegistrationPrepDraft(
      listingId = "pa_test_1",
      stateCode = "PA",
      countyName = "Allegheny County",
      cityName = "Pittsburgh",
      transitDurationDays = 3
    )
    val paBreakdown = JurisdictionRegistrationEngine.calculateBreakdown(
      vehiclePrice = 22_000L,
      draft = paDraft
    )
    val transitDoc = JurisdictionRegistrationEngine.buildPrintableTransitDocument(
      listing = CarListing(
        id = "pa_test_1",
        title = "Subaru Outback",
        year = 2023L,
        vin = "4S4BTGPD2P3123456",
        city = "Pittsburgh, PA"
      ),
      saleConfirmation = null,
      transitPass = null,
      buyerName = "Alex Buyer",
      sellerName = "Sam Seller",
      draft = paDraft,
      breakdown = paBreakdown
    )
    assertTrue(transitDoc.statutoryCitation.contains("Pa.C.S."))
    assertTrue(transitDoc.transferDeadlineSummary.contains("20 days"))
    assertTrue(transitDoc.notaryMandateLabel.contains("Both", ignoreCase = true))
    assertTrue(transitDoc.officialDmvUrl.startsWith("https://"))
  }

  @Test
  fun `origin vs destination comparison detects notary conflicts and builds wizard binder PDF`() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // CA (no notary) -> KY (mandatory both-party notary)
    val caToKy = StateRuleComparisonEngine.compare(
      originStateCode = "CA",
      destinationStateCode = "KY",
      vehicleTitle = "2023 Dodge Challenger R/T",
      salePriceUsd = 30_000L
    )
    assertTrue(caToKy.notaryConflictDetected)
    assertTrue(caToKy.requiresNotaryBlockInBinder)
    assertTrue(caToKy.odometerEvaluation.disclosureRequired)
    assertEquals(2043, caToKy.odometerEvaluation.exemptionYear)
    assertTrue(caToKy.alerts.any { it.id == "notary_conflict_dest" })
    assertTrue(caToKy.rows.size >= 10)

    // CA (no notary) -> FL (no notary), MY 2010 exempt
    val caToFl = StateRuleComparisonEngine.compare(
      originStateCode = "CA",
      destinationStateCode = "FL",
      vehicleTitle = "2010 Honda Civic",
      salePriceUsd = 8_000L
    )
    assertFalse(caToFl.notaryConflictDetected)
    assertFalse(caToFl.requiresNotaryBlockInBinder)
    assertFalse(caToFl.odometerEvaluation.disclosureRequired)

    // Wizard checklist + Unified Closing Binder PDF generation
    val checklist = StateRuleComparisonEngine.buildWizardChecklist(caToKy)
    assertTrue(checklist.any { it.id == "wizard_title_assignment" && it.criticalWarning })
    assertTrue(checklist.any { it.id == "wizard_vin_inspection" })

    val binderDoc = UnifiedClosingBinderPdfExporter.buildDocument(
      vehicleTitle = "2023 Dodge Challenger R/T",
      vin = "2C3CDZBT2PH123456",
      buyerName = "Jordan Buyer",
      sellerName = "Taylor Seller",
      comparison = caToKy,
      checklistItems = checklist,
      completedItemIds = setOf("wizard_odometer")
    )
    assertEquals(1, binderDoc.verifiedCount)
    assertEquals(checklist.size, binderDoc.totalCount)

    val pdfFile = UnifiedClosingBinderPdfExporter.createPdfFile(context, binderDoc)
    try {
      assertEquals("dmv_packets", pdfFile.parentFile?.name)
      assertTrue(pdfFile.exists())
      assertTrue(pdfFile.length() > 200L)
      val header = pdfFile.inputStream().use { s ->
        val bytes = ByteArray(5)
        s.read(bytes)
        String(bytes, Charsets.US_ASCII)
      }
      assertEquals("%PDF-", header)
    } finally {
      pdfFile.delete()
    }
  }

  @Test
  fun `closing wizard builds state specific signatures, witness notary modes, and payment milestones`() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // LA requires notary or two subscribing witnesses
    val caToLa = StateRuleComparisonEngine.compare(
      originStateCode = "CA",
      destinationStateCode = "LA",
      vehicleTitle = "2024 Dodge Challenger SRT",
      salePriceUsd = 40_000L
    )
    assertEquals(NotaryExecutionMode.TWO_WITNESSES, StateRuleComparisonEngine.defaultNotaryMode(caToLa))

    val laSigs = StateRuleComparisonEngine.buildSignatureRequirements(caToLa, hasLienholder = true)
    assertTrue(laSigs.any { it.id == "sig_seller_assignment" && it.requiresNotaryPresence })
    assertTrue(laSigs.any { it.id == "sig_odometer_disclosure" })
    assertTrue(laSigs.any { it.id == "sig_lien_release" && it.requiresNotaryPresence })

    // MY 2010 exempt omits mandatory federal odometer signature
    val caToFlOld = StateRuleComparisonEngine.compare(
      originStateCode = "CA",
      destinationStateCode = "FL",
      vehicleTitle = "2010 Toyota Corolla",
      salePriceUsd = 6_000L
    )
    assertEquals(NotaryExecutionMode.NOT_REQUIRED, StateRuleComparisonEngine.defaultNotaryMode(caToFlOld))
    val oldSigs = StateRuleComparisonEngine.buildSignatureRequirements(caToFlOld, hasLienholder = false)
    assertFalse(oldSigs.any { it.id == "sig_odometer_disclosure" })
    assertFalse(oldSigs.any { it.id == "sig_lien_release" })

    // Payment milestones sum exactly to sale price
    val milestones = StateRuleComparisonEngine.buildDefaultPaymentMilestones(
      salePriceUsd = 40_000L,
      hasLienholder = true,
      lienPayoffUsd = 15_000L
    )
    assertEquals(40_000L, milestones.sumOf { it.amountUsd })
    assertTrue(milestones.any { it.id == "pay_lien_payoff" && it.amountUsd == 15_000L })

    // Unified Closing Binder PDF with witnesses, signatures & payment milestones
    val binder = UnifiedClosingBinderPdfExporter.buildDocument(
      vehicleTitle = "2024 Dodge Challenger SRT",
      vin = "2C3CDZBT2RH123456",
      buyerName = "Alex Buyer",
      sellerName = "Morgan Seller",
      comparison = caToLa,
      checklistItems = StateRuleComparisonEngine.buildWizardChecklist(caToLa),
      completedItemIds = setOf("wizard_odometer"),
      paymentMethod = ClosingPaymentMethod.WIRE_TRANSFER,
      paymentMilestones = milestones,
      completedPaymentIds = setOf("pay_deposit", "pay_funds_verified"),
      signatureItems = laSigs,
      completedSignatureIds = setOf("sig_seller_assignment"),
      notaryWitnessRecord = NotaryWitnessRecord(
        mode = NotaryExecutionMode.TWO_WITNESSES,
        witness1Name = "Casey Witness",
        witness2Name = "Dana Witness",
        confirmedNotPreSigned = true
      )
    )
    assertEquals(2, binder.paymentsCompletedCount)
    assertEquals(1, binder.signaturesCompletedCount)
    assertTrue(binder.notaryWitnessRecord.summaryLabel().contains("Casey Witness"))

    val pdf = UnifiedClosingBinderPdfExporter.createPdfFile(context, binder)
    try {
      assertTrue(pdf.exists() && pdf.length() > 200L)
      val hdr = pdf.inputStream().use { s -> ByteArray(5).also { s.read(it) }.toString(Charsets.US_ASCII) }
      assertEquals("%PDF-", hdr)
    } finally {
      pdf.delete()
    }
  }

  @Test
  fun `co-signer electronic approval validates ESIGN consent and embeds into closing binder PDF`() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    val incomplete = CoSignerApprovalRecord(
      required = true,
      role = CoSignerRole.GUARANTOR,
      fullName = "Jordan Smith",
      consentFinancialResponsibility = true,
      consentElectronicRecord = false,
      typedSignature = "Jordan Smith"
    )
    assertFalse(incomplete.isReadyToApprove)

    val code = CoSignerApprovalHelper.generateApprovalCode("Jordan Smith", "ky", 123_456L)
    assertEquals("ESIGN-KY-JS-23456", code)

    val approved = incomplete.copy(
      consentElectronicRecord = true,
      status = ElectronicApprovalStatus.APPROVED,
      approvalCode = code,
      approvedAtFormatted = "Dec 20, 2026 · 3:45 PM"
    )
    assertTrue(approved.isReadyToApprove)
    assertTrue(approved.summaryLabel().contains("ESIGN-KY-JS-23456"))

    val comp = StateRuleComparisonEngine.compare("CA", "KY", "2023 Dodge Challenger", salePriceUsd = 28_000L)
    val binder = UnifiedClosingBinderPdfExporter.buildDocument(
      vehicleTitle = "2023 Dodge Challenger",
      vin = "2C3CDZBT2PH123456",
      buyerName = "Taylor Buyer",
      sellerName = "Morgan Seller",
      comparison = comp,
      checklistItems = StateRuleComparisonEngine.buildWizardChecklist(comp),
      completedItemIds = emptySet(),
      coSignerApproval = approved
    )
    assertEquals(ElectronicApprovalStatus.APPROVED, binder.coSignerApproval.status)

    val pdf = UnifiedClosingBinderPdfExporter.createPdfFile(context, binder)
    try {
      assertTrue(pdf.exists() && pdf.length() > 200L)
      val hdr = pdf.inputStream().use { s -> ByteArray(5).also { s.read(it) }.toString(Charsets.US_ASCII) }
      assertEquals("%PDF-", hdr)
    } finally {
      pdf.delete()
    }
  }

  @Test
  fun `closing wizard progress calculator tracks remaining signatures and estimated time`() {
    val comp = StateRuleComparisonEngine.compare("CA", "KY", "2023 Honda Civic", salePriceUsd = 22_000L)
    val payments = StateRuleComparisonEngine.buildDefaultPaymentMilestones(salePriceUsd = 22_000L)
    val signatures = StateRuleComparisonEngine.buildSignatureRequirements(comp)
    val checklist = StateRuleComparisonEngine.buildWizardChecklist(comp)

    val pendingCoSigner = CoSignerApprovalRecord(
      required = true,
      role = CoSignerRole.CO_BUYER,
      fullName = "Alex Lee",
      consentFinancialResponsibility = true,
      consentElectronicRecord = true,
      typedSignature = "Alex Lee"
    )
    val pendingNotary = NotaryWitnessRecord(
      mode = NotaryExecutionMode.IN_PERSON_NOTARY,
      confirmedNotPreSigned = false
    )

    val initial = ClosingWizardProgressCalculator.compute(
      paymentMilestones = payments,
      completedPaymentIds = emptySet(),
      signatureItems = signatures,
      completedSignatureIds = emptySet(),
      coSignerApproval = pendingCoSigner,
      requiresNotaryBlock = comp.requiresNotaryBlockInBinder,
      notaryWitnessRecord = pendingNotary,
      checklistItems = checklist,
      completedChecklistIds = emptySet()
    )
    assertEquals(0, initial.completionPercent)
    assertEquals(signatures.size, initial.remainingSignatures)
    assertTrue(initial.coSignerPending)
    assertTrue(initial.notaryGuardrailPending)
    assertTrue(initial.estimatedMinutesRemaining > 0)
    assertFalse(initial.isComplete)

    val expectedEta = (payments.size * 2) + (signatures.size * 1) + 3 + 5 + (checklist.size * 1)
    assertEquals(expectedEta, initial.estimatedMinutesRemaining)
    assertEquals("~$expectedEta min left", initial.estimatedTimeLabel())

    val partial = ClosingWizardProgressCalculator.compute(
      paymentMilestones = payments,
      completedPaymentIds = setOf(payments.first().id),
      signatureItems = signatures,
      completedSignatureIds = setOf(signatures.first().id),
      coSignerApproval = pendingCoSigner.copy(status = ElectronicApprovalStatus.APPROVED),
      requiresNotaryBlock = comp.requiresNotaryBlockInBinder,
      notaryWitnessRecord = pendingNotary,
      checklistItems = checklist,
      completedChecklistIds = emptySet()
    )
    assertEquals(signatures.size - 1, partial.remainingSignatures)
    assertEquals(payments.size - 1, partial.remainingPayments)
    assertFalse(partial.coSignerPending)
    assertTrue(partial.notaryGuardrailPending)
    assertTrue(partial.completionPercent in 1..99)
    assertTrue(partial.estimatedMinutesRemaining < initial.estimatedMinutesRemaining)

    val complete = ClosingWizardProgressCalculator.compute(
      paymentMilestones = payments,
      completedPaymentIds = payments.map { it.id }.toSet(),
      signatureItems = signatures,
      completedSignatureIds = signatures.map { it.id }.toSet(),
      coSignerApproval = pendingCoSigner.copy(status = ElectronicApprovalStatus.APPROVED),
      requiresNotaryBlock = comp.requiresNotaryBlockInBinder,
      notaryWitnessRecord = pendingNotary.copy(confirmedNotPreSigned = true),
      checklistItems = checklist,
      completedChecklistIds = checklist.map { it.id }.toSet()
    )
    assertEquals(100, complete.completionPercent)
    assertEquals(0, complete.remainingSignatures)
    assertEquals(0, complete.remainingPayments)
    assertFalse(complete.coSignerPending)
    assertFalse(complete.notaryGuardrailPending)
    assertEquals(0, complete.estimatedMinutesRemaining)
    assertTrue(complete.isComplete)
    assertEquals("Ready to print", complete.estimatedTimeLabel())
  }

  @Test
  fun `co-signer electronic approval posts high-priority local notification`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val (title, body) = LocalNotificationHelper.buildCoSignerSignedContent(
      signerName = "Jordan Smith",
      roleLabel = CoSignerRole.GUARANTOR.label,
      vehicleTitle = "2023 Dodge Challenger",
      approvalCode = "ESIGN-KY-JS-23456",
      stateCode = "KY"
    )
    assertTrue(title.contains("Guarantor"))
    assertTrue(title.contains("Jordan Smith"))
    assertTrue(body.contains("2023 Dodge Challenger"))
    assertTrue(body.contains("ESIGN-KY-JS-23456"))
    assertTrue(body.contains("KY"))

    val helper = LocalNotificationHelper(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
    val channel = nm.getNotificationChannel(LocalNotificationHelper.CHANNEL_TITLE_CLOSING)
    org.junit.Assert.assertNotNull(channel)
    assertEquals(android.app.NotificationManager.IMPORTANCE_HIGH, channel.importance)

    // Without POST_NOTIFICATIONS on Android 13+, notifyCoSignerSigned safely skips posting
    assertFalse(
      helper.notifyCoSignerSigned(
        signerName = "Jordan Smith",
        roleLabel = CoSignerRole.GUARANTOR.label,
        vehicleTitle = "2023 Dodge Challenger",
        approvalCode = "ESIGN-KY-JS-23456",
        stateCode = "KY"
      )
    )

    // Once granted, it posts immediately to the high-priority closing channel
    org.robolectric.Shadows.shadowOf(context as android.app.Application)
      .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
    val posted = helper.notifyCoSignerSigned(
      signerName = "Jordan Smith",
      roleLabel = CoSignerRole.GUARANTOR.label,
      vehicleTitle = "2023 Dodge Challenger",
      approvalCode = "ESIGN-KY-JS-23456",
      stateCode = "KY"
    )
    assertTrue(posted)
    val notifications = org.robolectric.Shadows.shadowOf(nm).allNotifications
    assertTrue(notifications.any { it.channelId == LocalNotificationHelper.CHANNEL_TITLE_CLOSING })
  }

  @Test
  fun `header approval checklist lists remaining signatures co-signer notary and documents with target steps`() {
    val comp = StateRuleComparisonEngine.compare("CA", "KY", "2023 Honda Civic", salePriceUsd = 22_000L)
    val signatures = StateRuleComparisonEngine.buildSignatureRequirements(comp)
    val checklist = StateRuleComparisonEngine.buildWizardChecklist(comp)
    val coSigner = CoSignerApprovalRecord(
      required = true,
      role = CoSignerRole.GUARANTOR,
      fullName = "Pat Lee",
      status = ElectronicApprovalStatus.PENDING
    )
    val notary = NotaryWitnessRecord(
      mode = NotaryExecutionMode.IN_PERSON_NOTARY,
      confirmedNotPreSigned = false
    )

    val items = ClosingWizardProgressCalculator.buildApprovalChecklist(
      signatureItems = signatures,
      completedSignatureIds = setOf(signatures.first().id),
      coSignerApproval = coSigner,
      requiresNotaryBlock = comp.requiresNotaryBlockInBinder,
      notaryWitnessRecord = notary,
      checklistItems = checklist,
      completedChecklistIds = setOf(checklist.first().id)
    )

    assertEquals(signatures.size + 2 + checklist.size, items.size)
    assertTrue(items.any { it.id == signatures.first().id && it.completed && it.targetStepIndex == 3 })
    assertTrue(items.any { it.id == "cosigner_approval" && !it.completed && it.targetStepIndex == 4 })
    assertTrue(items.any { it.id == "notary_guardrail" && !it.completed && it.targetStepIndex == 6 })
    assertTrue(items.any { it.id == checklist.first().id && it.completed && it.targetStepIndex == 8 })
    assertEquals(2, items.count { it.completed })
    assertEquals(items.size - 2, items.count { !it.completed })
  }

  @Test
  fun `document verification vault validates files tracks slots and embeds audit in closing binder PDF`() {
    assertTrue(ClosingDocumentVault.isAllowedMimeType("image/jpeg"))
    assertTrue(ClosingDocumentVault.isAllowedMimeType("application/pdf"))
    assertFalse(ClosingDocumentVault.isAllowedMimeType("application/x-msdownload"))
    assertEquals("my_drivers_license.jpg", ClosingDocumentVault.sanitizeFileName("../dir/my drivers license.jpg"))

    val hash = ClosingDocumentVault.sha256Hex("hello".toByteArray())
    assertEquals("2CF24DBA5FB0", hash.take(12))

    val buyerId = VerificationDocumentAttachment(
      id = "doc-1",
      party = VerificationParty.BUYER,
      docType = VerificationDocType.GOVERNMENT_ID,
      fileName = "buyer_dl.jpg",
      mimeType = "image/jpeg",
      sizeBytes = 204_800L,
      sha256Prefix = hash.take(12),
      localVaultPath = "/tmp/buyer_dl.jpg",
      attachedAtFormatted = "Dec 20, 2026 · 4:02 PM",
      status = VerificationDocStatus.VERIFIED
    )

    assertEquals(2, ClosingDocumentVault.requiredSlots(includeCoSigner = false).size)
    assertEquals(4, ClosingDocumentVault.requiredSlots(includeCoSigner = true).size)
    assertEquals(1, ClosingDocumentVault.fulfilledSlotCount(listOf(buyerId), includeCoSigner = false))
    assertEquals(3, ClosingDocumentVault.missingSlots(listOf(buyerId), includeCoSigner = true).size)

    val comp = StateRuleComparisonEngine.compare("CA", "KY", "2023 Honda Civic", salePriceUsd = 22_000L)
    val payments = StateRuleComparisonEngine.buildDefaultPaymentMilestones(salePriceUsd = 22_000L)
    val signatures = StateRuleComparisonEngine.buildSignatureRequirements(comp)
    val checklist = StateRuleComparisonEngine.buildWizardChecklist(comp)
    val coSigner = CoSignerApprovalRecord(required = true, role = CoSignerRole.CO_BUYER, fullName = "Sam Lee")

    val summary = ClosingWizardProgressCalculator.compute(
      paymentMilestones = payments,
      completedPaymentIds = emptySet(),
      signatureItems = signatures,
      completedSignatureIds = emptySet(),
      coSignerApproval = coSigner,
      requiresNotaryBlock = comp.requiresNotaryBlockInBinder,
      notaryWitnessRecord = NotaryWitnessRecord(mode = NotaryExecutionMode.IN_PERSON_NOTARY),
      checklistItems = checklist,
      completedChecklistIds = emptySet(),
      verificationAttachments = listOf(buyerId),
      trackVerificationDocs = true
    )
    assertEquals(4, summary.totalVerificationDocs)
    assertEquals(3, summary.remainingVerificationDocs)

    val headerItems = ClosingWizardProgressCalculator.buildApprovalChecklist(
      signatureItems = signatures,
      completedSignatureIds = emptySet(),
      coSignerApproval = coSigner,
      requiresNotaryBlock = comp.requiresNotaryBlockInBinder,
      notaryWitnessRecord = NotaryWitnessRecord(mode = NotaryExecutionMode.IN_PERSON_NOTARY),
      checklistItems = checklist,
      completedChecklistIds = emptySet(),
      verificationAttachments = listOf(buyerId),
      includeVerificationSlots = true
    )
    assertTrue(headerItems.any { it.id == "verify_buyer_government_id" && it.completed && it.targetStepIndex == 5 })
    assertTrue(headerItems.any { it.id == "verify_co_signer_proof_of_residence" && !it.completed && it.targetStepIndex == 5 })

    val context = ApplicationProvider.getApplicationContext<Context>()
    val binder = UnifiedClosingBinderPdfExporter.buildDocument(
      vehicleTitle = "2023 Honda Civic",
      vin = "2HGFE2F59PH123456",
      buyerName = "Taylor Buyer",
      sellerName = "Morgan Seller",
      comparison = comp,
      checklistItems = checklist,
      completedItemIds = emptySet(),
      verificationAttachments = listOf(buyerId)
    )
    assertEquals(1, binder.verificationAttachments.size)
    val pdf = UnifiedClosingBinderPdfExporter.createPdfFile(context, binder)
    try {
      assertTrue(pdf.exists() && pdf.length() > 200L)
      val hdr = pdf.inputStream().use { s -> ByteArray(5).also { s.read(it) }.toString(Charsets.US_ASCII) }
      assertEquals("%PDF-", hdr)
    } finally {
      pdf.delete()
    }
  }

  @Test
  fun `co-signer SMS reminder helper builds clean link body and SENDTO intent`() {
    assertEquals("+15551234567", ClosingDocumentVault.extractSmsRecipient("+1 (555) 123-4567"))
    assertEquals("5551234567", ClosingDocumentVault.extractSmsRecipient("(555) 123-4567"))
    assertEquals("", ClosingDocumentVault.extractSmsRecipient("cosigner@example.com"))
    assertEquals("", ClosingDocumentVault.extractSmsRecipient("123"))

    val link = ClosingDocumentVault.buildCoSignerUploadLink("ky", "Jordan Smith")
    assertTrue(link.contains("ref=DOC-KY-JS"))

    val body = ClosingDocumentVault.buildCoSignerSmsReminderBody(
      coSignerName = "Jordan Smith",
      roleLabel = CoSignerRole.GUARANTOR.label,
      vehicleTitle = "2023 Honda Civic",
      missingDocLabels = listOf(VerificationDocType.GOVERNMENT_ID.label, VerificationDocType.PROOF_OF_RESIDENCE.label),
      uploadLink = link
    )
    assertTrue(body.contains("Jordan Smith"))
    assertTrue(body.contains("Government Photo ID"))
    assertTrue(body.contains("Proof of Residence"))
    assertTrue(body.contains("2023 Honda Civic"))
    assertTrue(body.contains(link))

    val intent = ClosingDocumentVault.createSmsReminderIntent("+15551234567", body)
    assertEquals(android.content.Intent.ACTION_SENDTO, intent.action)
    assertEquals("smsto:%2B15551234567", intent.dataString)
    assertEquals(body, intent.getStringExtra("sms_body"))
  }

  @Test
  fun `secure audit trail PDF captures uploaded IDs signatures timestamps and SHA-256 seal`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val comp = StateRuleComparisonEngine.compare("CA", "KY", "2023 Honda Civic", salePriceUsd = 22_000L)
    val sigs = StateRuleComparisonEngine.buildSignatureRequirements(comp)
    val pays = StateRuleComparisonEngine.buildDefaultPaymentMilestones(salePriceUsd = 22_000L)
    val checks = StateRuleComparisonEngine.buildWizardChecklist(comp)
    val buyerId = VerificationDocumentAttachment(
      id = "id-1",
      party = VerificationParty.BUYER,
      docType = VerificationDocType.GOVERNMENT_ID,
      fileName = "buyer_license.jpg",
      mimeType = "image/jpeg",
      sizeBytes = 150_000L,
      sha256Prefix = "ABCDEF012345",
      localVaultPath = "/tmp/buyer_license.jpg",
      attachedAtFormatted = "Dec 20, 2026 · 4:05 PM",
      status = VerificationDocStatus.VERIFIED
    )
    val binder = UnifiedClosingBinderPdfExporter.buildDocument(
      vehicleTitle = "2023 Honda Civic",
      vin = "2HGFE2F59PH123456",
      buyerName = "Taylor Buyer",
      sellerName = "Morgan Seller",
      comparison = comp,
      checklistItems = checks,
      completedItemIds = setOf(checks.first().id),
      paymentMilestones = pays,
      completedPaymentIds = setOf(pays.first().id),
      signatureItems = sigs,
      completedSignatureIds = setOf(sigs.first().id),
      verificationAttachments = listOf(buyerId),
      coSignerApproval = CoSignerApprovalRecord(
        required = true,
        role = CoSignerRole.GUARANTOR,
        fullName = "Jordan Smith",
        status = ElectronicApprovalStatus.APPROVED,
        approvalCode = "ESIGN-KY-JS-98765",
        approvedAtFormatted = "Dec 20, 2026 · 4:06 PM"
      )
    )
    val sigTs = mapOf(sigs.first().id to "Dec 20, 2026 · 4:04 PM")
    val payTs = mapOf(pays.first().id to "Dec 20, 2026 · 4:03 PM")

    val auditDoc = ClosingAuditTrailPdfExporter.buildDocument(
      binderDoc = binder,
      signatureTimestamps = sigTs,
      paymentTimestamps = payTs
    )
    assertTrue(auditDoc.auditId.startsWith("AUDIT-CA-KY-"))
    assertEquals(24, auditDoc.integritySealSha256.length)
    assertEquals(1, auditDoc.verificationAttachments.size)
    assertEquals("Dec 20, 2026 · 4:04 PM", auditDoc.signatureTimestamps[sigs.first().id])
    assertTrue(ClosingAuditTrailPdfExporter.suggestedFileName(auditDoc).endsWith("_Audit_Trail.pdf"))

    val sealPayload = ClosingAuditTrailPdfExporter.buildCanonicalSealPayload(
      auditId = "AUDIT-TEST-1",
      binderDoc = binder,
      signatureTimestamps = sigTs,
      paymentTimestamps = payTs
    )
    assertTrue(sealPayload.contains("ABCDEF012345"))
    assertTrue(sealPayload.contains("ESIGN-KY-JS-98765"))
    assertTrue(sealPayload.contains("Dec 20, 2026 · 4:04 PM"))

    val pdf = ClosingAuditTrailPdfExporter.createPdfFile(context, auditDoc)
    try {
      assertTrue(pdf.exists() && pdf.length() > 250L)
      val hdr = pdf.inputStream().use { s -> ByteArray(5).also { s.read(it) }.toString(Charsets.US_ASCII) }
      assertEquals("%PDF-", hdr)
    } finally {
      pdf.delete()
    }
  }

  @Test
  fun `pre-signing knowledge quiz tailors warranty escrow and lien questions and evaluates pass threshold`() {
    val comp = StateRuleComparisonEngine.compare("CA", "KY", "2023 Honda Civic", salePriceUsd = 22_000L)
    val escrowQs = ClosingKnowledgeQuizEngine.buildQuestions(
      comparison = comp,
      paymentMethod = ClosingPaymentMethod.ESCROW,
      hasLienholder = true
    )
    assertEquals(5, escrowQs.size)
    assertTrue(escrowQs.any { it.id == "quiz_escrow_release" })
    assertTrue(escrowQs.any { it.id == "quiz_lien_payoff" })
    assertTrue(escrowQs.first().prompt.contains("KY"))

    val cashQs = ClosingKnowledgeQuizEngine.buildQuestions(
      comparison = comp,
      paymentMethod = ClosingPaymentMethod.CASH,
      hasLienholder = false
    )
    assertTrue(cashQs.any { it.id == "quiz_cash_bank" })
    assertTrue(cashQs.any { it.id == "quiz_odometer_disclosure" })

    val partialEval = ClosingKnowledgeQuizEngine.evaluate(
      escrowQs,
      mapOf(escrowQs[0].id to escrowQs[0].correctIndex)
    )
    assertFalse(partialEval.passed)
    assertEquals(1, partialEval.answeredCount)
    assertEquals(1, partialEval.correctCount)

    val failingAll = ClosingKnowledgeQuizEngine.evaluate(
      escrowQs,
      escrowQs.associate { it.id to ((it.correctIndex + 1) % it.options.size) }
    )
    assertFalse(failingAll.passed)
    assertEquals(0, failingAll.correctCount)
    assertEquals(5, failingAll.answeredCount)
    assertTrue(failingAll.summaryBadge().contains("Review needed"))

    val passingAnswers = escrowQs.mapIndexed { idx, q ->
      q.id to (if (idx == 0) (q.correctIndex + 1) % q.options.size else q.correctIndex)
    }.toMap()
    val passEval = ClosingKnowledgeQuizEngine.evaluate(escrowQs, passingAnswers)
    assertTrue(passEval.passed)
    assertEquals(4, passEval.correctCount)
    assertEquals(80, passEval.scorePercent)
    assertEquals("Passed (4/5)", passEval.summaryBadge())
  }

  @Test
  fun `closing room model resolves participants generates room code and computes live progress status`() {
    val code = ClosingRoom.buildRoomCode("ca", "ky", "room_alpha_1")
    assertTrue(code.startsWith("CR-CAKY-"))
    assertEquals(12, code.length)

    val soloParticipants = ClosingRoom.resolveParticipants(
      creatorId = "seller_uid_1",
      buyerId = " ",
      sellerId = "seller_uid_1"
    )
    assertEquals(listOf("seller_uid_1"), soloParticipants)

    val syncedParticipants = ClosingRoom.resolveParticipants(
      creatorId = "seller_uid_1",
      buyerId = "buyer_uid_2",
      sellerId = "seller_uid_1"
    )
    assertEquals(listOf("seller_uid_1", "buyer_uid_2"), syncedParticipants)

    assertEquals(
      ClosingRoomStatus.ACTIVE,
      ClosingRoom.computeRoomStatus(completionPercent = 45, remainingSignatures = 2, billOfSaleGeneratedAt = null)
    )
    assertEquals(
      ClosingRoomStatus.READY_TO_CLOSE,
      ClosingRoom.computeRoomStatus(completionPercent = 85, remainingSignatures = 1, billOfSaleGeneratedAt = null)
    )
    assertEquals(
      ClosingRoomStatus.COMPLETED,
      ClosingRoom.computeRoomStatus(completionPercent = 100, remainingSignatures = 0, billOfSaleGeneratedAt = "Dec 20, 2026")
    )

    val soloRoom = ClosingRoom(
      id = "room_solo",
      roomId = "room_solo",
      creatorId = "seller_uid_1",
      sellerId = "seller_uid_1",
      sellerName = "Jordan Lee",
      participantIds = soloParticipants,
      completionPercent = 40,
      remainingSignatures = 2
    )
    assertFalse(soloRoom.isSyncedWithCounterparty())
    assertEquals("Seller", soloRoom.roleLabelFor("seller_uid_1"))
    assertEquals("Solo Draft · Tap to link party", soloRoom.counterpartySummary("seller_uid_1"))
    assertEquals("2 signatures pending", soloRoom.nextActionHeadline())

    val syncedRoom = soloRoom.copy(
      buyerId = "buyer_uid_2",
      buyerName = "Taylor Reed",
      participantIds = syncedParticipants,
      completionPercent = 100,
      remainingSignatures = 0,
      billOfSaleGeneratedAt = null
    )
    assertTrue(syncedRoom.isSyncedWithCounterparty())
    assertEquals("Buyer", syncedRoom.roleLabelFor("buyer_uid_2"))
    assertEquals("Buyer: Taylor Reed", syncedRoom.counterpartySummary("seller_uid_1"))
    assertEquals("Seller: Jordan Lee", syncedRoom.counterpartySummary("buyer_uid_2"))
    assertEquals("Ready to export State Bill of Sale & Binder", syncedRoom.nextActionHeadline())

    val finishedRoom = syncedRoom.copy(
      billOfSaleGeneratedAt = "Dec 20, 2026 · 4:15 PM",
      roomStatus = ClosingRoomStatus.COMPLETED.key
    )
    assertEquals("Closing Packet & Bill of Sale Complete", finishedRoom.nextActionHeadline())
  }

  @Test
  fun `state bill of sale exporter auto-fills odometer disclosure exemption notary block and writes valid PDF`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val kyComp = StateRuleComparisonEngine.compare("CA", "KY", vehicleTitle = "2022 Dodge Challenger", salePriceUsd = 29_500L)
    val kyDoc = StateBillOfSalePdfExporter.buildDocument(
      roomCode = "CR-CAKY-4021",
      vehicleTitle = "2022 Dodge Challenger",
      vin = "2C3CDZAG9NH123456",
      buyerName = "Taylor Reed",
      sellerName = "Jordan Lee",
      odometerMiles = 24_500L,
      odometerBrand = OdometerBrandStatus.ACTUAL,
      comparison = kyComp,
      paymentMethod = ClosingPaymentMethod.ESCROW,
      hasLienholder = true,
      lienPayoffUsd = 11_200L,
      completedSignatureIds = setOf("sig_seller_assignment", "sig_buyer_acceptance"),
      signatureTimestamps = mapOf(
        StateBillOfSalePdfExporter.KEY_SELLER_ESIGN to "/s/ Jordan Lee",
        StateBillOfSalePdfExporter.KEY_BUYER_ESIGN to "/s/ Taylor Reed",
        "sig_seller_assignment" to "Dec 20, 2026 · 4:10 PM",
        "sig_buyer_acceptance" to "Dec 20, 2026 · 4:12 PM"
      ),
      coSignerApproval = CoSignerApprovalRecord(
        required = true,
        role = CoSignerRole.CO_BUYER,
        fullName = "Alex Reed",
        status = ElectronicApprovalStatus.APPROVED,
        typedSignature = "/s/ Alex Reed",
        approvalCode = "ESIGN-KY-9102"
      ),
      notaryWitnessRecord = NotaryWitnessRecord(
        mode = NotaryExecutionMode.IN_PERSON_NOTARY,
        notaryName = "Morgan Clark",
        commissionExpiry = "09/2029"
      ),
      nowMillis = 1_797_811_200_000L
    )

    assertTrue(kyDoc.odometerEvaluation.disclosureRequired)
    assertTrue(kyDoc.comparison.requiresNotaryBlockInBinder)
    assertTrue(kyDoc.sellerSignature.hasESignature)
    assertTrue(kyDoc.buyerSignature.hasESignature)
    assertEquals("2022_Dodge_Challenger_KY_Bill_Of_Sale_Odometer.pdf", StateBillOfSalePdfExporter.suggestedFileName(kyDoc))

    val fallbackBytes = java.io.ByteArrayOutputStream().also { out ->
      StateBillOfSalePdfExporter.writeFallbackPdf14(kyDoc, out)
    }.toString(Charsets.US_ASCII)
    assertTrue(fallbackBytes.startsWith("%PDF-1.4"))
    assertTrue(fallbackBytes.contains("KY MOTOR VEHICLE BILL OF SALE"))
    assertTrue(fallbackBytes.contains("FEDERAL ODOMETER DISCLOSURE"))
    assertTrue(fallbackBytes.contains("24,500 miles"))
    assertTrue(fallbackBytes.contains("[X] Actual Mileage"))
    assertTrue(fallbackBytes.contains("[ ] Exempt \\(20+ Model Years / 49 CFR 580.17\\)"))
    assertTrue(fallbackBytes.contains("Seller E-Signature: /s/ Jordan Lee"))
    assertTrue(fallbackBytes.contains("Buyer E-Signature: /s/ Taylor Reed"))
    assertTrue(fallbackBytes.contains("Wet-Ink Fallback:"))
    assertTrue(fallbackBytes.contains("Mandatory Block: YES"))
    assertTrue(fallbackBytes.contains("Lien Payoff $11,200"))

    val pdf = StateBillOfSalePdfExporter.createPdfFile(context, kyDoc)
    try {
      assertTrue(pdf.exists() && pdf.length() > 250L)
      val hdr = pdf.inputStream().use { s -> ByteArray(5).also { s.read(it) }.toString(Charsets.US_ASCII) }
      assertEquals("%PDF-", hdr)
    } finally {
      pdf.delete()
    }

    val exemptComp = StateRuleComparisonEngine.compare("TX", "FL", vehicleTitle = "2005 Ford Mustang", salePriceUsd = 9_400L)
    val exemptDoc = StateBillOfSalePdfExporter.buildDocument(
      vehicleTitle = "2005 Ford Mustang",
      vin = "1FAFP42X85F123456",
      buyerName = "Casey Price",
      sellerName = "Sam Brooks",
      odometerMiles = 0L,
      odometerBrand = OdometerBrandStatus.ACTUAL,
      comparison = exemptComp,
      nowMillis = 1_797_811_200_000L
    )
    assertFalse(exemptDoc.odometerEvaluation.disclosureRequired)
    assertEquals(OdometerBrandStatus.EXEMPT, exemptDoc.odometerBrand)
    assertFalse(exemptDoc.sellerSignature.hasESignature)
    val exemptBytes = java.io.ByteArrayOutputStream().also { out ->
      StateBillOfSalePdfExporter.writeFallbackPdf14(exemptDoc, out)
    }.toString(Charsets.US_ASCII)
    assertTrue(exemptBytes.contains("[X] Exempt \\(20+ Model Years / 49 CFR 580.17\\)"))
    assertTrue(exemptBytes.contains("Wet-Ink Line"))
  }

  @Test
  fun `monthly budget filter calculator verified seller filter and extended sort options work consistently`() {
    val maxPriceAt450 = LoanLeaseCalculator.maxVehiclePriceForMonthlyBudget(
      targetMonthlyUsd = 450L,
      downPaymentUsd = 1500L,
      interestRatePercent = 6.9,
      termMonths = 60
    )
    assertTrue(maxPriceAt450 in 22_000L..26_000L)

    val quickEst = LoanLeaseCalculator.quickMonthlyEstimateUsd(vehiclePrice = 20_000L)
    assertTrue(quickEst in 340L..380L)
    assertEquals(0L, LoanLeaseCalculator.quickMonthlyEstimateUsd(0L))

    val loc = LocationFilterState(limitByRadius = false)
    val verifiedCar = CarListing(
      id = "car_v1",
      sellerId = "seller_verified_uid",
      title = "2021 Honda Civic EX",
      make = "Honda",
      model = "Civic",
      year = 2021,
      price = 18_500L,
      mileage = 28_000L,
      sellerVerified = false
    )
    val unverifiedCar = CarListing(
      id = "car_u1",
      sellerId = "seller_plain_uid",
      title = "2018 Toyota Corolla",
      make = "Toyota",
      model = "Corolla",
      year = 2018,
      price = 13_200L,
      mileage = 64_000L,
      sellerVerified = false
    )

    val filter = ExploreFilterState(
      onlyVerifiedSellers = true,
      targetMonthlyBudgetUsd = 450L,
      maxPrice = maxPriceAt450,
      sortOption = CarSortOption.LOWEST_MILEAGE
    )
    assertTrue(filter.hasAnyFilter())
    assertEquals(2, filter.activeAdvancedFilterCount())

    val verifiedSet = setOf("seller_verified_uid")
    assertTrue(matchesExploreFilters(verifiedCar, 12.0, loc, filter, verifiedSet))
    assertFalse(matchesExploreFilters(unverifiedCar, 5.0, loc, filter, verifiedSet))

    assertTrue(CarSortOption.entries.contains(CarSortOption.PRICE_HIGH))
    assertTrue(CarSortOption.entries.contains(CarSortOption.LOWEST_MILEAGE))
  }

  @Test
  fun `auction proxy engine computes counter-bids respects max ceiling and guards closing handoff`() {
    val now = 1_800_000_000_000L
    val liveAuction = VehicleAuction(
      id = "auc_proxy_1",
      listingId = "car_proxy_1",
      sellerId = "seller_1",
      sellerName = "Jordan Seller",
      vehicleTitle = "2023 Porsche Macan S",
      startingBidUsd = 45_000L,
      reservePriceUsd = 50_000L,
      currentHighBidUsd = 48_000L,
      highBidderId = "challenger_1",
      highBidderName = "Sam Challenger",
      totalBidsCount = 4,
      bidIncrementUsd = 500L,
      startTimeMillis = now - 60_000L,
      endTimeMillis = now + 3_600_000L,
      bids = listOf(
        VehicleBid(
          bidId = "b1",
          auctionId = "auc_proxy_1",
          bidderId = "challenger_1",
          bidderName = "Sam Challenger",
          amountUsd = 48_000L,
          timestampMillis = now - 5_000L
        )
      )
    )

    // 1. Outbid buyer with sufficient ceiling gets minimum next increment counter-bid
    val activeProxy = AuctionProxyBid(
      userId = "buyer_proxy_1",
      auctionId = "auc_proxy_1",
      bidderName = "Taylor Proxy",
      maxBidUsd = 52_000L,
      enabled = true
    )
    assertEquals(48_500L, AuctionProxyEngine.computeAutoCounterBidUsd(liveAuction, activeProxy, now))

    // 2. Seller cannot run an auto-proxy against their own auction
    val sellerProxy = activeProxy.copy(userId = "seller_1")
    assertEquals(null, AuctionProxyEngine.computeAutoCounterBidUsd(liveAuction, sellerProxy, now))

    // 3. Ceiling below minNextBidUsd stops bidding cleanly
    val exhaustedProxy = activeProxy.copy(maxBidUsd = 48_250L)
    assertEquals(null, AuctionProxyEngine.computeAutoCounterBidUsd(liveAuction, exhaustedProxy, now))

    // 4. Already-winning bidder doesn't self-bid
    val alreadyWinningAuction = liveAuction.copy(highBidderId = "buyer_proxy_1", highBidderName = "Taylor Proxy")
    assertEquals(null, AuctionProxyEngine.computeAutoCounterBidUsd(alreadyWinningAuction, activeProxy, now))

    // 5. Second-price counter resolution against existing proxy leader
    val heldPlan = AuctionProxyEngine.resolveManualBidAgainstProxy(
      auction = alreadyWinningAuction,
      incomingBidderId = "challenger_2",
      incomingBidderName = "Morgan Manual",
      incomingBidUsd = 49_000L,
      existingLeaderProxy = activeProxy
    )
    assertTrue(heldPlan.autoCounterBidPlaced)
    assertEquals("buyer_proxy_1", heldPlan.winningBidderId)
    assertEquals(49_500L, heldPlan.winningAmountUsd)

    val surpassedPlan = AuctionProxyEngine.resolveManualBidAgainstProxy(
      auction = alreadyWinningAuction,
      incomingBidderId = "challenger_2",
      incomingBidderName = "Morgan Manual",
      incomingBidUsd = 53_000L,
      existingLeaderProxy = activeProxy
    )
    assertFalse(surpassedPlan.autoCounterBidPlaced)
    assertEquals("challenger_2", surpassedPlan.winningBidderId)
    assertEquals(53_000L, surpassedPlan.winningAmountUsd)

    // 6. Seller can accept mid-auction; winner can accept only after end when reserve is met
    assertTrue(liveAuction.canUserAcceptToClosing("seller_1", now))
    assertFalse(liveAuction.canUserAcceptToClosing("challenger_1", now))
    val endedReserveNotMet = liveAuction.copy(endTimeMillis = now - 1_000L)
    assertFalse(endedReserveNotMet.canUserAcceptToClosing("challenger_1", now))
    val endedReserveMet = endedReserveNotMet.copy(currentHighBidUsd = 50_500L)
    assertTrue(endedReserveMet.canUserAcceptToClosing("challenger_1", now))
    assertEquals("room_auc_auc_proxy_1", liveAuction.deterministicClosingRoomId())
  }

  @Test
  fun `auction repository local proxy auto-bid places counter bid and accepts directly into closing room`() {
    runBlocking {
      val repo = AuctionRepository()
      val initial = repo.getAuction("auction_tesla_m3")!!

      // Place proxy ceiling for Buyer A above current high ($32,250) -> immediately places $32,500 auto-proxy bid
      val proxyResult = repo.setProxyBid(
        auctionId = initial.id,
        bidderId = "buyer_alpha",
        bidderName = "Alpha Auto",
        maxBidUsd = 35_000L,
        enabled = true
      )
      assertTrue(proxyResult.isSuccess)
      val afterProxy = repo.getAuction(initial.id)!!
      assertEquals("buyer_alpha", afterProxy.highBidderId)
      assertEquals(32_500L, afterProxy.currentHighBidUsd)
      assertTrue(afterProxy.bids.first().isAutoProxy)

      // Challenger places manual $33,000 bid -> proxy counters at $33,250 in local repo
      val manualChallenger = repo.placeBid(
        auctionId = initial.id,
        bidderId = "buyer_bravo",
        bidderName = "Bravo Manual",
        amountUsd = 33_000L
      )
      assertTrue(manualChallenger.isSuccess)
      val afterCounter = repo.getAuction(initial.id)!!
      assertEquals("buyer_alpha", afterCounter.highBidderId)
      assertEquals(33_250L, afterCounter.currentHighBidUsd)
      assertTrue(afterCounter.bids.first().isAutoProxy)

      // Accept winning bid directly to deterministic Closing Room
      val roomId = afterCounter.deterministicClosingRoomId()
      val handoff = repo.acceptBidForClosingRoom(
        auctionId = afterCounter.id,
        closingRoomId = roomId,
        acceptedBidUsd = afterCounter.currentHighBidUsd,
        winningBuyerId = afterCounter.highBidderId!!,
        winningBuyerName = afterCounter.highBidderName!!
      )
      assertTrue(handoff.isSuccess)
      val acceptedAuction = handoff.getOrThrow()
      assertEquals(AuctionStatus.ACCEPTED_TO_CLOSING, acceptedAuction.status)
      assertEquals(roomId, acceptedAuction.closingRoomId)
      assertEquals(33_250L, acceptedAuction.acceptedBidUsd)
      assertEquals("buyer_alpha", acceptedAuction.winningBuyerId)
      assertTrue(acceptedAuction.hasClosingHandoff())
      assertEquals(0L, acceptedAuction.timeRemainingMillis())
    }
  }

  @Test
  fun `installment promissory note engine calculates exact schedule and principal balance with down payment`() {
    val schedule = InstallmentPromissoryNoteEngine.calculateSchedule(
      purchasePriceUsd = 18_000L,
      downPaymentUsd = 1_800L,
      termMonths = 36,
      cadence = "Monthly",
      cureGraceDays = 7
    )

    assertEquals(18_000L, schedule.vehiclePriceUsd)
    assertEquals(1_800L, schedule.downPaymentUsd)
    assertEquals(16_200L, schedule.principalFinancedUsd)
    assertEquals(36, schedule.termMonths)
    assertEquals("Monthly", schedule.cadence)
    assertEquals(36, schedule.totalInstallments)
    assertEquals(450L, schedule.periodicInstallmentAmountUsd)
    assertEquals(7, schedule.cureGraceDays)
    assertTrue(schedule.agreementCode.startsWith("PN-"))

    // Milestones: 1 down payment + 36 monthly installments = 37 milestones
    assertEquals(37, schedule.milestones.size)
    val downPaymentMilestone = schedule.milestones.first()
    assertTrue(downPaymentMilestone.isDownPayment)
    assertEquals(1_800L, downPaymentMilestone.amountUsd)
    assertEquals(16_200L, downPaymentMilestone.remainingBalanceUsd)

    // Sum of regular installments must exactly equal the financed principal (16,200)
    val regularMilestones = schedule.milestones.filter { !it.isDownPayment }
    assertEquals(36, regularMilestones.size)
    assertEquals(16_200L, regularMilestones.sumOf { it.amountUsd })

    // Final milestone balance must be zero
    val finalMilestone = regularMilestones.last()
    assertEquals(0L, finalMilestone.remainingBalanceUsd)
  }

  @Test
  fun `installment promissory note engine handles zero down payment and biweekly cadence`() {
    val schedule = InstallmentPromissoryNoteEngine.calculateSchedule(
      purchasePriceUsd = 12_000L,
      downPaymentUsd = 0L,
      termMonths = 24,
      cadence = "Every 2 Weeks",
      cureGraceDays = 14
    )

    assertEquals(12_000L, schedule.vehiclePriceUsd)
    assertEquals(0L, schedule.downPaymentUsd)
    assertEquals(12_000L, schedule.principalFinancedUsd)
    assertEquals(24, schedule.termMonths)
    assertEquals("Every 2 Weeks", schedule.cadence)
    assertEquals(52, schedule.totalInstallments) // (24 * 26) / 12 = 52
    assertEquals(14, schedule.cureGraceDays)

    // With $0 down, only the 52 regular installments exist
    assertEquals(52, schedule.milestones.size)
    assertEquals(12_000L, schedule.milestones.sumOf { it.amountUsd })
    assertEquals(0L, schedule.milestones.last().remainingBalanceUsd)
  }

  @Test
  fun `promissory note document compiles statutory covenants UCC title retention and cure window`() {
    val schedule = InstallmentPromissoryNoteEngine.calculateSchedule(
      purchasePriceUsd = 15_000L,
      downPaymentUsd = 3_000L,
      termMonths = 24,
      cadence = "Monthly",
      cureGraceDays = 10
    )

    val doc = InstallmentPromissoryNoteEngine.buildDocument(
      roomCode = "RM-KY-1234",
      vehicleTitle = "2021 Toyota Camry SE",
      vin = "4T1B11HK5MU123456",
      governingState = "KY",
      buyerName = "Jane Doe",
      sellerName = "John Smith",
      schedule = schedule,
      buyerSignature = PromissoryPartySignature(
        name = "Jane Doe",
        role = "Buyer / Debtor",
        typedSignature = "Jane Doe",
        signedAtFormatted = "Dec 20, 2026 · 10:00 AM"
      ),
      sellerSignature = PromissoryPartySignature(
        name = "John Smith",
        role = "Seller / Secured Party",
        typedSignature = "John Smith",
        signedAtFormatted = "Dec 20, 2026 · 10:05 AM"
      )
    )

    assertEquals("RM-KY-1234", doc.roomCode)
    assertEquals("2021 Toyota Camry SE", doc.vehicleTitle)
    assertEquals("4T1B11HK5MU123456", doc.vin)
    assertEquals("KY", doc.governingState)
    assertEquals("Jane Doe", doc.buyerName)
    assertEquals("John Smith", doc.sellerName)
    assertTrue(doc.isBuyerSigned)
    assertTrue(doc.isSellerSigned)
    assertTrue(doc.isFullyExecuted)

    // Verify statutory covenants
    assertTrue(doc.titleRetentionSecurityClause.contains("Uniform Commercial Code"))
    assertTrue(doc.titleRetentionSecurityClause.contains("Certificate of Title"))
    assertTrue(doc.titleRetentionSecurityClause.contains("purchase-money security interest"))
    assertTrue(doc.titleRetentionSecurityClause.contains("John Smith"))

    assertTrue(doc.defaultAndCureClause.contains("10 calendar days"))
    assertTrue(doc.defaultAndCureClause.contains("right to cure"))

    assertTrue(doc.prepaymentClause.contains("without premium or penalty"))

    // Format chat summary
    val chatSummary = InstallmentPromissoryNoteEngine.formatChatSummary(doc)
    assertTrue(chatSummary.contains("Get Now Pay Later Agreement"))
    assertTrue(chatSummary.contains("2021 Toyota Camry SE"))
    assertTrue(chatSummary.contains("Fully Executed (Dual Signatures)"))
  }

  @Test
  fun `promissory note pdf exporter writes valid pdf stream and file with dual signatures`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val schedule = InstallmentPromissoryNoteEngine.calculateSchedule(
      purchasePriceUsd = 20_000L,
      downPaymentUsd = 2_000L,
      termMonths = 36,
      cadence = "Monthly",
      cureGraceDays = 7
    )

    val doc = InstallmentPromissoryNoteEngine.buildDocument(
      roomCode = "RM-CA-5678",
      vehicleTitle = "2020 Honda Accord EX-L",
      vin = "1HGCV1F34LA123456",
      governingState = "CA",
      buyerName = "Bob Buyer",
      sellerName = "Sam Seller",
      schedule = schedule,
      buyerSignature = PromissoryPartySignature(
        name = "Bob Buyer",
        role = "Buyer / Debtor",
        typedSignature = "Bob Buyer",
        signedAtFormatted = "Dec 20, 2026 · 2:00 PM"
      ),
      sellerSignature = null
    )

    // Fallback stream write (%PDF-1.4 header, xref, trailer, %%EOF)
    val output = java.io.ByteArrayOutputStream()
    PromissoryNotePdfExporter.writeFallbackPdf14(doc, output)
    val pdfBytes = output.toByteArray()
    assertTrue(pdfBytes.isNotEmpty())
    val pdfStr = String(pdfBytes, Charsets.US_ASCII)
    assertTrue(pdfStr.startsWith("%PDF-1.4"))
    assertTrue(pdfStr.contains("xref"))
    assertTrue(pdfStr.contains("trailer"))
    assertTrue(pdfStr.trimEnd().endsWith("%%EOF"))

    // File generation in app cache
    val generatedFile = PromissoryNotePdfExporter.createPdfFile(context, doc)
    try {
      assertTrue(generatedFile.exists())
      assertTrue(generatedFile.length() > 500L)
      assertTrue(generatedFile.name.startsWith("PromissoryNote_"))
    } finally {
      generatedFile.delete()
    }

    // ClosingRoom GNPL helpers and properties
    val room = ClosingRoom(
      id = "test_gnpl_room",
      roomId = "test_gnpl_room",
      roomCode = "RM-TEST",
      creatorId = "user_1",
      buyerId = "user_1",
      sellerId = "user_2",
      participantIds = listOf("user_1", "user_2"),
      originStateCode = "CA",
      destinationStateCode = "NV",
      vehicleTitle = "2020 Honda Accord EX-L",
      vin = "1HGCV1F34LA123456",
      salePriceUsd = 20_000L,
      payLaterEnabled = true,
      payLaterDownPaymentUsd = 2_000L,
      payLaterFinancedAmountUsd = 18_000L,
      payLaterTermMonths = 36,
      payLaterCadence = "Monthly",
      payLaterInstallmentAmountUsd = 500L,
      payLaterTotalInstallments = 36,
      payLaterCureGraceDays = 7,
      payLaterNoteAgreementCode = schedule.agreementCode
    )
    assertTrue(room.isPayLaterDeal())
    assertTrue(room.payLaterEnabled)
    assertEquals(2_000L, room.payLaterDownPaymentUsd)
    assertEquals(18_000L, room.payLaterFinancedAmountUsd)
    assertEquals(36, room.payLaterTermMonths)
    assertEquals("Monthly", room.payLaterCadence)
    assertEquals(500L, room.payLaterInstallmentAmountUsd)
    assertEquals(36, room.payLaterTotalInstallments)
    assertEquals(7, room.payLaterCureGraceDays)
    assertEquals(schedule.agreementCode, room.payLaterNoteAgreementCode)
  }

  @Test
  fun closingStageMapping_mapsAllLegacyNineStepsIntoFiveGuidedStages() {
    assertEquals(com.example.data.model.ClosingStage.DEAL_RULES, com.example.data.model.ClosingStage.fromLegacyStep(0))
    assertEquals(com.example.data.model.ClosingStage.DEAL_RULES, com.example.data.model.ClosingStage.fromLegacyStep(1))
    assertEquals(com.example.data.model.ClosingStage.PAYMENT, com.example.data.model.ClosingStage.fromLegacyStep(2))
    assertEquals(com.example.data.model.ClosingStage.SIGN_CONFIRM, com.example.data.model.ClosingStage.fromLegacyStep(3))
    assertEquals(com.example.data.model.ClosingStage.EXTRAS, com.example.data.model.ClosingStage.fromLegacyStep(4))
    assertEquals(com.example.data.model.ClosingStage.EXTRAS, com.example.data.model.ClosingStage.fromLegacyStep(5))
    assertEquals(com.example.data.model.ClosingStage.EXTRAS, com.example.data.model.ClosingStage.fromLegacyStep(6))
    assertEquals(com.example.data.model.ClosingStage.EXTRAS, com.example.data.model.ClosingStage.fromLegacyStep(7))
    assertEquals(com.example.data.model.ClosingStage.PACKET, com.example.data.model.ClosingStage.fromLegacyStep(8))
    assertEquals(5, com.example.data.model.ClosingStage.all.size)
  }

  @Test
  fun dualPartyPaymentHandshake_transitionsFromDueToSentToVerifiedPaidAndSupportsUndo() {
    val engine = com.example.data.model.ClosingConfirmationEngine
    val id = "pm_down_payment"

    assertEquals(
      com.example.data.model.MilestoneConfirmationState.DUE,
      engine.resolveMilestoneState(id, emptySet(), emptySet(), emptySet())
    )

    // Buyer marks sent with optional reference note -> Waiting on Seller, NOT yet completed
    val afterSent = engine.markBuyerSent(
      milestoneId = id,
      referenceNote = "Cashier check #4021",
      buyerSentIds = emptySet(),
      sellerConfirmedIds = emptySet(),
      completedIds = emptySet(),
      timestamps = emptyMap(),
      referenceNotes = emptyMap(),
      stamp = "Dec 21, 2026 · 10:00 AM"
    )
    assertEquals(
      com.example.data.model.MilestoneConfirmationState.BUYER_SENT,
      engine.resolveMilestoneState(id, afterSent.buyerSentIds, afterSent.sellerConfirmedIds, afterSent.completedIds)
    )
    assertFalse(afterSent.completedIds.contains(id))
    assertEquals("Cashier check #4021", afterSent.referenceNotes[id])

    // Seller confirms receipt -> Verified Paid and completed
    val afterConfirm = engine.markSellerConfirmed(
      milestoneId = id,
      buyerSentIds = afterSent.buyerSentIds,
      sellerConfirmedIds = afterSent.sellerConfirmedIds,
      completedIds = afterSent.completedIds,
      timestamps = afterSent.timestamps,
      referenceNotes = afterSent.referenceNotes,
      stamp = "Dec 21, 2026 · 10:15 AM"
    )
    assertEquals(
      com.example.data.model.MilestoneConfirmationState.VERIFIED_PAID,
      engine.resolveMilestoneState(id, afterConfirm.buyerSentIds, afterConfirm.sellerConfirmedIds, afterConfirm.completedIds)
    )
    assertTrue(afterConfirm.completedIds.contains(id))

    // Undo resets cleanly back to DUE
    val afterUndo = engine.undoMilestone(
      milestoneId = id,
      buyerSentIds = afterConfirm.buyerSentIds,
      sellerConfirmedIds = afterConfirm.sellerConfirmedIds,
      completedIds = afterConfirm.completedIds,
      timestamps = afterConfirm.timestamps,
      referenceNotes = afterConfirm.referenceNotes
    )
    assertEquals(
      com.example.data.model.MilestoneConfirmationState.DUE,
      engine.resolveMilestoneState(id, afterUndo.buyerSentIds, afterUndo.sellerConfirmedIds, afterUndo.completedIds)
    )
    assertTrue(afterUndo.referenceNotes.isEmpty())

    // Legacy completed-only room resolves as VERIFIED_PAID for backward compatibility
    assertEquals(
      com.example.data.model.MilestoneConfirmationState.VERIFIED_PAID,
      engine.resolveMilestoneState(id, emptySet(), emptySet(), setOf(id))
    )
  }

  @Test
  fun packetTabsAndNoteSignatures_gatePromissoryTabAndRequireIntentAttestation() {
    val engine = com.example.data.model.ClosingConfirmationEngine
    assertEquals(
      listOf(
        com.example.data.model.ClosingPacketTab.BILL_OF_SALE,
        com.example.data.model.ClosingPacketTab.AUDIT_LOG
      ),
      engine.packetTabs(payLaterEnabled = false)
    )
    assertEquals(
      listOf(
        com.example.data.model.ClosingPacketTab.BILL_OF_SALE,
        com.example.data.model.ClosingPacketTab.PROMISSORY_NOTE,
        com.example.data.model.ClosingPacketTab.AUDIT_LOG
      ),
      engine.packetTabs(payLaterEnabled = true)
    )

    val unattested = com.example.data.model.NoteSignatureSnapshot(
      buyerTypedSig = "/s/ Bob Buyer",
      buyerIntentAttested = false,
      sellerTypedSig = "/s/ Alice Seller",
      sellerIntentAttested = true
    )
    assertFalse(unattested.buyerSigned)
    assertTrue(unattested.sellerSigned)
    assertFalse(unattested.bothSigned)
    assertEquals(1, unattested.signedCount)

    val bothSigned = unattested.copy(buyerIntentAttested = true, buyerSignedAt = "Dec 21, 2026")
    assertTrue(bothSigned.bothSigned)
    assertEquals(2, bothSigned.signedCount)

    val summary = engine.formatDualSignedNoteChatMessage(
      roomCode = "CR-CANV-1024",
      vehicleTitle = "2020 Honda Accord EX-L",
      agreementCode = "PN-18000-36M",
      principalFinancedUsd = 18_000L,
      periodicAmountUsd = 500L,
      cadence = "Monthly",
      totalInstallments = 36,
      noteSignatures = bothSigned
    )
    assertTrue(summary.contains("Signed by Buyer & Seller (2/2)"))
    assertTrue(summary.contains("Seller holds physical title until full payoff"))
  }

  @Test
  fun coachPrompt_adaptsNextActionForBuyerAndSellerTurns() {
    val engine = com.example.data.model.ClosingConfirmationEngine
    val milestones = listOf(
      com.example.data.model.PaymentMilestoneItem(
        id = "pm_down",
        title = "Down Payment",
        detail = "Due at pickup",
        amountUsd = 2_000L,
        isVerificationStep = false
      )
    )

    val sellerConfirmPrompt = engine.buildCoachPrompt(
      role = com.example.data.model.ClosingPartyRole.SELLER,
      payLaterEnabled = true,
      paymentMilestones = milestones,
      buyerSentIds = setOf("pm_down"),
      sellerConfirmedIds = emptySet(),
      legacyCompletedIds = emptySet(),
      remainingBillSignatures = 1,
      noteSignatures = com.example.data.model.NoteSignatureSnapshot(),
      coSignerPending = false,
      notaryPending = false,
      billOfSaleGeneratedAt = null
    )
    assertTrue(sellerConfirmPrompt.isYourTurn)
    assertEquals(com.example.data.model.ClosingStage.PAYMENT, sellerConfirmPrompt.targetStage)
    assertTrue(sellerConfirmPrompt.headline.contains("confirm Down Payment"))

    val buyerWaitingPrompt = engine.buildCoachPrompt(
      role = com.example.data.model.ClosingPartyRole.BUYER,
      payLaterEnabled = true,
      paymentMilestones = milestones,
      buyerSentIds = setOf("pm_down"),
      sellerConfirmedIds = emptySet(),
      legacyCompletedIds = emptySet(),
      remainingBillSignatures = 1,
      noteSignatures = com.example.data.model.NoteSignatureSnapshot(),
      coSignerPending = false,
      notaryPending = false,
      billOfSaleGeneratedAt = null
    )
    assertFalse(buyerWaitingPrompt.isYourTurn)
    assertTrue(buyerWaitingPrompt.headline.contains("Waiting on seller"))

    val signNotePrompt = engine.buildCoachPrompt(
      role = com.example.data.model.ClosingPartyRole.BUYER,
      payLaterEnabled = true,
      paymentMilestones = milestones,
      buyerSentIds = setOf("pm_down"),
      sellerConfirmedIds = setOf("pm_down"),
      legacyCompletedIds = setOf("pm_down"),
      remainingBillSignatures = 0,
      noteSignatures = com.example.data.model.NoteSignatureSnapshot(),
      coSignerPending = false,
      notaryPending = false,
      billOfSaleGeneratedAt = null
    )
    assertTrue(signNotePrompt.isYourTurn)
    assertEquals(com.example.data.model.ClosingStage.SIGN_CONFIRM, signNotePrompt.targetStage)
    assertTrue(signNotePrompt.headline.contains("sign the Promissory Note"))
  }

  @Test
  fun gigLeaseEngine_validatesMinimumAge21AndDateFormats() {
    val today = java.util.Calendar.getInstance().apply {
      clear()
      set(2026, java.util.Calendar.DECEMBER, 21)
    }
    assertEquals(21, GigLeaseEngine.calculateAgeYears("12/21/2005", today))
    assertTrue(GigLeaseEngine.meetsMinimumAge21("12/21/2005", today))
    assertTrue(GigLeaseEngine.meetsMinimumAge21("2005-12-21", today))

    // Day before 21st birthday -> 20 years old -> rejected
    assertEquals(20, GigLeaseEngine.calculateAgeYears("12/22/2005", today))
    assertFalse(GigLeaseEngine.meetsMinimumAge21("12/22/2005", today))

    // Invalid calendar dates / malformed inputs -> rejected
    assertNull(GigLeaseEngine.calculateAgeYears("02/30/2000", today))
    assertNull(GigLeaseEngine.calculateAgeYears("not-a-date", today))
    assertFalse(GigLeaseEngine.meetsMinimumAge21("", today))
  }

  @Test
  fun gigLeaseEngine_computesBackgroundCheckWaiverOnlyWithProofAndQualifyingPlatform() {
    assertFalse(
      GigLeaseEngine.qualifiesForBackgroundFeeWaiver(
        selectedPlatformKeys = listOf(GigPlatformOption.UBER.key),
        hasApprovalScreenshot = false
      )
    )
    assertFalse(
      GigLeaseEngine.qualifiesForBackgroundFeeWaiver(
        selectedPlatformKeys = listOf(GigPlatformOption.OTHER.key),
        hasApprovalScreenshot = true
      )
    )
    assertFalse(
      GigLeaseEngine.qualifiesForBackgroundFeeWaiver(
        selectedPlatformKeys = emptyList(),
        hasApprovalScreenshot = true
      )
    )
    assertTrue(
      GigLeaseEngine.qualifiesForBackgroundFeeWaiver(
        selectedPlatformKeys = listOf(GigPlatformOption.AMAZON_FLEX.key),
        hasApprovalScreenshot = true
      )
    )
    assertTrue(
      GigLeaseEngine.qualifiesForBackgroundFeeWaiver(
        selectedPlatformKeys = listOf(GigPlatformOption.OTHER.key, GigPlatformOption.LYFT.key),
        hasApprovalScreenshot = true
      )
    )
  }

  @Test
  fun gigLeaseEngine_calculatesExactDueAtPickupLedgerForAllPlans() {
    // Ownership Weekly: $395 + $250 = $645 waived / $685 with $40 BG check
    val weeklyWaived = GigLeaseEngine.calculateLedger(GigLeasePlanType.OWNERSHIP_WEEKLY, backgroundCheckWaived = true)
    assertEquals(395L, weeklyWaived.firstPeriodUsd)
    assertEquals(250L, weeklyWaived.refundableDepositUsd)
    assertEquals(0L, weeklyWaived.backgroundCheckFeeUsd)
    assertEquals(645L, weeklyWaived.totalDueAtPickupUsd)

    val weeklyUnwaived = GigLeaseEngine.calculateLedger(GigLeasePlanType.OWNERSHIP_WEEKLY, backgroundCheckWaived = false)
    assertEquals(40L, weeklyUnwaived.backgroundCheckFeeUsd)
    assertEquals(685L, weeklyUnwaived.totalDueAtPickupUsd)

    // Ownership Pay As You Earn: $645 waived / $685 unwaived
    val payeWaived = GigLeaseEngine.calculateLedger(GigLeasePlanType.OWNERSHIP_PAY_AS_YOU_EARN, backgroundCheckWaived = true)
    assertEquals(645L, payeWaived.totalDueAtPickupUsd)
    assertTrue(payeWaived.plan.transfersTitle)

    val payeUnwaived = GigLeaseEngine.calculateLedger(GigLeasePlanType.OWNERSHIP_PAY_AS_YOU_EARN, backgroundCheckWaived = false)
    assertEquals(685L, payeUnwaived.totalDueAtPickupUsd)

    // 6-Month Lease: $415 + $250 = $665 waived / $705 unwaived
    val leaseWaived = GigLeaseEngine.calculateLedger(GigLeasePlanType.LEASE_SIX_MONTH, backgroundCheckWaived = true)
    assertEquals(415L, leaseWaived.firstPeriodUsd)
    assertEquals(665L, leaseWaived.totalDueAtPickupUsd)
    assertFalse(leaseWaived.plan.transfersTitle)

    val leaseUnwaived = GigLeaseEngine.calculateLedger(GigLeasePlanType.LEASE_SIX_MONTH, backgroundCheckWaived = false)
    assertEquals(705L, leaseUnwaived.totalDueAtPickupUsd)
  }

  @Test
  fun gigLeaseEngine_enforcesStepAAndFinalSubmissionConsents() {
    val today = java.util.Calendar.getInstance().apply {
      clear()
      set(2026, java.util.Calendar.DECEMBER, 21)
    }
    val validApp = GigLeaseApplication(
      applicationId = "gig_test_1",
      userId = "user_1",
      dateOfBirth = "05/10/1995",
      streetAddress = "123 Civic Way",
      city = "Austin",
      stateCode = "TX",
      zipCode = "78701",
      driverLicenseNumber = "DL1234567",
      licenseExpiration = "08/2029",
      licensePhotoBase64 = "aGVsbG8=",
      licenseValidNonSuspended = true,
      noDuiPast5Years = true,
      noMajorAccidentsPast3Years = true,
      mvrConsentAccepted = true,
      intendedUses = listOf(GigIntendedUse.RIDESHARE.key),
      activeGigPlatforms = listOf(GigPlatformOption.UBER.key),
      rideshareEndorsementAcknowledged = true,
      sixMonthMinimumAcknowledged = true,
      conditionalBgCheckAuthorized = true,
      termsPrivacyCertified = true
    )

    assertNull(GigLeaseEngine.validateStepA(validApp, today))
    assertNull(GigLeaseEngine.validateStepB(validApp))
    assertNull(GigLeaseEngine.validateSubmission(validApp, today))

    assertNotNull(GigLeaseEngine.validateStepA(validApp.copy(dateOfBirth = "05/10/2010"), today))
    assertNotNull(GigLeaseEngine.validateStepA(validApp.copy(licensePhotoBase64 = null), today))
    assertNotNull(GigLeaseEngine.validateStepA(validApp.copy(mvrConsentAccepted = false), today))
    assertNotNull(GigLeaseEngine.validateStepB(validApp.copy(intendedUses = emptyList())))
    assertNotNull(GigLeaseEngine.validateSubmission(validApp.copy(rideshareEndorsementAcknowledged = false), today))
    assertNotNull(GigLeaseEngine.validateSubmission(validApp.copy(sixMonthMinimumAcknowledged = false), today))
    assertNotNull(GigLeaseEngine.validateSubmission(validApp.copy(conditionalBgCheckAuthorized = false), today))
    assertNotNull(GigLeaseEngine.validateSubmission(validApp.copy(termsPrivacyCertified = false), today))
  }

  @Test
  fun gigLeaseTrackingEngine_computesCountsPriorityOrderAndFilterMatches() {
    val older = com.google.firebase.Timestamp(1_700_000_000L, 0)
    val newer = com.google.firebase.Timestamp(1_700_050_000L, 0)
    val apps = listOf(
      GigLeaseApplication(applicationId = "app_withdrawn", status = GigLeaseApplicationStatus.WITHDRAWN.key, updatedAt = newer),
      GigLeaseApplication(applicationId = "app_draft", status = GigLeaseApplicationStatus.DRAFT.key, updatedAt = newer),
      GigLeaseApplication(applicationId = "app_sub_old", status = GigLeaseApplicationStatus.SUBMITTED.key, updatedAt = older),
      GigLeaseApplication(applicationId = "app_sub_new", status = GigLeaseApplicationStatus.SUBMITTED.key, updatedAt = newer),
      GigLeaseApplication(applicationId = "app_action", status = GigLeaseApplicationStatus.ACTION_NEEDED.key, updatedAt = older),
      GigLeaseApplication(applicationId = "app_approved", status = GigLeaseApplicationStatus.APPROVED.key, updatedAt = newer)
    )

    val counts = GigLeaseTrackingEngine.computeCounts(apps)
    assertEquals(6, counts.allCount)
    assertEquals(1, counts.actionNeededCount)
    assertEquals(2, counts.inReviewCount)
    assertEquals(1, counts.approvedCount)
    assertEquals(1, counts.draftCount)
    assertEquals(1, counts.withdrawnCount)
    assertEquals(2, counts.countFor(GigLeaseFilterChip.IN_REVIEW))
    assertTrue(GigLeaseTrackingEngine.hasActiveLiveReview(apps))

    val sortedIds = GigLeaseTrackingEngine.sortByPriority(apps).map { it.applicationId }
    assertEquals(
      listOf("app_action", "app_sub_new", "app_sub_old", "app_approved", "app_draft", "app_withdrawn"),
      sortedIds
    )
    assertEquals("app_action", GigLeaseTrackingEngine.topPriorityApplication(apps)?.applicationId)

    assertEquals(
      listOf("app_sub_new", "app_sub_old"),
      GigLeaseTrackingEngine.filterApplications(apps, GigLeaseFilterChip.IN_REVIEW).map { it.applicationId }
    )
    assertEquals(
      listOf("app_withdrawn"),
      GigLeaseTrackingEngine.filterApplications(apps, GigLeaseFilterChip.WITHDRAWN).map { it.applicationId }
    )
  }

  @Test
  fun gigLeaseTrackingEngine_buildsFourStageTimelinesAcrossAllStatusesAndStages() {
    val draftTl = GigLeaseTrackingEngine.buildTimeline(
      GigLeaseApplication(applicationId = "a1", status = GigLeaseApplicationStatus.DRAFT.key)
    )
    assertEquals(4, draftTl.steps.size)
    assertEquals(GigLeaseTimelineTone.NEUTRAL, draftTl.tone)

    val queuedTl = GigLeaseTrackingEngine.buildTimeline(
      GigLeaseApplication(applicationId = "a2", status = GigLeaseApplicationStatus.SUBMITTED.key, reviewStage = "SUBMITTED")
    )
    assertEquals(0.30f, queuedTl.progressFraction, 0.001f)
    assertEquals(GigLeaseTimelineTone.COBALT, queuedTl.tone)

    val fleetTl = GigLeaseTrackingEngine.buildTimeline(
      GigLeaseApplication(
        applicationId = "a3",
        status = GigLeaseApplicationStatus.SUBMITTED.key,
        reviewStage = "FLEET_REVIEW",
        backgroundCheckFeeWaived = true
      )
    )
    assertEquals(0.75f, fleetTl.progressFraction, 0.001f)
    assertTrue(fleetTl.steps[2].detail.contains("$40 waived"))

    val actionTl = GigLeaseTrackingEngine.buildTimeline(
      GigLeaseApplication(
        applicationId = "a4",
        status = GigLeaseApplicationStatus.ACTION_NEEDED.key,
        reviewerNote = "Upload clearer driver's license photo."
      )
    )
    assertEquals(GigLeaseTimelineTone.AMBER, actionTl.tone)
    assertEquals("Upload clearer driver's license photo.", actionTl.subtitle)

    val approvedTl = GigLeaseTrackingEngine.buildTimeline(
      GigLeaseApplication(applicationId = "a5", status = GigLeaseApplicationStatus.APPROVED.key)
    )
    assertEquals(1.0f, approvedTl.progressFraction, 0.001f)
    assertEquals(GigLeaseTimelineTone.EMERALD, approvedTl.tone)
    assertTrue(approvedTl.steps.all { it.completed })

    val withdrawnTl = GigLeaseTrackingEngine.buildTimeline(
      GigLeaseApplication(applicationId = "a6", status = GigLeaseApplicationStatus.WITHDRAWN.key)
    )
    assertEquals(GigLeaseTimelineTone.NEUTRAL, withdrawnTl.tone)
    assertFalse(GigLeaseTrackingEngine.hasActiveLiveReview(
      listOf(GigLeaseApplication(applicationId = "a6", status = GigLeaseApplicationStatus.WITHDRAWN.key))
    ))
  }

  @Test
  fun gigLeaseTrackingEngine_formatsRelativeTimestampsAndWithdrawEligibility() {
    val nowMs = 1_700_086_400_000L
    val justNow = com.google.firebase.Timestamp(nowMs / 1000L, 0)
    val fiveMinAgo = com.google.firebase.Timestamp((nowMs - 5 * 60_000L) / 1000L, 0)
    val twoHoursAgo = com.google.firebase.Timestamp((nowMs - 2 * 3_600_000L) / 1000L, 0)
    assertEquals("Just now", GigLeaseTrackingEngine.formatRelativeUpdated(justNow, nowMs))
    assertEquals("5m ago", GigLeaseTrackingEngine.formatRelativeUpdated(fiveMinAgo, nowMs))
    assertEquals("2h ago", GigLeaseTrackingEngine.formatRelativeUpdated(twoHoursAgo, nowMs))

    assertTrue(GigLeaseApplication(status = GigLeaseApplicationStatus.SUBMITTED.key).canWithdraw())
    assertTrue(GigLeaseApplication(status = GigLeaseApplicationStatus.ACTION_NEEDED.key).canWithdraw())
    assertFalse(GigLeaseApplication(status = GigLeaseApplicationStatus.DRAFT.key).canWithdraw())
    assertFalse(GigLeaseApplication(status = GigLeaseApplicationStatus.APPROVED.key).canWithdraw())
    assertFalse(GigLeaseApplication(status = GigLeaseApplicationStatus.WITHDRAWN.key).canWithdraw())
  }

  @Test
  fun gigLeasePickupPaymentEngine_detectsOnlyLiveTransitionsIntoApprovedOrActionNeeded() {
    val subApp = GigLeaseApplication(applicationId = "a1", vehicleTitle = "2022 Corolla", status = GigLeaseApplicationStatus.SUBMITTED.key)
    val approvedApp = subApp.copy(status = GigLeaseApplicationStatus.APPROVED.key)
    val actionApp = GigLeaseApplication(applicationId = "a2", vehicleTitle = "2023 Prius", status = GigLeaseApplicationStatus.ACTION_NEEDED.key)
    val withdrawnApp = subApp.copy(status = GigLeaseApplicationStatus.WITHDRAWN.key)

    // Initial snapshot load (previousStatuses == null) -> never emits stale alerts
    assertTrue(GigLeasePickupPaymentEngine.detectStatusTransitions(null, listOf(approvedApp, actionApp)).isEmpty())

    // Transition from SUBMITTED -> APPROVED fires exactly one alert
    val prev = mapOf("a1" to GigLeaseApplicationStatus.SUBMITTED, "a2" to GigLeaseApplicationStatus.ACTION_NEEDED)
    val alerts = GigLeasePickupPaymentEngine.detectStatusTransitions(prev, listOf(approvedApp, actionApp))
    assertEquals(1, alerts.size)
    assertEquals("a1", alerts.first().applicationId)
    assertEquals(GigLeaseApplicationStatus.APPROVED, alerts.first().newStatus)
    assertTrue(alerts.first().title.contains("Approved"))

    // Unchanged snapshot emits zero duplicate alerts
    val prevAfter = mapOf("a1" to GigLeaseApplicationStatus.APPROVED, "a2" to GigLeaseApplicationStatus.ACTION_NEEDED)
    assertTrue(GigLeasePickupPaymentEngine.detectStatusTransitions(prevAfter, listOf(approvedApp, actionApp)).isEmpty())

    // Transition to WITHDRAWN does not trigger an action/approved alert
    assertTrue(GigLeasePickupPaymentEngine.detectStatusTransitions(prev, listOf(withdrawnApp)).isEmpty())
  }

  @Test
  fun gigLeasePickupPaymentEngine_computesPickupChecklistProgress() {
    val empty = GigLeasePickupPaymentEngine.checklistProgress(emptyList())
    assertEquals(0, empty.completedCount)
    assertEquals(5, empty.totalCount)
    assertFalse(empty.readyForPickup)

    val partial = GigLeasePickupPaymentEngine.checklistProgress(listOf("pk_dl", "pk_ins", "unknown_id"))
    assertEquals(2, partial.completedCount)
    assertEquals(0.4f, partial.progressFraction, 0.001f)
    assertFalse(partial.readyForPickup)

    val complete = GigLeasePickupPaymentEngine.checklistProgress(GigLeasePickupPaymentEngine.validPickupItemIds)
    assertEquals(5, complete.completedCount)
    assertEquals(1.0f, complete.progressFraction, 0.001f)
    assertTrue(complete.readyForPickup)
  }

  @Test
  fun gigLeasePickupPaymentEngine_calculatesWeeklyPayeAndSixMonthSchedules() {
    // Weekly Ownership: 2 weeks logged -> 76 remaining out of 78
    val weeklyApp = GigLeaseApplication(
      planType = GigLeasePlanType.OWNERSHIP_WEEKLY.key,
      pickupSettlementConfirmed = true,
      leasePaymentLogs = listOf(
        GigLeasePaymentLog(paymentId = "p1", amountUsd = 395L, daysCovered = 7),
        GigLeasePaymentLog(paymentId = "p2", amountUsd = 395L, daysCovered = 7)
      )
    )
    val weekly = GigLeasePickupPaymentEngine.calculateScheduleProgress(weeklyApp)
    assertEquals(790L, weekly.totalLoggedPaymentsUsd)
    assertEquals(2, weekly.completedFullWeeks)
    assertEquals(78, weekly.targetWeeks)
    assertEquals(76, weekly.remainingWeeks)
    assertTrue(weekly.milestoneLabel.contains("\$0 buyout"))

    // Pay As You Earn: 10 days logged -> 1 full week + 3/7 toward next week
    val payeApp = GigLeaseApplication(
      planType = GigLeasePlanType.OWNERSHIP_PAY_AS_YOU_EARN.key,
      pickupSettlementConfirmed = true,
      leasePaymentLogs = listOf(
        GigLeasePaymentLog(paymentId = "p1", amountUsd = 420L, daysCovered = 7),
        GigLeasePaymentLog(paymentId = "p2", amountUsd = 180L, daysCovered = 3)
      )
    )
    val paye = GigLeasePickupPaymentEngine.calculateScheduleProgress(payeApp)
    assertEquals(600L, paye.totalLoggedPaymentsUsd)
    assertEquals(10, paye.totalDaysCovered)
    assertEquals(1, paye.completedFullWeeks)
    assertEquals(77, paye.remainingWeeks)
    assertTrue(paye.nextDueLabel.contains("3/7 days"))

    // 6-Month Lease: 26-week minimum, no ownership transfer
    val leaseApp = GigLeaseApplication(
      planType = GigLeasePlanType.LEASE_SIX_MONTH.key,
      pickupSettlementConfirmed = true,
      leasePaymentLogs = List(26) { idx ->
        GigLeasePaymentLog(paymentId = "l$idx", amountUsd = 415L, daysCovered = 7)
      }
    )
    val lease = GigLeasePickupPaymentEngine.calculateScheduleProgress(leaseApp)
    assertEquals(26, lease.targetWeeks)
    assertEquals(0, lease.remainingWeeks)
    assertEquals(1.0f, lease.progressFraction, 0.001f)
    assertTrue(lease.milestoneLabel.contains("lease return"))
  }

  @Test
  fun gigLeasePickupPaymentEngine_sanitizesPaymentLogsWithinBounds() {
    val sanitized = GigLeasePickupPaymentEngine.sanitizePaymentLog(
      GigLeasePaymentLog(
        paymentId = "  ",
        amountUsd = -50L,
        daysCovered = 0,
        paidDateIso = "",
        referenceNote = "n".repeat(200),
        createdAtMillis = 0L
      ),
      fallbackDateIso = "2026-12-21"
    )
    assertTrue(sanitized.paymentId.startsWith("pmt_"))
    assertEquals(1L, sanitized.amountUsd)
    assertEquals(1, sanitized.daysCovered)
    assertEquals("2026-12-21", sanitized.paidDateIso)
    assertEquals(GigLeasePickupPaymentEngine.MAX_PAYMENT_NOTE_CHARS, sanitized.referenceNote.length)
  }
}
