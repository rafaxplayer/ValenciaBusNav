package com.jrs.valenciabusnav.ui

import android.content.Context
import android.app.Activity
import android.app.Application
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.jrs.valenciabusnav.data.BillingManager
import com.jrs.valenciabusnav.data.SettingsManager
import com.jrs.valenciabusnav.data.local.AgencyEntity
import com.jrs.valenciabusnav.data.local.AppDatabase
import com.jrs.valenciabusnav.data.local.RouteEntity
import com.jrs.valenciabusnav.data.local.StopEntity
import com.jrs.valenciabusnav.utils.LocationUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class TravelDirection { IDA, VUELTA, AMBOS, NINGUNO }

data class MapUiState(
    val lineWidth: Float = 15f,
    val stopIconSize: Float = 24f,
    val showArrows: Boolean = true,
    val showNextStopDetail: Boolean = false,
    val stopToShowInfo: String? = null
)

sealed class NavigationEvent {
    data class ApproachingStop(val stopName: String) : NavigationEvent()
}

class BusViewModel(application: Application, private val savedStateHandle: SavedStateHandle) :
    AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val busDao = db.busDao()
    private val ioDispatcher = Dispatchers.IO
    private val settingsManager = SettingsManager(application)
    private val billingManager = BillingManager(application)

    val isSubscribed: StateFlow<Boolean> = billingManager.isSubscribed

    val routes: StateFlow<List<RouteEntity>> = busDao.getAllRoutes()
        .flowOn(ioDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val agencies: StateFlow<List<AgencyEntity>> = busDao.getAllAgencies()
        .flowOn(ioDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val selectedRoute: StateFlow<RouteEntity?> =
        savedStateHandle.getStateFlow("selected_route", null)
    val travelDirection: StateFlow<TravelDirection> =
        savedStateHandle.getStateFlow("travel_direction", TravelDirection.NINGUNO)

    val stopSoundEnabled: StateFlow<Boolean> = settingsManager.stopSoundFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = true)

    val showLineInfo: StateFlow<Boolean> = settingsManager.showLineInfoFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = true)

    val isNightModeEnabled: StateFlow<Boolean> = settingsManager.nightModeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val outboundColor: StateFlow<Color> = settingsManager.outboundColorFlow
        .map { Color(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Color(0xFF6200EE))

    val inboundColor: StateFlow<Color> = settingsManager.inboundColorFlow
        .map { Color(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Color(0xFFE91E63))

    val stopSize: StateFlow<Float> = settingsManager.stopSizeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = 24f)

    val lineWidth: StateFlow<Float> = settingsManager.lineWidthFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 15f)

    val showArrows: StateFlow<Boolean> = settingsManager.showArrowsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val showNextStopDetail: StateFlow<Boolean> = settingsManager.showNextStopDetailFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val prefs = application.getSharedPreferences("app_onboarding_prefs", Context.MODE_PRIVATE)

    private val _hasSeenOnboarding = MutableStateFlow(prefs.getBoolean("has_seen_onboarding", false))
    val hasSeenOnboarding: StateFlow<Boolean> = _hasSeenOnboarding.asStateFlow()

    init {
        viewModelScope.launch {
            val fromDataStore = settingsManager.hasSeenOnboardingFlow.first()
            if (fromDataStore && !_hasSeenOnboarding.value) {
                _hasSeenOnboarding.value = true
                prefs.edit().putBoolean("has_seen_onboarding", true).apply()
            }
        }
    }

    fun completeOnboarding() {
        prefs.edit().putBoolean("has_seen_onboarding", true).apply()
        _hasSeenOnboarding.value = true
        viewModelScope.launch {
            settingsManager.setHasSeenOnboarding(true)
        }
    }

    private val _stopToShowInfo = MutableStateFlow<String?>(null)
    val stopToShowInfo: StateFlow<String?> = _stopToShowInfo.asStateFlow()

    val mapUiState: StateFlow<MapUiState> = combine(
        lineWidth,
        stopSize,
        showArrows,
        showNextStopDetail,
        stopToShowInfo
    ) { lw, ss, sa, snd, stsi ->
        MapUiState(lw, ss, sa, snd, stsi)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MapUiState())

    val isNavigationMode: StateFlow<Boolean> =
        savedStateHandle.getStateFlow("is_nav_mode", initialValue = false)
    val isCameraLocked: StateFlow<Boolean> =
        savedStateHandle.getStateFlow("is_camera_locked", initialValue = true)

    fun setStopSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsManager.setStopSound(enabled) }
    }

    fun setNavigationMode(enabled: Boolean) {
        if (enabled && !isSubscribed.value) {
            return
        }
        savedStateHandle["is_nav_mode"] = enabled
    }

    fun buyPremium(activity: Activity) {
        billingManager.buySubscription(activity)
    }

    fun refreshSubscription() {
        billingManager.refresh()
    }

    fun setCameraLocked(locked: Boolean) {
        savedStateHandle["is_camera_locked"] = locked
    }

    fun setShowLineInfo(show: Boolean) {
        viewModelScope.launch { settingsManager.setShowLineInfo(show) }
    }

    fun setNightModeEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsManager.setNightMode(enabled) }
    }

    fun setOutboundColor(color: Color) {
        viewModelScope.launch { settingsManager.setOutboundColor(color.toArgb()) }
    }

    fun setInboundColor(color: Color) {
        viewModelScope.launch { settingsManager.setInboundColor(color.toArgb()) }
    }

    fun setStopSize(size: Float) {
        viewModelScope.launch { settingsManager.setStopSize(size) }
    }

    fun setLineWidth(width: Float) {
        viewModelScope.launch { settingsManager.setLineWidth(width) }
    }

    fun setShowArrows(show: Boolean) {
        viewModelScope.launch { settingsManager.setShowArrows(show) }
    }

    fun setShowNextStopDetail(show: Boolean) {
        viewModelScope.launch { settingsManager.setShowNextStopDetail(show) }
    }

    fun resetSettings() {
        viewModelScope.launch { settingsManager.resetSettings() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val outboundHeadsign: StateFlow<String?> = selectedRoute
        .flatMapLatest { route ->
            if (route != null) {
                flow {
                    emit(busDao.getHeadsignByRouteAndDirection(route.routeId, 0))
                }.onStart { emit(null) }.flowOn(ioDispatcher)
            } else {
                flowOf(null)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val inboundHeadsign: StateFlow<String?> = selectedRoute
        .flatMapLatest { route ->
            if (route != null) {
                flow {
                    emit(busDao.getHeadsignByRouteAndDirection(route.routeId, 1))
                }.onStart { emit(null) }.flowOn(ioDispatcher)
            } else {
                flowOf(null)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val outboundPoints: StateFlow<List<LatLng>> = selectedRoute
        .flatMapLatest { route ->
            if (route != null) {
                busDao.getShapesByRouteAndDirection(route.routeId, 0)
                    .map { shapes -> shapes.map { LatLng(it.shapePtLat, it.shapePtLon) } }
                    .onStart { emit(emptyList()) }
                    .flowOn(ioDispatcher)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val inboundPoints: StateFlow<List<LatLng>> = selectedRoute
        .flatMapLatest { route ->
            if (route != null) {
                busDao.getShapesByRouteAndDirection(route.routeId, 1)
                    .map { shapes -> shapes.map { LatLng(it.shapePtLat, it.shapePtLon) } }
                    .onStart { emit(emptyList()) }
                    .flowOn(ioDispatcher)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val outboundStops: StateFlow<List<StopEntity>> = selectedRoute
        .flatMapLatest { route ->
            if (route != null) {
                busDao.getStopsByRouteAndDirection(route.routeId, 0)
                    .onStart { emit(emptyList()) }
                    .flowOn(ioDispatcher)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val inboundStops: StateFlow<List<StopEntity>> = selectedRoute
        .flatMapLatest { route ->
            if (route != null) {
                busDao.getStopsByRouteAndDirection(route.routeId, 1)
                    .onStart { emit(emptyList()) }
                    .flowOn(ioDispatcher)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _navEvents = MutableSharedFlow<NavigationEvent>()
    val navEvents = _navEvents.asSharedFlow()

    private val notifiedStopIds = mutableSetOf<String>()

    fun selectRoute(route: RouteEntity) {
        savedStateHandle["selected_route"] = route
        savedStateHandle["travel_direction"] = TravelDirection.NINGUNO
        resetNavigationState()
    }

    fun setDirection(direction: TravelDirection) {
        savedStateHandle["travel_direction"] = direction
        resetNavigationState()
    }

    private fun resetNavigationState() {
        notifiedStopIds.clear()
    }

    fun checkNavigationStatus(userPos: LatLng, isNavActive: Boolean) {
        val direction = travelDirection.value
        val route = selectedRoute.value

        if (!isNavActive || (route == null) || (direction == TravelDirection.NINGUNO)) {
            if (notifiedStopIds.isNotEmpty()) {
                resetNavigationState()
            }
            if (_stopToShowInfo.value != null) {
                _stopToShowInfo.value = null
            }
            return
        }

        val activeStops = when (direction) {
            TravelDirection.IDA -> outboundStops.value
            TravelDirection.VUELTA -> inboundStops.value
            TravelDirection.AMBOS -> outboundStops.value + inboundStops.value
            else -> emptyList()
        }

        if (showNextStopDetail.value) {
            val nearbyStop = activeStops.firstOrNull { stop ->
                val stopPos = LatLng(stop.stopLat, stop.stopLon)
                LocationUtils.distanceBetween(userPos, stopPos) < 100.0
            }
            if (_stopToShowInfo.value != nearbyStop?.stopId) {
                _stopToShowInfo.value = nearbyStop?.stopId
            }
        } else if (_stopToShowInfo.value != null) {
            _stopToShowInfo.value = null
        }

        if (stopSoundEnabled.value) {
            if (activeStops.isNotEmpty()) {
                for (stop in activeStops) {
                    val stopPos = LatLng(stop.stopLat, stop.stopLon)
                    val dist = LocationUtils.distanceBetween(userPos, stopPos)
                    if (dist < 52.0) {
                        if (!notifiedStopIds.contains(stop.stopId)) {
                            notifiedStopIds.add(stop.stopId)
                            viewModelScope.launch {
                                _navEvents.emit(
                                    NavigationEvent.ApproachingStop(
                                        stop.stopName,
                                    )
                                )
                            }
                        }
                        break
                    }
                }
            }
        }
    }
}
