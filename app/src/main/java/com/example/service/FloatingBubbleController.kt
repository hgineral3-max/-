package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.example.data.model.CounterStatus
import com.example.data.model.TasbihLiveState
import kotlin.math.abs

/**
 * Floating draggable Tasbih bubble rendered over other apps via WindowManager.
 * Restyled in Warm White + Soft Light Brown + Turquoise + Deep Greenish-Black.
 *
 * Interaction:
 * - Single tap on the bubble -> IMMEDIATELY toggles Pause / Resume in one tap!
 * - Tap on the small label pill beneath the bubble -> expands/collapses extra controls (+1, Next, App, Close).
 * - Long press on the bubble -> also expands/collapses extra controls.
 * - Drag -> repositions smoothly and snaps softly to the nearest horizontal edge.
 */
class FloatingBubbleController(
    private val context: Context,
    private val onTogglePause: () -> Unit,
    private val onManualIncrement: () -> Unit,
    private val onNextDhikr: () -> Unit,
    private val onOpenApp: () -> Unit,
    private val onCloseBubble: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var rootContainer: LinearLayout? = null
    private var bubbleView: TasbihBubbleCanvasView? = null
    private var controlsRow: LinearLayout? = null
    private var stateBadgeView: TextView? = null
    private var dhikrLabelView: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isShowing = false
    private var isExpanded = false
    private var lastState: TasbihLiveState = TasbihStateHub.current()

    private fun dp(value: Float): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value,
        context.resources.displayMetrics
    ).toInt()

    fun isVisible(): Boolean = isShowing

    @SuppressLint("ClickableViewAccessibility")
    fun show(state: TasbihLiveState) {
        lastState = state
        mainHandler.post {
            if (!Settings.canDrawOverlays(context)) return@post
            if (isShowing) {
                updateViewContent(state)
                return@post
            }

            val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = dp(16f)
                y = dp(190f)
            }

            val container = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
            }

            val bubbleSize = dp(86f)
            val canvasView = TasbihBubbleCanvasView(context).apply {
                layoutParams = LinearLayout.LayoutParams(bubbleSize, bubbleSize)
                contentDescription = "فقاعة التسبيح: اضغط مرة واحدة للإيقاف المؤقت أو الاستكمال"
            }

            // Compact Warm White/Sand pill under bubble — tap to open/hide quick tools
            val labelPill = TextView(context).apply {
                setTextColor(Color.parseColor("#13241C"))
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding(dp(10f), dp(3.5f), dp(10f), dp(3.5f))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(12f).toFloat()
                    setColor(Color.parseColor("#F5FFFCF7"))
                    setStroke(dp(1.2f), Color.parseColor("#0E9B93"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(4f)
                }
            }

            // Tiny status indicator text pill showing 1-tap state hint ("يعمل • ⋮" / "متوقف • ⋮")
            val statePill = TextView(context).apply {
                setTextColor(Color.WHITE)
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding(dp(8f), dp(2f), dp(8f), dp(2f))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(10f).toFloat()
                    setColor(Color.parseColor("#EB13241C"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(3f)
                }
            }

            // Expandable quick control strip
            val controls = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                visibility = View.GONE
                setPadding(dp(6f), dp(6f), dp(6f), dp(6f))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(24f).toFloat()
                    setColor(Color.parseColor("#F8FFFBF5"))
                    setStroke(dp(1.4f), Color.parseColor("#13241C"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(5f)
                }
            }

            val plusBtn = makeControlButton(
                label = "+١",
                bgHex = "#0E9B93",
                textHex = "#FFFFFF"
            ) { onManualIncrement() }
            val nextBtn = makeControlButton(
                label = "التالي",
                bgHex = "#EDE4D7",
                textHex = "#13241C"
            ) { onNextDhikr() }
            val openBtn = makeControlButton(
                label = "التطبيق",
                bgHex = "#13241C",
                textHex = "#FFFFFF"
            ) {
                isExpanded = false
                controls.visibility = View.GONE
                onOpenApp()
            }
            val closeBtn = makeControlButton(
                label = "✕",
                bgHex = "#FDE8E8",
                textHex = "#B91C1C"
            ) { onCloseBubble() }

            controls.addView(plusBtn)
            controls.addView(nextBtn)
            controls.addView(openBtn)
            controls.addView(closeBtn)

            container.addView(canvasView)
            container.addView(labelPill)
            container.addView(statePill)
            container.addView(controls)

            // Drag & 1-TAP Pause/Resume gesture handler directly on the bubble
            var initialX = 0
            var initialY = 0
            var initialTouchX = 0f
            var initialTouchY = 0f
            var moved = false
            var downAt = 0L

            canvasView.setOnTouchListener { view, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        moved = false
                        downAt = System.currentTimeMillis()
                        view.animate().scaleX(0.92f).scaleY(0.92f).setDuration(90).start()
                        true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - initialTouchX
                        val dy = event.rawY - initialTouchY
                        if (abs(dx) > dp(7f) || abs(dy) > dp(7f)) {
                            moved = true
                        }
                        if (moved) {
                            params.x = (initialX + dx).toInt()
                            params.y = (initialY + dy).toInt().coerceAtLeast(dp(24f))
                            runCatching { windowManager.updateViewLayout(container, params) }
                        }
                        true
                    }

                    MotionEvent.ACTION_UP -> {
                        view.animate().scaleX(1f).scaleY(1f).setDuration(110).start()
                        val elapsed = System.currentTimeMillis() - downAt
                        if (!moved) {
                            if (elapsed > 480L) {
                                // Long press toggles extra quick controls strip
                                isExpanded = !isExpanded
                                controls.visibility = if (isExpanded) View.VISIBLE else View.GONE
                            } else {
                                // ONE TAP toggles Pause / Resume immediately!
                                onTogglePause()
                            }
                        } else {
                            // Snap softly to nearest horizontal screen edge
                            val screenW = context.resources.displayMetrics.widthPixels
                            val centerX = params.x + container.width / 2
                            params.x = if (centerX < screenW / 2) {
                                dp(10f)
                            } else {
                                (screenW - container.width - dp(10f)).coerceAtLeast(dp(10f))
                            }
                            runCatching { windowManager.updateViewLayout(container, params) }
                        }
                        true
                    }

                    MotionEvent.ACTION_CANCEL -> {
                        view.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
                        false
                    }

                    else -> false
                }
            }

            // Tapping the small label or status pill expands/collapses extra tools
            val toggleMenu: (View) -> Unit = {
                isExpanded = !isExpanded
                controls.visibility = if (isExpanded) View.VISIBLE else View.GONE
            }
            labelPill.setOnClickListener(toggleMenu)
            statePill.setOnClickListener(toggleMenu)

            rootContainer = container
            bubbleView = canvasView
            controlsRow = controls
            stateBadgeView = statePill
            dhikrLabelView = labelPill
            layoutParams = params

            runCatching {
                windowManager.addView(container, params)
                isShowing = true
                updateViewContent(state)
            }
        }
    }

    fun update(state: TasbihLiveState) {
        lastState = state
        if (!isShowing) return
        mainHandler.post { updateViewContent(state) }
    }

    fun hide() {
        mainHandler.post {
            val view = rootContainer
            if (view != null && isShowing) {
                runCatching { windowManager.removeView(view) }
            }
            rootContainer = null
            bubbleView = null
            controlsRow = null
            stateBadgeView = null
            dhikrLabelView = null
            layoutParams = null
            isShowing = false
            isExpanded = false
        }
    }

    private fun updateViewContent(state: TasbihLiveState) {
        val isCounting = state.status == CounterStatus.COUNTING
        val isPaused = state.status == CounterStatus.PAUSED
        bubbleView?.updateState(
            count = state.currentCount,
            goal = state.goal,
            isCounting = isCounting,
            isPaused = isPaused
        )
        val shortTitle = if (state.activeDhikrTitle.length > 15) {
            state.activeDhikrTitle.take(14) + "…"
        } else {
            state.activeDhikrTitle
        }
        dhikrLabelView?.text = shortTitle
        stateBadgeView?.text = when {
            isCounting -> "❚❚ إيقاف بضغطة • ⋮"
            isPaused -> "▶ استكمال بضغطة • ⋮"
            else -> "▶ ابدأ بضغطة • ⋮"
        }
        stateBadgeView?.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(10f).toFloat()
            setColor(
                when {
                    isCounting -> Color.parseColor("#EC13241C")
                    isPaused -> Color.parseColor("#ECD97706")
                    else -> Color.parseColor("#EC0E9B93")
                }
            )
        }
    }

    private fun makeControlButton(
        label: String,
        bgHex: String,
        textHex: String,
        onClick: () -> Unit
    ): TextView {
        return TextView(context).apply {
            text = label
            setTextColor(Color.parseColor(textHex))
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            gravity = Gravity.CENTER
            minWidth = dp(42f)
            minHeight = dp(34f)
            setPadding(dp(10f), dp(6f), dp(10f), dp(6f))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(16f).toFloat()
                setColor(Color.parseColor(bgHex))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(3f)
                marginEnd = dp(3f)
            }
            setOnClickListener { onClick() }
        }
    }
}

