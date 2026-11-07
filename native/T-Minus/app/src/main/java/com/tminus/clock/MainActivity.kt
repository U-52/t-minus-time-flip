package com.tminus.clock

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private var digits = ""
    private lateinit var time: TextView
    private lateinit var floatButton: Button
    private val prefs by lazy { getSharedPreferences("tminus", MODE_PRIVATE) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        digits = savedInstanceState?.getString("digits") ?: prefs.getString("digits", "").orEmpty()
        val bg = getColor(R.color.background)
        val fg = getColor(R.color.foreground)
        val scroll = ScrollView(this).apply { setBackgroundColor(bg); isFillViewport = true }
        val container = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER_HORIZONTAL }
        val layout = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER_HORIZONTAL; setPadding(dp(24), dp(16), dp(24), dp(24)) }
        container.addView(layout, LinearLayout.LayoutParams(minOf(resources.displayMetrics.widthPixels, dp(440)), -2))
        scroll.addView(container)
        scroll.setOnApplyWindowInsetsListener { view, insets ->
            view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop, insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            insets
        }
        fun label(text: String, size: Float) = TextView(this).apply { this.text=text; textSize=size; setTextColor(fg); gravity=Gravity.CENTER }
        fun surface(outlined: Boolean = false): RippleDrawable {
            val shape = GradientDrawable().apply {
                cornerRadius=dp(4).toFloat()
                setColor(getColor(if(outlined) R.color.background else R.color.muted))
                if(outlined) setStroke(dp(2), fg)
            }
            return RippleDrawable(ColorStateList.valueOf(getColor(R.color.pressed)), shape, null)
        }
        fun style(button: Button, outlined: Boolean = false) {
            button.background=surface(outlined)
            button.backgroundTintList=null
            button.stateListAnimator=null
            button.isAllCaps=false
            button.setTextColor(ColorStateList(arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()), intArrayOf(getColor(R.color.disabled), fg)))
            button.minimumWidth=0; button.minWidth=0; button.minimumHeight=0; button.minHeight=0
            button.setPadding(0,0,0,0)
            button.typeface=Typeface.create("sans-serif",Typeface.NORMAL)
        }
        val header=FrameLayout(this)
        header.addView(label("T-Minus",28f).apply { typeface=Typeface.create("monospace",Typeface.NORMAL) }, FrameLayout.LayoutParams(-1,dp(64),Gravity.CENTER))
        header.addView(Button(this).apply {
            text="?"; textSize=26f; style(this); background=surface(true)
            contentDescription="Timer help"
            setOnClickListener {
                android.app.AlertDialog.Builder(this@MainActivity)
                    .setTitle("Timer help")
                    .setMessage("Single tap to start and stop.\n\nDouble tap to reset the timer.")
                    .setPositiveButton("OK",null).show()
            }
        },FrameLayout.LayoutParams(dp(48),dp(48),Gravity.END or Gravity.TOP))
        layout.addView(header,LinearLayout.LayoutParams(-1,dp(72)).apply { bottomMargin=dp(32) })
        time=label("", 52f).apply {
            typeface=Typeface.create("monospace",Typeface.NORMAL); contentDescription="Countdown duration"
            setSingleLine(); setAutoSizeTextTypeUniformWithConfiguration(24,52,1,android.util.TypedValue.COMPLEX_UNIT_SP)
        }
        layout.addView(time, LinearLayout.LayoutParams(-1,dp(76)).apply { bottomMargin=dp(12) })
        fun row() = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER; layout.addView(this,LinearLayout.LayoutParams(-1,-2)) }
        fun key(parent: LinearLayout, text: String, size: Float, height: Int, click: () -> Unit) {
            parent.addView(Button(this).apply { this.text=text; textSize=size; style(this); setOnClickListener { click(); update() } }, LinearLayout.LayoutParams(0,height,1f).apply { setMargins(dp(4),dp(4),dp(4),dp(4)) })
        }
        val presets=row()
        for (m in listOf(1,5,10,15)) key(presets,"${m}m",20f,dp(48)) { digits="${m}00" }
        presets.layoutParams=(presets.layoutParams as LinearLayout.LayoutParams).apply { bottomMargin=dp(16) }
        val side=(minOf(resources.displayMetrics.widthPixels,dp(440))-dp(48))/3-dp(8)
        for (values in listOf(listOf("1","2","3"),listOf("4","5","6"),listOf("7","8","9"),listOf("00","0","⌫"))) {
            val r=row()
            for (value in values) key(r,value,40f,side) { digits=if(value=="⌫") digits.dropLast(1) else (digits+value).trimStart('0').takeLast(6) }
            if(values.last()=="⌫") r.getChildAt(2).contentDescription="Delete last digit"
        }
        floatButton=Button(this).apply { text="Float"; textSize=30f; style(this,true); setOnClickListener { openFloat() } }
        layout.addView(floatButton,LinearLayout.LayoutParams(-1,dp(88)).apply { topMargin=dp(24); bottomMargin=dp(12); leftMargin=dp(4); rightMargin=dp(4) })
        val controls=row()
        key(controls,"▶ / Ⅱ",20f,dp(48)) { command(FloatingTimerService.TOGGLE) }
        key(controls,"↺",28f,dp(48)) { command(FloatingTimerService.RESET) }
        key(controls,"×",28f,dp(48)) { command(FloatingTimerService.STOP) }
        controls.getChildAt(0).contentDescription="Start or pause floating clock"
        controls.getChildAt(1).contentDescription="Reset floating clock"
        controls.getChildAt(2).contentDescription="Close floating clock"
        setContentView(scroll); update()
    }
    private fun update() {
        val p=digits.padStart(6,'0'); time.text="${p.take(2)}:${p.substring(2,4)}:${p.takeLast(2)}"
        floatButton.isEnabled=digitsToMs(digits)>0
        prefs.edit().putString("digits",digits).apply()
    }
    private fun openFloat() {
        if (!Settings.canDrawOverlays(this)) {
            android.app.AlertDialog.Builder(this).setTitle("Display over other apps")
                .setMessage("Allow T-Minus to display over other apps, then return here and tap Float.")
                .setPositiveButton("Open settings") { _,_ ->
                    try { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
                    catch (_: Exception) { Toast.makeText(this,"Open Android Settings → Special app access → Display over other apps.",Toast.LENGTH_LONG).show() }
                }.setNegativeButton("Cancel",null).show()
            return
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            return
        }
        launchFloat()
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        // Notification permission is optional; foreground service still posts the required notification.
        if(requestCode==1 && Settings.canDrawOverlays(this)) launchFloat()
    }
    private fun launchFloat() {
        if(digitsToMs(digits)<=0 || !Settings.canDrawOverlays(this)) return
        try { startForegroundService(Intent(this,FloatingTimerService::class.java).setAction(FloatingTimerService.SHOW).putExtra("duration",digitsToMs(digits))) }
        catch (_: Exception) { Toast.makeText(this,"Cannot open the floating clock. Check overlay access and try again.",Toast.LENGTH_LONG).show() }
    }
    private fun command(action: String) {
        if(FloatingTimerService.active) startService(Intent(this,FloatingTimerService::class.java).setAction(action))
    }
    override fun onSaveInstanceState(outState: Bundle) { outState.putString("digits",digits); super.onSaveInstanceState(outState) }
    private fun dp(value: Int) = (value*resources.displayMetrics.density).toInt()
}
