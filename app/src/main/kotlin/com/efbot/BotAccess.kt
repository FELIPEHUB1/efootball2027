package com.efbot

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.accessibilityservice.GestureDescription.StrokeDescription
import android.content.Intent
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class BotAccess : AccessibilityService() {
    companion object {
        var i: BotAccess? = null
        fun stroke(x1: Float, y1: Float, x2: Float, y2: Float, ms: Long): StrokeDescription {
            val p = Path().apply { moveTo(x1, y1); if (x1 != x2 || y1 != y2) lineTo(x2, y2) }
            return StrokeDescription(p, 0, ms)
        }
    }
    override fun onServiceConnected() { i = this }
    override fun onUnbind(x: Intent?): Boolean { i = null; return super.onUnbind(x) }
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    fun go(s: List<StrokeDescription>) {
        val g = GestureDescription.Builder(); s.forEach { g.addStroke(it) }
        dispatchGesture(g.build(), null, null)
    }
}
