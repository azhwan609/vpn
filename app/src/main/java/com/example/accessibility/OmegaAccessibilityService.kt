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
import android.widget.Toast
import com.example.vpn.OmegaVpnService
import com.example.vpn.VpnToggleCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * Accessibility service whose only job is the floating Omega VPN ball.
 * Enable it in: Settings > Accessibility > Installed apps > Omega VPN floating ball.
 * As soon as it is enabled, the ball appears; tap = toggle VPN, in place.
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
            OmegaVpnService.runtimeStatus.collect { status -> updateBubble(status.isTunnelActive) }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally empty: this service never inspects other apps' content.
    }

    override fun onInterrupt() {}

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
            setOnClickListener { toggleVpnDirect() }
        }
        val params = WindowManager.LayoutParams(
            dp(58), dp(58),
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
                    downRawX = event.rawX; downRawY = event.rawY
                    startX = params.x; startY = params.y; dragged = false; true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    if (kotlin.math.abs(dx) > dp(6) || kotlin.math.abs(dy) > dp(6)) dragged = true
                    params.x = startX + dx; params.y = startY + dy
                    runCatching { wm.updateViewLayout(view, params) }
                    true
                }
                MotionEvent.ACTION_UP -> { if (!dragged) view.performClick(); true }
                else -> false
            }
        }
        runCatching { wm.addView(bubble, params) }.onSuccess { bubbleView = bubble }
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

    /**
     * The ball itself is the switch: tap = VPN on, tap again = VPN off, in place.
     * It never opens the VPN page and never shows the old dashboard/panel.
     * Only two unavoidable exceptions use the invisible trampoline activity:
     * (1) Android's one-time VPN consent dialog (only an Activity may show it), and
     * (2) a foreground-service start rejected by Android 12+ background limits,
     * where the trampoline retries and finishes immediately without opening the app.
     */
    private fun toggleVpnDirect() {
        when {
            VpnToggleCoordinator.isTunnelActive() -> {
                VpnToggleCoordinator.stop(this)
                Toast.makeText(this, "VPN off", Toast.LENGTH_SHORT).show()
            }
            VpnToggleCoordinator.activeNode(this) == null -> {
                Toast.makeText(this, "Open Shiwa VPN once and save your Turbo config, then the ball works alone", Toast.LENGTH_LONG).show()
            }
            VpnToggleCoordinator.needsVpnPermission(this) -> openToggle()
            else -> when (val result = VpnToggleCoordinator.start(this)) {
                is VpnToggleCoordinator.StartResult.Started ->
                    Toast.makeText(this, "VPN on: ${result.nodeName}", Toast.LENGTH_SHORT).show()
                VpnToggleCoordinator.StartResult.NoNode ->
                    Toast.makeText(this, "No VPN node saved yet", Toast.LENGTH_SHORT).show()
                VpnToggleCoordinator.StartResult.InvalidNode ->
                    Toast.makeText(this, "Saved node is invalid. Open Shiwa VPN and save Turbo again", Toast.LENGTH_LONG).show()
                is VpnToggleCoordinator.StartResult.Failed -> openToggle()
            }
        }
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
