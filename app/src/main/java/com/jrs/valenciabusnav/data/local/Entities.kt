package com.jrs.valenciabusnav.data.local

import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

@Parcelize
@Entity(
    tableName = "routes",
    indices = [
        Index(value = ["agency_id"]),
        Index(value = ["route_short_name"])
    ]
)
data class RouteEntity(
    @PrimaryKey @ColumnInfo(name = "route_id") val routeId: String,
    @ColumnInfo(name = "agency_id") val agencyId: String,
    @ColumnInfo(name = "route_short_name") val routeShortName: String,
    @ColumnInfo(name = "route_long_name") val routeLongName: String,
    @ColumnInfo(name = "route_color") val routeColor: String?,
) : Parcelable

@Parcelize
@Entity(tableName = "agencies")
data class AgencyEntity(
    @PrimaryKey @ColumnInfo(name = "agency_id") val agencyId: String,
    @ColumnInfo(name = "agency_name") val agencyName: String,
) : Parcelable

@Parcelize
@Entity(tableName = "stops")
data class StopEntity(
    @PrimaryKey @ColumnInfo(name = "stop_id") val stopId: String,
    @ColumnInfo(name = "stop_name") val stopName: String,
    @ColumnInfo(name = "stop_lat") val stopLat: Double,
    @ColumnInfo(name = "stop_lon") val stopLon: Double,
) : Parcelable

@Entity(
    tableName = "trips",
    indices = [
        Index(value = ["route_id", "direction_id"]),
        Index(value = ["shape_id"])
    ]
)
data class TripEntity(
    @PrimaryKey @ColumnInfo(name = "trip_id") val tripId: String,
    @ColumnInfo(name = "route_id") val routeId: String,
    @ColumnInfo(name = "shape_id") val shapeId: String?,
    @ColumnInfo(name = "direction_id") val directionId: Int,
    @ColumnInfo(name = "trip_headsign") val tripHeadsign: String?,
)

@Entity(
    tableName = "stop_times",
    primaryKeys = ["trip_id", "stop_sequence"],
    indices = [Index(value = ["stop_id"])]
)
data class StopTimeEntity(
    @ColumnInfo(name = "trip_id") val tripId: String,
    @ColumnInfo(name = "stop_id") val stopId: String,
    @ColumnInfo(name = "stop_sequence") val stopSequence: Int,
)

@Entity(
    tableName = "shapes",
    primaryKeys = ["shape_id", "shape_pt_sequence"],
)
data class ShapeEntity(
    @ColumnInfo(name = "shape_id") val shapeId: String,
    @ColumnInfo(name = "shape_pt_lat") val shapePtLat: Double,
    @ColumnInfo(name = "shape_pt_lon") val shapePtLon: Double,
    @ColumnInfo(name = "shape_pt_sequence") val shapePtSequence: Int,
)
