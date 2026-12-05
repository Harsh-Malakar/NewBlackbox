#include "NativeIOEngine.h"

#include <android/log.h>
#include <dirent.h>
#include <dlfcn.h>
#include <elf.h>
#include <errno.h>
#include <fcntl.h>
#include <limits.h>
#include <link.h>
#include <pthread.h>
#include <stdarg.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/mman.h>
#include <sys/prctl.h>
#include <sys/ptrace.h>
#include <sys/stat.h>
#include <unistd.h>

#include <algorithm>
#include <atomic>
#include <mutex>
#include <string>
#include <unordered_set>
#include <vector>

#include "xdl.h"

#ifndef PR_SET_PTRACER
#define PR_SET_PTRACER 0x59616d61
#endif
#ifndef PR_SET_PTRACER_ANY
#define PR_SET_PTRACER_ANY ((unsigned long)-1)
#endif
#ifndef ELF_R_SYM
#if defined(__LP64__)
#define ELF_R_SYM(i) ELF64_R_SYM(i)
#else
#define ELF_R_SYM(i) ELF32_R_SYM(i)
#endif
#endif
#ifndef O_TMPFILE
#define O_TMPFILE 020200000
#endif

namespace {

struct IORule {
    std::string target;
    std::string relocate;
};

std::mutex g_rulesMutex;
std::vector<IORule> g_rules;
std::string g_serializedRules;

std::atomic<bool> g_hideRoot{false};
std::atomic<bool> g_ggSupport{false};
std::atomic<bool> g_hooksInstalled{false};

std::mutex g_configMutex;
std::string g_preloadSoPath;
std::string g_procPidMapDir;

std::mutex g_gotMutex;
std::unordered_set<uintptr_t> g_patchedBases;

jclass g_fileClass = nullptr;
jmethodID g_fileGetPath = nullptr;
jmethodID g_fileCtor = nullptr;

// Original libc/dl functions resolved cleanly without inline-patching 12-byte Bionic stubs
int (*orig_open)(const char *pathname, int flags, ...) = nullptr;
int (*orig_open64)(const char *pathname, int flags, ...) = nullptr;
int (*orig_openat)(int dirfd, const char *pathname, int flags, ...) = nullptr;
int (*orig_openat64)(int dirfd, const char *pathname, int flags, ...) = nullptr;
FILE *(*orig_fopen)(const char *pathname, const char *mode) = nullptr;
int (*orig_access)(const char *pathname, int mode) = nullptr;
int (*orig_faccessat)(int dirfd, const char *pathname, int mode, int flags) = nullptr;
int (*orig_stat)(const char *pathname, struct stat *statbuf) = nullptr;
int (*orig_lstat)(const char *pathname, struct stat *statbuf) = nullptr;
int (*orig_fstatat)(int dirfd, const char *pathname, struct stat *statbuf, int flags) = nullptr;
DIR *(*orig_opendir)(const char *name) = nullptr;
ssize_t (*orig_readlink)(const char *pathname, char *buf, size_t bufsiz) = nullptr;
ssize_t (*orig_readlinkat)(int dirfd, const char *pathname, char *buf, size_t bufsiz) = nullptr;
int (*orig_chdir)(const char *path) = nullptr;
int (*orig_mkdir)(const char *pathname, mode_t mode) = nullptr;
int (*orig_mkdirat)(int dirfd, const char *pathname, mode_t mode) = nullptr;
int (*orig_unlink)(const char *pathname) = nullptr;
int (*orig_unlinkat)(int dirfd, const char *pathname, int flags) = nullptr;
int (*orig_rename)(const char *oldpath, const char *newpath) = nullptr;
int (*orig_renameat)(int olddirfd, const char *oldpath, int newdirfd, const char *newpath) = nullptr;
int (*orig_symlink)(const char *target, const char *linkpath) = nullptr;
int (*orig_symlinkat)(const char *target, int newdirfd, const char *linkpath) = nullptr;
int (*orig_chmod)(const char *pathname, mode_t mode) = nullptr;
int (*orig_fchmodat)(int dirfd, const char *pathname, mode_t mode, int flags) = nullptr;
char *(*orig_realpath)(const char *path, char *resolved_path) = nullptr;
int (*orig_execve)(const char *pathname, char *const argv[], char *const envp[]) = nullptr;
long (*orig_ptrace)(int request, ...) = nullptr;
void *(*orig_dlopen)(const char *filename, int flag) = nullptr;
void *(*orig_android_dlopen_ext)(const char *filename, int flag, const void *extinfo) = nullptr;
void *(*orig_loader_dlopen)(const char *filename, int flag, const void *caller_addr) = nullptr;
void *(*orig_loader_android_dlopen_ext)(const char *filename, int flag, const void *extinfo, const void *caller_addr) = nullptr;

thread_local int g_reentryDepth = 0;

struct ReentryGuard {
    ReentryGuard() { ++g_reentryDepth; }
    ~ReentryGuard() { --g_reentryDepth; }
};

static const char *kRootPaths[] = {
    "/system/xbin/su",
    "/system/bin/su",
    "/sbin/su",
    "/system/app/Superuser.apk",
    "/system/app/SuperSU.apk",
    "/system/etc/init.d/99SuperSUDaemon",
    "/system/xbin/daemonsu",
    "/system/xbin/sugote",
    "/system/bin/sugote-mksh",
    "/system/xbin/sugote-mksh",
    "/data/local/xbin/su",
    "/data/local/bin/su",
    "/data/local/tmp/su",
    "/system/bin/magisk",
    "/system/xbin/magisk",
    "/sbin/magisk",
    "/data/adb/magisk",
    "/su/bin/su",
    nullptr
};

bool isFrameworkResourceNoise(const char *path) {
    if (!path) return false;
    if (strstr(path, "resource-cache") || strstr(path, "@idmap") || strstr(path, ".frro")) {
        return true;
    }
    if (strstr(path, "systemui") &&
        (strstr(path, "-accent-") || strstr(path, "-dynamic-") || strstr(path, "-neutral-") || strstr(path, ".apk"))) {
        return true;
    }
    return false;
}

bool parseProcPidPath(const char *path, long *outPid, const char **outSuffix) {
    if (!path || strncmp(path, "/proc/", 6) != 0) return false;
    const char *p = path + 6;
    if (*p < '0' || *p > '9') return false;
    char *endptr = nullptr;
    long pid = strtol(p, &endptr, 10);
    if (pid <= 0 || !endptr || *endptr != '/') return false;
    if (outPid) *outPid = pid;
    if (outSuffix) *outSuffix = endptr + 1;
    return true;
}

bool isOwnThreadPid(long pid) {
    if (pid == getpid()) return true;
    char taskPath[64];
    snprintf(taskPath, sizeof(taskPath), "/proc/self/task/%ld", pid);
    if (orig_access) {
        return orig_access(taskPath, F_OK) == 0;
    }
    return access(taskPath, F_OK) == 0;
}

void rebuildSerializedRulesLocked() {
    std::string out;
    for (size_t i = 0; i < g_rules.size(); ++i) {
        if (i > 0) out.push_back('|');
        out.append(g_rules[i].target);
        out.append("=>");
        out.append(g_rules[i].relocate);
    }
    g_serializedRules = std::move(out);
}

bool isMatchingElfClass(const char *filePath) {
    if (!orig_open || !filePath) return false;
    int fd = orig_open(filePath, O_RDONLY | O_CLOEXEC);
    if (fd < 0) return false;
    unsigned char hdr[EI_NIDENT] = {0};
    ssize_t n = read(fd, hdr, sizeof(hdr));
    close(fd);
    if (n < (ssize_t)sizeof(hdr)) return false;
    if (hdr[0] != ELFMAG0 || hdr[1] != ELFMAG1 || hdr[2] != ELFMAG2 || hdr[3] != ELFMAG3) {
        return false;
    }
#if defined(__aarch64__) || defined(__x86_64__)
    return hdr[EI_CLASS] == ELFCLASS64;
#else
    return hdr[EI_CLASS] == ELFCLASS32;
#endif
}

bool readShebang(const char *filePath, std::string &interp, std::string &optArg) {
    if (!orig_open || !filePath) return false;
    int fd = orig_open(filePath, O_RDONLY | O_CLOEXEC);
    if (fd < 0) return false;
    char buf[256];
    ssize_t n = read(fd, buf, sizeof(buf) - 1);
    close(fd);
    if (n < 3 || buf[0] != '#' || buf[1] != '!') return false;
    buf[n] = '\0';

    char *newline = strpbrk(buf, "\r\n");
    if (newline) *newline = '\0';

    char *p = buf + 2;
    while (*p == ' ' || *p == '\t') ++p;
    if (*p == '\0') return false;

    char *space = strpbrk(p, " \t");
    if (!space) {
        interp.assign(p);
        optArg.clear();
        return true;
    }
    interp.assign(p, static_cast<size_t>(space - p));
    p = space + 1;
    while (*p == ' ' || *p == '\t') ++p;
    if (*p != '\0') {
        optArg.assign(p);
    } else {
        optArg.clear();
    }
    return !interp.empty();
}

void resolveOriginalSymbols() {
    if (orig_open) return;

    void *libc = xdl_open("libc.so", XDL_DEFAULT);
    auto resLibc = [libc](const char *name) -> void * {
        void *p = libc ? xdl_sym(libc, name, nullptr) : nullptr;
        return p ? p : dlsym(RTLD_DEFAULT, name);
    };

    orig_open = reinterpret_cast<decltype(orig_open)>(resLibc("open"));
    orig_open64 = reinterpret_cast<decltype(orig_open64)>(resLibc("open64"));
    orig_openat = reinterpret_cast<decltype(orig_openat)>(resLibc("openat"));
    orig_openat64 = reinterpret_cast<decltype(orig_openat64)>(resLibc("openat64"));
    orig_fopen = reinterpret_cast<decltype(orig_fopen)>(resLibc("fopen"));
    orig_access = reinterpret_cast<decltype(orig_access)>(resLibc("access"));
    orig_faccessat = reinterpret_cast<decltype(orig_faccessat)>(resLibc("faccessat"));
    orig_stat = reinterpret_cast<decltype(orig_stat)>(resLibc("stat"));
    orig_lstat = reinterpret_cast<decltype(orig_lstat)>(resLibc("lstat"));
    orig_fstatat = reinterpret_cast<decltype(orig_fstatat)>(resLibc("fstatat"));
    orig_opendir = reinterpret_cast<decltype(orig_opendir)>(resLibc("opendir"));
    orig_readlink = reinterpret_cast<decltype(orig_readlink)>(resLibc("readlink"));
    orig_readlinkat = reinterpret_cast<decltype(orig_readlinkat)>(resLibc("readlinkat"));
    orig_chdir = reinterpret_cast<decltype(orig_chdir)>(resLibc("chdir"));
    orig_mkdir = reinterpret_cast<decltype(orig_mkdir)>(resLibc("mkdir"));
    orig_mkdirat = reinterpret_cast<decltype(orig_mkdirat)>(resLibc("mkdirat"));
    orig_unlink = reinterpret_cast<decltype(orig_unlink)>(resLibc("unlink"));
    orig_unlinkat = reinterpret_cast<decltype(orig_unlinkat)>(resLibc("unlinkat"));
    orig_rename = reinterpret_cast<decltype(orig_rename)>(resLibc("rename"));
    orig_renameat = reinterpret_cast<decltype(orig_renameat)>(resLibc("renameat"));
    orig_symlink = reinterpret_cast<decltype(orig_symlink)>(resLibc("symlink"));
    orig_symlinkat = reinterpret_cast<decltype(orig_symlinkat)>(resLibc("symlinkat"));
    orig_chmod = reinterpret_cast<decltype(orig_chmod)>(resLibc("chmod"));
    orig_fchmodat = reinterpret_cast<decltype(orig_fchmodat)>(resLibc("fchmodat"));
    orig_realpath = reinterpret_cast<decltype(orig_realpath)>(resLibc("realpath"));
    orig_execve = reinterpret_cast<decltype(orig_execve)>(resLibc("execve"));
    orig_ptrace = reinterpret_cast<decltype(orig_ptrace)>(resLibc("ptrace"));
    if (libc) xdl_close(libc);

    void *libdl = xdl_open("libdl.so", XDL_DEFAULT);
    orig_dlopen = reinterpret_cast<decltype(orig_dlopen)>(
        libdl ? xdl_sym(libdl, "dlopen", nullptr) : dlsym(RTLD_DEFAULT, "dlopen"));
    orig_android_dlopen_ext = reinterpret_cast<decltype(orig_android_dlopen_ext)>(
        libdl ? xdl_sym(libdl, "android_dlopen_ext", nullptr) : dlsym(RTLD_DEFAULT, "android_dlopen_ext"));
    orig_loader_dlopen = reinterpret_cast<decltype(orig_loader_dlopen)>(
        libdl ? xdl_sym(libdl, "__loader_dlopen", nullptr) : dlsym(RTLD_DEFAULT, "__loader_dlopen"));
    orig_loader_android_dlopen_ext = reinterpret_cast<decltype(orig_loader_android_dlopen_ext)>(
        libdl ? xdl_sym(libdl, "__loader_android_dlopen_ext", nullptr) : dlsym(RTLD_DEFAULT, "__loader_android_dlopen_ext"));
    if (libdl) xdl_close(libdl);

    if (!orig_dlopen) orig_dlopen = dlopen;
    if (!orig_open64) orig_open64 = orig_open;
    if (!orig_openat64) orig_openat64 = orig_openat;
}

// Hook wrappers (exported via GOT/PLT replacement or LD_PRELOAD interposition)
int hook_open(const char *pathname, int flags, ...) {
    mode_t mode = 0;
    if (flags & (O_CREAT | O_TMPFILE)) {
        va_list args;
        va_start(args, flags);
        mode = static_cast<mode_t>(va_arg(args, int));
        va_end(args);
    }
    if (g_reentryDepth > 0 || !pathname) {
        return (flags & (O_CREAT | O_TMPFILE)) ? orig_open(pathname, flags, mode) : orig_open(pathname, flags);
    }
    ReentryGuard guard;
    if (NativeIOEngine::isBlockedAntiDetectPath(pathname)) {
        errno = ENOENT;
        return -1;
    }
    if (NativeIOEngine::isProcMemoryBlocked(pathname)) {
        errno = EACCES;
        return -1;
    }
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, buf, sizeof(buf));
    return (flags & (O_CREAT | O_TMPFILE)) ? orig_open(target, flags, mode) : orig_open(target, flags);
}

