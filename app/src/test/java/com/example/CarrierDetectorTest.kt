package com.example

import com.example.carrier.CarrierDetector
import com.example.model.Parcel
import com.example.model.ParcelScope
import com.example.model.ParcelStatus
import com.example.ui.viewmodel.ParcelDashboardViewModel
import com.example.ui.viewmodel.ParcelFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CarrierDetectorTest {

    @Test
    fun `detects UPU S10 Japan Post international parcel`() {
        val result = CarrierDetector.detect("ee123456785jp")
        val primary = result.primaryMatch
        assertEquals("EE123456785JP", result.normalizedCode)
        assertEquals("japan_post", primary?.carrier?.id)
        assertEquals(ParcelScope.INTERNATIONAL, primary?.suggestedScope)
        assertEquals("JP", primary?.originCountryCode)
    }

    @Test
    fun `detects UPS 1Z tracking number with valid check digit`() {
        val result = CarrierDetector.detect("1Z999AA10123456784")
        val primary = result.primaryMatch
        assertEquals("ups", primary?.carrier?.id)
        assertTrue(primary?.checksumVerified == true)
    }

    @Test
    fun `detects Amazon Logistics TBA local parcel`() {
        val result = CarrierDetector.detect("TBA309847125004")
        val primary = result.primaryMatch
        assertEquals("amazon_logistics", primary?.carrier?.id)
        assertEquals(ParcelScope.LOCAL, primary?.suggestedScope)
    }

    @Test
    fun `detects SF Express and USPS formats`() {
        assertEquals("sf_express", CarrierDetector.detect("SF1628492038471").primaryMatch?.carrier?.id)
        assertEquals("usps", CarrierDetector.detect("9400111899223344556677").primaryMatch?.carrier?.id)
    }

    @Test
    fun `extracts tracking code from carrier QR URL`() {
        val extracted = CarrierDetector.normalizeCode("https://www.fedex.com/fedextrack/?trknbr=771234567890")
        assertEquals("771234567890", extracted)
    }

    @Test
    fun `dashboard filter separates international local customs and archived`() {
        val parcels = listOf(
            Parcel(id = "1", label = "Tokyo Keycaps", scope = ParcelScope.INTERNATIONAL.name, status = ParcelStatus.CUSTOMS.name),
            Parcel(id = "2", label = "Local Desk Stand", scope = ParcelScope.LOCAL.name, status = ParcelStatus.IN_TRANSIT.name),
            Parcel(id = "3", label = "Old Box", scope = ParcelScope.LOCAL.name, status = ParcelStatus.DELIVERED.name, archived = true),
        )
        assertEquals(2, ParcelDashboardViewModel.applyFilterAndSearch(parcels, ParcelFilter.ALL, "").size)
        assertEquals(1, ParcelDashboardViewModel.applyFilterAndSearch(parcels, ParcelFilter.INTERNATIONAL, "").size)
        assertEquals(1, ParcelDashboardViewModel.applyFilterAndSearch(parcels, ParcelFilter.LOCAL, "").size)
        assertEquals(1, ParcelDashboardViewModel.applyFilterAndSearch(parcels, ParcelFilter.CUSTOMS, "").size)
        assertEquals(1, ParcelDashboardViewModel.applyFilterAndSearch(parcels, ParcelFilter.ARCHIVED, "").size)
        assertEquals(1, ParcelDashboardViewModel.applyFilterAndSearch(parcels, ParcelFilter.ALL, "tokyo").size)
    }
}
