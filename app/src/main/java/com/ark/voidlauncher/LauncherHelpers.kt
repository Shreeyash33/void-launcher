package com.ark.voidlauncher

import com.ark.voidlauncher.data.db.GridItemEntity
import com.ark.voidlauncher.domain.BuiltInWidgetKind
import com.ark.voidlauncher.domain.BuiltInWidgets
import android.app.Activity.RESULT_OK
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.ark.voidlauncher.data.backup.BackupDocumentClassifier
import com.ark.voidlauncher.data.backup.BackupDocumentKind
import com.ark.voidlauncher.data.backup.BackupManager
import com.ark.voidlauncher.data.backup.BackupPayload
import com.ark.voidlauncher.data.backup.BackupValidator
import com.ark.voidlauncher.data.backup.BackedUpBackground
import com.ark.voidlauncher.data.backup.BackedUpItem
import com.ark.voidlauncher.data.backup.CustomWidgetBundleManager
import com.ark.voidlauncher.data.backup.CustomWidgetBundleValidator
import com.ark.voidlauncher.data.backup.DeviceIdentity
import com.ark.voidlauncher.data.backup.DeviceInventory
import com.ark.voidlauncher.data.backup.DeviceInventoryManager
import com.ark.voidlauncher.data.backup.DeviceScreen
import com.ark.voidlauncher.data.backup.InventoryApp
import com.ark.voidlauncher.data.backup.InventorySystemWidget
import com.ark.voidlauncher.data.background.BackgroundRepository
import com.ark.voidlauncher.data.db.AppCustomizationEntity
import com.ark.voidlauncher.data.db.VoidDatabase
import com.ark.voidlauncher.data.migration.DataStoreToRoomMigration
import com.ark.voidlauncher.data.repository.LauncherRepository
import com.ark.voidlauncher.domain.AppListAppearance
import com.ark.voidlauncher.domain.CUSTOM_WIDGET_RUNTIME_WEBVIEW
import com.ark.voidlauncher.domain.CustomPalette
import com.ark.voidlauncher.domain.CustomWidgetBundle
import com.ark.voidlauncher.domain.EdgeInfo
import com.ark.voidlauncher.domain.displayTitle
import com.ark.voidlauncher.domain.GestureAction
import com.ark.voidlauncher.domain.GestureBindings
import com.ark.voidlauncher.domain.GestureDispatch
import com.ark.voidlauncher.domain.GestureScope
import com.ark.voidlauncher.domain.GestureTarget
import com.ark.voidlauncher.domain.GestureTrigger
import com.ark.voidlauncher.domain.GridItemType
import com.ark.voidlauncher.domain.OrientationMode
import com.ark.voidlauncher.domain.PageHistory
import com.ark.voidlauncher.domain.PageInfo
import com.ark.voidlauncher.domain.PageType
import com.ark.voidlauncher.domain.SwipeDirection
import com.ark.voidlauncher.domain.WidgetReference
import com.ark.voidlauncher.domain.background.BackgroundKind
import com.ark.voidlauncher.domain.edgeForGesture
import com.ark.voidlauncher.domain.background.BackgroundResolver
import com.ark.voidlauncher.domain.background.BackgroundScope
import com.ark.voidlauncher.domain.background.PageBackground
import com.ark.voidlauncher.domain.background.decodeGradientStops
import com.ark.voidlauncher.domain.background.encodeGradientStops
import com.ark.voidlauncher.domain.placement.PlacementResolver
import com.ark.voidlauncher.domain.placement.PlacementResult
import com.ark.voidlauncher.system.accessibility.AccessibilityBridge
import com.ark.voidlauncher.system.accessibility.GlobalAction
import com.ark.voidlauncher.system.widgets.WidgetEvents
import com.ark.voidlauncher.system.widgets.WidgetHostController
import com.ark.voidlauncher.system.widgets.WidgetHostView
import com.ark.voidlauncher.ui.backup.BackupScreen
import com.ark.voidlauncher.ui.background.BackgroundEditorSheet
import com.ark.voidlauncher.ui.background.PageBackgroundRenderer
import com.ark.voidlauncher.ui.customtheme.CustomThemeEditorSheet
import com.ark.voidlauncher.ui.drawer.AppDrawerOverlay
import com.ark.voidlauncher.ui.editor.AppAppEditModal
import com.ark.voidlauncher.ui.editor.DrawerAppEditPolicy
import com.ark.voidlauncher.ui.editor.AppEditScope
import com.ark.voidlauncher.ui.editor.AppListWidgetMenuModal
import com.ark.voidlauncher.ui.editor.AppTypographyEditorSheet
import com.ark.voidlauncher.ui.overview.PageOverview
import com.ark.voidlauncher.ui.editor.EditorValidation
import com.ark.voidlauncher.ui.editor.ItemEditorSheet
import com.ark.voidlauncher.ui.editor.LinkChange
import com.ark.voidlauncher.ui.editor.PageEditorSheet
import com.ark.voidlauncher.ui.gestures.GestureSettingsSheet
import com.ark.voidlauncher.ui.grid.GridGeometry
import com.ark.voidlauncher.ui.grid.ItemResizeDialog
import com.ark.voidlauncher.ui.settings.SettingsScreen as SettingsSurface
import com.ark.voidlauncher.ui.spatial.SpatialPageCanvas
import com.ark.voidlauncher.ui.theme.GlassPanel
import com.ark.voidlauncher.ui.theme.ThemePickerSheet
import com.ark.voidlauncher.ui.theme.ThemedSystemBars
import com.ark.voidlauncher.ui.theme.VoidTheme
import com.ark.voidlauncher.ui.widgets.CustomWebViewWidget
import com.ark.voidlauncher.ui.widgets.MissingCustomWidget
import com.ark.voidlauncher.ui.widgets.UnknownWidgetReference
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID



/** True for a placed built-in APP_LIST widget, regardless of which sentinel carried it. */
internal fun GridItemEntity.isAppListWidget(): Boolean =
    widgetKind == BuiltInWidgetKind.APP_LIST ||
        BuiltInWidgets.fromReference(referenceId) == BuiltInWidgetKind.APP_LIST



/** Guard against huge base64 payloads that would bloat a backup file. */
internal const val MAX_BACKUP_IMAGE_BYTES = 2 * 1024 * 1024

/**
 * Restores P10 backgrounds after the core restore has regenerated all page ids.
 * Page-scoped records are re-linked through their coordinates, matching how
 * [BackedUpItem] survives a restore. Image bytes are re-imported into internal
 * storage under their original stable token. Returns the number of skipped rows.
 */
internal suspend fun restoreBackgrounds(
    entries: List<BackedUpBackground>,
    database: VoidDatabase,
    repository: BackgroundRepository,
): Int {
    // An empty array is an intentional "clear all backgrounds" instruction.
    var skipped = 0
    val keptTokens = HashSet<String>()
    val restored = entries.mapNotNull { entry ->
        val scope = runCatching { BackgroundScope.valueOf(entry.scope) }.getOrNull()
            ?: run { skipped++; return@mapNotNull null }
        val kind = runCatching { BackgroundKind.valueOf(entry.kind) }.getOrNull()
            ?: run { skipped++; return@mapNotNull null }
        val pageId = if (scope == BackgroundScope.PAGE) {
            val x = entry.pageCoordX ?: run { skipped++; return@mapNotNull null }
            val y = entry.pageCoordY ?: run { skipped++; return@mapNotNull null }
            database.pageDao().getByCoordOnce(x, y)?.pageId
                ?: run { skipped++; return@mapNotNull null }
        } else {
            null
        }
        PageBackground(
            scope = scope,
            pageId = pageId,
            kind = kind,
            colorHex = entry.colorHex,
            gradientStops = entry.gradientSpec?.let(::decodeGradientStops) ?: emptyList(),
            gradientAngle = entry.gradientAngle,
            imageToken = entry.imageToken,
        )
    }
    repository.importAll(restored)
    entries.forEach { entry ->
        val token = entry.imageToken ?: return@forEach
        val encoded = entry.imageBase64 ?: return@forEach
        val ok = runCatching {
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            if (bytes.size > MAX_BACKUP_IMAGE_BYTES) {
                false
            } else {
                repository.importImage(token, bytes)
                keptTokens.add(token)
                true
            }
        }.getOrDefault(false)
        if (!ok) skipped++
    }
    // Any image not carried by this backup is stale once replace-style restore completes.
    runCatching { repository.deleteUnusedImages(keptTokens) }
    return skipped
}

/** Applies the one-hop overflow rule using the directed edge table. */
internal fun resolvePlacement(
    candidate: GridItemEntity,
    page: PageInfo,
    pages: List<PageInfo>,
    edges: List<EdgeInfo>,
    items: List<GridItemEntity>,
): Pair<Long, GridItemEntity>? {
    val onPage = items.filter { it.pageId == page.pageId }
    return when (val result = PlacementResolver.resolve(candidate, onPage, page.gridCols, page.gridRows)) {
        is PlacementResult.Ok -> page.pageId to candidate
        is PlacementResult.MoveToNeighbor -> {
            val neighborId = edges.firstOrNull {
                it.fromPageId == page.pageId && it.swipeDirection == result.direction
            }?.toPageId ?: return null
            val neighborPage = pages.firstOrNull { it.pageId == neighborId } ?: return null
            val moved = candidate.copy(pageId = neighborId, col = 0)
            val neighborItems = items.filter { it.pageId == neighborId }
            if (PlacementResolver.resolve(
                    moved, neighborItems, neighborPage.gridCols, neighborPage.gridRows,
                ) is PlacementResult.Ok
            ) {
                neighborId to moved
            } else {
                null
            }
        }
        is PlacementResult.Rejected -> null
    }
}

internal suspend fun placeWidget(
    repository: LauncherRepository,
    widgetController: WidgetHostController,
    widgetId: Int,
    currentPageId: Long,
    pages: List<PageInfo>,
    edges: List<EdgeInfo>,
    items: List<GridItemEntity>,
    onError: (String) -> Unit,
) {
    val page = pages.firstOrNull { it.pageId == currentPageId }
    if (page == null) {
        onError("NO PAGE TO PLACE WIDGET")
        return
    }
    val candidate = GridItemEntity(
        pageId = page.pageId,
        itemType = GridItemType.WIDGET,
        col = 0,
        row = 0,
        colSpan = 4,
        rowSpan = 2,
        referenceId = widgetId.toString(),
        allowOverlap = true,
    )
    val placed = resolvePlacement(candidate, page, pages, edges, items)
    if (placed == null) {
        widgetController.deleteWidget(widgetId)
        onError("NO FREE CELL FOR WIDGET")
        return
    }
    repository.addWidget(
        appWidgetId = widgetId,
        pageId = placed.first,
        col = placed.second.col,
        row = placed.second.row,
        colSpan = placed.second.colSpan,
        rowSpan = placed.second.rowSpan,
    )
}