int hook_open64(const char *pathname, int flags, ...) {
    mode_t mode = 0;
    if (flags & (O_CREAT | O_TMPFILE)) {
        va_list args;
        va_start(args, flags);
        mode = static_cast<mode_t>(va_arg(args, int));
        va_end(args);
    }
    if (g_reentryDepth > 0 || !pathname) {
        return (flags & (O_CREAT | O_TMPFILE)) ? orig_open64(pathname, flags, mode) : orig_open64(pathname, flags);
    }
    ReentryGuard guard;
    if (NativeIOEngine::isBlockedAntiDetectPath(pathname)) {
        errno = ENOENT;
        return -1;
    }
    if (NativeIOEngine::isProcMemoryBlocked(pathname)) {
        errno = EACCES;
        return -1;
    }
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, buf, sizeof(buf));
    return (flags & (O_CREAT | O_TMPFILE)) ? orig_open64(target, flags, mode) : orig_open64(target, flags);
}

int hook_openat(int dirfd, const char *pathname, int flags, ...) {
    mode_t mode = 0;
    if (flags & (O_CREAT | O_TMPFILE)) {
        va_list args;
        va_start(args, flags);
        mode = static_cast<mode_t>(va_arg(args, int));
        va_end(args);
    }
    if (g_reentryDepth > 0 || !pathname) {
        return (flags & (O_CREAT | O_TMPFILE)) ? orig_openat(dirfd, pathname, flags, mode) : orig_openat(dirfd, pathname, flags);
    }
    ReentryGuard guard;
    if (NativeIOEngine::isBlockedAntiDetectPath(pathname)) {
        errno = ENOENT;
        return -1;
    }
    if (NativeIOEngine::isProcMemoryBlocked(pathname)) {
        errno = EACCES;
        return -1;
    }
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, buf, sizeof(buf));
    return (flags & (O_CREAT | O_TMPFILE)) ? orig_openat(dirfd, target, flags, mode) : orig_openat(dirfd, target, flags);
}

