package com.example.execute.data.repository

import android.Manifest
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.example.execute.Natives
import com.example.execute.data.model.AppInfo
import com.example.execute.data.model.AppList
import com.example.execute.data.model.InstalledPackage
import com.example.execute.data.model.WEBVIEW_ZYGOTE_PROFILE_KEY
import com.example.execute.data.model.WEBVIEW_ZYGOTE_UID
import com.example.execute.ksuApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * PackageManager-backed application repository.
 *
 * The superuser screen is backed by packages visible to Android's PackageManager.
 * Per-app grant/profile switches are stored locally by Natives in SharedPreferences;
 * no root shell, KernelSU daemon, Binder service, or privileged package query is needed.
 */
class SuperUserRepositoryImpl : SuperUserRepository {

    override suspend fun getAppList(): Result<AppList> = withContext(Dispatchers.IO) {
        runCatching {
            // QUERY_ALL_PACKAGES is a normal install-time permission on Android 11+.
            // Declaring it in the manifest lets Android grant it automatically; it
            // does not have a runtime dialog or a user-facing toggle in Settings.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                ksuApp.checkSelfPermission(Manifest.permission.QUERY_ALL_PACKAGES) != PackageManager.PERMISSION_GRANTED
            ) {
                throw SecurityException(
                    "QUERY_ALL_PACKAGES is not granted. Verify the merged manifest and reinstall the updated APK."
                )
            }

            val pm = ksuApp.packageManager
            val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PackageManager.GET_META_DATA.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(PackageManager.GET_META_DATA)
            }

            val webUiPackages = mutableListOf<InstalledPackage>()
            val apps = mutableListOf<AppInfo>()
            val userIds = linkedSetOf<Int>()

            for (packageInfo in packages) {
                val applicationInfo = packageInfo.applicationInfo ?: continue
                val isResourceOverlay = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    applicationInfo.isResourceOverlay
                if ((applicationInfo.flags and ApplicationInfo.FLAG_HAS_CODE) == 0 && isResourceOverlay) {
                    continue
                }

                val installed = InstalledPackage(packageInfo, applicationInfo, pm)
                webUiPackages += installed

                val hasCode = (applicationInfo.flags and ApplicationInfo.FLAG_HAS_CODE) != 0
                if (!hasCode || applicationInfo.uid == WEBVIEW_ZYGOTE_UID) continue

                // Android assigns each user a 100000-UID range. This also keeps the
                // user filter useful on devices where PackageManager exposes profiles.
                userIds += applicationInfo.uid / 100_000
                apps += AppInfo(
                    label = installed.label,
                    packageInfo = packageInfo,
                    profile = Natives.getAppProfile(packageInfo.packageName, applicationInfo.uid),
                )
            }

            // Match the existing screen's special WebView Zygote profile row.
            val androidInfo = runCatching { pm.getApplicationInfo("android", 0) }.getOrNull()
            if (androidInfo != null) {
                val systemInfo = ApplicationInfo(androidInfo).apply { uid = WEBVIEW_ZYGOTE_UID }
                val placeholder = PackageInfo().apply {
                    packageName = ""
                    applicationInfo = systemInfo
                }
                apps += AppInfo(
                    label = "WebView Zygote",
                    packageInfo = placeholder,
                    profile = Natives.getAppProfile(WEBVIEW_ZYGOTE_PROFILE_KEY, WEBVIEW_ZYGOTE_UID),
                    profileKey = WEBVIEW_ZYGOTE_PROFILE_KEY,
                    special = true,
                )
            }

            if (userIds.isEmpty()) userIds += 0
            val sortedApps = apps.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            val sortedWebUiPackages = webUiPackages.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })

            Log.i("SuperUserRepository", "Loaded ${sortedApps.size} app profiles from PackageManager")
            AppList(sortedWebUiPackages, sortedApps, userIds.sorted())
        }
    }

    override suspend fun refreshProfiles(currentApps: List<AppInfo>): Result<List<AppInfo>> = withContext(Dispatchers.IO) {
        runCatching {
            currentApps.map { app ->
                app.copy(profile = Natives.getAppProfile(app.profileKey, app.uid))
            }
        }
    }
}
