package com.example.data.remote

import com.example.model.AlertSeverity
import com.example.model.GlobalStormMarker
import com.example.model.WeatherAlertType
import java.util.Locale
import kotlin.math.abs

object StormGeoParser {

    /**
     * Extracts `(latitude, longitude)` from dynamic GeoJSON geometry shapes:
     * - Point: `[lon, lat, ...]`
     * - LineString / MultiPoint: last `[lon, lat]` coordinate (current storm head)
     * - Polygon: outer ring centroid
     * - MultiPolygon: first polygon outer ring centroid
     */
    fun extractLatLon(geometryType: String?, coordinates: Any?): Pair<Double, Double>? {
        if (coordinates !is List<*> || coordinates.isEmpty()) return null

        val normalizedType = geometryType?.lowercase(Locale.US)?.trim()
        if (normalizedType == "point" || coordinates.firstOrNull() is Number) {
            return parseLonLatPair(coordinates)
        }
        if (normalizedType == "linestring" || normalizedType == "multipoint") {
            val points = coordinates.mapNotNull { parseLonLatPair(it) }
            return points.lastOrNull()
        }
        if (normalizedType == "polygon") {
            val ring = (coordinates.firstOrNull() as? List<*>)?.mapNotNull { parseLonLatPair(it) }
            return centroidOf(ring)
        }
        if (normalizedType == "multipolygon") {
            val firstPoly = coordinates.firstOrNull() as? List<*>
            val ring = (firstPoly?.firstOrNull() as? List<*>)?.mapNotNull { parseLonLatPair(it) }
            return centroidOf(ring)
        }

        // Structural fallback when geometry.type is absent
        return parseLonLatPair(coordinates)
            ?: (coordinates.lastOrNull()?.let { parseLonLatPair(it) })
            ?: (coordinates.firstOrNull() as? List<*>)?.mapNotNull { parseLonLatPair(it) }?.let { centroidOf(it) }
    }

    private fun parseLonLatPair(node: Any?): Pair<Double, Double>? {
        if (node !is List<*> || node.size < 2) return null
        val lon = (node[0] as? Number)?.toDouble() ?: return null
        val lat = (node[1] as? Number)?.toDouble() ?: return null
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        return lat to lon
    }

    private fun centroidOf(points: List<Pair<Double, Double>>?): Pair<Double, Double>? {
        if (points.isNullOrEmpty()) return null
        val avgLat = points.map { it.first }.average()
        val avgLon = points.map { it.second }.average()
        return avgLat to avgLon
    }

