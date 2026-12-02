package com.example.ui.explore

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.MasteryLevel
import com.example.data.db.MemorizationTrack
import com.example.data.db.NameLearningProgressEntity
import com.example.data.model.AsmaName
import com.example.data.preferences.ExploreViewMode
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAsmaColors
import com.example.ui.viewmodel.ExploreFilter
import kotlinx.coroutines.launch

@Composable
fun ExploreScreen(
    selectedTrack: MemorizationTrack,
    names: List<AsmaName>,
    searchQuery: String,
    selectedFilter: ExploreFilter,
    viewMode: ExploreViewMode,
    progressMap: Map<Int, NameLearningProgressEntity>,
    playingNameId: Int?,
    onSelectTrack: (MemorizationTrack) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelected: (ExploreFilter) -> Unit,
    onToggleViewMode: (ExploreViewMode) -> Unit,
    onNameClick: (Int) -> Unit,
    onPlayAudio: (AsmaName) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var zoomedNameId by remember { mutableStateOf<Int?>(null) }
    var isClosingZoom by remember { mutableStateOf(false) }
    val zoomAnimProgress = remember { Animatable(0f) }

    // Screen-space root bounds for computing exact TransformOrigin from the tapped tile's (x, y) center
    var rootBoundsInWindow by remember { mutableStateOf<Rect?>(null) }
    val tileBoundsById = remember { mutableStateMapOf<Int, Rect>() }
    var activeTileOriginCenter by remember { mutableStateOf<Offset?>(null) }
    var zoomedCardBoundsInRoot by remember { mutableStateOf<Rect?>(null) }

    val zoomedName = remember(zoomedNameId, names) {
        zoomedNameId?.let { id -> names.find { it.nameId == id } }
    }

    fun openTileCloseUpZoom(nameId: Int, tileRect: Rect?) {
        val resolvedRect = tileRect ?: tileBoundsById[nameId]
        activeTileOriginCenter = resolvedRect?.center
        isClosingZoom = false
        zoomedNameId = nameId
        scope.launch {
            zoomAnimProgress.snapTo(0f)
            zoomAnimProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = 420f
                )
            )
        }
    }

    fun dismissTileCloseUpZoom(onAfterDismiss: (() -> Unit)? = null) {
        if (isClosingZoom) return
        val currentId = zoomedNameId
        if (currentId != null) {
            activeTileOriginCenter = tileBoundsById[currentId]?.center ?: activeTileOriginCenter
        }
        isClosingZoom = true
        scope.launch {
            zoomAnimProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 230)
            )
            zoomedNameId = null
            isClosingZoom = false
            onAfterDismiss?.invoke()
        }
    }

    // Background blur (0.dp -> 10.dp) as close-up lens focuses on the zoomed card
    val currentZoomT = zoomAnimProgress.value.coerceIn(0f, 1f)
    val backgroundBlurRadius = (10f * currentZoomT).dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .onGloballyPositioned { coords ->
                rootBoundsInWindow = coords.boundsInRoot()
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .then(
                    if (zoomedName != null && backgroundBlurRadius > 0.1.dp) {
                        Modifier.blur(backgroundBlurRadius)
                    } else {
                        Modifier
                    }
                )
        ) {
            // Top Header: Search Bar + Compact Icon-Only 3-Way Segmented Pill (No "Explore 99 Names" heading, no extra list icon)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.explore_search_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search"
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("explore_search_input")
                    )

                    // Single Clean Icon-Only 3-Way Segmented View Switcher
                    IconOnlyThreeWayViewPill(
                        currentMode = viewMode,
                        onSelectMode = { mode ->
                            zoomedNameId = null
                            onToggleViewMode(mode)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 4-Track Round Switcher Grid (99 Allah Names | 99 Prophet Names | 114 Surahs | 36 Quran Names)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MemorizationTrack.entries.chunked(2).forEach { rowTracks ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowTracks.forEach { track ->
                                val isSelected = selectedTrack == track
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            zoomedNameId = null
                                            onSelectTrack(track)
                                        }
                                        .testTag("explore_track_tab_${track.name.lowercase()}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Text(
                                        text = track.shortTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                                    )
                                }
                            }
                            if (rowTracks.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ExploreFilter.entries) { filter ->
                    val label = if (filter == ExploreFilter.ALL) {
                        "All ${selectedTrack.totalCount}"
                    } else {
                        filter.label
                    }
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { onFilterSelected(filter) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("explore_filter_${filter.name.lowercase()}")
                    )
                }
            }

            if (names.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No matching entries found",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Try searching by number (#1–#${selectedTrack.totalCount}), Arabic, transliteration, or English meaning.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                when (viewMode) {
                    ExploreViewMode.LIST -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 8.dp,
                                bottom = 76.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(names, key = { it.nameId }) { name ->
                                NameDirectoryListCard(
                                    name = name,
                                    progress = progressMap[name.nameId],
                                    isPlaying = playingNameId == name.nameId,
                                    onClick = { onNameClick(name.nameId) },
                                    onPlayAudio = { onPlayAudio(name) }
                                )
                            }
                        }
                    }

                    ExploreViewMode.GRID -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 8.dp,
                                bottom = 76.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(names, key = { it.nameId }) { name ->
                                NameDirectoryGridCard(
                                    name = name,
                                    progress = progressMap[name.nameId],
                                    isPlaying = playingNameId == name.nameId,
                                    onClick = { onNameClick(name.nameId) },
                                    onPlayAudio = { onPlayAudio(name) }
                                )
                            }
                        }
                    }

                    ExploreViewMode.QUICK_VIEW -> {
                        QuickViewGalleryMicroGrid(
                            selectedTrack = selectedTrack,
                            names = names,
                            progressMap = progressMap,
                            selectedZoomNameId = zoomedNameId,
                            onTileBoundsUpdated = { id, rect ->
                                tileBoundsById[id] = rect
                            },
                            onTileTap = { nameId, tileRect ->
                                openTileCloseUpZoom(nameId, tileRect)
                            }
                        )
                    }
                }
            }
        }

        // Cinematic Close-Up Shared-Origin Zoom + Blur-to-Clear Lens Overlay
        if (zoomedName != null) {
            val activeName = zoomedName
            val currentIdx = names.indexOfFirst { it.nameId == activeName.nameId }
            val hasPrev = currentIdx > 0
            val hasNext = currentIdx >= 0 && currentIdx < names.size - 1

            val t = currentZoomT
            // Scale: 0.25f -> 1.0f on open; 1.0f -> 0.25f on close
            val cardScale = 0.25f + 0.75f * t
            // Blur-to-Clear Focus Pull: 16.dp -> 0.dp on open; 0.dp -> 14.dp on close
            val maxCardBlurDp = if (isClosingZoom) 14f else 16f
            val cardBlurRadius = ((1f - t).coerceIn(0f, 1f) * maxCardBlurDp).dp
            val scrimAlpha = (0.58f * t).coerceIn(0f, 0.58f)
            val cardAlpha = (0.20f + 0.80f * t).coerceIn(0f, 1f)

            // Compute TransformOrigin directly from the tapped tile's exact (x, y) center relative to the card bounds
            val transformOrigin = remember(activeTileOriginCenter, zoomedCardBoundsInRoot, rootBoundsInWindow) {
                val tileCenter = activeTileOriginCenter
                val cardBounds = zoomedCardBoundsInRoot
                val rootBounds = rootBoundsInWindow
                when {
                    tileCenter != null && cardBounds != null && cardBounds.width > 1f && cardBounds.height > 1f -> {
                        val px = ((tileCenter.x - cardBounds.left) / cardBounds.width).coerceIn(0f, 1f)
                        val py = ((tileCenter.y - cardBounds.top) / cardBounds.height).coerceIn(0f, 1f)
                        TransformOrigin(px, py)
                    }
                    tileCenter != null && rootBounds != null && rootBounds.width > 1f && rootBounds.height > 1f -> {
                        val px = ((tileCenter.x - rootBounds.left) / rootBounds.width).coerceIn(0f, 1f)
                        val py = ((tileCenter.y - rootBounds.top) / rootBounds.height).coerceIn(0f, 1f)
                        TransformOrigin(px, py)
                    }
                    else -> TransformOrigin.Center
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { dismissTileCloseUpZoom() }
                    )
                    .padding(horizontal = 22.dp, vertical = 28.dp)
                    .testTag("quick_view_lightbox_scrim"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            if (zoomedCardBoundsInRoot == null || t >= 0.95f) {
                                zoomedCardBoundsInRoot = coords.boundsInRoot()
                            }
                        }
                        .graphicsLayer {
                            this.transformOrigin = transformOrigin
                            scaleX = cardScale
                            scaleY = cardScale
                            alpha = cardAlpha
                        }
                        .then(
                            if (cardBlurRadius > 0.1.dp) {
                                Modifier.blur(cardBlurRadius)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    ZoomedGalleryNameCard(
                        selectedTrack = selectedTrack,
                        name = activeName,
                        progress = progressMap[activeName.nameId],
                        isPlaying = playingNameId == activeName.nameId,
                        hasPrev = hasPrev,
                        hasNext = hasNext,
                        onPrev = {
                            if (hasPrev) {
                                val prevId = names[currentIdx - 1].nameId
                                activeTileOriginCenter = tileBoundsById[prevId]?.center ?: activeTileOriginCenter
                                zoomedNameId = prevId
                            }
                        },
                        onNext = {
                            if (hasNext) {
                                val nextId = names[currentIdx + 1].nameId
                                activeTileOriginCenter = tileBoundsById[nextId]?.center ?: activeTileOriginCenter
                                zoomedNameId = nextId
                            }
                        },
                        onPlayAudio = { onPlayAudio(activeName) },
                        onOpenFullDetails = {
                            val targetId = activeName.nameId
                            dismissTileCloseUpZoom {
                                onNameClick(targetId)
                            }
                        },
                        onDismiss = { dismissTileCloseUpZoom() }
                    )
                }
            }
        }
    }
}

