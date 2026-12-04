package com.ark.voidlauncher

import com.ark.voidlauncher.data.db.GridItemEntity
import com.ark.voidlauncher.domain.BuiltInWidgetKind
import com.ark.voidlauncher.domain.BuiltInWidgets

/** True for a placed built-in APP_LIST widget, regardless of which sentinel carried it. */
internal fun GridItemEntity.isAppListWidget(): Boolean =
    widgetKind == BuiltInWidgetKind.APP_LIST ||
        BuiltInWidgets.fromReference(referenceId) == BuiltInWidgetKind.APP_LIST
