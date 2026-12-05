#include "IO.h"
#include "Log.h"
#include "Utils/NativeIOEngine.h"

#include <limits.h>

jmethodID getAbsolutePathMethodId;

const char *IO::redirectPath(const char *__path) {
    thread_local char buf[PATH_MAX];
    return NativeIOEngine::redirectPath(__path, buf, sizeof(buf));
}

jstring IO::redirectPath(JNIEnv *env, jstring path) {
    return BoxCore::redirectPathString(env, path);
}

jobject IO::redirectPath(JNIEnv *env, jobject path) {
    return BoxCore::redirectPathFile(env, path);
}

void IO::addRule(const char *targetPath, const char *relocatePath) {
    NativeIOEngine::addRule(targetPath, relocatePath);
}

void IO::init(JNIEnv *env) {
    jclass tmpFile = env->FindClass("java/io/File");
    if (tmpFile) {
        getAbsolutePathMethodId = env->GetMethodID(tmpFile, "getAbsolutePath", "()Ljava/lang/String;");
    }
}
