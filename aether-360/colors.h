/*
 * Todas las pinturas del juego, en el orden y los grupos de sus propios talleres (metalizadas, clásicas, mates, metales y
 * cromo), y después las que el taller no vende: gastadas, utilitarias y sueltas. Cada fila es {color, brillo, grupo}: el brillo es
 * el perlado que el taller le pone a esa pintura, que es lo que distingue una metalizada de una clásica del mismo color.
 */

enum { PAINT_COLORS = 157 };  // del 0 al 156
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
    "Aleación (rines)",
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
    {156,0,7},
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
