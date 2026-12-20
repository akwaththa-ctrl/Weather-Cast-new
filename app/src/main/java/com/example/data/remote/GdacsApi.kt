package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class GdacsFeatureCollectionDto(
    val features: List<GdacsFeatureDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GdacsFeatureDto(
    val properties: GdacsPropertiesDto? = null,
    val geometry: GdacsGeometryDto? = null
)

@JsonClass(generateAdapter = true)
data class GdacsPropertiesDto(
    val eventid: Long? = null,
    val episodeid: Long? = null,
    val eventtype: String? = null,
    val name: String? = null,
    val eventname: String? = null,
    val description: String? = null,
    val alertlevel: String? = null,
    val country: String? = null,
    val fromdate: String? = null,
    val todate: String? = null,
    val iscurrent: Boolean? = null,
    val severitydata: GdacsSeverityDataDto? = null
)

@JsonClass(generateAdapter = true)
data class GdacsSeverityDataDto(
    val severity: Double? = null,
    val severitytext: String? = null,
    val severityunit: String? = null
)

@JsonClass(generateAdapter = true)
data class GdacsGeometryDto(
    val type: String? = null,
    val coordinates: Any? = null
)

interface GdacsApi {
    @GET("events/geteventlist/MAP")
    suspend fun getActiveEvents(
        @Query("eventtypes") eventTypes: String = "TC,FL"
    ): GdacsFeatureCollectionDto
}
