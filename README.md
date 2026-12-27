# Off-Tales

Off-Tales es una aplicación Android para crear y disfrutar historias interactivas generadas con IA.

## Visión

- Generar cada historia desde cero, con sus personajes, escenario y ramificaciones.
- Descargar una historia completa para jugarla sin conexión.
- Tomar decisiones mediante opciones predefinidas, sin depender de una conexión durante la partida.
- Explorar diferentes finales y volver a decisiones anteriores para descubrir otras ramas.

## Prototipo Android

El prototipo incluye:

- Biblioteca local con historias descargadas para jugar offline.
- Creación de historias a partir de género, tema y tono mediante la API de Mistral.
- Validación del grafo completo: nodos accesibles, decisiones válidas y al menos un final.
- Lector offline con opciones predefinidas, retorno a decisiones anteriores y reinicio.
- Historia de ejemplo incluida para probar el modo offline sin necesidad de configurar una clave de IA.

## Compilar y probar

Requisitos: JDK 17 y Android SDK 34.

Crea `local.properties` en la raíz (está ignorado por Git) con:

```properties
sdk.dir=/ruta/a/tu/Android/Sdk
MISTRAL_API_KEY=tu_clave_de_mistral
```

La clave es opcional para compilar y para usar la historia de ejemplo. Para generar historias con IA, configúrala antes de compilar.

```bash
./gradlew testDebugUnitTest assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk`.

## Uso

1. Abre Off-Tales. La historia **El faro de las mareas** se descarga automáticamente como ejemplo offline.
2. Pulsa **Crear una historia con IA** y completa género, tema y tono.
3. Genera la historia y pulsa **Descargar para offline y jugar**.
4. En el lector, elige una opción, vuelve a una decisión anterior o reinicia para explorar otros finales.

La generación necesita internet y una clave válida. La descarga guarda el JSON completo en el almacenamiento interno de la app; el lector no realiza peticiones de red.

## Formato de historia

Las historias usan `schemaVersion: 1`, un `startNodeId` y una lista de `nodes`. Cada nodo contiene `id`, `text` y `choices`; cada decisión contiene `id`, `label` y `nextNodeId`. Los nodos finales tienen `choices` vacía. El validador rechaza nodos inaccesibles, referencias inexistentes y grafos sin ramificaciones.

## Seguridad del prototipo

Esta versión es un prototipo: integra la clave de Mistral en `BuildConfig` para simplificar la demo. No debe usarse así en producción porque una clave incluida en un APK puede extraerse. Para una versión pública, sustituye esta integración por un backend que mantenga la clave en el servidor.

## Estado

MVP funcional de generación, validación, descarga local y lectura offline. La interfaz está hecha con vistas nativas de Android y no requiere librerías de UI externas.
