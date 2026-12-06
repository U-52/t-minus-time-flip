package com.tminus.clock

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.*
import rikka.shizuku.Shizuku

class ClockSettingsActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("clock_settings",MODE_PRIVATE) }
    private lateinit var status: TextView
    private lateinit var access: TextView
    private val listener=SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if(key=="status") updateStatus() }
    private val permissionListener=Shizuku.OnRequestPermissionResultListener { _, _ -> runOnUiThread { updateStatus() } }
    private val binderListener=Shizuku.OnBinderReceivedListener { runOnUiThread { updateStatus() } }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(20),dp(20),dp(20),dp(20)); setBackgroundColor(getColor(R.color.background)) }
        fun label(text: String)=TextView(this).apply { this.text=text; textSize=14f; setTextColor(getColor(R.color.foreground)) }
        layout.addView(label("Floating clock settings"))
        val opacity=label("Chip opacity: ${prefs.getInt("opacity",85)}%")
        layout.addView(opacity)
        layout.addView(SeekBar(this).apply {
            min=30; max=100; progress=prefs.getInt("opacity",85)
            setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, value: Int, user: Boolean) { if(user) { prefs.edit().putInt("opacity",value).apply(); opacity.text="Chip opacity: $value%" } }
                override fun onStartTrackingTouch(bar: SeekBar?) {}
                override fun onStopTrackingTouch(bar: SeekBar?) {}
            })
        })
        layout.addView(Switch(this).apply {
            text="Lock position"; setTextColor(getColor(R.color.foreground)); isChecked=prefs.getBoolean("locked",false)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("locked",checked).apply() }
        })
        layout.addView(Switch(this).apply {
            text="Game sync"; setTextColor(getColor(R.color.foreground)); isChecked=prefs.getBoolean("sync",false)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("sync",checked).apply(); updateStatus() }
        })
        layout.addView(label("World name"))
        val world=EditText(this).apply { setSingleLine(); setTextColor(getColor(R.color.foreground)); setText(prefs.getString("world","My World")) }
        layout.addView(world)
        layout.addView(Button(this).apply {
            text="Save world name"
            setOnClickListener {
                val name=world.text.toString()
                try { worldPath(name); prefs.edit().putString("world",name).apply(); world.error=null }
                catch(_: Exception) { world.error="Enter a world folder name without / or \\" }
            }
        })
        status=label(""); layout.addView(status)
        access=label(""); layout.addView(access)
        layout.addView(Button(this).apply {
            text=if(Build.VERSION.SDK_INT<=29) "Allow storage access" else "Authorize Shizuku"
            setOnClickListener {
                if(Build.VERSION.SDK_INT<=29) requestPermissions(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),2)
                else try {
                    if(!Shizuku.pingBinder()) access.text="Install and start Shizuku first, then return here. Android blocks direct access to the game's Android/data folder."
                    else if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED) Shizuku.requestPermission(3)
                    else updateStatus()
                } catch(_: Exception) { access.text="Shizuku is unavailable. Start it and authorize T-Minus." }
            }
        })
        layout.addView(Button(this).apply {
            text="Set T0 now"
            setOnClickListener {
                if(FloatingTimerService.active && prefs.getBoolean("sync",false) && prefs.getString("status","").orEmpty().startsWith("connected"))
                    startService(Intent(this@ClockSettingsActivity,FloatingTimerService::class.java).setAction(FloatingTimerService.SET_T0))
                else Toast.makeText(this@ClockSettingsActivity,"Open Float with Game sync on and wait for a connected file.",Toast.LENGTH_LONG).show()
            }
        })
        setContentView(ScrollView(this).apply { addView(layout) })
        prefs.registerOnSharedPreferenceChangeListener(listener)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderReceivedListenerSticky(binderListener)
        updateStatus()
    }
    private fun updateStatus() {
        val allowed=if(Build.VERSION.SDK_INT<=29) checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)==PackageManager.PERMISSION_GRANTED
            else try { Shizuku.pingBinder() && Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED } catch(_: Exception) { false }
        status.text=if(!prefs.getBoolean("sync",false)) "Game sync off"
            else if(!allowed) "no access · Warp 0x"
            else if(FloatingTimerService.active) prefs.getString("status","waiting for file · Warp 0x") else "waiting for file · Warp 0x"
        access.text=if(Build.VERSION.SDK_INT<=29) {
            if(checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)==PackageManager.PERMISSION_GRANTED) "Storage permission granted." else "Storage permission is required to read the game save."
        } else try {
            if(Shizuku.pingBinder() && Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED) "Shizuku authorized. Some devices still deny this folder; no access will be shown."
            else "Android 11+ blocks direct access to the game's Android/data folder. Install, start, and authorize Shizuku."
        } catch(_: Exception) { "No access. Install, start, and authorize Shizuku." }
        if(status.text.toString().startsWith("no access") && allowed) access.text="No access to the game's Android/data save folder, even with authorization. This device denies the read; T-Minus will not bypass Android security."
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) { super.onRequestPermissionsResult(requestCode,permissions,results); updateStatus() }
    override fun onDestroy() {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        Shizuku.removeBinderReceivedListener(binderListener)
        super.onDestroy()
    }
    private fun dp(value: Int)=(value*resources.displayMetrics.density).toInt()
}