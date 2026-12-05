package top.niunaijun.blackbox.utils;

import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.text.TextUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.core.env.BEnvironment;

/**
 * Resolves single APKs and split-APK bundle containers (.xapk, .apks, .apkm, .zip)
 * into a base APK, compatible split APKs, and optional OBB payloads.
 */
public final class SplitApkInstaller {
    private static final String TAG = "SplitApkInstaller";

    private SplitApkInstaller() {
    }

    public static final class PreparedPackage {
        public final File stagingDir;
        public final File baseApk;
        public final List<File> splitApks;
        public final List<File> obbFiles;

        PreparedPackage(File stagingDir, File baseApk, List<File> splitApks, List<File> obbFiles) {
            this.stagingDir = stagingDir;
            this.baseApk = baseApk;
            this.splitApks = splitApks;
            this.obbFiles = obbFiles;
        }

        public void cleanup() {
            if (stagingDir != null) {
                FileUtils.deleteDir(stagingDir);
            }
        }
    }

    public static PreparedPackage prepare(File sourceFile) throws IOException {
        if (sourceFile == null || !sourceFile.exists()) {
            return null;
        }
        if (isStandardApk(sourceFile)) {
            return new PreparedPackage(null, sourceFile, Collections.emptyList(), Collections.emptyList());
        }

        File stagingDir = new File(BEnvironment.getCacheDir(), "bundle_" + UUID.randomUUID().toString());
        FileUtils.mkdirs(stagingDir);
        File apksDir = new File(stagingDir, "apks");
        File obbsDir = new File(stagingDir, "obb");
        FileUtils.mkdirs(apksDir);
        FileUtils.mkdirs(obbsDir);

        List<File> allApks = new ArrayList<>();
        List<File> obbFiles = new ArrayList<>();

        ZipFile zipFile = null;
        try {
            zipFile = new ZipFile(sourceFile);
            Enumeration<? extends ZipEntry> entries = zipFile.entries();
            byte[] buffer = new byte[16384];
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                String entryName = entry.getName();
                if (TextUtils.isEmpty(entryName)) {
                    continue;
                }
                String lower = entryName.toLowerCase(Locale.ROOT);
                String leafName = new File(entryName).getName();
                if (lower.endsWith(".apk")) {
                    File outApk = uniqueFile(apksDir, leafName);
                    copyEntry(zipFile, entry, outApk, buffer);
                    allApks.add(outApk);
                } else if (lower.endsWith(".obb")) {
                    File outObb = uniqueFile(obbsDir, leafName);
                    copyEntry(zipFile, entry, outObb, buffer);
                    obbFiles.add(outObb);
                }
            }
        } finally {
            CloseUtils.close(zipFile);
        }

        if (allApks.isEmpty()) {
            FileUtils.deleteDir(stagingDir);
            return null;
        }

