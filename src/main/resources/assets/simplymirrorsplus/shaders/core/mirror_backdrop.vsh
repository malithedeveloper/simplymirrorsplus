#version 330
#extension GL_ARB_separate_shader_objects : require

#include <simplymirrorsplus:mirror_backdrop.glsl>

// A corner: its place in the world from the eye, in blocks along the mirror, from -1 to 1 across the mirror,
// and the mirror's proportions.
layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 Tile;
layout(location = 2) in vec2 Place;
layout(location = 3) in vec2 Fit;

layout(location = 0) out vec2 tile;
layout(location = 1) out vec2 place;
layout(location = 2) out vec2 fit;
layout(location = 3) out vec4 clip;

void main() {
    vec4 p = Project * vec4(Position, 1.0);
    tile = Tile;
    place = Place;
    fit = Fit;
    clip = p;
    // The depth is set by hand: the mirror lies on the reflection's near plane, and the backdrop belongs behind everything.
    gl_Position = vec4(p.xy, Settings.z * p.w, p.w);
}
