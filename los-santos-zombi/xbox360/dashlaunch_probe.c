#include "xsdk/plugin.h"
#include <stddef.h>

enum {
    XNOTIFY_QUEUE_UI_ORDINAL = 656,
    NOTIFY_PERSONAL_MESSAGE = 14,
    NOTIFY_SYSTEM_AREA = 2,
};

typedef void (*NotifyQueueUI)(uint32_t type, uint32_t user, uint64_t areas,
                              const uint16_t *text, void *context);

static const uint16_t load_message[] = u"Los Santos Zombi: plugin cargado";

static uint32_t show_notification(void *context)
{
    const NotifyQueueUI notify = (NotifyQueueUI)context;
    notify(NOTIFY_PERSONAL_MESSAGE, 0, NOTIFY_SYSTEM_AREA, load_message, NULL);
    xsdk_plugin_log("v2: solicitud de aviso enviada a XAM.");
    return 0;
}

static void run_notification(uint32_t (*entry)(void *), void *context)
{
    ExTerminateThread(entry(context));
}

static bool queue_boot_notification(void)
{
    HANDLE xam = 0;
    void *address = NULL;
    if (XexGetModuleHandle("xam.xex", &xam) != 0 || !xam ||
        !NT_SUCCESS(XexGetProcedureAddress(xam, XNOTIFY_QUEUE_UI_ORDINAL, &address)) ||
        !address) {
        return false;
    }

    HANDLE thread = 0;
    uint32_t thread_id;
    const NTSTATUS status = ExCreateThread(&thread, 32 * 1024, &thread_id,
        (void *)run_notification, (void *)show_notification, address, 0);
    if (!NT_SUCCESS(status) || !thread) return false;
    (void)NtClose(thread);
    return true;
}

void plugin_main(HANDLE module)
{
    (void)module;
    xsdk_plugin_log_open("\\Device\\Harddisk0\\Partition1\\LosSantosZombi-prueba.log");
    xsdk_plugin_log("v2: Dash Launch cargo el modulo de diagnostico.");

    // Let the dashboard initialize. Relative kernel intervals are in 100 ns units.
    const int64_t dashboard_delay = -150000000;
    const int64_t retry_delay = -30000000;
    (void)KeDelayExecutionThread(KERNEL_MODE, 0, &dashboard_delay);
    bool queued = false;
    for (unsigned attempt = 0; attempt < 5; ++attempt) {
        if (queue_boot_notification()) {
            queued = true;
            break;
        }
        if (attempt < 4) (void)KeDelayExecutionThread(KERNEL_MODE, 0, &retry_delay);
    }
    if (!queued) xsdk_plugin_log("v2: XAM no acepto iniciar el hilo del aviso.");

    // End this worker and keep the module resident until shutdown.
    ExTerminateThread(0);
}
