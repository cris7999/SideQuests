# Registro de decisiones

Cada entrada dice qué se hizo, por qué y cómo se comprobó. Las más recientes arriba.

## 2026-12-12 · Aplicar ub-mode (PR #1)

| Acción | Motivo (principio de ub-mode) | Cómo se comprobó |
|---|---|---|
| Añadir wrapper de Gradle y CI | Hacer primero lo que ayuda a todas las fases | El CI se ejecuta en la PR |
| Crear `:core` en Kotlin puro con detekt, Kover y pitest | La lógica de negocio en funciones puras; *Build the Lever* para sustituir crapper, dryer y mutator | `./gradlew :core:test :core:detekt :core:koverVerify :core:pitest`: cobertura 99 %, mutación 94 % |
| `QuestPlan` sellado y tipos con rango (`Motivation`, `WeeklyGoalDays`...) | Hacer imposibles los estados ilegales; una decisión en un solo sitio | Tests de `core/quest` |
| Estadísticas y dashboard con `Clock` inyectado | Funciones puras; tests que no dependen del día real | Tests de `core/stats` con reloj fijo |
| `BackupCodec` valida toda la copia antes de escribir; diálogo de confirmación | Comprobar los datos donde entran; no borrar datos sin avisar | `BackupCodecTest`, `SideQuestsViewModelTest`, `SideQuestsAppFlowTest` |
| Room `exportSchema = true` y tests de migración con esquemas antiguos reales | Fijar lo que hace el código antes de cambiarlo | `MigrationTest` |
| Timer: tiempo desde el reloj, un escritor, guardado pendiente e idempotente | Una fuente de verdad; separar estado compartido; operaciones idempotentes | `TimerSessionTest`, `TimerManagerTest` |
| Subtareas en transacción que lee filas actuales | Arreglar la causa (lista desactualizada), no esconderla | `QuestDaoTest` |
| `FakeQuestDao` sustituido por Room en memoria (Robolectric) | Testear comportamiento real, no una copia que puede divergir | Tests de DAO, repositorio, timer y ViewModel |
| ViewModel con dependencias inyectadas y `buildUiState` puro | Poder testear el ViewModel; lógica fuera de la UI | `SideQuestsViewModelTest`, `BuildUiStateTest` |
| Partir `MainActivity`; `LocalIsDarkTheme`; un único formateador de minutos | Refactorizar con tests que fijan el comportamiento; quitar duplicación | Tests funcionales de UI |
| Tests de UI movidos de instrumentados a Robolectric | Que se ejecuten en cada push sin emulador | CI job `app` |

### Pendiente
- El módulo `:app` no pasa detekt sin avisos; de momento solo informa (`ignoreFailures`). Bajar los avisos de la UI poco a poco.
- Los paquetes de `QuestType`/`EnergyLevel` se movieron a `com.sidequests.core.quest`.
