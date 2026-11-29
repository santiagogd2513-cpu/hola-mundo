# Beautiful Decor 7.55.0 (Minecraft Forge 1.20.1)

Proyecto Forge reconstruido a partir de `beautifuldecor-7.55.0.jar`.

Autor: Santiago

## Estructura

```
beautifuldecor/
├── build.gradle            # ForgeGradle 6, mappings oficiales 1.20.1
├── settings.gradle
├── gradle.properties       # versiones y datos del mod (id, nombre, versión, autor...)
├── gradlew / gradlew.bat   # Gradle Wrapper 8.8
├── gradle/wrapper/
└── src/main/
    ├── java/com/example/beautifuldecor/   # 595 archivos .java
    └── resources/
        ├── META-INF/mods.toml             # plantilla; se rellena desde gradle.properties
        ├── assets/beautifuldecor/         # modelos, texturas, sonidos, idiomas...
        ├── data/                          # recetas, loot tables, tags
        ├── pack.mcmeta, logo.png, pack.png
        └── com/example/beautifuldecor/lib/jl/decoder/*.ser   # tablas de la librería JLayer
```

## Cómo compilar

Requiere **JDK 17** instalado (ForgeGradle lo exige para preparar Minecraft).

```bash
cd beautifuldecor
./gradlew build          # Windows: gradlew.bat build
```

El jar queda en `build/libs/beautifuldecor-7.55.0.jar`.

Otras tareas útiles:

```bash
./gradlew runClient      # abre Minecraft con el mod cargado
./gradlew runServer
./gradlew genIntellijRuns   # o genEclipseRuns, para el IDE
```

Para cambiar versión, nombre o descripción, edita `gradle.properties`; no hace falta tocar `mods.toml`.

## Cómo se reconstruyó

1. **Descompilación** con Vineflower 1.11.1.
2. **Nombres de Minecraft:** el jar publicado usa nombres SRG (`m_171514_`, `f_19804_`...). Se convirtieron
   los 1.267 nombres distintos (31.265 apariciones) a los nombres oficiales de Mojang con la tabla
   que genera ForgeGradle (`createMcpToSrg`). Ningún nombre quedó sin resolver.
3. **Errores del descompilador:** se corrigieron 25 errores de compilación (variables duplicadas en `switch`,
   genéricos perdidos en `new ArrayList`, variables de lambdas mal resueltas, el tipo del evento
   `FMLLoadCompleteEvent` en `BeautifulDecor`, un import de una clase protegida).
4. **Nombres de variables:** 322 variables generadas (`var5`, `var11`...) de bloques `catch` y bucles `for`
   se renombraron a `e` / `ignored` / `i`, `j`, `k`.

### Verificación

- `./gradlew build` termina sin errores.
- El jar reconstruido contiene los mismos archivos que el original (salvo 5 clases sintéticas `$1` de
  tablas de `switch`, que el compilador ahora genera de otra forma).
- Después de reofuscar, el jar hace referencia exactamente a los mismos 1.282 métodos/campos SRG de Minecraft que el original.
- El bytecode es idéntico antes y después de renombrar las variables.

### Limitaciones

- Los comentarios del código original no se pueden recuperar.
- Quedan algunos nombres generados por el descompilador en variables temporales internas
  (por ejemplo `var47` en arreglos que capturan lambdas, o sufijos como `srcx`).
- El paquete sigue siendo `com.example.beautifuldecor`, como en el original. Cambiarlo no afecta a los mundos
  (el mod id `beautifuldecor` es lo que importa), pero obliga a mover todas las carpetas.
