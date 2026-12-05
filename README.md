# Mandado Tijuana–San Diego

App personal para la lista del mandado y el gasto por tienda.

- `web/index.html`: la pantalla de la app. Al abrir con conexión, la app instalada baja sola la versión más nueva de este archivo.
- `web/datos.json`: tipo de cambio, precios de la canasta y ofertas de la semana. Se actualiza cada viernes.
- `app/`: el proyecto Android que envuelve la pantalla. Solo se compila un APK nuevo cuando cambia esta carpeta.

La lista y los gastos de cada persona se guardan únicamente en su teléfono; aquí no hay datos personales.

La llave de firma (`app/firma.jks`) está cifrada. Su clave no está en el repositorio: la compilación la toma del secreto `FIRMA_CLAVE`.
