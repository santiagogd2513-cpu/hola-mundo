# Shizuku (versión BD)

Copia de [Shizuku](https://github.com/RikkaApps/Shizuku) (Apache 2.0) con su API (Shizuku-API) dentro de `api/`.
Los cambios respecto al original están aquí; el resto del código es de sus autores.

- La lista de aplicaciones ya no exige el metadato `moe.shizuku.client.V3_SUPPORT`: sale cualquier app que pida el permiso de Shizuku.
- Arranque tras reiniciar (depuración inalámbrica): una tarea programada reintenta hasta ~8 minutos y espera a que haya Wi-Fi, en vez de un único intento de 3 segundos.
- Versión con sufijo `-bd`.
