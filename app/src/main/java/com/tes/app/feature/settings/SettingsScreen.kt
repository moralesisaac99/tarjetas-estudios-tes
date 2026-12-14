package com.tes.app.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tes.app.core.data.preferences.AppSettingsState
import com.tes.app.designsystem.card_templates.CardTemplateStyle
import com.tes.app.designsystem.components.SectionHeading
import com.tes.app.designsystem.theme.TesDesign
import com.tes.app.designsystem.theme.ThemePreset

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettingsState,
    availableCourses: List<String>,
    totalConcepts: Int,
    feedbackMessage: String?,
    onSelectIntervalMinutes: (Long) -> Unit,
    onSelectCourseFilter: (String?) -> Unit,
    onToggleWikimedia: (Boolean) -> Unit,
    onSelectTheme: (ThemePreset) -> Unit,
    onSelectCardTemplate: (CardTemplateStyle) -> Unit,
    onSendTestNotification: () -> Unit,
    onExportMarkdown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = TesDesign.tokens
    val intervals = listOf(45L to "45 min", 90L to "90 min", 120L to "2 h", 240L to "4 h")

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(tokens.spacing.md),
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.lg)
    ) {
        if (!feedbackMessage.isNullOrBlank()) {
            Surface(
                color = tokens.colors.surfaceVariant,
                shape = tokens.shapes.block,
                border = BorderStroke(1.dp, tokens.colors.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = feedbackMessage,
                    style = tokens.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.colors.onSurface,
                    modifier = Modifier.padding(tokens.spacing.md)
                )
            }
        }

        SettingsCard(title = "Frecuencia de notificaciones") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
            ) {
                intervals.forEach { (minutes, label) ->
                    SelectableOptionChip(
                        label = label,
                        selected = settings.notificationIntervalMinutes == minutes,
                        onClick = { onSelectIntervalMinutes(minutes) }
                    )
                }
            }
            Button(
                onClick = onSendTestNotification,
                enabled = totalConcepts > 0,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (totalConcepts > 0) {
                        "Enviar notificacion de prueba ahora"
                    } else {
                        "Importa al menos 1 tarjeta para probar"
                    }
                )
            }
        }

        SettingsCard(title = "Modo parcial (filtrar materia)") {
            Text(
                text = "Cuando seleccionas una materia, TES solo muestra tarjetas de ese curso.",
                style = tokens.typography.caption,
                color = tokens.colors.mutedText
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
            ) {
                SelectableOptionChip(
                    label = "Todas las materias",
                    selected = settings.activeCourseFilter == null,
                    onClick = { onSelectCourseFilter(null) }
                )
                availableCourses.forEach { course ->
                    SelectableOptionChip(
                        label = course,
                        selected = settings.activeCourseFilter == course,
                        onClick = { onSelectCourseFilter(course) }
                    )
                }
            }
        }

        SettingsCard(title = "Visuales (Opcion A · 3 capas)") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Descarga automatica en Wikimedia",
                        style = tokens.typography.body.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.colors.onSurface
                    )
                    Text(
                        text = "Si lo apagas, la app opera 100 % offline y ofrece boton manual en cada ficha.",
                        style = tokens.typography.caption,
                        color = tokens.colors.mutedText
                    )
                }
                Switch(
                    checked = settings.allowWikimediaAutoFetch,
                    onCheckedChange = onToggleWikimedia
                )
            }
        }

        SettingsCard(title = "Apariencia modular") {
            Text(
                text = "Tema",
                style = tokens.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.colors.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
            ) {
                SelectableOptionChip(
                    label = "Papel Claro",
                    selected = settings.themePreset == ThemePreset.PAPER_LIGHT,
                    onClick = { onSelectTheme(ThemePreset.PAPER_LIGHT) }
                )
                SelectableOptionChip(
                    label = "Pizarra Oscuro",
                    selected = settings.themePreset == ThemePreset.SLATE_DARK,
                    onClick = { onSelectTheme(ThemePreset.SLATE_DARK) }
                )
                SelectableOptionChip(
                    label = "AMOLED",
                    selected = settings.themePreset == ThemePreset.AMOLED_DARK,
                    onClick = { onSelectTheme(ThemePreset.AMOLED_DARK) }
                )
            }

            Text(
                text = "Plantilla de tarjeta",
                style = tokens.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.colors.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
            ) {
                CardTemplateStyle.entries.forEach { style ->
                    SelectableOptionChip(
                        label = style.displayName,
                        selected = settings.cardTemplate == style,
                        onClick = { onSelectCardTemplate(style) }
                    )
                }
            }
        }

        SettingsCard(title = "Respaldo abierto") {
            OutlinedButton(
                onClick = onExportMarkdown,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Exportar biblioteca a Markdown (.md)")
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    val tokens = TesDesign.tokens
    Surface(
        color = tokens.colors.surface,
        shape = tokens.shapes.card,
        border = BorderStroke(1.dp, tokens.colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(tokens.spacing.md),
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
        ) {
            SectionHeading(title)
            content()
        }
    }
}

@Composable
private fun SelectableOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = TesDesign.tokens
    Surface(
        color = if (selected) tokens.colors.primary else tokens.colors.surfaceVariant,
        shape = tokens.shapes.chip,
        border = BorderStroke(1.dp, if (selected) tokens.colors.primary else tokens.colors.border),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = tokens.typography.caption.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) tokens.colors.onPrimary else tokens.colors.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