int hook_openat64(int dirfd, const char *pathname, int flags, ...) {
    mode_t mode = 0;
    if (flags & (O_CREAT | O_TMPFILE)) {
        va_list args;
        va_start(args, flags);
        mode = static_cast<mode_t>(va_arg(args, int));
        va_end(args);
    }
    if (g_reentryDepth > 0 || !pathname) {
        return (flags & (O_CREAT | O_TMPFILE)) ? orig_openat64(dirfd, pathname, flags, mode) : orig_openat64(dirfd, pathname, flags);
    }
    ReentryGuard guard;
    if (NativeIOEngine::isBlockedAntiDetectPath(pathname)) {
        errno = ENOENT;
        return -1;
    }
    if (NativeIOEngine::isProcMemoryBlocked(pathname)) {
        errno = EACCES;
        return -1;
    }
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, buf, sizeof(buf));
    return (flags & (O_CREAT | O_TMPFILE)) ? orig_openat64(dirfd, target, flags, mode) : orig_openat64(dirfd, target, flags);
}

FILE *hook_fopen(const char *pathname, const char *mode) {
    if (g_reentryDepth > 0 || !pathname) {
        return orig_fopen(pathname, mode);
    }
    ReentryGuard guard;
    if (NativeIOEngine::isBlockedAntiDetectPath(pathname)) {
        errno = ENOENT;
        return nullptr;
    }
    if (NativeIOEngine::isProcMemoryBlocked(pathname)) {
        errno = EACCES;
        return nullptr;
    }
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, buf, sizeof(buf));
    return orig_fopen(target, mode);
}

int hook_access(const char *pathname, int mode) {
    if (g_reentryDepth > 0 || !pathname) {
        return orig_access(pathname, mode);
    }
    ReentryGuard guard;
    if (NativeIOEngine::isBlockedAntiDetectPath(pathname)) {
        errno = ENOENT;
        return -1;
    }
    if (NativeIOEngine::isProcMemoryBlocked(pathname)) {
        errno = EACCES;
        return -1;
    }
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, buf, sizeof(buf));
    return orig_access(target, mode);
}

int hook_faccessat(int dirfd, const char *pathname, int mode, int flags) {
    if (g_reentryDepth > 0 || !pathname) {
        return orig_faccessat(dirfd, pathname, mode, flags);
    }
    ReentryGuard guard;
    if (NativeIOEngine::isBlockedAntiDetectPath(pathname)) {
        errno = ENOENT;
        return -1;
    }
    if (NativeIOEngine::isProcMemoryBlocked(pathname)) {
        errno = EACCES;
        return -1;
    }
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, buf, sizeof(buf));
    return orig_faccessat(dirfd, target, mode, flags);
}

int hook_stat(const char *pathname, struct stat *statbuf) {
    if (g_reentryDepth > 0 || !pathname) {
        return orig_stat(pathname, statbuf);
    }
    ReentryGuard guard;
    if (NativeIOEngine::isBlockedAntiDetectPath(pathname)) {
        errno = ENOENT;
        return -1;
    }
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, buf, sizeof(buf));
    return orig_stat(target, statbuf);
}

