package top.niunaijun.blackbox.utils;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Local-only diagnostics utility. Writes reports to Documents/BlackBox_Crashes
 * with zero external network communication or telemetry.
 */
public class LogSender {
    private static final String TAG = "LogSender";

    public static String saveLocalDiagnostics(Context context, File sourceFile) {
        if (context == null || sourceFile == null || !sourceFile.exists()) {
            return null;
        }
        try (FileInputStream fis = new FileInputStream(sourceFile);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = fis.read(buffer)) != -1) {
                bos.write(buffer, 0, read);
            }
            String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            return CrashDumper.writeToDocuments(context, "diag_" + ts + ".txt", bos.toByteArray());
        } catch (Exception e) {
            Slog.e(TAG, "Failed to save local diagnostics: " + e.getMessage());
            return null;
        }
    }
}
