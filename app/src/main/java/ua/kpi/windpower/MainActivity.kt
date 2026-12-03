package ua.kpi.windpower

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ua.kpi.windpower.data.notifications.AlertNotifier
import ua.kpi.windpower.di.AppContainer
import ua.kpi.windpower.navigation.Screen
import ua.kpi.windpower.ui.screens.AuthProfileScreen
import ua.kpi.windpower.ui.screens.CalculatorScreen
import ua.kpi.windpower.ui.screens.ChartsScreen
import ua.kpi.windpower.ui.screens.DashboardScreen
import ua.kpi.windpower.ui.screens.DatabaseHistoryScreen
import ua.kpi.windpower.ui.screens.NotificationsScreen
import ua.kpi.windpower.ui.screens.SensorPanelScreen
import ua.kpi.windpower.ui.screens.StationDetailScreen
import ua.kpi.windpower.ui.screens.StationRegistrationScreen
import ua.kpi.windpower.ui.screens.StationsMapScreen
import ua.kpi.windpower.ui.screens.TelemetryMvvmScreen
import ua.kpi.windpower.ui.screens.TurbineFleetScreen
import ua.kpi.windpower.ui.screens.WindDetailsScreen
import ua.kpi.windpower.ui.screens.WindForecastScreen
import ua.kpi.windpower.ui.theme.WindPowerPlantTheme
import ua.kpi.windpower.ui.viewmodels.WindStationsMapViewModel

/**
 * Головна точка входу мобільного застосунку «AeroGrid — ВЕС Моніторинг».
 *
 * Реалізує систему управління вітропарком:
 * - Jetpack Navigation Component із типізованими маршрутами та аргументами;
 * - потокову SCADA-телеметрію на Kotlin Coroutines і Flow;
 * - геопросторовий моніторинг ВЕС із фільтрацією та GPS;
 * - Repository + DataSource, REST API, JWT-автентифікацію та Room SQLite;
 * - панель апаратних і кіберфізичних сенсорів, локальні сповіщення з
 *   інтерактивними діями, графіки MPAndroidChart і користувацькі
 *   Compose-компоненти.
 */
class MainActivity : ComponentActivity() {

    /**
     * Маршрут, який потрібно відкрити після запуску активності зі сповіщення.
     * Стан зчитується під час композиції, тому перехід виконується коректно і
     * для холодного старту, і для повторного відкриття з фонового режиму.
     */
    private val pendingRoute = mutableStateOf<String?>(null)

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (intent.getBooleanExtra(AlertNotifier.EXTRA_OPEN_ALERTS, false)) {
            pendingRoute.value = Screen.Alerts.route
        }

