package com.example.misalud.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.misalud.R
import com.example.misalud.ui.screens.*
import com.example.misalud.viewmodel.HealthViewModel
import com.example.misalud.viewmodel.StartupViewModel
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private data class Destination(val route: String, val label: String, val icon: ImageVector)

private val destinations = listOf(
    Destination("inicio", "Inicio", Icons.Outlined.Home),
    Destination("registros", "Registros", Icons.Outlined.CalendarMonth),
    Destination("mes", "Estadísticas", Icons.Outlined.BarChart)
)

@Composable
fun MiSaludApp(startup: StartupViewModel) {
    val start by startup.uiState.collectAsStateWithLifecycle()
    var splashCompleted by rememberSaveable { mutableStateOf(false) }

    when (start.onboardingCompleted) {
        null -> Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier.safeDrawingPadding().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (start.error == null) CircularProgressIndicator()
                else {
                    Text(start.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    Button(onClick = startup::retry) { Text("Reintentar") }
                }
            }
        }
        false -> {
            // Primera vez que se abre: pasa directo al onboarding y evita mostrar splash al terminar.
            LaunchedEffect(Unit) { splashCompleted = true }
            OnboardingScreen(start.isSaving, start.error, startup::completeOnboarding)
        }
        true -> {
            // Segunda vez en adelante: muestra el splash de bienvenida brevemente antes del Dashboard.
            if (!splashCompleted) {
                BrandSplashScreen(onFinished = { splashCompleted = true })
            } else {
                MainNavigation()
            }
        }
    }
}

@Composable
private fun BrandSplashScreen(onFinished: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.85f,
        animationSpec = tween(durationMillis = 500),
        label = "splash_scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "splash_alpha"
    )

    LaunchedEffect(Unit) {
        visible = true
        delay(1100.milliseconds)
        onFinished()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.ic_health_logo),
                contentDescription = null,
                modifier = Modifier.size(116.dp).scale(scale).alpha(alpha)
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = "RitmoVital",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.alpha(alpha)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Control diario de signos vitales",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alpha(alpha)
            )
            Spacer(Modifier.height(32.dp))
            LinearProgressIndicator(
                modifier = Modifier.width(140.dp).alpha(alpha),
                trackColor = MaterialTheme.colorScheme.primaryContainer
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainNavigation(viewModel: HealthViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "inicio"
    val isEditor = route.startsWith("registro/")
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); viewModel.clearMessage() }
    }

    val goTo: (String) -> Unit = { target ->
        nav.navigate(target) {
            popUpTo(nav.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp && !isEditor
        Row(Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(Modifier.fillMaxHeight().safeDrawingPadding()) {
                    Spacer(Modifier.height(20.dp))
                    destinations.forEach { item ->
                        NavigationRailItem(
                            selected = route == item.route,
                            onClick = { goTo(item.route) },
                            icon = { Icon(item.icon, null) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
            Scaffold(
                modifier = Modifier.weight(1f),
                topBar = {
                    if (!isEditor) {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (route == "inicio") {
                                        Image(painterResource(R.drawable.ic_health_logo), null, Modifier.size(30.dp))
                                    }
                                    Text(
                                        when (route) {
                                            "registros" -> "Mis registros"
                                            "mes" -> "Estadísticas del mes"
                                            else -> "RitmoVital"
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                        )
                    }
                },
                bottomBar = {
                    if (!useRail && !isEditor) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                            destinations.forEach { item ->
                                NavigationBarItem(
                                    selected = route == item.route,
                                    onClick = { goTo(item.route) },
                                    icon = { Icon(item.icon, null) },
                                    label = { Text(item.label) }
                                )
                            }
                        }
                    }
                },
                snackbarHost = { SnackbarHost(snackbar) },
                floatingActionButton = {
                    if (!isEditor) {
                        ExtendedFloatingActionButton(
                            onClick = { nav.navigate("registro/0") },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            icon = { Icon(Icons.Outlined.Add, "Agregar lectura") },
                            text = { Text("Registrar") }
                        )
                    }
                }
            ) { padding ->
                NavHost(nav, startDestination = "inicio", modifier = Modifier.padding(padding).consumeWindowInsets(padding)) {
                    composable("inicio") {
                        DashboardScreen(
                            records = state.records,
                            isLoading = state.isLoading,
                            error = state.error,
                            onRetry = viewModel::retry,
                            onAdd = { nav.navigate("registro/0") },
                            onEdit = { nav.navigate("registro/$it") },
                            onHistory = { goTo("registros") }
                        )
                    }
                    composable("registros") {
                        HistoryScreen(
                            records = state.records,
                            isLoading = state.isLoading,
                            error = state.error,
                            onRetry = viewModel::retry,
                            onAdd = { nav.navigate("registro/0") },
                            onEdit = { nav.navigate("registro/$it") },
                            onDelete = viewModel::delete
                        )
                    }
                    composable("mes") {
                        MonthScreen(state.records, state.isLoading, state.error, viewModel::retry)
                    }
                    composable("registro/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                        RecordScreen(
                            onBack = { nav.popBackStack() },
                            onSaved = { nav.popBackStack() },
                            onDeleted = { nav.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
