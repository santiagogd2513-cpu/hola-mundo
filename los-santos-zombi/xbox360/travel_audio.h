#ifndef LSZ_TRAVEL_AUDIO_H
#define LSZ_TRAVEL_AUDIO_H

#include <stdbool.h>

bool lsz_travel_audio_folder(void);
void lsz_travel_audio_start(void);
void lsz_travel_audio_set(bool playing);
/* V2.43: escribe en el log si el reproductor arrancó y si su hilo sigue vivo (al abrir el log y al detectar GTA V). */
void lsz_travel_audio_report(const char *when);

/* V2.39: qué canción suena en el próximo viaje (una por personaje). Si falta, suena otra de las que haya. */
enum { LSZ_SONG_TREVOR = 0, LSZ_SONG_FRANKLIN = 1, LSZ_SONG_MICHAEL = 2,
       LSZ_SONG_TREVOR_ESCAPE = 3,    // V2.47: la huida de Trevor; suena una sola vez (no vuelve a empezar)
       LSZ_SONG_FRANKLIN_ESCAPE = 4,  // V2.48: la huida de Franklin; también una sola vez
       LSZ_SONG_MICHAEL_ESCAPE = 5,   // V2.49: la huida de Michael; también una sola vez
       LSZ_SONG_MEET_TREVOR = 6,      // V2.50: el encuentro en Paleto Bay según quién llega último; una sola vez
       LSZ_SONG_MEET_FRANKLIN = 7,
       LSZ_SONG_MEET_MICHAEL = 8,
       LSZ_SONG_SHOWCASE = 9 };       // V2.51: «Cómo quedó todo»; una sola vez
void lsz_travel_audio_song(unsigned song);

/* V2.62: efectos de sonido (carpeta Effects), encima de la canción. Los archivos que falten no suenan. */
enum { LSZ_FX_GRITON_1, LSZ_FX_GRITON_2, LSZ_FX_GRITON_3, LSZ_FX_GRITON_4,
       LSZ_FX_GRUNIDO_1, LSZ_FX_GRUNIDO_2, LSZ_FX_GEMIDO,
       LSZ_FX_ATAQUE, LSZ_FX_MUERTE, LSZ_FX_COUNT };
/* Pide cargar los efectos (se hace una vez, con el juego ya abierto). Barato: se puede llamar a cada rato. */
void lsz_effects_prepare(void);
/* volume 0..256. false si ese sonido no está cargado (para usar otro sonido en su lugar). */
bool lsz_effect_play(unsigned effect, unsigned volume);

#endif
