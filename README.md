# Ren'Py Support para WebStorm (Fase 1: resaltado)

## Requisitos
- JDK 21 (el IDE usa su propio runtime; esto solo es para compilar).
- WebStorm 2026.3 instalado (para probarlo).

## Compilar y probar en un WebStorm de pruebas
```
./gradlew runIde
```
Abre una instancia de WebStorm con el plugin cargado. Crea o abre un fichero `.rpy` y comprueba el resaltado.

## Generar el ZIP instalable
```
./gradlew buildPlugin
```
El fichero queda en `build/distributions/`. Para instalarlo en tu WebStorm:
`Settings → Plugins → ⚙ → Install Plugin from Disk…`

## Estructura
- `src/main/resources/META-INF/plugin.xml`: registro del tipo de fichero y del resaltador.
- `RenpyFileType.kt`: lenguaje y tipo de fichero `.rpy`.
- `RenpyLexer.kt`: tokenizador y listas de palabras clave.
- `RenpySyntaxHighlighter.kt`: asignación de tokens a colores del tema.

## Siguientes fases
- Autocompletado con `renpy.json`.
- Documentación al pasar el ratón.

## Documentación de tu juego (renpy-api-game.json)

El script `tools/build_game_api.py` convierte la documentación markdown de tu juego en un fichero JSON que el plugin usará para autocompletar, resaltar y mostrar documentación de tus propias clases y funciones.

### Requisitos
- Python 3.9 o superior. Solo usa la biblioteca estándar, no hay que instalar nada.
- La documentación en `docs/api/` dentro del proyecto del juego (`API.md`, `FUNCIONES.md`, `INTERNAS.md` o similares).

### Ejecutarlo
Desde la raíz del proyecto del juego, que es la carpeta que contiene `docs/` y `game/`:

```
python tools\build_game_api.py
```

Si el script está en otra carpeta, indica la ruta completa, por ejemplo:

```
python D:\Workspace\renpy-webstorm-plugin\tools\build_game_api.py --project D:\Workspace\mi-juego
```

El resultado se guarda en `renpy-api-game.json` en la raíz del proyecto del juego.

### Opciones

| Opción | Por defecto | Qué hace |
| --- | --- | --- |
| `--project RUTA` | carpeta actual | Raíz del proyecto del juego. |
| `--docs RUTA` | `docs/api` | Carpeta con los `.md`, relativa a la raíz del proyecto. |
| `--out RUTA` | `renpy-api-game.json` | Fichero JSON de salida, relativo a la raíz del proyecto. |

### Qué lee de cada documento
- **Documentos de clases** (los que tienen `## Fichas de clase`): cada `### Nombre` es una clase, cada `#### Clase.metodo` es un método. Se leen descripción, módulo, tabla de campos, enlace al código y ejemplo.
- **Documentos de funciones** (los que tienen `## Fichas de funciones`): cada `### \`nombre\`` es una función. Si el título del documento contiene "internas", sus funciones se guardan como internas; si no, como públicas.
- Los documentos que no tienen ninguna de esas dos secciones se ignoran y se avisa en la salida.

### Lectura de la salida
Al terminar, el script muestra cuántas clases y funciones ha encontrado y una lista de avisos. Los avisos no detienen la generación, pero conviene revisarlos:

- **"sin línea 'Módulo'"**: la ficha no tiene la línea `Módulo \`core.xxx\``. Se genera igual, pero sin módulo.
- **"sin enlace al código fuente"**: no hay enlace `[Código](...#Lnnn)`. El plugin no podrá ir a la definición.
- **"sin firma"**: la función no tiene su línea de firma en la documentación.
- **"duplicada"**: el mismo nombre aparece dos veces. Se conserva la primera definición.
- **"no se reconoce la estructura"**: el documento no tiene `## Fichas...`, así que se ha ignorado.

### Cuándo regenerarlo
Vuelve a ejecutar el script cada vez que cambies algo en la documentación de `docs/api/`. El plugin no lo hace por su cuenta, para que el JSON solo cambie cuando tú lo decides.

Es recomendable añadir el JSON al repositorio junto con la documentación, para que todos los que trabajen en el proyecto tengan la misma información.

### Limitaciones
- El script lee la documentación, no el código Python. Si una firma cambia en el código y no se actualiza el markdown, el JSON seguirá mostrando la firma antigua.
- Los enlaces al código incluyen el número de línea. Si el fichero cambia, el número puede quedar desactualizado. El plugin buscará el nombre del símbolo en el fichero de destino para compensarlo.
- Las funciones internas se guardan en el JSON, pero el autocompletado no las sugiere por defecto. Aparecen en la documentación y en la búsqueda.