package com.example

import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.ParcelRepository
import com.example.ui.components.IcpmLogoMark
import com.example.ui.screens.AddParcelSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BarcodeScannerScreen
import com.example.ui.screens.CarriersDirectoryScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ParcelDetailScreen
import com.example.ui.theme.IcpmTheme
import com.example.ui.viewmodel.ParcelDashboardViewModel
import com.example.ui.viewmodel.ParcelDetailViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object IcpmRoutes {
    const val DASHBOARD = "dashboard"
    const val CARRIERS = "carriers"
    const val SCANNER = "scanner"
    const val DETAIL = "parcel/{parcelId}"

    fun detail(parcelId: String): String = "parcel/$parcelId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val initialDarkTheme = prefs.getBoolean(KEY_DARK_THEME, true)
        applySystemBarStyle(initialDarkTheme)

        setContent {
            var isDarkTheme by remember { mutableStateOf(initialDarkTheme) }
            LaunchedEffect(isDarkTheme) {
                applySystemBarStyle(isDarkTheme)
            }
            IcpmTheme(darkTheme = isDarkTheme) {
                IcpmAppRoot(
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = {
                        val next = !isDarkTheme
                        isDarkTheme = next
                        prefs.edit().putBoolean(KEY_DARK_THEME, next).apply()
                    },
                )
            }
        }
    }

    private fun applySystemBarStyle(dark: Boolean) {
        val barStyle = if (dark) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
    }

    private companion object {
        const val PREFS_NAME = "icpm_preferences"
        const val KEY_DARK_THEME = "dark_theme_enabled"
    }
}

@Composable
fun IcpmAppRoot(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope,
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            IcpmAuthenticatedShell(
                user = user,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onSignOut = {
                    signOut(credentialManager = credentialManager, scope = scope)
                },
            )
        }
    }
}

@Composable
private fun IcpmAuthenticatedShell(
    user: FirebaseUser,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit,
) {
    val uid = user.uid
    val dashboardViewModel: ParcelDashboardViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ParcelDashboardViewModel(ParcelRepository(db), uid)
            }
        },
    )
    val isBusy by dashboardViewModel.isBusy.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var showAddSheet by remember { mutableStateOf(false) }
    var pendingTrackingCode by remember { mutableStateOf("") }
    var pendingCarrierId by remember { mutableStateOf<String?>(null) }

    val showTopLevelNav = currentRoute == IcpmRoutes.DASHBOARD || currentRoute == IcpmRoutes.CARRIERS

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        NavigationBarItem(
                            selected = currentRoute == IcpmRoutes.DASHBOARD,
                            onClick = {
                                navController.navigate(IcpmRoutes.DASHBOARD) {
                                    popUpTo(IcpmRoutes.DASHBOARD) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == IcpmRoutes.DASHBOARD) {
                                        Icons.Rounded.Inventory2
                                    } else {
                                        Icons.Outlined.Inventory2
                                    },
                                    contentDescription = "Shipments",
                                )
                            },
                            label = { Text("Shipments") },
                        )
                        NavigationBarItem(
                            selected = currentRoute == IcpmRoutes.CARRIERS,
                            onClick = {
                                navController.navigate(IcpmRoutes.CARRIERS) {
                                    popUpTo(IcpmRoutes.DASHBOARD)
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == IcpmRoutes.CARRIERS) {
                                        Icons.Rounded.Public
                                    } else {
                                        Icons.Outlined.Public
                                    },
                                    contentDescription = "Carriers",
                                )
                            },
                            label = { Text("Carriers") },
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showTopLevelNav && useRail) {
                    NavigationRail(
                        header = {
                            IcpmLogoMark(
                                size = 40.dp,
                                cornerRadius = 10.dp,
                                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                            )
                        },
                    ) {
                        NavigationRailItem(
                            selected = currentRoute == IcpmRoutes.DASHBOARD,
                            onClick = {
                                navController.navigate(IcpmRoutes.DASHBOARD) {
                                    popUpTo(IcpmRoutes.DASHBOARD) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == IcpmRoutes.DASHBOARD) {
                                        Icons.Rounded.Inventory2
                                    } else {
                                        Icons.Outlined.Inventory2
                                    },
                                    contentDescription = "Shipments",
                                )
                            },
                            label = { Text("Shipments") },
                        )
                        NavigationRailItem(
                            selected = currentRoute == IcpmRoutes.CARRIERS,
                            onClick = {
                                navController.navigate(IcpmRoutes.CARRIERS) {
                                    popUpTo(IcpmRoutes.DASHBOARD)
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == IcpmRoutes.CARRIERS) {
                                        Icons.Rounded.Public
                                    } else {
                                        Icons.Outlined.Public
                                    },
                                    contentDescription = "Carriers",
                                )
                            },
                            label = { Text("Carriers") },
                        )
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = IcpmRoutes.DASHBOARD,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(IcpmRoutes.DASHBOARD) {
                        DashboardScreen(
                            viewModel = dashboardViewModel,
                            userEmail = user.email,
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = onToggleTheme,
                            onParcelClick = { parcelId ->
                                navController.navigate(IcpmRoutes.detail(parcelId))
                            },
                            onOpenAddSheet = {
                                pendingTrackingCode = ""
                                pendingCarrierId = null
                                showAddSheet = true
                            },
                            onOpenScanner = {
                                navController.navigate(IcpmRoutes.SCANNER)
                            },
                            onSignOutClick = onSignOut,
                        )
                    }

                    composable(IcpmRoutes.CARRIERS) {
                        CarriersDirectoryScreen(
                            onTrackWithCarrier = { carrier ->
                                pendingTrackingCode = ""
                                pendingCarrierId = carrier.id
                                showAddSheet = true
                            },
                        )
                    }

                    composable(IcpmRoutes.SCANNER) {
                        BarcodeScannerScreen(
                            onCodeScanned = { code ->
                                pendingTrackingCode = code
                                pendingCarrierId = null
                                navController.popBackStack()
                                showAddSheet = true
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable(
                        route = IcpmRoutes.DETAIL,
                        arguments = listOf(navArgument("parcelId") { type = NavType.StringType }),
                    ) { backStackEntry ->
                        val parcelId = backStackEntry.arguments?.getString("parcelId").orEmpty()
                        val detailViewModel: ParcelDetailViewModel = viewModel(
                            key = "${uid}_$parcelId",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    val databaseId = app.getString(R.string.firestore_database_id)
                                    val db = FirebaseFirestore.getInstance(databaseId)
                                    ParcelDetailViewModel(ParcelRepository(db), uid, parcelId)
                                }
                            },
                        )
                        ParcelDetailScreen(
                            viewModel = detailViewModel,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddParcelSheet(
            initialTrackingNumber = pendingTrackingCode,
            initialCarrierId = pendingCarrierId,
            isBusy = isBusy,
            onDismiss = { showAddSheet = false },
            onOpenScanner = {
                showAddSheet = false
                navController.navigate(IcpmRoutes.SCANNER)
            },
            onSubmit = { input ->
                dashboardViewModel.createParcel(input) {
                    showAddSheet = false
                    pendingTrackingCode = ""
                    pendingCarrierId = null
                }
            },
        )
    }
}
