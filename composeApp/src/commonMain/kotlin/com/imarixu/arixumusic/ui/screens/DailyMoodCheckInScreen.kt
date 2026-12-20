package com.imarixu.arixumusic.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imarixu.arixumusic.core.DayPeriod
import com.imarixu.arixumusic.core.currentHourOfDay
import com.imarixu.arixumusic.core.dayPeriodForHour
import com.imarixu.arixumusic.core.timeOfDayPillLabel
import com.imarixu.arixumusic.domain.model.Era
import com.imarixu.arixumusic.domain.model.Track
import com.imarixu.arixumusic.domain.mood.DailyMoodCatalog
import com.imarixu.arixumusic.domain.mood.MoodEmotion
import com.imarixu.arixumusic.domain.mood.MoodRecommendation
import com.imarixu.arixumusic.ui.components.ArixuBrandLogo
import com.imarixu.arixumusic.ui.components.ArixuIcons
import com.imarixu.arixumusic.ui.components.mood.MoodAtmosphericBackdrop
import com.imarixu.arixumusic.ui.components.mood.MoodCurvedDialSelector
import com.imarixu.arixumusic.ui.components.mood.MoodFloatingOrbsCarousel
import com.imarixu.arixumusic.ui.components.mood.MoodRecommendationSection
import com.imarixu.arixumusic.ui.components.mood.moodVisualPaletteFor
import com.imarixu.arixumusic.ui.theme.ArixuColors
import com.imarixu.arixumusic.ui.theme.LocalArixuLastDarkPreset
import com.imarixu.arixumusic.ui.theme.LocalArixuThemePreset
import com.imarixu.arixumusic.ui.theme.paletteForPreset
import kotlin.random.Random

/**
 * Capa envolvente de check-in emocional diario superpuesta de forma limpia sobre la app principal
 * sin desmontar ni interrumpir la reproducción en curso.
 */
@Composable
fun MoodCheckInOverlay(
    availableTracks: List<Track>,
    erasById: Map<String, Era>,
    isCatalogLoading: Boolean,
    currentlyPlayingTrack: Track?,
    isAudioPlaying: Boolean,
    initialMood: MoodEmotion? = null,
    onMoodConfirmed: (mood: MoodEmotion, recommendedTrackId: String?) -> Unit,
    onListenRecommendedTrack: (Track) -> Unit,
    onEnterApp: () -> Unit,
    onNotInterested: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DailyMoodCheckInScreen(
        availableTracks = availableTracks,
        erasById = erasById,
        isCatalogLoading = isCatalogLoading,
        currentlyPlayingTrack = currentlyPlayingTrack,
        isAudioPlaying = isAudioPlaying,
        initialMood = initialMood,
        onMoodConfirmed = onMoodConfirmed,
        onListenRecommendedTrack = onListenRecommendedTrack,
        onEnterApp = onEnterApp,
        onNotInterested = onNotInterested,
        modifier = modifier,
    )
}

/**
 * Pantalla diaria de estado de ánimo / check-in emocional de ArixuMusic:
 * - Estética editorial oscura inspirada en la referencia: fondo profundo, micro-trama superior,
 *   cabecera limpia, píldora automática de momento del día, titular con énfasis cursivo degradado,
 *   orbes flotantes con color propio, dial semicircular con marcas radiales y onda luminosa inferior.
 * - Al elegir una emoción muestra una frase motivadora aleatoria en español y un temazo real del catálogo.
 * - Incluye salida instantánea ("No me interesa") y preserva intacta cualquier reproducción en curso.
 */
