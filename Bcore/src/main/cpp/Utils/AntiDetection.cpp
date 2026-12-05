#include "NativeIOEngine.h"

// Anti-detection rules are now unified and dynamically controlled inside NativeIOEngine
// based on user Settings (Hide Root vs GameGuardian Memory Editing mode).
void antidetection_noop_anchor() {}
