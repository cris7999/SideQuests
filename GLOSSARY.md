# Glosario de SideQuests

Términos del dominio y dónde viven en el código. Si un concepto cambia de nombre, se cambia aquí primero.

| Término | Significado | En el código |
|---|---|---|
| **SideQuest** (quest) | Algo que quieres avanzar en ratos sueltos: un proyecto, una certificación o un hábito. | `QuestEntity`, `QuestType` |
| **Tipo** | Proyecto, Certificación o Hábito. Decide qué metas tiene la quest. | `QuestType` |
| **Plan** | Las metas de una quest según su tipo. Un hábito no tiene módulos; un proyecto no tiene examen. | `QuestPlan` |
| **Meta semanal** | Minutos por semana (proyecto, certificación; mínimo 10) o días por semana (hábito; 1 a 7). | `WeeklyGoalMinutes`, `WeeklyGoalDays` |
| **Módulos** | Partes de una certificación; completados siempre entre 0 y el total. | `ModuleProgress` |
| **Examen** | Fecha del examen de una certificación. | `QuestPlan.Certification.examDate` |
| **Próximo paso** | Lo siguiente que hay que hacer en un proyecto o certificación. Los hábitos no tienen. | `QuestEntity.nextStep`, `tracksNextStep` |
| **Subtarea** (paso) | Elemento de la mini-checklist de una quest. Al completarla, el próximo paso pasa a la primera pendiente. | `SubTaskEntity`, `SubTaskSteps` |
| **Sesión** (registro, log) | Minutos dedicados a una quest en un momento dado, con nota y motivación opcionales. | `SessionLogEntity`, `LoggedSession` |
| **Registro rápido** | Añadir una sesión con un toque: +15 min, o la duración estimada del hábito (mínimo 10). | `QuickLog` |
| **Timer** | Cronómetro de una sesión en curso; al pararlo se registra la sesión redondeada al minuto (mínimo 1). | `TimerManager`, `TimerSession` |
| **Motivación** | Valoración de 0 a 10 de una sesión. | `Motivation` |
| **Hueco** (gap) | Tiempo libre que tienes ahora; filtra las quests que caben en él. | `HomeFilter.gapMinutes` |
| **Energía** | Ligero, Medio o Deep Work; filtra quests por el esfuerzo que piden. | `EnergyLevel`, `HomeFilter.energy` |
| **Minutos rescatados** | Minutos registrados hoy o esta semana, en todas las quests. | `Dashboard.rescuedMinutes` |
| **Objetivo diario** | Minutos rescatados que quieres al día (10 a 480). | `DailyGoal`, `UserPreferences` |
| **Racha** | Días seguidos con al menos una sesión, terminando hoy o ayer. | `Streak` |
| **XP y nivel** | Por categoría: minutos + 10 por sesión; un nivel cada 120 XP. | `Dashboard.categoryXp` |
| **Semana** | De lunes a domingo, en la zona horaria del dispositivo. | `Calendar` (en `core/stats`) |
| **Copia de seguridad** | Archivo JSON con quests, sesiones y subtareas. Al importarla se reemplaza todo, previa confirmación. | `BackupDocument`, `BackupCodec` |
