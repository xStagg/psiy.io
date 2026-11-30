@file:OptIn(ExperimentalMaterial3Api::class)

package com.thomas.cuisine.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.thomas.cuisine.R

@Composable
fun AppRoot(vm: AppViewModel = viewModel()) {
    val nav = rememberNavController()
    val snack = remember { SnackbarHostState() }
    val msg by vm.message.collectAsState()
    LaunchedEffect(msg) {
        msg?.let {
            snack.showSnackbar(it)
            vm.clearMessage()
        }
    }

    val ctx = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val tabs = listOf(
        Triple("recipes", "Recettes", R.drawable.ic_tab_recipes),
        Triple("shopping", "Courses", R.drawable.ic_tab_shopping),
        Triple("fridge", "Frigo", R.drawable.ic_tab_fridge),
        Triple("stats", "Stats", R.drawable.ic_tab_stats),
        Triple("goals", "Objectifs", R.drawable.ic_tab_goals)
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            if (tabs.any { it.first == route }) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    tabs.forEach { (r, label, iconRes) ->
                        NavigationBarItem(
                            selected = route == r,
                            onClick = {
                                nav.navigate(r) {
                                    popUpTo("recipes") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(painterResource(iconRes), contentDescription = label) },
                            label = { Text(label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.secondary,
                                unselectedTextColor = MaterialTheme.colorScheme.secondary
                            )
                        )
                    }
                }
            }
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            NavHost(nav, startDestination = "recipes") {
                composable("recipes") {
                    RecipesScreen(
                        vm,
                        onOpen = { nav.navigate("recipe/$it") },
                        onNew = { nav.navigate("recipe_edit/new") }
                    )
                }
                composable("recipe/{id}") { e ->
                    val rid = e.arguments?.getString("id") ?: ""
                    RecipeDetailScreen(
                        vm, rid,
                        onBack = { nav.popBackStack() },
                        onEdit = { nav.navigate("recipe_edit/$rid") }
                    )
                }
                composable("recipe_edit/{id}") { e ->
                    val rid = e.arguments?.getString("id")?.takeIf { it != "new" }
                    RecipeEditScreen(
                        vm, rid,
                        onDone = { nav.popBackStack() },
                        onDeleted = { nav.popBackStack("recipes", false) }
                    )
                }
                composable("shopping") { ShoppingScreen(vm) }
                composable("fridge") { FridgeScreen(vm) }
                composable("stats") { StatsScreen(vm) }
                composable("goals") { GoalsScreen(vm) { nav.navigate("history") } }
                composable("history") { HistoryScreen(vm) { nav.popBackStack() } }
            }
        }
    }
}