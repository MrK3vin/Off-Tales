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
- Creación de historias a partir de género, tema y tono mediante **OVHcloud AI Endpoints** o **AI Horde**, sin crear una cuenta ni una clave.
- Mistral como proveedor opcional si ya configuraste una clave.
- Validación del grafo completo: nodos accesibles, decisiones válidas y al menos un final.
- Lector sin conexión tipo chat con historial visible, decisiones de 1 a 4 opciones, progreso guardado y controles de tamaño de texto.
- Biblioteca con búsqueda por título, género o tema y orden alfabético.
- Seis historias incluidas para probar el modo sin conexión sin necesidad de configurar una clave de IA: **El faro de las mareas**, **La estación de los relojes**, **El jardín de cristal**, **La señal**, **El último tren** y **El bosque sin nombre**.

## Proveedores sin cuenta

La generación intenta los proveedores en este orden: **OVHcloud → AI Horde → Mistral** (Mistral solo si `MISTRAL_API_KEY` está configurada). No se repite automáticamente la misma solicitud; si un proveedor falla o devuelve HTTP 429, se prueba el siguiente.

- **OVHcloud AI Endpoints** consulta el catálogo público `/v1/models` y selecciona únicamente modelos gratuitos con capacidad suficiente. Su acceso anónimo tiene un límite documentado de 2 solicitudes por minuto, por IP y modelo.
- **AI Horde** consulta `/v1/models`, elige hasta cinco modelos con workers en línea y envía las solicitudes sin header `Authorization`, que utiliza su acceso anónimo. Añade `X-Title: Off-Tales` para atribuir el tráfico. Las solicitudes anónimas tienen prioridad menor y pueden esperar en cola.
- **Mistral** se conserva como opción para quienes ya tienen una clave; no es necesario para usar los proveedores anónimos.
- Las solicitudes piden historias compactas de 6 a 8 nodos con textos breves, desactivan el razonamiento (`reasoning_effort: none`) y permiten 2048 tokens. Si un proveedor marca la respuesta como truncada (`finish_reason: length`), se descarta y se prueba el siguiente proveedor; el error no muestra el JSON completo.

Fuentes oficiales:

- [AI Horde: chat completions y acceso anónimo](https://github.com/Haidra-Org/AI-Horde/blob/main/docs/how-to/send_chat_completions.md)
- [OVHcloud AI Endpoints: acceso anónimo y límites](https://docs.ovhcloud.com/en/guides/public-cloud/ai-machine-learning/ai-endpoints-capabilities)
- [OVHcloud AI Endpoints: modelos virtuales y ejemplos anónimos](https://docs.ovhcloud.com/en/guides/public-cloud/ai-machine-learning/ai-endpoints-virtual-models)
- [OVHcloud AI Endpoints: catálogo](https://www.ovhcloud.com/en/public-cloud/ai-endpoints/catalog/)

La generación envía los datos de la historia a servicios de terceros. Los modelos anónimos pueden cambiar de disponibilidad y no tienen una garantía de servicio; después de descargar una historia, su lectura no necesita red.

## Compilar y probar

Requisitos: JDK 17 y Android SDK 34.

Crea `local.properties` en la raíz (está ignorado por Git) con:

```properties
sdk.dir=/ruta/a/tu/Android/Sdk
MISTRAL_API_KEY=tu_clave_de_mistral_opcional
```

La clave de Mistral es opcional para compilar, generar con OVHcloud o AI Horde y usar las historias incluidas.

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk` y también está versionado en `dist/off-tales-android-v0.1.0-debug.apk`.

## Cobertura de pruebas

- Modelos, serialización y validación de grafos.
- Historia de las seis historias incluidas y sus finales.
- Repositorio local, carga y actualización de historias.
- Biblioteca: búsqueda y orden.
- Chat: opciones, historial, persistencia, tamaño de texto y navegación.
- Formulario de generación, fallback entre proveedores y botón para copiar el error completo al portapapeles.
- Selección de modelos gratuitos y disponibles, headers anónimos, respuestas en markdown, errores HTTP 429 y respuestas simuladas en un servidor local.

Las pruebas de actividades usan Robolectric solo en el conjunto de tests. La integración de IA no necesita una clave real durante las pruebas.

## Uso

1. Abre Off-Tales. Se descargan automáticamente las historias **El faro de las mareas**, **La estación de los relojes**, **El jardín de cristal**, **La señal**, **El último tren** y **El bosque sin nombre**.
2. Pulsa **Crear una historia con IA** y completa género, tema y tono. No necesitas crear una cuenta ni una clave.
3. Genera la historia y pulsa **Descargar para jugar sin conexión**.
4. En el chat, elige una opción. Los mensajes anteriores permanecen visibles, el progreso se guarda en el dispositivo y no hay un botón para retroceder en la decisión. Al llegar a un final, **Reiniciar historia** vuelve al inicio conservando el chat.
5. Usa los controles **A− / A+** para ajustar la lectura y la búsqueda de la biblioteca para encontrar historias rápidamente.

Los botones **Volver a la biblioteca** permiten salir de la generación o del chat sin deshacer la decisión ni borrar el progreso.

La generación necesita internet, pero no necesita una clave para OVHcloud o AI Horde. La descarga guarda el JSON completo en el almacenamiento interno de la app; el lector no realiza peticiones de red.

## Formato de historia

Las historias usan `schemaVersion: 1`, un `startNodeId` y una lista de `nodes`. Cada nodo contiene `id`, `text` y `choices`; cada decisión contiene `id`, `label` y `nextNodeId`. Los nodos no finales pueden tener entre 1 y 4 opciones y los nodos finales no tienen opciones. Debe existir al menos una decisión con varias opciones. El validador rechaza nodos inaccesibles, referencias inexistentes y grafos sin ramificaciones.

## Investigación de experiencia de usuario

Consulta [docs/ux-research.md](docs/ux-research.md) para ver las fuentes, las quejas revisadas y las mejoras priorizadas.

## Seguridad del prototipo

Si configuras `MISTRAL_API_KEY`, esta versión la integra en `BuildConfig` para simplificar la demo; una clave incluida en un APK puede extraerse. No configures una clave sensible para esta demo y, para una versión pública, utiliza un backend que mantenga las claves en el servidor. Los proveedores anónimos no requieren almacenar credenciales en la app.

## Estado

MVP funcional de generación con proveedores anónimos, validación, descarga local y lectura sin conexión tipo chat. La interfaz está hecha con vistas nativas de Android y no requiere librerías de UI externas.
