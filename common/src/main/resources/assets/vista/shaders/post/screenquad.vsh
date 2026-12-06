#version 330

// Fullscreen triangle for the post processing pipeline: it draws with
// DefaultVertexFormat.EMPTY and glDrawArrays(triangles, 0, 3), so the position
// comes from the vertex index and there are no vertex attributes to read.
out vec2 texCoord;

void main() {
    vec2 pos = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
    texCoord = pos;
    gl_Position = vec4(pos * 2.0 - 1.0, 0.0, 1.0);
}
