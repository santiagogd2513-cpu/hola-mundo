/* cc -O2 -Wall -Wextra -o /tmp/c tests/test_config.c && /tmp/c */
#include <stdio.h>
#include <string.h>
#include "../pae_config.h"

static int failures;
#define CHECK(cond, msg) do { if (!(cond)) { ++failures; printf("FALLA: %s\n", msg); } } while (0)

int main(int argc, char **argv)
{
    PaeConfig c;
    pae_config_defaults(&c);
    CHECK(c.enabled == 1 && c.max_storms == 4 && c.storm_rate == 100, "valores por defecto");
    pae_config_text(&c,
                    "# comentario\r\n"
                    "[General]\r\n"
                    "  Enabled = no\r\n"
                    "max_storms=9 ; se pasa: queda en 6\n"
                    "storm_rate = 250\n"
                    "debug_hud = si\n"
                    "time_scale = abc\n"
                    "thunder_sound = TRUENO_LEJOS   # el del RPF\n"
                    "curtain_effect =\n"
                    "linea sin igual\n"
                    "clave_rara = 5\n"
                    "seed = 12345");
    CHECK(c.enabled == 0, "enabled = no");
    CHECK(c.max_storms == 6, "max_storms se recorta a 6");
    CHECK(c.storm_rate == 250, "storm_rate");
    CHECK(c.debug_hud == 1, "debug_hud = si");
    CHECK(c.time_scale == 100, "un número malo deja el valor anterior");
    CHECK(strcmp(c.thunder_sound, "TRUENO_LEJOS") == 0, "texto sin el comentario");
    CHECK(c.curtain_effect[0] == 0, "texto vacío apaga el efecto");
    CHECK(c.seed == 12345, "seed al final sin salto de línea");
    CHECK(strcmp(c.fog_modifier, "pae_fog") == 0, "lo que no se toca queda por defecto");

    // El .ini que va en el zip debe leerse sin cambiar nada raro.
    if (argc > 1) {
        static char text[8192];
        FILE *f = fopen(argv[1], "rb");
        const size_t n = f ? fread(text, 1, sizeof text - 1, f) : 0;
        if (f) fclose(f);
        text[n] = 0;
        PaeConfig d, e;
        pae_config_defaults(&d);
        pae_config_defaults(&e);
        pae_config_text(&e, text);
        CHECK(n > 0, "no se pudo leer el .ini");
        CHECK(memcmp(&d, &e, sizeof d) == 0, "el .ini del zip debe dar los mismos valores por defecto");
    }
    printf(failures ? "%d fallas\n" : "Configuración bien\n", failures);
    return failures != 0;
}
