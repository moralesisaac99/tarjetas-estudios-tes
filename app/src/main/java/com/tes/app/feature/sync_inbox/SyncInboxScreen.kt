package com.tes.app.feature.sync_inbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tes.app.core.data.database.ImportQuarantineEntity
import com.tes.app.designsystem.components.SectionHeading
import com.tes.app.designsystem.theme.TesDesign

@Composable
fun SyncInboxScreen(
    safFolderUri: String?,
    lastSyncSummary: String?,
    statusBanner: String?,
    isSyncing: Boolean,
    quarantineItems: List<ImportQuarantineEntity>,
    onPickSafFolder: () -> Unit,
    onSyncNow: () -> Unit,
    onImportPastedJson: (String) -> Unit,
    onDismissQuarantineItem: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = TesDesign.tokens
    var pastedJson by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(tokens.spacing.md),
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.lg)
    ) {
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
                SectionHeading("Carpeta local sincronizada (SAF)")
                Text(
                    text = if (safFolderUri != null) {
                        "Carpeta vinculada. Estructura esperada: inbox/*.json y media/*"
                    } else {
                        "Sin carpeta vinculada. Selecciona la carpeta local donde sincronizas tus archivos."
                    },
                    style = tokens.typography.body,
                    color = tokens.colors.onSurface
                )
                if (!lastSyncSummary.isNullOrBlank()) {
                    Text(
                        text = "Ultimo escaneo: $lastSyncSummary",
                        style = tokens.typography.caption,
                        color = tokens.colors.mutedText
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
                ) {
                    OutlinedButton(
                        onClick = onPickSafFolder,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (safFolderUri == null) "Elegir carpeta" else "Cambiar carpeta")
                    }
                    Button(
                        onClick = onSyncNow,
                        enabled = safFolderUri != null && !isSyncing,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isSyncing) "Escaneando..." else "Sincronizar")
                    }
                }
            }
        }

        if (!statusBanner.isNullOrBlank()) {
            Surface(
                color = tokens.colors.surfaceVariant,
                shape = tokens.shapes.block,
                border = BorderStroke(1.dp, tokens.colors.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusBanner,
                    style = tokens.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.colors.onSurface,
                    modifier = Modifier.padding(tokens.spacing.md)
                )
            }
        }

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
                SectionHeading("Importar paquete pegando JSON")
                OutlinedTextField(
                    value = pastedJson,
                    onValueChange = { pastedJson = it },
                    placeholder = { Text("Pega aqui el JSON v1 (con o sin bloques ```json)...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 130.dp, max = 220.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
                ) {
                    OutlinedButton(
                        onClick = { pastedJson = "" },
                        enabled = pastedJson.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Limpiar")
                    }
                    Button(
                        onClick = {
                            onImportPastedJson(pastedJson)
                            pastedJson = ""
                        },
                        enabled = pastedJson.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Importar JSON")
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)) {
            SectionHeading("Cuarentena de paquetes (${quarantineItems.size})")
            if (quarantineItems.isEmpty()) {
                Text(
                    text = "Sin errores de importacion registrados.",
                    style = tokens.typography.caption,
                    color = tokens.colors.mutedText
                )
            } else {
                quarantineItems.forEach { entry ->
                    Surface(
                        color = tokens.colors.accentContrastBg,
                        shape = tokens.shapes.block,
                        border = BorderStroke(1.dp, tokens.colors.accentContrastBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(tokens.spacing.md),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = entry.fileName,
                                    style = tokens.typography.body.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.colors.accentContrastText,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { onDismissQuarantineItem(entry.id) }) {
                                    Text("Descartar", color = tokens.colors.warning)
                                }
                            }
                            Text(
                                text = entry.errorMessage,
                                style = tokens.typography.caption,
                                color = tokens.colors.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
