package com.example.execute.ui.viewmodel

import android.os.Build
import android.content.Context
import android.content.SharedPreferences
import android.system.Os
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.execute.KernelVersion
import com.example.execute.ksuApp
import com.example.execute.ui.screen.home.HomeUiState
import com.example.execute.ui.screen.home.SystemInfo
import com.example.execute.ui.screen.home.getManagerVersion
import com.example.execute.ui.util.module.LatestVersionInfo
import com.example.execute.ui.util.AppUpdateChecker
import com.example.execute.ui.util.resolveDeviceName

class HomeViewModel : ViewModel() {

    // Show the normal working card without a late-load mode label.
    private val settingsPrefs = ksuApp.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val settingsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "check_update") {
            val enabled = isUpdateCheckEnabled()
            _uiState.update { it.copy(checkUpdateEnabled = enabled) }
            if (enabled) refreshUpdateInfo() else _uiState.update { it.copy(latestVersionInfo = LatestVersionInfo()) }
        }
    }

    private val _uiState = MutableStateFlow(buildState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        settingsPrefs.registerOnSharedPreferenceChangeListener(settingsListener)
        if (isUpdateCheckEnabled()) refreshUpdateInfo()
    }

    override fun onCleared() {
        settingsPrefs.unregisterOnSharedPreferenceChangeListener(settingsListener)
        super.onCleared()
    }

    fun refresh() {
        viewModelScope.launch {
            val baseState = withContext(Dispatchers.IO) { buildState() }
            _uiState.update { baseState }
            if (isUpdateCheckEnabled()) refreshUpdateInfo()
        }
    }

    private fun isUpdateCheckEnabled(): Boolean = settingsPrefs.getBoolean("check_update", true)

    private fun refreshUpdateInfo() {
        viewModelScope.launch {
            val latest = withContext(Dispatchers.IO) { AppUpdateChecker.fetchLatest() } ?: return@launch
            if (!isUpdateCheckEnabled()) return@launch
            _uiState.update { state ->
                state.copy(
                    checkUpdateEnabled = true,
                    latestVersionInfo = LatestVersionInfo(
                        versionCode = latest.versionCode,
                        downloadUrl = latest.downloadUrl,
                        changelog = latest.changelog,
                    ),
                )
            }
        }
    }

    private fun buildState(): HomeUiState {
        // Build the normal working presentation state without probing a KernelSU installation.
        val kernelVersion = KernelVersion(6, 6, 0)
        val managerUAPIVersion = 5
        val managerVersion = getManagerVersion(ksuApp)

        // Deliberately disconnected from official KernelSU; these fields are presentation-only.
        // Keep the working-card version tied to the installed manager package version.
        // This mirrors upstream's single version source instead of hard-coding a UI value.
        val ksuVersion = managerVersion.versionCode.toInt()
        val kernelUAPIVersion = 5
        // Keep the original LKM working-mode badge, but never mark it as bundled/embedded LKM.
        val lkmMode: Boolean? = true

        return HomeUiState(
            kernelVersion = kernelVersion,
            ksuVersion = ksuVersion,
            lkmMode = lkmMode,
            isLkmBundled = false,
            isManager = true,
            isManagerPrBuild = false,
            isKernelPrBuild = false,
            requiresNewKernel = false,
            requiresNewManager = false,
            kernelUAPIVersion = kernelUAPIVersion,
            managerUAPIVersion = managerUAPIVersion,
            isRootAvailable = true,
            isSafeMode = false,
            isLateLoadMode = false,
            checkUpdateEnabled = isUpdateCheckEnabled(),
            latestVersionInfo = LatestVersionInfo(),
            currentManagerVersionCode = managerVersion.versionCode,
            systemInfo = SystemInfo(
                kernelVersion = Os.uname().release,
                managerVersion = "${managerVersion.versionName}(${managerVersion.versionCode}-${managerUAPIVersion})",
                deviceModel = resolveDeviceName(),
                fingerprint = Build.FINGERPRINT,
                selinuxStatus = "Enforcing",
                seccompStatus = runCatching {
                    Os.prctl(21 /* PR_GET_SECCOMP */, 0, 0, 0, 0)
                }.getOrDefault(-1),
            ),
        )
    }
}
