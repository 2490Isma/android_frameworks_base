#extension GL_OES_EGL_image_external : require

precision mediump float;
uniform samplerExternalOES texUnit;
uniform float opacity;
uniform float gamma;
uniform int animStyle;
uniform float level;
varying vec2 UV;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
}

void main()
{
    float p = clamp(1.0 - level, 0.0, 1.0);

    // 0: Default (AOSP)
    if (animStyle == 0) {
        vec4 color = texture2D(texUnit, UV);
        vec3 rgb = pow(color.rgb * opacity, vec3(gamma));
        gl_FragColor = vec4(rgb, 1.0);
        return;
    }

    // 1: CRT
    if (animStyle == 1) {
        vec2 uv = UV - 0.5;
        float sy = mix(1.0, 0.015, smoothstep(0.0, 0.65, p));
        float sx = mix(1.0, 0.005, smoothstep(0.55, 1.0, p));
        vec2 scaled = vec2(uv.x / max(sx, 0.001), uv.y / max(sy, 0.001)) + 0.5;
        if (scaled.x < 0.0 || scaled.x > 1.0 || scaled.y < 0.0 || scaled.y > 1.0) {
            float glow = exp(-abs(uv.y) * 90.0) * (1.0 - smoothstep(0.6, 1.0, p));
            gl_FragColor = vec4(vec3(glow * 0.9), 1.0);
            return;
        }
        vec3 col = texture2D(texUnit, scaled).rgb;
        float flash = smoothstep(0.4, 0.75, p) * (1.0 - smoothstep(0.75, 1.0, p));
        col += vec3(flash * 0.65);
        gl_FragColor = vec4(col * (1.0 - smoothstep(0.85, 1.0, p)), 1.0);
        return;
    }

    // 2: Blackhole
    if (animStyle == 2) {
        vec2 uv = UV - 0.5;
        float dist = length(uv);
        float angle = atan(uv.y, uv.x) + p * 5.0 * (1.0 - dist);
        float pull = dist * (1.0 + p * 2.4);
        vec2 swirl = vec2(cos(angle), sin(angle)) * pull + 0.5;
        float hole = smoothstep(p * 0.75, p * 0.75 + 0.08, dist);
        vec3 col = (swirl.x >= 0.0 && swirl.x <= 1.0 && swirl.y >= 0.0 && swirl.y <= 1.0)
            ? texture2D(texUnit, swirl).rgb : vec3(0.0);
        gl_FragColor = vec4(col * hole * (1.0 - p * 0.7), 1.0);
        return;
    }

    // 3: Ember
    if (animStyle == 3) {
        float n = hash(floor(UV * 60.0)) * 0.35 + (1.0 - UV.y) * 0.65;
        float edge = p * 1.25;
        vec3 col = texture2D(texUnit, UV).rgb;
        if (n < edge - 0.08) {
            gl_FragColor = vec4(0.0, 0.0, 0.0, 1.0);
            return;
        }
        float burn = smoothstep(edge - 0.08, edge, n) * (1.0 - smoothstep(edge, edge + 0.08, n));
        vec3 ember = vec3(1.0, 0.38, 0.05) * burn * 2.2;
        gl_FragColor = vec4(col * (1.0 - p * 0.4) + ember, 1.0);
        return;
    }

    // 4: Glitch
    if (animStyle == 4) {
        float band = floor(UV.y * 28.0);
        float shift = (hash(vec2(band, floor(p * 24.0))) - 0.5) * 0.22 * p;
        float r = texture2D(texUnit, clamp(UV + vec2(shift + 0.02 * p, 0.0), 0.0, 1.0)).r;
        float g = texture2D(texUnit, clamp(UV + vec2(shift, 0.0), 0.0, 1.0)).g;
        float b = texture2D(texUnit, clamp(UV + vec2(shift - 0.02 * p, 0.0), 0.0, 1.0)).b;
        float cut = step(p * 1.1, hash(vec2(band, 3.7)) + 0.15);
        gl_FragColor = vec4(vec3(r, g, b) * cut * (1.0 - p * 0.6), 1.0);
        return;
    }

    // 5: Melt
    if (animStyle == 5) {
        float colNoise = hash(vec2(floor(UV.x * 45.0), 1.0));
        float drop = p * p * (0.6 + colNoise * 1.2);
        vec2 uv = vec2(UV.x, UV.y - drop);
        if (uv.y < 0.0) {
            gl_FragColor = vec4(0.0, 0.0, 0.0, 1.0);
            return;
        }
        vec3 col = texture2D(texUnit, uv).rgb * (1.0 - p * 0.85);
        gl_FragColor = vec4(col, 1.0);
        return;
    }

    // 6: Warp
    if (animStyle == 6) {
        vec2 uv = UV - 0.5;
        float zoom = 1.0 + p * p * 6.0;
        vec2 z = uv / zoom + 0.5;
        vec3 col = texture2D(texUnit, clamp(z, 0.0, 1.0)).rgb;
        float vignette = 1.0 - smoothstep(0.2, 0.85, length(uv) * (1.0 + p * 2.0));
        gl_FragColor = vec4(col * vignette * (1.0 - p), 1.0);
        return;
    }

    // 7: Iris
    vec2 uv = UV - 0.5;
    float radius = (1.0 - p) * 0.78;
    float mask = 1.0 - smoothstep(radius - 0.03, radius, length(uv));
    vec3 col = texture2D(texUnit, UV).rgb * mask;
    gl_FragColor = vec4(col, 1.0);
}
