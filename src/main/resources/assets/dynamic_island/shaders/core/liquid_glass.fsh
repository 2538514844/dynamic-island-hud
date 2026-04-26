#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float UseBackdrop;
uniform vec2 ScreenSize;
uniform vec2 GuiScale;
uniform vec2 RectSize;
uniform float Radius;
uniform float Padding;
uniform float RingInset;
uniform float BlurRadius;
uniform float DisplacementScale;
uniform float LensStrength;
uniform float GlassOpacity;
uniform float HighlightStrength;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

float roundedSdf(vec2 point, vec2 size, float radius) {
    vec2 halfSize = size * 0.5;
    vec2 centered = point - halfSize;
    vec2 q = abs(centered) - halfSize + radius;
    return length(max(q, vec2(0.0))) + min(max(q.x, q.y), 0.0) - radius;
}

float coverage(float distance) {
    float feather = max(1.0, fwidth(distance) * 1.45);
    return 1.0 - smoothstep(0.0, feather, distance);
}

float liquidSmoothStep(float a, float b, float value) {
    float t = clamp((value - a) / (b - a), 0.0, 1.0);
    return t * t * (3.0 - 2.0 * t);
}

float liquidLensSdf(vec2 localUv) {
    vec2 p = localUv - vec2(0.5);
    vec2 q = abs(p) - vec2(0.30, 0.20) + vec2(0.60);
    return min(max(q.x, q.y), 0.0) + length(max(q, vec2(0.0))) - 0.60;
}

vec2 limitVector(vec2 value, float limit) {
    float len = length(value);
    if (len <= limit || len <= 0.0001) {
        return value;
    }
    return value * (limit / len);
}

vec2 shudingLiquidGlassWarp(vec2 localUv) {
    vec2 p = localUv - vec2(0.5);
    float distanceToEdge = liquidLensSdf(localUv);
    float displacement = liquidSmoothStep(0.8, 0.0, distanceToEdge - 0.15);
    float scaled = liquidSmoothStep(0.0, 1.0, displacement);
    return p * scaled + vec2(0.5);
}

float shudingLiquidGlassWeight(vec2 localUv) {
    vec2 warped = shudingLiquidGlassWarp(localUv);
    vec2 delta = warped - localUv;
    return clamp(length(delta) * 3.35, 0.0, 1.0);
}

vec3 gradeLiquidBackdrop(vec3 color) {
    float luma = dot(color, vec3(0.2126, 0.7152, 0.0722));
    color = mix(vec3(luma), color, 1.08);
    color = (color - vec3(0.5)) * 1.14 + vec3(0.5);
    return color * 1.035;
}

vec2 sdfNormal(vec2 point, vec2 size, float radius) {
    float eps = 1.0;
    vec2 gradient = vec2(
        roundedSdf(point + vec2(eps, 0.0), size, radius) - roundedSdf(point - vec2(eps, 0.0), size, radius),
        roundedSdf(point + vec2(0.0, eps), size, radius) - roundedSdf(point - vec2(0.0, eps), size, radius)
    );
    float len = length(gradient);
    if (len <= 0.0001) {
        return vec2(0.0, -1.0);
    }
    return gradient / len;
}

vec4 sampleBackdrop(vec2 uv) {
    return texture(Sampler0, clamp(uv, vec2(0.0), vec2(1.0)));
}

vec4 gaussianBlurBackdrop(vec2 uv, float radius) {
    vec2 texel = 1.0 / ScreenSize;
    float r = max(radius, 0.5);
    vec2 nearAxis = texel * r * 1.15;
    vec2 farAxis = texel * r * 2.35;
    vec2 nearDiag = texel * r * 0.82;
    vec2 farDiag = texel * r * 1.66;

    vec4 color = sampleBackdrop(uv) * 0.204;
    color += sampleBackdrop(uv + vec2( nearAxis.x, 0.0)) * 0.088;
    color += sampleBackdrop(uv + vec2(-nearAxis.x, 0.0)) * 0.088;
    color += sampleBackdrop(uv + vec2(0.0,  nearAxis.y)) * 0.088;
    color += sampleBackdrop(uv + vec2(0.0, -nearAxis.y)) * 0.088;

    color += sampleBackdrop(uv + vec2( nearDiag.x,  nearDiag.y)) * 0.061;
    color += sampleBackdrop(uv + vec2(-nearDiag.x,  nearDiag.y)) * 0.061;
    color += sampleBackdrop(uv + vec2( nearDiag.x, -nearDiag.y)) * 0.061;
    color += sampleBackdrop(uv + vec2(-nearDiag.x, -nearDiag.y)) * 0.061;

    color += sampleBackdrop(uv + vec2( farAxis.x, 0.0)) * 0.032;
    color += sampleBackdrop(uv + vec2(-farAxis.x, 0.0)) * 0.032;
    color += sampleBackdrop(uv + vec2(0.0,  farAxis.y)) * 0.032;
    color += sampleBackdrop(uv + vec2(0.0, -farAxis.y)) * 0.032;

    color += sampleBackdrop(uv + vec2( farDiag.x,  farDiag.y)) * 0.018;
    color += sampleBackdrop(uv + vec2(-farDiag.x,  farDiag.y)) * 0.018;
    color += sampleBackdrop(uv + vec2( farDiag.x, -farDiag.y)) * 0.018;
    color += sampleBackdrop(uv + vec2(-farDiag.x, -farDiag.y)) * 0.018;
    return color;
}