        setContent {
            WindPowerPlantTheme {
                val context = LocalContext.current
                val container = AppContainer.get(context)
                val activeSession by container.tokenStorage.sessionFlow
                    .collectAsState(initial = null)
                val alerts by container.sensorRepository.alerts.collectAsState()
                val unresolvedAlerts = alerts.count { it.isUnresolved }
                val activeDispatcherName = activeSession?.fullName
                    ?.substringBefore(" (")
                    ?.replace("/", "-")
                    ?.trim()
                    ?.ifBlank { "Головний_Диспетчер" }
                    ?: "Головний_Диспетчер"

                val navController = rememberNavController()
                val stationsMapViewModel: WindStationsMapViewModel = viewModel()

                val pending by pendingRoute
                LaunchedEffect(pending) {
                    pending?.let { route ->
                        navController.navigate(route) { launchSingleTop = true }
                        pendingRoute.value = null
                    }
                }

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                val bottomNavItems = listOf(
                    BottomNavigationItem(
                        route = Screen.Dashboard.route,
                        title = "Моніторинг",
                        icon = "⚡"
                    ),
                    BottomNavigationItem(
                        route = Screen.SensorPanel.route,
                        title = "Сенсори",
                        icon = "📡"
                    ),
                    BottomNavigationItem(
                        route = Screen.Charts.route,
                        title = "Графіки",
                        icon = "📈"
                    ),
                    BottomNavigationItem(
                        route = Screen.Alerts.route,
                        title = "Сповіщення",
                        icon = "🔔"
                    ),
                    BottomNavigationItem(
                        route = Screen.AuthProfile.route,
                        title = "Диспетчер",
                        icon = "👤"
                    )
                )

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "AeroGrid • ВЕС",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            },
                            actions = {
                                TextButton(
                                    onClick = {
                                        navController.navigate(Screen.Alerts.route) {
                                            launchSingleTop = true
                                        }
                                    }
                                ) {
                                    Text(
                                        text = if (unresolvedAlerts > 0) "🔔 $unresolvedAlerts" else "🔔",
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (currentRoute == Screen.Alerts.route) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                val isDbScreen = currentRoute == Screen.DatabaseHistory.route ||
                                    currentRoute == Screen.StationRegistration.route
                                TextButton(
                                    onClick = {
                                        navController.navigate(Screen.DatabaseHistory.route) {
                                            launchSingleTop = true
                                        }
                                    }
                                ) {
                                    Text(
                                        text = "🗄 БД",
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDbScreen) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 8.dp
                        ) {
                            bottomNavItems.forEach { item ->
                                val isSelected = currentRoute == item.route ||
                                    (item.route.startsWith("wind_forecast") && currentRoute?.startsWith("wind_forecast") == true) ||
                                    (item.route == Screen.StationsMap.route && currentRoute?.startsWith("station_detail") == true)
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = {
                                        navController.navigate(item.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Text(
                                            text = item.icon,
                                            fontSize = if (isSelected) 20.sp else 16.sp
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.title,
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Screen.Dashboard.route
                        ) {
                            // 1. Оперативний моніторинг (Canvas-анімація турбіни)
                            composable(Screen.Dashboard.route) {
                                DashboardScreen(
                                    onNavigateToFleet = { navController.navigate(Screen.Fleet.route) },
                                    onNavigateToCalculator = { navController.navigate(Screen.Calculator.route) },
                                    onNavigateToMap = { navController.navigate(Screen.StationsMap.route) },
                                    onNavigateToDatabase = { navController.navigate(Screen.DatabaseHistory.route) },
                                    onNavigateToTelemetry = { navController.navigate(Screen.ScadaMvvm.route) },
                                    onNavigateToForecast = {
                                        navController.navigate(
                                            Screen.WindForecast.createRoute(activeDispatcherName)
                                        )
                                    },
                                    onNavigateToSensors = { navController.navigate(Screen.SensorPanel.route) },
                                    onNavigateToCharts = { navController.navigate(Screen.Charts.route) },
                                    onNavigateToAlerts = { navController.navigate(Screen.Alerts.route) }
                                )
                            }

                            // 2. SCADA Потоки Coroutines & Flow + MVVM StateFlow
                            composable(Screen.ScadaMvvm.route) {
                                TelemetryMvvmScreen()
                            }

                            // 3. Геопросторовий реєстр ВЕС: LazyColumn, фільтрація/сортування, OSM-карта та GPS
                            composable(Screen.StationsMap.route) {
                                StationsMapScreen(
                                    navController = navController,
                                    viewModel = stationsMapViewModel
                                )
                            }

                            // 4. Детальна інформація про обрану станцію ВЕС
                            composable(
                                route = Screen.StationDetail.route,
                                arguments = listOf(
                                    navArgument("stationId") { type = NavType.IntType }
                                )
                            ) { backStackEntry ->
                                val stationId = backStackEntry.arguments?.getInt("stationId") ?: 1
                                StationDetailScreen(
                                    navController = navController,
                                    stationId = stationId,
                                    viewModel = stationsMapViewModel
                                )
                            }

                            // 5. Прогноз виробітку вітропарку та REST API
                            composable(
                                route = "wind_forecast/{userName}",
                                arguments = listOf(
                                    navArgument("userName") { type = NavType.StringType }
                                )
                            ) { backStackEntry ->
                                val userName = backStackEntry.arguments?.getString("userName") ?: "Диспетчер"
                                WindForecastScreen(navController, userName)
                            }

                            // 6. Інженерні деталі з аргументом кількості турбін
                            composable(
                                route = "wind_details/{turbinesCount}",
                                arguments = listOf(
                                    navArgument("turbinesCount") { type = NavType.IntType }
                                )
                            ) { backStackEntry ->
                                val count = backStackEntry.arguments?.getInt("turbinesCount") ?: 6
                                WindDetailsScreen(navController, count)
                            }

                            // 7. Профіль, JWT-автентифікація та RBAC
                            composable(Screen.AuthProfile.route) {
                                AuthProfileScreen()
                            }

                            // 8. Локальна реляційна база даних Room та аналітика телеметрії
                            composable(Screen.DatabaseHistory.route) {
                                DatabaseHistoryScreen(
                                    onNavigateToRegisterStation = { navController.navigate(Screen.StationRegistration.route) }
                                )
                            }

                            // 9. Реєстрація нового об'єкта ВЕС у системі
                            composable(Screen.StationRegistration.route) {
                                StationRegistrationScreen(onNavigateBack = { navController.popBackStack() })
                            }

                            // 10. Парк турбін ВЕС-01..ВЕС-05
                            composable(Screen.Fleet.route) {
                                TurbineFleetScreen(onNavigateBack = { navController.popBackStack() })
                            }

                            // 11. Аеродинамічний калькулятор Беца
                            composable(Screen.Calculator.route) {
                                CalculatorScreen(onNavigateBack = { navController.popBackStack() })
                            }

                            // 12. Панель апаратних і кіберфізичних сенсорів
                            composable(Screen.SensorPanel.route) {
                                SensorPanelScreen(
                                    onNavigateToAlerts = {
                                        navController.navigate(Screen.Alerts.route) {
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }

                            // 13. Графіки та діаграми виробітку електроенергії
                            composable(Screen.Charts.route) {
                                ChartsScreen()
                            }

                            // 14. Центр локальних сповіщень і канали
                            composable(Screen.Alerts.route) {
                                NotificationsScreen()
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Обробляє повторне відкриття активності зі сповіщення, коли вона вже
     * перебуває у стеку. Маршрут журналу передається через [pendingRoute].
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(AlertNotifier.EXTRA_OPEN_ALERTS, false)) {
            pendingRoute.value = Screen.Alerts.route
        }
    }
}

/**
 * Елемент конфігурації пункту нижнього навігаційного меню.
 */
private data class BottomNavigationItem(
    val route: String,
    val title: String,
    val icon: String
)
