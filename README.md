# SideQuests

App Android minimalista (Material 3) para aprovechar huecos libres en el trabajo y convertirlos en progreso real en **proyectos personales**, **certificaciones** y **hábitos**.

## Características principales

- **Cero fricción al registrar:** botones de `+15m` (o check `✓` en hábitos) directamente en cada tarjeta.
- **Selector de huecos (*"¿Qué hago ahora?"*):** filtra tus quests según el tiempo disponible (`10m`, `20m`, `45m`, `+1h`) o usa **Elige por mí** para evitar la parálisis por análisis.
- **Timer en 1 toque:** cronómetro con notificación persistente y botón rápido para guardar o descartar la sesión.
- **Adaptado a cada tipo de quest:**
  - **Proyectos:** campo de *"Próximo paso"* para retomar en segundos.
  - **Certificaciones:** seguimiento de módulos/temas, horas y días restantes al examen.
  - **Hábitos:** metas semanales flexibles (días/semana o minutos/semana).
- **Widget de inicio (Jetpack Glance):** registra progreso sin abrir la app.
- **100% Offline-first + Backup JSON:** base de datos local con Room y exportación/importación en JSON.

## Stack técnico

- **Kotlin** + **Jetpack Compose** + **Material 3**
- **Room** (persistencia local)
- **Jetpack Glance** (App Widget)
- **Kotlinx Serialization** (backup JSON)
- **Coroutines & StateFlow** (MVVM)

## Cómo abrir y compilar

1. Abre la carpeta `SideQuests` con **Android Studio** (Ladybug o superior recomendado).
2. Deja que Gradle sincronice las dependencias (JDK 17).
3. Ejecuta el módulo `app` en un emulador o dispositivo físico (Android 8.0+ / API 26+).
