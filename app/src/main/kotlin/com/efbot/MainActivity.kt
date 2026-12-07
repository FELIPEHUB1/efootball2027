package com.efbot

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    lateinit var s1: TextView
    lateinit var s2: TextView
    fun d(x: Int) = (x * resources.displayMetrics.density).toInt()
    fun box(c: Int, r: Int = 18) = GradientDrawable().apply { setColor(c); cornerRadius = d(r).toFloat() }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val pr = getSharedPreferences("c", 0)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(d(22), d(60), d(22), d(22))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF0C2A1A.toInt(), 0xFF040806.toInt()))
        }
        fun tv(t: String, sz: Float, c: Int, bold: Boolean = false) = TextView(this).apply {
            text = t; textSize = sz; setTextColor(c); if (bold) typeface = Typeface.DEFAULT_BOLD
        }
        root.addView(tv("⚽ eFootball Bot", 30f, Color.WHITE, true))
        root.addView(tv("Autoplay · versão 1.0", 14f, 0xFF7CFFB2.toInt()))
        fun card(t: String, sub: String, st: TextView, click: () -> Unit) {
            val c = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; setPadding(d(18), d(16), d(18), d(16)); background = box(0x33FFFFFF)
                setOnClickListener { click() }
            }
            c.addView(tv(t, 17f, Color.WHITE, true)); c.addView(tv(sub, 13f, 0xFFB8C7BE.toInt())); c.addView(st)
            root.addView(c, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(14) })
        }
        s1 = tv("", 13f, Color.WHITE, true); s2 = tv("", 13f, Color.WHITE, true)
        root.addView(Space(this), LinearLayout.LayoutParams(-1, d(18)))
        card("1 · Acessibilidade", "Para o bot tocar e deslizar na tela", s1) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        card("2 · Sobreposição", "Para mostrar o botão flutuante liga/desliga", s2) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        val dir = tv("", 15f, Color.WHITE, true)
        fun upd() { dir.text = if (pr.getInt("dir", 1) == 1) "Atacar para: DIREITA ▶" else "◀ Atacar para: ESQUERDA" }
        upd()
        card("3 · Lado do ataque", "Toque para trocar (troque no 2º tempo)", dir) { pr.edit().putInt("dir", -pr.getInt("dir", 1)).apply(); upd() }
        root.addView(Space(this), LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply {
            text = "▶  PLAY"; textSize = 20f; setTextColor(Color.BLACK); typeface = Typeface.DEFAULT_BOLD
            background = box(0xFF3DFF8A.toInt(), 30); setOnClickListener { play() }
        }, LinearLayout.LayoutParams(-1, d(64)))
        root.addView(tv("Compartilhamento de tela será pedido ao tocar em Play", 12f, 0xFF8FA396.toInt()).apply { gravity = Gravity.CENTER; setPadding(0, d(10), 0, 0) }, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        val a = BotAccess.i != null; val o = Settings.canDrawOverlays(this)
        s1.text = if (a) "✔ Ativada" else "✖ Desativada · toque para ativar"; s1.setTextColor(if (a) 0xFF3DFF8A.toInt() else 0xFFFF6B6B.toInt())
        s2.text = if (o) "✔ Ativada" else "✖ Desativada · toque para ativar"; s2.setTextColor(if (o) 0xFF3DFF8A.toInt() else 0xFFFF6B6B.toInt())
    }

    fun play() {
        if (BotAccess.i == null) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); return }
        if (!Settings.canDrawOverlays(this)) { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))); return }
        startActivityForResult((getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager).createScreenCaptureIntent(), 1)
    }

    override fun onActivityResult(r: Int, c: Int, data: Intent?) {
        if (r == 1 && c == RESULT_OK) {
            startForegroundService(Intent(this, BotService::class.java).putExtra("c", c).putExtra("d", data))
            packageManager.getLaunchIntentForPackage("jp.konami.pesam")?.let { startActivity(it) }
        }
    }
}
