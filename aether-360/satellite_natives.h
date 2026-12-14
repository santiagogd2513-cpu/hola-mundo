/* Funciones del juego para el mapa satelital (V2.3; nubes y cámara lenta V2.10): nombre, dirección en TU0, firma. */
#define SATELLITE_NATIVES(X) \
    X(FOCUS_AT, 0x82db6278, 0xce0072d5) \
    X(HD_AREA, 0x82db6968, 0xd5e2d5c9) \
    X(CLEAR_HD, 0x82da0108, 0x0154528d) \
    X(CLEAR_FOCUS, 0x82d9ff00, 0xb630a8e7) \
    X(SET_CAM_ROT, 0x82d588d8, 0x739a383c) \
    X(CAM_INTERP, 0x82d89928, 0x33c706e8) \
    X(TC_TRANSITION, 0x82d5f248, 0x9acdab78) \
    X(TC_CLEAR, 0x82d4e6c0, 0x680497a5) \
    X(GAMEPLAY_FOV, 0x82d59290, 0x57752ee5) \
    X(HIDE_HUD, 0x82d4f978, 0xafe526c6) \
    X(NEW_WAYPOINT, 0x82d62770, 0x609057c0) \
    X(WORLD_TO_SCREEN, 0x82d5e250, 0x02edbdb8) \
    X(CLOUDS_OFF, 0x82d50c10, 0x5bc34f98) \
    X(CLOUD_HAT, 0x82d666a0, 0x73660d4d) \
    X(PREV_WEATHER, 0x82d660e0, 0xaf11d258) \
    X(TIME_SCALE, 0x82d65f98, 0xeb9bc249)
