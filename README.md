# LectorMD

Lector de documentos para Android (`.md`, `.txt`, `.epub`) con lectura en voz alta.
Pensado como apoyo para revisar textos propios: marcadores por documento, última posición y texto a voz con temporizador.

**Estado:** Etapa 1C (interfaz: barra, menú, tipografías, colores y temas claro/oscuro; abre .md y .txt con posición y recientes). Faltan voz, índice, marcadores, imágenes, búsqueda y EPUB.

## Cómo se compila

El APK lo genera GitHub Actions (pestaña **Actions** > *Compilar APK*). No hace falta tener el SDK de Android en la PC.
La llave de firma vive solo en los secretos del repositorio, nunca en el código.

## Pruebas

Cada compilación ejecuta primero las pruebas automáticas del núcleo (conversión de markdown y txt a bloques, codificaciones, limpieza de texto para voz). Si alguna falla, no se genera el APK.

## Licencia

Sin licencia: el código es visible, pero no se concede permiso para copiarlo, modificarlo ni redistribuirlo.
