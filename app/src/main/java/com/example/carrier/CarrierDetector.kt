package com.example.carrier

import com.example.model.ParcelScope
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

data class CarrierInfo(
    val id: String,
    val name: String,
    val defaultScope: ParcelScope,
    val regionLabel: String,
    val defaultServiceType: String,
    val trackingUrlTemplate: String,
    val sampleFormatHint: String,
    val supportsInternational: Boolean = true,
    val supportsLocal: Boolean = true,
) {
    fun buildTrackingUrl(trackingNumber: String): String {
        val encoded = URLEncoder.encode(trackingNumber.trim().uppercase(Locale.US), "UTF-8")
        return trackingUrlTemplate.replace("{code}", encoded)
    }
}

data class CarrierMatch(
    val carrier: CarrierInfo,
    val suggestedScope: ParcelScope,
    val confidenceLabel: String,
    val originCountryCode: String = "",
    val originCountryName: String = "",
    val suggestedServiceType: String = carrier.defaultServiceType,
    val checksumVerified: Boolean = false,
)

data class DetectionResult(
    val normalizedCode: String,
    val matches: List<CarrierMatch>,
) {
    val primaryMatch: CarrierMatch?
        get() = matches.firstOrNull()
}

object CarrierRegistry {
    val carriers: List<CarrierInfo> = listOf(
        CarrierInfo(
            id = "dhl_express",
            name = "DHL Express",
            defaultScope = ParcelScope.INTERNATIONAL,
            regionLabel = "Global Air Express",
            defaultServiceType = "Express Worldwide",
            trackingUrlTemplate = "https://www.dhl.com/global-en/home/tracking.html?tracking-id={code}",
            sampleFormatHint = "10 digits or JJD00...",
        ),
        CarrierInfo(
            id = "fedex",
            name = "FedEx",
            defaultScope = ParcelScope.INTERNATIONAL,
            regionLabel = "Global & North America",
            defaultServiceType = "International Priority",
            trackingUrlTemplate = "https://www.fedex.com/fedextrack/?trknbr={code}",
            sampleFormatHint = "12, 15, or 20 digits",
        ),
        CarrierInfo(
            id = "ups",
            name = "UPS",
            defaultScope = ParcelScope.INTERNATIONAL,
            regionLabel = "Global & Domestic",
            defaultServiceType = "UPS Worldwide / Ground",
            trackingUrlTemplate = "https://www.ups.com/track?tracknum={code}",
            sampleFormatHint = "1Z + 16 characters",
        ),
        CarrierInfo(
            id = "usps",
            name = "USPS",
            defaultScope = ParcelScope.LOCAL,
            regionLabel = "United States & International",
            defaultServiceType = "Priority Mail",
            trackingUrlTemplate = "https://tools.usps.com/go/TrackConfirmAction?tLabels={code}",
            sampleFormatHint = "9400... (20-22 digits) or XX...US",
        ),
        CarrierInfo(
            id = "amazon_logistics",
            name = "Amazon Logistics",
            defaultScope = ParcelScope.LOCAL,
            regionLabel = "Local Last-Mile",
            defaultServiceType = "Same-Day / Prime Local",
            trackingUrlTemplate = "https://track.amazon.com/tracking/{code}",
            sampleFormatHint = "TBA + 12 digits",
            supportsInternational = false,
        ),
        CarrierInfo(
            id = "japan_post",
            name = "Japan Post / EMS",
            defaultScope = ParcelScope.INTERNATIONAL,
            regionLabel = "Japan International",
            defaultServiceType = "EMS Express / ePacket",
            trackingUrlTemplate = "https://trackings.post.japanpost.jp/services/srv/search/?requestNo1={code}&locale=en",
            sampleFormatHint = "EE123456789JP",
        ),
        CarrierInfo(
            id = "royal_mail",
            name = "Royal Mail",
            defaultScope = ParcelScope.INTERNATIONAL,
            regionLabel = "United Kingdom",
            defaultServiceType = "International Tracked",
            trackingUrlTemplate = "https://www.royalmail.com/track-your-item#/tracking-results/{code}",
            sampleFormatHint = "XX123456789GB",
        ),
        CarrierInfo(
            id = "china_post",
            name = "China Post",
            defaultScope = ParcelScope.INTERNATIONAL,
            regionLabel = "China Cross-Border",
            defaultServiceType = "ePacket / Registered Air",
            trackingUrlTemplate = "https://t.17track.net/en#nums={code}",
            sampleFormatHint = "LX / RR + 9 digits + CN",
        ),
        CarrierInfo(
            id = "cainiao",
            name = "Cainiao Global",
            defaultScope = ParcelScope.INTERNATIONAL,
            regionLabel = "Asia-Pacific Cross-Border",
            defaultServiceType = "AliExpress Standard",
            trackingUrlTemplate = "https://global.cainiao.com/detail.htm?mailNoList={code}",
            sampleFormatHint = "LP... or CAINIAO...",
        ),
        CarrierInfo(
            id = "sf_express",
            name = "SF Express",
            defaultScope = ParcelScope.INTERNATIONAL,
            regionLabel = "Greater China & Global",
            defaultServiceType = "SF International Standard",
            trackingUrlTemplate = "https://www.sf-express.com/chn/en/dynamic_function/waybill/#search/bill-number/{code}",
            sampleFormatHint = "SF + 12-15 digits",
        ),
        CarrierInfo(
            id = "yunexpress",
            name = "YunExpress",
            defaultScope = ParcelScope.INTERNATIONAL,
            regionLabel = "Cross-Border E-Commerce",
            defaultServiceType = "Direct Air Line",
            trackingUrlTemplate = "https://www.yuntrack.com/Track/Detail?nums={code}",
            sampleFormatHint = "YT + 16 digits",
        ),
        CarrierInfo(
            id = "deutsche_post",
            name = "Deutsche Post / DHL Paket",
            defaultScope = ParcelScope.INTERNATIONAL,
            regionLabel = "Germany & Europe",
            defaultServiceType = "Warenpost International",
            trackingUrlTemplate = "https://www.dhl.de/en/privatkunden/pakete-empfangen/verfolgen.html?piececode={code}",
            sampleFormatHint = "XX123456789DE or 0034...",
        ),
        CarrierInfo(
            id = "canada_post",
            name = "Canada Post",
            defaultScope = ParcelScope.LOCAL,
            regionLabel = "Canada & Cross-Border",
            defaultServiceType = "Expedited Parcel",
            trackingUrlTemplate = "https://www.canadapost-postescanada.ca/track-reperage/en#/search?searchFor={code}",
            sampleFormatHint = "16 digits or XX...CA",
        ),
        CarrierInfo(
            id = "australia_post",
            name = "Australia Post",
            defaultScope = ParcelScope.LOCAL,
            regionLabel = "Australia & International",
            defaultServiceType = "Express Post",
            trackingUrlTemplate = "https://auspost.com.au/mypost/track/#/details/{code}",
            sampleFormatHint = "XX...AU or 13-23 chars",
        ),
        CarrierInfo(
            id = "dpd",
            name = "DPD",
            defaultScope = ParcelScope.LOCAL,
            regionLabel = "UK & Europe",
            defaultServiceType = "DPD Classic / Next Day",
            trackingUrlTemplate = "https://track.dpd.co.uk/parcels/{code}",
            sampleFormatHint = "14 digits",
        ),
        CarrierInfo(
            id = "evri",
            name = "Evri",
            defaultScope = ParcelScope.LOCAL,
            regionLabel = "United Kingdom Local",
            defaultServiceType = "Standard Courier",
            trackingUrlTemplate = "https://www.evri.com/track/parcel/{code}",
            sampleFormatHint = "H0... or 16 chars",
            supportsInternational = false,
        ),
        CarrierInfo(
            id = "j_and_t",
            name = "J&T Express",
            defaultScope = ParcelScope.LOCAL,
            regionLabel = "Southeast Asia & LATAM",
            defaultServiceType = "Local Express",
            trackingUrlTemplate = "https://www.jtexpress.ph/trajectoryQuery?waybillNo={code}",
            sampleFormatHint = "JT... or JO...",
        ),
        CarrierInfo(
            id = "ninja_van",
            name = "Ninja Van",
            defaultScope = ParcelScope.LOCAL,
            regionLabel = "Southeast Asia",
            defaultServiceType = "Next-Day Local",
            trackingUrlTemplate = "https://www.ninjavan.co/en-sg/tracking?id={code}",
            sampleFormatHint = "NJV...",
            supportsInternational = false,
        ),
        CarrierInfo(
            id = "ontrac",
            name = "OnTrac / LaserShip",
            defaultScope = ParcelScope.LOCAL,
            regionLabel = "US Regional Same/Next-Day",
            defaultServiceType = "Regional Ground",
            trackingUrlTemplate = "https://www.ontrac.com/tracking/?number={code}",
            sampleFormatHint = "C..., D..., or 1LS...",
            supportsInternational = false,
        ),
        CarrierInfo(
            id = "singpost",
            name = "SingPost",
            defaultScope = ParcelScope.INTERNATIONAL,
            regionLabel = "Singapore & Global",
            defaultServiceType = "Registered Air Parcel",
            trackingUrlTemplate = "https://www.singpost.com/track-items?track={code}",
            sampleFormatHint = "XX123456789SG",
        ),
        CarrierInfo(
            id = "korea_post",
            name = "Korea Post",
            defaultScope = ParcelScope.INTERNATIONAL,
            regionLabel = "South Korea",
            defaultServiceType = "EMS / K-Packet",
            trackingUrlTemplate = "https://service.epost.go.kr/trace.RetrieveEmsRigiTraceList.comm?POST_CODE={code}",
            sampleFormatHint = "XX123456789KR",
        ),
        CarrierInfo(
            id = "universal_postal",
            name = "Universal Postal / 17TRACK",
            defaultScope = ParcelScope.INTERNATIONAL,
            regionLabel = "220+ Global Carriers",
            defaultServiceType = "Global Multi-Carrier",
            trackingUrlTemplate = "https://t.17track.net/en#nums={code}",
            sampleFormatHint = "Any tracking number",
        ),
    )

