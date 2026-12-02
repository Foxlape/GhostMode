package com.ghostmode.app.system

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager

/** Reads the state of the work profile (managed profile) that device management or an app like Island sets up. */
object WorkProfile {

    /** `true` while a work profile exists and is paused ("quiet mode"), `false` if it is running or there is none. */
    fun isPaused(context: Context): Boolean {
        val userManager = context.getSystemService(UserManager::class.java) ?: return false
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        return try {
            userManager.userProfiles
                .filter { it != Process.myUserHandle() && isWorkProfile(launcherApps, it) }
                .any { userManager.isQuietModeEnabled(it) }
        } catch (_: SecurityException) {
            false
        }
    }

    /** From Android 12 on, other profiles such as Private Space are told apart; before, every other profile is work. */
    private fun isWorkProfile(launcherApps: LauncherApps?, user: UserHandle): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return launcherApps?.getLauncherUserInfo(user)?.userType == UserManager.USER_TYPE_PROFILE_MANAGED
    }
}
