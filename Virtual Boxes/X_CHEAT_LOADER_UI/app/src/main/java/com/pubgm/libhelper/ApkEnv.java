package com.pubgm.libhelper;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import top.niunaijun.blackbox.BlackBoxCore;
import com.pubgm.BoxApplication;
import com.pubgm.utils.FLog;
import com.pubgm.utils.FileUtils;
import java.io.File;
import org.lsposed.lsparanoid.Obfuscate;

import static com.pubgm.Config.GAME_LIST_PKG;

@Obfuscate
public class ApkEnv {
    
    private static ApkEnv singleton;
    
    public static ApkEnv getInstance() {
        if (singleton == null) {
            singleton = new ApkEnv();
        }
        return singleton;
    }
    
    public ApplicationInfo getApplicationInfo(String packageName) {
        try {
            return BoxApplication.get().getPackageManager().getApplicationInfo(packageName, 0);
        } catch (PackageManager.NameNotFoundException err) {
            return null;
        }
    }
    
    public ApplicationInfo getApplicationInfoContainer(String packageName) {
        try {
            return BlackBoxCore.getBPackageManager().getApplicationInfo(packageName, 0, 0);
        } catch (Exception e) {
            return null;
        }
    }
    
    public void launchApk(String packageName) {
        try {
            BlackBoxCore.get().launchApk(packageName, 0);
        } catch (Exception e) {
            FLog.error("Launch failed: " + e.getMessage());
        }
    }
    
    public boolean isInstalled(String packageName) {
        try {
            return BlackBoxCore.get().isInstalled(packageName, 0);
        } catch (Exception e) {
            return false;
        }
    }
    
    public boolean isRunning(String packageName) {
        try {
            // BlackBoxCore does not have isAppRunning in this version, returning false or checking differently
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean installByPackage(String packageName) {
        try {
            return BlackBoxCore.get().installPackageAsUser(packageName, 0).success;
        } catch (Exception e) {
            return false;
        }
    }

    public void stopRunningApp(String packageName) {
        try {
            BlackBoxCore.get().stopPackage(packageName, 0);
        } catch (Exception e) {
            FLog.error("Stop failed: " + e.getMessage());
        }
    }

    public File getObbContainerPath(String packageName) {
        // Correct path for OBB in BlackBox container
        return new File("/storage/emulated/0/Android/obb/" + packageName);
    }
    
    public boolean tryAddLoader(String packageName) {
        ApplicationInfo applicationInfo = getApplicationInfoContainer(packageName);
        if (applicationInfo == null) return false;

        String target = "libpubgm.so";
        if (packageName.equals(GAME_LIST_PKG[0])) target = "libbgmi.so";
        else if (packageName.equals(GAME_LIST_PKG[1])) target = "libpubgm.so";
        else if (packageName.equals(GAME_LIST_PKG[2])) target = "libkorea.so";
        else if (packageName.equals(GAME_LIST_PKG[3])) target = "libvietnam.so";
        else if (packageName.equals(GAME_LIST_PKG[4])) target = "libtaiwan.so";

        File loader = new File(new File(BoxApplication.get().getFilesDir(), "loader").toString(), target);
        File loaderDest = new File(applicationInfo.nativeLibraryDir, "libAkAudioVisiual.so");
        
        if (loaderDest.exists()) loaderDest.delete();

        try {
            return FileUtils.copy(loader.toString(), loaderDest.toString());
        } catch (Exception err) {
            return false;
        }
    }
}
