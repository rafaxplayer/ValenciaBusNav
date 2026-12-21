package com.jrs.valenciabusnav.data

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.jrs.valenciabusnav.data.local.AgencyEntity
import com.jrs.valenciabusnav.data.local.AppDatabase
import com.jrs.valenciabusnav.data.local.RouteEntity
import com.jrs.valenciabusnav.data.local.ShapeEntity
import com.jrs.valenciabusnav.data.local.StopEntity
import com.jrs.valenciabusnav.data.local.StopTimeEntity
import com.jrs.valenciabusnav.data.local.TripEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStream
import java.util.zip.ZipFile

class GTFSImporter(private val context: Context) {

    private val db = AppDatabase.getDatabase(context)
    private val busDao = db.busDao()
    private val settingsManager = SettingsManager(context)

    // Optimizador y Filtro de Autobuses: Guardamos qué routeIds son de autobús
    private val validRouteIds = mutableSetOf<String>()
    private val keptTripIds = mutableSetOf<String>()
    private val keptShapeIds = mutableSetOf<String>()
    private val tripKeysProcessed = mutableSetOf<String>()

    companion object {
        private val importMutex = Mutex()
        private val client = OkHttpClient()
    }

    private fun resetOptimizationState() {
        validRouteIds.clear()
        keptTripIds.clear()
        keptShapeIds.clear()
        tripKeysProcessed.clear()
    }