int hook_lstat(const char *pathname, struct stat *statbuf) {
    if (g_reentryDepth > 0 || !pathname) {
        return orig_lstat(pathname, statbuf);
    }
    ReentryGuard guard;
    if (NativeIOEngine::isBlockedAntiDetectPath(pathname)) {
        errno = ENOENT;
        return -1;
    }
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, buf, sizeof(buf));
    return orig_lstat(target, statbuf);
}

int hook_fstatat(int dirfd, const char *pathname, struct stat *statbuf, int flags) {
    if (g_reentryDepth > 0 || !pathname) {
        return orig_fstatat(dirfd, pathname, statbuf, flags);
    }
    ReentryGuard guard;
    if (NativeIOEngine::isBlockedAntiDetectPath(pathname)) {
        errno = ENOENT;
        return -1;
    }
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, buf, sizeof(buf));
    return orig_fstatat(dirfd, target, statbuf, flags);
}

DIR *hook_opendir(const char *name) {
    if (g_reentryDepth > 0 || !name) {
        return orig_opendir(name);
    }
    ReentryGuard guard;
    if (NativeIOEngine::isBlockedAntiDetectPath(name)) {
        errno = ENOENT;
        return nullptr;
    }
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(name, buf, sizeof(buf));
    return orig_opendir(target);
}

ssize_t hook_readlink(const char *pathname, char *buf, size_t bufsiz) {
    if (g_reentryDepth > 0 || !pathname) {
        return orig_readlink(pathname, buf, bufsiz);
    }
    ReentryGuard guard;
    if (NativeIOEngine::isBlockedAntiDetectPath(pathname)) {
        errno = ENOENT;
        return -1;
    }
    char pathBuf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, pathBuf, sizeof(pathBuf));
    return orig_readlink(target, buf, bufsiz);
}

ssize_t hook_readlinkat(int dirfd, const char *pathname, char *buf, size_t bufsiz) {
    if (g_reentryDepth > 0 || !pathname) {
        return orig_readlinkat(dirfd, pathname, buf, bufsiz);
    }
    ReentryGuard guard;
    if (NativeIOEngine::isBlockedAntiDetectPath(pathname)) {
        errno = ENOENT;
        return -1;
    }
    char pathBuf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, pathBuf, sizeof(pathBuf));
    return orig_readlinkat(dirfd, target, buf, bufsiz);
}

int hook_chdir(const char *path) {
    if (g_reentryDepth > 0 || !path) {
        return orig_chdir(path);
    }
    ReentryGuard guard;
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(path, buf, sizeof(buf));
    return orig_chdir(target);
}

int hook_mkdir(const char *pathname, mode_t mode) {
    if (g_reentryDepth > 0 || !pathname) {
        return orig_mkdir(pathname, mode);
    }
    ReentryGuard guard;
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, buf, sizeof(buf));
    return orig_mkdir(target, mode);
}

int hook_mkdirat(int dirfd, const char *pathname, mode_t mode) {
    if (g_reentryDepth > 0 || !pathname) {
        return orig_mkdirat(dirfd, pathname, mode);
    }
    ReentryGuard guard;
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, buf, sizeof(buf));
    return orig_mkdirat(dirfd, target, mode);
}

int hook_unlink(const char *pathname) {
    if (g_reentryDepth > 0 || !pathname) {
        return orig_unlink(pathname);
    }
    ReentryGuard guard;
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, buf, sizeof(buf));
    return orig_unlink(target);
}

int hook_unlinkat(int dirfd, const char *pathname, int flags) {
    if (g_reentryDepth > 0 || !pathname) {
        return orig_unlinkat(dirfd, pathname, flags);
    }
    ReentryGuard guard;
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, buf, sizeof(buf));
    return orig_unlinkat(dirfd, target, flags);
}

int hook_rename(const char *oldpath, const char *newpath) {
    if (g_reentryDepth > 0 || !oldpath || !newpath) {
        return orig_rename(oldpath, newpath);
    }
    ReentryGuard guard;
    char oldBuf[PATH_MAX];
    char newBuf[PATH_MAX];
    const char *oldTarget = NativeIOEngine::redirectPath(oldpath, oldBuf, sizeof(oldBuf));
    const char *newTarget = NativeIOEngine::redirectPath(newpath, newBuf, sizeof(newBuf));
    return orig_rename(oldTarget, newTarget);
}

int hook_renameat(int olddirfd, const char *oldpath, int newdirfd, const char *newpath) {
    if (g_reentryDepth > 0 || !oldpath || !newpath) {
        return orig_renameat(olddirfd, oldpath, newdirfd, newpath);
    }
    ReentryGuard guard;
    char oldBuf[PATH_MAX];
    char newBuf[PATH_MAX];
    const char *oldTarget = NativeIOEngine::redirectPath(oldpath, oldBuf, sizeof(oldBuf));
    const char *newTarget = NativeIOEngine::redirectPath(newpath, newBuf, sizeof(newBuf));
    return orig_renameat(olddirfd, oldTarget, newdirfd, newTarget);
}

int hook_symlink(const char *target, const char *linkpath) {
    if (g_reentryDepth > 0 || !target || !linkpath) {
        return orig_symlink(target, linkpath);
    }
    ReentryGuard guard;
    char targetBuf[PATH_MAX];
    char linkBuf[PATH_MAX];
    const char *rTarget = NativeIOEngine::redirectPath(target, targetBuf, sizeof(targetBuf));
    const char *rLink = NativeIOEngine::redirectPath(linkpath, linkBuf, sizeof(linkBuf));
    return orig_symlink(rTarget, rLink);
}

int hook_symlinkat(const char *target, int newdirfd, const char *linkpath) {
    if (g_reentryDepth > 0 || !target || !linkpath) {
        return orig_symlinkat(target, newdirfd, linkpath);
    }
    ReentryGuard guard;
    char targetBuf[PATH_MAX];
    char linkBuf[PATH_MAX];
    const char *rTarget = NativeIOEngine::redirectPath(target, targetBuf, sizeof(targetBuf));
    const char *rLink = NativeIOEngine::redirectPath(linkpath, linkBuf, sizeof(linkBuf));
    return orig_symlinkat(rTarget, newdirfd, rLink);
}

int hook_chmod(const char *pathname, mode_t mode) {
    if (g_reentryDepth > 0 || !pathname) {
        return orig_chmod(pathname, mode);
    }
    ReentryGuard guard;
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, buf, sizeof(buf));
    return orig_chmod(target, mode);
}

