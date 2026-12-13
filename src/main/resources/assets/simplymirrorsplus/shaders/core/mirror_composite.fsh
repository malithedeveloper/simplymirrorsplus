#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

// The reflection's clip position: x, y and w.
layout(location = 0) in vec3 data;

layout(location = 0) out vec4 fragColor;

void main() {
    fragColor = vec4(texture(Sampler0, data.xy / data.z * 0.5 + 0.5).rgb, 1.0);
}
