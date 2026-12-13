#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

// Texture coordinates, and 1 for the preview picture, which is opaque whatever its alpha, or 0 for the screen image.
layout(location = 0) in vec3 data;

layout(location = 0) out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, data.xy);
    // The screen image is uploaded as ARGB ints, which are the bytes B, G, R, A.
    if (data.z < 0.5) {
        color = color.bgra;
    }
    fragColor = vec4(color.rgb, max(color.a, data.z));
}
