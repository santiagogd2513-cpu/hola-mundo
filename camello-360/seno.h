/* Seno y coseno de 1/256 de vuelta, escalados a 1024. */
static const int16_t atm_sin_q[65] = {
    0, 25, 50, 75, 100, 125, 150, 175, 200, 224, 249, 273, 297, 321, 345, 369, 392, 415, 438, 460, 483, 505, 526,
    548, 569, 590, 610, 630, 650, 669, 688, 706, 724, 742, 759, 775, 792, 807, 822, 837, 851, 865, 878, 891, 903,
    915, 926, 936, 946, 955, 964, 972, 980, 987, 993, 999, 1004, 1009, 1013, 1016, 1019, 1021, 1023, 1024, 1024,
};

static int32_t atm_sin(unsigned a)
{
    a &= 255u;
    if (a <= 64u) return atm_sin_q[a];
    if (a <= 128u) return atm_sin_q[128u - a];
    if (a <= 192u) return -atm_sin_q[a - 128u];
    return -atm_sin_q[256u - a];
}
static int32_t atm_cos(unsigned a) { return atm_sin(a + 64u); }
