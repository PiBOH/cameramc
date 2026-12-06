#version 330

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform ColorGrade {
    vec3 Mul;
    vec3 Add;
    float Saturation;
    float Contrast;
};

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec4 InTexel = texture(InSampler, texCoord);

    vec3 RGB = InTexel.rgb * Mul + Add;

    vec3 Gray = vec3(0.3, 0.59, 0.11);
    float Luma = dot(RGB, Gray);
    vec3 Chroma = RGB - Luma;
    RGB = (Chroma * Saturation) + Luma;

    RGB = (RGB - 0.5) * Contrast + 0.5;

    fragColor = vec4(RGB, 1.0);
}