int hook_fchmodat(int dirfd, const char *pathname, mode_t mode, int flags) {
    if (g_reentryDepth > 0 || !pathname) {
        return orig_fchmodat(dirfd, pathname, mode, flags);
    }
    ReentryGuard guard;
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(pathname, buf, sizeof(buf));
    return orig_fchmodat(dirfd, target, mode, flags);
}

char *hook_realpath(const char *path, char *resolved_path) {
    if (g_reentryDepth > 0 || !path) {
        return orig_realpath(path, resolved_path);
    }
    ReentryGuard guard;
    char buf[PATH_MAX];
    const char *target = NativeIOEngine::redirectPath(path, buf, sizeof(buf));
    return orig_realpath(target, resolved_path);
}

long hook_ptrace(int request, ...) {
    va_list args;
    va_start(args, request);
    pid_t pid = va_arg(args, pid_t);
    void *addr = va_arg(args, void *);
    void *data = va_arg(args, void *);
    va_end(args);

    if (!g_ggSupport.load(std::memory_order_relaxed)) {
        if (request == PTRACE_ATTACH || request == PTRACE_SEIZE) {
            if (pid > 0 && pid != getpid() && !isOwnThreadPid(pid)) {
                errno = EPERM;
                return -1;
            }
        }
    }
    return orig_ptrace(request, pid, addr, data);
}

int hook_execve(const char *pathname, char *const argv[], char *const envp[]) {
    if (!pathname || !orig_execve) {
        errno = EINVAL;
        return -1;
    }
    ReentryGuard guard;

    if (NativeIOEngine::isBlockedAntiDetectPath(pathname)) {
        errno = ENOENT;
        return -1;
    }

    char redirBuf[PATH_MAX];
    std::string finalPath = NativeIOEngine::redirectPath(pathname, redirBuf, sizeof(redirBuf));

    std::vector<std::string> shebangArgs;
    for (int depth = 0; depth < 2; ++depth) {
        std::string interp, optArg;
        if (!readShebang(finalPath.c_str(), interp, optArg)) {
            break;
        }
        char interpBuf[PATH_MAX];
        std::string redirInterp = NativeIOEngine::redirectPath(interp.c_str(), interpBuf, sizeof(interpBuf));
        std::string currentScript = finalPath;
        shebangArgs.clear();
        shebangArgs.push_back(redirInterp);
        if (!optArg.empty()) {
            shebangArgs.push_back(optArg);
        }
        shebangArgs.push_back(currentScript);
        finalPath = redirInterp;
    }

    std::vector<char *> newArgv;
    if (!shebangArgs.empty()) {
        for (auto &s : shebangArgs) {
            newArgv.push_back(const_cast<char *>(s.c_str()));
        }
        if (argv && argv[0]) {
            for (int i = 1; argv[i] != nullptr; ++i) {
                newArgv.push_back(argv[i]);
            }
        }
        newArgv.push_back(nullptr);
    }

    std::string preloadSo;
    std::string procPidDir;
    {
        std::lock_guard<std::mutex> lock(g_configMutex);
        preloadSo = g_preloadSoPath;
        procPidDir = g_procPidMapDir;
    }
    std::string rulesSnapshot;
    {
        std::lock_guard<std::mutex> lock(g_rulesMutex);
        rulesSnapshot = g_serializedRules;
    }

    bool injectPreload = !preloadSo.empty() && isMatchingElfClass(finalPath.c_str());

    std::vector<std::string> envStorage;
    std::string existingLdPreload;
    if (envp) {
        for (int i = 0; envp[i] != nullptr; ++i) {
            const char *entry = envp[i];
            if (strncmp(entry, "LD_PRELOAD=", 11) == 0) {
                existingLdPreload = entry + 11;
                if (!injectPreload) {
                    envStorage.emplace_back(entry);
                }
            } else if (strncmp(entry, "BB_IO_RULES=", 12) == 0 ||
                       strncmp(entry, "BB_GG_MODE=", 11) == 0 ||
                       strncmp(entry, "BB_HIDE_ROOT=", 13) == 0 ||
                       strncmp(entry, "BB_PRELOAD_SO=", 14) == 0 ||
                       strncmp(entry, "BB_PROC_PID_DIR=", 16) == 0) {
                continue;
            } else {
                envStorage.emplace_back(entry);
            }
        }
    }

    if (injectPreload) {
        if (!existingLdPreload.empty() && existingLdPreload.find(preloadSo) == std::string::npos) {
            envStorage.emplace_back("LD_PRELOAD=" + preloadSo + ":" + existingLdPreload);
        } else {
            envStorage.emplace_back("LD_PRELOAD=" + preloadSo);
        }
        envStorage.emplace_back("BB_PRELOAD_SO=" + preloadSo);
    }
    if (!rulesSnapshot.empty()) {
        envStorage.emplace_back("BB_IO_RULES=" + rulesSnapshot);
    }
    envStorage.emplace_back(std::string("BB_GG_MODE=") + (g_ggSupport.load(std::memory_order_relaxed) ? "1" : "0"));
    envStorage.emplace_back(std::string("BB_HIDE_ROOT=") + (g_hideRoot.load(std::memory_order_relaxed) ? "1" : "0"));
    if (!procPidDir.empty()) {
        envStorage.emplace_back("BB_PROC_PID_DIR=" + procPidDir);
    }

    std::vector<char *> newEnvp;
    newEnvp.reserve(envStorage.size() + 1);
    for (auto &s : envStorage) {
        newEnvp.push_back(const_cast<char *>(s.c_str()));
    }
    newEnvp.push_back(nullptr);

    char *const *execArgv = newArgv.empty() ? argv : newArgv.data();
    return orig_execve(finalPath.c_str(), execArgv, newEnvp.data());
}

void *hook_dlopen(const char *filename, int flag) {
    char buf[PATH_MAX];
    const char *target = filename ? NativeIOEngine::redirectPath(filename, buf, sizeof(buf)) : nullptr;
    const void *caller = __builtin_return_address(0);
    void *res = orig_loader_dlopen
                    ? orig_loader_dlopen(target, flag, caller)
                    : (orig_dlopen ? orig_dlopen(target, flag) : dlopen(target, flag));
    if (res) {
        NativeIOEngine::refreshGotHooks();
    }
    return res;
}