@Composable
fun DailyMoodCheckInScreen(
    availableTracks: List<Track>,
    erasById: Map<String, Era>,
    isCatalogLoading: Boolean,
    currentlyPlayingTrack: Track? = null,
    isAudioPlaying: Boolean = false,
    initialMood: MoodEmotion? = null,
    initialShowRecommendation: Boolean = false,
    hourOverride: Int? = null,
    onMoodConfirmed: (mood: MoodEmotion, recommendedTrackId: String?) -> Unit,
    onListenRecommendedTrack: (Track) -> Unit,
    onEnterApp: () -> Unit,
    onNotInterested: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val emotions = remember { MoodEmotion.entries }
    val initialIndex = remember(initialMood) {
        initialMood?.let { emotions.indexOf(it).takeIf { idx -> idx >= 0 } } ?: 0
    }

    var focusedIndex by remember(initialIndex) { mutableIntStateOf(initialIndex) }
    var activeRecommendation by remember {
        mutableStateOf(
            if (initialShowRecommendation) {
                DailyMoodCatalog.recommendForMood(
                    mood = emotions[initialIndex],
                    availableTracks = availableTracks,
                    erasById = erasById,
                )
            } else {
                null
            },
        )
    }

    // Si el usuario eligió una emoción mientras el catálogo aún estaba cargando, rellena el temazo al instante
    LaunchedEffect(availableTracks, erasById) {
        val currentRec = activeRecommendation
        if (currentRec != null && currentRec.track == null && availableTracks.isNotEmpty()) {
            val refreshed = DailyMoodCatalog.recommendForMood(
                mood = currentRec.mood,
                availableTracks = availableTracks,
                erasById = erasById,
            )
            activeRecommendation = refreshed.copy(phrase = currentRec.phrase)
            onMoodConfirmed(refreshed.mood, refreshed.track?.id)
        }
    }

    val activePreset = LocalArixuThemePreset.current
    val lastDarkPreset = LocalArixuLastDarkPreset.current
    val darkThemePalette = remember(activePreset, lastDarkPreset) {
        paletteForPreset(activePreset.darkCounterpart(lastDarkPreset))
    }
    val brandPurple = remember(darkThemePalette) {
        if (activePreset.isDarkPreset && activePreset == com.imarixu.arixumusic.domain.settings.ThemePresetOption.CLASSIC_PURPLE) {
            darkThemePalette.accentActive
        } else {
            ArixuColors.AccentDefault
        }
    }

    val focusedMood = emotions[focusedIndex.coerceIn(0, emotions.lastIndex)]
    val moodPalette = remember(focusedMood, brandPurple) {
        moodVisualPaletteFor(mood = focusedMood, themeAccent = brandPurple)
    }

    val resolvedHour = remember(hourOverride) { hourOverride ?: currentHourOfDay() }
    val dayPeriod = remember(resolvedHour) { dayPeriodForHour(resolvedHour) }
    val dayPeriodLabel = remember(resolvedHour) { timeOfDayPillLabel(resolvedHour) }

    val highlightStart by animateColorAsState(
        targetValue = moodPalette.pillAccentStart,
        animationSpec = tween(360),
        label = "HeadlineAccentStart",
    )
    val highlightEnd by animateColorAsState(
        targetValue = moodPalette.pillAccentEnd,
        animationSpec = tween(360),
        label = "HeadlineAccentEnd",
    )

    val confirmMood: (MoodEmotion) -> Unit = remember(availableTracks, erasById, onMoodConfirmed) {
        { mood ->
            val moodIdx = emotions.indexOf(mood)
            if (moodIdx >= 0) focusedIndex = moodIdx
            val rec = DailyMoodCatalog.recommendForMood(
                mood = mood,
                availableTracks = availableTracks,
                erasById = erasById,
            )
            activeRecommendation = rec
            onMoodConfirmed(mood, rec.track?.id)
        }
    }

    val pickRandomSurprise: () -> Unit = remember(emotions, focusedIndex, activeRecommendation, availableTracks, erasById) {
        {
            if (activeRecommendation == null) {
                val otherIndices = emotions.indices.filter { it != focusedIndex }
                val nextIdx = if (otherIndices.isNotEmpty()) {
                    otherIndices[Random.nextInt(otherIndices.size)]
                } else {
                    0
                }
                focusedIndex = nextIdx
            } else {
                val current = activeRecommendation!!
                val refreshed = DailyMoodCatalog.recommendForMood(
                    mood = current.mood,
                    availableTracks = availableTracks,
                    erasById = erasById,
                    excludeTrackId = current.track?.id,
                    excludePhrase = current.phrase,
                )
                activeRecommendation = refreshed
                onMoodConfirmed(refreshed.mood, refreshed.track?.id)
            }
        }
    }

    // Bloquea toques pasantes hacia las pantallas que quedan debajo mientras preserva el audio
    val blockerInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = blockerInteraction,
                indication = null,
                onClick = {},
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        MoodAtmosphericBackdrop(
            palette = moodPalette,
            baseBackground = darkThemePalette.background,
            brandPurple = brandPurple,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Cabecera editorial limpia (simétrica como la referencia)
            MoodCheckInTopBar(
                isShowingRecommendation = activeRecommendation != null,
                onLeadingAction = {
                    if (activeRecommendation != null) {
                        activeRecommendation = null
                    } else {
                        onNotInterested()
                    }
                },
                onSurpriseAction = pickRandomSurprise,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Píldora automática de momento del día ("Buenos días" / "Buenas tardes" / "Buenas noches")
            TimeOfDayEditorialPill(
                label = dayPeriodLabel,
                dayPeriod = dayPeriod,
                accentStart = highlightStart,
                accentEnd = brandPurple,
            )

            // Aviso discreto si ya había música sonando al abrir la app (confirma 0 cortes de audio)
            if (currentlyPlayingTrack != null) {
                Spacer(modifier = Modifier.height(8.dp))
                ActiveAudioPreservedBadge(
                    trackTitle = currentlyPlayingTrack.title,
                    isPlaying = isAudioPlaying,
                    accent = moodPalette.primary,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Jerarquía tipográfica editorial con palabra acentuada en cursiva degradada
            val headlineText = remember(highlightStart, highlightEnd, activeRecommendation != null) {
                buildAnnotatedString {
                    if (activeRecommendation == null) {
                        append("¿Cómo te ")
                        withStyle(
                            SpanStyle(
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.SemiBold,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(highlightStart, highlightEnd),
                                ),
                            ),
                        ) {
                            append("sientes")
                        }
                        append("\nhoy, Arixulito?")
                    } else {
                        append("Tu banda ")
                        withStyle(
                            SpanStyle(
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.SemiBold,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(highlightStart, highlightEnd),
                                ),
                            ),
                        ) {
                            append("sonora")
                        }
                        append("\nde hoy")
                    }
                }
            }

            Text(
                text = headlineText,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 31.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (activeRecommendation == null) {
                    "Cuéntame tu vibra y te elijo un temazo del catálogo de ArixuMusic"
                } else {
                    "Una frase para el día y un temazo real de la comunidad de ImArixu"
                },
                style = MaterialTheme.typography.bodyMedium.copy(
                    lineHeight = 20.sp,
                ),
                color = Color.White.copy(alpha = 0.68f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 4. Transición fluida entre selector de orbes flotantes + dial curvo y tarjeta de recomendación
            AnimatedContent(
                targetState = activeRecommendation,
                transitionSpec = {
                    (fadeIn(tween(280, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it / 12 }) togetherWith
                        (fadeOut(tween(200)) + slideOutVertically(tween(220)) { -it / 16 })
                },
                label = "MoodPickerOrRecommendation",
                modifier = Modifier.fillMaxWidth(),
            ) { currentRecommendation ->
                if (currentRecommendation == null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MoodFloatingOrbsCarousel(
                            emotions = emotions,
                            selectedIndex = focusedIndex,
                            onFocusIndex = { idx -> focusedIndex = idx },
                            onConfirmMood = confirmMood,
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        MoodCurvedDialSelector(
                            selectedIndex = focusedIndex,
                            totalCount = emotions.size,
                            selectedMood = focusedMood,
                            palette = moodPalette,
                            brandPurple = brandPurple,
                            onSelectIndex = { idx -> focusedIndex = idx },
                            onConfirmSelectedMood = { confirmMood(focusedMood) },
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Salida rápida y limpia: "No me interesa"
                        NotInterestedExitButton(
                            onClick = onNotInterested,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MoodRecommendationSection(
                            emotions = emotions,
                            recommendation = currentRecommendation,
                            palette = moodPalette,
                            brandPurple = brandPurple,
                            isCatalogLoading = isCatalogLoading,
                            isRecommendedTrackPlaying = currentlyPlayingTrack?.id != null &&
                                currentlyPlayingTrack.id == currentRecommendation.track?.id &&
                                isAudioPlaying,
                            onSwitchMood = confirmMood,
                            onPlayRecommendedTrack = { track ->
                                onListenRecommendedTrack(track)
                            },
                            onRequestAnotherRecommendation = {
                                val next = DailyMoodCatalog.recommendForMood(
                                    mood = currentRecommendation.mood,
                                    availableTracks = availableTracks,
                                    erasById = erasById,
                                    excludeTrackId = currentRecommendation.track?.id,
                                    excludePhrase = currentRecommendation.phrase,
                                )
                                activeRecommendation = next
                                onMoodConfirmed(next.mood, next.track?.id)
                            },
                            onEnterApp = onEnterApp,
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        NotInterestedExitButton(
                            label = "No me interesa hoy",
                            onClick = onNotInterested,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MoodCheckInTopBar(
    isShowingRecommendation: Boolean,
    onLeadingAction: () -> Unit,
    onSurpriseAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassSquareIconButton(
            icon = if (isShowingRecommendation) ArixuIcons.ArrowBack else ArixuIcons.Close,
            contentDescription = if (isShowingRecommendation) {
                "Volver a elegir emoción"
            } else {
                "Cerrar check-in diario"
            },
            onClick = onLeadingAction,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ArixuBrandLogo(
                size = 22.dp,
                cornerRadius = 6.dp,
                accentBorder = true,
                contentDescription = "ArixuMusic",
            )
            Text(
                text = "ArixuMusic · Mood",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.1.sp,
                ),
                color = Color.White,
            )
        }

        GlassSquareIconButton(
            icon = ArixuIcons.Sparkles,
            contentDescription = if (isShowingRecommendation) {
                "Otra frase y canción aleatoria"
            } else {
                "Sorpréndeme con un estado de ánimo"
            },
            onClick = onSurpriseAction,
        )
    }
}

@Composable
private fun GlassSquareIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = Modifier
            .size(44.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun TimeOfDayEditorialPill(
    label: String,
    dayPeriod: DayPeriod,
    accentStart: Color,
    accentEnd: Color,
) {
    val shape = RoundedCornerShape(999.dp)
    val icon = when (dayPeriod) {
        DayPeriod.MORNING, DayPeriod.AFTERNOON -> ArixuIcons.Sun
        DayPeriod.NIGHT -> ArixuIcons.Moon
    }

    val borderBrush = remember(accentStart, accentEnd) {
        Brush.horizontalGradient(
            colors = listOf(
                accentStart.copy(alpha = 0.90f),
                accentEnd.copy(alpha = 0.85f),
            ),
        )
    }
    val fillBrush = remember(accentStart, accentEnd) {
        Brush.horizontalGradient(
            colors = listOf(
                accentStart.copy(alpha = 0.36f),
                Color(0xFF191326).copy(alpha = 0.80f),
                accentEnd.copy(alpha = 0.36f),
            ),
        )
    }

    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.1.dp, borderBrush),
    ) {
        Row(
            modifier = Modifier
                .background(brush = fillBrush)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.94f),
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp,
                ),
                color = Color.White,
            )
        }
    }
}

@Composable
private fun ActiveAudioPreservedBadge(
    trackTitle: String,
    isPlaying: Boolean,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isPlaying) accent else Color.White.copy(alpha = 0.45f)),
            )
            Text(
                text = if (isPlaying) "Sonando sin cortes · $trackTitle" else "En pausa · $trackTitle",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NotInterestedExitButton(
    onClick: () -> Unit,
    label: String = "No me interesa",
) {
    val shape = RoundedCornerShape(999.dp)
    Surface(
        modifier = Modifier
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = Color.White.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.2.sp,
                ),
                color = Color.White.copy(alpha = 0.84f),
            )
        }
    }
}
