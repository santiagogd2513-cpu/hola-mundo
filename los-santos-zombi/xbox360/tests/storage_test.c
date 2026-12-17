#include "../storage.h"
#include "xsdk/plugin.h"

#include <assert.h>
#include <stddef.h>
#include <string.h>

static const char *writable;
static char written[LSZ_PATH_CAPACITY];
static unsigned attempts;

NTSTATUS NtCreateFile(HANDLE *handle, uint32_t access, const OBJECT_ATTRIBUTES *attributes,
    IO_STATUS_BLOCK *io, const uint64_t *bytes, uint32_t flags, uint32_t share,
    uint32_t disposition, uint32_t options)
{
    (void)io; (void)bytes; (void)flags; (void)share; (void)options;
    ++attempts;
    assert(access & GENERIC_WRITE);
    assert(disposition == FILE_OPEN_IF);
    const char *path = attributes->name->pointer;
    if (!writable || strcmp(path, writable)) return (NTSTATUS)0xc000000eu;
    assert(attributes->name->length == strlen(path));
    *handle = 3;
    return 0;
}

NTSTATUS NtClose(HANDLE handle)
{
    assert(handle == 3);
    return 0;
}

void xsdk_plugin_log_open(const char *path)
{
    assert(strlen(path) < sizeof(written));
    strcpy(written, path);
}

int main(void)
{
    char path[LSZ_PATH_CAPACITY];
    assert(!lsz_storage_path(path, "before.dat"));
    assert(!lsz_storage_start() && attempts == 4);
    writable = "\\Device\\Mass1\\LosSantosZombi-V1.log";
    assert(lsz_storage_start() && attempts == 7);
    assert(strcmp(written, writable) == 0);
    assert(lsz_storage_path(path, "LosSantosZombi-Casas-A.dat"));
    assert(strcmp(path, "\\Device\\Mass1\\LosSantosZombi-Casas-A.dat") == 0);
    assert(lsz_storage_start() && attempts == 7);
}
