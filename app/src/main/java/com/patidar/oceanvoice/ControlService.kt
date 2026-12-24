package com.patidar.oceanvoice

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ControlService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: ControlService? = null
    }

    override fun onServiceConnected() {
        instance = this
        AppState.accessOn = true
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        AppState.accessOn = false
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun swipe(x1: Float, y1: Float, x2: Float, y2: Float, dur: Long = 350L): Boolean {
        val dm = resources.displayMetrics
        val p = Path()
        p.moveTo(dm.widthPixels * x1, dm.heightPixels * y1)
        p.lineTo(dm.widthPixels * x2, dm.heightPixels * y2)
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(p, 0, dur)).build()
        return dispatchGesture(g, null, null)
    }

    fun tap(x: Float, y: Float): Boolean {
        val p = Path()
        p.moveTo(x, y)
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(p, 0, 60)).build()
        return dispatchGesture(g, null, null)
    }

    private fun find(n: AccessibilityNodeInfo?, ok: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        if (n == null) return null
        if (n.isVisibleToUser && ok(n)) return n
        for (i in 0 until n.childCount) {
            val r = find(n.getChild(i), ok)
            if (r != null) return r
        }
        return null
    }

    fun click(label: String): Boolean {
        val root = rootInActiveWindow ?: return false
        var node: AccessibilityNodeInfo? =
            root.findAccessibilityNodeInfosByText(label).firstOrNull { it.isVisibleToUser }
        if (node == null) {
            node = find(root) { (it.contentDescription?.toString() ?: "").contains(label, true) }
        }
        if (node == null) return false
        var n: AccessibilityNodeInfo? = node
        while (n != null && !n.isClickable) n = n.parent
        if (n != null) return n.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        val r = Rect()
        node.getBoundsInScreen(r)
        return tap(r.exactCenterX(), r.exactCenterY())
    }

    private fun inputBox(): AccessibilityNodeInfo? {
        val root = rootInActiveWindow ?: return null
        return root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: find(root) { it.isEditable }
    }

    fun type(text: String): Boolean {
        val box = inputBox() ?: return false
        val cur = if (box.isShowingHintText) "" else (box.text?.toString() ?: "")
        val full = if (cur.isEmpty()) text else "$cur $text"
        val args = Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, full)
        return box.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun enter(): Boolean {
        val box = inputBox() ?: return false
        return if (Build.VERSION.SDK_INT >= 30) {
            box.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
        } else false
    }

    fun readScreen(): String {
        val root = rootInActiveWindow ?: return ""
        val sb = StringBuilder()
        fun walk(n: AccessibilityNodeInfo?) {
            if (n == null || sb.length > 400) return
            if (n.isVisibleToUser) {
                val t = n.text?.toString() ?: n.contentDescription?.toString() ?: ""
                if (t.isNotBlank()) sb.append(t.trim()).append(". ")
            }
            for (i in 0 until n.childCount) walk(n.getChild(i))
        }
        walk(root)
        return sb.toString().take(400)
    }
}
