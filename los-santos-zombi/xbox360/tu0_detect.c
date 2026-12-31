#include "xsdk/plugin.h"
#include "tu0_title.h"

#include <stddef.h>

enum {
    XAM_GET_CURRENT_TITLE_ID = 0x1CF,
    XAM_GET_EXECUTION_ID = 0x280,
    XNOTIFY_QUEUE_UI = 656,
};

_Static_assert(offsetof(LszExecutionInfo, title_id) == 0xC, "XEX title ID offset");
_Static_assert(sizeof(LszExecutionInfo) == 0x18, "XEX execution info size");

typedef uint32_t (*GetCurrentTitleId)(void);
typedef uint32_t (*GetExecutionId)(const LszExecutionInfo **info);
typedef void (*NotifyQueueUI)(uint32_t type, uint32_t user, uint64_t areas,
                              const uint16_t *text, void *context);

static const uint16_t base_message[] = u"Los Santos Zombi: GTA V base detectado";
static const uint16_t update_message[] = u"Los Santos Zombi: GTA V tiene una actualizacion";

static void *xam_function(unsigned ordinal)
{
    HANDLE module = 0;
    void *address = NULL;
    if (XexGetModuleHandle("xam.xex", &module) != 0 || !module ||
        XexGetProcedureAddress(module, ordinal, &address) != 0) {
        return NULL;
    }
    return address;
}

static uint32_t show_message(void *context)
{
    NotifyQueueUI notify = (NotifyQueueUI)xam_function(XNOTIFY_QUEUE_UI);
    GetCurrentTitleId title_id = (GetCurrentTitleId)xam_function(XAM_GET_CURRENT_TITLE_ID);
    if (notify && title_id && title_id() == LSZ_GTA5_TITLE_ID) {
        notify(14, 0, 2, (const uint16_t *)context, NULL);
    }
    return 0;
}

static void finish_notification(uint32_t (*entry)(void *), void *context)
{
    ExTerminateThread(entry(context));
}

static void queue_message(const uint16_t *message)
{
    HANDLE thread = 0;
    uint32_t thread_id;
    if (NT_SUCCESS(ExCreateThread(&thread, 32 * 1024, &thread_id,
        (void *)finish_notification, (void *)show_message, (void *)message, 0)) && thread) {
        (void)NtClose(thread);
    }
}

void plugin_main(HANDLE module)
{
    (void)module;
    xsdk_plugin_log_open("\\Device\\Harddisk0\\Partition1\\LosSantosZombi-TU0.log");
    xsdk_plugin_log("TU0: detector activo, esperando GTA V.");

    const int64_t retry_interval = -20000000;  // two seconds
    const int64_t title_settle_interval = -100000000;
    LszExecutionInfo previous = {0};
    bool reported = false;
    for (;;) {
        (void)KeDelayExecutionThread(KERNEL_MODE, 0, &retry_interval);
        GetCurrentTitleId title_id = (GetCurrentTitleId)xam_function(XAM_GET_CURRENT_TITLE_ID);
        if (!title_id || title_id() != LSZ_GTA5_TITLE_ID) {
            reported = false;
            continue;
        }
        if (!reported) {
            (void)KeDelayExecutionThread(KERNEL_MODE, 0, &title_settle_interval);
            if (title_id() != LSZ_GTA5_TITLE_ID) continue;
        }

        GetExecutionId execution = (GetExecutionId)xam_function(XAM_GET_EXECUTION_ID);
        const LszExecutionInfo *current = NULL;
        if (!execution || execution(&current) != 0 || !current) continue;
        const LszExecutionInfo build = *current;
        const LszTitleKind kind = lsz_classify_title(&build);
        if (kind == LSZ_OTHER_TITLE) continue;
        if (reported && lsz_same_game_build(&previous, &build)) continue;

        reported = true;
        previous = build;
        xsdk_plugin_log("GTA V: media=%08X version=%08X base=%08X disco=%u/%u",
            (unsigned)build.media_id, (unsigned)build.version, (unsigned)build.base_version,
            (unsigned)build.disc_number, (unsigned)build.disc_count);
        if (kind == LSZ_BASE_TITLE_CANDIDATE) queue_message(base_message);
        if (kind == LSZ_UPDATED_TITLE) queue_message(update_message);
    }
}
