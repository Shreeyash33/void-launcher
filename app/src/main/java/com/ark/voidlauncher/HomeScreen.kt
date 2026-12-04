package com.ark.voidlauncher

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
import com.ark.voidlauncher.data.db.GridItemEntity
import com.ark.voidlauncher.data.db.VoidDatabase
import com.ark.voidlauncher.data.migration.DataStoreToRoomMigration
import com.ark.voidlauncher.data.repository.LauncherRepository
import com.ark.voidlauncher.domain.AppListAppearance
import com.ark.voidlauncher.domain.BuiltInWidgetKind
import com.ark.voidlauncher.domain.BuiltInWidgets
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

@Composable
internal fun HomeScreen(
    pages: List<PageInfo>,
    edges: List<EdgeInfo>,
    items: List<GridItemEntity>,
    currentPageId: Long,
    widgetController: WidgetHostController,
    customWidgets: CustomWidgetBundle = CustomWidgetBundle(),
    onPageChanged: (targetPageId: Long, storedDirection: SwipeDirection) -> Unit,
    reverseTarget: (currentPageId: Long, gestureDirection: SwipeDirection) -> Long? =
        { _, _ -> null },
    onHomeRequested: () -> Unit,
    onAppClick: (String) -> Unit,
    onOpenDrawerPage: () -> Unit,
    onOpenSettings: () -> Unit,
    onEditItems: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onLongPress: () -> Unit = {},
    onOpenMap: () -> Unit = {},
    showCoordinateDetail: Boolean = true,
    canvasEditing: Boolean = false,
    showEditorHint: Boolean = false,
    selectedCanvasItemId: Long? = null,
    onSelectCanvasItem: (GridItemEntity) -> Unit = {},
    onMoveCanvasItem: (GridItemEntity, Int, Int) -> Boolean = { _, _, _ -> false },
    onResizeCanvasItem: (GridItemEntity) -> Unit = {},
    onResizeCanvasGeometry: (GridGeometry) -> Boolean = { false },
    onWidgetAction: (GridItemEntity) -> Unit = {},
    labelForPackage: (String) -> String = { it.substringAfterLast('.') },
    appListAppearances: Map<Long, AppListAppearance> = emptyMap(),
    onAppListMenu: (GridItemEntity) -> Unit = {},
    onRemoveCanvasItem: (GridItemEntity) -> Unit = {},
    onRebindWidget: (GridItemEntity) -> Unit = {},
    onExitCanvasEditor: () -> Unit = {},
    floatingKind: BuiltInWidgetKind? = null,
    floatingPoint: Offset? = null,
    floatingSpanX: Int = 1,
    floatingSpanY: Int = 1,
    pageBackground: @Composable () -> Unit = {},
) {
    val page = pages.firstOrNull { it.pageId == currentPageId } ?: return
    val selectedCanvasItem = items.firstOrNull { it.itemId == selectedCanvasItemId }
    var lastItemTouch by remember { mutableStateOf(0L) }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(canvasEditing) {
        if (!canvasEditing) menuExpanded = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SpatialPageCanvas(
            pages = pages,
            edges = edges,
            items = items,
            currentPageId = currentPageId,
            onPageChanged = onPageChanged,
            reverseTarget = reverseTarget,
            onHomeRequested = onHomeRequested,
            onAppClick = onAppClick,
            onLongPress = {
                if (System.nanoTime() - lastItemTouch > 300_000_000L) onLongPress()
            },
            onWallHit = {},
            editing = canvasEditing,
            selectedItemId = selectedCanvasItemId,
            onSelectItem = onSelectCanvasItem,
            onMoveItem = onMoveCanvasItem,
            onResizeItem = onResizeCanvasGeometry,
            onWidgetAction = onWidgetAction,
            onItemTouched = { lastItemTouch = System.nanoTime() },
            onEmptyTap = onExitCanvasEditor,
            floatingKind = floatingKind,
            floatingPoint = floatingPoint,
            floatingSpanX = floatingSpanX,
            floatingSpanY = floatingSpanY,
            widgetContent = { item ->
                val builtIn = item.widgetKind ?: BuiltInWidgets.fromReference(item.referenceId)
                val customId = WidgetReference.customId(item.referenceId)
                when {
                    builtIn == BuiltInWidgetKind.CLOCK -> ClockWidgetContent()
                    builtIn == BuiltInWidgetKind.PAGE_INFO -> PageInfoWidgetContent(
                        page = page,
                        showCoordinates = showCoordinateDetail,
                    )
                    builtIn == BuiltInWidgetKind.APP_LIST -> AppListWidgetContent(
                        packages = BuiltInWidgets.decodePackages(item.appListPackages),
                        labelForPackage = labelForPackage,
                        appearance = appListAppearances[item.itemId],
                        editing = canvasEditing,
                        onLaunch = onAppClick,
                        onLongPress = {
                            lastItemTouch = System.nanoTime()
                            onSelectCanvasItem(item)
                        },
                        onItemTouched = { lastItemTouch = System.nanoTime() },
                    )
                    customId != null -> {
                        val definition = customWidgets.widgets.firstOrNull { it.id == customId }
                        when {
                            definition == null -> MissingCustomWidget(customId)
                            definition.runtime == CUSTOM_WIDGET_RUNTIME_WEBVIEW ->
                                CustomWebViewWidget(definition, Modifier.fillMaxSize())
                            else -> UnknownWidgetReference("${definition.runtime}:${definition.id}")
                        }
                    }
                    else -> {
                        val rawReference = WidgetReference.unwrap(item.referenceId)
                        val widgetId = rawReference.toIntOrNull()
                        val provider = WidgetReference.portableProvider(item.referenceId)
                        when {
                            widgetId != null -> WidgetHostView(
                                controller = widgetController,
                                appWidgetId = widgetId,
                                modifier = Modifier.fillMaxSize(),
                            )
                            provider != null && provider.contains('/') &&
                                ComponentName.unflattenFromString(provider) != null -> Text(
                                "REBIND WIDGET",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable { onRebindWidget(item) }
                                    .padding(8.dp),
                            )
                            else -> UnknownWidgetReference(rawReference)
                        }
                    }
                }
            },
            pageBackground = pageBackground,
            modifier = Modifier.fillMaxSize(),
        )

        if (canvasEditing) {
            GlassPanel(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "MAP",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable { onOpenMap() }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                        Text(
                            text = "MENU",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .clickable { menuExpanded = !menuExpanded }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    if (menuExpanded) {
                        EditorMenuItem("APPS", onOpenDrawerPage)
                        EditorMenuItem("EDIT", onEditItems)
                        EditorMenuItem("SETTINGS", onOpenSettings)
                        EditorMenuItem("WIDGETS", onOpenWidgetPicker)
                    }
                }
            }

            // The explanatory label is shown only for the first editor session;
            // later sessions keep the action buttons without the description.
            if (showEditorHint || selectedCanvasItem != null) {
                GlassPanel(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp)
                        .fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (showEditorHint) {
                            Text(
                                text = if (selectedCanvasItem == null) {
                                    "LONG-PRESS AN ITEM Ã‚Â· TAP EMPTY SPACE TO EXIT"
                                } else {
                                    "DRAG TO MOVE"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        if (selectedCanvasItem != null) {
                            if (selectedCanvasItem.isAppListWidget()) {
                                Text(
                                    text = "MENU",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clickable { onAppListMenu(selectedCanvasItem) }
                                        .padding(8.dp),
                                )
                            }
                            Text(
                                text = "RESIZE",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable { onResizeCanvasItem(selectedCanvasItem) }
                                    .padding(8.dp),
                            )
                            Text(
                                text = "REMOVE",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .clickable { onRemoveCanvasItem(selectedCanvasItem) }
                                    .padding(8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EditorMenuItem(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}