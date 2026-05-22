package com.example.lr3.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.lr3.ui.CharacterViewModel
import com.example.lr3.ui.screens.CharacterDetailScreen
import com.example.lr3.ui.screens.CharacterListScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val viewModel: CharacterViewModel = viewModel()

    NavHost(navController = navController, startDestination = "list") {

        composable("list") {
            CharacterListScreen(
                uiState = viewModel.uiState,
                searchQuery = viewModel.searchQuery,
                selectedStatus = viewModel.selectedStatus,
                onSearchChange = viewModel::onSearchChange,
                onStatusChange = viewModel::onStatusChange,
                onCharacterClick = { id -> navController.navigate("detail/$id") },
                onRetry = viewModel::retry,
                onLoadMore = viewModel::loadNextPage
            )
        }

        composable(
            route = "detail/{characterId}",
            arguments = listOf(navArgument("characterId") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("characterId") ?: return@composable

            LaunchedEffect(id) {
                viewModel.loadCharacter(id)
            }

            CharacterDetailScreen(
                uiState = viewModel.detailState,
                onRetry = { viewModel.loadCharacter(id) },
                onBack = { navController.navigateUp() }
            )
        }
    }
}