#version 150

uniform vec4 ColorModulator;
uniform vec2 RectSize;
uniform float Radius;
uniform float Padding;
uniform float BorderThickness;
uniform float Smoothness;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

float roundedSdf(vec2 point, vec2 size, float radius) {
    vec2 halfSize = size * 0.5;
    vec2 centered = point - halfSize;
    vec2 q = abs(centered) - halfSize + radius;
    return length(max(q, vec2(0.0))) + min(max(q.x, q.y), 0.0) - radius;
}

float edgeCoverage(float distance) {
    return 1.0 - smoothstep(0.0, max(Smoothness, 0.01), distance);
}

void main() {
    vec2 drawSize = RectSize + vec2(Padding * 2.0);
    vec2 point = texCoord0 * drawSize - vec2(Padding);

    float outerAlpha = edgeCoverage(roundedSdf(point, RectSize, Radius));
    float alpha = outerAlpha;

    if (BorderThickness >= 0.0) {
        vec2 innerSize = RectSize - vec2(BorderThickness * 2.0);
        float innerAlpha = 0.0;

        if (innerSize.x > 0.0 && innerSize.y > 0.0) {
            innerAlpha = edgeCoverage(roundedSdf(point - vec2(BorderThickness), innerSize, max(Radius - BorderThickness, 0.0)));
        }

        alpha = outerAlpha * (1.0 - innerAlpha);
    }

    vec4 color = vertexColor * ColorModulator;
    color.a *= alpha;

    if (color.a <= 0.001) {
        discard;
    }

    fragColor = color;
}
