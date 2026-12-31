/*
 * Todas las pinturas del juego, en el orden y los grupos de sus propios talleres (metalizadas, clásicas, mates, metales y
 * cromo), y después las que el taller no vende: gastadas, utilitarias y sueltas. Cada fila es {color, brillo, grupo}: el brillo es
 * el perlado que el taller le pone a esa pintura, que es lo que distingue una metalizada de una clásica del mismo color.
 */

enum { PAINT_COLORS = 158 };  // del 0 al 157
static const char *const paint_names[PAINT_COLORS] = {
    "Negro", "Grafito", "Acero negro", "Plata oscuro", "Plata", "Plata azulado",
    "Acero laminado", "Plata sombra", "Plata piedra", "Plata medianoche", "Hierro fundido", "Antracita",
    "Negro", "Gris", "Gris claro", "Negro", "Negro brillante", "Plata oscuro",
    "Plata", "Gris metralleta", "Plata sombra", "Negro", "Grafito", "Gris plateado",
    "Plata", "Plata azulado", "Plata sombra", "Rojo", "Rojo Torino", "Rojo Fórmula",
    "Rojo fuego", "Rojo elegante", "Rojo granate", "Rojo atardecer", "Rojo cabernet", "Rojo caramelo",
    "Naranja amanecer", "Dorado", "Naranja", "Rojo", "Rojo oscuro", "Naranja",
    "Amarillo", "Rojo", "Rojo vivo", "Rojo granate", "Rojo", "Rojo dorado",
    "Rojo oscuro", "Verde oscuro", "Verde carreras", "Verde mar", "Verde oliva", "Verde vivo",
    "Verde petróleo", "Verde limón", "Verde oscuro", "Verde", "Verde oscuro", "Verde",
    "Verde agua", "Azul galaxia", "Azul oscuro", "Azul sajón", "Azul", "Azul marinero",
    "Azul puerto", "Azul diamante", "Azul oleaje", "Azul náutico", "Azul intenso", "Morado",
    "Morado Spinnaker", "Azul carreras", "Azul claro", "Azul oscuro", "Azul medianoche", "Azul",
    "Azul espuma", "Azul relámpago", "Azul Maui", "Azul vivo", "Azul oscuro", "Azul",
    "Azul medianoche", "Azul oscuro", "Azul", "Azul claro", "Amarillo", "Amarillo carreras",
    "Bronce", "Amarillo canario", "Verde limón", "Champaña", "Café tierra", "Café arroyo",
    "Café chocolate", "Café arce", "Café cuero", "Café paja", "Café musgo", "Café bisonte",
    "Café haya", "Café haya oscuro", "Café siena", "Arena", "Arena desteñida", "Crema",
    "Café", "Café medio", "Café claro", "Blanco", "Blanco hielo", "Beige miel",
    "Café", "Café oscuro", "Beige paja", "Acero cepillado", "Acero negro cepillado", "Aluminio cepillado",
    "Cromo", "Blanco hueso", "Blanco hueso", "Naranja", "Naranja claro", "Verde Securicor",
    "Amarillo taxi", "Azul policía", "Verde", "Café", "Naranja quemado", "Blanco",
    "Blanco", "Verde militar", "Blanco puro", "Rosado fuerte", "Rosado salmón", "Rosado",
    "Naranja vivo", "Verde puro", "Azul puro", "Azul medianoche", "Morado noche", "Rojo vino",
    "Verde cazador", "Morado vivo", "Morado noche", "Negro grafito", "Morado", "Morado noche",
    "Rojo lava", "Verde bosque", "Verde oliva", "Café tierra", "Arena del desierto", "Verde follaje",
    "Aleación (rines)", "Azul Epsilon",
};
// Para el cuadrito de cada fila.
static const uint32_t paint_rgb[PAINT_COLORS] = {
    0x080808, 0x0f0f0f, 0x1c1e21, 0x292c2e, 0x5a5e66, 0x777c87, 0x515459, 0x323b47, 0x333333, 0x1f2226,
    0x23292e, 0x121110, 0x050505, 0x121212, 0x2f3233, 0x080808, 0x121212, 0x202224, 0x575961, 0x23292e,
    0x323b47, 0x0f1012, 0x212121, 0x5b5d5e, 0x888a99, 0x697187, 0x3b4654, 0x690000, 0x8a0b00, 0x6b0000,
    0x611009, 0x4a0a0a, 0x470e0e, 0x380c00, 0x26030b, 0x630012, 0x802800, 0x6e4f2d, 0xbd4800, 0x780000,
    0x360000, 0xab3f00, 0xde7e00, 0x520000, 0x8c0404, 0x4a1000, 0x592525, 0x754231, 0x210804, 0x001207,
    0x001a0b, 0x00211e, 0x1f261e, 0x003805, 0x0b4145, 0x418503, 0x0f1f15, 0x023613, 0x162419, 0x2a3625,
    0x455c56, 0x000d14, 0x001029, 0x1c2f4f, 0x001b57, 0x3b4e78, 0x272d3b, 0x95b2db, 0x3e627a, 0x1c3140,
    0x0055c4, 0x1a182e, 0x161629, 0x0e316d, 0x395a83, 0x09142e, 0x0f1021, 0x152a52, 0x324654, 0x152563,
    0x223ba1, 0x1f1fa1, 0x030e2e, 0x0f1e73, 0x001c32, 0x2a3754, 0x303c5e, 0x3b6796, 0xf5890f, 0xd9a600,
    0x4a341b, 0xa2a827, 0x568f00, 0x57514b, 0x291b06, 0x262117, 0x120d07, 0x332111, 0x3d3023, 0x5e5343,
    0x37382b, 0x221918, 0x575036, 0x241309, 0x3b1700, 0x6e6246, 0x998d73, 0xcfc0a5, 0x1f1709, 0x3d311d,
    0x665847, 0xf0f0f0, 0xb3b9c9, 0x615f55, 0x241e1a, 0x171413, 0x3b372f, 0x3b4045, 0x1a1e21, 0x5e646b,
    0xc8ccd0, 0xb0b0b0, 0x999999, 0xb56519, 0xc45c33, 0x47783c, 0xba8425, 0x2a77a1, 0x243022, 0x6b5f54,
    0xc96e34, 0xd9d9d9, 0xf0f0f0, 0x3f4228, 0xffffff, 0xb01259, 0xf69799, 0x8f2f55, 0xc26610, 0x69bd45,
    0x00aeef, 0x000108, 0x050008, 0x080000, 0x565751, 0x320642, 0x00080f, 0x080808, 0x320642, 0x050008,
    0x6b0b00, 0x121710, 0x323325, 0x3b352d, 0x706656, 0x2b302b, 0x414347, 0x6690b5,
};
static const char *const paint_groups[] = {
    "Metalizado", "Clásico", "Mate", "Metal", "Cromado", "Gastado", "Utilitario", "Otros"
};
static const struct { uint8_t color, shine, group; } paints[] = {
    {0,10,0}, {147,4,0}, {1,5,0}, {11,2,0}, {2,5,0}, {3,6,0}, {4,111,0}, {5,111,0}, {6,4,0}, {7,5,0},
    {8,5,0}, {9,7,0}, {10,7,0}, {27,27,0}, {28,28,0}, {29,29,0}, {150,150,0}, {30,30,0}, {31,31,0}, {32,32,0},
    {33,33,0}, {34,35,0}, {143,27,0}, {35,35,0}, {135,135,0}, {137,137,0}, {136,136,0}, {36,36,0}, {38,38,0}, {138,138,0},
    {37,37,0}, {90,90,0}, {88,88,0}, {89,89,0}, {91,91,0}, {49,49,0}, {50,50,0}, {51,54,0}, {52,52,0}, {53,53,0},
    {54,54,0}, {92,92,0}, {141,64,0}, {61,68,0}, {62,64,0}, {63,63,0}, {64,64,0}, {65,65,0}, {66,66,0}, {67,67,0},
    {68,68,0}, {69,69,0}, {73,73,0}, {70,70,0}, {74,74,0}, {96,97,0}, {101,101,0}, {95,95,0}, {94,94,0}, {97,97,0},
    {103,103,0}, {104,104,0}, {98,98,0}, {100,100,0}, {102,102,0}, {99,99,0}, {105,105,0}, {106,106,0}, {71,71,0}, {72,72,0},
    {146,68,0}, {145,145,0}, {107,107,0}, {111,0,0}, {112,0,0}, {93,93,0}, {125,125,0}, {0,0,1}, {147,0,1}, {1,0,1},
    {11,0,1}, {2,0,1}, {3,2,1}, {4,4,1}, {5,5,1}, {6,0,1}, {7,0,1}, {8,0,1}, {9,0,1}, {10,0,1},
    {27,0,1}, {28,0,1}, {29,0,1}, {150,0,1}, {30,0,1}, {31,0,1}, {32,0,1}, {33,0,1}, {34,0,1}, {143,0,1},
    {35,0,1}, {135,0,1}, {137,0,1}, {136,0,1}, {36,0,1}, {38,0,1}, {138,0,1}, {99,99,1}, {90,102,1}, {88,0,1},
    {89,0,1}, {91,0,1}, {49,0,1}, {50,0,1}, {51,0,1}, {52,0,1}, {53,0,1}, {54,0,1}, {92,0,1}, {141,0,1},
    {61,0,1}, {62,0,1}, {63,0,1}, {64,0,1}, {65,0,1}, {66,0,1}, {67,0,1}, {68,0,1}, {69,0,1}, {73,0,1},
    {70,0,1}, {74,0,1}, {96,0,1}, {101,0,1}, {95,0,1}, {94,0,1}, {97,0,1}, {103,0,1}, {104,0,1}, {98,0,1},
    {100,0,1}, {102,0,1}, {99,0,1}, {105,0,1}, {106,0,1}, {71,0,1}, {72,0,1}, {142,0,1}, {145,0,1}, {107,0,1},
    {111,0,1}, {112,0,1}, {12,0,2}, {13,0,2}, {14,0,2}, {131,0,2}, {83,0,2}, {82,0,2}, {84,0,2}, {149,0,2},
    {148,0,2}, {39,0,2}, {40,0,2}, {41,0,2}, {42,0,2}, {55,0,2}, {128,0,2}, {151,0,2}, {155,0,2}, {152,0,2},
    {153,0,2}, {154,0,2}, {129,0,2}, {117,18,3}, {118,3,3}, {119,5,3}, {120,0,4}, {21,0,5}, {22,0,5}, {23,0,5},
    {24,0,5}, {25,0,5}, {26,0,5}, {46,0,5}, {47,0,5}, {48,0,5}, {58,0,5}, {59,0,5}, {60,0,5}, {85,0,5},
    {86,0,5}, {87,0,5}, {113,0,5}, {114,0,5}, {115,0,5}, {116,0,5}, {121,0,5}, {123,0,5}, {124,0,5}, {126,0,5},
    {130,0,5}, {132,0,5}, {133,0,5}, {15,0,6}, {16,0,6}, {17,0,6}, {18,0,6}, {19,0,6}, {20,0,6}, {43,0,6},
    {44,0,6}, {45,0,6}, {56,0,6}, {57,0,6}, {75,0,6}, {76,0,6}, {77,0,6}, {78,0,6}, {79,0,6}, {80,0,6},
    {81,0,6}, {108,0,6}, {109,0,6}, {110,0,6}, {122,0,6}, {127,0,7}, {134,0,7}, {139,0,7}, {140,0,7}, {144,0,7},
    {156,0,7}, {157,0,7},
};
enum { PAINT_ROWS = sizeof paints / sizeof *paints };

static const char *paint_label(int color)
{
    return color >= 0 && color < PAINT_COLORS ? paint_names[color] : NULL;
}

/* El dorado y el paja clásicos son el mismo número; el taller los distingue por el brillo. */
static const char *paint_row_label(unsigned row)
{
    return paints[row].group == 1 && paints[row].color == 99 && paints[row].shine ? "Dorado" : paint_names[paints[row].color];
}