private class TasbihBubbleCanvasView(context: Context) : View(context) {

    private var count: Int = 0
    private var goal: Int = 33
    private var isCounting: Boolean = false
    private var isPaused: Boolean = false

    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#3013241C")
        style = Paint.Style.FILL
    }
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val statusGlyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val countTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val goalTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    private val arcRect = RectF()

    fun updateState(count: Int, goal: Int, isCounting: Boolean, isPaused: Boolean) {
        this.count = count
        this.goal = goal.coerceAtLeast(1)
        this.isCounting = isCounting
        this.isPaused = isPaused
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val radius = (minOf(w, h) / 2f) - 6f

        // Soft drop halo
        canvas.drawCircle(cx, cy + 3f, radius + 1f, shadowPaint)

        // Bubble body: deep greenish-black when active, warm off-white when paused/idle
        bgPaint.color = when {
            isCounting -> Color.parseColor("#F513241C")
            isPaused -> Color.parseColor("#F8F7F2EA")
            else -> Color.parseColor("#F8FFFCF7")
        }
        canvas.drawCircle(cx, cy, radius, bgPaint)

        // Crisp border
        outerBorderPaint.strokeWidth = 3f
        outerBorderPaint.color = when {
            isCounting -> Color.parseColor("#FF28C2B8")
            isPaused -> Color.parseColor("#FFD97706")
            else -> Color.parseColor("#FF13241C")
        }
        canvas.drawCircle(cx, cy, radius - 1f, outerBorderPaint)

        // Progress ring track
        val strokeW = radius * 0.13f
        val ringInset = strokeW * 1.15f
        arcRect.set(
            cx - radius + ringInset,
            cy - radius + ringInset,
            cx + radius - ringInset,
            cy + radius - ringInset
        )
        trackPaint.strokeWidth = strokeW
        trackPaint.color = if (isCounting) {
            Color.parseColor("#35FFFFFF")
        } else {
            Color.parseColor("#FFE1D4C2")
        }
        canvas.drawOval(arcRect, trackPaint)

        // Progress arc in Turquoise
        val progress = (count.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
        progressPaint.strokeWidth = strokeW
        progressPaint.color = when {
            isCounting -> Color.parseColor("#2DD4BF")
            isPaused -> Color.parseColor("#D97706")
            else -> Color.parseColor("#0E9B93")
        }
        if (progress > 0f) {
            canvas.drawArc(arcRect, -90f, progress * 360f, false, progressPaint)
        }

        // Mini Pause/Play indicator near top center
        statusGlyphPaint.color = when {
            isCounting -> Color.parseColor("#2DD4BF")
            isPaused -> Color.parseColor("#D97706")
            else -> Color.parseColor("#13241C")
        }
        val glyphY = cy - radius * 0.50f
        if (isCounting) {
            // Pause bars (||)
            val barW = radius * 0.065f
            val barH = radius * 0.18f
            val gap = radius * 0.05f
            canvas.drawRoundRect(cx - gap - barW, glyphY - barH / 2f, cx - gap, glyphY + barH / 2f, 3f, 3f, statusGlyphPaint)
            canvas.drawRoundRect(cx + gap, glyphY - barH / 2f, cx + gap + barW, glyphY + barH / 2f, 3f, 3f, statusGlyphPaint)
        } else {
            // Small dot indicator when paused/idle
            canvas.drawCircle(cx, glyphY, radius * 0.085f, statusGlyphPaint)
        }

        // Crisp numeric counter centered inside bubble
        val countStr = count.toString()
        val fontFactor = when {
            countStr.length >= 5 -> 0.34f
            countStr.length == 4 -> 0.42f
            countStr.length == 3 -> 0.48f
            else -> 0.56f
        }
        countTextPaint.textSize = radius * fontFactor
        countTextPaint.color = if (isCounting) Color.WHITE else Color.parseColor("#13241C")
        val textOffsetY = -(countTextPaint.descent() + countTextPaint.ascent()) / 2f
        canvas.drawText(countStr, cx, cy + textOffsetY - radius * 0.01f, countTextPaint)

        // Goal denominator beneath count
        goalTextPaint.textSize = radius * 0.21f
        goalTextPaint.color = if (isCounting) Color.parseColor("#B5EDE7") else Color.parseColor("#6B5D4D")
        canvas.drawText("/$goal", cx, cy + radius * 0.48f, goalTextPaint)
    }
}
