#ifndef LSZ_TRAVEL_AUDIO_H
#define LSZ_TRAVEL_AUDIO_H

#include <stdbool.h>

bool lsz_travel_audio_folder(void);
void lsz_travel_audio_start(void);
void lsz_travel_audio_set(bool playing);

/* V2.39: qué canción suena en el próximo viaje (una por personaje). Si falta, suena otra de las que haya. */
enum { LSZ_SONG_TREVOR = 0, LSZ_SONG_FRANKLIN = 1, LSZ_SONG_MICHAEL = 2 };
void lsz_travel_audio_song(unsigned song);

#endif
