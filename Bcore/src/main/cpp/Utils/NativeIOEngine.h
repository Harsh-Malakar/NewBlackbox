#ifndef BLACKBOX_NATIVE_IO_ENGINE_H
#define BLACKBOX_NATIVE_IO_ENGINE_H

#include <jni.h>
#include <stddef.h>

class NativeIOEngine {
public:
    static void addRule(const char *targetPath, const char *relocatePath);
    static void clearRules();

    static void setHideRoot(bool hideRoot);
    static bool isHideRoot();

    static void setGameGuardianSupport(bool enabled);
    static bool isGameGuardianSupport();

    static void setPreloadSoPath(const char *path);
    static const char *getPreloadSoPath();

    static void setProcPidMapDir(const char *dir);
    static const char *getProcPidMapDir();

    static const char *redirectPath(const char *path, char *outBuf, size_t outSize);
    static bool isProcMemoryBlocked(const char *path);
    static bool isBlockedAntiDetectPath(const char *path);

    // Fast pure-C++ JNI helpers (avoids Java callback round-trips on every File call)
    static void initJni(JNIEnv *env);
    static jstring redirectJString(JNIEnv *env, jstring path);
    static jobject redirectJFile(JNIEnv *env, jobject file);

    static void loadFromEnv();
    static void installLibcHooks();
    static void refreshGotHooks();
};

#endif // BLACKBOX_NATIVE_IO_ENGINE_H
