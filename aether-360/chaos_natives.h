/* Funciones del juego para chaos.h (Empuje y Carro perrito): nombre, dirección en TU0 y firma del código. */
#define CHAOS_NATIVES(X) \
    X(GET_VELOCITY, 0x82d778e0, 0xad568bd2) \
    X(SET_VELOCITY, 0x82d78630, 0x088f2086) \
    X(NEARBY_PEDS, 0x82dd6268, 0x915915c0) \
    X(PED_RAGDOLL, 0x82dd4150, 0x1d80ea59) \
    X(FORWARD_SPEED, 0x82df48e8, 0x103e3ca1) \
    X(HEADING_2D, 0x82d66b18, 0x428160c0) \
    X(SET_HEADING, 0x82d783f8, 0xeb141917) \
    X(MISSION_ENTITY, 0x82d84dc8, 0x1c9f88fa) \
    X(IS_DEAD, 0x82d77c78, 0xcdfae999) \
    X(NEARBY_CARS, 0x82dd6228, 0x915915c0) \
    X(TRAILER_OF, 0x82df6f48, 0x915915c0) \
    X(WORLD_TO_LOCAL, 0x82d77600, 0x33983abe) \
    X(MODEL_SIZE, 0x82d67360, 0x63f10a91) \
    X(HELI_BLADES, 0x82df5680, 0xa10f52fb) \
    X(FOW_REVEAL, 0x82d62e50, 0xeab0f491)
