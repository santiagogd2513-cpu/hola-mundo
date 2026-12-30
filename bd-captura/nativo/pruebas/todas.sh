#!/bin/bash
# Todas, repartidas en dos grupos a la vez para que no se quiten el computador entre ellas: primero normales, después con revisión de memoria.
D=$(cd "$(dirname "$0")" && pwd); export EGL_PLATFORM=surfaceless LIBGL_ALWAYS_SOFTWARE=1 LP_NUM_THREADS=1 ASAN_OPTIONS=detect_leaks=0
REVISA=-O2 SALE=rapida "$D/corre.sh" & "$D/corre.sh"; R=$?; wait $! && [ $R = 0 ] || exit 1
for b in rapida prueba; do for g in "0 1 3 5 9 12 16" "2 4 6 10 11 14 15" "7 13" "8 18 19 20"; do timeout 100 "$OBRA/$b" $g > "$OBRA/s-$b-${g%% *}.txt" 2>&1 & done; wait; done
timeout 60 "$OBRA/rapida" 17 > "$OBRA/s-solo.txt" 2>&1       # esta mide velocidad: va sola
cat "$OBRA"/s-*.txt | grep -c ': bien'; grep -hE 'MAL|rror|en [0-9]+,|sonido:|imagen:|grabados' "$OBRA"/s-*.txt
