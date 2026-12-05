package top.niunaijun.blackbox.core.env;

import android.content.ComponentName;

import java.util.ArrayList;
import java.util.List;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.core.GmsCore;

public class AppSystemEnv {
    private static final List<String> sCoreRuntimePackages = new ArrayList<>();
    private static final List<String> sOptionalHostPackages = new ArrayList<>();
    private static final List<String> sSuPackages = new ArrayList<>();
    private static final List<String> sPreInstallPackages = new ArrayList<>();

    static {
        // Minimal Android runtime dependencies (WebView & Keyboard)
        sCoreRuntimePackages.add("android");
        sCoreRuntimePackages.add("com.google.android.webview");
        sCoreRuntimePackages.add("com.google.android.webview.dev");
        sCoreRuntimePackages.add("com.google.android.webview.beta");
        sCoreRuntimePackages.add("com.google.android.webview.canary");
        sCoreRuntimePackages.add("com.android.webview");
        sCoreRuntimePackages.add("com.huawei.webview");
        sCoreRuntimePackages.add("com.google.android.inputmethod.latin");

        // Host apps only exposed when strict isolation is disabled
        sOptionalHostPackages.add("com.android.camera");
        sOptionalHostPackages.add("com.miui.gallery");
        sOptionalHostPackages.add("com.coloros.safecenter");

        sSuPackages.add("com.noshufou.android.su");
        sSuPackages.add("com.noshufou.android.su.elite");
        sSuPackages.add("eu.chainfire.supersu");
        sSuPackages.add("com.koushikdutta.superuser");
        sSuPackages.add("com.thirdparty.superuser");
        sSuPackages.add("com.yellowes.su");
        sSuPackages.add("com.topjohnwu.magisk");
    }

    public static boolean isOpenPackage(String packageName) {
        if (packageName == null) return false;
        if (sCoreRuntimePackages.contains(packageName)
                || packageName.startsWith("com.google.android.trichromelibrary")
                || packageName.startsWith("com.google.android.webview")) {
            return true;
        }
        if (BoxRuntimeConfig.get().isStrictIsolation()) {
            return false;
        }
        return sOptionalHostPackages.contains(packageName) || GmsCore.isGoogleAppOrService(packageName);
    }

    public static boolean isOpenPackage(ComponentName componentName) {
        return componentName != null && isOpenPackage(componentName.getPackageName());
    }

    public static boolean isBlackPackage(String packageName) {
        return (BlackBoxCore.get().isHideRoot() || BoxRuntimeConfig.get().isHideRoot())
                && sSuPackages.contains(packageName);
    }

    public static List<String> getPreInstallPackages() {
        return sPreInstallPackages;
    }
}
