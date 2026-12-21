package com.auracinema.universal.media

import android.view.View
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AuraPlayerActivityTest {
    @Test
    fun playerSurfaceStartsInSafeEmptyStateWithRemoteControls() {
        val activity = Robolectric.buildActivity(AuraPlayerActivity::class.java).setup().get()
        val root = activity.window.decorView.findViewById<LinearLayout>(android.R.id.content)
            .getChildAt(0) as LinearLayout

        val open = findText(root, "ABRIR AUDIO")
        val play = findText(root, "REPRODUCIR")
        val seek = findSeekBar(root)

        assertNotNull(open)
        assertNotNull(play)
        assertNotNull(seek)
        assertTrue(open!!.isFocusable)
        assertFalse(play!!.isEnabled)
        assertFalse(seek!!.isEnabled)
        assertEquals("Selecciona un archivo de audio del dispositivo.", findStatus(root)?.text)
        activity.finish()
    }

    private fun findText(parent: LinearLayout, value: String): TextView? {
        for (index in 0 until parent.childCount) {
            val child = parent.getChildAt(index)
            if (child is TextView && child.text == value) return child
            if (child is LinearLayout) findText(child, value)?.let { return it }
        }
        return null
    }

    private fun findSeekBar(parent: LinearLayout): SeekBar? {
        for (index in 0 until parent.childCount) {
            val child = parent.getChildAt(index)
            if (child is SeekBar) return child
            if (child is LinearLayout) findSeekBar(child)?.let { return it }
        }
        return null
    }

    private fun findStatus(parent: LinearLayout): TextView? {
        for (index in 0 until parent.childCount) {
            val child = parent.getChildAt(index)
            if (child is TextView && child.text.toString().startsWith("Selecciona")) return child
            if (child is LinearLayout) findStatus(child)?.let { return it }
        }
        return null
    }
}
