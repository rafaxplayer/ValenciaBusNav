package com.jrs.valenciabusnav.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BusDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutes(routes: List<RouteEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAgencies(agencies: List<AgencyEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStops(stops: List<StopEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrips(trips: List<TripEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStopTimes(stopTimes: List<StopTimeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShapes(shapes: List<ShapeEntity>)

    @Query("DELETE FROM routes")
    suspend fun clearRoutes()

    @Query("DELETE FROM agencies")
    suspend fun clearAgencies()

    @Query("DELETE FROM stops")
    suspend fun clearStops()

    @Query("DELETE FROM trips")
    suspend fun clearTrips()

    @Query("DELETE FROM stop_times")
    suspend fun clearStopTimes()

    @Query("DELETE FROM shapes")
    suspend fun clearShapes()

    @Query("SELECT COUNT(*) FROM routes")
    suspend fun getRouteCount(): Int

    @Query("SELECT * FROM routes ORDER BY route_short_name ASC")
    fun getAllRoutes(): Flow<List<RouteEntity>>

    @Query("SELECT * FROM agencies ORDER BY agency_name ASC")
    fun getAllAgencies(): Flow<List<AgencyEntity>>


    @Query(
        """
        SELECT * FROM shapes 
        WHERE shape_id = (
            SELECT shape_id FROM trips 
            WHERE route_id = :routeId AND direction_id = :directionId AND shape_id IS NOT NULL
            LIMIT 1
        )
        ORDER BY shape_pt_sequence ASC
        """
    )
    fun getShapesByRouteAndDirection(
        routeId: String,
        directionId: Int
    ): Flow<List<ShapeEntity>>

    @Query(
        """
        SELECT DISTINCT trip_headsign FROM trips 
        WHERE route_id = :routeId AND direction_id = :directionId
        LIMIT 1
        """
    )
    suspend fun getHeadsignByRouteAndDirection(routeId: String, directionId: Int): String?

    @Query(
        """
        SELECT s.* FROM stops s
        INNER JOIN stop_times st ON s.stop_id = st.stop_id
        WHERE st.trip_id = (
            SELECT trip_id FROM trips 
            WHERE route_id = :routeId AND direction_id = :directionId
            LIMIT 1
        )
        ORDER BY st.stop_sequence ASC
        """
    )
    fun getStopsByRouteAndDirection(
        routeId: String,
        directionId: Int
    ): Flow<List<StopEntity>>
}
