package com.example.data.repository

import com.example.model.SavedLocation

data class GlobalHubCoord(
    val name: String,
    val latitude: Double,
    val longitude: Double
)

object GeoCatalog {

    val sriLankaAllDistricts: List<SavedLocation> = listOf(
        SavedLocation("colombo_lk", "Colombo", "Western", "Sri Lanka", 6.9271, 79.8612, isFavorite = true),
        SavedLocation("gampaha_lk", "Gampaha", "Western", "Sri Lanka", 7.0840, 80.0098),
        SavedLocation("kalutara_lk", "Kalutara", "Western", "Sri Lanka", 6.5854, 79.9607),
        SavedLocation("kandy_lk", "Kandy", "Central", "Sri Lanka", 7.2906, 80.6337),
        SavedLocation("matale_lk", "Matale", "Central", "Sri Lanka", 7.4675, 80.6234),
        SavedLocation("nuwara_eliya_lk", "Nuwara Eliya", "Central", "Sri Lanka", 6.9497, 80.7891),
        SavedLocation("galle_lk", "Galle", "Southern", "Sri Lanka", 6.0535, 80.2210),
        SavedLocation("matara_lk", "Matara", "Southern", "Sri Lanka", 5.9549, 80.5550),
        SavedLocation("hambantota_lk", "Hambantota", "Southern", "Sri Lanka", 6.1241, 81.1185),
        SavedLocation("jaffna_lk", "Jaffna", "Northern", "Sri Lanka", 9.6615, 80.0255),
        SavedLocation("kilinochchi_lk", "Kilinochchi", "Northern", "Sri Lanka", 9.3803, 80.3770),
        SavedLocation("mannar_lk", "Mannar", "Northern", "Sri Lanka", 8.9810, 79.9044),
        SavedLocation("mullaitivu_lk", "Mullaitivu", "Northern", "Sri Lanka", 9.2671, 80.8142),
        SavedLocation("vavuniya_lk", "Vavuniya", "Northern", "Sri Lanka", 8.7514, 80.4971),
        SavedLocation("trinco_lk", "Trincomalee", "Eastern", "Sri Lanka", 8.5874, 81.2152),
        SavedLocation("batticaloa_lk", "Batticaloa", "Eastern", "Sri Lanka", 7.7310, 81.6747),
        SavedLocation("ampara_lk", "Ampara", "Eastern", "Sri Lanka", 7.2975, 81.6820),
        SavedLocation("kurunegala_lk", "Kurunegala", "North Western", "Sri Lanka", 7.4863, 80.3647),
        SavedLocation("puttalam_lk", "Puttalam", "North Western", "Sri Lanka", 8.0362, 79.8283),
        SavedLocation("anuradhapura_lk", "Anuradhapura", "North Central", "Sri Lanka", 8.3114, 80.4037),
        SavedLocation("polonnaruwa_lk", "Polonnaruwa", "North Central", "Sri Lanka", 7.9403, 81.0188),
        SavedLocation("badulla_lk", "Badulla", "Uva", "Sri Lanka", 6.9934, 81.0550),
        SavedLocation("monaragala_lk", "Monaragala", "Uva", "Sri Lanka", 6.8728, 81.3507),
        SavedLocation("ratnapura_lk", "Ratnapura", "Sabaragamuwa", "Sri Lanka", 6.6828, 80.3992),
        SavedLocation("kegalle_lk", "Kegalle", "Sabaragamuwa", "Sri Lanka", 7.2513, 80.3464)
    )

    val globalWeatherHubs: List<GlobalHubCoord> = listOf(
        // Sri Lanka & Indian Ocean Basin
        GlobalHubCoord("Colombo", 6.93, 79.86),
        GlobalHubCoord("Jaffna", 9.66, 80.03),
        GlobalHubCoord("Batticaloa", 7.73, 81.67),
        GlobalHubCoord("Galle", 6.05, 80.22),
        GlobalHubCoord("Male", 4.17, 73.51),
        GlobalHubCoord("Bay of Bengal", 12.50, 87.50),
        GlobalHubCoord("Arabian Sea", 13.00, 65.50),
        GlobalHubCoord("Chennai", 13.08, 80.27),
        GlobalHubCoord("Mumbai", 19.08, 72.88),
        GlobalHubCoord("New Delhi", 28.61, 77.21),
        // Asia-Pacific
        GlobalHubCoord("Bangkok", 13.75, 100.50),
        GlobalHubCoord("Singapore", 1.35, 103.82),
        GlobalHubCoord("Jakarta", -6.21, 106.85),
        GlobalHubCoord("Manila", 14.60, 120.98),
        GlobalHubCoord("Tokyo", 35.68, 139.69),
        GlobalHubCoord("Beijing", 39.90, 116.41),
        GlobalHubCoord("Sydney", -33.87, 151.21),
        GlobalHubCoord("Auckland", -36.85, 174.76),
        // Middle East, Africa & Europe
        GlobalHubCoord("Dubai", 25.20, 55.27),
        GlobalHubCoord("Cairo", 30.04, 31.24),
        GlobalHubCoord("Nairobi", -1.29, 36.82),
        GlobalHubCoord("Cape Town", -33.92, 18.42),
        GlobalHubCoord("Lagos", 6.52, 3.38),
        GlobalHubCoord("London", 51.51, -0.13),
        GlobalHubCoord("Paris", 48.86, 2.35),
        GlobalHubCoord("Moscow", 55.76, 37.62),
        GlobalHubCoord("Reykjavik", 64.15, -21.94),
        // Americas & Oceans
        GlobalHubCoord("New York", 40.71, -74.01),
        GlobalHubCoord("Miami", 25.76, -80.19),
        GlobalHubCoord("Mexico City", 19.43, -99.13),
        GlobalHubCoord("Los Angeles", 34.05, -118.24),
        GlobalHubCoord("Bogota", 4.71, -74.07),
        GlobalHubCoord("Sao Paulo", -23.55, -46.63),
        GlobalHubCoord("Buenos Aires", -34.60, -58.38),
        GlobalHubCoord("Honolulu", 21.31, -157.86),
        GlobalHubCoord("North Atlantic", 35.00, -45.00)
    )
}
