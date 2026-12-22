#include <stdlib.h>

// A Kotlin/Native static cache holds every cinterop wrapper of its library. The wrappers of
// sqliter-driver and crashkios call these three functions, which no iOS SDK has, and no Kotlin
// code of the app calls them. The linker takes this file only when a symbol is still undefined.
void sqlite3_enable_load_extension(void) { abort(); }
void sqlite3_load_extension(void) { abort(); }
void xpc_debugger_api_misuse_info(void) { abort(); }
