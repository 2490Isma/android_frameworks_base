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
        float sweepPos = fract(t * 0.5) * 2.4 - 0.7;
        float dist = abs((uv.x * 0.7 + uv.y * 0.7) - sweepPos);
        float beam = smoothstep(0.32, 0.0, dist);
        float3 baseCol = float3(0.55, 0.72, 0.92) * 0.35;
        float3 highlight = float3(0.95, 0.98, 1.0) * pow(max(0.0001, beam), 1.6);
        return half4(clamp(baseCol + highlight, 0.0, 1.0), clamp(0.28 + beam * 0.72, 0.0, 1.0));
    } else if (uStyle < 4.5) {
        // 4: Doble Cometa (dos haces opuestos suaves)
        float a1 = pow(max(0.0001, 0.5 + 0.5 * sin(ang + t)), 4.0);
        float a2 = pow(max(0.0001, 0.5 + 0.5 * sin(ang + t + 3.14159)), 4.0);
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
    } else if (uStyle < 7.5) {
        // 7: Marea Oceánica
        float tide = 0.5 + 0.5 * sin(uv.x * 3.0 + uv.y * 2.0 - t);
        float shimmer = 0.5 + 0.5 * cos(uv.x * 6.0 - t * 1.4);
        float3 ocean = float3(0.04, 0.32, 0.78);
        float3 teal = float3(0.02, 0.76, 0.72);
        float3 mint = float3(0.35, 0.95, 0.75);
        float3 col = mix(mix(ocean, teal, tide), mint, shimmer * 0.55);
        return half4(col, 0.96);
    } else if (uStyle < 8.5) {
        // 8: Doble Marco Pulsante
        float pulse = 0.65 + 0.35 * sin(t * 1.5);
        float ring = 0.5 + 0.5 * cos(ang * 2.0 - t);
        float3 col = mix(uC1, uC2, ring) * pulse;
        return half4(clamp(col, 0.0, 1.0), 0.96);
    } else if (uStyle < 9.5) {
        // 9: Vórtice Neón
        float v = 0.5 + 0.5 * sin(ang * 4.0 - t * 3.2 + (uv.x + uv.y) * 3.0);
        float3 c1 = float3(0.0, 1.0, 0.92);
        float3 c2 = float3(1.0, 0.05, 0.72);
        float3 c3 = float3(0.25, 0.1, 1.0);
        float3 col = mix(mix(c3, c2, v), c1, smoothstep(0.6, 1.0, v));
        return half4(col, 0.99);
    } else if (uStyle < 10.5) {
        // 10: Pulso Láser
        float pulse = pow(0.5 + 0.5 * sin(ang * 3.0 - t * 3.6), 3.0);
        float3 cA = float3(1.0, 0.08, 0.35);
        float3 cB = float3(0.05, 0.95, 1.0);
        float3 col = mix(cA, cB, 0.5 + 0.5 * cos(t * 2.0)) * (0.55 + 0.45 * pulse) + float3(0.95) * pulse * 0.55;
        return half4(clamp(col, 0.0, 1.0), 0.99);
    } else if (uStyle < 11.5) {
        // 11: Respiración Croma (Conservado)
        float breath = 0.55 + 0.45 * sin(t * 1.2 + uv.y * 2.0);
        float3 col = mix(uC1, uC3, 0.5 + 0.5 * sin(uv.x * 3.14159 - t)) * breath;
        return half4(clamp(col, 0.0, 1.0), clamp(0.5 + 0.5 * breath, 0.0, 1.0));
    } else if (uStyle < 12.5) {
        // 12: Plasma Violeta
        float w = 0.5 + 0.5 * sin(uv.x * 6.0 + t * 2.0) * cos(uv.y * 6.0 - t * 1.6);
        float3 deep = float3(0.28, 0.02, 0.72);
        float3 magenta = float3(0.95, 0.12, 0.85);
        float3 elec = float3(0.25, 0.75, 1.0);
        float3 col = mix(mix(deep, magenta, w), elec, pow(w, 2.5));
        return half4(col, 0.98);
    } else if (uStyle < 13.5) {
        // 13: Tóxico Radioactivo
        float rad = 0.5 + 0.5 * sin(ang * 3.0 - t * 2.6);
        float3 darkG = float3(0.02, 0.28, 0.05);
        float3 acid = float3(0.22, 1.0, 0.08);
        float3 lime = float3(0.75, 1.0, 0.25);
        float3 col = mix(mix(darkG, acid, rad), lime, smoothstep(0.75, 1.0, rad));
        return half4(col, 0.98);
    } else if (uStyle < 14.5) {
        // 14: Destello Diagonal Rítmico (Conservado)
        float diag = fract((uv.x * 0.6 + uv.y * 0.8) - t * 0.6);
        float flash = pow(max(0.0001, max(0.0, 1.0 - abs(diag - 0.5) * 4.0)), 2.0);
        float3 col = mix(uC1, float3(1.0), flash * 0.75);
        return half4(clamp(col, 0.0, 1.0), clamp(0.4 + flash * 0.6, 0.0, 1.0));
    } else if (uStyle < 15.5) {
        // 15: Láser Carmesí
        float beam = smoothstep(0.25, 0.0, abs(fract((ang / 6.28318) - t * 0.55) - 0.5));
        float3 crimson = float3(0.75, 0.0, 0.12);
        float3 hot = float3(1.0, 0.15, 0.25);
        float3 col = mix(crimson, hot, beam) + float3(1.0, 0.85, 0.85) * pow(beam, 3.0);
        return half4(clamp(col, 0.0, 1.0), 0.98);
    } else if (uStyle < 16.5) {
        // 16: Arcoíris Turbo
        float ph = ang * 2.0 + t * 2.6;
        float3 rgb = 0.55 + 0.45 * float3(sin(ph), sin(ph + 2.094), sin(ph + 4.188));
        return half4(clamp(rgb * 1.15, 0.0, 1.0), 0.98);
    } else if (uStyle < 17.5) {
        // 17: Pulso Esmeralda
        float p = 0.5 + 0.5 * sin(ang * 2.0 + t * 2.5);
        float glint = pow(max(0.0, sin(uv.x * 8.0 - t * 3.0)), 4.0);
        float3 jade = float3(0.0, 0.55, 0.35);
        float3 emer = float3(0.05, 1.0, 0.58);
        float3 col = mix(jade, emer, p) + float3(0.8, 1.0, 0.92) * glint * 0.65;
        return half4(clamp(col, 0.0, 1.0), 0.99);
    } else if (uStyle < 18.5) {
        // 18: Fusión Magma-Cian
        float split = 0.5 + 0.5 * sin(ang * 2.0 - t * 2.2);
        float3 magma = float3(1.0, 0.25, 0.02);
        float3 cian = float3(0.0, 0.88, 1.0);
        float3 core = float3(1.0, 0.95, 0.75);
        float edge = pow(1.0 - abs(split - 0.5) * 2.0, 3.0);
        float3 col = mix(magma, cian, split) + core * edge * 0.45;
        return half4(clamp(col, 0.0, 1.0), 0.99);
    } else if (uStyle < 19.5) {
        // 19: Fuego Solar
        float wave = 0.5 + 0.5 * sin((uv.x + uv.y) * 6.0 - t * 2.6);
        float3 deepR = float3(0.75, 0.05, 0.02);
        float3 sunO = float3(1.0, 0.52, 0.0);
        float3 sunY = float3(1.0, 0.95, 0.25);
        float3 col = mix(mix(deepR, sunO, wave), sunY, pow(wave, 2.5));
        return half4(clamp(col * 1.1, 0.0, 1.0), 0.99);
    } else if (uStyle < 20.5) {
        // 20: Onda Vaporwave
        float w = 0.5 + 0.5 * sin(uv.x * 5.0 + uv.y * 4.0 - t * 2.2);
        float3 pink = float3(1.0, 0.35, 0.78);
        float3 violet = float3(0.55, 0.2, 1.0);
        float3 sky = float3(0.15, 0.85, 1.0);
        float3 col = mix(mix(violet, pink, w), sky, 0.5 + 0.5 * cos(ang + t * 1.8));
        return half4(col, 0.99);
    } else if (uStyle < 21.5) {
        // 21: Destello Diamante
        float spark = pow(0.5 + 0.5 * sin(ang * 6.0 + t * 4.0), 6.0);
        float sweep = 0.5 + 0.5 * cos((uv.x - uv.y) * 7.0 - t * 2.6);
        float3 base = mix(float3(0.35, 0.62, 1.0), float3(0.85, 0.92, 1.0), sweep);
        float3 col = base + float3(1.0, 1.0, 1.0) * spark * 0.9;
        return half4(clamp(col, 0.0, 1.0), 0.99);
    } else if (uStyle < 22.5) {
        // 22: Nebulosa Galáctica
        float neb = 0.5 + 0.5 * sin(uv.x * 4.0 + t * 1.4) * cos(uv.y * 4.0 - t * 1.1);
        float3 indigo = float3(0.14, 0.05, 0.48);
        float3 cosmic = float3(0.88, 0.15, 0.72);
        float3 star = float3(0.2, 0.72, 1.0);
        float3 col = mix(mix(indigo, cosmic, neb), star, 0.5 + 0.5 * sin(ang + t));
        return half4(col, 0.98);
    } else {
        // 23: Supernova RGB
        float ph = ang * 3.0 - t * 3.0;
        float burst = 0.65 + 0.35 * sin(t * 3.2);
        float3 col = (0.5 + 0.5 * float3(sin(ph), sin(ph + 2.094), sin(ph + 4.188))) * burst + float3(0.25) * pow(burst, 4.0);
        return half4(clamp(col * 1.15, 0.0, 1.0), 0.99);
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

    val ctx = LocalContext.current
    val widthDp = remember(style) {
        (Settings.Secure.getInt(ctx.contentResolver, "qs_agsl_border_width", 30) / 10f).coerceIn(1.5f, 5.0f).dp
    }
    val speedFactor = remember(style) {
        (Settings.Secure.getInt(ctx.contentResolver, "qs_agsl_anim_speed", 10) / 10f).coerceIn(0.5f, 2.5f)
    }
    val effectiveStroke = if (strokeWidth != 3.dp) strokeWidth else widthDp
    val durationMs = (3200f / speedFactor).toInt().coerceIn(1200, 6400)

    val colors = MaterialTheme.colorScheme
    val c1 = colors.primary
    val c2 = colors.tertiary
    val c3 = colors.secondary

    val shader = remember { RuntimeShader(QS_MULTI_BORDER_AGSL) }
    val t by rememberInfiniteTransition(label = "QsAgsl").animateFloat(
        initialValue = 0f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(durationMs, easing = LinearEasing)),
        label = "t",
    )
    drawWithContent {
        drawContent()
        val strokePx = effectiveStroke.toPx()
        shader.setFloatUniform("uRes", size.width, size.height)
        shader.setFloatUniform("uTime", t)
        shader.setFloatUniform("uStyle", style.toFloat())
        shader.setFloatUniform("uC1", c1.red, c1.green, c1.blue)
        shader.setFloatUniform("uC2", c2.red, c2.green, c2.blue)
        shader.setFloatUniform("uC3", c3.red, c3.green, c3.blue)
        val outline = shape.createOutline(size, layoutDirection, this)
        drawOutline(outline, ShaderBrush(shader), style = Stroke(strokePx))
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

fun drawFooterAgslBorder(
    view: android.view.View,
    canvas: android.graphics.Canvas,
    bounds: android.graphics.Rect?,
    radii: FloatArray?,
) {
    drawNotificationAgslBorder(view, canvas, bounds, radii)
}
