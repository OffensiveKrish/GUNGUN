/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.component

import androidx.compose.runtime.Composable
import com.gungun.music.models.MusicLanguages

@Composable
fun MultiSelectLanguageDialog(
    selectedLanguages: Set<String>,
    onDismiss: () -> Unit,
    onLanguagesSelected: (Set<String>) -> Unit,
) {
    PersonalizationPromptDialog(
        initialLanguages = selectedLanguages,
        initialGenres = emptySet(),
        promptLanguages = true,
        promptGenres = false,
        onDismiss = onDismiss,
        onSave = { languages, _ ->
            onLanguagesSelected(MusicLanguages.sanitize(languages))
            onDismiss()
        },
    )
}
