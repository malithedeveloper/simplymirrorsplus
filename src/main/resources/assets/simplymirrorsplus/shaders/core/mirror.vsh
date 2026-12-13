#version 330
#extension GL_ARB_separate_shader_objects : require

// Positions arrive already projected; the mirror code works out clip space on the CPU for every backend.
layout(location = 0) in vec4 Clip;
layout(location = 1) in vec3 Data;

layout(location = 0) out vec3 data;

void main() {
    gl_Position = Clip;
    data = Data;
}
