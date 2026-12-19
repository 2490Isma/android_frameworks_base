package com.android.systemui.qs.panels.ui.compose.infinitegrid

import android.database.ContentObserver
import android.graphics.RuntimeShader
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val QS_AGSL_KEY = "qs_agsl_border_enabled"
private const val QS_AGSL_STYLE_KEY = "qs_agsl_border_style"

private const val QS_MULTI_BORDER_AGSL = """
uniform float2 uRes;
uniform float uTime;
uniform float uStyle;
uniform float3 uC1;
uniform float3 uC2;
uniform float3 uC3;

half4 main(float2 p) {
    float2 uv = p / max(uRes, float2(1.0));
    float2 c = uv - 0.5;
    float ang = atan(c.y, c.x);
    float t = uTime * 3.14159265; // 0 .. 2*PI (loop perfecto)

    if (uStyle < 0.5) {
        // 0: Wallpaper Degrade (diagonal fluido + brillo suave)
        float3 b1 = clamp(uC1 * 1.40 + 0.14, 0.0, 1.0);
        float3 b2 = clamp(uC2 * 1.40 + 0.14, 0.0, 1.0);
        float3 b3 = clamp(uC3 * 1.40 + 0.14, 0.0, 1.0);
        float diag = uv.x * 0.75 + uv.y * 0.75;
        float w1 = 0.5 + 0.5 * sin(diag * 4.0 - t);
        float w2 = 0.5 + 0.5 * cos(diag * 3.0 + t);
        float3 col = mix(mix(b1, b2, w1), b3, w2 * 0.6);
        float sheen = 0.88 + 0.18 * sin(diag * 6.28318 - t);
        return half4(clamp(col * sheen, 0.0, 1.0), 0.98);
    } else if (uStyle < 1.5) {
        // 1: Aurora Boreal (ondas 2D organicas)
        float wave1 = 0.5 + 0.5 * sin(uv.x * 4.5 + t + sin(uv.y * 3.0 - t) * 0.8);
        float wave2 = 0.5 + 0.5 * cos(uv.y * 4.0 - t + cos(uv.x * 3.5 + t) * 0.7);
        float3 emerald = float3(0.05, 0.95, 0.65);
        float3 cyan = float3(0.05, 0.78, 1.0);
        float3 violet = float3(0.58, 0.22, 1.0);
        float3 col = mix(mix(emerald, cyan, wave1), violet, wave2 * 0.75);
        return half4(col, 0.96);
    } else if (uStyle < 2.5) {
        // 2: Pulso Neon (respiracion + onda vertical)
        float breath = 0.62 + 0.38 * sin(t);
        float vGrad = 0.5 + 0.5 * sin(uv.y * 3.14159 - t);
        float3 blue = float3(0.10, 0.48, 1.0);
        float3 magenta = float3(0.95, 0.15, 0.82);
        float3 col = mix(blue, magenta, vGrad) * (0.75 + 0.35 * breath);
        return half4(clamp(col, 0.0, 1.0), 0.96);
    } else if (uStyle < 3.5) {
        // 3: Barrido Cristal (reflejo diagonal estilo vidrio liquido)
        float sweepPos = fract(uTime * 0.5) * 2.4 - 0.7;
        float dist = abs((uv.x * 0.7 + uv.y * 0.7) - sweepPos);
        float beam = smoothstep(0.32, 0.0, dist);
        float3 baseCol = float3(0.55, 0.72, 0.92) * 0.35;
        float3 highlight = float3(0.95, 0.98, 1.0) * pow(beam, 1.6);
        return half4(clamp(baseCol + highlight, 0.0, 1.0), clamp(0.28 + beam * 0.72, 0.0, 1.0));
    } else if (uStyle < 4.5) {
        // 4: Doble Cometa (dos haces opuestos suaves)
        float a1 = pow(0.5 + 0.5 * sin(ang + t), 4.0);
        float a2 = pow(0.5 + 0.5 * sin(ang + t + 3.14159), 4.0);
        float3 c1 = float3(0.0, 0.88, 1.0) * a1;
        float3 c2 = float3(0.78, 0.25, 1.0) * a2;
        float alpha = clamp(0.18 + (a1 + a2) * 0.82, 0.0, 1.0);
        return half4(clamp(c1 + c2 + float3(0.08, 0.10, 0.18), 0.0, 1.0), alpha);
    } else if (uStyle < 5.5) {
        // 5: Atardecer Liquido (degrade horizontal fluido)
        float w = 0.5 + 0.5 * sin(uv.x * 4.0 - t + uv.y * 1.5);
        float w2 = 0.5 + 0.5 * cos(uv.x * 2.5 + t);
        float3 coral = float3(1.0, 0.36, 0.32);
        float3 peach = float3(1.0, 0.68, 0.28);
        float3 purple = float3(0.56, 0.18, 0.88);
        float3 col = mix(mix(coral, peach, w), purple, w2 * 0.65);
        return half4(col, 0.96);
    } else if (uStyle < 6.5) {
        // 6: Prisma Pastel (iridiscente suave diagonal)
        float ph = (uv.x + uv.y) * 3.5 - t;
        float3 pastel = 0.68 + 0.32 * float3(sin(ph), sin(ph + 2.094), sin(ph + 4.188));
        return half4(pastel, 0.96);
    } else {
        // 7: Marea Esmeralda (flujo horizontal lento)
        float tide = 0.5 + 0.5 * sin(uv.x * 3.8 - t);
        float shimmer = 0.5 + 0.5 * cos(uv.y * 4.0 + t);
        float3 ocean = float3(0.04, 0.42, 0.88);
        float3 teal = float3(0.04, 0.82, 0.82);
        float3 mint = float3(0.35, 1.0, 0.72);
        float3 col = mix(mix(ocean, teal, tide), mint, shimmer * 0.55);
        return half4(col, 0.96);
    }
}
"""

