package com.efbot

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.accessibilityservice.GestureDescription
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

// Ajustes finos (calibrar nos testes)
object Cfg {
    const val BALL_MIN = 18      // pixels brancos perto dos pés = com a bola
    const val GOAL_FRAC = 0.22f  // fração de "rede" na borda = gol visível
    const val STICK_X = 0.16f; const val STICK_Y = 0.62f
    val SHOOT = 0.924f to 0.59f; val PRESS = 0.80f to 0.645f
    val PASS_SWITCH = 0.768f to 0.867f; val DASH = 0.915f to 0.85f
}

class BotService : Service() {
    var run = false; var alive = true
    lateinit var btn: TextView; lateinit var ir: ImageReader
    var W = 0; var H = 0; val ui = Handler(Looper.getMainLooper())

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("b", "Bot", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, Notification.Builder(this, "b").setContentTitle("eFootball Bot ativo").setSmallIcon(android.R.drawable.ic_media_play).build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        val dm = resources.displayMetrics
        W = max(dm.widthPixels, dm.heightPixels); H = min(dm.widthPixels, dm.heightPixels)
        val mp = (getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager).getMediaProjection(i!!.getIntExtra("c", 0), i.getParcelableExtra("d")!!)
        mp.registerCallback(object : MediaProjection.Callback() {}, null)
        ir = ImageReader.newInstance(W, H, PixelFormat.RGBA_8888, 2)
        mp.createVirtualDisplay("b", W, H, dm.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, ir.surface, null, null)
        btn = TextView(this).apply {
            text = "⏸ BOT PAUSADO"; setTextColor(Color.WHITE); textSize = 13f; setPadding(34, 20, 34, 20)
            background = GradientDrawable().apply { setColor(0xCC0C2A1A.toInt()); cornerRadius = 60f; setStroke(3, 0xFF3DFF8A.toInt()) }
            setOnClickListener { run = !run; if (!run) text = "⏸ BOT PAUSADO" }
        }
        (getSystemService(WINDOW_SERVICE) as WindowManager).addView(btn, WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = 40; y = 30 })
        Thread {
            var n = 0
            while (alive) {
                Thread.sleep(450)
                if (!run) continue
                val img = ir.acquireLatestImage() ?: continue
                val pl = img.planes[0]; val rw = pl.rowStride / pl.pixelStride
                val bm = Bitmap.createBitmap(rw, H, Bitmap.Config.ARGB_8888); bm.copyPixelsFromBuffer(pl.buffer); img.close()
                val sm = Bitmap.createScaledBitmap(Bitmap.createBitmap(bm, 0, 0, W, H), 480, 480 * H / W, true)
                think(sm, n++)
            }
        }.start()
        return START_NOT_STICKY
    }

    fun think(b: Bitmap, n: Int) {
        val sw = b.width; val sh = b.height; val px = IntArray(sw * sh); b.getPixels(px, 0, sw, 0, 0, sw, sh)
        val dir = getSharedPreferences("c", 0).getInt("dir", 1)
        var cx = 0L; var cy = 0L; var c = 0
        for (y in (sh * 0.12f).toInt() until sh) for (x in 0 until sw) {
            if (x > sw * 0.7f && y > sh * 0.45f) continue
            val p = px[y * sw + x]; val r = Color.red(p); val g = Color.green(p); val bl = Color.blue(p)
            if (r < 90 && g > 150 && bl > 190) { cx += x; cy += y; c++ }
        }
        if (c < 3) { say("▶ procurando jogador…"); return }
        val mx = cx / c; val my = cy / c; val fx = mx.toFloat(); val fy = my + sh * 0.07f
        var wh = 0
        for (y in (my + sh * 0.08f).toInt()..(my + sh * 0.2f).toInt()) for (x in (mx - sh * 0.16f).toInt()..(mx + sh * 0.16f).toInt()) {
            if (x !in 0 until sw || y !in 0 until sh) continue
            val p = px[y * sw + x]; if (Color.red(p) > 225 && Color.green(p) > 225 && Color.blue(p) > 225) wh++
        }
        val ball = wh >= Cfg.BALL_MIN
        var net = 0; var tot = 0
        val x0 = if (dir == 1) (sw * 0.86f).toInt() else 0; val x1 = if (dir == 1) sw else (sw * 0.14f).toInt()
        for (y in (sh * 0.25f).toInt()..(sh * 0.8f).toInt()) for (x in x0 until x1) {
            val p = px[y * sw + x]; tot++
            if (Color.red(p) > 185 && Color.green(p) > 185 && Color.blue(p) > 185) net++
        }
        val goal = net.toFloat() / tot > Cfg.GOAL_FRAC
        val k = W.toFloat() / sw; val a = BotAccess.i ?: return
        val s = ArrayList<GestureDescription.StrokeDescription>()
        var vx: Float; var vy: Float
        if (ball) { vx = dir.toFloat(); vy = (sh * 0.5f - fy) / sh } else { vx = sw / 2f - fx; vy = sh * 0.55f - fy }
        val l = hypot(vx, vy).coerceAtLeast(0.001f); vx /= l; vy /= l
        val sx = W * Cfg.STICK_X; val sy = H * Cfg.STICK_Y
        s.add(BotAccess.stroke(sx, sy, sx + vx * H * 0.12f, sy + vy * H * 0.12f, 420))
        fun pt(q: Pair<Float, Float>) = (q.first * W) to (q.second * H)
        if (ball) {
            pt(Cfg.DASH).let { s.add(BotAccess.stroke(it.first, it.second, it.first, it.second + 1, 420)) }
            if (goal) pt(Cfg.SHOOT).let { s.add(BotAccess.stroke(it.first, it.second, it.first, it.second, 60)) }
        } else {
            pt(Cfg.PRESS).let { s.add(BotAccess.stroke(it.first, it.second, it.first, it.second + 1, 420)) }
            if (n % 4 == 0) pt(Cfg.PASS_SWITCH).let { s.add(BotAccess.stroke(it.first, it.second, it.first, it.second, 60)) }
        }
        a.go(s)
        say(if (ball) (if (goal) "▶ ATAQUE · CHUTE" else "▶ ATAQUE") else "▶ DEFESA")
    }

    fun say(t: String) = ui.post { btn.text = t }
    override fun onDestroy() { alive = false; super.onDestroy() }
}
