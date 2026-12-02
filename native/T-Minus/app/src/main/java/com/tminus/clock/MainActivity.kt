package com.tminus.clock

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private var digits = ""
    private lateinit var time: TextView
    private lateinit var floatButton: Button
    private val presetButtons = mutableListOf<Pair<Button, String>>()
    private val prefs by lazy { getSharedPreferences("tminus", MODE_PRIVATE) }
    private val orbitron by lazy { resources.getFont(R.font.orbitron) }
    private val fg by lazy { getColor(R.color.foreground) }
    private val dim by lazy { getColor(R.color.dim) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        digits = savedInstanceState?.getString("digits") ?: prefs.getString("digits", "").orEmpty()
        val width = minOf(resources.displayMetrics.widthPixels, dp(440))
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(getColor(R.color.background))
        }
        val scroll = ScrollView(this).apply { isFillViewport = true; isVerticalScrollBarEnabled = false }
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(12), dp(20), dp(20)) }
        container.addView(layout, LinearLayout.LayoutParams(width, -2))
        scroll.addView(container)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.setOnApplyWindowInsetsListener { v, i -> v.setPadding(i.systemWindowInsetLeft, i.systemWindowInsetTop, i.systemWindowInsetRight, i.systemWindowInsetBottom); i }

        // Header: wordmark left, help right
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(TextView(this).apply {
            text = "T-MINUS"; typeface = orbitron; textSize = 15f; letterSpacing = 0.32f; setTextColor(fg)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(Button(this).apply {
            text = "?"; textSize = 17f; typeface = orbitron; style(this, outlined = true, radius = 24)
            contentDescription = "Timer help"
            setOnClickListener { showHelp() }
        }, LinearLayout.LayoutParams(dp(40), dp(40)))
        layout.addView(header, LinearLayout.LayoutParams(-1, dp(48)))
        layout.addView(hairline(), LinearLayout.LayoutParams(-1, dp(1)).apply { bottomMargin = dp(18) })

        layout.addView(caption("COUNTDOWN"), LinearLayout.LayoutParams(-1, -2))
        time = TextView(this).apply {
            typeface = orbitron; setTextColor(fg); gravity = Gravity.CENTER; setSingleLine(); includeFontPadding = false
            setAutoSizeTextTypeUniformWithConfiguration(22, 46, 1, TypedValue.COMPLEX_UNIT_SP)
            contentDescription = "Countdown duration"
        }
        layout.addView(time, LinearLayout.LayoutParams(-1, dp(60)).apply { topMargin = dp(6) })
        val units = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(30), 0, 0, 0) }
        for (u in listOf("HRS", "MIN", "SEC")) units.addView(caption(u), LinearLayout.LayoutParams(0, -2, 1f))
        layout.addView(units, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(18) })

        fun row(gap: Int = 6) = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layout.addView(this, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(gap) }) }
        fun key(parent: LinearLayout, label: String, size: Float, height: Int, font: Typeface = orbitron, click: () -> Unit): Button {
            val b = Button(this).apply {
                text = label; textSize = size; typeface = font; style(this)
                setOnClickListener { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); click(); update() }
            }
            parent.addView(b, LinearLayout.LayoutParams(0, height, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
            return b
        }
        val presets = row(12)
        for (m in listOf(1, 5, 10, 15)) {
            val value = "${m}00"
            presetButtons += key(presets, "${m}M", 13f, dp(40)) { digits = value }.also { it.letterSpacing = 0.15f; style(it, outlined = true, radius = 20) } to value
        }
        val side = ((width - dp(40)) / 3 - dp(6)).coerceAtMost(dp(72))
        for (values in listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("00", "0", "⌫"))) {
            val r = row()
            for (v in values) {
                val b = key(r, v, if (v == "⌫") 24f else 28f, side, if (v == "⌫") Typeface.DEFAULT else orbitron) {
                    digits = if (v == "⌫") digits.dropLast(1) else (digits + v).trimStart('0').takeLast(6)
                }
                if (v == "⌫") {
                    b.contentDescription = "Delete last digit"
                    b.setOnLongClickListener { digits = ""; update(); true }
                }
            }
        }
        floatButton = Button(this).apply {
            text = "FLOAT"; textSize = 18f; typeface = orbitron; letterSpacing = 0.3f
            background = surface(R.color.foreground, outlined = false, radius = 6)
            backgroundTintList = null; stateListAnimator = null; isAllCaps = false
            setTextColor(ColorStateList(arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()), intArrayOf(getColor(R.color.disabled), getColor(R.color.background))))
            setOnClickListener { openFloat() }
        }
        // The primary action is outside the scroll area, including on short screens.
        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(23), dp(10), dp(23), dp(12))
        }
        footer.addView(floatButton, LinearLayout.LayoutParams(-1, dp(56)))
        root.addView(footer, LinearLayout.LayoutParams(width, -2))

        layout.addView(caption("FLOATING CLOCK"), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12); bottomMargin = dp(8) })
        val controls = row()
        key(controls, "START / PAUSE", 11f, dp(44)) { command(FloatingTimerService.TOGGLE) }.apply { letterSpacing = 0.1f; contentDescription = "Start or pause floating clock"; style(this, outlined = true) }
        key(controls, "RESET", 11f, dp(44)) { command(FloatingTimerService.RESET) }.apply { letterSpacing = 0.1f; contentDescription = "Reset floating clock"; style(this, outlined = true) }
        key(controls, "CLOSE", 11f, dp(44)) { command(FloatingTimerService.STOP) }.apply { letterSpacing = 0.1f; contentDescription = "Close floating clock"; style(this, outlined = true) }

        setContentView(root); update()
        if (!prefs.getBoolean("helpSeen", false)) { prefs.edit().putBoolean("helpSeen", true).apply(); showHelp() }
    }

    private fun showHelp() {
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("How it works")
            .setMessage("Single tap to start and stop.\n\nDouble tap to reset the timer.\n\nDrag the floating clock to move it. Press and hold to close it.")
            .setPositiveButton("Got it", null).show()
    }

    private fun caption(t: String) = TextView(this).apply {
        text = t; textSize = 10f; letterSpacing = 0.3f; setTextColor(dim); gravity = Gravity.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private fun hairline() = View(this).apply { setBackgroundColor(getColor(R.color.hairline)) }

    private fun surface(fill: Int, outlined: Boolean, radius: Int): RippleDrawable {
        val shape = GradientDrawable().apply {
            cornerRadius = dp(radius).toFloat()
            setColor(getColor(fill))
            if (outlined) setStroke(dp(1), getColor(R.color.hairline))
        }
        return RippleDrawable(ColorStateList.valueOf(getColor(R.color.pressed)), shape, null)
    }
    private fun style(button: Button, outlined: Boolean = false, radius: Int = 6) {
        button.background = surface(if (outlined) R.color.background else R.color.key, outlined, radius)
        button.backgroundTintList = null; button.stateListAnimator = null; button.isAllCaps = false
        button.setTextColor(ColorStateList(arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()), intArrayOf(getColor(R.color.disabled), fg)))
        button.minimumWidth = 0; button.minWidth = 0; button.minimumHeight = 0; button.minHeight = 0
        button.setPadding(0, 0, 0, 0)
    }

    private fun update() {
        val p = digits.padStart(6, '0')
        val s = SpannableStringBuilder("T−  ${p.take(2)}:${p.substring(2, 4)}:${p.takeLast(2)}")
        s.setSpan(ForegroundColorSpan(dim), 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        s.setSpan(RelativeSizeSpan(0.6f), 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        // Digits not yet entered stay dim, like an empty readout.
        val typed = digits.length.coerceAtMost(6)
        var seen = 0
        for (i in s.length - 1 downTo 4) {
            if (s[i] == ':') continue
            if (seen >= typed) s.setSpan(ForegroundColorSpan(dim), i, i + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            seen++
        }
        time.text = s
        floatButton.isEnabled = digitsToMs(digits) > 0
        floatButton.alpha = if (floatButton.isEnabled) 1f else 0.35f
        val current = digits.padStart(3, '0')
        for ((b, v) in presetButtons) style(b, outlined = current != v, radius = 20)
        prefs.edit().putString("digits", digits).apply()
    }

    private fun openFloat() {
        if (!Settings.canDrawOverlays(this)) {
            AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Display over other apps")
                .setMessage("Allow T-Minus to display over other apps, then return here and tap Float.")
                .setPositiveButton("Open settings") { _, _ ->
                    try { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
                    catch (_: Exception) { Toast.makeText(this, "Open Android Settings → Special app access → Display over other apps.", Toast.LENGTH_LONG).show() }
                }.setNegativeButton("Cancel", null).show()
            return
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1); return
        }
        launchFloat()
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1 && Settings.canDrawOverlays(this)) launchFloat()
    }
    private fun launchFloat() {
        if (digitsToMs(digits) <= 0 || !Settings.canDrawOverlays(this)) return
        try { startForegroundService(Intent(this, FloatingTimerService::class.java).setAction(FloatingTimerService.SHOW).putExtra("duration", digitsToMs(digits))) }
        catch (_: Exception) { Toast.makeText(this, "Cannot open the floating clock. Check overlay access and try again.", Toast.LENGTH_LONG).show() }
    }
    private fun command(action: String) {
        if (FloatingTimerService.active) startService(Intent(this, FloatingTimerService::class.java).setAction(action))
        else Toast.makeText(this, "Tap Float to open the clock first.", Toast.LENGTH_SHORT).show()
    }
    override fun onSaveInstanceState(outState: Bundle) { outState.putString("digits", digits); super.onSaveInstanceState(outState) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
