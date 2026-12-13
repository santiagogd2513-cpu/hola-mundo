/* Funciones del juego para chaos.h (Empuje y Carro perrito): nombre, dirección en TU0 y firma del código. */
#define CHAOS_NATIVES(X) \
    X(GET_VELOCITY, 0x82d778e0, 0xad568bd2) \
    X(SET_VELOCITY, 0x82d78630, 0x088f2086) \
    X(COLLIDED, 0x82d771e8, 0x6b806ba9) \
    X(NEARBY_PEDS, 0x82dd6268, 0x915915c0) \
    X(PED_RAGDOLL, 0x82dd4150, 0x1d80ea59) \
    X(FORWARD_SPEED, 0x82df48e8, 0x103e3ca1) \
    X(HEADING_2D, 0x82d66b18, 0x428160c0) \
    X(SET_HEADING, 0x82d783f8, 0xeb141917) \
    X(MISSION_ENTITY, 0x82d84dc8, 0x1c9f88fa) \
    X(IS_DEAD, 0x82d77c78, 0xcdfae999)
