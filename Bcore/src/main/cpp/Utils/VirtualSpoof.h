#ifndef BLACKBOX_VIRTUAL_SPOOF_H
#define BLACKBOX_VIRTUAL_SPOOF_H

class VirtualSpoof {
public:
    static void setEnabled(bool enabled);
    static void setProperty(const char *key, const char *value);
    static void clearProperties();
};

#endif // BLACKBOX_VIRTUAL_SPOOF_H
