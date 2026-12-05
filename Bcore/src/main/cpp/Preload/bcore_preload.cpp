#include "Utils/NativeIOEngine.h"

__attribute__((constructor)) static void bcore_preload_init() {
    NativeIOEngine::loadFromEnv();
    NativeIOEngine::installLibcHooks();
}
