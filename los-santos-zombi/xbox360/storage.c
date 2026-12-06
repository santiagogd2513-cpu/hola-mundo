#include "storage.h"

#include <stddef.h>
#include "xsdk/plugin.h"

static const char *const roots[] = {
    "\\Device\\Harddisk0\\Partition1\\",
    "\\Device\\Mass0\\",
    "\\Device\\Mass1\\",
    "\\Device\\Mass2\\",
};

static const char *root;
static char log_path[LSZ_PATH_CAPACITY];

static bool join(char path[LSZ_PATH_CAPACITY], const char *prefix, const char *name)
{
    unsigned index = 0;
    while (*prefix && index + 1 < LSZ_PATH_CAPACITY) path[index++] = *prefix++;
    while (*name && index + 1 < LSZ_PATH_CAPACITY) path[index++] = *name++;
    path[index] = '\0';
    return !*prefix && !*name;
}

bool lsz_storage_path(char path[LSZ_PATH_CAPACITY], const char *filename)
{
    const char *current = __atomic_load_n(&root, __ATOMIC_ACQUIRE);
    return current && join(path, current, filename);
}

bool lsz_storage_start(void)
{
    if (__atomic_load_n(&root, __ATOMIC_ACQUIRE)) return true;
    for (unsigned i = 0; i < sizeof(roots) / sizeof(*roots); ++i) {
        if (!join(log_path, roots[i], "LosSantosZombi-V1.log")) continue;
        uint16_t size = 0;
        while (log_path[size]) ++size;
        const ANSI_STRING name = { .length = size, .maximum_length = size + 1, .pointer = log_path };
        const OBJECT_ATTRIBUTES attributes = { .name = &name };
        IO_STATUS_BLOCK io;
        HANDLE file = 0;
        if (!NT_SUCCESS(NtCreateFile(&file, GENERIC_WRITE | SYNCHRONIZE, &attributes, &io,
            NULL, FILE_ATTRIBUTE_NORMAL, FILE_SHARE_READ, FILE_OPEN_IF,
            FILE_SYNCHRONOUS_IO_NONALERT | FILE_NON_DIRECTORY_FILE))) continue;
        (void)NtClose(file);
        xsdk_plugin_log_open(log_path);
        __atomic_store_n(&root, roots[i], __ATOMIC_RELEASE);
        return true;
    }
    return false;
}
