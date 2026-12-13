#version 330
#extension GL_ARB_separate_shader_objects : require

#include <simplymirrorsplus:mirror_backdrop.glsl>

uniform sampler2D Sampler0;

layout(location = 0) in vec2 tile;
layout(location = 1) in vec2 place;
layout(location = 2) in vec2 fit;
layout(location = 3) in vec4 clip;

layout(location = 0) out vec4 fragColor;

// The view has no translation, so the difference of two unprojected depths is the world direction of the pixel.
vec3 direction() {
    vec2 n = clip.xy / clip.w;
    vec4 a = Unproject * vec4(n, -0.5, 1.0), b = Unproject * vec4(n, 0.5, 1.0);
    return normalize(b.xyz / b.w - a.xyz / a.w);
}

// The game's own sky box: one tiled texture on the six faces of a cube around the camera.
vec2 box(vec3 d) {
    vec3 a = abs(d);
    return a.x >= a.y && a.x >= a.z ? d.zy / a.x : a.y >= a.z ? d.xz / a.y : d.xy / a.z;
}

vec3 hue(float h) {
    return clamp(abs(fract(h + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
}

void main() {
    int kind = Modes.x, motion = Modes.y;
    bool radial = Modes.z == 1;
    float angle = Settings.x, time = Settings.y;
    vec3 c;
    // Blocks, pictures and gradients are laid out on the mirror itself, from -1 to 1 across it, so they stay
    // where they are when the player moves. Only the panorama is a view into the distance.
    vec2 m = place;
    if (kind == 0) {
        c = texture(Sampler0, box(direction()) * 8.0).rgb * Color.rgb;
    } else if (kind == 1) {
        // A wall of one block behind the glass: its texture, picked out of the block atlas, once on every block of the mirror.
        vec2 t = fract(tile);
        c = texture(Sampler0, mix(Sprite.xy, Sprite.zw, vec2(t.x, 1.0 - t.y))).rgb * Color.rgb;
    } else if (kind == 2) {
        c = Color.rgb;
    } else if (kind == 3) {
        float a = angle + (motion == 2 ? time * 6.2831853 : 0.0);
        float t = radial ? length(m * fit) * 0.75 : dot(m, vec2(cos(a), sin(a))) * 0.5 + 0.5;
        if (motion == 1) t = abs(fract(t * 0.5 + time) * 2.0 - 1.0);
        else if (radial && motion == 2) t = abs(fract(t * 0.5 - time) * 2.0 - 1.0);
        else if (motion == 3) t = mix(t, 1.0 - t, 0.5 - 0.5 * cos(time * 6.2831853));
        c = motion == 4 ? hue(t * 0.5 + time) : mix(Color.rgb, Color2.rgb, clamp(t, 0.0, 1.0));
    } else if (kind == 4) {
        c = texture(Sampler0, vec2(m.x, -m.y) / fit * 0.5 + 0.5).rgb;
    } else {
        vec3 d = direction();
        c = texture(Sampler0, vec2(atan(d.z, d.x) * 0.15915494 + 0.5, acos(clamp(d.y, -1.0, 1.0)) * 0.31830989)).rgb;
    }
    fragColor = vec4(c, 1.0);
}
