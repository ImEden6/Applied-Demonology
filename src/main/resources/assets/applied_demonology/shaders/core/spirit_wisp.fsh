#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    float t = GameTime * 1200.0;
    vec2 centered = texCoord0 - vec2(0.5);
    float dist = length(centered) * 2.0;
    float angle = atan(centered.y, centered.x);
    float wobble = 0.03 * sin(angle * 4.0 + t * 2.5) + 0.02 * cos(angle * 7.0 - t * 3.8);
    vec2 uv = clamp(texCoord0 + centered * wobble, vec2(0.0), vec2(1.0));
    vec4 tex = texture(Sampler0, uv);
    float radial = smoothstep(1.05, 0.12, dist + wobble * 1.4);
    float pulse = 0.88 + 0.12 * sin(t * 3.2 - dist * 5.0);
    vec4 color = vec4(tex.rgb * vertexColor.rgb * pulse, tex.a * vertexColor.a * radial) * ColorModulator;
    if (color.a < 0.01) {
        discard;
    }
    fragColor = color;
}
