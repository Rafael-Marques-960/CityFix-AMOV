package pt.isec.a2024152576.cityfix.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import pt.isec.a2024152576.cityfix.R
import pt.isec.a2024152576.cityfix.ui.navigation.CategoriesRoute
import pt.isec.a2024152576.cityfix.ui.navigation.CitizensRoute
import pt.isec.a2024152576.cityfix.ui.navigation.DashboardRoute
import pt.isec.a2024152576.cityfix.ui.navigation.MyIncidentsRoute
import pt.isec.a2024152576.cityfix.ui.navigation.OperatorIncidentsRoute
import pt.isec.a2024152576.cityfix.ui.navigation.ProfileRoute
import pt.isec.a2024152576.cityfix.ui.navigation.PublicIncidentsRoute

private data class NavigationItem(
    val route: Any,
    val labelRes: Int,
    val icon: ImageVector,
    val isSelected: (destination: androidx.navigation.NavDestination?) -> Boolean
)

@Composable
private fun FloatingCapsuleBar(
    items: List<NavigationItem>,
    currentDestination: androidx.navigation.NavDestination?,
    navController: NavController,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.95f),
            shadowElevation = 10.dp,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .height(68.dp)
        ) {
            NavigationBar(
                containerColor = Color.Transparent,
                windowInsets = WindowInsets(0),
                modifier = Modifier.fillMaxSize()
            ) {
                items.forEach { item ->
                    val selected = item.isSelected(currentDestination)
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (!selected) {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = stringResource(item.labelRes)
                            )
                        },
                        label = { Text(stringResource(item.labelRes)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun OperatorBottomBar(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val items = listOf(
        NavigationItem(
            route = OperatorIncidentsRoute,
            labelRes = R.string.nav_operator_panel,
            icon = Icons.AutoMirrored.Filled.Assignment,
            isSelected = { it?.hasRoute<OperatorIncidentsRoute>() == true }
        ),
        NavigationItem(
            route = CitizensRoute,
            labelRes = R.string.nav_citizens,
            icon = Icons.Default.People,
            isSelected = { it?.hasRoute<CitizensRoute>() == true }
        ),
        NavigationItem(
            route = CategoriesRoute,
            labelRes = R.string.nav_categories,
            icon = Icons.Default.Category,
            isSelected = { it?.hasRoute<CategoriesRoute>() == true }
        ),
        NavigationItem(
            route = ProfileRoute,
            labelRes = R.string.nav_profile,
            icon = Icons.Default.Person,
            isSelected = { it?.hasRoute<ProfileRoute>() == true }
        )
    )

    FloatingCapsuleBar(
        items = items,
        currentDestination = currentDestination,
        navController = navController,
        modifier = modifier
    )
}

@Composable
fun CitizenBottomBar(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val items = listOf(
        NavigationItem(
            route = PublicIncidentsRoute,
            labelRes = R.string.nav_public_feed,
            icon = Icons.Default.Public,
            isSelected = { it?.hasRoute<PublicIncidentsRoute>() == true }
        ),
        NavigationItem(
            route = MyIncidentsRoute,
            labelRes = R.string.nav_my_incidents,
            icon = Icons.AutoMirrored.Filled.Assignment,
            isSelected = { it?.hasRoute<MyIncidentsRoute>() == true }
        ),
        NavigationItem(
            route = DashboardRoute,
            labelRes = R.string.nav_dashboard,
            icon = Icons.Default.BarChart,
            isSelected = { it?.hasRoute<DashboardRoute>() == true }
        ),
        NavigationItem(
            route = ProfileRoute,
            labelRes = R.string.nav_profile,
            icon = Icons.Default.Person,
            isSelected = { it?.hasRoute<ProfileRoute>() == true }
        )
    )

    FloatingCapsuleBar(
        items = items,
        currentDestination = currentDestination,
        navController = navController,
        modifier = modifier
    )
}

@Composable
fun AnonymousBottomBar(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val items = listOf(
        NavigationItem(
            route = DashboardRoute,
            labelRes = R.string.nav_dashboard,
            icon = Icons.Default.BarChart,
            isSelected = { it?.hasRoute<DashboardRoute>() == true }
        ),
        NavigationItem(
            route = PublicIncidentsRoute,
            labelRes = R.string.nav_public_feed,
            icon = Icons.Default.Public,
            isSelected = { it?.hasRoute<PublicIncidentsRoute>() == true }
        )
    )

    FloatingCapsuleBar(
        items = items,
        currentDestination = currentDestination,
        navController = navController,
        modifier = modifier
    )
}
