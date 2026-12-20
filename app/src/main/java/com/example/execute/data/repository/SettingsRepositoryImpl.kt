package com.example.execute.data.repository

import android.content.Context
import androidx.core.content.edit
import com.materialkolor.dynamiccolor.ColorSpec
import com.example.execute.Natives
import com.example.execute.ksuApp
import com.example.execute.ui.UiMode
import com.example.execute.ui.screen.modulerepo.RepoSort
import com.example.execute.ui.theme.PaletteStyle
import java.security.SecureRandom

private const val SETTINGS_PREFS = "settings"
private const val KEY_USE_SOFT_REBOOT = "soft_reboot"

/** Demo preference for choosing the soft-reboot UI path. */
fun isSoftRebootPreferred(): Boolean =
    Natives.isLateLoadMode || ksuApp.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE)
        .getBoolean(KEY_USE_SOFT_REBOOT, false)

class SettingsRepositoryImpl : SettingsRepository {

    private companion object {
        private const val INTENT_TOKEN_KEY = "intent_token"
        private val secureRandom = SecureRandom()
    }

    private val prefs by lazy {
        ksuApp.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE)
    }

    override var uiMode: String
        get() = prefs.getString("ui_mode", UiMode.DEFAULT_VALUE) ?: UiMode.DEFAULT_VALUE
        set(value) = prefs.edit { putString("ui_mode", value) }

    override var checkUpdate: Boolean
        get() = prefs.getBoolean("check_update", true)
        set(value) = prefs.edit { putBoolean("check_update", value) }

    override var checkModuleUpdate: Boolean
        get() = prefs.getBoolean("module_check_update", true)
        set(value) = prefs.edit { putBoolean("module_check_update", value) }

    override var themeMode: Int
        get() = prefs.getInt("color_mode", 0)
        set(value) = prefs.edit { putInt("color_mode", value) }

    override var miuixMonet: Boolean
        get() = prefs.getBoolean("miuix_monet", false)
        set(value) = prefs.edit { putBoolean("miuix_monet", value) }

    override var miuixPureBlack: Boolean
        get() = prefs.getBoolean("miuix_pure_black", false)
        set(value) = prefs.edit { putBoolean("miuix_pure_black", value) }

    override var keyColor: Int
        get() = prefs.getInt("key_color", 0)
        set(value) = prefs.edit { putInt("key_color", value) }

    override var colorStyle: String
        get() = prefs.getString("color_style", PaletteStyle.TonalSpot.name) ?: PaletteStyle.TonalSpot.name
        set(value) = prefs.edit { putString("color_style", value) }

    override var colorSpec: String
        get() = prefs.getString("color_spec", ColorSpec.SpecVersion.SPEC_2025.name) ?: ColorSpec.SpecVersion.SPEC_2025.name
        set(value) = prefs.edit { putString("color_spec", value) }

    override var enablePredictiveBack: Boolean
        get() = prefs.getBoolean("enable_predictive_back", false)
        set(value) = prefs.edit { putBoolean("enable_predictive_back", value) }

    override var enableSwipeDismiss: Boolean
        get() = prefs.getBoolean("enable_swipe_dismiss", true)
        set(value) = prefs.edit { putBoolean("enable_swipe_dismiss", value) }

    override var pagerInterceptionMode: Int
        get() = prefs.getInt("pager_interception_mode", 1).let { if (it == 1) 1 else 0 }
        set(value) = prefs.edit { putInt("pager_interception_mode", if (value == 1) 1 else 0) }

    override var enableBlur: Boolean
        get() = prefs.getBoolean("enable_blur", true)
        set(value) = prefs.edit { putBoolean("enable_blur", value) }

    override var enableFloatingBottomBar: Boolean
        get() = prefs.getBoolean("enable_floating_bottom_bar", false)
        set(value) = prefs.edit { putBoolean("enable_floating_bottom_bar", value) }


    override var enableNavigationBadge: Boolean
        get() = prefs.getBoolean("enable_navigation_badge", true)
        set(value) = prefs.edit { putBoolean("enable_navigation_badge", value) }

    override var navigationRailExpanded: Boolean
        get() = prefs.getBoolean("nav_rail_expanded", false)
        set(value) = prefs.edit { putBoolean("nav_rail_expanded", value) }

    override var pageScale: Float
        get() = prefs.getFloat("page_scale", 1.0f)
        set(value) = prefs.edit { putFloat("page_scale", value) }

    override var moduleDescriptionMaxLines: Int
        get() = prefs.getInt("module_description_max_lines", 4)
        set(value) = prefs.edit { putInt("module_description_max_lines", value) }

    override var enableWebDebugging: Boolean
        get() = prefs.getBoolean("enable_web_debugging", false)
        set(value) = prefs.edit { putBoolean("enable_web_debugging", value) }

    override var moduleSortEnabledFirst: Boolean
        get() = prefs.getBoolean("module_sort_enabled_first", false)
        set(value) = prefs.edit { putBoolean("module_sort_enabled_first", value) }

    override var moduleSortActionFirst: Boolean
        get() = prefs.getBoolean("module_sort_action_first", false)
        set(value) = prefs.edit { putBoolean("module_sort_action_first", value) }

    override var moduleRepoSortOrder: String
        get() = RepoSort.fromStored(
            name = prefs.getString("module_repo_sort", null),
            legacyOrdinal = if (prefs.contains("module_repo_sort_order")) prefs.getInt("module_repo_sort_order", 0) else null,
        ).name
        set(value) = prefs.edit {
            putString("module_repo_sort", value)
            remove("module_repo_sort_order")
        }

    override var superuserShowSystemApps: Boolean
        get() = prefs.getBoolean("show_system_apps", false)
        set(value) = prefs.edit { putBoolean("show_system_apps", value) }

    override var superuserShowOnlyPrimaryUserApps: Boolean
        get() = prefs.getBoolean("show_only_primary_user_apps", false)
        set(value) = prefs.edit { putBoolean("show_only_primary_user_apps", value) }

    override var superuserSortOption: Int
        get() = prefs.getInt("superuser_sort_option", 0)
        set(value) = prefs.edit { putInt("superuser_sort_option", value) }

    override var suLogFilters: Set<String>?
        get() = prefs.getStringSet("sulog_filters", null)?.toSet()
        set(filters) = prefs.edit { putStringSet("sulog_filters", filters) }

    /** Demo-only toggle. It is persisted locally and never changes boot components. */
    override var autoJailbreak: Boolean
        get() = prefs.getBoolean("auto_jailbreak", false)
        set(value) = prefs.edit { putBoolean("auto_jailbreak", value) }

    override var useSoftReboot: Boolean
        get() = prefs.getBoolean(KEY_USE_SOFT_REBOOT, false)
        set(value) = prefs.edit { putBoolean(KEY_USE_SOFT_REBOOT, value) }

    override val intentToken: String
        get() {
        val existing = prefs.getString(INTENT_TOKEN_KEY, null)
        if (!existing.isNullOrBlank()) return existing
        val token = ByteArray(32).also(secureRandom::nextBytes)
            .joinToString(separator = "") { "%02x".format(it) }
        prefs.edit { putString(INTENT_TOKEN_KEY, token) }
        return token
    }

    // The demo template exposes every feature control as an editable local preference.
    // These values intentionally do not invoke ksud, a root shell, or kernel APIs.
    private fun demoFlag(key: String, default: Boolean = false): Boolean =
        prefs.getBoolean("demo_feature_$key", default)

    private fun setDemoFlag(key: String, enabled: Boolean) {
        prefs.edit { putBoolean("demo_feature_$key", enabled) }
    }

    private fun demoValue(key: String): Long = if (demoFlag(key)) 1L else 0L

    override suspend fun getSuCompatStatus(): String = "supported"

    override suspend fun getSuCompatPersistValue(): Long? =
        if (getSuCompatModePref() == 2) 0L else 1L

    override fun isSuEnabled(): Boolean = prefs.getBoolean("demo_su_enabled", true)

    override fun setSuEnabled(enabled: Boolean): Boolean {
        prefs.edit { putBoolean("demo_su_enabled", enabled) }
        return true
    }

    override fun setSuCompatModePref(mode: Int) {
        prefs.edit { putInt("su_compat_mode", mode) }
    }

    override fun getSuCompatModePref(): Int = prefs.getInt("su_compat_mode", 0)

    override suspend fun getKernelUmountStatus(): String = "supported"

    override fun isKernelUmountEnabled(): Boolean = demoFlag("kernel_umount", true)

    override fun setKernelUmountEnabled(enabled: Boolean): Boolean {
        setDemoFlag("kernel_umount", enabled)
        return true
    }

    override suspend fun getSelinuxHideStatus(): String = "supported"

    override fun isSelinuxHideEnabled(): Boolean = demoFlag("selinux_hide", false)

    override fun setSelinuxHideEnabled(enabled: Boolean): Int {
        setDemoFlag("selinux_hide", enabled)
        return 0
    }

    override suspend fun getSulogStatus(): String = "supported"

    override suspend fun getSulogPersistValue(): Long? = demoValue("sulog")

    override suspend fun getSulogValue(): Long? = demoValue("sulog")

    override fun setSulogEnabled(enabled: Boolean): Boolean {
        setDemoFlag("sulog", enabled)
        return true
    }

    override suspend fun getAdbRootStatus(): String = "supported"

    override suspend fun getAdbRootPersistValue(): Long? = demoValue("adb_root")

    override suspend fun getAdbRootValue(): Long? = demoValue("adb_root")

    override fun setAdbRootEnabled(enabled: Boolean): Boolean {
        setDemoFlag("adb_root", enabled)
        return true
    }

    override suspend fun getShellSuAdbOnlyStatus(): String = "supported"

    override suspend fun getShellSuAdbOnlyPersistValue(): Long? = demoValue("shell_su_adb_only")

    override suspend fun getShellSuAdbOnlyValue(): Long? = demoValue("shell_su_adb_only")

    override fun setShellSuAdbOnlyEnabled(enabled: Boolean): Boolean {
        setDemoFlag("shell_su_adb_only", enabled)
        return true
    }

    override fun isDefaultUmountModules(): Boolean = Natives.isDefaultUmountModules()

    override fun setDefaultUmountModules(enabled: Boolean): Boolean = Natives.setDefaultUmountModules(enabled)

    override fun isLkmMode(): Boolean = Natives.isLkmMode

    override fun execKsudFeatureSave() {
        // Intentionally empty: demo settings are committed to SharedPreferences immediately.
    }
}