        File baseApk = selectBaseApk(allApks);
        List<File> splitApks = new ArrayList<>();
        for (File apk : allApks) {
            if (!apk.equals(baseApk) && isCompatibleSplit(apk)) {
                splitApks.add(apk);
            }
        }
        return new PreparedPackage(stagingDir, baseApk, splitApks, obbFiles);
    }

    public static void installSplitsAndObb(PreparedPackage prepared, String packageName, int userId) {
        if (prepared == null || TextUtils.isEmpty(packageName)) {
            return;
        }
        if (prepared.splitApks != null && !prepared.splitApks.isEmpty()) {
            File splitDir = BEnvironment.getSplitApkDir(packageName);
            File libDir = BEnvironment.getAppLibDir(packageName);
            FileUtils.mkdirs(splitDir);
            FileUtils.mkdirs(libDir);
            for (File splitApk : prepared.splitApks) {
                if (splitApk == null || !splitApk.exists()) {
                    continue;
                }
                try {
                    NativeUtils.copyNativeLib(splitApk, libDir);
                } catch (Throwable ignored) {
                }
                File dst = new File(splitDir, splitApk.getName());
                try {
                    if (!FileUtils.renameTo(splitApk, dst)) {
                        FileUtils.copyFile(splitApk, dst);
                    }
                    dst.setReadOnly();
                } catch (Throwable e) {
                    Slog.w(TAG, "Failed to install split APK " + splitApk.getName() + ": " + e.getMessage());
                }
            }
        }

        if (prepared.obbFiles != null && !prepared.obbFiles.isEmpty()) {
            File obbDir = BEnvironment.getExternalObbDir(packageName, userId);
            FileUtils.mkdirs(obbDir);
            for (File obb : prepared.obbFiles) {
                if (obb == null || !obb.exists()) {
                    continue;
                }
                File dst = new File(obbDir, obb.getName());
                try {
                    if (!FileUtils.renameTo(obb, dst)) {
                        FileUtils.copyFile(obb, dst);
                    }
                } catch (Throwable e) {
                    Slog.w(TAG, "Failed to copy OBB " + obb.getName() + ": " + e.getMessage());
                }
            }
        }
    }

    public static String[] getInstalledSplitPaths(String packageName) {
        File splitDir = BEnvironment.getSplitApkDir(packageName);
        if (!splitDir.exists() || !splitDir.isDirectory()) {
            return null;
        }
        File[] files = splitDir.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".apk"));
        if (files == null || files.length == 0) {
            return null;
        }
        String[] paths = new String[files.length];
        for (int i = 0; i < files.length; i++) {
            paths[i] = files[i].getAbsolutePath();
        }
        return paths;
    }

    private static boolean isStandardApk(File file) {
        ZipFile zipFile = null;
        try {
            zipFile = new ZipFile(file);
            return zipFile.getEntry("AndroidManifest.xml") != null;
        } catch (Throwable ignored) {
            return false;
        } finally {
            CloseUtils.close(zipFile);
        }
    }

    private static File selectBaseApk(List<File> apks) {
        if (apks.size() == 1) {
            return apks.get(0);
        }
        Collections.sort(apks, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return Integer.compare(scoreBaseCandidate(b), scoreBaseCandidate(a));
            }
        });
        PackageManager pm = BlackBoxCore.getPackageManager();
        for (File candidate : apks) {
            try {
                PackageInfo info = pm.getPackageArchiveInfo(candidate.getAbsolutePath(), PackageManager.GET_ACTIVITIES);
                if (info != null && info.applicationInfo != null) {
                    String name = candidate.getName().toLowerCase(Locale.ROOT);
                    if (!name.startsWith("config.") && !name.startsWith("split_config.") && !name.startsWith("split_")) {
                        return candidate;
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return apks.get(0);
    }

    private static int scoreBaseCandidate(File f) {
        String name = f.getName().toLowerCase(Locale.ROOT);
        int score = 0;
        if ("base.apk".equals(name) || "base-master.apk".equals(name)) score += 100;
        if (!name.startsWith("config.") && !name.startsWith("split_")) score += 40;
        if (name.contains("armeabi") || name.contains("arm64") || name.contains("x86")
                || name.contains("dpi") || name.startsWith("config.")) {
            score -= 50;
        }
        PackageManager pm = BlackBoxCore.getPackageManager();
        try {
            PackageInfo info = pm.getPackageArchiveInfo(f.getAbsolutePath(), PackageManager.GET_ACTIVITIES);
            if (info != null && info.activities != null && info.activities.length > 0) {
                score += 60;
            }
        } catch (Throwable ignored) {
        }
        return score;
    }

    private static boolean isCompatibleSplit(File splitApk) {
        AbiUtils utils = new AbiUtils(splitApk);
        if (utils.isEmptyAib()) {
            return true;
        }
        return BlackBoxCore.is64Bit() ? utils.is64Bit() : utils.is32Bit();
    }

    private static void copyEntry(ZipFile zipFile, ZipEntry entry, File dst, byte[] buffer) throws IOException {
        InputStream in = null;
        FileOutputStream out = null;
        try {
            in = zipFile.getInputStream(entry);
            out = new FileOutputStream(dst);
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
        } finally {
            CloseUtils.close(in);
            CloseUtils.close(out);
        }
    }

    private static File uniqueFile(File dir, String name) {
        File candidate = new File(dir, name);
        if (!candidate.exists()) {
            return candidate;
        }
        return new File(dir, System.nanoTime() + "_" + name);
    }
}