    private val byId = carriers.associateBy { it.id }

    fun findById(id: String): CarrierInfo = byId[id] ?: byId.getValue("universal_postal")

    fun buildUniversalLookupUrl(trackingNumber: String): String =
        findById("universal_postal").buildTrackingUrl(trackingNumber)
}

object CarrierDetector {

    private data class CountryPostMeta(
        val countryName: String,
        val carrierId: String,
        val customCarrierName: String? = null,
    )

    private val upuCountryMap = mapOf(
        "JP" to CountryPostMeta("Japan", "japan_post"),
        "CN" to CountryPostMeta("China", "china_post"),
        "HK" to CountryPostMeta("Hong Kong", "universal_postal", "Hongkong Post"),
        "TW" to CountryPostMeta("Taiwan", "universal_postal", "Chunghwa Post"),
        "KR" to CountryPostMeta("South Korea", "korea_post"),
        "SG" to CountryPostMeta("Singapore", "singpost"),
        "GB" to CountryPostMeta("United Kingdom", "royal_mail"),
        "DE" to CountryPostMeta("Germany", "deutsche_post"),
        "FR" to CountryPostMeta("France", "universal_postal", "La Poste"),
        "NL" to CountryPostMeta("Netherlands", "universal_postal", "PostNL"),
        "US" to CountryPostMeta("United States", "usps"),
        "CA" to CountryPostMeta("Canada", "canada_post"),
        "AU" to CountryPostMeta("Australia", "australia_post"),
        "IN" to CountryPostMeta("India", "universal_postal", "India Post"),
        "MY" to CountryPostMeta("Malaysia", "universal_postal", "Pos Malaysia"),
        "PH" to CountryPostMeta("Philippines", "universal_postal", "PHLPost"),
        "TH" to CountryPostMeta("Thailand", "universal_postal", "Thailand Post"),
        "CH" to CountryPostMeta("Switzerland", "universal_postal", "Swiss Post"),
        "SE" to CountryPostMeta("Sweden", "universal_postal", "PostNord"),
        "ES" to CountryPostMeta("Spain", "universal_postal", "Correos"),
        "IT" to CountryPostMeta("Italy", "universal_postal", "Poste Italiane"),
        "BR" to CountryPostMeta("Brazil", "universal_postal", "Correios"),
    )