    fun resolveStormName(
        props: GdacsPropertiesDto,
        fallbackTitle: String
    ): String {
        val evName = props.eventname?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals("unknown", ignoreCase = true)
        }
        val rawName = props.name?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals("unknown", ignoreCase = true)
        }
        val chosen = when {
            evName != null && props.eventtype == "TC" -> {
                if (evName.contains("cyclone", ignoreCase = true) ||
                    evName.contains("typhoon", ignoreCase = true) ||
                    evName.contains("hurricane", ignoreCase = true) ||
                    evName.contains("storm", ignoreCase = true)
                ) evName else "Cyclone $evName"
            }
            evName != null -> evName
            rawName != null -> rawName
            else -> fallbackTitle
        }
        return chosen
    }

    fun parseGdacsStormMarkers(
        collection: GdacsFeatureCollectionDto,
        fallbackTitle: String
    ): List<GlobalStormMarker> {
        data class Candidate(
            val eventKey: String,
            val isCurrent: Boolean,
            val isPoint: Boolean,
            val marker: GlobalStormMarker
        )

        val candidates = collection.features.mapNotNull { feature ->
            val props = feature.properties ?: return@mapNotNull null
            if (props.iscurrent == false) return@mapNotNull null
            val latLon = extractLatLon(feature.geometry?.type, feature.geometry?.coordinates)
                ?: return@mapNotNull null

            val isCyclone = props.eventtype.equals("TC", ignoreCase = true)
            val type = if (isCyclone) WeatherAlertType.CYCLONE else WeatherAlertType.FLOOD
            val severity = when (props.alertlevel?.lowercase(Locale.US)) {
                "red" -> AlertSeverity.WARNING
                "orange" -> AlertSeverity.WATCH
                else -> AlertSeverity.ADVISORY
            }
            val title = resolveStormName(props, fallbackTitle)
            val country = props.country?.trim().orEmpty()
            val windInfo = props.severitydata?.severitytext?.trim()?.takeIf { it.isNotEmpty() }
                ?: props.severitydata?.let { s ->
                    if (s.severity != null && !s.severityunit.isNullOrBlank()) {
                        "${s.severity.toInt()} ${s.severityunit}"
                    } else null
                }.orEmpty()
            val desc = listOfNotNull(
                windInfo.takeIf { it.isNotBlank() },
                props.description?.trim()?.takeIf { it.isNotBlank() }
                    ?: "$title${if (country.isNotBlank()) " ($country)" else ""} — ${props.alertlevel ?: "Active"}"
            ).joinToString(" • ")

            val key = props.eventid?.toString() ?: title.lowercase(Locale.US)
            val isPointGeometry = feature.geometry?.type.equals("Point", ignoreCase = true) ||
                ((feature.geometry?.coordinates as? List<*>)?.firstOrNull() is Number)

            Candidate(
                eventKey = key,
                isCurrent = props.iscurrent ?: true,
                isPoint = isPointGeometry,
                marker = GlobalStormMarker(
                    id = "storm_${props.eventid ?: title.hashCode()}",
                    title = title,
                    type = type,
                    severity = severity,
                    country = country,
                    latitude = latLon.first,
                    longitude = latLon.second,
                    description = desc,
                    issuedTimeText = (props.todate ?: props.fromdate)?.take(16)?.replace("T", " ").orEmpty()
                )
            )
        }

        // For each unique storm eventid, pick the live Point position (current eye) over polygon shapes
        return candidates
            .groupBy { it.eventKey }
            .values
            .map { group ->
                group.sortedWith(
                    compareByDescending<Candidate> { it.isCurrent }
                        .thenByDescending { it.isPoint }
                ).first().marker
            }
            .sortedWith(
                compareByDescending<GlobalStormMarker> { it.type == WeatherAlertType.CYCLONE }
                    .thenBy { it.severity.ordinal * -1 }
            )
            .take(30)
    }

    fun parseNhcStormMarkers(dto: NhcCurrentStormsDto): List<GlobalStormMarker> {
        return dto.activeStorms.mapNotNull { storm ->
            val lat = storm.latitudeNumeric ?: return@mapNotNull null
            val lon = storm.longitudeNumeric ?: return@mapNotNull null
            val rawName = storm.name?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val prefix = when (storm.classification?.uppercase(Locale.US)) {
                "HU" -> "Hurricane"
                "TS" -> "Tropical Storm"
                "TD" -> "Tropical Depression"
                "TY" -> "Typhoon"
                else -> "Cyclone"
            }
            val title = "$prefix $rawName"
            val speedKt = storm.intensity?.toIntOrNull()
            val severity = when {
                speedKt != null && speedKt >= 64 -> AlertSeverity.WARNING
                speedKt != null && speedKt >= 34 -> AlertSeverity.WATCH
                else -> AlertSeverity.ADVISORY
            }
            val descParts = listOfNotNull(
                storm.intensity?.takeIf { it.isNotBlank() }?.let { "Max wind ${it} kt" },
                storm.pressure?.takeIf { it.isNotBlank() }?.let { "$it hPa" }
            )
            GlobalStormMarker(
                id = "nhc_${storm.id ?: rawName.lowercase(Locale.US)}",
                title = title,
                type = WeatherAlertType.CYCLONE,
                severity = severity,
                country = "NOAA NHC",
                latitude = lat,
                longitude = lon,
                description = if (descParts.isNotEmpty()) descParts.joinToString(" • ") else title,
                issuedTimeText = storm.lastUpdate?.take(16)?.replace("T", " ").orEmpty()
            )
        }
    }

    fun mergeStormMarkers(
        nhcStorms: List<GlobalStormMarker>,
        gdacsStorms: List<GlobalStormMarker>
    ): List<GlobalStormMarker> {
        val merged = mutableListOf<GlobalStormMarker>()
        merged.addAll(nhcStorms)
        gdacsStorms.forEach { gdacs ->
            val alreadyTracked = merged.any { existing ->
                abs(existing.latitude - gdacs.latitude) < 2.0 &&
                    abs(existing.longitude - gdacs.longitude) < 2.0 &&
                    gdacs.type == WeatherAlertType.CYCLONE
            }
            if (!alreadyTracked) {
                merged.add(gdacs)
            }
        }
        return merged.take(30)
    }
}
