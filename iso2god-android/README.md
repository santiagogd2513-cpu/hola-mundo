# ISO 2 GOD (Android)

App para el celular que trabaja con ISOs de juegos de Xbox 360.

**Paso 1 (v0.1):** abrir una ISO (disco completo XGD2/XGD3 o ISO reconstruida), mostrar el Title ID, Media ID,
versión y número de disco que trae el `default.xex`, listar todos los archivos y extraerlos a una carpeta (cada
archivo se comprueba: tiene que quedar con su tamaño exacto).

**Paso 2 (pendiente):** convertir a Games on Demand (GOD) para instalar en la consola con Aurora.

El nombre del juego todavía no se muestra: va dentro del `default.xex`, cifrado y comprimido.

## Novedades de la 0.2

- **ISO → GOD**: después de abrir la ISO, «Convertir a GOD…» crea `<TitleID>/00007000/<MediaID>` y
  `<MediaID>.data/Data0000…` en la carpeta que elijas (como Iso2God de PC). Se copia la carpeta del Title ID a
  `Content/0000000000000000/` del disco de la consola.
- **Carpeta → ISO**: eliges la carpeta del juego (la del default.xex) y arma una ISO reconstruida (XISO), la que
  aceptan los emuladores, FSD y Aurora. Al final la vuelve a abrir para comprobarla.
- **GOD → ISO**: eliges la carpeta del juego GOD, junta los trozos Data, comprueba el SHA-1 de cada bloque y saca
  una ISO reconstruida.
- La ISO que sale no es copia exacta del disco: no lleva la parte de video ni la protección del disco.

## Novedades de la 0.3

- **Carpeta → GOD**: en «Carpeta → ISO», si la carpeta tiene default.xex, sale «Convertir a GOD…». Va directo de
  los archivos al GOD, sin armar la ISO en el celular (no hace falta espacio para la ISO).
- Icono de información (la «i», arriba a la derecha): versión, número de compilación, autor original de Iso2God
  (KrK e InsaneNutter, Iso2God para PC) y la adaptación hecha por Santiago.

## Novedades de la 0.4

- El GOD ya sale con la cabecera que acepta «Mis juegos» del menú de Microsoft: con icono (el que elijas o uno con
  las iniciales), los ajustes de lectura puestos y el tamaño del contenido en 0.
- «Marcarlo como disco único», para juegos como GTA V, donde un disco solo instala y el otro es el que se juega.
- **Arreglar la cabecera** de un GOD ya hecho (en «GOD → ISO»): no toca los trozos Data ni hay que volver a convertir.
  También se puede elegir solo la cabecera (el archivo de 44 KB). Guarda la cabecera de antes dentro de la app y se puede volver a ella.

## Novedades de la 0.5

- **Carpeta → ISO o GOD**: el ejecutable ya no tiene que llamarse `default.xex` ni estar en la carpeta elegida. Se busca también en
  las de adentro; en la imagen queda en la raíz y con ese nombre, y en el celular no se cambia nada. Si hay varios, se escoge.
  Los plugins y los parches no cuentan. Con un `default.xex` en la raíz todo sigue igual que antes.

## Novedades de la 0.6

- **Crear rutas desde FTP**: se entra a la consola por FTP desde el celular, se toca un programa (`.xex`) y sale su acceso directo en
  «Mis juegos» del menú de Microsoft. El programa se queda donde está, así que abre con sus dibujos y sus archivos.
- El acceso es un GOD de medio mega con su propio Title ID (`5144xxxx`): un programita que arranca el de verdad. Si a la carpeta le
  cambiaron el nombre o se mudó de disco, lo busca por ejecutable, Title ID y peso; si hay varios, pregunta; si no está, dice dónde lo
  buscó. Volver a crear el acceso del mismo programa reemplaza el anterior.
- Se sube, se vuelve a bajar y se compara. La cabecera va de última: si se corta a la mitad, el menú no muestra un acceso roto.
- Los datos del FTP se quedan en el celular, fuera de las copias de seguridad de Android.

El programita está en `acceso/` (C, hecho con xsdk, de Mena, licencia MIT); la app lleva la copia compilada en
`app/src/main/assets/acceso.xex`. `acceso/prueba/prueba.c` prueba la búsqueda en Linux.

**0.6.1**: el acceso directo ya no termina a la mitad de un bloque de 4096 (la consola decía «Vuelve a descargarlo»).
