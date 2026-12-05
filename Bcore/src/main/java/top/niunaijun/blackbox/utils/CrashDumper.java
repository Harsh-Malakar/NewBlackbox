package top.niunaijun.blackbox.utils;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Process;
import android.provider.MediaStore;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.BActivityThread;

/**
 * Local-only crash and diagnostic dumper.
 * Saves crash reports directly to Documents/BlackBox_Crashes without any network upload or tracking.
 */
public final class CrashDumper {
    private static final String TAG = "CrashDumper";
    private static final String CRASH_SUBDIR = "BlackBox_Crashes";

    private CrashDumper() {
    }

    public static String dumpCrash(Context context, Thread thread, Throwable throwable) {
        if (context == null) {
            context = BlackBoxCore.getContext();
        }
        if (context == null) {
            return null;
        }
        try {
            String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            String pkg = BActivityThread.isThreadInit() ? BActivityThread.getAppPackageName() : context.getPackageName();
            String safePkg = (pkg != null ? pkg : "blackbox").replaceAll("[^a-zA-Z0-9._-]", "_");
            String fileName = "crash_" + safePkg + "_" + ts + ".txt";

            StringBuilder sb = new StringBuilder(4096);
            sb.append("=== BlackBox Local Crash Report ===\n");
            sb.append("Time: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(new Date())).append('\n');
            sb.append("PID: ").append(Process.myPid()).append("  UID: ").append(Process.myUid()).append('\n');
            sb.append("Host Package: ").append(context.getPackageName()).append('\n');
            if (BActivityThread.isThreadInit()) {
                sb.append("Virtual Package: ").append(BActivityThread.getAppPackageName()).append('\n');
                sb.append("Virtual Process: ").append(BActivityThread.getAppProcessName()).append('\n');
                sb.append("Virtual UserId: ").append(BActivityThread.getUserId()).append('\n');
            }
            sb.append("Thread: ").append(thread != null ? thread.getName() : "unknown").append('\n');
            sb.append("Device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
                    .append(" (Android ").append(Build.VERSION.RELEASE)
                    .append(", API ").append(Build.VERSION.SDK_INT).append(")\n");
            sb.append("ABIs: ").append(String.join(", ", Build.SUPPORTED_ABIS)).append('\n');
            sb.append("\n--- Stack Trace ---\n");
            sb.append(Log.getStackTraceString(throwable)).append('\n');
            sb.append("\n--- Recent Logcat ---\n");
            appendRecentLogcat(sb, 200);

            return writeToDocuments(context, fileName, sb.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static String writeToDocuments(Context context, String fileName, byte[] data) {
        if (context == null || data == null) {
            return null;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentResolver cr = context.getContentResolver();
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/" + CRASH_SUBDIR);
                Uri uri = cr.insert(MediaStore.Files.getContentUri("external"), values);
                if (uri != null) {
                    try (OutputStream out = cr.openOutputStream(uri)) {
                        if (out != null) {
                            out.write(data);
                            out.flush();
                            return Environment.DIRECTORY_DOCUMENTS + "/" + CRASH_SUBDIR + "/" + fileName;
                        }
                    }
                }
            } else {
                File docs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS);
                File dir = new File(docs, CRASH_SUBDIR);
                if (dir.exists() || dir.mkdirs()) {
                    File outFile = new File(dir, fileName);
                    try (FileOutputStream fos = new FileOutputStream(outFile)) {
                        fos.write(data);
                        fos.flush();
                        return outFile.getAbsolutePath();
                    }
                }
            }
        } catch (Throwable e) {
            Slog.w(TAG, "Public Documents write failed, using app Documents fallback: " + e.getMessage());
        }

        if (BActivityThread.isThreadInit()) {
            try {
                Context hostCtx = BlackBoxCore.getContext();
                if (hostCtx != null) {
                    File pendingDir = new File(hostCtx.getFilesDir(), "pending_native_crashes");
                    if (!pendingDir.exists()) {
                        pendingDir.mkdirs();
                    }
                    File outPending = new File(pendingDir, fileName);
                    try (FileOutputStream fos = new FileOutputStream(outPending)) {
                        fos.write(data);
                        fos.flush();
                    }
                    return outPending.getAbsolutePath();
                }
            } catch (Throwable ignored) {
            }
        }

        try {
            File fallbackRoot = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
            if (fallbackRoot == null) {
                fallbackRoot = new File(context.getFilesDir(), "documents");
            }
            File dir = new File(fallbackRoot, CRASH_SUBDIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File outFile = new File(dir, fileName);
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                fos.write(data);
                fos.flush();
            }
            return outFile.getAbsolutePath();
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void flushPendingNativeCrashes(Context context) {
        if (context == null) return;
        try {
            File pendingDir = new File(context.getFilesDir(), "pending_native_crashes");
            if (!pendingDir.exists()) return;
            File[] files = pendingDir.listFiles();
            if (files == null) return;
            for (File f : files) {
                if (!f.isFile()) continue;
                byte[] bytes = new byte[(int) Math.min(f.length(), 256 * 1024)];
                try (FileInputStream fis = new FileInputStream(f)) {
                    int n = fis.read(bytes);
                    if (n > 0) {
                        byte[] exact = new byte[n];
                        System.arraycopy(bytes, 0, exact, 0, n);
                        writeToDocuments(context, f.getName(), exact);
                    }
                }
                f.delete();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void appendRecentLogcat(StringBuilder sb, int lines) {
        java.lang.Process proc = null;
        try {
            proc = Runtime.getRuntime().exec(new String[]{"logcat", "-d", "-t", String.valueOf(lines), "-v", "threadtime"});
            try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line).append('\n');
                }
            }
        } catch (Throwable t) {
            sb.append("(logcat unavailable: ").append(t.getMessage()).append(")\n");
        } finally {
            if (proc != null) {
                proc.destroy();
            }
        }
    }
}
