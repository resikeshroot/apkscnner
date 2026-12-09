package com.assetinventory.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.assetinventory.app.ui.assets.AssetsScreen
import com.assetinventory.app.ui.assets.AssetsViewModel
import com.assetinventory.app.ui.scan.ScanScreen
import com.assetinventory.app.ui.scan.ScanViewModel
import com.assetinventory.app.ui.theme.AssetInventoryTheme
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    Scan("Scan"),
    Assets("Assets")
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = (application as AssetInventoryApp).repository

        setContent {
            AssetInventoryTheme {
                AssetInventoryRoot(
                    scanViewModel = viewModel(factory = ScanViewModel.factory(repository)),
                    assetsViewModel = viewModel(factory = AssetsViewModel.factory(repository))
                )
            }
        }
    }
}

@Composable
private fun AssetInventoryRoot(
    scanViewModel: ScanViewModel,
    assetsViewModel: AssetsViewModel
) {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.Scan) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val showSnackbar: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == AppTab.Scan,
                    onClick = { selectedTab = AppTab.Scan },
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = "Scan"
                        )
                    },
                    label = { Text(AppTab.Scan.label) }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.Assets,
                    onClick = { selectedTab = AppTab.Assets },
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Inventory2,
                            contentDescription = "Assets"
                        )
                    },
                    label = { Text(AppTab.Assets.label) }
                )
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            AppTab.Scan -> ScanScreen(
                viewModel = scanViewModel,
                onShowSnackbar = showSnackbar,
                modifier = Modifier.padding(innerPadding)
            )
            AppTab.Assets -> AssetsScreen(
                viewModel = assetsViewModel,
                onShowSnackbar = showSnackbar,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