    fun normalizeCode(raw: String): String {
        val trimmed = raw.trim()
        // If scanned QR code is a carrier tracking URL, extract the tracking query/path segment
        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            runCatching {
                val uri = URI(trimmed)
                val queryKeys = setOf("trknbr", "tracknum", "tracking-id", "tlabels", "nums", "mailnolist", "id", "track", "waybillno", "piececode")
                val rawQuery = uri.rawQuery.orEmpty()
                if (rawQuery.isNotEmpty()) {
                    for (pair in rawQuery.split("&")) {
                        val parts = pair.split("=", limit = 2)
                        if (parts.size == 2) {
                            val key = URLDecoder.decode(parts[0], "UTF-8").lowercase(Locale.US)
                            if (key in queryKeys) {
                                val value = URLDecoder.decode(parts[1], "UTF-8")
                                if (value.isNotBlank()) return cleanAlphanumeric(value)
                            }
                        }
                    }
                }
                val pathSegments = uri.path?.split("/")?.filter { it.isNotBlank() }.orEmpty()
                val lastSegment = pathSegments.lastOrNull()
                if (!lastSegment.isNullOrBlank() && lastSegment.length >= 6) {
                    return cleanAlphanumeric(lastSegment)
                }
            }
        }
        return cleanAlphanumeric(trimmed)
    }

    private fun cleanAlphanumeric(input: String): String =
        input.uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "")

    fun detect(rawInput: String): DetectionResult {
        val code = normalizeCode(rawInput)
        if (code.length < 3) {
            return DetectionResult(code, emptyList())
        }

        val matches = mutableListOf<CarrierMatch>()

        // 1. UPS 1Z format (18 chars starting with 1Z)
        if (Regex("^1Z[A-Z0-9]{16}$").matches(code)) {
            val verified = verifyUpsCheckDigit(code)
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("ups"),
                suggestedScope = ParcelScope.LOCAL,
                confidenceLabel = if (verified) "UPS 1Z Checksum Verified" else "UPS Format Match",
                suggestedServiceType = "UPS Ground / Worldwide Express",
                checksumVerified = verified,
            )
        }

        // 2. UPU S10 International Postal format: 2 letters + 9 digits + 2 country letters
        val s10Regex = Regex("^([A-Z]{2})([0-9]{9})([A-Z]{2})$")
        val s10Match = s10Regex.matchEntire(code)
        if (s10Match != null) {
            val prefix = s10Match.groupValues[1]
            val digits = s10Match.groupValues[2]
            val countryCode = s10Match.groupValues[3]
            val verified = verifyUpuS10CheckDigit(digits)
            val countryMeta = upuCountryMap[countryCode]
            val baseCarrier = countryMeta?.let { CarrierRegistry.findById(it.carrierId) }
                ?: CarrierRegistry.findById("universal_postal")
            val resolvedCarrier = if (countryMeta?.customCarrierName != null) {
                baseCarrier.copy(name = countryMeta.customCarrierName)
            } else {
                baseCarrier
            }
            val serviceTier = when {
                prefix.startsWith("E") -> "EMS International Express"
                prefix.startsWith("C") -> "International Parcel Post"
                prefix.startsWith("L") -> "ePacket / Tracked Air"
                prefix.startsWith("R") -> "Registered Air Mail"
                else -> "UPU S10 International"
            }
            matches += CarrierMatch(
                carrier = resolvedCarrier,
                suggestedScope = ParcelScope.INTERNATIONAL,
                confidenceLabel = if (verified) "UPU S10 Verified ($countryCode)" else "UPU S10 Postal ($countryCode)",
                originCountryCode = countryCode,
                originCountryName = countryMeta?.countryName ?: countryCode,
                suggestedServiceType = serviceTier,
                checksumVerified = verified,
            )
        }

        // 3. Amazon Logistics TBA
        if (Regex("^TBA[0-9]{10,14}$").matches(code)) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("amazon_logistics"),
                suggestedScope = ParcelScope.LOCAL,
                confidenceLabel = "Exact Prefix Match",
                originCountryCode = "US",
                originCountryName = "Local Hub",
            )
        }

        // 4. SF Express
        if (Regex("^SF[0-9]{10,15}$").matches(code)) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("sf_express"),
                suggestedScope = ParcelScope.INTERNATIONAL,
                confidenceLabel = "SF Waybill Match",
                originCountryCode = "CN",
                originCountryName = "China",
            )
        }

        // 5. YunExpress
        if (Regex("^YT[0-9]{16}$").matches(code)) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("yunexpress"),
                suggestedScope = ParcelScope.INTERNATIONAL,
                confidenceLabel = "YunExpress Match",
                originCountryCode = "CN",
                originCountryName = "China",
            )
        }

        // 6. Cainiao
        if (Regex("^(LP|CAINIAO)[A-Z0-9]{8,20}$").matches(code)) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("cainiao"),
                suggestedScope = ParcelScope.INTERNATIONAL,
                confidenceLabel = "Cainiao Cross-Border",
                originCountryCode = "CN",
                originCountryName = "China",
            )
        }

        // 7. J&T Express & Ninja Van & Evri & OnTrac
        if (Regex("^(JT|JO)[0-9]{10,14}$").matches(code)) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("j_and_t"),
                suggestedScope = ParcelScope.LOCAL,
                confidenceLabel = "J&T Waybill Match",
            )
        }
        if (Regex("^NJV[A-Z0-9]{8,16}$").matches(code)) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("ninja_van"),
                suggestedScope = ParcelScope.LOCAL,
                confidenceLabel = "Ninja Van Match",
            )
        }
        if (Regex("^(H0|P0)[A-Z0-9]{14}$").matches(code)) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("evri"),
                suggestedScope = ParcelScope.LOCAL,
                confidenceLabel = "Evri Parcel Match",
                originCountryCode = "GB",
                originCountryName = "United Kingdom",
            )
        }
        if (Regex("^((C|D)[0-9]{14}|1LS[A-Z0-9]{12,15})$").matches(code)) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("ontrac"),
                suggestedScope = ParcelScope.LOCAL,
                confidenceLabel = "OnTrac / LaserShip",
                originCountryCode = "US",
                originCountryName = "United States",
            )
        }

        // 8. DHL Express JJD / 0034 / 10-digit
        if (Regex("^JJD[0-9]{10,20}$").matches(code)) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("dhl_express"),
                suggestedScope = ParcelScope.INTERNATIONAL,
                confidenceLabel = "DHL JJD Piece ID",
            )
        }
        if (Regex("^0034[0-9]{16}$").matches(code)) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("deutsche_post"),
                suggestedScope = ParcelScope.INTERNATIONAL,
                confidenceLabel = "DHL Paket Germany",
                originCountryCode = "DE",
                originCountryName = "Germany",
            )
        }

        // 9. USPS 20-24 digits starting 91/92/93/94/95
        if (Regex("^9[1-5][0-9]{18,24}$").matches(code)) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("usps"),
                suggestedScope = ParcelScope.LOCAL,
                confidenceLabel = "USPS Intelligent Mail",
                originCountryCode = "US",
                originCountryName = "United States",
            )
        }

        // 10. FedEx 96... 20-22 digits, 12-digit, 15-digit
        if (Regex("^96[0-9]{18,20}$").matches(code)) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("fedex"),
                suggestedScope = ParcelScope.LOCAL,
                confidenceLabel = "FedEx SmartPost / Ground",
            )
        }
        if (Regex("^[0-9]{12}$").matches(code) || Regex("^[0-9]{15}$").matches(code)) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("fedex"),
                suggestedScope = ParcelScope.INTERNATIONAL,
                confidenceLabel = "FedEx ${code.length}-Digit Match",
            )
            if (code.length == 12) {
                matches += CarrierMatch(
                    carrier = CarrierRegistry.findById("purolator".takeIf { false } ?: "canada_post"),
                    suggestedScope = ParcelScope.LOCAL,
                    confidenceLabel = "Regional 12-Digit",
                )
            }
        }

        // 11. 10-digit DHL Express
        if (Regex("^[0-9]{10}$").matches(code)) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("dhl_express"),
                suggestedScope = ParcelScope.INTERNATIONAL,
                confidenceLabel = "DHL 10-Digit AWB",
            )
        }

        // 12. 14-digit DPD
        if (Regex("^[0-9]{14}$").matches(code)) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("dpd"),
                suggestedScope = ParcelScope.LOCAL,
                confidenceLabel = "DPD 14-Digit Parcel",
            )
        }

        // 13. 16-digit Canada Post
        if (Regex("^[0-9]{16}$").matches(code)) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("canada_post"),
                suggestedScope = ParcelScope.LOCAL,
                confidenceLabel = "Canada Post 16-Digit",
                originCountryCode = "CA",
                originCountryName = "Canada",
            )
        }

        // Always append Universal 17TRACK fallback if no exact match or as secondary option
        if (matches.none { it.carrier.id == "universal_postal" }) {
            matches += CarrierMatch(
                carrier = CarrierRegistry.findById("universal_postal"),
                suggestedScope = ParcelScope.INTERNATIONAL,
                confidenceLabel = if (matches.isEmpty()) "Universal Multi-Carrier" else "Universal Fallback",
            )
        }

        return DetectionResult(code, matches.distinctBy { it.carrier.id })
    }

    private fun verifyUpuS10CheckDigit(nineDigits: String): Boolean {
        if (nineDigits.length != 9 || nineDigits.any { !it.isDigit() }) return false
        val weights = intArrayOf(8, 6, 4, 2, 3, 5, 9, 7)
        var sum = 0
        for (i in 0 until 8) {
            sum += (nineDigits[i] - '0') * weights[i]
        }
        val mod = sum % 11
        val expected = when (val check = 11 - mod) {
            10 -> 0
            11 -> 5
            else -> check
        }
        return expected == (nineDigits[8] - '0')
    }

    private fun verifyUpsCheckDigit(code: String): Boolean {
        if (code.length != 18 || !code.startsWith("1Z")) return false
        val body = code.substring(2, 17)
        val checkChar = code[17]
        if (!checkChar.isDigit()) return false
        var oddSum = 0
        var evenSum = 0
        body.forEachIndexed { index, ch ->
            val value = if (ch.isDigit()) {
                ch - '0'
            } else {
                ((ch - 'A') + 2) % 10
            }
            if ((index + 1) % 2 == 1) oddSum += value else evenSum += value
        }
        val total = oddSum + (evenSum * 2)
        val expected = (10 - (total % 10)) % 10
        return expected == (checkChar - '0')
    }
}
