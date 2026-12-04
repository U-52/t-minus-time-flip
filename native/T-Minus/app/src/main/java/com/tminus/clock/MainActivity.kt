package com.tminus.clock

import android.Manifest
import android.animation.ValueAnimator
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.Canvas
import android.graphics.Paint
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
import android.view.animation.LinearInterpolator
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
    private var launchAnimator: ValueAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        digits = savedInstanceState?.getString("digits") ?: prefs.getString("digits", "").orEmpty()
        val width = minOf(resources.displayMetrics.widthPixels, dp(440))
        val root = FrameLayout(this).apply { setBackgroundColor(getColor(R.color.background)) }
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(4), dp(20), dp(8)) }
        container.addView(layout, LinearLayout.LayoutParams(width, -1))
        root.addView(container, FrameLayout.LayoutParams(-1, -1))
        root.setOnApplyWindowInsetsListener { v, i -> v.setPadding(i.systemWindowInsetLeft, i.systemWindowInsetTop, i.systemWindowInsetRight, i.systemWindowInsetBottom); i }

        // The reference layout leads with the readout; help stays compact in the top-right corner.
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(TextView(this).apply {
            text = "T-MINUS"; typeface = orbitron; textSize = 15f; letterSpacing = 0.45f; setTextColor(fg)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(TextView(this).apply {
            text = "● STANDBY"; textSize = 9f; letterSpacing = 0.3f; setTextColor(dim); typeface = Typeface.MONOSPACE
        }, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(14) })
        header.addView(Button(this).apply {
            text = "?"; textSize = 17f; typeface = orbitron; style(this, outlined = true, radius = 0)
            contentDescription = "Timer help"
            setOnClickListener { showHelp() }
        }, LinearLayout.LayoutParams(dp(40), dp(40)))
        layout.addView(header, LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(6) })
        // Mission-control hairline and label, like a launch webcast readout.
        layout.addView(View(this).apply { setBackgroundColor(getColor(R.color.hairline)) }, LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(8); bottomMargin = dp(14) })
        layout.addView(caption("MISSION CLOCK  ·  T-MINUS"), LinearLayout.LayoutParams(-1, -2))

        time = TextView(this).apply {
            typeface = orbitron; setTextColor(fg); gravity = Gravity.CENTER; setSingleLine(); includeFontPadding = false
            setAutoSizeTextTypeUniformWithConfiguration(24, 58, 1, TypedValue.COMPLEX_UNIT_SP)
            contentDescription = "Countdown duration"
        }
        layout.addView(time, LinearLayout.LayoutParams(-1, dp(64)).apply { topMargin = dp(2) })
        val units = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(30), 0, 0, 0) }
        for (u in listOf("HRS", "MIN", "SEC")) units.addView(caption(u), LinearLayout.LayoutParams(0, -2, 1f))
        layout.addView(units, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) })

        fun row(gap: Int = 6) = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layout.addView(this, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(gap) }) }
        fun key(parent: LinearLayout, label: String, size: Float, height: Int, font: Typeface = orbitron, click: () -> Unit): Button {
            val b = Button(this).apply {
                text = label; textSize = size; typeface = font; style(this)
                setOnClickListener { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); click(); update() }
            }
            parent.addView(b, LinearLayout.LayoutParams(0, height, 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
            return b
        }
        val presets = row(18)
        for (m in listOf(1, 5, 10, 15)) {
            val value = "${m}00"
            presetButtons += key(presets, "${m}M", 15f, dp(48)) { digits = value }.also { it.letterSpacing = 0.15f; style(it, outlined = true, radius = 0) } to value
        }
        val keypad = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        layout.addView(keypad, LinearLayout.LayoutParams(-1, 0, 1f))
        for (values in listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("00", "0", "⌫"))) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            keypad.addView(r, LinearLayout.LayoutParams(-1, 0, 1f).apply { bottomMargin = dp(6) })
            for (v in values) {
                val b = key(r, v, if (v == "⌫") 26f else 30f, -1, if (v == "⌫") Typeface.DEFAULT else orbitron) {
                    digits = if (v == "⌫") digits.dropLast(1) else (digits + v).trimStart('0').takeLast(6)
                }
                if (v == "⌫") {
                    b.contentDescription = "Delete last digit"
                    b.setOnLongClickListener { digits = ""; update(); true }
                }
            }
        }
        floatButton = Button(this).apply {
            text = "FLOAT  ▸"; textSize = 17f; typeface = orbitron; letterSpacing = 0.5f
            background = surface(R.color.foreground, outlined = false, radius = 0)
            backgroundTintList = null; stateListAnimator = null; isAllCaps = false
            setTextColor(ColorStateList(arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()), intArrayOf(getColor(R.color.disabled), getColor(R.color.background))))
            setOnClickListener { openFloat() }
        }
        layout.addView(floatButton, LinearLayout.LayoutParams(-1, dp(64)).apply { topMargin = dp(12); leftMargin = dp(3); rightMargin = dp(3) })

        layout.addView(caption("—  OVERLAY CONTROL  —"), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12); bottomMargin = dp(8) })
        val controls = row()
        key(controls, "START / PAUSE", 11f, dp(48)) { command(FloatingTimerService.TOGGLE) }.apply { letterSpacing = 0.1f; contentDescription = "Start or pause floating clock"; style(this, outlined = true, radius = 0) }
        key(controls, "RESET", 11f, dp(48)) { command(FloatingTimerService.RESET) }.apply { letterSpacing = 0.1f; contentDescription = "Reset floating clock"; style(this, outlined = true, radius = 0) }
        key(controls, "CLOSE", 11f, dp(48)) { command(FloatingTimerService.STOP) }.apply { letterSpacing = 0.1f; contentDescription = "Close floating clock"; style(this, outlined = true, radius = 0) }

        setContentView(root); update()
        if (savedInstanceState == null) showLaunch(root) else showFirstHelp()
    }

    private fun showFirstHelp() {
        if (!prefs.getBoolean("helpSeen", false)) {
            prefs.edit().putBoolean("helpSeen", true).apply()
            showHelp()
        }
    }

    private fun showLaunch(root: FrameLayout) {
        val cover = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setBackgroundColor(getColor(R.color.background))
            isClickable = true; importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
        cover.addView(ImageView(this).apply { setImageResource(R.drawable.ic_timer) }, LinearLayout.LayoutParams(dp(72), dp(72)))
        cover.addView(TextView(this).apply {
            text = "T-MINUS"; typeface = orbitron; textSize = 18f; setTextColor(fg); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(24); bottomMargin = dp(24) })
        val progress = object : View(this) {
            var fraction = 0f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            override fun onDraw(canvas: Canvas) {
                paint.color = getColor(R.color.hairline)
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                paint.color = fg
                canvas.drawRect(0f, 0f, width * fraction, height.toFloat(), paint)
            }
        }
        cover.addView(progress, LinearLayout.LayoutParams(dp(120), dp(2)))
        root.addView(cover, FrameLayout.LayoutParams(-1, -1))
        launchAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = LAUNCH_DURATION_MS; interpolator = LinearInterpolator()
            addUpdateListener {
                val fraction = it.animatedValue as Float
                progress.fraction = launchProgress(fraction); progress.invalidate()
                if (fraction >= 1f) {
                    root.removeView(cover)
                    if (!isFinishing && !isDestroyed) showFirstHelp()
                }
            }
            start()
        }
    }

    override fun onDestroy() { launchAnimator?.cancel(); launchAnimator = null; super.onDestroy() }

    private fun showHelp() {
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("How it works")
            .setMessage("Single tap to start and stop.\n\nDouble tap to reset the timer.\n\nDrag the floating clock to move it. Press and hold to close it.")
            .setPositiveButton("Got it", null).show()
    }

    private fun caption(t: String) = TextView(this).apply {
        text = t; textSize = 10f; letterSpacing = 0.3f; setTextColor(dim); gravity = Gravity.CENTER
        typeface = Typeface.MONOSPACE
    }
    private fun surface(fill: Int, outlined: Boolean, radius: Int): RippleDrawable {
        val shape = GradientDrawable().apply {
            cornerRadius = dp(radius).toFloat()
            setColor(getColor(fill))
            if (outlined) setStroke(dp(1), getColor(R.color.hairline))
        }
        return RippleDrawable(ColorStateList.valueOf(getColor(R.color.pressed)), shape, null)
    }
    private fun style(button: Button, outlined: Boolean = false, radius: Int = 2) {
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
        for ((b, v) in presetButtons) style(b, outlined = current != v, radius = 0)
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