@Composable
fun rememberQsAgslConfig(): Pair<Boolean, Int> {
    val context = LocalContext.current
    val resolver = context.contentResolver
    var state by remember {
        mutableStateOf(
            (Settings.Secure.getInt(resolver, QS_AGSL_KEY, 1) == 1) to
                Settings.Secure.getInt(resolver, QS_AGSL_STYLE_KEY, 0)
        )
    }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                state = (Settings.Secure.getInt(resolver, QS_AGSL_KEY, 1) == 1) to
                    Settings.Secure.getInt(resolver, QS_AGSL_STYLE_KEY, 0)
            }
        }
        resolver.registerContentObserver(Settings.Secure.getUriFor(QS_AGSL_KEY), false, observer)
        resolver.registerContentObserver(Settings.Secure.getUriFor(QS_AGSL_STYLE_KEY), false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return state
}

fun Modifier.qsAgslGlowBorder(
    shape: Shape,
    strokeWidth: Dp = 3.dp,
): Modifier = composed {
    val (enabled, style) = rememberQsAgslConfig()
    if (!enabled) return@composed this

    val colors = MaterialTheme.colorScheme
    val c1 = colors.primary
    val c2 = colors.tertiary
    val c3 = colors.secondary

    val shader = remember { RuntimeShader(QS_MULTI_BORDER_AGSL) }
    val t by rememberInfiniteTransition(label = "QsAgsl").animateFloat(
        initialValue = 0f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing)),
        label = "t",
    )
    drawWithContent {
        drawContent()
        shader.setFloatUniform("uRes", size.width, size.height)
        shader.setFloatUniform("uTime", t)
        shader.setFloatUniform("uStyle", style.toFloat())
        shader.setFloatUniform("uC1", c1.red, c1.green, c1.blue)
        shader.setFloatUniform("uC2", c2.red, c2.green, c2.blue)
        shader.setFloatUniform("uC3", c3.red, c3.green, c3.blue)
        val outline = shape.createOutline(size, layoutDirection, this)
        drawOutline(outline, ShaderBrush(shader), style = Stroke(strokeWidth.toPx()))
    }
}

private var notifShader: RuntimeShader? = null
private val notifPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
    style = android.graphics.Paint.Style.STROKE
}
private val notifPath = android.graphics.Path()
private val notifRect = android.graphics.RectF()

fun drawNotificationAgslBorder(
    view: android.view.View,
    canvas: android.graphics.Canvas,
    bounds: android.graphics.Rect?,
    radii: FloatArray?,
) {
    if (bounds == null) return
    val ctx = view.context
    val resolver = ctx.contentResolver
    if (Settings.Secure.getInt(resolver, QS_AGSL_KEY, 1) != 1) return

    val w = bounds.width().toFloat()
    val h = bounds.height().toFloat()
    if (w <= 0f || h <= 0f) return

    val style = Settings.Secure.getInt(resolver, QS_AGSL_STYLE_KEY, 0)
    val shader = notifShader ?: RuntimeShader(QS_MULTI_BORDER_AGSL).also { notifShader = it }
    val t = ((android.os.SystemClock.uptimeMillis() % 3200L) / 1600f)

    val c1 = ctx.getColor(android.R.color.system_accent1_200)
    val c2 = ctx.getColor(android.R.color.system_accent3_200)
    val c3 = ctx.getColor(android.R.color.system_accent2_200)

    shader.setFloatUniform("uRes", w, h)
    shader.setFloatUniform("uTime", t)
    shader.setFloatUniform("uStyle", style.toFloat())
    shader.setFloatUniform("uC1", android.graphics.Color.red(c1) / 255f, android.graphics.Color.green(c1) / 255f, android.graphics.Color.blue(c1) / 255f)
    shader.setFloatUniform("uC2", android.graphics.Color.red(c2) / 255f, android.graphics.Color.green(c2) / 255f, android.graphics.Color.blue(c2) / 255f)
    shader.setFloatUniform("uC3", android.graphics.Color.red(c3) / 255f, android.graphics.Color.green(c3) / 255f, android.graphics.Color.blue(c3) / 255f)

    val density = ctx.resources.displayMetrics.density
    val stroke = 2.5f * density
    notifPaint.strokeWidth = stroke
    notifPaint.shader = shader

    val inset = stroke / 2f
    notifRect.set(
        bounds.left + inset,
        bounds.top + inset,
        bounds.right - inset,
        bounds.bottom - inset,
    )
    notifPath.reset()
    if (radii != null && radii.size == 8) {
        notifPath.addRoundRect(notifRect, radii, android.graphics.Path.Direction.CW)
    } else {
        val r = notifRect.height() / 2f
        notifPath.addRoundRect(notifRect, r, r, android.graphics.Path.Direction.CW)
    }
    canvas.drawPath(notifPath, notifPaint)
    view.postInvalidateOnAnimation()
}

