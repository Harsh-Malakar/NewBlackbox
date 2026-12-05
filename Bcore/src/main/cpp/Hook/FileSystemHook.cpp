#include "FileSystemHook.h"
#include "Utils/NativeIOEngine.h"

void FileSystemHook::init() {
    NativeIOEngine::installLibcHooks();
}
