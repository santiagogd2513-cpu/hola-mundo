#ifndef LSZ_TU0_PROGRAMS_H
#define LSZ_TU0_PROGRAMS_H

#include <stdint.h>

enum {
    LSZ_THREAD_PROGRAM_HASH = 0x08 / 4,
    LSZ_THREAD_HEADER_SIZE = 0x0c,
    LSZ_PROGRAM_BUCKETS = 32,
    LSZ_PROGRAM_SLOTS = 128,
    LSZ_PROGRAM_NAME = 0x38 / 4,
    LSZ_PROGRAM_NATIVE_COUNT = 0x20 / 4,
    LSZ_PROGRAM_NATIVES = 0x2c / 4,
    LSZ_PROGRAM_HEADER_SIZE = 0x3c,
};

typedef struct {
    uint32_t thread;
    uint32_t selector;
    uint32_t scratch;
} LszScriptThreadEntry;

_Static_assert(sizeof(LszScriptThreadEntry) == 0x0c, "TU0 script thread entry");

typedef struct {
    uint8_t free_slot;
    uint8_t buckets[LSZ_PROGRAM_BUCKETS];
    uint8_t links[LSZ_PROGRAM_SLOTS];
    uint8_t padding[3];
    uint32_t programs[LSZ_PROGRAM_SLOTS];
} LszProgramRegistry;

_Static_assert(__builtin_offsetof(LszProgramRegistry, programs) == 0xa4, "TU0 program registry");

typedef uint32_t *(*LszProgramMemory)(uint32_t address);

static inline uint32_t lsz_thread_program_name(uint32_t address, LszProgramMemory view)
{
    if (!address) return 0;
    const volatile uint32_t *thread = view(address);
    return thread ? thread[LSZ_THREAD_PROGRAM_HASH] : 0;
}

// The caller holds the registry lock and checks the header of each candidate.
static inline uint32_t *lsz_lookup_program(const LszProgramRegistry *registry, uint32_t name,
                                            LszProgramMemory view)
{
    unsigned slot = registry->buckets[name & (LSZ_PROGRAM_BUCKETS - 1)];
    for (unsigned traversed = 0; slot && slot < LSZ_PROGRAM_SLOTS &&
         traversed < LSZ_PROGRAM_SLOTS; ++traversed) {
        uint32_t *program = view(registry->programs[slot]);
        if (!program) return 0;
        if (program[LSZ_PROGRAM_NAME] == name) return program;
        slot = registry->links[slot];
    }
    return 0;
}

#endif
