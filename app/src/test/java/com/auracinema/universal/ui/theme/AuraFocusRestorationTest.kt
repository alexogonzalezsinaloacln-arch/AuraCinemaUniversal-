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
    fun capturesStableTagAndRestoresMatchingViewAfterRebuild() {
        val context = RuntimeEnvironment.getApplication()
        val root = FrameLayout(context).apply { isFocusableInTouchMode = true }
        val original = View(context).apply { tag = "app:net.example.player"; isFocusable = true }
        root.addView(original)
        original.requestFocus()

        val snapshot = AuraFocusRestoration.capture(root)
        val rebuiltRoot = FrameLayout(context).apply { isFocusableInTouchMode = true }
        val rebuilt = View(context).apply { tag = "app:net.example.player"; isFocusable = true }
        rebuiltRoot.addView(rebuilt)

        assertNotNull(snapshot)
        assertTrue(AuraFocusRestoration.restore(rebuiltRoot, snapshot))
        assertTrue(rebuilt.hasFocus())
    }

    @Test
    fun fallsBackWhenSavedTargetNoLongerExists() {
        val context = RuntimeEnvironment.getApplication()
        val root = FrameLayout(context).apply { isFocusableInTouchMode = true }
        val fallback = View(context).apply { isFocusable = true }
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
        val outside = View(context).apply { isFocusable = true }
        outside.requestFocus()

        assertNull(AuraFocusRestoration.capture(root))
    }

    @Test
    fun doesNotRestoreIntoHiddenOrDisabledViews() {
        val context = RuntimeEnvironment.getApplication()
        val root = FrameLayout(context)
        val hidden = View(context).apply { isFocusable = true; visibility = View.GONE }
        val fallback = View(context).apply { isFocusable = true }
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
}