    suspend fun hasData(): Boolean = withContext(Dispatchers.IO) {
        busDao.getRouteCount() > 0
    }

    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        importMutex.withLock {
            if (busDao.getRouteCount() == 0) {
                Log.d("GTFSImporter", "Base de datos vacía. Sembrando desde assets...")
                try {
                    resetOptimizationState()
                    importFromAssets()
                    Log.d("GTFSImporter", "Sembrado desde assets completado.")
                } catch (e: Exception) {
                    Log.e("GTFSImporter", "Error al sembrar desde assets: ${e.message}")
                }
            }
        }
    }

    private suspend fun importFromAssets() = db.withTransaction {
        val assets = listOf(
            "agency.txt",
            "routes.txt",
            "trips.txt",
            "stops.txt",
            "stop_times.txt",
            "shapes.txt",
        )
        for (file in assets) {
            try {
                context.assets.open(file).bufferedReader().use { reader ->
                    when (file) {
                        "agency.txt" -> importAgencies(reader)
                        "routes.txt" -> importRoutes(reader)
                        "trips.txt" -> importTrips(reader)
                        "stops.txt" -> importStops(reader)
                        "stop_times.txt" -> importStopTimes(reader)
                        "shapes.txt" -> importShapes(reader)
                    }
                }
            } catch (e: Exception) {
                Log.w("GTFSImporter", "No se pudo cargar el asset $file: ${e.message}")
                if (file == "routes.txt" || file == "trips.txt") throw e
            }
        }
    }

    suspend fun importIfNeeded() = withContext(Dispatchers.IO) {
        if (importMutex.isLocked) {
            Log.d("GTFSImporter", "Importación en curso. Omitiendo actualización remota por ahora.")
            return@withContext
        }

        importMutex.withLock {
            try {
                // Consultar la API CKAN de Open Data Valencia (Google Transit Bus Schedules)
                val apiRequest = Request.Builder()
                    .url("https://opendata.vlci.valencia.es/api/3/action/package_show?id=google-transit-lines-stops-bus-schedules")
                    .build()

                client.newCall(apiRequest).execute().use { apiResponse ->
                    if (!apiResponse.isSuccessful) {
                        // Fallback a dataset EMT si falla el principal
                        val fallbackRequest = Request.Builder()
                            .url("https://opendata.vlci.valencia.es/api/3/action/package_show?id=emt")
                            .build()
                        client.newCall(fallbackRequest).execute().use { fallbackResponse ->
                            if (!fallbackResponse.isSuccessful) {
                                throw Exception("Error al consultar Open Data Valencia API: ${apiResponse.code}")
                            }
                            parseAndDownloadDataset(fallbackResponse.body?.string() ?: throw Exception("Respuesta vacía"))
                        }
                    } else {
                        parseAndDownloadDataset(apiResponse.body?.string() ?: throw Exception("Respuesta vacía"))
                    }
                }
            } catch (e: Exception) {
                Log.e("GTFSImporter", "Error en la sincronización remota con Open Data Valencia: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    private suspend fun parseAndDownloadDataset(jsonStr: String) {
        val jsonObj = JSONObject(jsonStr)
        val resultObj = jsonObj.getJSONObject("result")
        val resources = resultObj.getJSONArray("resources")
        
        var downloadUrl: String? = null
        var remoteLastModified = ""

        for (i in 0 until resources.length()) {
            val res = resources.getJSONObject(i)
            val format = res.optString("format", "").uppercase()
            val url = res.optString("url", "")
            if (format == "ZIP" || url.endsWith(".zip", ignoreCase = true) || res.optString("name", "").contains("gtfs", ignoreCase = true)) {
                downloadUrl = url
                remoteLastModified = res.optString("last_modified", res.optString("revision_timestamp", ""))
                break
            }
        }
        
        val finalUrl = downloadUrl ?: if (resources.length() > 0) resources.getJSONObject(0).getString("url") else throw Exception("No se encontró recurso descargable en Open Data Valencia")
        if (remoteLastModified.isEmpty()) {
            remoteLastModified = resources.getJSONObject(0).optString("last_modified", "unknown")
        }

        val storedLastModified = settingsManager.getGtfsLastModified()
        val hasExistingData = busDao.getRouteCount() > 0

        if (hasExistingData && remoteLastModified.isNotBlank() && remoteLastModified != "unknown" && storedLastModified == remoteLastModified) {
            Log.d("GTFSImporter", "El GTFS ya está actualizado (última modificación remota y local: $storedLastModified). Omitiendo descarga.")
            return
        }

        val downloadRequest = Request.Builder().url(finalUrl).build()
        client.newCall(downloadRequest).execute().use { response ->
            if (!response.isSuccessful) {
                throw Exception("Error al descargar ZIP desde Open Data Valencia: ${response.code}")
            }

            Log.d("GTFSImporter", "Nueva versión detectada en Open Data Valencia (Modificación: $remoteLastModified). Iniciando importación...")

            db.withTransaction {
                resetOptimizationState()
                clearAllData()
                processZipStreamGranular(
                    response.body?.byteStream() ?: return@withTransaction
                )
            }

            if (remoteLastModified.isNotBlank() && remoteLastModified != "unknown") {
                settingsManager.setGtfsLastModified(remoteLastModified)
            }

            Log.d("GTFSImporter", "Importación remota desde Open Data Valencia completada con éxito.")

            val routeCount = busDao.getRouteCount()
            Log.d("GTFSImporter", "--- ESTADÍSTICAS DE OPTIMIZACIÓN VALENCIA ---")
            Log.d("GTFSImporter", "Rutas de autobús guardadas: $routeCount")
            Log.d("GTFSImporter", "Viajes guardados (1 por dir): ${keptTripIds.size}")
            Log.d("GTFSImporter", "---------------------------------------------")
        }
    }

    private suspend fun processZipStreamGranular(inputStream: InputStream) {
        val tempFile = withContext(Dispatchers.IO) {
            File.createTempFile("gtfs", ".zip", context.cacheDir)
        }
        try {
            withContext(Dispatchers.IO) {
                inputStream.use { input ->
                    tempFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }

            withContext(Dispatchers.IO) {
                ZipFile(tempFile).use { zipFile ->
                    val order = listOf(
                        "agency.txt",
                        "routes.txt",
                        "trips.txt",
                        "stops.txt",
                        "stop_times.txt",
                        "shapes.txt"
                    )

                    for (fileName in order) {
                        zipFile.getEntry(fileName)?.let { entry ->
                            zipFile.getInputStream(entry).bufferedReader().use { reader ->
                                when (fileName) {
                                    "agency.txt" -> importAgencies(reader)
                                    "routes.txt" -> importRoutes(reader)
                                    "trips.txt" -> importTrips(reader)
                                    "stops.txt" -> importStops(reader)
                                    "stop_times.txt" -> importStopTimes(reader)
                                    "shapes.txt" -> importShapes(reader)
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("GTFSImporter", "Error procesando ZIP: ${e.message}")
            throw e
        } finally {
            if (tempFile.exists()) tempFile.delete()
        }
    }

    private suspend fun clearAllData() = db.withTransaction {
        Log.d("GTFSImporter", "Limpiando base de datos para actualización...")
        busDao.clearStopTimes()
        busDao.clearTrips()
        busDao.clearRoutes()
        busDao.clearAgencies()
        busDao.clearStops()
        busDao.clearShapes()
    }

    private suspend fun importRoutes(reader: BufferedReader) {
        val list = mutableListOf<RouteEntity>()
        processCsv(reader) { tokens, header ->
            val id = get(tokens, header, "route_id") ?: return@processCsv
            val agencyId = get(tokens, header, "agency_id") ?: ""
            val routeType = get(tokens, header, "route_type") ?: "3"
            val shortName = get(tokens, header, "route_short_name") ?: ""

            if (routeType != "0" && routeType != "1" && routeType != "2") {
                validRouteIds.add(id)
                list.add(
                    RouteEntity(
                        id,
                        agencyId,
                        shortName,
                        get(tokens, header, "route_long_name") ?: "",
                        get(tokens, header, "route_color")
                    )
                )
            }

            if (list.size >= 500) {
                busDao.insertRoutes(list.toList()); list.clear()
            }
        }
        if (list.isNotEmpty()) busDao.insertRoutes(list)
    }

    private suspend fun importAgencies(reader: BufferedReader) {
        val list = mutableListOf<AgencyEntity>()
        processCsv(reader) { tokens, header ->
            val id = get(tokens, header, "agency_id") ?: return@processCsv
            val name = get(tokens, header, "agency_name") ?: ""
            list.add(AgencyEntity(id, name))
            if (list.size >= 100) {
                busDao.insertAgencies(list.toList()); list.clear()
            }
        }
        if (list.isNotEmpty()) busDao.insertAgencies(list)
    }

    private suspend fun importStops(reader: BufferedReader) {
        val list = mutableListOf<StopEntity>()
        processCsv(reader) { tokens, header ->
            val id = get(tokens, header, "stop_id") ?: return@processCsv
            list.add(
                StopEntity(
                    id,
                    get(tokens, header, "stop_name") ?: "",
                    get(tokens, header, "stop_lat")?.toDoubleOrNull() ?: 0.0,
                    get(tokens, header, "stop_lon")?.toDoubleOrNull() ?: 0.0
                )
            )
            if (list.size >= 500) {
                busDao.insertStops(list.toList()); list.clear()
            }
        }
        if (list.isNotEmpty()) busDao.insertStops(list)
    }

    private suspend fun importTrips(reader: BufferedReader) {
        val list = mutableListOf<TripEntity>()
        val routeHeadsignMap = mutableMapOf<String, MutableMap<String, Int>>()

        processCsv(reader) { tokens, header ->
            val routeId = get(tokens, header, "route_id") ?: return@processCsv
            if (!validRouteIds.contains(routeId)) return@processCsv

            val tripId = get(tokens, header, "trip_id") ?: return@processCsv
            val shapeId = get(tokens, header, "shape_id")
            val headsign = get(tokens, header, "trip_headsign") ?: ""
            val rawDirId = get(tokens, header, "direction_id")?.trim()

            val directionId = when {
                rawDirId == "0" || rawDirId == "1" -> rawDirId.toInt()
                rawDirId?.toIntOrNull() != null -> rawDirId.toInt() % 2
                else -> {
                    val headsignsForRoute = routeHeadsignMap.getOrPut(routeId) { mutableMapOf() }
                    if (!headsignsForRoute.containsKey(headsign)) {
                        val assignedDir = if (headsignsForRoute.isEmpty()) 0 else 1
                        headsignsForRoute[headsign] = assignedDir
                    }
                    headsignsForRoute[headsign] ?: 0
                }
            }

            val key = "${routeId}_$directionId"
            if (!tripKeysProcessed.contains(key)) {
                tripKeysProcessed.add(key)
                keptTripIds.add(tripId)
                shapeId?.let { keptShapeIds.add(it) }

                list.add(
                    TripEntity(
                        tripId,
                        routeId,
                        shapeId,
                        directionId,
                        headsign.ifBlank { null }
                    )
                )
            }

            if (list.size >= 500) {
                busDao.insertTrips(list.toList()); list.clear()
            }
        }
        if (list.isNotEmpty()) busDao.insertTrips(list)
        Log.d("GTFSImporter", "Trips optimizados con Ida/Vuelta: Guardados ${keptTripIds.size} viajes.")
    }

    private suspend fun importStopTimes(reader: BufferedReader) {
        val list = mutableListOf<StopTimeEntity>()
        processCsv(reader) { tokens, header ->
            val tripId = get(tokens, header, "trip_id") ?: return@processCsv

            if (keptTripIds.contains(tripId)) {
                val stopId = get(tokens, header, "stop_id") ?: return@processCsv
                val seq = get(tokens, header, "stop_sequence")?.toIntOrNull() ?: return@processCsv
                list.add(StopTimeEntity(tripId, stopId, seq))
            }

            if (list.size >= 5000) {
                busDao.insertStopTimes(list.toList()); list.clear()
            }
        }
        if (list.isNotEmpty()) busDao.insertStopTimes(list)
    }

    private suspend fun importShapes(reader: BufferedReader) {
        val list = mutableListOf<ShapeEntity>()
        processCsv(reader) { tokens, header ->
            val id = get(tokens, header, "shape_id") ?: return@processCsv

            if (keptShapeIds.contains(id)) {
                val seq =
                    get(tokens, header, "shape_pt_sequence")?.toIntOrNull() ?: return@processCsv
                list.add(
                    ShapeEntity(
                        id,
                        get(tokens, header, "shape_pt_lat")?.toDoubleOrNull() ?: 0.0,
                        get(tokens, header, "shape_pt_lon")?.toDoubleOrNull() ?: 0.0,
                        seq
                    )
                )
            }

            if (list.size >= 5000) {
                busDao.insertShapes(list.toList()); list.clear()
            }
        }
        if (list.isNotEmpty()) busDao.insertShapes(list)
    }

    private fun get(tokens: Array<String>, header: Map<String, Int>, key: String): String? {
        return header[key]?.let { tokens.getOrNull(it) }
    }

    private suspend fun processCsv(
        reader: BufferedReader,
        action: suspend (Array<String>, Map<String, Int>) -> Unit
    ) = withContext(Dispatchers.IO) {
        val headerLine = reader.readLine() ?: return@withContext
        val header = headerLine.split(",").asSequence()
            .map { it.trim().removeSurrounding("\"") }
            .withIndex()
            .associateBy({ it.value }) { it.index }

        var line = reader.readLine()
        while (line != null) {
            if (line.isNotBlank()) {
                action(parseCsvLine(line), header)
            }
            line = reader.readLine()
        }
    }

    private fun parseCsvLine(line: String): Array<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (char in line) {
            when (char) {
                '\"' -> inQuotes = !inQuotes
                ',' -> if (!inQuotes) {
                    result.add(current.toString().trim().removeSurrounding("\""))
                    current.setLength(0)
                } else {
                    current.append(char)
                }

                else -> current.append(char)
            }
        }
        result.add(current.toString().trim().removeSurrounding("\""))
        return result.toTypedArray()
    }
}
