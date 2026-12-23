# Ren'Py Support para WebStorm (Fase 1: resaltado)

## Requisitos
- JDK 21 (el IDE usa su propio runtime; esto solo es para compilar). Instalar https://adoptium.net/ Temurin 21 JDK de Java. Y el plugin de Gradle de Webstorm.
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

## Siguientes fases
