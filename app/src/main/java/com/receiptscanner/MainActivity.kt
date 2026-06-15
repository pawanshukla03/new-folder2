package com.receiptscanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.receiptscanner.ui.camera.CameraScreen
import com.receiptscanner.ui.history.HistoryScreen
import com.receiptscanner.ui.home.HomeScreen
import com.receiptscanner.ui.navigation.Routes
import com.receiptscanner.ui.processing.ProcessingScreen
import com.receiptscanner.ui.results.ResultsScreen
import com.receiptscanner.ui.theme.ReceiptScannerTheme
import kotlinx.coroutines.launch

/**
 * Single-activity host for Compose navigation + Snackbar errors (permissions, OCR, PDF).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ReceiptScannerTheme {
                val navController = rememberNavController()
                val snackbarHostState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                ) { padding ->
                    NavHost(
                        navController = navController,
                        startDestination = Routes.Home,
                        modifier = Modifier.padding(padding),
                    ) {
                        composable(Routes.Home) { HomeScreen(navController) }
                        composable(Routes.Processing) {
                            ProcessingScreen(navController) { message ->
                                scope.launch { snackbarHostState.showSnackbar(message) }
                            }
                        }
                        composable(Routes.Results) {
                            ResultsScreen(navController, snackbarHostState)
                        }
                        composable(Routes.Camera) { CameraScreen(navController) }
                        composable(Routes.History) { HistoryScreen(navController) }
                    }
                }
            }
        }
    }
}
