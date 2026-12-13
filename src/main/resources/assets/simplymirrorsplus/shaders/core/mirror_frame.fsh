#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

// Atlas coordinates and the light where the mirror stands.
layout(location = 0) in vec3 data;

layout(location = 0) out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, data.xy);
    if (color.a < 0.1) {
        discard;
    }
    fragColor = vec4(color.rgb * data.z, 1.0);
}
