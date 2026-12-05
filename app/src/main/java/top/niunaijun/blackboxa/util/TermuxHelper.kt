package top.niunaijun.blackboxa.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.afollestad.materialdialogs.MaterialDialog
import com.afollestad.materialdialogs.input.input
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.core.env.BEnvironment
import top.niunaijun.blackboxa.view.list.ListActivity
import java.io.File
import kotlin.concurrent.thread

object TermuxHelper {
    const val TERMUX_PKG = "com.termux"

    enum class TermuxState {
        INSTALLED_IN_SANDBOX,
        AVAILABLE_ON_HOST,
        NOT_INSTALLED
    }

    fun getTermuxState(context: Context, userId: Int): TermuxState {
        return try {
            if (BlackBoxCore.get().isInstalled(TERMUX_PKG, userId)) {
                TermuxState.INSTALLED_IN_SANDBOX
            } else if (isInstalledOnHost(context)) {
                TermuxState.AVAILABLE_ON_HOST
            } else {
                TermuxState.NOT_INSTALLED
            }
        } catch (e: Exception) {
            TermuxState.NOT_INSTALLED
        }
    }

    fun isInstalledOnHost(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo(TERMUX_PKG, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun openTermuxDialog(
        context: Context,
        userId: Int,
        onImportRequested: (() -> Unit)? = null,
        onStateChanged: (() -> Unit)? = null
    ) {
        val state = getTermuxState(context, userId)
        val sandboxData = File(BEnvironment.getDataDir(TERMUX_PKG, userId), "files")
        when (state) {
            TermuxState.INSTALLED_IN_SANDBOX -> {
                MaterialDialog(context).show {
                    title(text = "Termux Sandbox")
                    message(
                        text = "Termux is active in User $userId with native libc/execve/LD_PRELOAD redirection.\n\n" +
                            "Virtual PREFIX:\n${File(sandboxData, "usr").absolutePath}"
                    )
                    positiveButton(text = "Launch Termux") {
                        val launched = BlackBoxCore.get().launchApk(TERMUX_PKG, userId)
                        if (!launched) {
                            context.toast("Failed to launch Termux in sandbox")
                        }
                    }
                    neutralButton(text = "Run Command") {
                        showRunCommandDialog(context, userId)
                    }
                    negativeButton(text = "Cancel")
                }
            }
            TermuxState.AVAILABLE_ON_HOST -> {
                MaterialDialog(context).show {
                    title(text = "Import Termux")
                    message(
                        text = "Termux is installed on this device. Import it into User $userId so bash, pkg, apt, and CLI binaries run inside the isolated sandbox?"
                    )
                    positiveButton(text = "Import to Sandbox") {
                        if (onImportRequested != null) {
                            onImportRequested()
                        } else {
                            importTermuxDirect(context, userId, onStateChanged)
                        }
                    }
                    neutralButton(text = "Open Host Termux") {
                        val intent = context.packageManager.getLaunchIntentForPackage(TERMUX_PKG)
                        if (intent != null) {
                            context.startActivity(intent)
                        }
                    }
                    negativeButton(text = "Cancel")
                }
            }
            TermuxState.NOT_INSTALLED -> {
                MaterialDialog(context).show {
                    title(text = "Termux Support")
                    message(
                        text = "Termux (com.termux) was not detected on this device.\n\n" +
                            "Install the Termux APK from F-Droid/GitHub or select a Termux APK file to install it directly into the sandbox."
                    )
                    positiveButton(text = "Select APK") {
                        ListActivity.start(context)
                    }
                    negativeButton(text = "Close")
                }
            }
        }
    }

    fun importTermuxDirect(context: Context, userId: Int, onDone: (() -> Unit)? = null) {
        context.toast("Importing Termux into User $userId...")
        thread {
            val result = BlackBoxCore.get().installPackageAsUser(TERMUX_PKG, userId)
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                if (result.success) {
                    context.toast("Termux imported successfully")
                    onDone?.invoke()
                } else {
                    context.toast("Termux import failed: ${result.msg}")
                }
            }
        }
    }

    private fun showRunCommandDialog(context: Context, userId: Int) {
        MaterialDialog(context).show {
            title(text = "Run Termux Command")
            input(hint = "e.g. pkg update && id") { _, cmd ->
                val commandText = cmd.toString().trim()
                if (commandText.isNotEmpty()) {
                    try {
                        val intent = Intent("com.termux.RUN_COMMAND").apply {
                            setClassName(TERMUX_PKG, "com.termux.app.RunCommandService")
                            putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/sh")
                            putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-c", commandText))
                            putExtra("com.termux.RUN_COMMAND_BACKGROUND", false)
                        }
                        BlackBoxCore.get().startActivity(intent, userId)
                    } catch (e: Exception) {
                        BlackBoxCore.get().launchApk(TERMUX_PKG, userId)
                        context.toast("Launched Termux terminal")
                    }
                }
            }
            positiveButton(text = "Run")
            negativeButton(text = "Cancel")
        }
    }
}
