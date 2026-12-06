package com.maciastevin.transparentkb

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** Setup screen: enable the keyboard and pick it as the active one. */
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (16 * resources.displayMetrics.density).toInt()

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)

            addView(TextView(context).apply {
                text = "Transparent Keyboard prototype\n\n" +
                    "1. Tap Enable keyboard and turn on Transparent Keyboard.\n" +
                    "2. Tap Choose keyboard and select it.\n" +
                    "3. Open any app with a text field and tap the field.\n\n" +
                    "Portrait shows the standard layout. Landscape shows the split layout.\n" +
                    "Clipboard: copy text anywhere, then open the Clipboard panel on the keyboard."
                textSize = 15f
            })

            addView(Button(context).apply {
                text = "Enable keyboard"
                setOnClickListener {
                    startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                }
            }, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

            addView(Button(context).apply {
                text = "Choose keyboard"
                setOnClickListener {
                    val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                    imm.showInputMethodPicker()
                }
            }, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        })
    }
}
