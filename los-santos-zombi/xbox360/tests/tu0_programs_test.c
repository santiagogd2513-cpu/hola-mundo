#include "../tu0_programs.h"

#include <assert.h>
#include <stdio.h>

enum { NAME_FIRST = 0x1005, NAME_SECOND = 0x2345, NAME_ABSENT = 0x8765 };
static uint32_t first[LSZ_PROGRAM_HEADER_SIZE / 4];
static uint32_t second[LSZ_PROGRAM_HEADER_SIZE / 4];
static uint32_t thread[LSZ_THREAD_HEADER_SIZE / 4];
static unsigned reads;

static uint32_t *view(uint32_t address)
{
    ++reads;
    if (address == 0x1000) return first;
    if (address == 0x2000) return second;
    if (address == 0x4000) return thread;
    return 0;
}

int main(void)
{
    LszProgramRegistry registry = {0};
    first[LSZ_PROGRAM_NAME] = NAME_FIRST;
    second[LSZ_PROGRAM_NAME] = NAME_SECOND;
    second[LSZ_PROGRAM_NATIVE_COUNT] = 17;
    second[LSZ_PROGRAM_NATIVES] = 0x81008000;
    assert(!lsz_lookup_program(&registry, NAME_FIRST, view) && !reads);

    registry.buckets[5] = 9;
    registry.links[9] = 72;
    registry.programs[9] = 0x1000;
    registry.programs[72] = 0x2000;
    assert(lsz_lookup_program(&registry, NAME_FIRST, view) == first);
    assert(lsz_lookup_program(&registry, NAME_SECOND, view) == second);
    assert(second[LSZ_PROGRAM_NATIVE_COUNT] == 17);
    assert(second[LSZ_PROGRAM_NATIVES] == 0x81008000);
    assert(!lsz_lookup_program(&registry, NAME_ABSENT, view));

    const LszScriptThreadEntry entry = { .thread = 0x4000, .selector = NAME_FIRST };
    thread[LSZ_THREAD_PROGRAM_HASH] = NAME_SECOND;
    assert(lsz_lookup_program(&registry, entry.selector, view) == first);
    const uint32_t name = lsz_thread_program_name(entry.thread, view);
    assert(lsz_lookup_program(&registry, name, view) == second);
    assert(!lsz_thread_program_name(0, view));
    assert(!lsz_thread_program_name(0x5000, view));
    thread[LSZ_THREAD_PROGRAM_HASH] = 0;
    assert(!lsz_thread_program_name(entry.thread, view));

    registry.programs[72] = 0x3000;
    assert(!lsz_lookup_program(&registry, NAME_SECOND, view));
    registry.links[9] = 128;
    assert(!lsz_lookup_program(&registry, NAME_SECOND, view));
    registry.links[9] = 9;
    reads = 0;
    assert(!lsz_lookup_program(&registry, NAME_ABSENT, view));
    assert(reads == LSZ_PROGRAM_SLOTS);

    puts("TU0: registro, colisiones e identificador de programa del hilo verificados");
}
