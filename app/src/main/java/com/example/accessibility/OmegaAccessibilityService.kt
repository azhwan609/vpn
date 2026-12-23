package com.example.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import com.example.vpn.OmegaVpnService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * Accessibility service whose only job is the floating Omega VPN ball.
 *
 * Legitimate accessibility purpose: it gives users who rely on accessibility
 * features a single, always-reachable, large one-tap target to connect or
 * disconnect the VPN without hunting through the app. It does not read screen
 * content (canRetrieveWindowContent=false), does not perform gestures into
 * other apps, and only draws its own ball with TYPE_ACCESSIBILITY_OVERLAY,
 * so no separate "display over other apps" permission is needed.
 *
 * Enable it in: Settings > Accessibility > Installed apps > Omega Titan.
 * As soon as it is enabled, the ball appears; tap = toggle VPN.
 */
class OmegaAccessibilityService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var bubbleView: TextView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var serviceScope: CoroutineScope? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        showBubble()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        serviceScope = scope
        scope.launch {
            OmegaVpnService.runtimeStatus.collect { status ->
                updateBubble(status.isTunnelActive)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally empty: this service never inspects other apps' content.
    }

    override fun onInterrupt() {
        // No feedback is generated, so there is nothing to interrupt.
    }

    override fun onDestroy() {
        serviceScope?.cancel()
        serviceScope = null
        bubbleView?.let { view -> runCatching { windowManager?.removeView(view) } }
        bubbleView = null
        bubbleParams = null
        windowManager = null
        super.onDestroy()
    }

    private fun showBubble() {
        if (bubbleView != null) return
        val wm = getSystemService(WINDOW_SERVICE) as? WindowManager ?: return
        windowManager = wm

        val bubble = TextView(this).apply {
            text = "VPN"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            contentDescription = "Omega VPN on or off"
            isClickable = true
            isFocusable = false
            background = bubbleBackground(active = false)
            setOnClickListener { openToggle() }
        }

        val params = WindowManager.LayoutParams(
            dp(58),
            dp(58),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12)
            y = dp(180)
        }
        bubbleParams = params

        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var dragged = false
        bubble.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = params.x
                    startY = params.y
                    dragged = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    if (kotlin.math.abs(dx) > dp(6) || kotlin.math.abs(dy) > dp(6)) dragged = true
                    params.x = startX + dx
                    params.y = startY + dy
                    runCatching { wm.updateViewLayout(view, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragged) view.performClick()
                    true
                }
                else -> false
            }
        }

        runCatching { wm.addView(bubble, params) }
            .onSuccess { bubbleView = bubble }
    }

    private fun updateBubble(active: Boolean) {
        bubbleView?.let { bubble ->
            bubble.text = if (active) "ON" else "VPN"
            bubble.background = bubbleBackground(active)
        }
    }

    private fun bubbleBackground(active: Boolean): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (active) Color.rgb(22, 163, 74) else Color.rgb(124, 58, 237))
            setStroke(dp(2), Color.argb(220, 255, 255, 255))
        }

    private fun openToggle() {
        runCatching {
            startActivity(
                Intent(this, VpnToggleActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            )
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
