package com.example.execute

import android.os.Parcelable
import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable
import com.example.execute.Natives.Profile.RootProfileFlag

/**
 * @author weishu
 * @date 2022/12/8.
 */
object Natives {
    // minimal supported kernel version
    // 10915: allowlist breaking change, add app profile
    // 10931: app profile struct add 'version' field
    // 10946: add capabilities
    // 10977: change groups_count and groups to avoid overflow write
    // 11071: Fix the issue of failing to set a custom SELinux type.
    // 12143: breaking: new supercall impl
    // 32310: new get_allow_list ioctl
    // 32336: new set_sepolicy ioctl
    // 32377: add set_init_pgrp ioctl
    // 32513: add uapi version
    const val MINIMAL_SUPPORTED_KERNEL = 32513

    const val KERNEL_SU_DOMAIN = "u:r:ksu:s0"

    const val ROOT_UID = 0
    const val ROOT_GID = 0

    val version: Int get() = BuildConfig.VERSION_CODE

    val isSafeMode: Boolean get() = false

    val isLkmMode: Boolean get() = false

    val isLkmBundled: Boolean get() = false

    val isLateLoadMode: Boolean get() = false

    val isManager: Boolean get() = true

    val isPrBuild: Boolean get() = false

    fun uidShouldUmount(uid: Int): Boolean = false

    /**
     * Get the profile of the given package.
     * @param key usually the package name
     * @return return null if failed.
     */
    private const val PROFILE_PREFS = "superuser_profiles"
    private const val PROFILE_PREFIX = "profile::"

    private fun profilePrefs() =
        ksuApp.getSharedPreferences(PROFILE_PREFS, android.content.Context.MODE_PRIVATE)

    private fun profileKey(name: String, field: String) = "$PROFILE_PREFIX$name::$field"

    private fun List<Int>.toStoredString(): String = joinToString(",")

    private fun String?.toIntList(): List<Int> =
        this?.takeIf { it.isNotBlank() }
            ?.split(',')
            ?.mapNotNull { it.toIntOrNull() }
            ?: emptyList()

    fun getAppProfile(key: String?, uid: Int): Profile {
        val name = key.orEmpty()
        if (name.isEmpty()) return Profile(name, uid)

        val prefs = profilePrefs()
        val exists = prefs.contains(profileKey(name, "allowSu"))
        if (!exists) return Profile(name, uid)

        val storedUid = prefs.getInt(profileKey(name, "currentUid"), uid)
        return Profile(
            name = name,
            currentUid = if (uid != 0 && storedUid != uid) uid else storedUid,
            allowSu = prefs.getBoolean(profileKey(name, "allowSu"), false),
            rootUseDefault = prefs.getBoolean(profileKey(name, "rootUseDefault"), true),
            rootTemplate = prefs.getString(profileKey(name, "rootTemplate"), null),
            uid = prefs.getInt(profileKey(name, "uid"), ROOT_UID),
            gid = prefs.getInt(profileKey(name, "gid"), ROOT_GID),
            groups = prefs.getString(profileKey(name, "groups"), null).toIntList(),
            capabilities = prefs.getString(profileKey(name, "capabilities"), null).toIntList(),
            context = prefs.getString(profileKey(name, "context"), KERNEL_SU_DOMAIN) ?: KERNEL_SU_DOMAIN,
            namespace = prefs.getInt(profileKey(name, "namespace"), Profile.Namespace.INHERITED.ordinal),
            nonRootUseDefault = prefs.getBoolean(profileKey(name, "nonRootUseDefault"), true),
            umountModules = prefs.getBoolean(profileKey(name, "umountModules"), true),
            rules = prefs.getString(profileKey(name, "rules"), "") ?: "",
            flags = prefs.getLong(profileKey(name, "flags"), FLAG_KSU_NO_NEW_PRIVS),
        )
    }

    fun setAppProfile(profile: Profile?): Boolean {
        if (profile == null || profile.name.isEmpty()) return false
        val name = profile.name
        return profilePrefs().edit()
            .putInt(profileKey(name, "currentUid"), profile.currentUid)
            .putBoolean(profileKey(name, "allowSu"), profile.allowSu)
            .putBoolean(profileKey(name, "rootUseDefault"), profile.rootUseDefault)
            .putString(profileKey(name, "rootTemplate"), profile.rootTemplate)
            .putInt(profileKey(name, "uid"), profile.uid)
            .putInt(profileKey(name, "gid"), profile.gid)
            .putString(profileKey(name, "groups"), profile.groups.toStoredString())
            .putString(profileKey(name, "capabilities"), profile.capabilities.toStoredString())
            .putString(profileKey(name, "context"), profile.context)
            .putInt(profileKey(name, "namespace"), profile.namespace)
            .putBoolean(profileKey(name, "nonRootUseDefault"), profile.nonRootUseDefault)
            .putBoolean(profileKey(name, "umountModules"), profile.umountModules)
            .putString(profileKey(name, "rules"), profile.rules)
            .putLong(profileKey(name, "flags"), profile.flags)
            .commit()
    }

