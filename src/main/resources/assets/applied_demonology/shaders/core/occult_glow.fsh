#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    float t = GameTime * 1200.0;
    vec4 tex = texture(Sampler0, texCoord0);
    float shimmer = 0.86 + 0.14 * sin(t * 2.4 + (texCoord0.x + texCoord0.y) * 9.0);
    vec4 color = vec4(tex.rgb * vertexColor.rgb * shimmer, tex.a * vertexColor.a) * ColorModulator;
    if (color.a < 0.01) {
        discard;
    }
    fragColor = color;
}
