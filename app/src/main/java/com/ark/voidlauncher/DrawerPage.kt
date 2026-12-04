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
internal fun AppDrawerPage(
    apps: List<AppInfo>,
    favorites: Set<String>,
    hidden: Set<String>,
    coordX: Int,
    coordY: Int,
    showCoordinateDetail: Boolean = true,
    onOpenMap: () -> Unit,
    onBack: () -> Unit,
    onReverseSwipe: (SwipeDirection) -> Unit,
    onLaunch: (packageName: String) -> Unit,
    onCustomize: (packageName: String) -> Unit,
) {
    val drawerListState = rememberLazyListState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { onOpenMap() })
            }
            .pointerInput(Unit) {
                val thresholdPx = 80.dp.toPx()
                awaitPointerEventScope {
                    var activeId: Long? = null
                    var startX = 0f
                    var startY = 0f
                    var latched = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (activeId == null && event.changes.count { it.pressed } == 1) {
                            val down = event.changes.first { it.pressed }
                            activeId = down.id.value
                            startX = down.position.x
                            startY = down.position.y
                            latched = false
                        }
                        val id = activeId
                        if (id != null) {
                            val active = event.changes.firstOrNull {
                                it.id.value == id && it.pressed
                            }
                            if (active == null) {
                                activeId = null
                                latched = false
                            } else if (!latched) {
                                val dx = active.position.x - startX
                                val dy = active.position.y - startY
                                if (kotlin.math.abs(dx) >= thresholdPx ||
                                    kotlin.math.abs(dy) >= thresholdPx
                                ) {
                                    val direction = if (kotlin.math.abs(dx) >= kotlin.math.abs(dy)) {
                                        if (dx > 0) SwipeDirection.RIGHT else SwipeDirection.LEFT
                                    } else {
                                        if (dy > 0) SwipeDirection.DOWN else SwipeDirection.UP
                                    }
                                    // Vertical reversals only at the list edges so ordinary
                                    // app-list scrolling never navigates away. Horizontal
                                    // reversals are always allowed.
                                    val allowed = when (direction) {
                                        SwipeDirection.UP -> !drawerListState.canScrollForward
                                        SwipeDirection.DOWN -> !drawerListState.canScrollBackward
                                        else -> true
                                    }
                                    if (allowed) {
                                        latched = true
                                        onReverseSwipe(direction)
                                    }
                                }
                            }
                        }
                    }
                }
            },
    ) {
        AppDrawerOverlay(
            apps = apps,
            favorites = favorites,
            hidden = hidden,
            coordX = coordX,
            coordY = coordY,
            showCoordinateDetail = showCoordinateDetail,
            listState = drawerListState,
            onBack = onBack,
            onLaunch = onLaunch,
            onCustomize = onCustomize,
        )
    }
}