/**
 * Compact, sleek icon-only 3-way segmented pill:
 * 1. List View (`Icons.AutoMirrored.Rounded.ViewList`)
 * 2. 2-Column Grid View (`Icons.Rounded.GridView`)
 * 3. Quick View Gallery (`Icons.Rounded.Apps`)
 */
@Composable
private fun IconOnlyThreeWayViewPill(
    currentMode: ExploreViewMode,
    onSelectMode: (ExploreViewMode) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .height(54.dp)
            .testTag("explore_view_mode_toggle")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconViewModeButton(
                icon = Icons.AutoMirrored.Rounded.ViewList,
                contentDescription = "List View",
                selected = currentMode == ExploreViewMode.LIST,
                onClick = { onSelectMode(ExploreViewMode.LIST) },
                testTag = "view_mode_chip_list"
            )
            IconViewModeButton(
                icon = Icons.Rounded.GridView,
                contentDescription = "2-Column Grid View",
                selected = currentMode == ExploreViewMode.GRID,
                onClick = { onSelectMode(ExploreViewMode.GRID) },
                testTag = "view_mode_chip_grid"
            )
            IconViewModeButton(
                icon = Icons.Rounded.Apps,
                contentDescription = "Quick View Gallery",
                selected = currentMode == ExploreViewMode.QUICK_VIEW,
                onClick = { onSelectMode(ExploreViewMode.QUICK_VIEW) },
                testTag = "view_mode_chip_quick_view"
            )
        }
    }
}

