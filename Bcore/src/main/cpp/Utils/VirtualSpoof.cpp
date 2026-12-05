#include "VirtualSpoof.h"

#include <android/log.h>
#include <sys/system_properties.h>
#include <string.h>

#include <atomic>
#include <mutex>
#include <string>
#include <unordered_map>

#include "Dobby/dobby.h"
#include "xdl.h"

#define LOG_TAG "VirtualSpoof"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)

namespace {

std::atomic<bool> g_spoofEnabled{false};
std::atomic<bool> g_propHookInstalled{false};
std::mutex g_propMutex;
std::unordered_map<std::string, std::string> g_spoofedProps;

int (*orig_system_property_get)(const char *name, char *value) = nullptr;

int my_system_property_get(const char *name, char *value) {
    if (name && value && g_spoofEnabled.load(std::memory_order_relaxed)) {
        std::lock_guard<std::mutex> lock(g_propMutex);
        auto it = g_spoofedProps.find(name);
        if (it != g_spoofedProps.end()) {
            size_t len = it->second.size();
            if (len >= PROP_VALUE_MAX) {
                len = PROP_VALUE_MAX - 1;
            }
            memcpy(value, it->second.data(), len);
            value[len] = '\0';
            return static_cast<int>(len);
        }
    }
    if (orig_system_property_get) {
        return orig_system_property_get(name, value);
    }
    if (value) value[0] = '\0';
    return 0;
}

void ensureHookInstalled() {
    bool expected = false;
    if (!g_propHookInstalled.compare_exchange_strong(expected, true)) {
        return;
    }
    void *handle = xdl_open("libc.so", XDL_DEFAULT);
    if (!handle) {
        return;
    }
    size_t symSize = 0;
    void *target = xdl_dsym(handle, "__system_property_get", &symSize);
    if (target && (symSize == 0 || symSize >= 20)) {
        if (DobbyHook(target, reinterpret_cast<void *>(my_system_property_get),
                      reinterpret_cast<void **>(&orig_system_property_get)) == 0) {
            LOGD("VirtualSpoof: __system_property_get hook installed");
        }
    }
    xdl_close(handle);
}

} // namespace

void VirtualSpoof::setEnabled(bool enabled) {
    g_spoofEnabled.store(enabled, std::memory_order_relaxed);
    if (enabled) {
        ensureHookInstalled();
    }
}

void VirtualSpoof::setProperty(const char *key, const char *value) {
    if (!key || !value) return;
    std::lock_guard<std::mutex> lock(g_propMutex);
    g_spoofedProps[key] = value;
}

void VirtualSpoof::clearProperties() {
    std::lock_guard<std::mutex> lock(g_propMutex);
    g_spoofedProps.clear();
}
