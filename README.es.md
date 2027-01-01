# HealthManager

[English](README.md) · **Español (España)**

Aplicación Android que lee seis tipos de datos de **Health Connect** (pasos, ejercicio, sueño, peso, frecuencia cardíaca y calorías quemadas), los guarda en **Room** y los mantiene al día mediante la **API de cambios de Health Connect**.

La interfaz nunca consulta Health Connect: Room es su única fuente de verdad, así que el panel muestra de inmediato los datos en caché y los actualiza en el sitio cuando termina una sincronización.

> Estado: **el motor de sincronización está terminado para los seis tipos de datos** (fases 0–6), validado en un dispositivo con el corte de pasos; el onboarding está terminado y el panel ya compone sus seis tarjetas en `:app` (fase 8). Los ajustes ya muestran el estado de sincronización de cada tipo y ofrecen «Sincronizar ahora» (fase 9.1); ya se configuran la frecuencia, las unidades y la prioridad de fuentes, y **Borrar todos los datos locales** vacía la base de datos, los ajustes y los tres trabajos programados, y vuelve al onboarding. Desvincular revoca los permisos de Health Connect y conserva tus datos guardados, y una revocación detectada pregunta una vez por tipo si conservarlos o borrarlos. Un fallo transitorio lo reintenta WorkManager hasta un número fijo de intentos en vez de abortar el tipo al primero, y un token de sincronización caducado provoca una relectura acotada en **todos** los tipos en vez de dejar ese tipo fallando para siempre. La base del esquema está probada y `verifyProjectRules -Phm.migrations=true` rechaza un esquema cuya versión no tenga migración. Cada sincronizador clasifica ahora los fallos por un único guard compartido, así que una excepción inesperada queda registrada como motivo en vez de dejar un éxito obsoleto. Lo siguiente es el cifrado. Las muestras de frecuencia cardíaca ya se guardan (antes la sincronización devolvía un resultado vacío); la deduplicación por minuto y el resumen diario están cubiertos por tests; la retención condensa el detalle en cubos de 5 minutos pasados 30 días y el resumen se reconstruye desde ellos por cubo (P5-09, P6-06). El motor —la parte que falló en la app anterior— es justo la que ya existe y está probada. Ya están las seis listas y las cinco pantallas de detalle (fase 11), los repasos de Material 3 y de lenguaje visual cálido (fases 12–13), y la fase 15 cambió cómo llega el historial: **cada ejecución lee hoy para todos los tipos permitidos antes que cualquier día anterior**, una lista muestra los 30 días alrededor de hoy sin importar nada al abrirla, y su pie **Cargar más** amplía solo ese tipo a 90 días y luego a un año cuando das permiso de historial. Los 30 días anteriores se releen como mucho una vez al día por tipo, y el intervalo de fondo por defecto es de cuatro horas.

## Por qué existe este proyecto

La HealthManager anterior leía de Health Connect de forma poco fiable. Esta se reconstruye desde cero con el motor de sincronización como pieza crítica, y todo lo demás (persistencia en Room, interfaz, ajustes) se diseña a su alrededor. Es de solo lectura: nunca escribe en Health Connect y nunca saca datos de salud del dispositivo.

| Objetivo | Criterio de aceptación |
| --- | --- |
| Arranque con datos | Primer fotograma con datos en caché por debajo de 500 ms (Pixel 9 Pro, build de release con Baseline Profile) |
| Datos rellenados a posteriori | Un registro insertado con fecha de hace 3 días aparece tras la siguiente sincronización, con ese día recalculado |
| Borrados | Un registro borrado en Health Connect desaparece de Room y su día se recalcula |
| Resiliencia | Si Health Connect no responde, se siguen viendo todos los datos en caché más el motivo del fallo |
| Sin pérdida de datos | Interrumpir una sincronización nunca produce duplicados ni huecos al reanudar |
| Testabilidad | Dominio y motor de sincronización con >= 90 % de cobertura de línea, escritos con TDD |

## Arquitectura en una imagen

```mermaid
flowchart LR
  hc[("Health Connect")] --> syncer[":core:healthconnect<br/>envoltorio del SDK, DTO Hc*"]
  syncer --> engine[":core:data<br/>motor de sincronización, repositorios"]
  engine --> db[("Room<br/>:core:database")]
  db --> cards[":feature:steps · heartrate · sleep<br/>weight · calories · exercise"]
  cards --> dash[":feature:dashboard<br/>huecos (slots)"]
  dash --> app[":app<br/>Hilt, navegación, WorkManager"]
  domain[":core:domain · :core:model<br/>Kotlin puro"] --- cards
```

