package com.maciastevin.transparentkb

import android.content.ClipboardManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Rect
import android.graphics.Region
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Prototype transparent keyboard.
 *
 * - Standard layout in portrait, split layout (transparent gap) in landscape.
 * - Clipboard panel with the last items copied on this device.
 * - Does not resize the app: the keyboard reports its full height as the
 *   "visible top inset" and only its key areas as touchable, so the app
 *   behind keeps its size and transparent areas pass touches through.
 *
 * Unverified until tested on a device. See README.md.
 */
class TransparentIme : InputMethodService() {

    private val clipHistory = ArrayList<String>()
    private val letterKeys = ArrayList<Pair<TextView, Char>>()
    private var shifted = false

    private lateinit var clipboard: ClipboardManager
    private lateinit var root: LinearLayout
    private lateinit var toolbar: LinearLayout
    private lateinit var keysArea: LinearLayout
    private lateinit var clipPanel: LinearLayout
    private lateinit var clipList: LinearLayout

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener { recordClip() }

    override fun onCreate() {
        super.onCreate()
        clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.addPrimaryClipChangedListener(clipListener)
        recordClip()
    }

    override fun onDestroy() {
        clipboard.removePrimaryClipChangedListener(clipListener)
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        // Transparent IME window, so the app shows through.
        window?.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(6), dp(6), dp(6), dp(8))
        }
        toolbar = buildToolbar()
        clipPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        clipList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        clipPanel.addView(clipList)
        keysArea = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        root.addView(toolbar)
        root.addView(clipPanel)
        root.addView(keysArea)
        buildKeys()
        return root
    }

    // Android goes full screen by default in landscape on small screens, which
    // ignores the no-resize settings below. Always stay docked.
    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (::keysArea.isInitialized) buildKeys()
    }

    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        // Full height as visible top inset: the app is not pushed up.
        val height = if (::root.isInitialized && root.height > 0) root.height else dp(KEYBOARD_HEIGHT_DP)
        outInsets.contentTopInsets = height
        outInsets.visibleTopInsets = height

        // Only the toolbar, clipboard panel and key areas take touches.
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
        val region = Region()
        if (::root.isInitialized) {
            for (v in listOf(toolbar, clipPanel, keysArea)) {
                if (v.visibility != View.VISIBLE) continue
                val r = Rect()
                v.getHitRect(r)
                region.op(r, Region.Op.UNION)
            }
        }
        outInsets.touchableRegion.set(region)
    }

    // ---- Layout -----------------------------------------------------------

    private fun buildToolbar(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(pill("Clipboard", 1f) { toggleClipboard() })
        addView(pill("Hide", 1f) { requestHideSelf(0) })
    }

    private fun buildKeys() {
        keysArea.removeAllViews()
        letterKeys.clear()
        val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (landscape) buildSplit() else buildStandard()
    }

    private fun buildStandard() {
        val rows = listOf("qwertyuiop", "asdfghjkl")
        for (row in rows) keysArea.addView(letterRow(row.toList()))

        keysArea.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(pill("Shift", 1.5f) { toggleShift() })
            for (c in "zxcvbnm") addView(letterKey(c, 1f))
            addView(pill("Del", 1.5f) { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) })
        })

        keysArea.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(pill(",", 1f) { commit(",") })
            addView(pill("space", 5f) { commit(" ") })
            addView(pill(".", 1f) { commit(".") })
            addView(pill("Enter", 2f) { sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER) })
        })
    }

    private fun buildSplit() {
        // Left and right halves with a transparent gap between them.
        val leftRows = listOf("qwert", "asdfg", "zxcv")
        val rightRows = listOf("yuiop", "hjkl", "bnm")

        for (i in 0 until 3) {
            keysArea.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(halfRow(leftRows[i], left = true, extra = if (i == 2) "shift" else null))
                addView(View(this@TransparentIme).apply { layoutParams = LinearLayout.LayoutParams(dp(GAP_DP), 1) })
                addView(halfRow(rightRows[i], left = false, extra = when (i) {
                    1 -> "del"
                    2 -> "enter"
                    else -> null
                }))
            })
        }

        keysArea.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(pill("space", 1f) { commit(" ") })
            addView(View(this@TransparentIme).apply { layoutParams = LinearLayout.LayoutParams(dp(GAP_DP), 1) })
            addView(pill("space", 1f) { commit(" ") })
        })
    }

    private fun halfRow(letters: String, left: Boolean, extra: String?): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            if (left && extra == "shift") addView(pill("Shift", 1f) { toggleShift() })
            for (c in letters) addView(letterKey(c, 1f))
            when (extra) {
                "del" -> addView(pill("Del", 1.3f) { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) })
                "enter" -> addView(pill("Enter", 1.3f) { sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER) })
            }
        }

    private fun letterRow(letters: List<Char>): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        for (c in letters) addView(letterKey(c, 1f))
    }

    // ---- Keys -------------------------------------------------------------

    private fun letterKey(c: Char, weight: Float): TextView {
        val label = if (shifted) c.uppercaseChar().toString() else c.toString()
        val key = pill(label, weight) {
            commit(if (shifted) c.uppercaseChar().toString() else c.toString())
            if (shifted) toggleShift()
        }
        letterKeys.add(key to c)
        return key
    }

    private fun pill(label: String, weight: Float, onTap: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            textSize = 16f
            setTextColor(Color.parseColor("#1D1D1F"))
            background = GradientDrawable().apply {
                cornerRadius = dp(6).toFloat()
                setColor(Color.argb(150, 255, 255, 255))
                setStroke(dp(1), Color.argb(40, 0, 0, 0))
            }
            layoutParams = LinearLayout.LayoutParams(0, dp(KEY_HEIGHT_DP), weight).apply {
                setMargins(dp(2), dp(3), dp(2), dp(3))
            }
            setOnClickListener { onTap() }
        }

    private fun commit(text: String) {
        currentInputConnection?.commitText(text, 1)
    }

    private fun toggleShift() {
        shifted = !shifted
        for ((view, c) in letterKeys) {
            view.text = if (shifted) c.uppercaseChar().toString() else c.toString()
        }
    }

    // ---- Clipboard --------------------------------------------------------

    private fun toggleClipboard() {
        if (clipPanel.visibility == View.VISIBLE) {
            clipPanel.visibility = View.GONE
            return
        }
        refreshClipList()
        clipPanel.visibility = View.VISIBLE
    }

    private fun recordClip() {
        val text = clipboard.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString() ?: return
        if (text.isBlank()) return
        clipHistory.remove(text)
        clipHistory.add(0, text)
        while (clipHistory.size > MAX_CLIPS) clipHistory.removeAt(clipHistory.lastIndex)
        if (::clipList.isInitialized && clipPanel.visibility == View.VISIBLE) refreshClipList()
    }

    private fun refreshClipList() {
        clipList.removeAllViews()
        if (clipHistory.isEmpty()) {
            clipList.addView(TextView(this).apply { text = "Nothing copied yet"; textSize = 13f })
            return
        }
        for (item in clipHistory) {
            clipList.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(TextView(this@TransparentIme).apply {
                    text = item
                    maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    textSize = 14f
                    setTextColor(Color.parseColor("#1D1D1F"))
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                })
                addView(pill("Paste", 0f) { commit(item) }.apply {
                    layoutParams = LinearLayout.LayoutParams(dp(72), dp(36)).apply { setMargins(dp(4), 0, 0, 0) }
                })
            })
        }
    }

    // ---- Helpers ----------------------------------------------------------

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    companion object {
        private const val KEYBOARD_HEIGHT_DP = 260
        private const val KEY_HEIGHT_DP = 42
        private const val GAP_DP = 72
        private const val MAX_CLIPS = 10
    }
}
