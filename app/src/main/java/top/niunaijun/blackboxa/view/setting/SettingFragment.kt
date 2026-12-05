package top.niunaijun.blackboxa.view.setting

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat
import com.afollestad.materialdialogs.MaterialDialog
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackboxa.R
import top.niunaijun.blackboxa.app.AppManager
import top.niunaijun.blackboxa.util.TermuxHelper
import top.niunaijun.blackboxa.util.toast
import top.niunaijun.blackboxa.view.gms.GmsManagerActivity

class SettingFragment : PreferenceFragmentCompat() {

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.setting, rootKey)

        initGameGuardianSwitch()
        initGms()
        initGsmPreferences()
        initTermuxPreferences()

        bindSwitch("strict_isolation", AppManager.mBlackBoxLoader.strictIsolation()) { enabled ->
            AppManager.mBlackBoxLoader.invalidStrictIsolation(enabled)
        }
        bindSwitch("mask_real_data", AppManager.mBlackBoxLoader.maskRealData()) { enabled ->
            AppManager.mBlackBoxLoader.invalidMaskRealData(enabled)
        }
        bindSwitch("floating_nav_bar", AppManager.mBlackBoxLoader.floatingNavBar()) { enabled ->
            AppManager.mBlackBoxLoader.invalidFloatingNavBar(enabled)
        }
        bindSwitch("root_hide", AppManager.mBlackBoxLoader.hideRoot()) { enabled ->
            AppManager.mBlackBoxLoader.invalidHideRoot(enabled)
        }
        bindSwitch("daemon_enable", AppManager.mBlackBoxLoader.daemonEnable()) { enabled ->
            AppManager.mBlackBoxLoader.invalidDaemonEnable(enabled)
        }
        bindSwitch("use_vpn_network", AppManager.mBlackBoxLoader.useVpnNetwork()) { enabled ->
            AppManager.mBlackBoxLoader.invalidUseVpnNetwork(enabled)
        }
        bindSwitch("disable_flag_secure", AppManager.mBlackBoxLoader.disableFlagSecure()) { enabled ->
            AppManager.mBlackBoxLoader.invalidDisableFlagSecure(enabled)
        }

        initExportDiagnostics()
    }

    private fun initGameGuardianSwitch() {
        val ggPref = findPreference<SwitchPreferenceCompat>("support_game_guardian") ?: return
        val enabled = AppManager.mBlackBoxLoader.supportGameGuardian()
        ggPref.isChecked = enabled
        updateGameGuardianSummary(ggPref, enabled)

        ggPref.setOnPreferenceChangeListener { _, newValue ->
            val isOn = (newValue == true)
            AppManager.mBlackBoxLoader.invalidSupportGameGuardian(isOn)
            updateGameGuardianSummary(ggPref, isOn)

            if (isOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                !Settings.canDrawOverlays(requireContext())
            ) {
                MaterialDialog(requireContext()).show {
                    title(text = "Overlay Permission Needed")
                    message(
                        text = "GameGuardian requires 'Display over other apps' permission to show its floating memory editor inside the sandbox."
                    )
                    positiveButton(text = "Grant Permission") {
                        try {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${requireContext().packageName}")
                            )
                            startActivity(intent)
                        } catch (_: Exception) {
                        }
                    }
                    negativeButton(R.string.cancel)
                }
            }
            toast(R.string.restart_module)
            true
        }
    }

    private fun updateGameGuardianSummary(pref: SwitchPreferenceCompat, enabled: Boolean) {
        pref.summary = getString(
            if (enabled) R.string.support_game_guardian_on
            else R.string.support_game_guardian_off
        )
    }

    private fun initGms() {
        val gmsManagerPreference: Preference = findPreference("gms_manager") ?: return
        if (BlackBoxCore.get().isSupportGms) {
            gmsManagerPreference.setOnPreferenceClickListener {
                GmsManagerActivity.start(requireContext())
                true
            }
        } else {
            gmsManagerPreference.summary = getString(R.string.no_gms)
            gmsManagerPreference.isEnabled = false
        }
    }

    private fun initGsmPreferences() {
        val carrierPref = findPreference<ListPreference>("gsm_carrier_profile")
        val gsmSpoofEnabled = AppManager.mBlackBoxLoader.gsmSpoofEnabled()
        carrierPref?.value = AppManager.mBlackBoxLoader.gsmCarrierProfile()
        carrierPref?.isEnabled = gsmSpoofEnabled

        bindSwitch("gsm_spoof_enable", gsmSpoofEnabled) { enabled ->
            AppManager.mBlackBoxLoader.invalidGsmSpoofEnabled(enabled)
            carrierPref?.isEnabled = enabled
        }

        carrierPref?.setOnPreferenceChangeListener { _, newValue ->
            val profile = newValue?.toString() ?: "auto"
            AppManager.mBlackBoxLoader.invalidGsmCarrierProfile(profile)
            toast(R.string.restart_module)
            true
        }
    }

    private fun initTermuxPreferences() {
        bindSwitch("termux_support", AppManager.mBlackBoxLoader.termuxSupportEnabled()) { enabled ->
            AppManager.mBlackBoxLoader.invalidTermuxSupportEnabled(enabled)
        }

        val openTermuxPref = findPreference<Preference>("open_termux")
        openTermuxPref?.setOnPreferenceClickListener {
            TermuxHelper.openTermuxDialog(requireContext(), 0)
            true
        }
    }

    private fun bindSwitch(key: String, initialValue: Boolean, onChanged: (Boolean) -> Unit) {
        val pref = findPreference<SwitchPreferenceCompat>(key) ?: return
        pref.isChecked = initialValue
        pref.setOnPreferenceChangeListener { _, newValue ->
            val enabled = (newValue == true)
            onChanged(enabled)
            toast(R.string.restart_module)
            true
        }
    }

    private fun initExportDiagnostics() {
        val exportPref: Preference? = findPreference("export_diagnostics")
        exportPref?.setOnPreferenceClickListener {
            it.isEnabled = false
            BlackBoxCore.get().sendLogs(
                "Local Diagnostic Snapshot",
                true,
                object : BlackBoxCore.LogSendListener {
                    override fun onSuccess() {
                        activity?.runOnUiThread { exportPref.isEnabled = true }
                    }

                    override fun onFailure(error: String?) {
                        activity?.runOnUiThread {
                            exportPref.isEnabled = true
                            toast(error ?: "Export failed")
                        }
                    }
                }
            )
            true
        }
    }
}
