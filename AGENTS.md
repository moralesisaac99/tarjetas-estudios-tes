# Reglas del proyecto Tarjetas de estudios (TES)

- **Nombre y paquete:** App visible `TES` (`Tarjetas de estudios (TES)`), paquete `com.tes.app`, módulo único `:app`, una sola Activity (`MainActivity`) y 100 % Jetpack Compose.
- **Contrato de datos inmutable:** No modificar ni renombrar campos de `docs/concept_pack.schema.json` (`schema_version = 1`) sin migración explícita y actualización de `PackImporterTest.kt`.
- **Separación de capas:** `designsystem/` solo contiene tokens, componentes visuales y plantillas de tarjeta (`Editorial` y `Academica Densa`). Prohibido importar Room, acceso a archivos o red dentro de `designsystem/`.
- **100 % offline y sin Play Services:** No agregar Firebase, Google Play Services ni dependencias que exijan cuenta en la nube. Wikimedia Commons es estrictamente opcional mediante el interruptor en Ajustes.
- **Asset Mermaid offline:** Mantener el renderizado local desde `app/src/main/assets/mermaid.min.js` sin reemplazarlo por un CDN externo.
- **Validación obligatoria:** Cualquier cambio en `core/domain/`, `core/data/` o `core/sync/` debe mantener pasando `gradle testDebugUnitTest`.
