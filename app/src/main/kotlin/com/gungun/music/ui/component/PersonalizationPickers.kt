/**
 * Gungun Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.gungun.music.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.gungun.music.R
import com.gungun.music.models.MusicGenre
import com.gungun.music.models.MusicGenres
import com.gungun.music.models.MusicLanguage
import com.gungun.music.models.MusicLanguages
import com.gungun.music.ui.theme.LocalGungunGlass

private data class LanguageCardStyle(
    val glyph: String,
    val startColor: Color,
    val endColor: Color,
)

private fun styleForLanguage(code: String): LanguageCardStyle = when (code.lowercase()) {
    "hi" -> LanguageCardStyle("हि", Color(0xFFD9468E), Color(0xFF9D174D))
    "bn" -> LanguageCardStyle("ব", Color(0xFF059669), Color(0xFF0F766E))
    "en" -> LanguageCardStyle("E", Color(0xFF2563EB), Color(0xFF1E3A8A))
    "ta" -> LanguageCardStyle("த", Color(0xFF0891B2), Color(0xFF155E75))
    "te" -> LanguageCardStyle("తె", Color(0xFF4F46E5), Color(0xFF5B21B6))
    "pa" -> LanguageCardStyle("ਪੰ", Color(0xFFEA580C), Color(0xFF9A3412))
    "ml" -> LanguageCardStyle("മ", Color(0xFFB45309), Color(0xFF7C2D12))
    "kn" -> LanguageCardStyle("ಕ", Color(0xFFBE123C), Color(0xFF881337))
    "mr" -> LanguageCardStyle("म", Color(0xFF0D9488), Color(0xFF115E59))
    "gu" -> LanguageCardStyle("गु", Color(0xFF9333EA), Color(0xFF6B21A8))
    "bho" -> LanguageCardStyle("भ", Color(0xFFA16207), Color(0xFF713F12))
    "as" -> LanguageCardStyle("অ", Color(0xFF15803D), Color(0xFF14532D))
    "or" -> LanguageCardStyle("ଓ", Color(0xFF65A30D), Color(0xFF3F6212))
    "ur" -> LanguageCardStyle("اُ", Color(0xFF334155), Color(0xFF1E3A8A))
    "sa" -> LanguageCardStyle("सं", Color(0xFFC2410C), Color(0xFF854D0E))
    "raj" -> LanguageCardStyle("रा", Color(0xFFE11D48), Color(0xFF991B1B))
    "bgc" -> LanguageCardStyle("ह", Color(0xFF7E22CE), Color(0xFF86198F))
    else -> LanguageCardStyle("♪", Color(0xFF475569), Color(0xFF1E293B))
}

private fun iconForGenre(id: String): Int = when (id) {
    "romance" -> R.drawable.favorite
    "pop" -> R.drawable.music_note
    "chill" -> R.drawable.cloud
    "feel_good" -> R.drawable.discover_tune
    "party" -> R.drawable.graphic_eq
    "workout" -> R.drawable.equalizer
    "devotional" -> R.drawable.spatial_audio
    "lofi" -> R.drawable.bedtime
    "sad" -> R.drawable.favorite_border
    "retro" -> R.drawable.album
    "hiphop" -> R.drawable.mic
    "folk" -> R.drawable.library_music
    else -> R.drawable.music_note
}

@Composable
fun LanguageVisualGrid(
    selectedLanguages: Set<String>,
    onToggleLanguage: (String) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 3,
    languages: List<MusicLanguage> = MusicLanguages.SUPPORTED,
) {
    val rows = remember(languages, columns) { languages.chunked(columns.coerceAtLeast(2)) }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        rows.forEach { rowItems ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                rowItems.forEach { language ->
                    LanguageGridCard(
                        language = language,
                        isSelected = language.code in selectedLanguages,
                        onClick = { onToggleLanguage(language.code) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun LanguageGridCard(
    language: MusicLanguage,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = remember(language.code) { styleForLanguage(language.code) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "langCardScale",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(180),
        label = "langCardBorder",
    )
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .aspectRatio(0.96f)
            .scale(scale)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(style.startColor, style.endColor),
                    start = Offset.Zero,
                    end = Offset(320f, 320f),
                ),
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = borderColor,
                shape = shape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Checkbox,
                onClick = onClick,
            ),
    ) {
        // Subtle acoustic rings motif keeps cards purely original and crisp at every size.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.92f, size.height * 0.28f)
            drawCircle(
                color = Color.White.copy(alpha = 0.11f),
                radius = size.minDimension * 0.52f,
                center = center,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = size.minDimension * 0.72f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }

        // Check badge top-right
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (isSelected) Color.White else Color.Black.copy(alpha = 0.22f))
                .border(
                    width = if (isSelected) 0.dp else 1.2.dp,
                    color = if (isSelected) Color.Transparent else Color.White.copy(alpha = 0.55f),
                    shape = CircleShape,
                ),
        ) {
            if (isSelected) {
                Icon(
                    painter = painterResource(R.drawable.check),
                    contentDescription = null,
                    tint = style.endColor,
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        // Prominent native script monogram
        Text(
            text = style.glyph,
            fontSize = 31.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White.copy(alpha = 0.96f),
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 11.dp, bottom = 18.dp),
        )

        // Language label bottom-left
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.34f)),
                    ),
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Text(
                text = language.name,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (language.nativeName != language.name) {
                Text(
                    text = language.nativeName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                    ),
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun GenreVisualGrid(
    selectedGenres: Set<String>,
    onToggleGenre: (String) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 2,
) {
    val rows = remember(columns) { MusicGenres.SUPPORTED.chunked(columns.coerceAtLeast(2)) }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        rows.forEach { rowItems ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                rowItems.forEach { genre ->
                    GenreDeckCard(
                        genre = genre,
                        isSelected = genre.id in selectedGenres,
                        onClick = { onToggleGenre(genre.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun GenreDeckCard(
    genre: MusicGenre,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val startColor = remember(genre.accentStart) { Color(genre.accentStart) }
    val endColor = remember(genre.accentEnd) { Color(genre.accentEnd) }
    val iconRes = remember(genre.id) { iconForGenre(genre.id) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "genreCardScale",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(180),
        label = "genreCardBorder",
    )
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .height(112.dp)
            .scale(scale)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(startColor, endColor),
                    start = Offset.Zero,
                    end = Offset(420f, 300f),
                ),
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = borderColor,
                shape = shape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Checkbox,
                onClick = onClick,
            ),
    ) {
        // Subtle ambient highlight arc
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.height * 0.65f,
                center = Offset(size.width * 0.85f, size.height * 0.92f),
            )
        }

        // Stacked tilted 3-card deck motif bottom-right
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-8).dp, y = 10.dp)
                .size(66.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(52.dp)
                    .offset(x = (-10).dp, y = (-4).dp)
                    .rotate(-16f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color.White.copy(alpha = 0.18f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(54.dp)
                    .offset(x = (-4).dp, y = (-2).dp)
                    .rotate(-7f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color.White.copy(alpha = 0.30f)),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(56.dp)
                    .rotate(6f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF120F18).copy(alpha = 0.56f))
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        // Top row: Genre label + circular checkmark badge
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(start = 12.dp, end = 10.dp, top = 10.dp),
        ) {
            Text(
                text = genre.label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp),
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White else Color.Black.copy(alpha = 0.22f))
                    .border(
                        width = if (isSelected) 0.dp else 1.2.dp,
                        color = if (isSelected) Color.Transparent else Color.White.copy(alpha = 0.55f),
                        shape = CircleShape,
                    ),
            ) {
                if (isSelected) {
                    Icon(
                        painter = painterResource(R.drawable.check),
                        contentDescription = null,
                        tint = endColor,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

private enum class PersonalizationStep {
    LANGUAGES,
    GENRES,
}

@Composable
fun PersonalizationPromptDialog(
    initialLanguages: Set<String>,
    initialGenres: Set<String>,
    promptLanguages: Boolean,
    promptGenres: Boolean,
    onDismiss: () -> Unit,
    onSave: (languages: Set<String>, genres: Set<String>) -> Unit,
    titleText: String? = null,
    directSaveInTabs: Boolean = false,
) {
    val steps = remember(promptLanguages, promptGenres) {
        buildList {
            if (promptLanguages) add(PersonalizationStep.LANGUAGES)
            if (promptGenres) add(PersonalizationStep.GENRES)
        }
    }
    if (steps.isEmpty()) return

    var stepIndex by remember { mutableIntStateOf(0) }
    var selectedLanguages by remember(initialLanguages) {
        mutableStateOf(MusicLanguages.sanitize(initialLanguages))
    }
    var selectedGenres by remember(initialGenres) {
        mutableStateOf(MusicGenres.sanitize(initialGenres))
    }

    val colorScheme = MaterialTheme.colorScheme
    val glass = LocalGungunGlass.current
    val isDarkSurface = glass.isDark || colorScheme.surface.luminance() < 0.5f
    val headerTint = colorScheme.primaryContainer.copy(alpha = if (isDarkSurface) 0.24f else 0.16f)
    val containerColor = glass.dialogSurfaceColor
    val borderBrush = glass.glassBorderBrush

    val currentStep = steps[stepIndex.coerceIn(0, steps.lastIndex)]
    val isLastStep = stepIndex >= steps.lastIndex
    val activeCount =
        if (currentStep == PersonalizationStep.LANGUAGES) selectedLanguages.size else selectedGenres.size

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = directSaveInTabs,
        ),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = containerColor,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, borderBrush),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 24.dp)
                .heightIn(max = 700.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(headerTint, containerColor),
                        ),
                    ),
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.gungun_music_symbol),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = titleText ?: stringResource(R.string.personalization_prompt_eyebrow),
                        style = if (titleText != null) {
                            MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        } else {
                            MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        color = if (titleText != null) colorScheme.onSurface else colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (directSaveInTabs) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                painter = painterResource(R.drawable.close),
                                contentDescription = stringResource(R.string.close),
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        TextButton(onClick = onDismiss) {
                            Text(
                                text = stringResource(R.string.welcome_skip),
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Segmented tab switcher when both Languages and Genres are enabled
                if (steps.size > 1) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                        ) {
                            steps.forEachIndexed { idx, step ->
                                val selected = idx == stepIndex
                                val tabLabel =
                                    if (step == PersonalizationStep.LANGUAGES) {
                                        stringResource(R.string.settings_pref_tab_languages, selectedLanguages.size)
                                    } else {
                                        stringResource(R.string.settings_pref_tab_genres, selectedGenres.size)
                                    }
                                val tabIcon =
                                    if (step == PersonalizationStep.LANGUAGES) R.drawable.language else R.drawable.music_note
                                val pillBg by animateColorAsState(
                                    targetValue = if (selected) colorScheme.primary else Color.Transparent,
                                    animationSpec = tween(180),
                                    label = "prefTabBg",
                                )
                                val pillFg by animateColorAsState(
                                    targetValue = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                    animationSpec = tween(180),
                                    label = "prefTabFg",
                                )

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(pillBg)
                                        .clickable(role = Role.Tab) { stepIndex = idx }
                                        .padding(vertical = 8.dp, horizontal = 10.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            painter = painterResource(tabIcon),
                                            contentDescription = null,
                                            tint = pillFg,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = tabLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = pillFg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(160)) },
                    label = "promptStepContent",
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                ) { step ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(
                                if (step == PersonalizationStep.LANGUAGES) {
                                    R.string.welcome_languages_title
                                } else {
                                    R.string.welcome_genres_title
                                },
                            ),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                if (step == PersonalizationStep.LANGUAGES) {
                                    R.string.welcome_languages_subtitle
                                } else {
                                    R.string.welcome_genres_subtitle
                                },
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))

                        if (step == PersonalizationStep.LANGUAGES) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                TextButton(
                                    onClick = { selectedLanguages = MusicLanguages.SUPPORTED.map { it.code }.toSet() },
                                ) {
                                    Text(stringResource(R.string.music_languages_select_all))
                                }
                                TextButton(
                                    onClick = { selectedLanguages = emptySet() },
                                    enabled = selectedLanguages.isNotEmpty(),
                                ) {
                                    Text(stringResource(R.string.music_languages_clear))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            LanguageVisualGrid(
                                selectedLanguages = selectedLanguages,
                                onToggleLanguage = { code ->
                                    selectedLanguages =
                                        if (code in selectedLanguages) selectedLanguages - code else selectedLanguages + code
                                },
                                columns = 3,
                            )
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                TextButton(
                                    onClick = { selectedGenres = MusicGenres.SUPPORTED.map { it.id }.toSet() },
                                ) {
                                    Text(stringResource(R.string.music_languages_select_all))
                                }
                                TextButton(
                                    onClick = { selectedGenres = emptySet() },
                                    enabled = selectedGenres.isNotEmpty(),
                                ) {
                                    Text(stringResource(R.string.music_languages_clear))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            GenreVisualGrid(
                                selectedGenres = selectedGenres,
                                onToggleGenre = { id ->
                                    selectedGenres =
                                        if (id in selectedGenres) selectedGenres - id else selectedGenres + id
                                },
                                columns = 2,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }

                // Footer
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colorScheme.surfaceContainerLow)
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    val footerStatus =
                        if (steps.size > 1) {
                            stringResource(
                                R.string.settings_pref_summary_counts,
                                selectedLanguages.size,
                                selectedGenres.size,
                            )
                        } else if (activeCount > 0) {
                            stringResource(R.string.personalization_selected_count, activeCount)
                        } else {
                            stringResource(R.string.personalization_pick_at_least_one)
                        }
                    Text(
                        text = footerStatus,
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    Spacer(Modifier.width(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (directSaveInTabs) {
                            TextButton(onClick = onDismiss) {
                                Text(text = stringResource(R.string.cancel))
                            }
                        } else if (stepIndex > 0) {
                            Surface(
                                onClick = { stepIndex-- },
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                            ) {
                                Text(
                                    text = stringResource(R.string.welcome_previous),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                )
                            }
                        }

                        val saveDirectly = directSaveInTabs || isLastStep
                        Surface(
                            onClick = {
                                if (saveDirectly) {
                                    onSave(selectedLanguages, selectedGenres)
                                } else {
                                    stepIndex++
                                }
                            },
                            shape = CircleShape,
                            color = colorScheme.primary,
                        ) {
                            Text(
                                text = stringResource(
                                    if (saveDirectly) R.string.save else R.string.welcome_continue,
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MultiSelectGenreDialog(
    selectedGenres: Set<String>,
    onDismiss: () -> Unit,
    onGenresSelected: (Set<String>) -> Unit,
) {
    PersonalizationPromptDialog(
        initialLanguages = emptySet(),
        initialGenres = selectedGenres,
        promptLanguages = false,
        promptGenres = true,
        onDismiss = onDismiss,
        onSave = { _, genres ->
            onGenresSelected(MusicGenres.sanitize(genres))
            onDismiss()
        },
    )
}
