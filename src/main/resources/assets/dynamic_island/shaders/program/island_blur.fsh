#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 InSize;
uniform vec4 IslandBounds;
uniform vec4 DockLeftBounds;
uniform vec4 DockCenterBounds;
uniform vec4 DockRightBounds;
uniform vec2 ScreenSize;
uniform float BlurRadius;
uniform float CornerRadius;
uniform float RingInset;
uniform float DisplacementScale;
uniform vec2 BlurDirection;
uniform float LensAmount;

in vec2 texCoord;

out vec4 fragColor;

float roundedRectSdf(vec2 pixel, vec4 bounds, float radius) {
	if (bounds.z <= 1.0 || bounds.w <= 1.0) {
		return 100000.0;
	}

	vec2 halfSize = max(bounds.zw * 0.5, vec2(1.0));
	float r = min(radius, min(halfSize.x, halfSize.y));
	vec2 p = pixel - (bounds.xy + halfSize);
	vec2 q = abs(p) - (halfSize - vec2(r));
	return length(max(q, vec2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

float roundedMask(vec2 pixel, vec4 bounds, float radius) {
	float sdf = roundedRectSdf(pixel, bounds, radius);
	float feather = max(1.0, fwidth(sdf) * 1.25);
	return 1.0 - smoothstep(0.0, feather, sdf);
}

vec4 insetBounds(vec4 bounds, float inset) {
	return vec4(bounds.xy + vec2(inset), max(bounds.zw - vec2(inset * 2.0), vec2(0.0)));
}

float shapeOuterMask(vec2 pixel, vec4 bounds) {
	return roundedMask(pixel, bounds, CornerRadius);
}

float shapeInnerMask(vec2 pixel, vec4 bounds) {
	return roundedMask(pixel, insetBounds(bounds, RingInset), max(1.0, CornerRadius - RingInset));
}

float shapeRingMask(vec2 pixel, vec4 bounds) {
	float sdf = roundedRectSdf(pixel, bounds, CornerRadius);
	float insideDistance = max(-sdf, 0.0);
	float edgeBand = 1.0 - smoothstep(0.0, RingInset, insideDistance);
	return shapeOuterMask(pixel, bounds) * edgeBand;
}

float allOuterMasks(vec2 pixel) {
	float mask = shapeOuterMask(pixel, IslandBounds);
	mask = max(mask, shapeOuterMask(pixel, DockLeftBounds));
	mask = max(mask, shapeOuterMask(pixel, DockCenterBounds));
	mask = max(mask, shapeOuterMask(pixel, DockRightBounds));
	return mask;
}

float allInnerMasks(vec2 pixel) {
	float mask = shapeInnerMask(pixel, IslandBounds);
	mask = max(mask, shapeInnerMask(pixel, DockLeftBounds));
	mask = max(mask, shapeInnerMask(pixel, DockCenterBounds));
	mask = max(mask, shapeInnerMask(pixel, DockRightBounds));
	return mask;
}

float allRingMasks(vec2 pixel) {
	float mask = shapeRingMask(pixel, IslandBounds);
	mask = max(mask, shapeRingMask(pixel, DockLeftBounds));
	mask = max(mask, shapeRingMask(pixel, DockCenterBounds));
	mask = max(mask, shapeRingMask(pixel, DockRightBounds));
	return mask;
}

vec2 lensDisplacement(vec2 pixel, vec4 bounds) {
	if (bounds.z <= 1.0 || bounds.w <= 1.0) {
		return vec2(0.0);
	}

	float sdf = roundedRectSdf(pixel, bounds, CornerRadius);
	float insideDistance = max(-sdf, 0.0);
	float band = shapeOuterMask(pixel, bounds) * (1.0 - smoothstep(0.0, RingInset, insideDistance));
	if (band <= 0.001) {
		return vec2(0.0);
	}

	float eps = 1.0;
	vec2 normal = normalize(vec2(
		roundedRectSdf(pixel + vec2(eps, 0.0), bounds, CornerRadius) - roundedRectSdf(pixel - vec2(eps, 0.0), bounds, CornerRadius),
		roundedRectSdf(pixel + vec2(0.0, eps), bounds, CornerRadius) - roundedRectSdf(pixel - vec2(0.0, eps), bounds, CornerRadius)
	));
	vec2 center = bounds.xy + bounds.zw * 0.5;
	vec2 tangentBias = vec2(-(pixel.y - center.y), pixel.x - center.x) / max(length(bounds.zw), 1.0);
	return (normal * 0.82 + tangentBias * 0.18) * DisplacementScale * band / InSize;
}

vec2 allLensDisplacement(vec2 pixel) {
	vec2 offset = lensDisplacement(pixel, IslandBounds);
	offset += lensDisplacement(pixel, DockLeftBounds);
	offset += lensDisplacement(pixel, DockCenterBounds);
	offset += lensDisplacement(pixel, DockRightBounds);
	return offset;
}

vec4 sampleDiffuse(vec2 uv) {
	return texture(DiffuseSampler, clamp(uv, vec2(0.0), vec2(1.0)));
}

vec4 gaussianBlur(vec2 uv, float radius) {
	vec2 texel = BlurDirection / InSize;
	float r = max(radius, 1.0);

	vec4 color = sampleDiffuse(uv) * 0.227027;
	color += sampleDiffuse(uv + texel * ( 1.384615 * r)) * 0.316216;
	color += sampleDiffuse(uv + texel * (-1.384615 * r)) * 0.316216;
	color += sampleDiffuse(uv + texel * ( 3.230769 * r)) * 0.070270;
	color += sampleDiffuse(uv + texel * (-3.230769 * r)) * 0.070270;
	return color;
}

void main() {
	vec4 original = sampleDiffuse(texCoord);
	vec2 pixel = vec2(gl_FragCoord.x, ScreenSize.y - gl_FragCoord.y);
	float outerMask = allOuterMasks(pixel);

	if (outerMask <= 0.001) {
		fragColor = original;
		return;
	}

	float innerMask = allInnerMasks(pixel);
	float ringMask = allRingMasks(pixel);
	vec2 backdropUv = texCoord + allLensDisplacement(pixel) * LensAmount;
	vec4 blurred = gaussianBlur(backdropUv, BlurRadius);
	float blurMix = clamp(innerMask + ringMask * 0.82, 0.0, 1.0);
	vec3 glass = mix(original.rgb, blurred.rgb, blurMix);
	fragColor = vec4(glass, original.a);
}