private var cachedClockSettingsTime = 0L
private var cachedClockAgslEnabled = true
private var cachedClockAodEnabled = false
private var cachedClockAgslStyle = 0

fun drawClockBorderAgsl(
    context: android.content.Context,
    canvas: android.graphics.Canvas,
    bounds: android.graphics.Rect?,
    radii: FloatArray?,
    isDozing: Boolean,
    burnInSafe: Boolean = true,
) {
    if (bounds == null) return
    val nowMs = android.os.SystemClock.uptimeMillis()
    if (nowMs - cachedClockSettingsTime >= 1500L) {
        val resolver = context.contentResolver
        cachedClockAgslEnabled = android.provider.Settings.Secure.getInt(resolver, QS_AGSL_KEY, 1) == 1
        cachedClockAodEnabled = android.provider.Settings.Secure.getInt(resolver, "penguin_aod_border", 0) == 1
        cachedClockAgslStyle = android.provider.Settings.Secure.getInt(resolver, QS_AGSL_STYLE_KEY, 0)
        cachedClockSettingsTime = nowMs
    }
    if (!cachedClockAgslEnabled) return
    if (isDozing && burnInSafe && !cachedClockAodEnabled) return

    val w = bounds.width().toFloat()
    val h = bounds.height().toFloat()
    if (w <= 0f || h <= 0f) return

    val style = cachedClockAgslStyle
    val shader = notifShader ?: android.graphics.RuntimeShader(QS_MULTI_BORDER_AGSL).also { notifShader = it }
    val periodMs = if (isDozing) 12000L else 3200L
    val t = ((android.os.SystemClock.uptimeMillis() % periodMs) / (periodMs / 2f))

    val c1 = context.getColor(android.R.color.system_accent1_200)
    val c2 = context.getColor(android.R.color.system_accent3_200)
    val c3 = context.getColor(android.R.color.system_accent2_200)

    shader.setFloatUniform("uRes", w, h)
    shader.setFloatUniform("uTime", t)
    shader.setFloatUniform("uStyle", style.toFloat())
    shader.setFloatUniform(
        "uC1",
        android.graphics.Color.red(c1) / 255f,
        android.graphics.Color.green(c1) / 255f,
        android.graphics.Color.blue(c1) / 255f,
    )
    shader.setFloatUniform(
        "uC2",
        android.graphics.Color.red(c2) / 255f,
        android.graphics.Color.green(c2) / 255f,
        android.graphics.Color.blue(c2) / 255f,
    )
    shader.setFloatUniform(
        "uC3",
        android.graphics.Color.red(c3) / 255f,
        android.graphics.Color.green(c3) / 255f,
        android.graphics.Color.blue(c3) / 255f,
    )

    val density = context.resources.displayMetrics.density
    val stroke = if (isDozing) 1.25f * density else 2.5f * density
    val rect = android.graphics.RectF(
        bounds.left + stroke / 2f,
        bounds.top + stroke / 2f,
        bounds.right - stroke / 2f,
        bounds.bottom - stroke / 2f,
    )
    val path = android.graphics.Path().apply {
        if (radii != null && radii.size == 8) {
            addRoundRect(rect, radii, android.graphics.Path.Direction.CW)
        } else {
            val r = rect.height() / 2f
            addRoundRect(rect, r, r, android.graphics.Path.Direction.CW)
        }
    }

    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    paint.style = android.graphics.Paint.Style.STROKE
    paint.strokeWidth = stroke
    paint.shader = shader
    paint.alpha = if (isDozing) 64 else 255
    canvas.drawPath(path, paint)
}
