static struct {
    uint32_t model, car, camera, changed_at;
    bool requested, failed;
    uint8_t frame, combo, colors;  // V2.2: tamaño del encuadre y combinación de color de fábrica (de cuántas)
} preview;

static void preview_clear(void)
{
    if (!preview.model) return;
    if (preview.camera) {
        CALL(PREVIEW_RENDER, 0, 0, 0, 1, 0);
        CALL(PREVIEW_DESTROY, preview.camera, 0);
    }
    if (preview.car && CALL(ENTITY_EXISTS, preview.car))
        CALL(PREVIEW_DELETE, (uintptr_t)&preview.car);
    if (preview.requested) CALL(RELEASE_MODEL, preview.model);
    __builtin_memset(&preview, 0, sizeof preview);
}

static void preview_draw_vehicle(uint32_t model)
{
    uint32_t ped = CALL0(PLAYER_PED_ID);
    if (!ped) return;
    uint32_t pos[4] = {0};
    invoke_with_result(LOCAL_OFFSET, (uint32_t[]){ped, 0, bits(18), bits(12)}, 4, pos);
    preview.car = CALL(NEW_CAR, model, pos[0], pos[1], pos[2], CALL(HEADING, ped), 0, 1);
    if (!preview.car) return;
    CALL(PREVIEW_OWN, preview.car, 1, 1);
    CALL(PREVIEW_COLLISION, preview.car, 0, 0);
    CALL(PREVIEW_FREEZE, preview.car, 1);
    uint32_t camera = CALL(PREVIEW_CREATE, (uintptr_t)"DEFAULT_SCRIPTED_CAMERA", 1);
    if (!camera || camera == UINT32_MAX) {
        CALL(PREVIEW_DELETE, (uintptr_t)&preview.car);
        return;
    }
    preview.camera = camera;

    uint32_t min[3] = {0}, max[3] = {0};
    CALL(PREVIEW_SIZE, model, (uintptr_t)min, (uintptr_t)max);
    uint32_t extent = 0;
    for (unsigned i = 0; i < 3; ++i) {
        if ((min[i] & INT32_MAX) > extent) extent = min[i] & INT32_MAX;
        if ((max[i] & INT32_MAX) > extent) extent = max[i] & INT32_MAX;
    }
    unsigned frame = extent > bits(11) ? 2 : extent > bits(4) ? 1 : 0;
    preview.frame = (uint8_t)frame;
    unsigned colors = CALL(COLOR_COUNT, preview.car);
    preview.colors = (uint8_t)(colors > 255 ? 255 : colors);
    preview.combo = 0;
    if (preview.colors) CALL(COLOR_COMBO, preview.car, 0);
    paint_spawned(preview.car, model);  // V2.19: el color que ya se le había elegido
    static const float shots[3][5] = {
        {6, 8, 3, 2, -2}, {11, 15, 6, 4, -4}, {23, 32, 12, 8, -7},
    };
    const float *shot = shots[frame];
    CALL(PREVIEW_ATTACH, camera, preview.car, bits(shot[0]), bits(shot[1]), bits(shot[2]), 1);
    CALL(PREVIEW_POINT, camera, preview.car, bits(shot[3]), bits(shot[4]), bits(.4f), 1);
    CALL(PREVIEW_FOV, camera, bits(52));
    CALL(PREVIEW_RENDER, 1, 0, 0, 1, 0);
}

static void preview_tick(uint32_t time, uint32_t model)
{
    if (!model || vehicles.pending_model) {
        preview_clear();
        return;
    }
    if (preview.model != model) {
        preview_clear();
        preview.model = model;
        preview.changed_at = time;
    }
    if (preview.camera || preview.failed || time - preview.changed_at < 240u) return;
    if (!preview.requested) {
        CALL(REQUEST_MODEL, model);
        preview.requested = true;
    }
    if (CALL(MODEL_LOADED, model)) preview_draw_vehicle(model);
    else if (time - preview.changed_at < 6000u) return;
    CALL(RELEASE_MODEL, model);
    preview.requested = false;
    preview.failed = !preview.camera;
}
