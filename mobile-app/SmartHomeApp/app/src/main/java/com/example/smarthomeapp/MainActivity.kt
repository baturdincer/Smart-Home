package com.example.smarthomeapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smarthomeapp.ui.theme.HomeScreen
import com.example.smarthomeapp.ui.theme.RoomDetailScreen
import com.example.smarthomeapp.viewmodel.HomeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val navController = rememberNavController()
            val viewModel: HomeViewModel = viewModel() // ViewModel tüm uygulama ömrünce yaşar

            NavHost(navController = navController, startDestination = "home") {
                // 1. Ana Sayfa
                composable("home") {
                    HomeScreen(navController, viewModel)
                }

                // 2. Oda Detay Sayfası (roomId parametre alır)
                composable("room/{roomId}") { backStackEntry ->
                    val roomId = backStackEntry.arguments?.getString("roomId") ?: return@composable
                    RoomDetailScreen(navController, viewModel, roomId)
                }
            }
        }
    }
}