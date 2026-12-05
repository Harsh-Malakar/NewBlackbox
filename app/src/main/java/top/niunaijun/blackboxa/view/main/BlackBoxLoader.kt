package top.niunaijun.blackboxa.view.main

import android.app.Application
import android.content.Context
import android.content.Intent
import android.util.Log
import java.io.File
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.app.BActivityThread
import top.niunaijun.blackbox.app.configuration.AppLifecycleCallback
import top.niunaijun.blackbox.app.configuration.ClientConfiguration
import top.niunaijun.blackbox.core.env.BoxRuntimeConfig
import top.niunaijun.blackboxa.app.App
import top.niunaijun.blackboxa.app.rocker.FloatingNavManager
import top.niunaijun.blackboxa.app.rocker.RockerManager
import top.niunaijun.blackboxa.biz.cache.AppSharedPreferenceDelegate


class BlackBoxLoader {

    private var mHideRoot by AppSharedPreferenceDelegate(App.getContext(), false)
    private var mDaemonEnable by AppSharedPreferenceDelegate(App.getContext(), false)
    private var mShowShortcutPermissionDialog by AppSharedPreferenceDelegate(App.getContext(), true)
    private var mUseVpnNetwork by AppSharedPreferenceDelegate(App.getContext(), false)
    private var mDisableFlagSecure by AppSharedPreferenceDelegate(App.getContext(), false)
    private var mSupportGameGuardian by AppSharedPreferenceDelegate(App.getContext(), false)
    private var mGsmSpoofEnabled by AppSharedPreferenceDelegate(App.getContext(), true)
    private var mGsmCarrierProfile by AppSharedPreferenceDelegate(App.getContext(), "auto")
    private var mTermuxSupportEnabled by AppSharedPreferenceDelegate(App.getContext(), true)
    private var mStrictIsolation by AppSharedPreferenceDelegate(App.getContext(), true)
    private var mMaskRealData by AppSharedPreferenceDelegate(App.getContext(), true)
    private var mFloatingNavBar by AppSharedPreferenceDelegate(App.getContext(), true)

