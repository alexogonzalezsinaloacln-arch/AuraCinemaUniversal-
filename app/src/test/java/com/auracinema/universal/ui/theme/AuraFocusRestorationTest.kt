package com.auracinema.universal.ui.theme

import android.view.View
import android.widget.FrameLayout
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AuraFocusRestorationTest {
    @Test
    fun requestsInitialFocusOnlyWhenNothingElseOwnsFocus() {
        assertTrue(AuraFocusRestoration.shouldRequestInitialFocus(
            hasExistingFocus = false,
            hasPendingSnapshot = false
        ))
        assertFalse(AuraFocusRestoration.shouldRequestInitialFocus(
            hasExistingFocus = true,
            hasPendingSnapshot = false
        ))
        assertFalse(AuraFocusRestoration.shouldRequestInitialFocus(
            hasExistingFocus = false,
            hasPendingSnapshot = true
        ))
        assertFalse(AuraFocusRestoration.shouldRequestInitialFocus(
            hasExistingFocus = true,
            hasPendingSnapshot = true
        ))
    }

    @Test
    fun usesGridFallbackOnlyWhenFocusedAppNoLongerExists() {
        assertTrue(AuraFocusRestoration.shouldUseGridFallback(
            focusWasInAppGrid = true,
            matchingTileExists = false
        ))
        assertFalse(AuraFocusRestoration.shouldUseGridFallback(
            focusWasInAppGrid = true,
            matchingTileExists = true
        ))
        assertFalse(AuraFocusRestoration.shouldUseGridFallback(
            focusWasInAppGrid = false,
            matchingTileExists = false
        ))
    }

    @Test
    fun capturesStableTagAndRestoresMatchingViewAfterRebuild() {
        val context = RuntimeEnvironment.getApplication()
        val root = FrameLayout(context).apply { isFocusableInTouchMode = true }
        val original = View(context).apply {
            tag = "app:net.example.player"
            isFocusable = true
            isFocusableInTouchMode = true
        }
        root.addView(original)
        assertTrue(original.requestFocus())

        val snapshot = AuraFocusRestoration.capture(root)
        val rebuiltRoot = FrameLayout(context).apply { isFocusableInTouchMode = true }
        val rebuilt = View(context).apply {
            tag = "app:net.example.player"
            isFocusable = true
            isFocusableInTouchMode = true
        }
        rebuiltRoot.addView(rebuilt)

        assertNotNull(snapshot)
        assertTrue(AuraFocusRestoration.restore(rebuiltRoot, snapshot))
        assertTrue(rebuilt.hasFocus())
    }

    @Test
    fun fallsBackWhenSavedTargetNoLongerExists() {
        val context = RuntimeEnvironment.getApplication()
        val root = FrameLayout(context).apply { isFocusableInTouchMode = true }
        val fallback = View(context).apply {
            isFocusable = true
            isFocusableInTouchMode = true
        }
        root.addView(fallback)

        assertTrue(AuraFocusRestoration.restore(
            root,
            AuraFocusRestoration.Snapshot(stableTag = "removed-app"),
            listOf(fallback)
        ))
        assertTrue(fallback.hasFocus())
    }

    @Test
    fun doesNotCaptureFocusOutsideSuppliedRoot() {
        val context = RuntimeEnvironment.getApplication()
        val root = FrameLayout(context)
        val outside = View(context).apply {
            isFocusable = true
            isFocusableInTouchMode = true
        }
        assertTrue(outside.requestFocus())

        assertNull(AuraFocusRestoration.capture(root))
    }

    @Test
    fun doesNotRestoreIntoHiddenOrDisabledViews() {
        val context = RuntimeEnvironment.getApplication()
        val root = FrameLayout(context).apply { isFocusableInTouchMode = true }
        val hidden = View(context).apply {
            isFocusable = true
            isFocusableInTouchMode = true
            visibility = View.GONE
        }
        val fallback = View(context).apply {
            isFocusable = true
            isFocusableInTouchMode = true
        }
        root.addView(hidden)
        root.addView(fallback)

        assertFalse(hidden.requestFocus())
        assertTrue(AuraFocusRestoration.restore(
            root,
            AuraFocusRestoration.Snapshot(viewId = hidden.id),
            listOf(fallback)
        ))
        assertTrue(fallback.hasFocus())
    }

    @Test
    fun doesNotStealFocusWhenThereIsNoSavedSnapshot() {
        val context = RuntimeEnvironment.getApplication()
        val root = FrameLayout(context).apply { isFocusableInTouchMode = true }
        val fallback = View(context).apply {
            isFocusable = true
            isFocusableInTouchMode = true
        }
        root.addView(fallback)

        assertFalse(AuraFocusRestoration.restore(root, null, listOf(fallback)))
        assertFalse(fallback.hasFocus())
    }

    @Test
    fun doesNotUseFallbackOutsideContentRoot() {
        val context = RuntimeEnvironment.getApplication()
        val root = FrameLayout(context).apply { isFocusableInTouchMode = true }
        val outside = FrameLayout(context).apply { isFocusableInTouchMode = true }
        val fallback = View(context).apply {
            isFocusable = true
            isFocusableInTouchMode = true
        }
        outside.addView(fallback)

        assertFalse(AuraFocusRestoration.restore(
            root,
            AuraFocusRestoration.Snapshot(stableTag = "missing"),
            listOf(fallback)
        ))
        assertFalse(fallback.hasFocus())
    }
}