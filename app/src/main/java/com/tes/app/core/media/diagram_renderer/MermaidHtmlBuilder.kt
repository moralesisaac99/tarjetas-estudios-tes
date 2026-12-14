package com.tes.app.core.media.diagram_renderer

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class DiagramPalette(
    val isDark: Boolean,
    val backgroundHex: String,
    val surfaceHex: String,
    val primaryHex: String,
    val onSurfaceHex: String,
    val borderHex: String
)

object MermaidHtmlBuilder {

    fun buildOfflineHtml(mermaidCode: String, palette: DiagramPalette): String {
        val escapedCodeJson = Json.encodeToString(mermaidCode.trim())
        val baseTheme = if (palette.isDark) "dark" else "default"

        return """
            <!DOCTYPE html>
            <html lang="es">
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=3.0" />
              <style>
                * { box-sizing: border-box; margin: 0; padding: 0; }
                html, body {
                  background-color: ${palette.backgroundHex};
                  color: ${palette.onSurfaceHex};
                  font-family: sans-serif;
                  width: 100%;
                  overflow-x: auto;
                }
                #diagram-container {
                  display: flex;
                  justify-content: center;
                  align-items: center;
                  padding: 12px;
                  min-height: 160px;
                }
                #diagram-container svg {
                  max-width: 100%;
                  height: auto;
                }
                .error-box {
                  padding: 12px;
                  font-size: 13px;
                  border: 1px solid ${palette.borderHex};
                  border-radius: 8px;
                  background: ${palette.surfaceHex};
                  color: ${palette.onSurfaceHex};
                }
              </style>
              <script src="file:///android_asset/mermaid.min.js"></script>
            </head>
            <body>
              <div id="diagram-container"></div>
              <script>
                (async function () {
                  const container = document.getElementById('diagram-container');
                  const source = $escapedCodeJson;
                  try {
                    if (typeof mermaid === 'undefined') {
                      throw new Error('mermaid.min.js no encontrado en assets');
                    }
                    mermaid.initialize({
                      startOnLoad: false,
                      securityLevel: 'strict',
                      theme: '$baseTheme',
                      themeVariables: {
                        background: '${palette.backgroundHex}',
                        primaryColor: '${palette.surfaceHex}',
                        primaryTextColor: '${palette.onSurfaceHex}',
                        primaryBorderColor: '${palette.primaryHex}',
                        lineColor: '${palette.primaryHex}',
                        secondaryColor: '${palette.surfaceHex}',
                        tertiaryColor: '${palette.backgroundHex}'
                      }
                    });
                    const { svg } = await mermaid.render('tes-diagram', source);
                    container.innerHTML = svg;
                  } catch (err) {
                    container.innerHTML = '<div class="error-box">No se pudo renderizar el diagrama Mermaid.</div>';
                  }
                })();
              </script>
            </body>
            </html>
        """.trimIndent()
    }
}
