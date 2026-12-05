package top.niunaijun.blackbox.utils;

import top.niunaijun.blackbox.BlackBoxCore;

/**
 * Installs safe uncaught exception dumping to Documents/BlackBox_Crashes
 * and ContextWrapper protection without swallowing real crashes or uploading data.
 */
public class SimpleCrashFix {
    private static final String TAG = "SimpleCrashFix";
    private static boolean sIsInstalled = false;

    public static void installSimpleFix() {
        if (sIsInstalled) {
            return;
        }
        try {
            installGlobalExceptionHandler();
            installContextWrapperHook();
            sIsInstalled = true;
            Slog.d(TAG, "Local crash dumper & context guard installed");
        } catch (Exception e) {
            Slog.e(TAG, "Failed to install crash guard: " + e.getMessage(), e);
        }
    }

    private static void installGlobalExceptionHandler() {
        try {
            final Thread.UncaughtExceptionHandler currentHandler = Thread.getDefaultUncaughtExceptionHandler();
            Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
                try {
                    CrashDumper.dumpCrash(BlackBoxCore.getContext(), thread, throwable);
                } catch (Throwable ignored) {
                }
                if (currentHandler != null) {
                    currentHandler.uncaughtException(thread, throwable);
                }
            });
        } catch (Exception e) {
            Slog.e(TAG, "Failed to install global exception handler: " + e.getMessage(), e);
        }
    }

    private static void installContextWrapperHook() {
        try {
            ContextWrapperHook.installHook();
        } catch (Exception e) {
            Slog.e(TAG, "Failed to install context wrapper hook: " + e.getMessage(), e);
        }
    }
}