void *hook_android_dlopen_ext(const char *filename, int flag, const void *extinfo) {
    char buf[PATH_MAX];
    const char *target = filename ? NativeIOEngine::redirectPath(filename, buf, sizeof(buf)) : nullptr;
    const void *caller = __builtin_return_address(0);
    void *res = orig_loader_android_dlopen_ext
                    ? orig_loader_android_dlopen_ext(target, flag, extinfo, caller)
                    : (orig_android_dlopen_ext ? orig_android_dlopen_ext(target, flag, extinfo)
                                               : (orig_loader_dlopen ? orig_loader_dlopen(target, flag, caller)
                                                                     : orig_dlopen(target, flag)));
    if (res) {
        NativeIOEngine::refreshGotHooks();
    }
    return res;
}

struct HookEntry {
    const char *name;
    void *replacement;
};

static const HookEntry kGotHooks[] = {
    {"open", reinterpret_cast<void *>(hook_open)},
    {"open64", reinterpret_cast<void *>(hook_open64)},
    {"openat", reinterpret_cast<void *>(hook_openat)},
    {"openat64", reinterpret_cast<void *>(hook_openat64)},
    {"fopen", reinterpret_cast<void *>(hook_fopen)},
    {"access", reinterpret_cast<void *>(hook_access)},
    {"faccessat", reinterpret_cast<void *>(hook_faccessat)},
    {"stat", reinterpret_cast<void *>(hook_stat)},
    {"lstat", reinterpret_cast<void *>(hook_lstat)},
    {"fstatat", reinterpret_cast<void *>(hook_fstatat)},
    {"opendir", reinterpret_cast<void *>(hook_opendir)},
    {"readlink", reinterpret_cast<void *>(hook_readlink)},
    {"readlinkat", reinterpret_cast<void *>(hook_readlinkat)},
    {"chdir", reinterpret_cast<void *>(hook_chdir)},
    {"mkdir", reinterpret_cast<void *>(hook_mkdir)},
    {"mkdirat", reinterpret_cast<void *>(hook_mkdirat)},
    {"unlink", reinterpret_cast<void *>(hook_unlink)},
    {"unlinkat", reinterpret_cast<void *>(hook_unlinkat)},
    {"rename", reinterpret_cast<void *>(hook_rename)},
    {"renameat", reinterpret_cast<void *>(hook_renameat)},
    {"symlink", reinterpret_cast<void *>(hook_symlink)},
    {"symlinkat", reinterpret_cast<void *>(hook_symlinkat)},
    {"chmod", reinterpret_cast<void *>(hook_chmod)},
    {"fchmodat", reinterpret_cast<void *>(hook_fchmodat)},
    {"realpath", reinterpret_cast<void *>(hook_realpath)},
    {"execve", reinterpret_cast<void *>(hook_execve)},
    {"ptrace", reinterpret_cast<void *>(hook_ptrace)},
};

void *findHookReplacement(const char *symName) {
    if (!symName) return nullptr;
    for (const auto &entry : kGotHooks) {
        if (strcmp(symName, entry.name) == 0) {
            return entry.replacement;
        }
    }
    return nullptr;
}

bool shouldSkipModule(const char *path) {
    if (!path || path[0] == '\0') return false;
    if (strstr(path, "/libc.so") ||
        strstr(path, "/libdl.so") ||
        strstr(path, "/libm.so") ||
        strstr(path, "/linker") ||
        strstr(path, "/libblackbox.so") ||
        strstr(path, "/libbcore_preload.so")) {
        return true;
    }
    return false;
}

bool patchGotSlot(void **slot, void *newVal) {
    if (!slot || !newVal || *slot == newVal) return false;
    long pageSize = sysconf(_SC_PAGESIZE);
    if (pageSize <= 0) pageSize = 4096;
    uintptr_t addr = reinterpret_cast<uintptr_t>(slot);
    uintptr_t pageStart = addr & ~(static_cast<uintptr_t>(pageSize) - 1);
    if (mprotect(reinterpret_cast<void *>(pageStart), static_cast<size_t>(pageSize),
                 PROT_READ | PROT_WRITE) != 0) {
        return false;
    }
    *slot = newVal;
    return true;
}

