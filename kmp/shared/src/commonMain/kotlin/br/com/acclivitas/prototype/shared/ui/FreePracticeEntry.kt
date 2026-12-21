package br.com.acclivitas.prototype.shared.ui

import androidx.compose.runtime.Composable
import br.com.acclivitas.prototype.shared.data.CurriculumCatalog

@Composable
internal expect fun FreePracticeEntry(
    language: String, label: String, catalog: CurriculumCatalog, enabled: Boolean, owner: String, legacyGenerations: List<String>,
)
