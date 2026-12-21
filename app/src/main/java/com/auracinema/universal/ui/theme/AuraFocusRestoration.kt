package com.auracinema.universal.ui.theme

import android.view.View
import android.view.ViewGroup

/**
 * Captures and restores focus across temporary Activity interruptions and view rebuilds.
 * Prefer stable String tags (for example, an app component key); generated view IDs are fallback.
 */
object AuraFocusRestoration {
    data class Snapshot(val stableTag: String? = null, val viewId: Int = View.NO_ID)

    fun capture(root: View): Snapshot? {
        val focused = root.findFocus() ?: return null
        if (focused !== root && !isDescendant(root, focused)) return null
        return Snapshot(
            stableTag = focused.tag as? String,
            viewId = focused.id
        )
    }

    fun restore(root: View, snapshot: Snapshot?, fallbackViews: List<View> = emptyList()): Boolean {
        val target = snapshot?.let { saved ->
            saved.stableTag?.let { findByTag(root, it) }
                ?: saved.viewId.takeIf { it != View.NO_ID }?.let(root::findViewById)
        }
        if (target != null && requestFocusIfAvailable(target)) return true
        return fallbackViews.firstOrNull(::isAvailable)?.requestFocus() == true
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

    private fun isAvailable(view: View): Boolean =
        view.isFocusable && view.isEnabled && view.visibility == View.VISIBLE
}