void main() {
    vec2 drawSize = RectSize + vec2(Padding * 2.0);
    vec2 point = texCoord0 * drawSize - vec2(Padding);
    float sdf = roundedSdf(point, RectSize, Radius);
    float outerMask = coverage(sdf);
    float outsideBulge = (1.0 - smoothstep(0.0, Padding * 0.72, sdf)) * smoothstep(0.0, max(fwidth(sdf), 0.8), sdf);
    float materialMask = max(outerMask, outsideBulge * 0.55);

    if (materialMask <= 0.001) {
        discard;
    }

    float insideDistance = max(-sdf, 0.0);
    float edgeMask = max(outerMask * (1.0 - smoothstep(0.0, RingInset, insideDistance)), outsideBulge * 0.82);
    vec2 normal = sdfNormal(point, RectSize, Radius);

    vec2 backdropUv = gl_FragCoord.xy / ScreenSize;
    vec2 localUv = clamp(point / RectSize, vec2(0.0), vec2(1.0));
    vec2 warpedLocalUv = shudingLiquidGlassWarp(localUv);
    float browserWarpWeight = shudingLiquidGlassWeight(localUv);
    float edgeLimiter = 1.0 - smoothstep(0.0, max(RingInset * 3.2, min(RectSize.y * 0.48, 34.0)), insideDistance);
    float refractionMask = clamp(max(browserWarpWeight * edgeLimiter, edgeMask * 0.22), 0.0, 1.0);
    vec2 sourcePullGui = (warpedLocalUv - localUv) * RectSize * LensStrength;
    vec2 edgeBulgeGui = (vec2(0.5) - localUv) * RectSize * 0.045 * edgeLimiter;
    vec2 pullGui = limitVector(sourcePullGui + edgeBulgeGui, DisplacementScale) * refractionMask;
    vec2 edgeOffset = vec2(pullGui.x, -pullGui.y) * GuiScale / ScreenSize;
    vec2 edgeRefractUv = backdropUv + edgeOffset;

    float rimLight = pow(max(dot(normal, normalize(vec2(-0.42, -0.91))), 0.0), 2.2) * edgeMask;

    if (UseBackdrop < 0.5) {
        vec3 solid = vertexColor.rgb * ColorModulator.rgb;
        solid += vec3(0.18, 0.18, 0.18) * rimLight * HighlightStrength;
        float alpha = materialMask * vertexColor.a * ColorModulator.a;
        fragColor = vec4(clamp(solid, vec3(0.0), vec3(1.0)), alpha);
        return;
    }

    vec3 centerBlur = gradeLiquidBackdrop(gaussianBlurBackdrop(backdropUv, BlurRadius).rgb);
    vec3 edgeGlass = mix(sampleBackdrop(edgeRefractUv).rgb, gaussianBlurBackdrop(edgeRefractUv, BlurRadius * 0.62).rgb, 0.22);
    edgeGlass = gradeLiquidBackdrop(edgeGlass);

    float tintAmount = clamp(vertexColor.a * GlassOpacity, 0.0, 0.65);
    vec3 tint = vertexColor.rgb * ColorModulator.rgb;
    vec3 glass = mix(centerBlur, edgeGlass, refractionMask);
    glass = mix(glass, tint, tintAmount);

    glass += vec3(0.16, 0.17, 0.18) * rimLight * HighlightStrength;

    fragColor = vec4(clamp(glass, vec3(0.0), vec3(1.0)), materialMask);
}
