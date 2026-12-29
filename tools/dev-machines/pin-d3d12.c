// LD_PRELOAD on WSL, built by linux-setup.sh: libd3d12core leaves a thread-cleanup function registered when it is unloaded, and a thread ending
// after that calls unmapped code. Holding the library loaded from the moment it registers one stops the crash.
#define _GNU_SOURCE
#include <dlfcn.h>
#include <pthread.h>
#include <string.h>

int pthread_key_create(pthread_key_t *key, void (*destructor)(void *)) {
    static int (*real)(pthread_key_t *, void (*)(void *));
    if (!real) real = dlsym(RTLD_NEXT, "pthread_key_create");
    Dl_info info;
    if (destructor && dladdr((void *) destructor, &info) && strstr(info.dli_fname, "libd3d12core"))
        dlopen(info.dli_fname, RTLD_LAZY | RTLD_NOLOAD | RTLD_NODELETE);
    return real(key, destructor);
}
