package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.GET

@JsonClass(generateAdapter = true)
data class NhcCurrentStormsDto(
    val activeStorms: List<NhcActiveStormDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class NhcActiveStormDto(
    val id: String? = null,
    val binNumber: String? = null,
    val name: String? = null,
    val classification: String? = null,
    val intensity: String? = null,
    val pressure: String? = null,
    val latitudeNumeric: Double? = null,
    val longitudeNumeric: Double? = null,
    val movementDir: Double? = null,
    val movementSpeed: Double? = null,
    val lastUpdate: String? = null
)

interface NhcApi {
    @GET("CurrentStorms.json")
    suspend fun getCurrentStorms(): NhcCurrentStormsDto
}
