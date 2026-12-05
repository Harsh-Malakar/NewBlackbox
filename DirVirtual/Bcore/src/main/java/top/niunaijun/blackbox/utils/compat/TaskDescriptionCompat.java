package top.niunaijun.blackbox.utils.compat;

import android.app.ActivityManager;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;

import java.util.Locale;

import top.niunaijun.blackbox.BlackBoxCore;

public class TaskDescriptionCompat {
    public static ActivityManager.TaskDescription fix(ActivityManager.TaskDescription td) {
        if (td == null) {
            return null;
        }
        String label = td.getLabel();
        if (label == null || !label.startsWith("[B")) {
            label = getTaskDescriptionLabel(BlackBoxCore.getUserId(), getApplicationLabel());
        }
        // Always pass null icon so TaskDescription.writeToParcel does not invoke
        // Icon/Bitmap.writeToParcel -> libhwui Bitmap_writeToParcel -> AParcel_writeInt32(null).
        return new ActivityManager.TaskDescription(label, (Bitmap) null, td.getPrimaryColor());
    }

    public static String getTaskDescriptionLabel(int userId, CharSequence label) {
        return String.format(Locale.CHINA, "[B%d]%s", userId, label != null ? label : "BlackBox");
    }

    private static CharSequence getApplicationLabel() {
        try {
            PackageManager pm = BlackBoxCore.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(BlackBoxCore.getAppPackageName(), 0));
        } catch (Throwable e) {
            return BlackBoxCore.getAppPackageName();
        }
    }
}
