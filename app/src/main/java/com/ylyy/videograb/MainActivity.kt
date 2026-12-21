package com.ylyy.videograb

import android.Manifest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ylyy.videograb.ui.AppViewModel
import com.ylyy.videograb.ui.screens.AuthorScreen
import com.ylyy.videograb.ui.screens.DownloadsScreen
import com.ylyy.videograb.ui.screens.HomeScreen
import com.ylyy.videograb.ui.screens.LocalScreen
import com.ylyy.videograb.ui.screens.PlatformScreen
import com.ylyy.videograb.ui.screens.PlayerScreen
import com.ylyy.videograb.ui.screens.SettingsScreen
import com.ylyy.videograb.ui.theme.VideoGrabTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            VideoGrabTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val vm: AppViewModel = viewModel(factory = AppViewModel.Factory(App.instance))
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val message by vm.message.collectAsStateWithLifecycle()

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    LaunchedEffect(Unit) {
        val wanted = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            wanted += Manifest.permission.POST_NOTIFICATIONS
            wanted += Manifest.permission.READ_MEDIA_VIDEO
        } else {
            @Suppress("DEPRECATION")
            wanted += Manifest.permission.READ_EXTERNAL_STORAGE
        }
        permissionLauncher.launch(wanted.toTypedArray())
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            NavHost(navController = navController, startDestination = "home") {
                composable("home") {
                    HomeScreen(
                        vm = vm,
                        onPlatform = { navController.navigate("platform/${it.id}") },
                        onDownloads = { navController.navigate("downloads") },
                        onLocal = { navController.navigate("local") },
                        onSettings = { navController.navigate("settings") },
                    )
                }
                composable("platform/{platformId}") { entry ->
                    PlatformScreen(
                        platformId = entry.arguments?.getString("platformId").orEmpty(),
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onAuthor = { navController.navigate("author/${Uri.encode(it)}") },
                    )
                }
                composable("author/{authorId}") { entry ->
                    AuthorScreen(
                        authorId = entry.arguments?.getString("authorId").orEmpty(),
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onPlay = { id, title ->
                            navController.navigate("player?videoId=${Uri.encode(id)}&title=${Uri.encode(title)}")
                        },
                    )
                }
                composable(
                    "player?videoId={videoId}&title={title}&uri={uri}",
                    arguments = listOf(
                        navArgument("videoId") { type = NavType.StringType; defaultValue = "" },
                        navArgument("title") { type = NavType.StringType; defaultValue = "" },
                        navArgument("uri") { type = NavType.StringType; defaultValue = "" },
                    ),
                ) { entry ->
                    PlayerScreen(
                        title = entry.arguments?.getString("title").orEmpty(),
                        initialUri = entry.arguments?.getString("uri").orEmpty(),
                        videoId = entry.arguments?.getString("videoId").orEmpty(),
                        vm = vm,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable("downloads") {
                    DownloadsScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onPlay = { id, title ->
                            navController.navigate("player?videoId=${Uri.encode(id)}&title=${Uri.encode(title)}")
                        },
                    )
                }
                composable("local") {
                    LocalScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onPlay = { uri, title ->
                            navController.navigate("player?title=${Uri.encode(title)}&uri=${Uri.encode(uri)}")
                        },
                    )
                }
                composable("settings") {
                    SettingsScreen(vm = vm, onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
