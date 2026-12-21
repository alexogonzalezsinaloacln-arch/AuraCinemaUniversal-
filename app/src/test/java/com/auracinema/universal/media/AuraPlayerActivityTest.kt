package com.auracinema.universal.media

import android.view.View
import android.view.ViewGroup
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
        val content = activity.window.decorView.findViewById<ViewGroup>(android.R.id.content)
        val root = content.getChildAt(0)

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

    private fun findText(parent: View, value: String): TextView? {
        if (parent is TextView && parent.text == value) return parent
        if (parent !is ViewGroup) return null
        for (index in 0 until parent.childCount) {
            findText(parent.getChildAt(index), value)?.let { return it }
        }
        return null
    }

    private fun findSeekBar(parent: View): SeekBar? {
        if (parent is SeekBar) return parent
        if (parent !is ViewGroup) return null
        for (index in 0 until parent.childCount) {
            findSeekBar(parent.getChildAt(index))?.let { return it }
        }
        return null
    }

    private fun findStatus(parent: View): TextView? {
        if (parent is TextView && parent.text.toString().startsWith("Selecciona")) return parent
        if (parent !is ViewGroup) return null
        for (index in 0 until parent.childCount) {
            findStatus(parent.getChildAt(index))?.let { return it }
        }
        return null
    }
}