    fun syncRuntimeConfig() {
        try {
            BoxRuntimeConfig.get().save(
                supportGameGuardian(),
                gsmSpoofEnabled(),
                gsmCarrierProfile(),
                termuxSupportEnabled(),
                hideRoot(),
                disableFlagSecure(),
                strictIsolation(),
                maskRealData(),
                floatingNavBar()
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error syncing runtime config: ${e.message}")
        }
    }

    fun floatingNavBar(): Boolean = try { mFloatingNavBar } catch (e: Exception) { true }

    fun invalidFloatingNavBar(enable: Boolean) {
        try {
            this.mFloatingNavBar = enable
            syncRuntimeConfig()
        } catch (e: Exception) {
            Log.e(TAG, "Error setting floatingNavBar: ${e.message}")
        }
    }

    fun hideRoot(): Boolean = try { mHideRoot } catch (e: Exception) { false }

    fun invalidHideRoot(hideRoot: Boolean) {
        try {
            this.mHideRoot = hideRoot
            syncRuntimeConfig()
        } catch (e: Exception) {
            Log.e(TAG, "Error setting hideRoot: ${e.message}")
        }
    }

    fun disableFlagSecure(): Boolean = try { mDisableFlagSecure } catch (e: Exception) { false }

    fun invalidDisableFlagSecure(disable: Boolean) {
        try {
            this.mDisableFlagSecure = disable
            syncRuntimeConfig()
        } catch (e: Exception) {
            Log.e(TAG, "Error setting disableFlagSecure: ${e.message}")
        }
    }

    fun supportGameGuardian(): Boolean = try { mSupportGameGuardian } catch (e: Exception) { false }

    fun invalidSupportGameGuardian(support: Boolean) {
        try {
            this.mSupportGameGuardian = support
            syncRuntimeConfig()
        } catch (e: Exception) {
            Log.e(TAG, "Error setting supportGameGuardian: ${e.message}")
        }
    }

    fun gsmSpoofEnabled(): Boolean = try { mGsmSpoofEnabled } catch (e: Exception) { true }

    fun invalidGsmSpoofEnabled(enabled: Boolean) {
        try {
            this.mGsmSpoofEnabled = enabled
            syncRuntimeConfig()
        } catch (e: Exception) {
            Log.e(TAG, "Error setting gsmSpoofEnabled: ${e.message}")
        }
    }

    fun gsmCarrierProfile(): String = try { mGsmCarrierProfile ?: "auto" } catch (e: Exception) { "auto" }

    fun invalidGsmCarrierProfile(profile: String) {
        try {
            this.mGsmCarrierProfile = profile
            syncRuntimeConfig()
        } catch (e: Exception) {
            Log.e(TAG, "Error setting gsmCarrierProfile: ${e.message}")
        }
    }

    fun termuxSupportEnabled(): Boolean = try { mTermuxSupportEnabled } catch (e: Exception) { true }

    fun invalidTermuxSupportEnabled(enabled: Boolean) {
        try {
            this.mTermuxSupportEnabled = enabled
            syncRuntimeConfig()
        } catch (e: Exception) {
            Log.e(TAG, "Error setting termuxSupportEnabled: ${e.message}")
        }
    }

    fun strictIsolation(): Boolean = try { mStrictIsolation } catch (e: Exception) { true }

    fun invalidStrictIsolation(enabled: Boolean) {
        try {
            this.mStrictIsolation = enabled
            syncRuntimeConfig()
        } catch (e: Exception) {
            Log.e(TAG, "Error setting strictIsolation: ${e.message}")
        }
    }

    fun maskRealData(): Boolean = try { mMaskRealData } catch (e: Exception) { true }

    fun invalidMaskRealData(enabled: Boolean) {
        try {
            this.mMaskRealData = enabled
            syncRuntimeConfig()
        } catch (e: Exception) {
            Log.e(TAG, "Error setting maskRealData: ${e.message}")
        }
    }

    fun daemonEnable(): Boolean = try { mDaemonEnable } catch (e: Exception) { false }

    fun invalidDaemonEnable(enable: Boolean) {
        try {
            this.mDaemonEnable = enable
        } catch (e: Exception) {
            Log.e(TAG, "Error setting daemonEnable: ${e.message}")
        }
    }

    fun showShortcutPermissionDialog(): Boolean = try { mShowShortcutPermissionDialog } catch (e: Exception) { true }

    fun invalidShortcutPermissionDialog(show: Boolean) {
        try {
            this.mShowShortcutPermissionDialog = show
        } catch (e: Exception) {
            Log.e(TAG, "Error setting showShortcutPermissionDialog: ${e.message}")
        }
    }

    fun useVpnNetwork(): Boolean = try { mUseVpnNetwork } catch (e: Exception) { false }

    fun invalidUseVpnNetwork(enable: Boolean) {
        try {
            this.mUseVpnNetwork = enable
        } catch (e: Exception) {
            Log.e(TAG, "Error setting useVpnNetwork: ${e.message}")
        }
    }

    fun getBlackBoxCore(): BlackBoxCore = BlackBoxCore.get()

    fun addLifecycleCallback() {
        try {
            BlackBoxCore.get().addAppLifecycleCallback(object : AppLifecycleCallback() {
                override fun beforeCreateApplication(
                    packageName: String?,
                    processName: String?,
                    context: Context?,
                    userId: Int
                ) {
                    Log.d(TAG, "beforeCreateApplication: pkg $packageName, processName $processName, userID:${BActivityThread.getUserId()}")
                }

                override fun beforeApplicationOnCreate(
                    packageName: String?,
                    processName: String?,
                    application: Application?,
                    userId: Int
                ) {
                    Log.d(TAG, "beforeApplicationOnCreate: pkg $packageName, processName $processName")
                }

                override fun afterApplicationOnCreate(
                    packageName: String?,
                    processName: String?,
                    application: Application?,
                    userId: Int
                ) {
                    try {
                        RockerManager.init(application, userId)
                        FloatingNavManager.init(application, userId)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in afterApplicationOnCreate: ${e.message}")
                    }
                }

                override fun onStoragePermissionNeeded(packageName: String?, userId: Int): Boolean {
                    try {
                        val intent = Intent("top.niunaijun.blackboxa.REQUEST_STORAGE_PERMISSION")
                        intent.putExtra("package_name", packageName)
                        intent.putExtra("user_id", userId)
                        intent.setPackage(App.getContext().packageName)
                        App.getContext().sendBroadcast(intent)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error in onStoragePermissionNeeded: ${e.message}")
                    }
                    return false
                }
            })
        } catch (e: Exception) {
            Log.e(TAG, "Error adding lifecycle callback: ${e.message}")
        }
    }

    fun attachBaseContext(context: Context) {
        try {
            BlackBoxCore.get().doAttachBaseContext(
                context,
                object : ClientConfiguration() {
                    override fun getHostPackageName(): String = context.packageName

                    override fun isHideRoot(): Boolean = mHideRoot

                    override fun isEnableDaemonService(): Boolean = mDaemonEnable

                    override fun isUseVpnNetwork(): Boolean = mUseVpnNetwork

                    override fun isDisableFlagSecure(): Boolean = mDisableFlagSecure

                    override fun isSupportGameGuardian(): Boolean = mSupportGameGuardian

                    override fun isGsmSpoofEnabled(): Boolean = mGsmSpoofEnabled

                    override fun getGsmCarrierProfile(): String = mGsmCarrierProfile ?: "auto"

                    override fun isTermuxSupportEnabled(): Boolean = mTermuxSupportEnabled

                    override fun requestInstallPackage(file: File?, userId: Int): Boolean = false
                }
            )
            if (BlackBoxCore.get().isMainProcess) {
                syncRuntimeConfig()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in attachBaseContext: ${e.message}")
        }
    }

    fun doOnCreate(context: Context) {
        try {
            BlackBoxCore.get().doCreate()
        } catch (e: Exception) {
            Log.e(TAG, "Error in doOnCreate: ${e.message}")
        }
    }

    companion object {
        val TAG: String = BlackBoxLoader::class.java.simpleName
    }
}
