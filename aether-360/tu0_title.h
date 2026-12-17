#ifndef LSZ_TU0_TITLE_H
#define LSZ_TU0_TITLE_H

#include <stdbool.h>
#include <stdint.h>

#define LSZ_GTA5_TITLE_ID UINT32_C(0x545408A7)

typedef struct {
    uint32_t media_id;
    uint32_t version;
    uint32_t base_version;
    uint32_t title_id;
    uint8_t platform;
    uint8_t executable_table;
    uint8_t disc_number;
    uint8_t disc_count;
    uint32_t savegame_id;
} LszExecutionInfo;

typedef enum {
    LSZ_OTHER_TITLE,
    LSZ_INSTALL_DISC,
    LSZ_UPDATED_TITLE,
    LSZ_BASE_TITLE_CANDIDATE
} LszTitleKind;

static inline LszTitleKind lsz_classify_title(const LszExecutionInfo *info)
{
    if (info->title_id != LSZ_GTA5_TITLE_ID) return LSZ_OTHER_TITLE;
    if (info->disc_count > 1 && info->disc_number == 1) return LSZ_INSTALL_DISC;
    if (info->version != info->base_version) return LSZ_UPDATED_TITLE;
    return LSZ_BASE_TITLE_CANDIDATE;
}

static inline bool lsz_same_game_build(const LszExecutionInfo *a, const LszExecutionInfo *b)
{
    return a->media_id == b->media_id && a->version == b->version &&
           a->base_version == b->base_version && a->title_id == b->title_id &&
           a->disc_number == b->disc_number && a->disc_count == b->disc_count;
}

#endif