- Un módulo de funcionalidad por tipo de dato (ADR-020); `:feature:dashboard` define la maqueta y `:app` rellena sus huecos.
- Ningún tipo de `androidx.health.connect` sale de `:core:healthconnect`; `:core:domain`, `:core:model` y `:core:testing` son Kotlin puro.
- `Clock`, `ZoneId` y los dispatchers siempre se inyectan.
- Una tarea raíz `verifyProjectRules` rompe el build si una dependencia, un import o un patrón prohibido incumple esas reglas.
- Una sincronización fallida nunca mata la app: el coordinador clasifica el fallo, lo publica y los lanzadores están protegidos. Que un tipo falle no detiene a los demás.
- Todo disparador pasa por un único `SyncCoordinator`: una ejecución a la vez, y un disparador que llega durante una ejecución se une a ella en lugar de lanzar otra. La petición periódica es única; un cambio de intervalo la actualiza en vez de ignorarse.
- La tarjeta de pasos es la primera tarjeta real: cinco estados, una tira de siete días y un valor de accesibilidad que lleva el número en vez de dejarlo solo a las barras.
- El gesto de tirar para actualizar y el botón de la cabecera comparten un único camino al ViewModel; el panel no limita la frecuencia, porque unirse a una ejecución en curso es trabajo del coordinador.
- El marco del panel es de ranuras: `:feature:dashboard` posee la cabecera, la frescura, los avisos y la rejilla, y `:app` aporta el hero y las tarjetas, de modo que el panel nunca depende de otra feature.
- La sincronización periódica sigue al permiso de segundo plano: concedido, la programa; revocado, la cancela y activa un recordatorio diario. El detalle de frecuencia cardíaca de más de 30 días se condensa en tramos de 5 minutos con un worker local que se ejecuta con independencia de ese permiso.
- En el primer arranque se cancela la cadena de WorkManager de la v1 y se **espera** a que termine antes de programar nada de la v2: dos motores de sincronización a la vez es justo el problema de datos duplicados que la reescritura evita.

## Tecnologías

Kotlin · Jetpack Compose + Material 3 · Hilt · Room 3 (`androidx.room3`, KSP, `SQLiteDriver`) · WorkManager · Preferences DataStore · Health Connect `connect-client` 1.1.0.

Herramientas: AGP 9.5.3, Gradle 9.6.1, Kotlin 2.3.21, `compileSdk 37`, `minSdk 34`, JDK 21. La tabla aprobada, con la fuente de cada versión, está en [`docs/VERSIONS.md`](docs/VERSIONS.md).

Pruebas: JUnit 4 + kotlin-test + AssertK + Turbine + Robolectric. Calidad: detekt, Spotless/ktlint, lint de Android (los avisos son errores) y Kover con umbrales del 90 % en dominio y motor.

## Claves de los proveedores de IA

El análisis con IA lee `GEMINI_API_KEY`, `CHATGPT_API_KEY` y `OPENROUTER_API_KEY` de `local.properties` o del entorno.
Sin ellas la app compila y los proveedores en la nube no están disponibles. **Las claves quedan compiladas dentro de
la app** (ADR-038): no compartas una compilación hecha con las tuyas.

## Compilar y verificar

```bash
./gradlew check                 # pruebas, lint, detekt, formato, cobertura y reglas de proyecto
./gradlew test                  # solo pruebas unitarias
./gradlew :app:assembleDebug    # APK de debug
./gradlew spotlessApply         # reformatear
./gradlew --stop                # detener demonios atascados
```

`local.properties` debe apuntar a un SDK de Android con `platforms;android-37.2` y `build-tools;37.0.0`.

La CI ejecuta ese mismo trabajo como tareas independientes —`rules`, `format`, `detekt`, `lint`, cinco tareas `test` acotadas, `coverage` y `build`—, de modo que un check en rojo dice qué se ha roto.

## Documentación

Toda la documentación está en inglés y vive en [`docs/`](docs/):

| Documento | Contenido |
| --- | --- |
| [`docs/HealthManager_definition.md`](docs/HealthManager_definition.md) | Definición completa: objetivos, restricciones, modelo de datos, motor, plan |
| [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) | Módulos, reglas de dependencias, contratos, inyección |
| [`docs/SYNC_ENGINE.md`](docs/SYNC_ENGINE.md) | Algoritmo de sincronización, reglas de escritura, deduplicación, errores |
| [`docs/DESIGN.md`](docs/DESIGN.md) | Contrato de interfaz aprobado (provisional): tokens, contraste medido, textos EN/ES |
| [`docs/adr/`](docs/adr/README.md) | Un ADR por decisión cerrada |
| [`BACKLOG.md`](BACKLOG.md) | Tareas por fase con criterio de "hecho" |
| [`docs/tasks/`](docs/tasks/README.md) | Especificación paso a paso de cada tarea |
| [`docs/TESTING.md`](docs/TESTING.md) | Flujo TDD y los 14 escenarios de aceptación del motor |
| [`docs/VERIFICATION_LOG.md`](docs/VERIFICATION_LOG.md) | Preguntas de dispositivo con su resultado registrado |

## Privacidad

Acceso de solo lectura a Health Connect. Los datos de salud solo salen del dispositivo cuando permites la IA en la nube y pides un informe, que se envía a Google (Gemini), OpenAI u OpenRouter; la biblioteca de IA del móvil envía a Google diagnósticos sin valores de salud ([política de privacidad](docs/PRIVACY_POLICY.md)). Base de datos y ajustes excluidos de las copias de seguridad, y la base de datos cifrada con SQLCipher bajo una clave custodiada por el Android Keystore (utilizable con el dispositivo bloqueado, para que la sincronización en segundo plano siga funcionando). Los valores de salud nunca se escriben en el log.

## Cómo contribuir

`main` está protegida: todo cambio entra por una pull request con las conversaciones resueltas; squash y rebase están deshabilitados, así que el historial son solo merge commits, y no se permite push directo, force-push ni borrado. El acuerdo de trabajo (TDD, documentación y código en el mismo commit, protocolo de tareas) está en [`AGENTS.md`](AGENTS.md).

Lee [`CONTRIBUTING.md`](CONTRIBUTING.md) para el flujo de ramas, commits y comprobaciones, y [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md) para saber cómo se revisa. Para comunicar una vulnerabilidad usa [`SECURITY.md`](SECURITY.md), nunca una incidencia pública.

## Licencia

[MIT](LICENSE) © 2026 David Ruiz.
