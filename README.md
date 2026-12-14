# Tarjetas de estudios (TES)

Aplicacion Android nativa modular (Kotlin + Jetpack Compose + Room + WorkManager) para memorizar conceptos academicos mediante notificaciones aleatorias ponderadas con micro-definicion directa.

## Caracteristicas principales

- **Nombre visible en Android:** `TES`
- **Ingesta multiplataforma offline:** escaneo periodico y manual de carpeta local mediante Android SAF (`inbox/*.json` y `media/*`) mas pegado rapido de paquetes JSON v1.
- **Pipeline visual en 3 capas (Opcion A):**
  1. Imagenes locales propias o sobrescritura por `<concept-id>.png/jpg/webp` en `media/`.
  2. Diagramas conceptuales Mermaid renderizados 100 % offline en WebView con colores del tema activo.
  3. Descarga opcional desde Wikimedia Commons con cache local e interruptor en Ajustes.
- **Diseno modular intercambiable:** capa `designsystem/` separada del motor, con 3 temas (`Papel Claro`, `Pizarra Oscuro`, `AMOLED`) y 2 plantillas de tarjeta (`Editorial` y `Academica Densa`).
- **Repaso adaptativo:** acciones directas en la notificacion (`Ya lo domino` / `Repetir pronto`), seleccion aleatoria ponderada y Modo Parcial por materia.

## Compilacion automatica a APK (sin Android Studio)

1. Sube este proyecto a un repositorio en GitHub en la rama `main`.
2. GitHub Actions ejecutara `.github/workflows/build-apk.yml`, que:
   - Descarga `mermaid.min.js` en `app/src/main/assets/`.
   - Corre todas las pruebas unitarias (`gradle testDebugUnitTest`).
   - Compila y publica el artefacto `tes-debug-apk` (`app-debug.apk`).
3. Descarga el `.apk` desde la pestana **Actions** e instalalo en tu Android.

## Compilacion local (CLI)

```bash
mkdir -p app/src/main/assets
curl -fSL "https://cdn.jsdelivr.net/npm/mermaid@11.4.1/dist/mermaid.min.js" -o app/src/main/assets/mermaid.min.js
gradle testDebugUnitTest assembleDebug
```
