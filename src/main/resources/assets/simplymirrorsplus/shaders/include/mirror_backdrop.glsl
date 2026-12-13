#ifndef SIMPLYMIRRORSPLUS_MIRROR_BACKDROP_GLSL
#define SIMPLYMIRRORSPLUS_MIRROR_BACKDROP_GLSL

// Filled by PipelineMirrors.backdrop; see GlMirrorBackdrop for the OpenGL version of the same drawing.
layout(std140) uniform MirrorBackdrop {
    mat4 Project;
    mat4 Unproject;
    vec4 Sprite;
    vec4 Color;
    vec4 Color2;
    // Angle in radians, time as a fraction of a cycle, the depth to draw at.
    vec4 Settings;
    // Kind, motion, radial.
    ivec4 Modes;
};

#endif
