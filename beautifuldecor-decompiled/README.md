# Beautiful Decor 7.55.0 — código descompilado

Descompilado de `beautifuldecor-7.55.0.jar` (Forge 47+, Minecraft 1.20.1) con Vineflower 1.11.1.

- `src/main/java/` — 595 archivos `.java` (940 clases; las clases internas quedan dentro de su archivo padre).
- `src/main/resources/` — todos los recursos del jar: `assets/`, `data/`, `META-INF/mods.toml`, `pack.mcmeta`, logos, y los `.ser` de la librería JLayer.

Notas:
- Los nombres de variables locales y parámetros son reconstruidos (`var1`, `level`, etc. según los símbolos que había); los comentarios originales no se recuperan.
- `mods.toml` tiene `version="${file.jarVersion}"`, que en un build de Gradle se rellena desde `version` del proyecto.
- Para volver a compilar hace falta un `build.gradle` de ForgeGradle (1.20.1, mappings oficiales) apuntando a esta carpeta.