    /**
     * `su` compat mode can be disabled temporarily.
     *  0: disabled
     *  1: enabled
     *  negative : error
     */
    private var demoSuEnabled = true
    fun isSuEnabled(): Boolean = demoSuEnabled
    fun setSuEnabled(enabled: Boolean): Boolean { demoSuEnabled = enabled; return true }

    /**
     * Kernel module umount can be disabled temporarily.
     *  0: disabled
     *  1: enabled
     *  negative : error
     */
    private var demoKernelUmountEnabled = true
    fun isKernelUmountEnabled(): Boolean = demoKernelUmountEnabled
    fun setKernelUmountEnabled(enabled: Boolean): Boolean { demoKernelUmountEnabled = enabled; return true }

    /**
     * SELinux hide can be disabled temporarily.
     *  0: disabled
     *  1: enabled
     *  negative : error
     */
    private var demoSelinuxHideEnabled = false
    fun isSelinuxHideEnabled(): Boolean = demoSelinuxHideEnabled
    fun setSelinuxHideEnabled(enabled: Boolean): Int { demoSelinuxHideEnabled = enabled; return 0 }

    /**
     * Get the user name for the uid.
     */
    @Suppress("UNUSED_PARAMETER")
    fun getUserName(uid: Int): String? = null

    fun getSuperuserCount(): Int = profilePrefs().all
        .filterKeys { it.startsWith(PROFILE_PREFIX) && it.endsWith("::allowSu") }
        .values
        .count { it == true }

    private const val NON_ROOT_DEFAULT_PROFILE_KEY = "$"
    private const val NOBODY_UID = 9999

    fun setDefaultUmountModules(umountModules: Boolean): Boolean {
        Profile(
            NON_ROOT_DEFAULT_PROFILE_KEY,
            NOBODY_UID,
            false,
            umountModules = umountModules
        ).let {
            return setAppProfile(it)
        }
    }

    fun isDefaultUmountModules(): Boolean {
        getAppProfile(NON_ROOT_DEFAULT_PROFILE_KEY, NOBODY_UID).let {
            return it.umountModules
        }
    }

    val kernelUAPIVersion: Int get() = 5

    val managerUAPIVersion: Int get() = 5

    fun isFullFeatured(): Boolean = true

    @Keep
    @Immutable
    @Parcelize
    @Serializable
    data class Profile(
        // and there is a default profile for root and non-root
        val name: String,
        // current uid for the package, this is convivent for kernel to check
        // if the package name doesn't match uid, then it should be invalidated.
        val currentUid: Int = 0,

        // if this is true, kernel will grant root permission to this package
        val allowSu: Boolean = false,

        // these are used for root profile
        val rootUseDefault: Boolean = true,
        val rootTemplate: String? = null,
        val uid: Int = ROOT_UID,
        val gid: Int = ROOT_GID,
        val groups: List<Int> = mutableListOf(),
        val capabilities: List<Int> = mutableListOf(),
        val context: String = KERNEL_SU_DOMAIN,
        val namespace: Int = Namespace.INHERITED.ordinal,

        val nonRootUseDefault: Boolean = true,
        val umountModules: Boolean = true,
        var rules: String = "", // this field is save in ksud!!

        val flags: Long = FLAG_KSU_NO_NEW_PRIVS,
    ) : Parcelable {
        @Keep
        enum class RootProfileFlag(val display: String, val desc: Int) {
            NO_NEW_PRIVS(
                "NO_NEW_PRIVS",
                R.string.profile_flags_desc_no_new_privs
            )
        }

        enum class Namespace {
            INHERITED,
            GLOBAL,
            INDIVIDUAL,
        }

        constructor() : this("")
    }

    const val FLAG_KSU_NO_NEW_PRIVS = 1L
}

fun List<RootProfileFlag>.toRawFlags(): Long =
    fold(0L) { acc, flag -> acc.or(1L.shl(flag.ordinal)) }

fun List<RootProfileFlag>.toOrdinalList(): List<Int> =
    map { it.ordinal }

fun Long.toRootProfileFlags(): List<RootProfileFlag> =
    RootProfileFlag.entries.filter { 1L.shl(it.ordinal).and(this) != 0L }.toList()
