package com.pubgm.libhelper;

import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Environment;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.pubgm.activity.MainActivity;
import com.pubgm.utils.ActivityCompat;
import com.pubgm.utils.FLog;
import com.pubgm.utils.FileUtils;
import java.io.File;

public class FileHelper {
    
    public static void tryInstallWithCopyObb(MainActivity activity, LinearProgressIndicator prog, String packageName) {
        // Check for storage permissions first
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                activity.runOnUiThread(() -> {
                    activity.ManageFiles(); // This method exists in ActivityCompat to request All Files Access
                    ActivityCompat.getActivityCompat().toast("Please grant All Files Access to copy OBB.");
                });
                return;
            }
        }

        activity.doShowProgress(true);
        new Thread(() -> {
            PackageInfo info = null;
            try {
                info = activity.getPackageManager().getPackageInfo(packageName, 0);
            } catch (PackageManager.NameNotFoundException err) {
                FLog.error(err.getMessage());
            }

            if (info == null) {
                handleInstallationError(activity, prog, "Please Install Game first.");
                return;
            }

            // 1. Source OBB validation
            File obbSource = null;
            String[] commonPaths = {
                "/storage/emulated/0/Android/obb/",
                "/sdcard/Android/obb/",
                "/storage/emulated/0/Android/data/",
                "/sdcard/Android/data/",
                "/data/media/0/Android/obb/"
            };
            
            // Also try to get path from system if possible
            for (String path : commonPaths) {
                obbSource = findObbInDirectory(new File(path + packageName));
                if (obbSource != null) break;
            }

            // Fallback: Try to use public external storage directory
            if (obbSource == null) {
                File externalObbDir = new File(Environment.getExternalStorageDirectory(), "Android/obb/" + packageName);
                obbSource = findObbInDirectory(externalObbDir);
            }

            if (obbSource == null) {
                handleInstallationError(activity, prog, "Original Game OBB not found! Please make sure the game is installed and has run at least once.");
                return;
            }

            // 2. Multi-Path Destination Logic
            File[] targetDirs = new File[]{
                new File("/storage/emulated/0/Android/obb/" + packageName),
                new File("/storage/emulated/0/BlackBox/Android/obb/" + packageName),
                new File("/storage/emulated/0/blackbox/Android/obb/" + packageName),
                // Internal sandbox path if needed
                new File(activity.getExternalFilesDir(null).getParentFile().getParentFile().getParentFile().getParentFile(), "Android/obb/" + packageName)
            };

            boolean copySuccess = false;
            for (File dir : targetDirs) {
                if (dir == null) continue;
                try {
                    if (!dir.exists()) {
                        if (!dir.mkdirs()) {
                            FLog.error("Could not create directory: " + dir.getAbsolutePath());
                            continue;
                        }
                    }
                    File destFile = new File(dir, obbSource.getName());
                    // If destination already exists and is same size, skip copy
                    if (destFile.exists() && destFile.length() == obbSource.length()) {
                        copySuccess = true;
                        continue;
                    }
                    if (FileUtils.copy(obbSource.toString(), destFile.toString())) {
                        copySuccess = true;
                    }
                } catch (Exception e) {
                    FLog.error("Failed writing to path: " + dir.getAbsolutePath() + " - " + e.getMessage());
                }
            }

            if (!copySuccess) {
                handleInstallationError(activity, prog, "Failed to copy OBB to Sandbox. Please check storage space.");
                return;
            }

            // 3. BlackBox app registration
            if (!ApkEnv.getInstance().isInstalled(packageName)) {
                boolean installResult = ApkEnv.getInstance().installByPackage(packageName);
                if (!installResult) {
                    handleInstallationError(activity, prog, "Failed to register game in Container");
                    return;
                }
            }

            activity.runOnUiThread(() -> {
                MainActivity.get().doInitRecycler();
                activity.doHideProgress();
                ActivityCompat.getActivityCompat().toast("OBB Auto-Injected Successfully!");
            });
            
        }).start();
    }

    private static File findObbInDirectory(File dir) {
        if (dir != null && dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile() && file.getName().endsWith(".obb")) {
                        return file;
                    }
                }
            }
        }
        return null;
    }

    private static void handleInstallationError(MainActivity activity, LinearProgressIndicator prog, String errorMessage) {
        activity.runOnUiThread(() -> {
            activity.doHideProgress();
            ActivityCompat.getActivityCompat().toast(errorMessage);
        });
    }
}
