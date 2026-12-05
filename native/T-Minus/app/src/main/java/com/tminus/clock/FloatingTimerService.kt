package com.tminus.clock

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs
import kotlin.math.roundToInt

class FloatingTimerService : Service() {
    companion object {
        const val SHOW="show"
        const val TOGGLE="toggle"
        const val RESET="reset"
        const val STOP="stop"
        @Volatile var active=false
            private set
    }
    private val handler=Handler(Looper.getMainLooper())
    private val timer=TimerState(0)
    private lateinit var manager: WindowManager
    private var clock: TextView?=null
    private lateinit var params: WindowManager.LayoutParams
    private var closing=false
    private var downX=0f; private var downY=0f
    private var originX=0; private var originY=0
    private var dragging=false
    private var cancelled=false
    private var downAt=0L
    private var lastUp=0L; private var lastX=0f; private var lastY=0f
    private var pendingTap=false
    private val tap=Runnable { pendingTap=false; timer.toggle(SystemClock.elapsedRealtime()); render() }
    private val hold=Runnable { if(!dragging && !cancelled) { cancelled=true; shutdown() } }
    private val ticker=object: Runnable {
        override fun run() {
            if(closing) return
            if(!Settings.canDrawOverlays(this@FloatingTimerService)) { shutdown(); return }
            render()
            handler.postDelayed(this,50)
        }
    }
    override fun onCreate() {
        super.onCreate(); manager=getSystemService(WindowManager::class.java)
        val nm=getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("timer","Floating countdown",NotificationManager.IMPORTANCE_LOW))
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action=intent?.action
        if(action==STOP) { shutdown(); return START_NOT_STICKY }
        if(action==SHOW) {
            if(!Settings.canDrawOverlays(this)) { shutdown(); return START_NOT_STICKY }
            try {
                val note=notification()
                if(Build.VERSION.SDK_INT>=34) startForeground(1,note,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                else startForeground(1,note)
                // Float while already open does not create a second window or change its countdown.
                if(clock==null) {
                    timer.durationMs=intent.getLongExtra("duration",0L)
                    if(timer.durationMs<=0) { shutdown(); return START_NOT_STICKY }
                    timer.reset(); attach(); active=true; handler.post(ticker)
                }
            } catch (_: Exception) {
                Toast.makeText(this,"Unable to display the clock. Check display-over-apps access.",Toast.LENGTH_LONG).show()
                shutdown()
            }
        } else if(clock!=null) {
            cancelTap()
            when(action) { TOGGLE -> timer.toggle(SystemClock.elapsedRealtime()); RESET -> timer.reset() }
            render()
        } else shutdown()
        return START_NOT_STICKY
    }
    private fun notification(): Notification {
        fun serviceAction(action: String, code: Int)=PendingIntent.getService(this,code,Intent(this,FloatingTimerService::class.java).setAction(action),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val open=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this,"timer").setSmallIcon(R.drawable.ic_timer).setContentTitle("T-Minus")
            .setContentText("Floating countdown active").setContentIntent(open).setOngoing(true)
            .addAction(Notification.Action.Builder(null,"Start / pause",serviceAction(TOGGLE,1)).build())
            .addAction(Notification.Action.Builder(null,"Reset",serviceAction(RESET,2)).build())
            .addAction(Notification.Action.Builder(null,"Close",serviceAction(STOP,3)).build()).build()
    }
    private fun attach() {
        val view=TextView(this).apply {
            typeface=resources.getFont(R.font.orbitron)
            textSize=20f
            setTextColor(getColor(R.color.foreground))
            letterSpacing=0.08f
            setShadowLayer(dp(6).toFloat(),0f,0f,0xCC000000.toInt())
            setBackgroundColor(getColor(R.color.transparent))
            gravity=Gravity.CENTER; includeFontPadding=false
            setPadding(dp(8),dp(8),dp(8),dp(8))
            minHeight=dp(48)
            contentDescription="Countdown clock"
            text=styled(formatTime(timer.durationMs))
        }
        params=WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT).apply { gravity=Gravity.TOP or Gravity.CENTER_HORIZONTAL; x=0; y=dp(8) }
        view.setOnTouchListener { _,event -> touch(event) }
        manager.addView(view,params); clock=view
        view.post { clampPosition() }
    }
    private fun touch(event: MotionEvent): Boolean {
        val config=ViewConfiguration.get(this)
        when(event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX=event.rawX; downY=event.rawY; originX=params.x; originY=params.y
                downAt=event.eventTime; dragging=false; cancelled=false
                handler.postDelayed(hold,900)
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> {
                cancelled=true; cancelTap(); handler.removeCallbacks(hold)
            }
            MotionEvent.ACTION_MOVE -> {
                if(cancelled) return true
                val dx=event.rawX-downX; val dy=event.rawY-downY
                if(abs(dx)>config.scaledTouchSlop || abs(dy)>config.scaledTouchSlop) {
                    dragging=true; cancelTap(); handler.removeCallbacks(hold)
                    params.x=originX+dx.roundToInt(); params.y=originY+dy.roundToInt(); clampPosition()
                }
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(hold)
                if(!dragging && !cancelled && event.eventTime-downAt < ViewConfiguration.getLongPressTimeout()) {
                    val doubleTap=pendingTap && downAt-lastUp<=ViewConfiguration.getDoubleTapTimeout() &&
                        abs(event.rawX-lastX)<=config.scaledDoubleTapSlop && abs(event.rawY-lastY)<=config.scaledDoubleTapSlop
                    if(doubleTap) { cancelTap(); timer.reset(); render() }
                    else { cancelTap(); pendingTap=true; lastUp=event.eventTime; lastX=event.rawX; lastY=event.rawY; handler.postDelayed(tap,ViewConfiguration.getDoubleTapTimeout().toLong()) }
                }
            }
        }
        return true
    }
    private fun cancelTap() { handler.removeCallbacks(tap); pendingTap=false }
    private fun render() { clock?.text=styled(formatTime(timer.remaining(SystemClock.elapsedRealtime()))) }
    // Mission-clock look: dim T± prefix and tenths, bright main digits.
    private fun styled(t: String): CharSequence {
        val out=android.text.SpannableString(t)
        val dim=android.text.style.ForegroundColorSpan(0xFF8A8A8A.toInt())
        if(t.length>1) out.setSpan(dim,0,2,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        val dot=t.lastIndexOf('.')
        if(dot>0) {
            out.setSpan(android.text.style.ForegroundColorSpan(0xFF8A8A8A.toInt()),dot,t.length,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            out.setSpan(android.text.style.RelativeSizeSpan(0.75f),dot,t.length,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return out
    }
    private fun clampPosition() {
        val view=clock ?: return
        val width=resources.displayMetrics.widthPixels
        val height=resources.displayMetrics.heightPixels
        val side=((width-view.width)/2).coerceAtLeast(0)
        params.x=params.x.coerceIn(-side,side)
        params.y=params.y.coerceIn(0,(height-view.height-dp(32)).coerceAtLeast(0))
        try { manager.updateViewLayout(view,params) } catch (_: Exception) { shutdown() }
    }
    override fun onConfigurationChanged(newConfig: Configuration) { super.onConfigurationChanged(newConfig); clock?.post { clampPosition() } }
    private fun shutdown() { closing=true; cleanup(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
    private fun cleanup() {
        active=false; handler.removeCallbacksAndMessages(null)
        clock?.let { try { manager.removeView(it) } catch (_: Exception) { } }; clock=null
    }
    override fun onDestroy() { cleanup(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder?=null
    private fun dp(value: Int)=(value*resources.displayMetrics.density).roundToInt()
}
