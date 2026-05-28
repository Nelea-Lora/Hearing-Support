package com.example.hearingsupport.navigation

import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.hearingsupport.feature.auth.AuthViewModel
import com.example.hearingsupport.feature.call.IncomingCallLaunchRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

private data class DrawerItem(
    val title: String,
    val route: String,
    val icon: ImageVector
)

@Composable
fun AppRoot(
    openActiveCallRequests: Flow<IncomingCallLaunchRequest?>
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val authVm: AuthViewModel = hiltViewModel()
    val state by authVm.state.collectAsState()

    val start = if (state.isLoggedIn) Routes.Home else Routes.Welcome

    val items = listOf(
        DrawerItem("\u0413\u043b\u0430\u0432\u043d\u0430\u044f", Routes.Home, Icons.Outlined.Home),
        DrawerItem("\u0422\u0435\u0441\u0442 \u0441\u043b\u0443\u0445\u0430", Routes.HearingTest, Icons.Outlined.TipsAndUpdates),
        DrawerItem("\u0410\u0443\u0434\u0438\u043e\u043e\u0431\u0440\u0430\u0431\u043e\u0442\u043a\u0430", Routes.Audio, Icons.Outlined.Headphones),
        DrawerItem("\u041a\u0430\u0440\u0442\u043e\u0447\u043a\u0438 \u0441\u0438\u0442\u0443\u0430\u0446\u0438\u0439", Routes.Situations, Icons.Outlined.Style),
        DrawerItem("\u041a\u0430\u043b\u0435\u043d\u0434\u0430\u0440\u044c", Routes.Calendar, Icons.Outlined.CalendarToday),
        DrawerItem("\u041a\u043e\u043d\u0442\u0430\u043a\u0442\u044b", Routes.Contacts, Icons.Outlined.Call),
        DrawerItem("\u041d\u0430\u0441\u0442\u0440\u043e\u0439\u043a\u0430 \u0441\u043b\u043e\u0432", Routes.WordSettings, Icons.Outlined.Settings),
        DrawerItem("\u041d\u0430\u0441\u0442\u0440\u043e\u0439\u043a\u0430 \u0437\u0432\u0443\u043a\u043e\u0432", Routes.SoundSettings, Icons.AutoMirrored.Outlined.VolumeUp),
        DrawerItem("\u041f\u0440\u043e\u0444\u0438\u043b\u044c", Routes.Profile, Icons.Outlined.Person)
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val drawerEnabled = currentRoute in setOf(
        Routes.Home,
        Routes.HearingTest,
        Routes.Audio,
        Routes.Situations,
        Routes.Calendar,
        Routes.Contacts,
        Routes.WordSettings,
        Routes.SoundSettings,
        Routes.Profile
    )

    val onOpenDrawer: () -> Unit = {
        if (drawerEnabled) scope.launch { drawerState.open() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerEnabled,
        drawerContent = {
            DrawerContent(
                items = items,
                currentRoute = currentRoute,
                onNavigate = { route ->
                    scope.launch { drawerState.close() }
                    navController.navigate(route) { launchSingleTop = true }
                }
            )
        }
    ) {
        AppNavHost(
            navController = navController,
            onOpenDrawer = onOpenDrawer,
            startDestination = start,
            openActiveCallRequests = openActiveCallRequests
        )
    }
}

@Composable
private fun DrawerContent(
    items: List<DrawerItem>,
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxHeight()
            .width(320.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        listOf(MaterialTheme.colorScheme.primary, Color(0xFF2F2448))
                    )
                )
                .padding(top = 26.dp, start = 16.dp, end = 16.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f),
                modifier = Modifier.size(64.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            items.forEach { item ->
                val selected = currentRoute == item.route
                NavigationDrawerItem(
                    label = {
                        androidx.compose.material3.Text(
                            text = item.title,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = if (selected) 1f else 0.82f)
                        )
                    },
                    selected = selected,
                    onClick = { onNavigate(item.route) },
                    icon = {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = if (selected) 1f else 0.78f)
                        )
                    },
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.24f),
                        unselectedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
