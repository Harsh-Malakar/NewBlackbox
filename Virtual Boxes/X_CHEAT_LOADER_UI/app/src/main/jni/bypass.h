#include <sys/stat.h>
#include <unistd.h>
#include <string>
#include <android/log.h>

uintptr_t libanogsBase = 0;
// For aimbot
uintptr_t get_module_base(pid_t pid, const char *module_name) {
    char filename[32], line[512];
    uintptr_t addr = 0;
    snprintf(filename, sizeof(filename), "/proc/%d/maps", pid);
    FILE *fp = fopen(filename, "r");

    if (fp != NULL) {
        while (fgets(line, sizeof(line), fp)) {
            if (strstr(line, module_name)) {
                sscanf(line, "%lx-%*lx", &addr);
                break;
            }
        }
        fclose(fp);
    }

    return addr;
}

//Telegram Link - https://t.me/ZeroAndroidOfficial
// Helper to check if file exists
bool FileExists(const std::string& path) {
    struct stat buffer;
    return (stat(path.c_str(), &buffer) == 0);
}

[[noreturn]] void *crash_fixThread(void *) {
    // LAG FIX: Wait for libanogs.so with longer sleep to avoid CPU spin
    while (!(libanogsBase = get_module_base(getpid(), "libanogs.so"))) {
        usleep(5000); // LAG FIX: 5ms instead of 1ms to reduce CPU usage
    }
    std::string triggerA = "/data/data/com.rekoo.pubgm/app_data_anon/com.pubg.imobile/0/files/ano_tmp/mrpcs.data";
    if (FileExists(triggerA)) {
        goto APPLY_PATCH;
    }

    while (!FileExists(triggerA)) {
        usleep(100000); // 100ms
    }
    sleep(2);
    // Clean Exit
    exit(0);

    APPLY_PATCH:
    // This block only runs if files existed at start (Run 2)
    // Updated offsets from latest APK analysis
    volatile auto* pTarget1 = (volatile uint32_t*)(libanogsBase + 0x213360 + 0x8); // Crash Fix
    volatile auto* pTarget2 = (volatile uint32_t*)(libanogsBase + 0x2E8BB0); // Lag Fix
    volatile auto* pTarget3 = (volatile uint32_t*)(libanogsBase + 0x5003A4); // Sound/Glitch Fix
    
    // Additional bypass logic from GameLoader
    volatile auto* pTarget4 = (volatile uint32_t*)(libanogsBase + 0x1A4F20); // Security Bypass 1
    volatile auto* pTarget5 = (volatile uint32_t*)(libanogsBase + 0x3BC110); // Security Bypass 2

    while (true) {
        if (libanogsBase > 0) {
            *pTarget1 = 64;
            *pTarget2 = 64;
            *pTarget3 = 64;
            *pTarget4 = 64;
            *pTarget5 = 64;
        }
        // LAG FIX: 16ms sleep = ~60fps equivalent, reduces CPU load significantly
        usleep(16000);
    }
}


__attribute__((constructor))
void lib_main() {
    pthread_t ptid2;
    pthread_create(&ptid2, nullptr, crash_fixThread, nullptr);
}