void patchModuleGot(struct dl_phdr_info *info) {
    if (!info || !info->dlpi_addr || !info->dlpi_phdr) return;
    if (shouldSkipModule(info->dlpi_name)) return;

    uintptr_t base = static_cast<uintptr_t>(info->dlpi_addr);
    {
        std::lock_guard<std::mutex> lock(g_gotMutex);
        if (g_patchedBases.find(base) != g_patchedBases.end()) {
            return;
        }
        g_patchedBases.insert(base);
    }

    uintptr_t minVaddr = UINTPTR_MAX;
    uintptr_t maxVaddr = 0;
    const ElfW(Dyn) *dyn = nullptr;
    for (ElfW(Half) i = 0; i < info->dlpi_phnum; ++i) {
        const ElfW(Phdr) &ph = info->dlpi_phdr[i];
        if (ph.p_type == PT_LOAD) {
            if (ph.p_vaddr < minVaddr) minVaddr = ph.p_vaddr;
            if (ph.p_vaddr + ph.p_memsz > maxVaddr) maxVaddr = ph.p_vaddr + ph.p_memsz;
        } else if (ph.p_type == PT_DYNAMIC) {
            dyn = reinterpret_cast<const ElfW(Dyn) *>(base + ph.p_vaddr);
        }
    }
    if (!dyn || minVaddr >= maxVaddr) return;

    uintptr_t modStart = base + minVaddr;
    uintptr_t modEnd = base + maxVaddr;
    auto toAbs = [base, modStart, modEnd](ElfW(Addr) val) -> uintptr_t {
        if (val == 0) return 0;
        if (val >= modStart && val < modEnd) return static_cast<uintptr_t>(val);
        return base + static_cast<uintptr_t>(val);
    };

    const ElfW(Sym) *symtab = nullptr;
    const char *strtab = nullptr;
    uintptr_t jmprel = 0;
    size_t pltrelsz = 0;
    ElfW(Sword) pltrelType = 0;
    uintptr_t rela = 0;
    size_t relasz = 0;
    uintptr_t rel = 0;
    size_t relsz = 0;

    for (const ElfW(Dyn) *d = dyn; d->d_tag != DT_NULL; ++d) {
        switch (d->d_tag) {
            case DT_SYMTAB:   symtab = reinterpret_cast<const ElfW(Sym) *>(toAbs(d->d_un.d_ptr)); break;
            case DT_STRTAB:   strtab = reinterpret_cast<const char *>(toAbs(d->d_un.d_ptr)); break;
            case DT_JMPREL:   jmprel = toAbs(d->d_un.d_ptr); break;
            case DT_PLTRELSZ: pltrelsz = d->d_un.d_val; break;
            case DT_PLTREL:   pltrelType = static_cast<ElfW(Sword)>(d->d_un.d_val); break;
            case DT_RELA:     rela = toAbs(d->d_un.d_ptr); break;
            case DT_RELASZ:   relasz = d->d_un.d_val; break;
            case DT_REL:      rel = toAbs(d->d_un.d_ptr); break;
            case DT_RELSZ:    relsz = d->d_un.d_val; break;
            default: break;
        }
    }
    if (!symtab || !strtab) return;

    auto inMod = [modStart, modEnd](uintptr_t p, size_t sz) -> bool {
        return p >= modStart && p + sz <= modEnd && p + sz >= p;
    };
    if (!inMod(reinterpret_cast<uintptr_t>(symtab), sizeof(ElfW(Sym))) ||
        !inMod(reinterpret_cast<uintptr_t>(strtab), 1)) {
        return;
    }

    auto processRelaTable = [&](uintptr_t tableAddr, size_t tableSize) {
        if (!tableAddr || tableSize == 0 || !inMod(tableAddr, tableSize)) return;
        size_t count = tableSize / sizeof(ElfW(Rela));
        const ElfW(Rela) *entries = reinterpret_cast<const ElfW(Rela) *>(tableAddr);
        for (size_t i = 0; i < count; ++i) {
            uint32_t symIdx = ELF_R_SYM(entries[i].r_info);
            if (symIdx == 0) continue;
            uintptr_t symAddr = reinterpret_cast<uintptr_t>(&symtab[symIdx]);
            if (!inMod(symAddr, sizeof(ElfW(Sym)))) continue;
            uintptr_t strAddr = reinterpret_cast<uintptr_t>(strtab) + symtab[symIdx].st_name;
            if (!inMod(strAddr, 1)) continue;
            const char *symName = reinterpret_cast<const char *>(strAddr);
            void *rep = findHookReplacement(symName);
            if (rep) {
                uintptr_t slotAddr = base + static_cast<uintptr_t>(entries[i].r_offset);
                if (inMod(slotAddr, sizeof(void *))) {
                    patchGotSlot(reinterpret_cast<void **>(slotAddr), rep);
                }
            }
        }
    };

    auto processRelTable = [&](uintptr_t tableAddr, size_t tableSize) {
        if (!tableAddr || tableSize == 0 || !inMod(tableAddr, tableSize)) return;
        size_t count = tableSize / sizeof(ElfW(Rel));
        const ElfW(Rel) *entries = reinterpret_cast<const ElfW(Rel) *>(tableAddr);
        for (size_t i = 0; i < count; ++i) {
            uint32_t symIdx = ELF_R_SYM(entries[i].r_info);
            if (symIdx == 0) continue;
            uintptr_t symAddr = reinterpret_cast<uintptr_t>(&symtab[symIdx]);
            if (!inMod(symAddr, sizeof(ElfW(Sym)))) continue;
            uintptr_t strAddr = reinterpret_cast<uintptr_t>(strtab) + symtab[symIdx].st_name;
            if (!inMod(strAddr, 1)) continue;
            const char *symName = reinterpret_cast<const char *>(strAddr);
            void *rep = findHookReplacement(symName);
            if (rep) {
                uintptr_t slotAddr = base + static_cast<uintptr_t>(entries[i].r_offset);
                if (inMod(slotAddr, sizeof(void *))) {
                    patchGotSlot(reinterpret_cast<void **>(slotAddr), rep);
                }
            }
        }
    };

    if (jmprel && pltrelsz > 0) {
        if (pltrelType == DT_RELA) {
            processRelaTable(jmprel, pltrelsz);
        } else {
            processRelTable(jmprel, pltrelsz);
        }
    }
    processRelaTable(rela, relasz);
    processRelTable(rel, relsz);
}

int iteratePhdrCallback(struct dl_phdr_info *info, size_t size, void *data) {
    (void)size;
    (void)data;
    patchModuleGot(info);
    return 0;
}

} // namespace

void NativeIOEngine::addRule(const char *targetPath, const char *relocatePath) {
    if (!targetPath || !relocatePath || targetPath[0] == '\0' || relocatePath[0] == '\0') {
        return;
    }
    std::lock_guard<std::mutex> lock(g_rulesMutex);
    for (const auto &rule : g_rules) {
        if (rule.target == targetPath) {
            return;
        }
    }
    g_rules.push_back({targetPath, relocatePath});
    std::sort(g_rules.begin(), g_rules.end(), [](const IORule &a, const IORule &b) {
        return a.target.size() > b.target.size();
    });
    rebuildSerializedRulesLocked();
}

void NativeIOEngine::clearRules() {
    std::lock_guard<std::mutex> lock(g_rulesMutex);
    g_rules.clear();
    g_serializedRules.clear();
}

void NativeIOEngine::setHideRoot(bool hideRoot) {
    g_hideRoot.store(hideRoot, std::memory_order_relaxed);
}

bool NativeIOEngine::isHideRoot() {
    return g_hideRoot.load(std::memory_order_relaxed);
}

void NativeIOEngine::setGameGuardianSupport(bool enabled) {
    g_ggSupport.store(enabled, std::memory_order_relaxed);
    if (enabled) {
        prctl(PR_SET_DUMPABLE, 1, 0, 0, 0);
        prctl(PR_SET_PTRACER, PR_SET_PTRACER_ANY, 0, 0, 0);
    } else {
        prctl(PR_SET_DUMPABLE, 0, 0, 0, 0);
    }
}

bool NativeIOEngine::isGameGuardianSupport() {
    return g_ggSupport.load(std::memory_order_relaxed);
}

void NativeIOEngine::setPreloadSoPath(const char *path) {
    std::lock_guard<std::mutex> lock(g_configMutex);
    g_preloadSoPath = path ? path : "";
}

const char *NativeIOEngine::getPreloadSoPath() {
    std::lock_guard<std::mutex> lock(g_configMutex);
    return g_preloadSoPath.c_str();
}

void NativeIOEngine::setProcPidMapDir(const char *dir) {
    std::lock_guard<std::mutex> lock(g_configMutex);
    g_procPidMapDir = dir ? dir : "";
}

const char *NativeIOEngine::getProcPidMapDir() {
    std::lock_guard<std::mutex> lock(g_configMutex);
    return g_procPidMapDir.c_str();
}

