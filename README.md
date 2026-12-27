# Off-Tales

Off-Tales es una aplicación Android para crear y disfrutar historias interactivas generadas con IA.

## Visión

- Generar cada historia desde cero, con sus personajes, escenario y ramificaciones.
- Descargar una historia completa para jugarla sin conexión.
- Tomar decisiones mediante opciones predefinidas, sin depender de una conexión durante la partida.
- Explorar diferentes finales sin perder el historial de la conversación.

## Prototipo Android

El prototipo incluye:

- Biblioteca local con historias descargadas para jugar sin conexión.
- Creación de historias a partir de género, tema y tono mediante la API de Mistral.
- Validación del grafo completo: nodos accesibles, decisiones válidas y al menos un final.
- Lector sin conexión tipo chat con historial visible, decisiones de 1 a 4 opciones, progreso guardado y controles de tamaño de texto.
- Biblioteca con búsqueda por título, género o tema y orden alfabético.
- Seis historias incluidas para probar el modo sin conexión sin necesidad de configurar una clave de IA: **El faro de las mareas**, **La estación de los relojes**, **El jardín de cristal**, **La señal**, **El último tren** y **El bosque sin nombre**.

## Compilar y probar

Requisitos: JDK 17 y Android SDK 34.

Crea `local.properties` en la raíz (está ignorado por Git) con:

```properties
sdk.dir=/ruta/a/tu/Android/Sdk
MISTRAL_API_KEY=tu_clave_de_mistral
```

La clave es opcional para compilar y para usar las historias incluidas. Para generar historias con IA, configúrala antes de compilar.

```bash
./gradlew testDebugUnitTest assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk` y también está versionado en `dist/off-tales-android-v0.1.0-debug.apk`.

## Cobertura de pruebas

- Modelos, serialización y validación de grafos.
- Historia de las seis historias incluidas y sus finales.
- Repositorio local, carga y actualización de historias.
- Biblioteca: búsqueda y orden.
- Chat: opciones, historial, persistencia, tamaño de texto y navegación.
- Formulario de generación y integración de IA con respuestas simuladas en un servidor local.

Las pruebas de actividades usan Robolectric solo en el conjunto de tests. La integración de IA no necesita una clave real durante las pruebas.

## Uso

1. Abre Off-Tales. Se descargan automáticamente las historias **El faro de las mareas**, **La estación de los relojes**, **El jardín de cristal**, **La señal**, **El último tren** y **El bosque sin nombre**.
2. Pulsa **Crear una historia con IA** y completa género, tema y tono.
3. Genera la historia y pulsa **Descargar para jugar sin conexión**.
4. En el chat, elige una opción. Los mensajes anteriores permanecen visibles, el progreso se guarda en el dispositivo y no hay un botón para retroceder en la decisión. Al llegar a un final, **Reiniciar historia** vuelve al inicio conservando el chat.
5. Usa los controles **A− / A+** para ajustar la lectura y la búsqueda de la biblioteca para encontrar historias rápidamente.

Los botones **Volver a la biblioteca** permiten salir de la generación o del chat sin deshacer la decisión ni borrar el progreso.

La generación necesita internet y una clave válida. La descarga guarda el JSON completo en el almacenamiento interno de la app; el lector no realiza peticiones de red.

## Formato de historia

Las historias usan `schemaVersion: 1`, un `startNodeId` y una lista de `nodes`. Cada nodo contiene `id`, `text` y `choices`; cada decisión contiene `id`, `label` y `nextNodeId`. Los nodos no finales pueden tener entre 1 y 4 opciones y los nodos finales no tienen opciones. Debe existir al menos una decisión con varias opciones. El validador rechaza nodos inaccesibles, referencias inexistentes y grafos sin ramificaciones.

## Investigación de experiencia de usuario

Consulta [docs/ux-research.md](docs/ux-research.md) para ver las fuentes, las quejas revisadas y las mejoras priorizadas.

## Seguridad del prototipo

Esta versión es un prototipo: integra la clave de Mistral en `BuildConfig` para simplificar la demo. No debe usarse así en producción porque una clave incluida en un APK puede extraerse. Para una versión pública, sustituye esta integración por un backend que mantenga la clave en el servidor.

## Estado

MVP funcional de generación, validación, descarga local y lectura sin conexión tipo chat. La interfaz está hecha con vistas nativas de Android y no requiere librerías de UI externas.
