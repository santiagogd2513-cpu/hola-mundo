#ifndef LSZ_STORAGE_H
#define LSZ_STORAGE_H

#include <stdbool.h>

enum { LSZ_PATH_CAPACITY = 96 };

bool lsz_storage_start(void);
bool lsz_storage_path(char path[LSZ_PATH_CAPACITY], const char *filename);

#endif
