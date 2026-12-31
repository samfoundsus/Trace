package com.example.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.permission.CameraPermissionScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel
import com.example.ui.trace.TraceScreen
import com.example.ui.trace.TraceViewModel

object TraceRoutes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val ARG_IMAGE_ID = "imageId"
    const val ARG_PROJECT_ID = "projectId"

    const val PERMISSION = "permission?imageId={$ARG_IMAGE_ID}&projectId={$ARG_PROJECT_ID}"
    const val TRACE = "trace?imageId={$ARG_IMAGE_ID}&projectId={$ARG_PROJECT_ID}"

    fun permissionRoute(imageId: String = "", projectId: String = ""): String =
        "permission?imageId=$imageId&projectId=$projectId"

    fun traceRoute(imageId: String = "", projectId: String = ""): String =
        "trace?imageId=$imageId&projectId=$projectId"
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TraceNavHost(
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val motionScheme = MaterialTheme.motionScheme

    val navigateToTraceOrPermission = { imageId: String, projectId: String ->
        val hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasCameraPermission) {
            navController.navigate(TraceRoutes.traceRoute(imageId = imageId, projectId = projectId))
        } else {
            navController.navigate(TraceRoutes.permissionRoute(imageId = imageId, projectId = projectId))
        }
    }

    SharedTransitionLayout(modifier = modifier) {
        NavHost(
            navController = navController,
            startDestination = TraceRoutes.HOME,
            enterTransition = {
                fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) +
                    scaleIn(
                        initialScale = 0.94f,
                        animationSpec = motionScheme.defaultSpatialSpec()
                    )
            },
            exitTransition = {
                fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                    scaleOut(
                        targetScale = 0.97f,
                        animationSpec = motionScheme.defaultSpatialSpec()
                    )
            },
            popEnterTransition = {
                fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) +
                    scaleIn(
                        initialScale = 0.97f,
                        animationSpec = motionScheme.defaultSpatialSpec()
                    )
            },
            popExitTransition = {
                fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                    scaleOut(
                        targetScale = 0.94f,
                        animationSpec = motionScheme.defaultSpatialSpec()
                    )
            }
        ) {
            composable(route = TraceRoutes.HOME) {
                val homeViewModel: HomeViewModel = viewModel()
                HomeScreen(
                    viewModel = homeViewModel,
                    onOpenRecentTrace = { imageId ->
                        navigateToTraceOrPermission(imageId, "")
                    },
                    onOpenProjectTrace = { projectId ->
                        navigateToTraceOrPermission("", projectId)
                    },
                    onOpenSettings = {
                        navController.navigate(TraceRoutes.SETTINGS)
                    },
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable
                )
            }

            composable(route = TraceRoutes.SETTINGS) {
                val settingsViewModel: SettingsViewModel = viewModel()
                SettingsScreen(
                    viewModel = settingsViewModel,
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(
                route = TraceRoutes.PERMISSION,
                arguments = listOf(
                    navArgument(TraceRoutes.ARG_IMAGE_ID) {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument(TraceRoutes.ARG_PROJECT_ID) {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { backStackEntry ->
                val imageId = backStackEntry.arguments?.getString(TraceRoutes.ARG_IMAGE_ID).orEmpty()
                val projectId = backStackEntry.arguments?.getString(TraceRoutes.ARG_PROJECT_ID).orEmpty()
                CameraPermissionScreen(
                    onPermissionGranted = {
                        if (imageId.isNotBlank() || projectId.isNotBlank()) {
                            navController.navigate(
                                TraceRoutes.traceRoute(imageId = imageId, projectId = projectId)
                            ) {
                                popUpTo(TraceRoutes.HOME) { inclusive = false }
                            }
                        } else {
                            navController.popBackStack()
                        }
                    },
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(
                route = TraceRoutes.TRACE,
                arguments = listOf(
                    navArgument(TraceRoutes.ARG_IMAGE_ID) {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument(TraceRoutes.ARG_PROJECT_ID) {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { backStackEntry ->
                val imageId = backStackEntry.arguments?.getString(TraceRoutes.ARG_IMAGE_ID).orEmpty()
                val projectId = backStackEntry.arguments?.getString(TraceRoutes.ARG_PROJECT_ID).orEmpty()
                val traceViewModel: TraceViewModel = viewModel(
                    viewModelStoreOwner = backStackEntry,
                    factory = TraceViewModel.Factory
                )
                TraceScreen(
                    imageId = imageId,
                    projectId = projectId,
                    viewModel = traceViewModel,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable
                )
            }
        }
    }
}
