package com.jrs.valenciabusnav

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SyncAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import com.jrs.valenciabusnav.data.BillingManager
import com.jrs.valenciabusnav.data.GTFSImporter
import com.jrs.valenciabusnav.data.GTFSUpdateWorker
import com.jrs.valenciabusnav.data.local.RouteEntity
import com.jrs.valenciabusnav.data.local.StopEntity
import com.jrs.valenciabusnav.ui.BusViewModel
import com.jrs.valenciabusnav.ui.NavigationEvent
import com.jrs.valenciabusnav.ui.TravelDirection
import com.jrs.valenciabusnav.ui.components.BusMapContent
import com.jrs.valenciabusnav.ui.components.InitializationErrorScreen
import com.jrs.valenciabusnav.ui.components.LinesPanel
import com.jrs.valenciabusnav.ui.components.NoNetworkFirstLaunchScreen
import com.jrs.valenciabusnav.ui.components.OnboardingScreen
import com.jrs.valenciabusnav.ui.components.SettingsPanel
import com.jrs.valenciabusnav.ui.components.SplashScreen
import com.jrs.valenciabusnav.ui.theme.HubGoldGradient
import com.jrs.valenciabusnav.ui.theme.HubHeaderGradient
import com.jrs.valenciabusnav.ui.theme.ValenciaAccentAlert
import com.jrs.valenciabusnav.ui.theme.ValenciaBusNavTheme
import com.jrs.valenciabusnav.ui.theme.ValenciaPrimary
import com.jrs.valenciabusnav.utils.AppUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        MapsInitializer.initialize(applicationContext)
        setContent {
            ValenciaBusNavTheme {
                ValenciaBusNavApp()
            }
        }
    }
}

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ValenciaBusNavApp() {
    val context = LocalContext.current
    val viewModel: BusViewModel = viewModel()

    val hasSeenOnboarding by viewModel.hasSeenOnboarding.collectAsState()
    if (!hasSeenOnboarding) {
        OnboardingScreen(onFinish = { viewModel.completeOnboarding() })
        return
    }

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current

    val routes by viewModel.routes.collectAsState(initial = emptyList())
    val outboundPoints by viewModel.outboundPoints.collectAsState(initial = emptyList())
    val inboundPoints by viewModel.inboundPoints.collectAsState(initial = emptyList())
    val outboundStopsList by viewModel.outboundStops.collectAsState(initial = emptyList())
    val inboundStopsList by viewModel.inboundStops.collectAsState(initial = emptyList())

    val mapUiState by viewModel.mapUiState.collectAsState()

    val selectedRoute by viewModel.selectedRoute.collectAsState()
    val travelDirection by viewModel.travelDirection.collectAsState()
    val outboundHeadsign by viewModel.outboundHeadsign.collectAsState()
    val inboundHeadsign by viewModel.inboundHeadsign.collectAsState()

    val outboundColor by viewModel.outboundColor.collectAsState()
    val inboundColor by viewModel.inboundColor.collectAsState()

    val isNavigationMode by viewModel.isNavigationMode.collectAsState()
    val isCameraLocked by viewModel.isCameraLocked.collectAsState()
    val showLineInfo by viewModel.showLineInfo.collectAsState()
    val isNightModeEnabled by viewModel.isNightModeEnabled.collectAsState()

    val isSubscribed by viewModel.isSubscribed.collectAsState()
    var showSubscriptionDialog by remember { mutableStateOf(false) }
    var showStopsDialog by rememberSaveable { mutableStateOf(false) }
    var selectedStopForAction by remember {
        mutableStateOf<StopEntity?>(
            null
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSubscription()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(isSubscribed) {
        Log.d("MainActivity", "Subscription status: $isSubscribed")
    }

    var lastUserPos by rememberSaveable { mutableStateOf<LatLng?>(null) }
    var currentUserBearing by rememberSaveable { mutableFloatStateOf(0f) }

    val showSheet = rememberSaveable { mutableStateOf(false) }
    val showSettingsSheet = rememberSaveable { mutableStateOf(false) }
    val showDirectionDialog = rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val settingsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    var isInitializing by remember { mutableStateOf(true) }
    var initializationError by remember { mutableStateOf<String?>(null) }
    val retryTrigger = remember { mutableIntStateOf(0) }

    var locationPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    LaunchedEffect(Unit) {
        val toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
        viewModel.navEvents.collect { event ->
            when (event) {
                is NavigationEvent.ApproachingStop -> {
                    toneGenerator.startTone(ToneGenerator.TONE_PROP_ACK, 250)
                    Toast.makeText(
                        context,
                        context.getString(R.string.approaching_stop_alert, event.stopName),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    var isFirstNavEffect by remember { mutableStateOf(true) }
    LaunchedEffect(isNavigationMode) {
        if (isFirstNavEffect) {
            isFirstNavEffect = false
            return@LaunchedEffect
        }
        if (isNavigationMode) {
            Toast.makeText(
                context,
                context.getString(R.string.nav_mode_enabled),
                Toast.LENGTH_SHORT
            ).show()
        } else {
            viewModel.checkNavigationStatus(LatLng(0.0, 0.0), false)
            Toast.makeText(
                context,
                context.getString(R.string.nav_mode_disabled),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    BackHandler(enabled = isNavigationMode || drawerState.isOpen || showSheet.value || showSettingsSheet.value) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else if (showSettingsSheet.value) {
            showSettingsSheet.value = false
        } else if (showSheet.value) {
            showSheet.value = false
        } else {
            viewModel.setNavigationMode(false)
            viewModel.setCameraLocked(false)
        }
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        locationPermissionGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(39.4699, -0.3763), 13f)
    }

    val navMarkerState = rememberMarkerState()

    LaunchedEffect(lastUserPos) {
        lastUserPos?.let { navMarkerState.position = it }
    }

    LaunchedEffect(isNavigationMode, locationPermissionGranted) {
        if (isNavigationMode && locationPermissionGranted) {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
            val locationFlow = callbackFlow {
                val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1500)
                    .setMinUpdateIntervalMillis(1000)
                    .build()
                val callback = object : LocationCallback() {
                    override fun onLocationResult(result: LocationResult) {
                        result.lastLocation?.let { trySend(it) }
                    }
                }
                fusedLocationClient.requestLocationUpdates(
                    request,
                    callback,
                    Looper.getMainLooper()
                )
                awaitClose { fusedLocationClient.removeLocationUpdates(callback) }
            }

            locationFlow.collectLatest { loc ->
                val userPos = LatLng(loc.latitude, loc.longitude)
                lastUserPos = userPos
                viewModel.checkNavigationStatus(userPos, true)

                if (loc.hasBearing() && loc.speed > 0.5f) {
                    currentUserBearing = loc.bearing
                }
            }
        }
    }

    var targetBearing by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(
        isNavigationMode,
        lastUserPos,
        travelDirection,
        outboundPoints,
        inboundPoints,
        currentUserBearing
    ) {
        if (isNavigationMode && lastUserPos != null) {
            val userPos = lastUserPos!!
            val bearing = withContext(Dispatchers.Default) {
                val activeLine = when (travelDirection) {
                    TravelDirection.IDA -> outboundPoints
                    TravelDirection.VUELTA -> inboundPoints
                    TravelDirection.AMBOS -> {
                        val dOut = AppUtils.getDistanceSq(userPos, outboundPoints)
                        val dIn = AppUtils.getDistanceSq(userPos, inboundPoints)
                        if (dOut < dIn) outboundPoints else inboundPoints
                    }

                    else -> emptyList()
                }
                if (activeLine.isNotEmpty()) AppUtils.calculateBearingAlongLine(
                    userPos,
                    activeLine
                ) else currentUserBearing
            }
            targetBearing = bearing
        }
    }

    LaunchedEffect(isNavigationMode, isCameraLocked, lastUserPos, targetBearing) {
        if (isNavigationMode && isCameraLocked && lastUserPos != null) {
            cameraPositionState.animate(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder()
                        .target(lastUserPos!!)
                        .zoom(if (cameraPositionState.position.zoom < 15f) 17.5f else cameraPositionState.position.zoom)
                        .tilt(60f)
                        .bearing(targetBearing)
                        .build()
                ), 300
            )
        }
    }

    LaunchedEffect(selectedRoute?.routeId, travelDirection) {
        if (selectedRoute != null && travelDirection != TravelDirection.NINGUNO) {
            val stops = snapshotFlow {
                if (travelDirection == TravelDirection.IDA || travelDirection == TravelDirection.AMBOS)
                    outboundStopsList else inboundStopsList
            }.filter { it.isNotEmpty() }.first()

            val startStop = stops.first()
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(startStop.stopLat, startStop.stopLon),
                    17.5f
                ),
                1000
            )
        }
    }

    LaunchedEffect(retryTrigger.intValue) {
        isInitializing = true
        initializationError = null

        val neededPermissions = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            neededPermissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        val missingPermissions = neededPermissions.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {
            permissionsLauncher.launch(missingPermissions.toTypedArray())
        }

        try {
            val importer = GTFSImporter(context)
            val hasData = importer.hasData()
            val isOnline = AppUtils.isNetworkAvailable(context)

            when {
                hasData -> {
                    Log.d("MainActivity", "Datos detectados. Iniciando modo offline.")
                    if (isOnline) {
                        GTFSUpdateWorker.enqueue(context)
                        scope.launch(Dispatchers.IO) { importer.importIfNeeded() }
                    }
                }

                isOnline -> {
                    Log.d(
                        "MainActivity",
                        "Primer inicio: Sembrando datos y programando actualización."
                    )
                    importer.seedIfNeeded()
                    GTFSUpdateWorker.enqueue(context)
                    scope.launch(Dispatchers.IO) { importer.importIfNeeded() }
                }

                else -> {
                    initializationError = context.getString(R.string.connection_required_message)
                }
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "Error en inicialización: ${e.message}")
            initializationError =
                "Error al cargar datos de transporte: ${e.localizedMessage ?: "Causa desconocida"}"
        } finally {
            isInitializing = false
        }
    }

    val activity = context as? Activity

    DisposableEffect(isNavigationMode) {
        if (isNavigationMode) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AnimatedVisibility(
                visible = !isNavigationMode,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HubHeaderGradient)
                ) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            titleContentColor = Color.White
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ValenciaAccentAlert),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.DirectionsBus,
                                        null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.header_name),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                            }
                        },
                        actions = {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                IconButton(
                                    onClick = { showSettingsSheet.value = true },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = stringResource(R.string.settings_title),
                                        tint = Color.White
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.12f)
                            ) {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                        }
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = if (drawerState.isOpen) Icons.Default.Close else Icons.Default.Menu,
                                        contentDescription = if (drawerState.isOpen) stringResource(
                                            R.string.close_menu
                                        ) else stringResource(
                                            R.string.open_menu
                                        ),
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                modifier = Modifier.padding(innerPadding),
                gesturesEnabled = false,
                drawerContent = {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        ModalDrawerSheet(
                            modifier = Modifier
                                .width(320.dp)
                                .fillMaxHeight(),
                            drawerContainerColor = MaterialTheme.colorScheme.surface,
                            drawerContentColor = MaterialTheme.colorScheme.onSurface,
                            drawerShape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 24.dp, horizontal = 16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        horizontal = 12.dp,
                                        vertical = 16.dp
                                    )
                                ) {
                                    Text(
                                        text = stringResource(R.string.header_name),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val versionName = remember {
                                        try {
                                            context.packageManager.getPackageInfo(
                                                context.packageName,
                                                0
                                            ).versionName ?: "1.0"
                                        } catch (_: Exception) {
                                            "1.0"
                                        }
                                    }
                                    Text(
                                        text = "Versión $versionName",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                HorizontalDivider(modifier = Modifier.padding(bottom = 16.dp))

                                NavigationDrawerItem(
                                    label = { Text("Actualizar líneas y paradas") },
                                    icon = {
                                        Icon(
                                            Icons.Default.Refresh,
                                            contentDescription = null
                                        )
                                    },
                                    selected = false,
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        Toast.makeText(
                                            context,
                                            "Actualizando líneas y paradas...",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        scope.launch(Dispatchers.IO) {
                                            try {
                                                GTFSImporter(context).importIfNeeded()
                                                withContext(Dispatchers.Main) {
                                                    Toast.makeText(
                                                        context,
                                                        "Datos actualizados correctamente",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            } catch (e: Exception) {
                                                withContext(Dispatchers.Main) {
                                                    Toast.makeText(
                                                        context,
                                                        "Error al actualizar: ${e.localizedMessage ?: "Desconocido"}",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )

                                NavigationDrawerItem(
                                    label = { Text(stringResource(R.string.share_app)) },
                                    icon = { Icon(Icons.Default.Share, contentDescription = null) },
                                    selected = false,
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        AppUtils.shareApp(context)
                                    },
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )

                                NavigationDrawerItem(
                                    label = { Text(stringResource(R.string.feedback_contact)) },
                                    icon = { Icon(Icons.Default.Email, contentDescription = null) },
                                    selected = false,
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        AppUtils.sendFeedbackEmail(context)
                                    },
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )

                                NavigationDrawerItem(
                                    label = { Text(stringResource(R.string.rafax_apps)) },
                                    icon = { Icon(Icons.Default.Apps, contentDescription = null) },
                                    selected = false,
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        uriHandler.openUri("https://rafaxplayer.github.io/Web-Apps/")
                                    },
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )

                                if (BillingManager.SUBSCRIPTIONS_ENABLED) {
                                    NavigationDrawerItem(
                                        label = {
                                            Text(
                                                if (isSubscribed) stringResource(R.string.premium_button_manage)
                                                else stringResource(R.string.premium_dialog_title)
                                            )
                                        },
                                        icon = {
                                            Icon(
                                                Icons.Default.CardMembership,
                                                contentDescription = null
                                            )
                                        },
                                        selected = false,
                                        onClick = {
                                            scope.launch { drawerState.close() }
                                            if (isSubscribed) {
                                                AppUtils.openPlayStoreSubscriptions(context)
                                            } else {
                                                showSubscriptionDialog = true
                                            }
                                        },
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (initializationError != null) {
                                InitializationErrorScreen(
                                    message = initializationError!!,
                                    onRetry = { retryTrigger.intValue++ }
                                )
                            } else if (routes.isEmpty() && !AppUtils.isNetworkAvailable(context) && !isInitializing) {
                                NoNetworkFirstLaunchScreen(onRetry = { retryTrigger.intValue++ })
                            } else if (isInitializing && routes.isEmpty()) {
                                SplashScreen()
                            } else {
                                GoogleMap(
                                    modifier = Modifier.fillMaxSize(),
                                    cameraPositionState = cameraPositionState,
                                    properties = MapProperties(
                                        isMyLocationEnabled = locationPermissionGranted && !isNavigationMode,
                                        mapStyleOptions = if (isNightModeEnabled) {
                                            MapStyleOptions.loadRawResourceStyle(
                                                context,
                                                R.raw.map_style_night
                                            )
                                        } else null,
                                    ),
                                    uiSettings = MapUiSettings(myLocationButtonEnabled = !isNavigationMode),
                                    content = {
                                        BusMapContent(
                                            outboundPoints = outboundPoints,
                                            inboundPoints = inboundPoints,
                                            outboundStops = outboundStopsList,
                                            inboundStops = inboundStopsList,
                                            travelDirection = travelDirection,
                                            isNavigationMode = isNavigationMode,
                                            lastUserPos = lastUserPos,
                                            navMarkerState = navMarkerState,
                                            outboundColor = outboundColor,
                                            inboundColor = inboundColor,
                                            mapUiState = mapUiState
                                        )
                                    }
                                )

                                if (selectedRoute != null && showLineInfo) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(top = 16.dp),
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        Card(
                                            onClick = { showStopsDialog = true },
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surface
                                            ),
                                            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                                            border = BorderStroke(
                                                1.5.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(
                                                    horizontal = 16.dp,
                                                    vertical = 8.dp
                                                ),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(HubGoldGradient)
                                                        .padding(
                                                            horizontal = 10.dp,
                                                            vertical = 4.dp
                                                        )
                                                ) {
                                                    Text(
                                                        text = selectedRoute?.routeShortName ?: "",
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 16.sp
                                                    )
                                                }
                                                Spacer(Modifier.width(12.dp))
                                                Text(
                                                    text = stringResource(
                                                        R.string.line_prefix,
                                                        selectedRoute?.routeShortName ?: ""
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 16.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    FloatingActionButton(
                                        onClick = {
                                            if (!isSubscribed && !isNavigationMode) {
                                                showSubscriptionDialog = true
                                            } else {
                                                AppUtils.handleNavigationToggle(
                                                    isNavigationMode = isNavigationMode,
                                                    isCameraLocked = isCameraLocked,
                                                    context = context,
                                                    scope = scope,
                                                    cameraPositionState = cameraPositionState,
                                                    onModeChange = { viewModel.setNavigationMode(it) },
                                                    onLockChange = { viewModel.setCameraLocked(it) },
                                                    onUserPosChange = { lastUserPos = it }
                                                )
                                            }
                                        },
                                        containerColor = if (isNavigationMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.size(56.dp)
                                    ) {
                                        Icon(
                                            if (isNavigationMode && isCameraLocked) Icons.Default.MyLocation else Icons.Default.Navigation,
                                            stringResource(R.string.nav_mode)
                                        )
                                    }
                                    if (selectedRoute != null) {
                                        FloatingActionButton(
                                            onClick = {
                                                val next = when (travelDirection) {
                                                    TravelDirection.IDA -> TravelDirection.VUELTA
                                                    TravelDirection.VUELTA -> TravelDirection.AMBOS
                                                    else -> TravelDirection.IDA
                                                }
                                                Toast.makeText(
                                                    context,
                                                    next.toString(),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                viewModel.setDirection(next)
                                            },
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier.size(56.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.SyncAlt,
                                                stringResource(R.string.toggle_direction)
                                            )
                                        }
                                    }

                                    FloatingActionButton(
                                        onClick = { showSheet.value = true },
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.size(56.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DirectionsBus,
                                            stringResource(R.string.lines_button)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showSheet.value) {
                        ModalBottomSheet(
                            onDismissRequest = { showSheet.value = false },
                            sheetState = sheetState,
                            dragHandle = null
                        ) {
                            LinesPanel(
                                routes = routes,
                                onRouteSelected = { route ->
                                    viewModel.selectRoute(route)
                                    showSheet.value = false
                                    showDirectionDialog.value = true
                                }
                            )
                        }
                    }

                    if (showSettingsSheet.value) {
                        ModalBottomSheet(
                            onDismissRequest = { showSettingsSheet.value = false },
                            sheetState = settingsSheetState,
                            dragHandle = null
                        ) {
                            SettingsPanel(
                                viewModel = viewModel
                            )
                        }
                    }

                    if (showDirectionDialog.value && selectedRoute != null) {
                        AlertDialog(
                            onDismissRequest = { showDirectionDialog.value = false },
                            title = {
                                Text(
                                    stringResource(
                                        R.string.line_prefix,
                                        selectedRoute?.routeShortName ?: ""
                                    )
                                )
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = stringResource(R.string.select_direction_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.Gray
                                    )
                                    Button(onClick = {
                                        viewModel.setDirection(TravelDirection.IDA)
                                        showDirectionDialog.value = false
                                    }, modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            AppUtils.formatHeadsign(
                                                outboundHeadsign
                                            ) ?: stringResource(R.string.outbound)
                                        )
                                    }
                                    Button(onClick = {
                                        viewModel.setDirection(TravelDirection.VUELTA)
                                        showDirectionDialog.value = false
                                    }, modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            AppUtils.formatHeadsign(
                                                inboundHeadsign
                                            ) ?: stringResource(R.string.inbound)
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.setDirection(TravelDirection.AMBOS)
                                            showDirectionDialog.value = false
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text(stringResource(R.string.all_directions)) }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    showDirectionDialog.value = false
                                }) { Text(stringResource(R.string.cancel)) }
                            }
                        )
                    }

                    if (showSubscriptionDialog) {
                        SubscriptionUpsellDialog(
                            onDismiss = { showSubscriptionDialog = false },
                            onBuy = {
                                AppUtils.findActivity(context)?.let { viewModel.buyPremium(it) }
                                showSubscriptionDialog = false
                            }
                        )
                    }

                    if (showStopsDialog && selectedRoute != null) {
                        LineInfoDialog(
                            route = selectedRoute!!,
                            direction = travelDirection,
                            outboundStops = outboundStopsList,
                            inboundStops = inboundStopsList,
                            outboundHeadsign = outboundHeadsign,
                            inboundHeadsign = inboundHeadsign,
                            outboundColor = outboundColor,
                            inboundColor = inboundColor,
                            outboundPoints = outboundPoints,
                            inboundPoints = inboundPoints,
                            onStopClick = { stop ->
                                selectedStopForAction = stop
                            },
                            onDismiss = { showStopsDialog = false }
                        )
                    }

                    if (selectedStopForAction != null) {
                        StopActionDialog(
                            stop = selectedStopForAction!!,
                            onFocusOnMap = { stop ->
                                scope.launch {
                                    cameraPositionState.animate(
                                        CameraUpdateFactory.newLatLngZoom(
                                            LatLng(stop.stopLat, stop.stopLon),
                                            18f
                                        ),
                                        1000
                                    )
                                }
                                selectedStopForAction = null
                                showStopsDialog = false
                            },
                            onHowToGetThere = { stop ->
                                val uri =
                                    "https://www.google.com/maps/dir/?api=1&destination=${stop.stopLat},${stop.stopLon}"
                                uriHandler.openUri(uri)
                                selectedStopForAction = null
                            },
                            onDismiss = { selectedStopForAction = null }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StopActionDialog(
    stop: StopEntity,
    onFocusOnMap: (StopEntity) -> Unit,
    onHowToGetThere: (StopEntity) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(HubGoldGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Place,
                        contentDescription = null,
                        tint = Color(0xFF0B132B),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = stop.stopName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "ID Parada: ${stop.stopId}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Button(
                    onClick = { onFocusOnMap(stop) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.Place, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.view_on_map), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onHowToGetThere(stop) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    )
                ) {
                    Icon(Icons.Default.Navigation, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.how_to_get_there), fontWeight = FontWeight.Medium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    stringResource(R.string.cancel),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    )
}

@Composable
fun LineInfoDialog(
    route: RouteEntity,
    direction: TravelDirection,
    outboundStops: List<StopEntity>,
    inboundStops: List<StopEntity>,
    outboundHeadsign: String?,
    inboundHeadsign: String?,
    outboundColor: Color,
    inboundColor: Color,
    outboundPoints: List<LatLng>,
    inboundPoints: List<LatLng>,
    onStopClick: (StopEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val filteredOutboundStops = remember(outboundStops, searchQuery) {
        if (searchQuery.isBlank()) outboundStops
        else outboundStops.filter {
            it.stopName.contains(searchQuery, ignoreCase = true) ||
                    it.stopId.contains(searchQuery, ignoreCase = true)
        }
    }

    val filteredInboundStops = remember(inboundStops, searchQuery) {
        if (searchQuery.isBlank()) inboundStops
        else inboundStops.filter {
            it.stopName.contains(searchQuery, ignoreCase = true) ||
                    it.stopId.contains(searchQuery, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    stringResource(R.string.close_button),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(HubHeaderGradient)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = route.routeShortName,
                        color = ValenciaPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.line_info_title, route.routeShortName),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = route.routeLongName,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.padding(top = 4.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    placeholder = { Text(stringResource(R.string.search_stop_placeholder)) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = null)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                            alpha = 0.2f
                        )
                    )
                )

                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    val showOutbound =
                        (direction == TravelDirection.IDA || direction == TravelDirection.AMBOS) && filteredOutboundStops.isNotEmpty()
                    val showInbound =
                        (direction == TravelDirection.VUELTA || direction == TravelDirection.AMBOS) && filteredInboundStops.isNotEmpty()

                    if (showOutbound) {
                        StopsTimeline(
                            headsign = outboundHeadsign ?: stringResource(R.string.outbound),
                            stops = filteredOutboundStops,
                            color = outboundColor,
                            onStopClick = onStopClick
                        )
                    }
                    if (showInbound) {
                        if (showOutbound) Spacer(Modifier.height(20.dp))
                        StopsTimeline(
                            headsign = inboundHeadsign ?: stringResource(R.string.inbound),
                            stops = filteredInboundStops,
                            color = inboundColor,
                            onStopClick = onStopClick
                        )
                    }

                    if (!showOutbound && !showInbound && searchQuery.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.no_stops_found),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    )
}

@Composable
fun StopsTimeline(
    headsign: String,
    stops: List<StopEntity>,
    color: Color,
    onStopClick: (StopEntity) -> Unit
) {
    Column {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = color.copy(alpha = 0.15f),
            border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = AppUtils.formatHeadsign(headsign) ?: headsign,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        stops.forEachIndexed { index, stop ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onStopClick(stop) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(32.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(MaterialTheme.colorScheme.surface, CircleShape)
                            .border(3.dp, color, CircleShape)
                    )
                    if (index < stops.size - 1) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .weight(1f)
                                .background(color.copy(alpha = 0.6f))
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    ),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stop.stopName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "ID: ${stop.stopId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SubscriptionUpsellDialog(onDismiss: () -> Unit, onBuy: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = onBuy,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(stringResource(R.string.premium_button_buy))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.premium_button_cancel))
            }
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Default.Navigation,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.premium_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(R.string.premium_dialog_description),
                    style = MaterialTheme.typography.bodyMedium
                )
                PremiumFeatureItem(stringResource(R.string.premium_feature_nav))
                PremiumFeatureItem(stringResource(R.string.premium_feature_custom))
                PremiumFeatureItem(stringResource(R.string.premium_feature_night))
                Text(
                    text = stringResource(R.string.three_days),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
fun PremiumFeatureItem(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Default.Place,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}
