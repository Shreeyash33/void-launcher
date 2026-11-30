package com.ark.voidlauncher.ui.editor

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerAppEditPolicyTest {
    @Test
    fun globalScopeClearsDrawerNickname() {
        assertTrue(DrawerAppEditPolicy.shouldClearDrawerNickname(AppEditScope.GLOBAL))
        assertFalse(DrawerAppEditPolicy.shouldClearDrawerNickname(AppEditScope.DRAWER_ONLY))
    }

    @Test
    fun drawerOnlyScopeClearsGlobalNicknameOnlyWhenPresent() {
        assertTrue(
            DrawerAppEditPolicy.shouldClearGlobalNickname(AppEditScope.DRAWER_ONLY, "Mail"),
        )
        assertFalse(
            DrawerAppEditPolicy.shouldClearGlobalNickname(AppEditScope.DRAWER_ONLY, null),
        )
        assertFalse(
            DrawerAppEditPolicy.shouldClearGlobalNickname(AppEditScope.GLOBAL, "Mail"),
        )
    }
}