package com.ark.voidlauncher.ui.drawer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ark.voidlauncher.AppInfo
import com.ark.voidlauncher.ui.editor.BorderedButtonBorderAlpha
import com.ark.voidlauncher.ui.editor.BorderedButtonMutedBorderAlpha
import com.ark.voidlauncher.ui.editor.BorderedButtonMutedColorAlpha
import kotlinx.coroutines.launch

private val RAIL_BUCKETS = listOf("#", "0-9") + ('A'..'Z').map { it.toString() }

private fun bucketOf(label: String): String {
    val first = label.trim().firstOrNull() ?: return "#"
    return when {
        first.isDigit() -> "0-9"
        first in 'A'..'Z' || first in 'a'..'z' -> first.uppercaseChar().toString()
        else -> "#"
    }
}

/**
 * Text-first app drawer. The header is one compact row: back arrow, search field
 * and the current page coordinates. A right-edge rail jumps to the first app in
 * each `# / 0-9 / A..Z` bucket, so hundreds of apps need no long scroll.
 *
 * Hidden apps never appear; favorites sort ahead of everything else, which stays
 * alphabetical by label. The only local state is the search query.
 */
@Composable
fun AppDrawerOverlay(
    apps: List<AppInfo>,
    pinned: Set<String>,
    favorites: Set<String>,
    hidden: Set<String>,
    coordX: Int,
    coordY: Int,
    showCoordinateDetail: Boolean = true,
    onBack: () -> Unit,
    onLaunch: (packageName: String) -> Unit,
    onTogglePin: (packageName: String) -> Unit,
    onCustomize: (packageName: String) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val jumpScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    val visibleApps = remember(apps, favorites, hidden, query) {
        val term = query.trim()
        apps.asSequence()
            .distinctBy { it.packageName }
            .filterNot { it.packageName in hidden }
            .filter {
                term.isEmpty() ||
                    it.label.contains(term, ignoreCase = true) ||
                    it.packageName.contains(term, ignoreCase = true)
            }
            .sortedWith(
                compareBy<AppInfo> { it.packageName !in favorites }
                    .thenBy { it.label.lowercase() }
                    .thenBy { it.label }
                    .thenBy { it.packageName },
            )
            .toList()
    }

    val bucketStarts = remember(visibleApps) {
        val starts = HashMap<String, Int>()
        visibleApps.forEachIndexed { index, app ->
            starts.putIfAbsent(bucketOf(app.label), index)
        }
        starts
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            BackArrow(onClick = onBack)
            TextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text("SEARCH APPS", style = MaterialTheme.typography.bodySmall)
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                    disabledContainerColor = MaterialTheme.colorScheme.background,
                    focusedIndicatorColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                    unfocusedIndicatorColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .focusRequester(focusRequester),
            )
            if (showCoordinateDetail) {
                Text(
                    text = "$coordX, $coordY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    textAlign = TextAlign.End,
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = 22.dp),
            ) {
                if (visibleApps.isEmpty()) {
                    item {
                        Text(
                            text = if (query.isBlank()) "NO APPS AVAILABLE" else "NO MATCHES",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        )
                    }
                } else {
                    items(visibleApps, key = { it.packageName }) { app ->
                        DrawerRow(
                            app = app,
                            isPinned = app.packageName in pinned,
                            onLaunch = { onLaunch(app.packageName) },
                            onTogglePin = { onTogglePin(app.packageName) },
                            onCustomize = { onCustomize(app.packageName) },
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f),
                            thickness = 0.5.dp,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RAIL_BUCKETS.forEach { bucket ->
                    val available = bucket in bucketStarts
                    Text(
                        text = bucket,
                        fontSize = 9.sp,
                        color = if (available) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f)
                        },
                        modifier = Modifier
                            .clickable(enabled = available) {
                                bucketStarts[bucket]?.let { jumpScope.launch { listState.scrollToItem(it) } }
                            }
                            .padding(horizontal = 2.dp, vertical = 1.dp)
                            .semantics { contentDescription = "JUMP TO $bucket" },
                    )
                }
            }
        }
    }
}

@Composable
private fun BackArrow(onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Canvas(
        modifier = Modifier
            .size(28.dp)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "BACK" },
    ) {
        val stroke = 2.dp.toPx()
        drawLine(
            color = ink,
            start = Offset(size.width * 0.62f, size.height * 0.26f),
            end = Offset(size.width * 0.32f, size.height * 0.5f),
            strokeWidth = stroke,
        )
        drawLine(
            color = ink,
            start = Offset(size.width * 0.32f, size.height * 0.5f),
            end = Offset(size.width * 0.62f, size.height * 0.74f),
            strokeWidth = stroke,
        )
    }
}

@Composable
private fun CompactAction(
    text: String,
    color: Color,
    borderAlpha: Float,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, color.copy(alpha = borderAlpha)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        shape = RoundedCornerShape(0.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
        modifier = Modifier.heightIn(min = 28.dp),
    ) {
        Text(text = text.uppercase(), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun DrawerRow(
    app: AppInfo,
    isPinned: Boolean,
    onLaunch: () -> Unit,
    onTogglePin: () -> Unit,
    onCustomize: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onLaunch)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        CompactAction(
            text = "EDIT",
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = BorderedButtonMutedColorAlpha),
            borderAlpha = BorderedButtonMutedBorderAlpha,
            onClick = onCustomize,
        )
        CompactAction(
            text = if (isPinned) "UNPIN" else "PIN",
            color = MaterialTheme.colorScheme.primary,
            borderAlpha = BorderedButtonBorderAlpha,
            onClick = onTogglePin,
        )
    }
}