bool NativeIOEngine::isBlockedAntiDetectPath(const char *path) {
    if (!path || !g_hideRoot.load(std::memory_order_relaxed)) {
        return false;
    }
    for (int i = 0; kRootPaths[i] != nullptr; ++i) {
        if (strcmp(path, kRootPaths[i]) == 0) {
            return true;
        }
    }
    return false;
}

bool NativeIOEngine::isProcMemoryBlocked(const char *path) {
    if (!path || g_ggSupport.load(std::memory_order_relaxed)) {
        return false;
    }
    long pid = 0;
    const char *suffix = nullptr;
    if (!parseProcPidPath(path, &pid, &suffix)) {
        return false;
    }
    if (strcmp(suffix, "mem") == 0 ||
        strcmp(suffix, "maps") == 0 ||
        strcmp(suffix, "smaps") == 0 ||
        strcmp(suffix, "pagemap") == 0 ||
        strcmp(suffix, "environ") == 0 ||
        strcmp(suffix, "auxv") == 0) {
        return !isOwnThreadPid(pid);
    }
    return false;
}

const char *NativeIOEngine::redirectPath(const char *path, char *outBuf, size_t outSize) {
    if (!path || path[0] == '\0' || !outBuf || outSize == 0) {
        return path;
    }
    if (isFrameworkResourceNoise(path)) {
        return "/dev/null";
    }
    if (strstr(path, "/blackbox/") != nullptr) {
        return path;
    }

    if (g_ggSupport.load(std::memory_order_relaxed)) {
        long pid = 0;
        const char *suffix = nullptr;
        if (parseProcPidPath(path, &pid, &suffix) && strcmp(suffix, "cmdline") == 0) {
            std::string mapDir;
            {
                std::lock_guard<std::mutex> lock(g_configMutex);
                mapDir = g_procPidMapDir;
            }
            if (!mapDir.empty()) {
                int n = snprintf(outBuf, outSize, "%s/%ld", mapDir.c_str(), pid);
                if (n > 0 && static_cast<size_t>(n) < outSize) {
                    int acc = orig_access ? orig_access(outBuf, F_OK) : access(outBuf, F_OK);
                    if (acc == 0) {
                        return outBuf;
                    }
                }
            }
        }
    }

    size_t pathLen = strlen(path);
    std::lock_guard<std::mutex> lock(g_rulesMutex);
    for (const auto &rule : g_rules) {
        size_t tLen = rule.target.size();
        if (pathLen < tLen) continue;
        if (strncmp(path, rule.target.c_str(), tLen) == 0 &&
            (path[tLen] == '\0' || path[tLen] == '/')) {
            size_t rLen = rule.relocate.size();
            size_t tailLen = pathLen - tLen;
            if (rLen + tailLen + 1 <= outSize) {
                memcpy(outBuf, rule.relocate.data(), rLen);
                memcpy(outBuf + rLen, path + tLen, tailLen + 1);
                return outBuf;
            }
            break;
        }
    }
    return path;
}

void NativeIOEngine::initJni(JNIEnv *env) {
    if (!env || g_fileClass != nullptr) return;
    jclass cls = env->FindClass("java/io/File");
    if (cls) {
        g_fileClass = reinterpret_cast<jclass>(env->NewGlobalRef(cls));
        g_fileGetPath = env->GetMethodID(g_fileClass, "getAbsolutePath", "()Ljava/lang/String;");
        g_fileCtor = env->GetMethodID(g_fileClass, "<init>", "(Ljava/lang/String;)V");
        env->DeleteLocalRef(cls);
    }
}

jstring NativeIOEngine::redirectJString(JNIEnv *env, jstring path) {
    if (!env || !path) return path;
    const char *orig = env->GetStringUTFChars(path, nullptr);
    if (!orig) return path;

    char buf[PATH_MAX];
    const char *redir = redirectPath(orig, buf, sizeof(buf));
    jstring result = (redir == orig) ? path : env->NewStringUTF(redir);
    env->ReleaseStringUTFChars(path, orig);
    return result ? result : path;
}

jobject NativeIOEngine::redirectJFile(JNIEnv *env, jobject file) {
    if (!env || !file || !g_fileClass || !g_fileGetPath || !g_fileCtor) return file;
    jstring pathStr = reinterpret_cast<jstring>(env->CallObjectMethod(file, g_fileGetPath));
    if (!pathStr) return file;

    jstring redirStr = redirectJString(env, pathStr);
    jobject result = file;
    if (redirStr != pathStr) {
        result = env->NewObject(g_fileClass, g_fileCtor, redirStr);
        env->DeleteLocalRef(redirStr);
    }
    env->DeleteLocalRef(pathStr);
    return result ? result : file;
}

void NativeIOEngine::loadFromEnv() {
    const char *ggEnv = getenv("BB_GG_MODE");
    if (ggEnv) {
        setGameGuardianSupport(strcmp(ggEnv, "1") == 0);
    }
    const char *hideRootEnv = getenv("BB_HIDE_ROOT");
    if (hideRootEnv) {
        setHideRoot(strcmp(hideRootEnv, "1") == 0);
    }
    const char *preloadEnv = getenv("BB_PRELOAD_SO");
    if (preloadEnv && preloadEnv[0] != '\0') {
        setPreloadSoPath(preloadEnv);
    }
    const char *procDirEnv = getenv("BB_PROC_PID_DIR");
    if (procDirEnv && procDirEnv[0] != '\0') {
        setProcPidMapDir(procDirEnv);
    }
    const char *rulesEnv = getenv("BB_IO_RULES");
    if (rulesEnv && rulesEnv[0] != '\0') {
        std::string all(rulesEnv);
        size_t start = 0;
        while (start < all.size()) {
            size_t end = all.find('|', start);
            if (end == std::string::npos) end = all.size();
            std::string item = all.substr(start, end - start);
            size_t sep = item.find("=>");
            if (sep != std::string::npos) {
                std::string k = item.substr(0, sep);
                std::string v = item.substr(sep + 2);
                addRule(k.c_str(), v.c_str());
            }
            start = end + 1;
        }
    }
}

void NativeIOEngine::refreshGotHooks() {
    xdl_iterate_phdr(iteratePhdrCallback, nullptr, XDL_DEFAULT);
}

void NativeIOEngine::installLibcHooks() {
    bool expected = false;
    if (!g_hooksInstalled.compare_exchange_strong(expected, true)) {
        return;
    }
    resolveOriginalSymbols();
    refreshGotHooks();
    __android_log_print(ANDROID_LOG_DEBUG, "NativeIOEngine", "Safe PLT/GOT IO hooks installed");
}
