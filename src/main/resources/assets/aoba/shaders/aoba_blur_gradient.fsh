#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};
layout(std140) uniform AobaShaderParams {
    float Time;
    vec2 Resolution;
    vec4 StartColor;
    vec4 EndColor;
    float Radius;
    float Quality;
    float Angle;
};

uniform sampler2D Sampler0; // game framebuffer

layout(location = 0) in vec2 localUV;

layout(location = 0) out vec4 fragColor;

void main() {
    vec4 startColor = StartColor;
    vec4 endColor = EndColor;
    float radius = max(Radius, 0.0);
    float quality = max(Quality, 1.0);
    float angle = radians(Angle);

    vec2 texSize = vec2(textureSize(Sampler0, 0));
    vec2 screenUV = gl_FragCoord.xy / Resolution;

    vec3 color = texture(Sampler0, screenUV).rgb;
    float total = 1.0;
    int steps = int(clamp(ceil(radius / quality), 0.0, 3.0));
    for (int x = -steps; x <= steps; ++x) {
        for (int y = -steps; y <= steps; ++y) {
            if (x == 0 && y == 0) continue;
            vec2 direction = vec2(x, y) / (float(steps) + 0.5);
            float weight = 1.0 - length(direction);
            if (weight <= 0.0) continue;
            color += texture(Sampler0, screenUV + direction * radius / texSize).rgb * weight;
            total += weight;
        }
    }

    color /= total;

    // Compute gradient tint based on local UV coordinates and angle.
    vec2 dir = vec2(cos(angle), sin(angle));
    float t = dot(localUV - 0.5, dir) + 0.5;
    t = clamp(t, 0.0, 1.0);
    vec4 tint = mix(startColor, endColor, t);

    color *= tint.rgb;
    vec4 result = vec4(color, tint.a) * ColorModulator;
    fragColor = vec4(result.rgb * result.a, result.a);
}