@Composable
private fun IconViewModeButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Ultra-dense Gallery Micro-Grid (9x11 for 99 Names, 6x19 for 114 Surahs) designed so users can view
 * the entire collection at a glance. Tapping any tile opens the spring-zoomed lightbox card.
 */
@Composable
private fun QuickViewGalleryMicroGrid(
    selectedTrack: MemorizationTrack,
    names: List<AsmaName>,
    progressMap: Map<Int, NameLearningProgressEntity>,
    selectedZoomNameId: Int?,
    onTileBoundsUpdated: (Int, Rect) -> Unit,
    onTileTap: (Int, Rect?) -> Unit
) {
    val asmaColors = LocalAsmaColors.current
    val columns = selectedTrack.gridColumns
    val rows = remember(names, columns) { names.chunked(columns) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 58.dp)
            .testTag("explore_quick_view_grid")
    ) {
        val spacing = if (selectedTrack == MemorizationTrack.SURAH_NAMES) 3.dp else 4.dp
        val rowCount = rows.size.coerceAtLeast(1)
        val availableHeight = (maxHeight - 8.dp).coerceAtLeast(360.dp)
        val totalSpacing = spacing * (rowCount - 1)
        val minTileHeight = if (selectedTrack == MemorizationTrack.SURAH_NAMES) 28.dp else 34.dp
        val computedTileHeight = ((availableHeight - totalSpacing) / rowCount).coerceIn(minTileHeight, 54.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                rows.forEach { rowNames ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing)
                    ) {
                        rowNames.forEach { name ->
                            val progress = progressMap[name.nameId]
                            val dotColor = when (progress?.masteryLevel) {
                                MasteryLevel.MASTERED -> asmaColors.recallGreen
                                MasteryLevel.LEARNING, MasteryLevel.REVIEW_DUE -> asmaColors.recallAmber
                                else -> asmaColors.recallGreyBorder
                            }
                            val isSelected = selectedZoomNameId == name.nameId
                            var latestTileRect by remember(name.nameId) { mutableStateOf<Rect?>(null) }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(computedTileHeight)
                                    .onGloballyPositioned { coords ->
                                        val rect = coords.boundsInRoot()
                                        latestTileRect = rect
                                        onTileBoundsUpdated(name.nameId, rect)
                                    }
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onTileTap(name.nameId, latestTileRect) }
                                    .testTag("quick_view_tile_${name.nameId}"),
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 0.75.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 2.dp, vertical = 2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.TopCenter),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${name.nameId}",
                                            fontSize = 8.sp,
                                            lineHeight = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                    }

                                    Text(
                                        text = name.arabic,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = if (selectedTrack == MemorizationTrack.SURAH_NAMES) 11.sp else 12.sp,
                                        lineHeight = 13.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 1.dp)
                                    )
                                }
                            }
                        }
                        val missing = columns - rowNames.size
                        if (missing > 0) {
                            repeat(missing) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomedGalleryNameCard(
    selectedTrack: MemorizationTrack,
    name: AsmaName,
    progress: NameLearningProgressEntity?,
    isPlaying: Boolean,
    hasPrev: Boolean,
    hasNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onPlayAudio: () -> Unit,
    onOpenFullDetails: () -> Unit,
    onDismiss: () -> Unit
) {
    val asmaColors = LocalAsmaColors.current
    val masteryColor = when (progress?.masteryLevel) {
        MasteryLevel.MASTERED -> asmaColors.recallGreen
        MasteryLevel.LEARNING, MasteryLevel.REVIEW_DUE -> asmaColors.recallAmber
        else -> asmaColors.recallGreyBorder
    }
    val masteryLabel = when (progress?.masteryLevel ?: MasteryLevel.NEW) {
        MasteryLevel.MASTERED -> "Mastered"
        MasteryLevel.LEARNING -> "Learning"
        MasteryLevel.REVIEW_DUE -> "Due Review"
        MasteryLevel.NEW -> "New"
    }

    Surface(
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { }
            )
            .testTag("quick_view_zoomed_card"),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, asmaColors.goldAccent.copy(alpha = 0.7f)),
        shadowElevation = 18.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "#${name.nameId} of ${selectedTrack.totalCount}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(masteryColor)
                        )
                        Text(
                            text = masteryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("quick_view_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Quick View",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedIconButton(
                    onClick = onPrev,
                    enabled = hasPrev,
                    shape = CircleShape,
                    border = BorderStroke(
                        1.dp,
                        if (hasPrev) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("quick_view_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous"
                    )
                }

                Text(
                    text = name.arabic,
                    fontFamily = AmiriFontFamily,
                    fontSize = 44.sp,
                    lineHeight = 62.sp,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )

                OutlinedIconButton(
                    onClick = onNext,
                    enabled = hasNext,
                    shape = CircleShape,
                    border = BorderStroke(
                        1.dp,
                        if (hasNext) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("quick_view_next_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next"
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            HorizontalDivider(
                modifier = Modifier.width(68.dp),
                color = asmaColors.goldAccent.copy(alpha = 0.6f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = name.transliteration,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = name.meaning,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (name.revelationType != null && name.verseCount != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = asmaColors.goldSoftContainer
                ) {
                    Text(
                        text = "${name.revelationType} · ${name.verseCount} Ayahs",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (name.quranRef.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = name.quranRef,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onPlayAudio,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("quick_view_play_audio_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPlaying) "Playing…" else "Play Audio",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Button(
                    onClick = onOpenFullDetails,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("quick_view_full_details_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "Full Details",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NameDirectoryListCard(
    name: AsmaName,
    progress: NameLearningProgressEntity?,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onPlayAudio: () -> Unit
) {
    val asmaColors = LocalAsmaColors.current
    val masteryColor = when (progress?.masteryLevel) {
        MasteryLevel.MASTERED -> asmaColors.recallGreen
        MasteryLevel.LEARNING -> asmaColors.goldAccent
        MasteryLevel.REVIEW_DUE -> asmaColors.recallAmber
        else -> asmaColors.recallGreyBorder
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("explore_name_card_${name.nameId}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name.nameId.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = name.transliteration,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(masteryColor)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                val subtitle = when {
                    name.revelationType != null && name.verseCount != null ->
                        "${name.meaning} · ${name.revelationType} (${name.verseCount} Ayahs)"
                    name.quranRef.isNotBlank() -> {
                        val citation = name.quranRef.substringBefore(" —").trim()
                        "${name.meaning} · $citation"
                    }
                    else -> name.meaning
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = name.arabic,
                fontFamily = AmiriFontFamily,
                fontSize = 24.sp,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(
                onClick = onPlayAudio,
                modifier = Modifier.testTag("explore_audio_button_${name.nameId}")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Play pronunciation for ${name.transliteration}",
                    tint = if (isPlaying) asmaColors.goldAccent else MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun NameDirectoryGridCard(
    name: AsmaName,
    progress: NameLearningProgressEntity?,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onPlayAudio: () -> Unit
) {
    val asmaColors = LocalAsmaColors.current
    val masteryColor = when (progress?.masteryLevel) {
        MasteryLevel.MASTERED -> asmaColors.recallGreen
        MasteryLevel.LEARNING -> asmaColors.goldAccent
        MasteryLevel.REVIEW_DUE -> asmaColors.recallAmber
        else -> asmaColors.recallGreyBorder
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("explore_grid_card_${name.nameId}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "${name.nameId}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(masteryColor)
                    )
                }

                IconButton(
                    onClick = onPlayAudio,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("explore_grid_audio_${name.nameId}")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Play pronunciation for ${name.transliteration}",
                        tint = if (isPlaying) asmaColors.goldAccent else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = name.arabic,
                fontFamily = AmiriFontFamily,
                fontSize = 28.sp,
                lineHeight = 42.sp,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = name.transliteration,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = name.meaning,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )
        }
    }
}
