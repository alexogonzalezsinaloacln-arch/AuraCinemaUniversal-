package com.auracinema.universal.ui.theme

import android.view.View
import android.view.ViewGroup

/**
 * Captures and restores focus across temporary Activity interruptions and view rebuilds.
 * Stable String tags are preferred; view IDs are a fallback for controls without stable keys.
 */
object AuraFocusRestoration {
    data class Snapshot(val stableTag: String? = null, val viewId: Int = View.NO_ID)

    /** Initial focus is assigned only on a genuinely unfocused first render. */
    fun shouldRequestInitialFocus(hasExistingFocus: Boolean, hasPendingSnapshot: Boolean): Boolean =
        !hasExistingFocus && !hasPendingSnapshot

    /** A removed focused app must hand focus to a visible replacement or search. */
    fun shouldUseGridFallback(focusWasInAppGrid: Boolean, matchingTileExists: Boolean): Boolean =
        focusWasInAppGrid && !matchingTileExists

    fun capture(root: View): Snapshot? {
        val focused = root.findFocus() ?: return null
        if (focused !== root && !isDescendant(root, focused)) return null
        return Snapshot(
            stableTag = focused.tag as? String,
            viewId = focused.id
        )
    }

    /**
     * Restores only when a real snapshot exists. Fallbacks are considered only after a saved
     * target can no longer be resolved, and must still belong to the supplied content root.
     */
    fun restore(root: View, snapshot: Snapshot?, fallbackViews: List<View> = emptyList()): Boolean {
        snapshot ?: return false

        val target = snapshot.stableTag?.let { findByTag(root, it) }
            ?: snapshot.viewId.takeIf { it != View.NO_ID }?.let(root::findViewById)

        if (target != null && requestFocusIfAvailable(target)) return true

        for (fallback in fallbackViews) {
            if (isDescendant(root, fallback) && requestFocusIfAvailable(fallback)) return true
        }
        return false
    }

    private fun findByTag(view: View, tag: String): View? {
        if (view.tag == tag) return view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                findByTag(view.getChildAt(index), tag)?.let { return it }
            }
        }
        return null
    }

    private fun isDescendant(root: View, candidate: View): Boolean {
        var current: android.view.ViewParent? = candidate.parent
        while (current != null) {
            if (current === root) return true
            current = (current as? View)?.parent
        }
        return false
    }

    private fun requestFocusIfAvailable(view: View): Boolean =
        isAvailable(view) && view.requestFocus()

    private fun isAvailable(view: View): Boolean {
        if (!view.isFocusable || !view.isEnabled) return false

        // isShown also requires window attachment, which is unavailable in detached view-tree
        // tests. Check the complete ancestor visibility chain instead; requestFocus() itself
        // remains responsible for the platform/window-level focus decision.
        var current: android.view.View? = view
        while (current != null) {
            if (current.visibility != View.VISIBLE) return false
            current = current.parent as? View
        }
        return true
    }
}