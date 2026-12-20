package com.example.execute.ui.screen.superuser

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.execute.ui.LocalUiMode
import com.example.execute.ui.UiMode
import com.example.execute.ui.component.SearchStatus
import com.example.execute.ui.navigation3.Navigator
import com.example.execute.ui.navigation3.Route
import com.example.execute.ui.viewmodel.SuperUserViewModel
import kotlinx.coroutines.delay

private const val XIAOMI_INSTALLED_APPS_PERMISSION =
    "com.android.permission.GET_INSTALLED_APPS"

/**
 * MIUI / HyperOS adds a runtime permission gate on top of QUERY_ALL_PACKAGES.
 * Only request it when the permission is actually defined by the installed system
 * and the device is from the Xiaomi / Redmi / POCO family.
 */
private fun supportsXiaomiInstalledAppsPermission(context: Context): Boolean {
    val permissionInfo = try {
        context.packageManager.getPermissionInfo(XIAOMI_INSTALLED_APPS_PERMISSION, 0)
    } catch (_: PackageManager.NameNotFoundException) {
        return false
    } catch (_: RuntimeException) {
        return false
    }

    val manufacturer = Build.MANUFACTURER.orEmpty()
    val brand = Build.BRAND.orEmpty()
    val isXiaomiFamily = manufacturer.equals("Xiaomi", ignoreCase = true) ||
        manufacturer.equals("Redmi", ignoreCase = true) ||
        manufacturer.equals("POCO", ignoreCase = true) ||
        brand.equals("Xiaomi", ignoreCase = true) ||
        brand.equals("Redmi", ignoreCase = true) ||
        brand.equals("POCO", ignoreCase = true)

    return isXiaomiFamily || permissionInfo.packageName == "com.lbe.security.miui"
}

private fun hasXiaomiInstalledAppsPermission(context: Context): Boolean {
    if (!supportsXiaomiInstalledAppsPermission(context)) return true
    return ContextCompat.checkSelfPermission(
        context,
        XIAOMI_INSTALLED_APPS_PERMISSION,
    ) == PackageManager.PERMISSION_GRANTED
}

@Composable
fun SuperUserPager(
    navigator: Navigator,
    bottomInnerPadding: Dp,
    isCurrentPage: Boolean = true,
) {
    val viewModel = viewModel<SuperUserViewModel>()
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var permissionLaunchInFlight by rememberSaveable { mutableStateOf(false) }
    val latestIsCurrentPage by rememberUpdatedState(isCurrentPage)
    val initialResumeHandled = rememberSaveable { mutableStateOf(false) }

    val installedAppsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        permissionLaunchInFlight = false
        // Refresh after either grant or denial so the UI reflects the current system state.
        viewModel.loadAppList(force = true)
    }

    LaunchedEffect(isCurrentPage) {
        if (isCurrentPage) {
            viewModel.initializePreferences()

            // Check independently of hasLoaded: a cached/partial list must not hide the prompt.
            if (!hasXiaomiInstalledAppsPermission(context) && !permissionLaunchInFlight) {
                permissionLaunchInFlight = true
                // Wait until the pager has settled before displaying the system permission UI.
                delay(250)
                installedAppsPermissionLauncher.launch(XIAOMI_INSTALLED_APPS_PERMISSION)
            } else if (!viewModel.uiState.value.isRefreshing) {
                viewModel.loadAppList(force = true)
            }
        } else if (!uiState.searchStatus.isCollapsed()) {
            viewModel.updateSearchStatus(
                uiState.searchStatus.copy(
                    searchText = "",
                    current = SearchStatus.Status.COLLAPSED,
                )
            )
        }
    }

    LifecycleResumeEffect(Unit) {
        if (initialResumeHandled.value && latestIsCurrentPage) {
            val state = viewModel.uiState.value
            if (!state.isRefreshing && !permissionLaunchInFlight) {
                if (!hasXiaomiInstalledAppsPermission(context)) {
                    permissionLaunchInFlight = true
                    installedAppsPermissionLauncher.launch(XIAOMI_INSTALLED_APPS_PERMISSION)
                } else if (!state.hasLoaded) {
                    viewModel.initializePreferences()
                    viewModel.loadAppList(force = true)
                } else if (viewModel.isNeedRefresh) {
                    viewModel.loadAppList(resort = false)
                }
            }
        }
        initialResumeHandled.value = true
        onPauseOrDispose {}
    }

    val onSearchTextChange: (String) -> Unit = viewModel::updateSearchText
    val onToggleShowSystemApps: () -> Unit = { viewModel.toggleShowSystemApps() }
    val onToggleShowOnlyPrimaryUserApps: () -> Unit = { viewModel.toggleShowOnlyPrimaryUserApps() }
    val onOpenProfile: (GroupedApps) -> Unit = { group ->
        navigator.push(Route.AppProfile(group.uid))
        viewModel.markNeedRefresh()
    }
    val actions = SuperUserActions(
        onRefresh = { viewModel.loadAppList(force = true) },
        onOpenSulog = { navigator.push(Route.Sulog) },
        onSearchTextChange = onSearchTextChange,
        onSearchStatusChange = viewModel::updateSearchStatus,
        onClearSearch = { onSearchTextChange("") },
        onToggleShowSystemApps = onToggleShowSystemApps,
        onToggleShowOnlyPrimaryUserApps = onToggleShowOnlyPrimaryUserApps,
        onUpdateSortConfig = { viewModel.updateSortConfig(it) },
        onOpenProfile = onOpenProfile,
    )

    when (LocalUiMode.current) {
        UiMode.Miuix -> SuperUserPagerMiuix(
            uiState = uiState,
            actions = actions,
            bottomInnerPadding = bottomInnerPadding,
        )

        UiMode.Material -> SuperUserPagerMaterial(
            uiState = uiState,
            actions = actions,
            bottomInnerPadding = bottomInnerPadding,
        )
    }
}
